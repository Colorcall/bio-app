"""
模型配置API

提供API Key管理和模型配置功能
"""

from typing import List, Optional
from datetime import datetime
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from app.core.auth import get_current_user, UserInfo
from app.core.response import CommonResult, ErrorCode
from app.core.logging import get_logger
from app.api.v1.db_service import (
    db_get_api_keys, db_get_api_key, db_create_api_key, 
    db_update_api_key, db_delete_api_key,
    db_get_model_config, db_upsert_model_config, db_get_all_model_configs
)

logger = get_logger(__name__)

router = APIRouter(prefix="/model", tags=["模型配置"])


# ========== 数据模型 ==========

class ApiKeyVO(BaseModel):
    """API Key响应"""
    id: str
    provider: str
    name: str
    masked_key: str = Field(alias="maskedKey")
    base_url: Optional[str] = Field(None, alias="baseUrl")
    status: str = "active"
    last_verified: Optional[datetime] = Field(None, alias="lastVerified")
    available_models: List[str] = Field(default_factory=list, alias="availableModels")
    created_at: datetime = Field(alias="createdAt")
    
    class Config:
        populate_by_name = True


class ApiKeyCreateRequest(BaseModel):
    """创建API Key请求"""
    provider: str = Field(..., description="提供商: deepseek, qwen, openai等")
    name: str = Field(..., description="名称")
    api_key: str = Field(..., alias="apiKey", description="API密钥")
    base_url: Optional[str] = Field(None, alias="baseUrl", description="自定义Base URL")
    
    class Config:
        populate_by_name = True


class ApiKeyUpdateRequest(BaseModel):
    """更新API Key请求"""
    name: Optional[str] = None
    api_key: Optional[str] = Field(None, alias="apiKey")
    base_url: Optional[str] = Field(None, alias="baseUrl")
    status: Optional[str] = None
    
    class Config:
        populate_by_name = True


class ApiKeyVerifyResult(BaseModel):
    """API Key验证结果"""
    valid: bool
    message: str
    available_models: List[str] = Field(default_factory=list, alias="availableModels")
    
    class Config:
        populate_by_name = True


def _mask_key(key: str) -> str:
    """遮蔽API Key"""
    if len(key) <= 8:
        return "****"
    return f"{key[:4]}****{key[-4:]}"


def _db_to_api_key_vo(db_key: dict) -> ApiKeyVO:
    """将数据库记录转换为ApiKeyVO"""
    return ApiKeyVO(
        id=db_key["id"],
        provider=db_key["provider"],
        name=db_key["name"],
        maskedKey=_mask_key(db_key["api_key"]),
        baseUrl=db_key.get("base_url"),
        status=db_key["status"],
        lastVerified=db_key.get("last_verified_at"),
        availableModels=db_key.get("available_models", []),
        createdAt=db_key["created_at"]
    )


# ========== API端点 ==========

@router.get("/api-keys", response_model=CommonResult[List[ApiKeyVO]])
async def get_api_key_list(user: UserInfo = Depends(get_current_user)):
    """获取API Key列表"""
    tenant_id = user.tenant_id or 1
    db_keys = db_get_api_keys(tenant_id)
    keys = [_db_to_api_key_vo(k) for k in db_keys]
    return CommonResult.success(keys)


@router.get("/api-keys/{key_id}", response_model=CommonResult[ApiKeyVO])
async def get_api_key(key_id: str, user: UserInfo = Depends(get_current_user)):
    """获取API Key详情"""
    tenant_id = user.tenant_id or 1
    db_key = db_get_api_key(key_id, tenant_id)
    if not db_key:
        raise HTTPException(status_code=404, detail="API Key not found")
    return CommonResult.success(_db_to_api_key_vo(db_key))


@router.post("/api-keys", response_model=CommonResult[ApiKeyVO])
async def create_api_key(request: ApiKeyCreateRequest, user: UserInfo = Depends(get_current_user)):
    """创建API Key"""
    tenant_id = user.tenant_id or 1
    
    db_key = db_create_api_key(
        tenant_id=tenant_id,
        provider=request.provider,
        name=request.name,
        api_key=request.api_key,
        base_url=request.base_url
    )
    
    logger.info(f"Created API Key: {db_key['id']} for tenant {tenant_id}")
    return CommonResult.success(_db_to_api_key_vo(db_key))


@router.put("/api-keys/{key_id}", response_model=CommonResult[ApiKeyVO])
async def update_api_key(key_id: str, request: ApiKeyUpdateRequest, user: UserInfo = Depends(get_current_user)):
    """更新API Key"""
    tenant_id = user.tenant_id or 1
    
    updates = {}
    if request.name:
        updates["name"] = request.name
    if request.api_key:
        updates["api_key"] = request.api_key
    if request.base_url is not None:
        updates["base_url"] = request.base_url
    if request.status:
        updates["status"] = request.status
    
    db_key = db_update_api_key(key_id, tenant_id, updates)
    if not db_key:
        raise HTTPException(status_code=404, detail="API Key not found")
    
    return CommonResult.success(_db_to_api_key_vo(db_key))


@router.delete("/api-keys/{key_id}", response_model=CommonResult[bool])
async def delete_api_key(key_id: str, user: UserInfo = Depends(get_current_user)):
    """删除API Key"""
    tenant_id = user.tenant_id or 1
    
    success = db_delete_api_key(key_id, tenant_id)
    if not success:
        raise HTTPException(status_code=404, detail="API Key not found")
    
    logger.info(f"Deleted API Key: {key_id} for tenant {tenant_id}")
    return CommonResult.success(True)


_PROVIDER_DEFAULT_BASE = {
    "deepseek": "https://api.deepseek.com",
    "qwen": "https://dashscope.aliyuncs.com/compatible-mode/v1",
    "openai": "https://api.openai.com/v1",
}

# Fallback model list when provider's /models endpoint doesn't return usable ids
_PROVIDER_FALLBACK_MODELS = {
    "deepseek": ["deepseek-v4-flash", "deepseek-v4-pro", "deepseek-chat", "deepseek-reasoner", "deepseek-coder"],
    "qwen": ["qwen-turbo", "qwen-plus", "qwen-max"],
    "openai": ["gpt-4o-mini", "gpt-4o", "gpt-3.5-turbo"],
}


def _normalize_models_url(base_url: str, provider: str) -> str:
    base = (base_url or "").strip().rstrip("/")
    if provider in ("deepseek", "openai"):
        if not base.endswith("/v1"):
            base = f"{base}/v1"
    return f"{base}/models"


@router.post("/api-keys/{key_id}/verify", response_model=CommonResult[ApiKeyVerifyResult])
async def verify_api_key(key_id: str, user: UserInfo = Depends(get_current_user)):
    """验证API Key - 通过调用provider的 /v1/models 接口进行真实验证"""
    import httpx

    tenant_id = user.tenant_id or 1

    db_key = db_get_api_key(key_id, tenant_id)
    if not db_key:
        raise HTTPException(status_code=404, detail="API Key not found")

    provider = (db_key.get("provider") or "").lower()
    api_key = db_key.get("api_key")
    base_url = db_key.get("base_url") or _PROVIDER_DEFAULT_BASE.get(provider, "")

    if not api_key or not provider:
        result = ApiKeyVerifyResult(valid=False, message="API Key 或 Provider 为空", availableModels=[])
        return CommonResult.success(result)

    models_url = _normalize_models_url(base_url, provider)
    headers = {"Authorization": f"Bearer {api_key}", "Accept": "application/json"}

    available_models: List[str] = []
    valid = False
    message = ""

    try:
        async with httpx.AsyncClient(timeout=15.0) as client:
            resp = await client.get(models_url, headers=headers)

        if resp.status_code == 401 or resp.status_code == 403:
            message = f"认证失败 ({resp.status_code}): API Key 无效或权限不足"
        elif resp.status_code >= 400:
            message = f"Provider 返回 {resp.status_code}: {resp.text[:200]}"
        else:
            try:
                payload = resp.json()
            except Exception:
                payload = {}
            # OpenAI-compatible: {"data":[{"id":"..."}, ...]}
            data = payload.get("data") if isinstance(payload, dict) else None
            if isinstance(data, list):
                for m in data:
                    if isinstance(m, dict) and m.get("id"):
                        available_models.append(str(m["id"]))
            # Fallback: some providers return {"models":[...]}
            elif isinstance(payload.get("models"), list):
                for m in payload["models"]:
                    if isinstance(m, dict) and (m.get("id") or m.get("name")):
                        available_models.append(str(m.get("id") or m.get("name")))

            if not available_models:
                # Provider responded 200 but didn't list models – use known fallbacks
                available_models = list(_PROVIDER_FALLBACK_MODELS.get(provider, []))
                message = f"验证成功 (provider 未返回模型列表，已使用默认 {provider} 模型)"
            else:
                message = f"验证成功，发现 {len(available_models)} 个可用模型"
            valid = True
    except httpx.HTTPError as e:
        message = f"网络错误: {str(e)[:200]}"
    except Exception as e:  # noqa: BLE001
        message = f"验证异常: {str(e)[:200]}"

    # Persist result
    if valid:
        db_update_api_key(key_id, tenant_id, {
            "status": "active",
            "last_verified_at": datetime.now(),
            "available_models": available_models,
        })
    else:
        # Mark inactive so model_gateway won't pick this broken key
        db_update_api_key(key_id, tenant_id, {
            "status": "invalid",
            "last_verified_at": datetime.now(),
            "available_models": [],
        })

    logger.info(f"Verified API Key {key_id} for tenant {tenant_id}: valid={valid}, models={len(available_models)}")

    return CommonResult.success(ApiKeyVerifyResult(
        valid=valid,
        message=message,
        availableModels=available_models,
    ))


# ========== 模型管理 ==========

class ModelVO(BaseModel):
    """模型信息"""
    id: str
    name: str
    provider: str
    type: str = "chat"  # chat, embedding
    description: Optional[str] = None
    enabled: bool = True
    priority: int = 0
    api_key_id: Optional[str] = Field(None, alias="apiKeyId")
    config: dict = Field(default_factory=dict)
    
    class Config:
        populate_by_name = True


# 模型元数据定义
_model_metadata = {
    # DeepSeek V4 (recommended, 2026+)
    "deepseek-v4-flash": {"name": "DeepSeek V4 Flash", "provider": "deepseek", "type": "chat",
                          "description": "DeepSeek V4 非思考模式，快速对话（推荐，替代 deepseek-chat）"},
    "deepseek-v4-pro": {"name": "DeepSeek V4 Pro", "provider": "deepseek", "type": "chat",
                        "description": "DeepSeek V4 思考模式，复杂推理（推荐，替代 deepseek-reasoner）"},
    # Legacy (will be deprecated 2026-07-24)
    "deepseek-chat": {"name": "DeepSeek Chat (旧)", "provider": "deepseek", "type": "chat",
                      "description": "DeepSeek对话模型（2026-07-24 将弃用，建议使用 deepseek-v4-flash）"},
    "deepseek-coder": {"name": "DeepSeek Coder", "provider": "deepseek", "type": "chat",
                       "description": "DeepSeek代码模型，擅长代码生成、理解和调试"},
    "deepseek-reasoner": {"name": "DeepSeek Reasoner (旧)", "provider": "deepseek", "type": "chat",
                          "description": "DeepSeek推理模型（2026-07-24 将弃用，建议使用 deepseek-v4-pro）"},
    "qwen-turbo": {"name": "通义千问 Turbo", "provider": "qwen", "type": "chat",
                   "description": "阿里云通义千问快速版，响应迅速"},
    "qwen-plus": {"name": "通义千问 Plus", "provider": "qwen", "type": "chat",
                  "description": "阿里云通义千问增强版，能力更强"},
    "qwen-max": {"name": "通义千问 Max", "provider": "qwen", "type": "chat",
                 "description": "阿里云通义千问旗舰版，最强大的模型"},
    "text-embedding-v1": {"name": "通用文本向量 v1", "provider": "qwen", "type": "embedding",
                          "description": "阿里云通用文本向量模型"},
    "text-embedding-v2": {"name": "通用文本向量 v2", "provider": "qwen", "type": "embedding",
                          "description": "阿里云通用文本向量模型 v2，效果更好"},
}


def _get_models_from_api_keys(tenant_id: int) -> List[ModelVO]:
    """从已验证的API Key获取可用模型列表"""
    models = []
    
    # 从数据库获取API Keys
    db_keys = db_get_api_keys(tenant_id)
    
    # 获取所有模型配置
    model_configs = db_get_all_model_configs(tenant_id)
    
    for api_key in db_keys:
        # 只获取已启用且已验证的API Key的模型
        if api_key["status"] != "active" or not api_key.get("available_models"):
            continue
        
        key_id = api_key["id"]
        
        for model_id in api_key["available_models"]:
            # 获取模型元数据
            meta = _model_metadata.get(model_id, {
                "name": model_id,
                "provider": api_key["provider"],
                "type": "chat",
                "description": f"{api_key['provider']}模型"
            })
            
            # 从数据库获取模型配置
            config = model_configs.get(model_id, {})
            enabled = config.get("enabled", True)
            priority = config.get("priority", 0)
            
            models.append(ModelVO(
                id=model_id,
                name=meta["name"],
                provider=meta["provider"],
                type=meta["type"],
                description=meta.get("description"),
                enabled=enabled,
                priority=priority,
                apiKeyId=key_id
            ))
    
    return models


@router.get("/list", response_model=CommonResult[List[ModelVO]])
async def get_model_list(type: Optional[str] = None, user: UserInfo = Depends(get_current_user)):
    """获取模型列表 - 基于已验证的API Key"""
    tenant_id = user.tenant_id or 1
    models = _get_models_from_api_keys(tenant_id)
    
    # 按类型过滤
    if type:
        models = [m for m in models if m.type == type]
    
    return CommonResult.success(models)


@router.get("/{model_id}", response_model=CommonResult[ModelVO])
async def get_model(model_id: str, user: UserInfo = Depends(get_current_user)):
    """获取模型详情"""
    tenant_id = user.tenant_id or 1
    models = _get_models_from_api_keys(tenant_id)
    
    for model in models:
        if model.id == model_id:
            return CommonResult.success(model)
    raise HTTPException(status_code=404, detail="Model not found")


@router.post("/{model_id}/enable", response_model=CommonResult[ModelVO])
async def enable_model(model_id: str, user: UserInfo = Depends(get_current_user)):
    """启用模型"""
    tenant_id = user.tenant_id or 1
    
    # 更新数据库
    db_upsert_model_config(model_id, tenant_id, {"enabled": True})
    
    models = _get_models_from_api_keys(tenant_id)
    for model in models:
        if model.id == model_id:
            model.enabled = True
            logger.info(f"Enabled model: {model_id} for tenant {tenant_id}")
            return CommonResult.success(model)
    
    raise HTTPException(status_code=404, detail="Model not found")


@router.post("/{model_id}/disable", response_model=CommonResult[ModelVO])
async def disable_model(model_id: str, user: UserInfo = Depends(get_current_user)):
    """禁用模型"""
    tenant_id = user.tenant_id or 1
    
    # 更新数据库
    db_upsert_model_config(model_id, tenant_id, {"enabled": False})
    
    models = _get_models_from_api_keys(tenant_id)
    for model in models:
        if model.id == model_id:
            model.enabled = False
            logger.info(f"Disabled model: {model_id} for tenant {tenant_id}")
            return CommonResult.success(model)
    
    raise HTTPException(status_code=404, detail="Model not found")


# 模型配置使用数据库存储


class ModelConfigRequest(BaseModel):
    """模型配置请求"""
    temperature: Optional[float] = 0.7
    max_tokens: Optional[int] = Field(None, alias="maxTokens")
    priority: Optional[int] = 1
    
    class Config:
        populate_by_name = True


class ModelConfigVO(BaseModel):
    """模型配置响应"""
    model_id: str = Field(alias="modelId")
    temperature: float = 0.7
    max_tokens: int = Field(4096, alias="maxTokens")
    priority: int = 1
    
    class Config:
        populate_by_name = True


@router.get("/{model_id}/config", response_model=CommonResult[ModelConfigVO])
async def get_model_config(model_id: str, user: UserInfo = Depends(get_current_user)):
    """获取模型配置"""
    tenant_id = user.tenant_id or 1
    
    config = db_get_model_config(model_id, tenant_id)
    if not config:
        config = {"temperature": 0.7, "max_tokens": 4096, "priority": 1}
    
    return CommonResult.success(ModelConfigVO(
        modelId=model_id,
        temperature=config.get("temperature", 0.7),
        maxTokens=config.get("max_tokens", 4096),
        priority=config.get("priority", 1)
    ))


@router.put("/{model_id}/config", response_model=CommonResult[ModelConfigVO])
@router.post("/{model_id}/config", response_model=CommonResult[ModelConfigVO])
async def update_model_config(model_id: str, request: ModelConfigRequest, user: UserInfo = Depends(get_current_user)):
    """更新模型配置"""
    tenant_id = user.tenant_id or 1
    
    config_updates = {}
    if request.temperature is not None:
        config_updates["temperature"] = request.temperature
    if request.max_tokens is not None:
        config_updates["max_tokens"] = request.max_tokens
    if request.priority is not None:
        config_updates["priority"] = request.priority
    
    config = db_upsert_model_config(model_id, tenant_id, config_updates)
    logger.info(f"Updated config for model {model_id}: {config}")
    
    return CommonResult.success(ModelConfigVO(
        modelId=model_id,
        temperature=config.get("temperature", 0.7),
        maxTokens=config.get("max_tokens", 4096),
        priority=config.get("priority", 1)
    ))
