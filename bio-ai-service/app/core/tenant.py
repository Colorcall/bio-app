"""
多租户模块

提供租户上下文管理，确保数据隔离
"""

from contextvars import ContextVar
from typing import Optional
from functools import wraps
from fastapi import Request, HTTPException
from starlette.middleware.base import BaseHTTPMiddleware

from .config import settings
from .logging import get_logger
from .response import ErrorCode


# 租户上下文变量（线程/协程安全）
_tenant_id: ContextVar[Optional[int]] = ContextVar("tenant_id", default=None)
_user_id: ContextVar[Optional[int]] = ContextVar("user_id", default=None)


class TenantContext:
    """
    租户上下文管理器
    
    类似Java的TenantContextHolder，使用ContextVar实现线程安全
    """
    
    @staticmethod
    def get_tenant_id() -> int:
        """
        获取当前租户ID
        
        Raises:
            RuntimeError: 如果租户ID未设置
        """
        tid = _tenant_id.get()
        if tid is None:
            raise RuntimeError("租户ID未设置，请确保请求经过TenantMiddleware处理")
        return tid
    
    @staticmethod
    def get_tenant_id_or_default(default: int = 1) -> int:
        """获取当前租户ID，如果未设置则返回默认值"""
        tid = _tenant_id.get()
        return tid if tid is not None else default
    
    @staticmethod
    def set_tenant_id(tenant_id: int):
        """设置当前租户ID"""
        _tenant_id.set(tenant_id)
    
    @staticmethod
    def get_user_id() -> Optional[int]:
        """获取当前用户ID"""
        return _user_id.get()
    
    @staticmethod
    def set_user_id(user_id: int):
        """设置当前用户ID"""
        _user_id.set(user_id)
    
    @staticmethod
    def clear():
        """清除上下文"""
        _tenant_id.set(None)
        _user_id.set(None)


class TenantMiddleware(BaseHTTPMiddleware):
    """
    租户中间件
    
    从Token或Header中提取tenant_id，设置到TenantContext
    优先级: Token > Header > 默认值(1)
    """
    
    async def dispatch(self, request: Request, call_next):
        tenant_id = None
        user_id = None
        logger = get_logger(__name__)
        request_path = request.url.path
        exempt_paths = {
            "/ai-api/v1/health",
            "/ai-api/v1/health/live",
            "/ai-api/v1/health/ready",
            "/ai-api/v1/config",
            "/ai-api/v1/metrics",
            "/ai-api/v1/docs",
            "/ai-api/v1/redoc",
            "/ai-api/v1/openapi.json",
        }
        
        # 1. 优先从已验证的Token获取（更安全）
        if hasattr(request.state, "user") and request.state.user:
            user = request.state.user
            tenant_id = user.tenant_id
            user_id = user.user_id
        
        # 2. 回退到Header（兼容前端直接传递）
        if tenant_id is None:
            header_tenant_id = request.headers.get("tenant-id")
            if header_tenant_id:
                try:
                    tenant_id = int(header_tenant_id)
                except ValueError:
                    pass
            elif settings.enforce_tenant_header and request_path not in exempt_paths:
                raise HTTPException(
                    status_code=400,
                    detail={
                        "code": ErrorCode.AI_TENANT_NOT_FOUND,
                        "msg": "tenant-id 请求头缺失"
                    }
                )
        
        # 3. 使用可配置的默认租户ID
        if tenant_id is None:
            # Strict mode: reject unauthenticated requests instead of using default
            if settings.strict_tenant_mode and request_path not in exempt_paths:
                raise HTTPException(
                    status_code=401,
                    detail={
                        "code": ErrorCode.AI_TENANT_NOT_FOUND,
                        "msg": "严格模式：未认证请求被拒绝"
                    }
                )
            tenant_id = settings.default_tenant_id
            if request_path not in exempt_paths:
                logger.warning(f"Tenant header missing, fallback to default tenant_id={settings.default_tenant_id}")
        
        # 设置上下文
        TenantContext.set_tenant_id(tenant_id)
        if user_id:
            TenantContext.set_user_id(user_id)
        
        try:
            response = await call_next(request)
            return response
        finally:
            # 清理上下文
            TenantContext.clear()


def tenant_required(func):
    """
    装饰器：确保租户ID已设置
    
    用于需要强制租户隔离的函数
    """
    @wraps(func)
    async def wrapper(*args, **kwargs):
        try:
            TenantContext.get_tenant_id()
        except RuntimeError:
            raise HTTPException(
                status_code=400,
                detail={
                    "code": ErrorCode.AI_TENANT_NOT_FOUND,
                    "msg": "租户ID未设置"
                }
            )
        return await func(*args, **kwargs)
    return wrapper


def tenant_isolated(func):
    """
    装饰器：自动注入租户过滤条件
    
    用于向量库操作等需要租户隔离的函数
    自动将tenant_id注入到kwargs["tenant_filter"]
    """
    @wraps(func)
    async def wrapper(*args, **kwargs):
        tenant_id = TenantContext.get_tenant_id_or_default()
        kwargs["tenant_filter"] = {"tenant_id": tenant_id}
        return await func(*args, **kwargs)
    return wrapper


def get_tenant_filter() -> dict:
    """
    获取租户过滤条件
    
    用于向量库查询、数据库查询等场景
    """
    tenant_id = TenantContext.get_tenant_id_or_default()
    return {"tenant_id": tenant_id}
