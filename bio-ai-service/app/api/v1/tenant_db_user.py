"""
租户数据库用户管理 API

提供租户专属数据库用户的CRUD操作
"""

from typing import Optional, List
from fastapi import APIRouter, HTTPException
from pydantic import BaseModel, Field

from app.core.tenant import TenantContext
from app.core.response import CommonResult, ErrorCode
from app.core.logging import get_logger
from app.services.tenant_db_user_service import (
    get_tenant_db_user_service,
    CreateTenantDBUserRequest,
    TenantDBUserPrivilege
)

logger = get_logger(__name__)
router = APIRouter(prefix="/tenant-db-users", tags=["租户数据库用户"])


class CreateTenantDBUserBody(BaseModel):
    """创建租户数据库用户请求体"""
    db_username: Optional[str] = Field(None, description="数据库用户名，为空时自动生成")
    db_password: Optional[str] = Field(None, description="数据库密码，为空时自动生成")
    db_host: str = Field("%", description="允许连接的主机")
    privileges: str = Field(
        TenantDBUserPrivilege.READ_WRITE.value,
        description="权限列表: SELECT / SELECT,INSERT,UPDATE,DELETE / SELECT,INSERT,UPDATE,DELETE,CREATE,DROP,ALTER,INDEX"
    )
    target_databases: Optional[List[str]] = Field(None, description="授权的数据库列表")


class GrantDatabaseAccessBody(BaseModel):
    """授权数据库访问请求体"""
    database_name: str = Field(..., description="要授权的数据库名")
    privileges: str = Field(
        TenantDBUserPrivilege.READ_WRITE.value,
        description="权限列表"
    )


class UpdateTenantDBUserBody(BaseModel):
    """更新租户数据库用户请求体"""
    db_password: Optional[str] = Field(None, description="新密码")
    db_host: Optional[str] = Field(None, description="允许连接的主机")
    privileges: Optional[str] = Field(None, description="权限列表: SELECT / SELECT,INSERT,UPDATE,DELETE / SELECT,INSERT,UPDATE,DELETE,CREATE,DROP,ALTER,INDEX")
    status: Optional[str] = Field(None, description="状态: active/disabled")
    target_databases: Optional[List[str]] = Field(None, description="授权的数据库列表，修改权限时使用")


@router.post("")
async def create_tenant_db_user(body: CreateTenantDBUserBody):
    """
    创建租户数据库用户
    
    为当前租户创建专属的MySQL数据库用户，用于数据源连接时的租户隔离。
    
    流程:
    1. 生成用户名和密码（如未提供）
    2. 在MySQL中创建实际用户
    3. 保存用户信息到系统表
    
    返回创建的用户信息（包含生成的密码，请妥善保存）
    """
    tenant_id = TenantContext.get_tenant_id()
    user_id = TenantContext.get_user_id()
    service = get_tenant_db_user_service()
    
    request = CreateTenantDBUserRequest(
        tenant_id=tenant_id,
        db_username=body.db_username,
        db_password=body.db_password,
        db_host=body.db_host,
        privileges=body.privileges,
        target_databases=body.target_databases,
        created_by=user_id
    )
    
    result = await service.create_tenant_db_user(request)
    
    if not result.success:
        return CommonResult.error(code=ErrorCode.AI_INTERNAL_ERROR, msg=result.message)
    
    return CommonResult.success(data={
        "id": result.user_info.id,
        "tenant_id": result.user_info.tenant_id,
        "db_username": result.user_info.db_username,
        "db_password": result.user_info.db_password,  # 仅在创建时返回密码
        "db_host": result.user_info.db_host,
        "privileges": result.user_info.privileges,
        "status": result.user_info.status,
        "mysql_user_created": result.mysql_user_created,
        "message": result.message
    })


@router.get("")
async def list_tenant_db_users():
    """
    获取当前租户的所有数据库用户
    
    返回用户列表（不包含密码）
    """
    tenant_id = TenantContext.get_tenant_id()
    service = get_tenant_db_user_service()
    
    users = await service.list_tenant_db_users(tenant_id)
    
    return CommonResult.success(data={
        "users": users,
        "total": len(users)
    })


@router.get("/{user_id}")
async def get_tenant_db_user(user_id: int):
    """
    获取单个租户数据库用户信息
    
    返回用户信息（包含解密后的密码）
    """
    tenant_id = TenantContext.get_tenant_id()
    service = get_tenant_db_user_service()
    
    user = await service.get_tenant_db_user(user_id, tenant_id)
    
    if not user:
        return CommonResult.error(code=ErrorCode.AI_NOT_FOUND, msg="用户不存在")
    
    return CommonResult.success(data={
        "id": user.id,
        "tenant_id": user.tenant_id,
        "db_username": user.db_username,
        "db_password": user.db_password,
        "db_host": user.db_host,
        "privileges": user.privileges,
        "status": user.status,
        "created_by": user.created_by,
        "created_at": user.created_at,
        "updated_at": user.updated_at
    })


@router.post("/{user_id}/grant")
async def grant_database_access(user_id: int, body: GrantDatabaseAccessBody):
    """
    授予用户对特定数据库的访问权限
    
    用于在创建数据源后，授权租户用户访问该数据库
    """
    tenant_id = TenantContext.get_tenant_id()
    service = get_tenant_db_user_service()
    
    # 获取用户信息
    user = await service.get_tenant_db_user(user_id, tenant_id)
    if not user:
        return error(ErrorCode.AI_NOT_FOUND, "用户不存在")
    
    # 授权
    granted = await service.grant_database_access(
        db_username=user.db_username,
        db_host=user.db_host,
        database_name=body.database_name,
        privileges=body.privileges
    )
    
    if not granted:
        return CommonResult.error(code=ErrorCode.AI_INTERNAL_ERROR, msg="授权失败")
    
    return CommonResult.success(data={
        "message": f"已授权 {user.db_username} 访问数据库 {body.database_name}",
        "privileges": body.privileges
    })


@router.post("/{user_id}/revoke")
async def revoke_database_access(user_id: int, database_name: str):
    """
    撤销用户对特定数据库的访问权限
    """
    tenant_id = TenantContext.get_tenant_id()
    service = get_tenant_db_user_service()
    
    # 获取用户信息
    user = await service.get_tenant_db_user(user_id, tenant_id)
    if not user:
        return CommonResult.error(code=ErrorCode.AI_NOT_FOUND, msg="用户不存在")
    
    # 撤销
    revoked = await service.revoke_database_access(
        db_username=user.db_username,
        db_host=user.db_host,
        database_name=database_name
    )
    
    if not revoked:
        return CommonResult.error(code=ErrorCode.AI_INTERNAL_ERROR, msg="撤销权限失败")
    
    return CommonResult.success(data={
        "message": f"已撤销 {user.db_username} 对数据库 {database_name} 的访问权限"
    })


@router.put("/{user_id}")
async def update_tenant_db_user(user_id: int, body: UpdateTenantDBUserBody):
    """
    更新租户数据库用户信息
    
    注意：
    - 修改密码会同步更新MySQL用户密码
    - 修改权限会同步REVOKE旧权限并GRANT新权限到MySQL
    """
    tenant_id = TenantContext.get_tenant_id()
    service = get_tenant_db_user_service()
    
    from app.api.v1.db_service import db_update_tenant_db_user
    from sqlalchemy import text as sa_text
    
    updates = body.model_dump(exclude_unset=True)
    if not updates:
        return CommonResult.error(code=ErrorCode.AI_PARAM_ERROR, msg="未提供更新内容")
    
    user = await service.get_tenant_db_user(user_id, tenant_id)
    if not user:
        return CommonResult.error(code=ErrorCode.AI_NOT_FOUND, msg="用户不存在")
    
    engine = service._get_admin_engine()
    
    # 如果要修改密码，同步修改MySQL用户密码
    if "db_password" in updates and updates["db_password"]:
        try:
            with engine.connect() as conn:
                alter_sql = f"ALTER USER '{user.db_username}'@'{user.db_host}' IDENTIFIED BY :password"
                conn.execute(sa_text(alter_sql), {"password": updates["db_password"]})
                conn.execute(sa_text("FLUSH PRIVILEGES"))
                conn.commit()
        except Exception as e:
            logger.error(f"Failed to update MySQL user password: {e}")
            return CommonResult.error(code=ErrorCode.AI_INTERNAL_ERROR, msg=f"更新MySQL用户密码失败: {str(e)}")
    
    # 如果要修改权限，同步REVOKE旧权限并GRANT新权限
    if "privileges" in updates and updates["privileges"]:
        new_privileges = updates["privileges"]
        try:
            with engine.connect() as conn:
                # 先REVOKE所有权限
                revoke_sql = f"REVOKE ALL PRIVILEGES ON *.* FROM '{user.db_username}'@'{user.db_host}'"
                try:
                    conn.execute(sa_text(revoke_sql))
                except Exception:
                    pass  # 用户可能没有全局权限，忽略
                
                # REVOKE数据库级别权限
                try:
                    result = conn.execute(sa_text(
                        "SELECT Db FROM mysql.db WHERE User = :username AND Host = :host"
                    ), {"username": user.db_username, "host": user.db_host})
                    for row in result:
                        db_name = row[0]
                        try:
                            conn.execute(sa_text(
                                f"REVOKE ALL PRIVILEGES ON `{db_name}`.* FROM '{user.db_username}'@'{user.db_host}'"
                            ))
                        except Exception:
                            pass
                except Exception:
                    pass
                
                # GRANT新权限到目标数据库
                target_dbs = body.target_databases or ["ruoyi-vue-pro"]
                for db_name in target_dbs:
                    grant_sql = f"GRANT {new_privileges} ON `{db_name}`.* TO '{user.db_username}'@'{user.db_host}'"
                    conn.execute(sa_text(grant_sql))
                
                conn.execute(sa_text("FLUSH PRIVILEGES"))
                conn.commit()
                logger.info(f"Updated privileges for {user.db_username}@{user.db_host}: {new_privileges}")
        except Exception as e:
            logger.error(f"Failed to update MySQL user privileges: {e}")
            return CommonResult.error(code=ErrorCode.AI_INTERNAL_ERROR, msg=f"更新MySQL权限失败: {str(e)}")
    
    updated = db_update_tenant_db_user(user_id, tenant_id, updates)
    
    if not updated:
        return CommonResult.error(code=ErrorCode.AI_NOT_FOUND, msg="更新记录失败")
    
    return CommonResult.success(data={
        "message": "更新成功",
        "user": updated
    })


@router.delete("/{user_id}")
async def delete_tenant_db_user(user_id: int, drop_mysql_user: bool = True):
    """
    删除租户数据库用户
    
    Args:
        user_id: 用户记录ID
        drop_mysql_user: 是否同时删除MySQL用户（默认True）
    """
    tenant_id = TenantContext.get_tenant_id()
    service = get_tenant_db_user_service()
    
    deleted = await service.delete_tenant_db_user(user_id, tenant_id, drop_mysql_user)
    
    if not deleted:
        return CommonResult.error(code=ErrorCode.AI_NOT_FOUND, msg="用户不存在")
    
    return CommonResult.success(data={
        "message": "删除成功",
        "mysql_user_dropped": drop_mysql_user
    })


@router.post("/validate")
async def validate_datasource_user(db_username: str):
    """
    验证数据源用户是否属于当前租户
    
    在创建数据源时调用，确保只能使用租户自己的数据库用户
    """
    tenant_id = TenantContext.get_tenant_id()
    service = get_tenant_db_user_service()
    
    is_valid, message = await service.validate_datasource_user(tenant_id, db_username)
    
    return CommonResult.success(data={
        "valid": is_valid,
        "message": message if not is_valid else "验证通过"
    })
