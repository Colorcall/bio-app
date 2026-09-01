"""
认证模块

从Redis读取Java系统的OAuth2 Access Token进行验证
Token格式: oauth2_access_token:{token}
"""

import os
import json
import redis
from datetime import datetime
from typing import Optional, Union, List
from fastapi import Depends, HTTPException, Request
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from pydantic import BaseModel

from .config import settings
from .response import ErrorCode


# HTTP Bearer 认证
security = HTTPBearer(auto_error=False)


class TokenPayload(BaseModel):
    """Token载荷，与Java OAuth2AccessTokenDO对齐"""
    raw_token: str
    user_id: Optional[int] = None
    tenant_id: Optional[int] = None
    user_type: Optional[int] = None
    user_info: Optional[dict] = None
    scopes: Optional[List[str]] = None
    expires_time: Optional[datetime] = None
    client_id: Optional[str] = None


class OAuth2TokenValidator:
    """
    OAuth2 Token验证器
    
    从Redis读取Java系统存储的Token信息
    Redis Key格式: oauth2_access_token:{token}
    """
    
    def __init__(self, redis_url: str):
        self.redis_client = redis.from_url(redis_url, decode_responses=True)
    
    def _parse_datetime(self, value: Union[str, List[int], int, None]) -> Optional[datetime]:
        """
        解析Java LocalDateTime格式
        
        支持多种格式:
        - 毫秒时间戳: 1765461172109
        - 数组格式: [2024, 12, 10, 17, 30, 0]
        - ISO格式: "2024-12-10T17:30:00"
        """
        if value is None:
            return None
        
        # 毫秒时间戳格式 (Java System.currentTimeMillis())
        if isinstance(value, int):
            try:
                # 毫秒转秒
                return datetime.fromtimestamp(value / 1000)
            except (ValueError, OSError):
                return None
        
        # 数组格式 (Jackson with WRITE_DATES_AS_TIMESTAMPS)
        if isinstance(value, list):
            try:
                # [year, month, day, hour, minute, second, nano]
                while len(value) < 6:
                    value.append(0)
                return datetime(
                    year=value[0],
                    month=value[1],
                    day=value[2],
                    hour=value[3] if len(value) > 3 else 0,
                    minute=value[4] if len(value) > 4 else 0,
                    second=value[5] if len(value) > 5 else 0
                )
            except (ValueError, IndexError):
                return None
        
        # ISO字符串格式
        if isinstance(value, str):
            for fmt in [
                "%Y-%m-%dT%H:%M:%S.%f",
                "%Y-%m-%dT%H:%M:%S",
                "%Y-%m-%d %H:%M:%S",
            ]:
                try:
                    return datetime.strptime(value, fmt)
                except ValueError:
                    continue
        
        return None
    
    def validate(self, access_token: str) -> TokenPayload:
        """
        验证Token
        
        Args:
            access_token: OAuth2 Access Token (UUID格式)
            
        Returns:
            TokenPayload: Token载荷
            
        Raises:
            HTTPException: Token无效或已过期
        """
        # 从Redis读取Token
        redis_key = f"oauth2_access_token:{access_token}"
        token_data_raw = self.redis_client.get(redis_key)
        
        if not token_data_raw:
            raise HTTPException(
                status_code=401,
                detail={
                    "code": ErrorCode.AI_TOKEN_INVALID,
                    "msg": "Token不存在或已过期"
                }
            )
        
        try:
            data = json.loads(token_data_raw)
        except json.JSONDecodeError:
            raise HTTPException(
                status_code=401,
                detail={
                    "code": ErrorCode.AI_TOKEN_INVALID,
                    "msg": "Token数据格式错误"
                }
            )
        
        # 解析过期时间
        expires_time = self._parse_datetime(data.get("expiresTime"))
        
        # 检查是否过期
        if expires_time and expires_time < datetime.now():
            raise HTTPException(
                status_code=401,
                detail={
                    "code": ErrorCode.AI_TOKEN_EXPIRED,
                    "msg": "Token已过期"
                }
            )
        
        # 构建TokenPayload
        return TokenPayload(
            raw_token=access_token,
            user_id=data.get("userId"),
            tenant_id=data.get("tenantId"),
            user_type=data.get("userType"),
            user_info=data.get("userInfo"),
            scopes=data.get("scopes"),
            expires_time=expires_time,
            client_id=data.get("clientId")
        )
    
    def is_connected(self) -> bool:
        """检查Redis连接状态"""
        try:
            self.redis_client.ping()
            return True
        except redis.ConnectionError:
            return False


# 全局Token验证器实例
_token_validator: Optional[OAuth2TokenValidator] = None


def get_token_validator() -> OAuth2TokenValidator:
    """获取Token验证器单例"""
    global _token_validator
    if _token_validator is None:
        _token_validator = OAuth2TokenValidator(settings.oauth_redis_url)
    return _token_validator


async def get_current_user(
    request: Request,
    credentials: Optional[HTTPAuthorizationCredentials] = Depends(security)
) -> TokenPayload:
    """
    获取当前用户（依赖注入）
    
    从请求头 Authorization: Bearer {token} 中提取Token并验证
    """
    if credentials is None:
        raise HTTPException(
            status_code=401,
            detail={
                "code": ErrorCode.UNAUTHORIZED,
                "msg": "未提供认证信息"
            }
        )
    
    token = credentials.credentials
    
    # 验证Token
    validator = get_token_validator()
    payload = validator.validate(token)
    
    # 将用户信息存储到request.state供后续使用
    request.state.user = payload
    
    # Store token in context for permission service
    from contextvars import copy_context
    _current_token.set(token)
    
    # 更新TenantContext（覆盖中间件设置的Header值）
    from .tenant import TenantContext
    if payload.tenant_id:
        TenantContext.set_tenant_id(payload.tenant_id)
    if payload.user_id:
        TenantContext.set_user_id(payload.user_id)
    
    return payload


async def get_optional_user(
    request: Request,
    credentials: Optional[HTTPAuthorizationCredentials] = Depends(security)
) -> Optional[TokenPayload]:
    """
    获取当前用户（可选，不强制认证）
    
    用于支持匿名访问的接口
    """
    if credentials is None:
        return None
    
    try:
        token = credentials.credentials
        validator = get_token_validator()
        payload = validator.validate(token)
        request.state.user = payload
        return payload
    except HTTPException:
        return None


# 类型别名，便于其他模块使用
UserInfo = TokenPayload


# Context variable for current token (set by middleware/dependency)
from contextvars import ContextVar
_current_token: ContextVar[Optional[str]] = ContextVar('current_token', default=None)


def set_current_token(token: str) -> None:
    """Set the current token in context (called by auth dependency)."""
    _current_token.set(token)


def get_current_token() -> Optional[str]:
    """Get the current token from context."""
    return _current_token.get()
