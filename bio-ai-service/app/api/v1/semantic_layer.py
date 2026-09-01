"""
Semantic Layer Admin API (Phase E)

CRUD endpoints for managing per-datasource semantic layer definitions.
"""

from typing import Optional
from pydantic import BaseModel, Field
from fastapi import APIRouter, Depends

from app.core.auth import get_current_user, UserInfo
from app.core.response import CommonResult, ErrorCode
from app.core.logging import get_logger

logger = get_logger(__name__)

router = APIRouter(prefix="/semantic-layer", tags=["语义层"])


class SemanticLayerResponse(BaseModel):
    """Semantic layer response."""
    datasource_id: str = Field(alias="datasourceId")
    yaml_content: str = Field(alias="yamlContent")
    version: str = "1.0"

    class Config:
        populate_by_name = True


class SemanticLayerUpdateRequest(BaseModel):
    """Update semantic layer request."""
    datasource_id: str = Field(..., alias="datasourceId")
    yaml_content: str = Field(..., alias="yamlContent", min_length=1, max_length=65000)

    class Config:
        populate_by_name = True


@router.get("/{datasource_id}", response_model=CommonResult)
async def get_semantic_layer(
    datasource_id: str,
    user: UserInfo = Depends(get_current_user),
):
    """获取数据源的语义层定义"""
    from app.text2sql.semantic_layer import db_get_semantic_layer

    layer = db_get_semantic_layer(user.tenant_id, datasource_id)
    if not layer:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="语义层定义不存在")

    return CommonResult.success(data=SemanticLayerResponse(
        datasourceId=datasource_id,
        yamlContent=layer.to_yaml(),
        version=layer.version,
    ))


@router.put("", response_model=CommonResult)
async def save_semantic_layer(
    request: SemanticLayerUpdateRequest,
    user: UserInfo = Depends(get_current_user),
):
    """保存或更新语义层定义"""
    from app.text2sql.semantic_layer import SemanticLayerDef, db_save_semantic_layer

    try:
        layer = SemanticLayerDef.from_yaml(request.yaml_content)
        layer.datasource_id = request.datasource_id
    except Exception as e:
        return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg=f"YAML解析失败: {e}")

    ok = db_save_semantic_layer(user.tenant_id, layer)
    if not ok:
        return CommonResult.error(code=ErrorCode.INTERNAL_ERROR, msg="保存失败")

    return CommonResult.success(data=True, msg="语义层定义已保存")


@router.delete("/{datasource_id}", response_model=CommonResult)
async def delete_semantic_layer(
    datasource_id: str,
    user: UserInfo = Depends(get_current_user),
):
    """删除语义层定义"""
    from app.text2sql.semantic_layer import db_delete_semantic_layer

    ok = db_delete_semantic_layer(user.tenant_id, datasource_id)
    if not ok:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="语义层定义不存在")

    return CommonResult.success(data=True, msg="删除成功")


@router.post("/{datasource_id}/auto-generate", response_model=CommonResult)
async def auto_generate_semantic_layer(
    datasource_id: str,
    user: UserInfo = Depends(get_current_user),
):
    """从数据库Schema自动生成语义层定义（可作为起点手动编辑）"""
    from app.datasource import get_datasource_manager
    from app.text2sql.semantic_layer import auto_generate_semantic_layer as auto_gen

    ds_manager = get_datasource_manager()
    datasource = await ds_manager.get_datasource(datasource_id, user.tenant_id)
    if not datasource:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在")

    schema = await ds_manager.get_schema(
        datasource_id, user.tenant_id,
        include_stats=True, include_sample=False,
    )
    if not schema:
        return CommonResult.error(code=ErrorCode.INTERNAL_ERROR, msg="无法获取数据库Schema")

    layer = auto_gen(
        datasource_id=datasource_id,
        tables=schema.tables,
        datasource_name=datasource.name,
    )

    return CommonResult.success(data=SemanticLayerResponse(
        datasourceId=datasource_id,
        yamlContent=layer.to_yaml(),
        version=layer.version,
    ))
