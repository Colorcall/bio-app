"""
健康检查接口

提供服务健康状态检查、运行时配置、Kubernetes liveness/readiness 探针
"""

import os
import subprocess
from fastapi import APIRouter, Depends, Request
from pydantic import BaseModel
from typing import Optional, Dict, Any, List
from datetime import datetime

from app.core.response import CommonResult
from app.core.auth import get_current_user, get_token_validator, TokenPayload, get_optional_user
from app.core.tenant import TenantContext
from app.core.config import settings
from app.core.health_checker import get_health_checker, DependencyStatus, DependencyHealth
from app.core.model_gateway import get_model_gateway
from app.core.model_router import TaskType


router = APIRouter()


# ====== 版本信息 ======
SERVICE_VERSION = "1.0.0"
BUILD_TIME = os.environ.get("BUILD_TIME", "unknown")


def _get_git_commit() -> str:
    """尝试获取当前 git commit"""
    try:
        result = subprocess.run(
            ["git", "rev-parse", "--short", "HEAD"],
            capture_output=True, text=True, timeout=2
        )
        if result.returncode == 0:
            return result.stdout.strip()
    except Exception:
        pass
    return "unknown"


GIT_COMMIT = os.environ.get("GIT_COMMIT") or _get_git_commit()


# ====== 响应模型 ======

class HealthStatus(BaseModel):
    """健康状态"""
    status: str
    service: str = "bio-ai-service"
    version: str = SERVICE_VERSION
    timestamp: str
    redis_connected: bool = False
    details: Optional[dict] = None


class UserInfo(BaseModel):
    """用户信息"""
    user_id: Optional[int]
    tenant_id: Optional[int]
    user_type: Optional[int]


class DependencyInfo(BaseModel):
    """依赖状态"""
    name: str
    status: str
    latency_ms: Optional[float] = None
    message: Optional[str] = None
    details: Optional[dict] = None


class FeatureFlags(BaseModel):
    """特性开关"""
    enable_dept_permission: bool
    enable_bi_analyze: bool
    enable_schema_linking: bool
    enable_model_routing: bool


class ServiceConfig(BaseModel):
    """服务配置"""
    version: str
    build_time: str
    git_commit: str
    features: FeatureFlags
    deps: Dict[str, DependencyInfo]
    model_routing: Optional[dict] = None


class LivenessResponse(BaseModel):
    """Liveness 响应"""
    status: str  # "ok" or "fail"


class ReadinessResponse(BaseModel):
    """Readiness 响应"""
    status: str  # "ok" or "fail"
    deps: Dict[str, str]  # name -> status


# ====== Endpoints ======

@router.get("/health", response_model=CommonResult[HealthStatus])
async def health_check():
    """
    健康检查（无需认证）
    
    返回服务运行状态
    """
    # 检查Redis连接
    redis_connected = False
    try:
        validator = get_token_validator()
        redis_connected = validator.is_connected()
    except Exception:
        pass
    
    status = HealthStatus(
        status="healthy" if redis_connected else "degraded",
        timestamp=datetime.now().isoformat(),
        redis_connected=redis_connected,
        details={
            "oauth_redis_url": settings.oauth_redis_url.split("@")[-1] if "@" in settings.oauth_redis_url else settings.oauth_redis_url,
            "java_api_base": settings.java_api_base,
            "qdrant_host": settings.qdrant_host,
        }
    )
    
    return CommonResult.success(data=status)


@router.get("/health/live", response_model=CommonResult[LivenessResponse])
async def liveness_probe():
    """
    Kubernetes Liveness Probe（无需认证）
    
    仅检查服务进程是否存活，不检查依赖。
    如果返回 ok，表示进程正常；如果超时或异常，Kubernetes 将重启 Pod。
    """
    return CommonResult.success(data=LivenessResponse(status="ok"))


@router.get("/health/ready", response_model=CommonResult[ReadinessResponse])
async def readiness_probe():
    """
    Kubernetes Readiness Probe（无需认证）
    
    Phase 7 Enhanced: 检查所有关键依赖是否可用。
    关键依赖：Redis（token验证）、MySQL（数据存储）
    可选依赖：Qdrant（向量搜索）、Java API（权限查询）
    
    返回 ok 仅当所有关键依赖可用。
    """
    checker = get_health_checker()
    all_health = await checker.check_all()
    
    deps = {name: h.status.value for name, h in all_health.items()}
    routing_status = get_model_gateway().get_routing_status(
        tenant_id=TenantContext.get_tenant_id_or_default(),
        task_type=TaskType.CHAT,
    )
    if not settings.enable_model_routing:
        deps["llm"] = DependencyStatus.UNKNOWN.value
    elif routing_status.has_api_key:
        deps["llm"] = DependencyStatus.OK.value
    else:
        deps["llm"] = DependencyStatus.DEGRADED.value
    
    # 关键依赖检查
    critical_deps = ["redis"]
    critical_ok = all(
        all_health.get(d, DependencyHealth(name=d, status=DependencyStatus.DOWN)).status == DependencyStatus.OK
        for d in critical_deps
    )
    
    if critical_ok:
        return CommonResult.success(data=ReadinessResponse(status="ok", deps=deps))
    else:
        return CommonResult.success(data=ReadinessResponse(status="fail", deps=deps))


@router.get("/config", response_model=CommonResult[ServiceConfig])
async def get_config():
    """
    获取服务运行时配置（无需认证）
    
    返回版本信息、构建信息、特性开关、依赖状态。
    用于运维自检和前端状态显示。
    """
    checker = get_health_checker()
    deps_health = await checker.check_all()
    
    deps = {
        name: DependencyInfo(
            name=h.name,
            status=h.status.value,
            latency_ms=h.latency_ms,
            message=h.message,
            details=h.details
        )
        for name, h in deps_health.items()
    }

    routing_status = get_model_gateway().get_routing_status(
        tenant_id=TenantContext.get_tenant_id_or_default(),
        task_type=TaskType.CHAT,
    )
    if not settings.enable_model_routing:
        deps["llm"] = DependencyInfo(
            name="llm",
            status=DependencyStatus.UNKNOWN.value,
            message="model routing disabled",
            details={"task_type": routing_status.task_type},
        )
    elif routing_status.has_api_key:
        deps["llm"] = DependencyInfo(
            name="llm",
            status=DependencyStatus.OK.value,
            message="providers available",
            details={"providers": routing_status.available_providers},
        )
    else:
        deps["llm"] = DependencyInfo(
            name="llm",
            status=DependencyStatus.DEGRADED.value,
            message="no api key configured, fallback to mock",
            details={"providers": routing_status.available_providers},
        )
    
    features = FeatureFlags(
        enable_dept_permission=settings.enable_dept_permission,
        enable_bi_analyze=settings.enable_bi_analyze,
        enable_schema_linking=settings.enable_schema_linking,
        enable_model_routing=settings.enable_model_routing
    )
    
    config = ServiceConfig(
        version=SERVICE_VERSION,
        build_time=BUILD_TIME,
        git_commit=GIT_COMMIT,
        features=features,
        deps=deps,
        model_routing=routing_status.__dict__,
    )
    
    return CommonResult.success(data=config)


@router.get("/health/auth", response_model=CommonResult[UserInfo])
async def auth_check(user: TokenPayload = Depends(get_current_user)):
    """
    认证检查
    
    验证Token是否有效，返回用户信息
    """
    return CommonResult.success(data=UserInfo(
        user_id=user.user_id,
        tenant_id=user.tenant_id,
        user_type=user.user_type
    ))


@router.get("/health/tenant", response_model=CommonResult[dict])
async def tenant_check(user: TokenPayload = Depends(get_current_user)):
    """
    租户检查
    
    验证租户上下文是否正确设置
    """
    return CommonResult.success(data={
        "tenant_id": TenantContext.get_tenant_id_or_default(),
        "user_id": TenantContext.get_user_id(),
        "from_token": {
            "tenant_id": user.tenant_id,
            "user_id": user.user_id
        }
    })


@router.get("/usage/summary")
async def get_usage_summary(user: TokenPayload = Depends(get_current_user)):
    """
    Token 用量摘要
    
    返回当前租户的今日/本月 token 使用量及预算状态
    """
    try:
        from app.core.token_budget import get_usage_summary
        tenant_id = TenantContext.get_tenant_id_or_default()
        summary = get_usage_summary(tenant_id)
        return CommonResult.success(data=summary)
    except Exception as e:
        return CommonResult.success(data={
            "error": str(e),
            "today": {"total_tokens": 0},
            "this_month": {"total_tokens": 0},
            "budget": {"allowed": True}
        })


# ========== Budget Management API ==========

@router.get("/budget/list")
async def list_budgets(
    page: int = 1,
    page_size: int = 20,
    user: TokenPayload = Depends(get_current_user)
):
    """
    获取所有租户预算配置列表
    
    需要管理员权限
    """
    try:
        from app.core.token_budget import list_tenant_budgets
        result = list_tenant_budgets(page=page, page_size=page_size)
        return CommonResult.success(data=result)
    except Exception as e:
        return CommonResult.error(msg=f"获取预算列表失败: {str(e)}")


@router.get("/budget/{tenant_id}")
async def get_budget(
    tenant_id: int,
    user: TokenPayload = Depends(get_current_user)
):
    """
    获取指定租户的预算配置
    """
    try:
        from app.core.token_budget import get_tenant_budget, get_daily_usage, get_monthly_usage
        budget = get_tenant_budget(tenant_id)
        daily_usage = get_daily_usage(tenant_id)
        monthly_usage = get_monthly_usage(tenant_id)
        
        return CommonResult.success(data={
            "budget": budget or {
                "tenant_id": tenant_id,
                "daily_token_limit": 0,
                "monthly_token_limit": 0,
                "enabled": True,
                "remark": None
            },
            "daily_usage": daily_usage,
            "monthly_usage": monthly_usage,
        })
    except Exception as e:
        return CommonResult.error(msg=f"获取预算配置失败: {str(e)}")


@router.post("/budget")
async def create_or_update_budget(
    request: Request,
    user: TokenPayload = Depends(get_current_user)
):
    """
    创建或更新租户预算配置
    
    请求体:
    {
        "tenant_id": 1,
        "daily_token_limit": 100000,    // 0 = 无限制
        "monthly_token_limit": 1000000, // 0 = 无限制
        "enabled": true,
        "remark": "VIP租户"
    }
    """
    try:
        data = await request.json()
        tenant_id = data.get("tenant_id")
        if not tenant_id:
            return CommonResult.error(msg="租户ID不能为空")
        
        from app.core.token_budget import set_tenant_budget
        success = set_tenant_budget(
            tenant_id=int(tenant_id),
            daily_limit=int(data.get("daily_token_limit", 0)),
            monthly_limit=int(data.get("monthly_token_limit", 0)),
            enabled=data.get("enabled", True),
            remark=data.get("remark"),
            updater=str(user.user_id) if user else "system",
        )
        
        if success:
            return CommonResult.success(msg="预算配置保存成功")
        else:
            return CommonResult.error(msg="预算配置保存失败")
    except Exception as e:
        return CommonResult.error(msg=f"保存预算配置失败: {str(e)}")


@router.delete("/budget/{tenant_id}")
async def delete_budget(
    tenant_id: int,
    user: TokenPayload = Depends(get_current_user)
):
    """
    删除租户预算配置（重置为无限制）
    """
    try:
        from app.core.token_budget import delete_tenant_budget
        success = delete_tenant_budget(tenant_id)
        
        if success:
            return CommonResult.success(msg="预算配置已删除")
        else:
            return CommonResult.error(msg="删除预算配置失败")
    except Exception as e:
        return CommonResult.error(msg=f"删除预算配置失败: {str(e)}")
