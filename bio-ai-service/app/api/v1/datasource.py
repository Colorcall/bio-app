"""
数据源管理API

提供数据源CRUD和连接测试功能
"""

from typing import List, Optional
from fastapi import APIRouter, Depends, HTTPException

from app.core.auth import get_current_user, UserInfo
from app.core.response import CommonResult, ErrorCode
from app.core.logging import get_logger
from app.core.config import settings
from app.datasource import (
    DatasourceManager,
    get_datasource_manager,
    DatasourceInfo,
    DatabaseSchema
)
from app.datasource.models import (
    DatasourceCreateRequest,
    DatasourceUpdateRequest,
    DatasourceTestRequest,
    DatasourceTestResponse
)
from app.services.tenant_db_user_service import get_tenant_db_user_service

logger = get_logger(__name__)

router = APIRouter(prefix="/datasource", tags=["数据源管理"])


def _get_tenant_name(tenant_id: int) -> str:
    """从system_tenant表获取租户名称"""
    try:
        from sqlalchemy import create_engine, text as sa_text
        engine = create_engine(settings.bio_ai_db_url, pool_pre_ping=True, pool_size=1)
        with engine.connect() as conn:
            result = conn.execute(sa_text(
                "SELECT name FROM system_tenant WHERE id = :id AND deleted = 0"
            ), {"id": tenant_id})
            row = result.fetchone()
            return row[0] if row else f"租户{tenant_id}"
    except Exception as e:
        logger.warning(f"Failed to get tenant name for {tenant_id}: {e}")
        return f"租户{tenant_id}"


def _get_all_tenant_names() -> dict:
    """获取所有租户名称映射 {tenant_id: name}"""
    try:
        from sqlalchemy import create_engine, text as sa_text
        engine = create_engine(settings.bio_ai_db_url, pool_pre_ping=True, pool_size=1)
        with engine.connect() as conn:
            result = conn.execute(sa_text(
                "SELECT id, name FROM system_tenant WHERE deleted = 0"
            ))
            return {row[0]: row[1] for row in result.fetchall()}
    except Exception as e:
        logger.warning(f"Failed to get tenant names: {e}")
        return {}


@router.post("/test", response_model=CommonResult[DatasourceTestResponse])
async def test_datasource_connection(
    request: DatasourceTestRequest,
    user: UserInfo = Depends(get_current_user)
):
    """
    测试数据源连接
    
    在添加数据源前测试连接是否成功
    """
    manager = get_datasource_manager()
    
    result = await manager.test_connection(
        ds_type=request.type,
        host=request.host,
        port=request.port,
        database=request.database,
        username=request.username,
        password=request.password
    )
    
    return CommonResult.success(data=result)


@router.post("", response_model=CommonResult[DatasourceInfo])
async def create_datasource(
    request: DatasourceCreateRequest,
    user: UserInfo = Depends(get_current_user)
):
    """
    创建数据源
    
    添加新的数据库连接配置。
    
    - 仅租户1（超级管理员）可以创建数据源
    - 租户1可通过 target_tenant_id 为其他租户创建数据源
    - 当 enforce_tenant_db_user=True 时，必须使用租户专属的数据库用户
    """
    # 仅租户1可以添加数据源
    if user.tenant_id != 1:
        return CommonResult.error(
            code=ErrorCode.BAD_REQUEST,
            msg="仅超级管理员（租户1）可以添加数据源，请联系管理员"
        )
    
    # 确定目标租户ID
    actual_tenant_id = request.target_tenant_id if request.target_tenant_id else user.tenant_id
    
    manager = get_datasource_manager()
    
    # 验证是否使用租户专属数据库用户
    if settings.enforce_tenant_db_user:
        tenant_db_service = get_tenant_db_user_service()
        is_valid, error_msg = await tenant_db_service.validate_datasource_user(
            tenant_id=actual_tenant_id,
            db_username=request.username
        )
        if not is_valid:
            return CommonResult.error(
                code=ErrorCode.BAD_REQUEST, 
                msg=f"数据源用户验证失败: {error_msg}。请先创建租户数据库用户 (POST /ai-api/v1/tenant-db-users)"
            )
    
    try:
        datasource = await manager.create_datasource(
            tenant_id=actual_tenant_id,
            request=request
        )
        # 填充租户名称
        datasource.tenant_name = _get_tenant_name(actual_tenant_id)
        logger.info(f"User {user.user_id} created datasource: {datasource.id} for tenant {actual_tenant_id}")
        return CommonResult.success(data=datasource, msg="数据源创建成功")
        
    except ValueError as e:
        return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg=str(e))
    except Exception as e:
        logger.error(f"Failed to create datasource: {e}")
        return CommonResult.error(code=ErrorCode.INTERNAL_ERROR, msg="创建数据源失败")


@router.get("", response_model=CommonResult[List[DatasourceInfo]])
async def list_datasources(
    user: UserInfo = Depends(get_current_user)
):
    """
    获取数据源列表
    
    - 租户1看到所有租户的数据源（含租户名称）
    - 其他租户仅看到自己的数据源
    """
    manager = get_datasource_manager()
    
    if user.tenant_id == 1:
        # 租户1看到所有数据源
        datasources = await manager.list_all_datasources()
    else:
        datasources = await manager.list_datasources(user.tenant_id)
    
    # 填充租户名称
    tenant_names = _get_all_tenant_names()
    for ds in datasources:
        ds.tenant_name = tenant_names.get(ds.tenant_id, f"租户{ds.tenant_id}")
    
    return CommonResult.success(data=datasources)


@router.get("/{datasource_id}", response_model=CommonResult[DatasourceInfo])
async def get_datasource(
    datasource_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """
    获取数据源详情
    """
    manager = get_datasource_manager()
    datasource = await manager.get_datasource(datasource_id, user.tenant_id)
    
    if not datasource:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在")
    
    return CommonResult.success(data=datasource)


@router.put("/{datasource_id}", response_model=CommonResult[DatasourceInfo])
async def update_datasource(
    datasource_id: str,
    request: DatasourceUpdateRequest,
    user: UserInfo = Depends(get_current_user)
):
    """
    更新数据源
    """
    manager = get_datasource_manager()
    
    datasource = await manager.update_datasource(
        datasource_id=datasource_id,
        tenant_id=user.tenant_id,
        request=request
    )
    
    if not datasource:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在")
    
    logger.info(f"User {user.user_id} updated datasource: {datasource_id}")
    return CommonResult.success(data=datasource, msg="数据源更新成功")


@router.delete("/{datasource_id}", response_model=CommonResult[bool])
async def delete_datasource(
    datasource_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """
    删除数据源
    """
    manager = get_datasource_manager()
    
    deleted = await manager.delete_datasource(datasource_id, user.tenant_id)
    
    if not deleted:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在")
    
    logger.info(f"User {user.user_id} deleted datasource: {datasource_id}")
    return CommonResult.success(data=True, msg="数据源删除成功")


@router.get("/{datasource_id}/schema", response_model=CommonResult[DatabaseSchema])
async def get_datasource_schema(
    datasource_id: str,
    refresh: bool = False,
    user: UserInfo = Depends(get_current_user)
):
    """
    获取数据源Schema
    
    获取数据库的表结构信息
    
    Args:
        datasource_id: 数据源ID
        refresh: 是否刷新缓存
    """
    manager = get_datasource_manager()
    
    schema = await manager.get_schema(
        datasource_id=datasource_id,
        tenant_id=user.tenant_id,
        use_cache=not refresh
    )
    
    if not schema:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在或无法获取Schema")
    
    return CommonResult.success(data=schema)


@router.post("/{datasource_id}/refresh", response_model=CommonResult[DatasourceInfo])
async def refresh_datasource_status(
    datasource_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """刷新数据源连接状态 + 表数量"""
    manager = get_datasource_manager()
    datasource = await manager.refresh_status(datasource_id, user.tenant_id)
    if not datasource:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在")
    return CommonResult.success(data=datasource)


@router.get("/{datasource_id}/tables", response_model=CommonResult[List[str]])
async def list_datasource_tables(
    datasource_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """获取数据源表列表"""
    manager = get_datasource_manager()
    tables = await manager.list_tables(datasource_id, user.tenant_id)
    if tables is None:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在或无法获取表列表")
    return CommonResult.success(data=tables)


@router.get("/{datasource_id}/tables/{table_name}", response_model=CommonResult[Optional[dict]])
async def get_datasource_table_schema(
    datasource_id: str,
    table_name: str,
    user: UserInfo = Depends(get_current_user)
):
    """获取指定表结构"""
    manager = get_datasource_manager()
    table = await manager.get_table_schema(datasource_id, user.tenant_id, table_name)
    if table is None:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="表不存在或无法获取表结构")
    # 这里直接返回 TableSchema 的 dict（与前端 TableSchema 类型兼容）
    return CommonResult.success(data=table.model_dump(by_alias=True))


@router.post("/{datasource_id}/test", response_model=CommonResult[DatasourceTestResponse])
async def test_existing_datasource(
    datasource_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """
    测试已有数据源连接
    """
    manager = get_datasource_manager()
    
    # 获取数据源
    datasource = await manager.get_datasource(datasource_id, user.tenant_id)
    if not datasource:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在")
    
    # 获取密码
    password = manager._passwords.get(datasource_id, "")
    
    # 测试连接
    result = await manager.test_connection(
        ds_type=datasource.type,
        host=datasource.host,
        port=datasource.port,
        database=datasource.database,
        username=datasource.username,
        password=password
    )
    
    # 更新状态
    if result.success:
        datasource.status = "connected"
        from datetime import datetime
        datasource.last_connected_at = datetime.now()
    else:
        datasource.status = "disconnected"
    
    manager._datasources[datasource_id] = datasource
    
    return CommonResult.success(data=result)
