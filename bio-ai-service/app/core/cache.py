"""
Redis缓存层

提供租户隔离的缓存服务，支持 TTL、模式失效。
Redis 不可用时透明降级（cache miss）。

Key 格式: cache:{tenant_id}:{namespace}:{key}
"""

import json
import time
from typing import Any, Optional

import redis

from .config import settings
from .logging import get_logger


logger = get_logger(__name__)

# Default TTLs (seconds)
TTL_SCHEMA = 300       # 5 min — datasource schema
TTL_MODEL_CONFIG = 600 # 10 min — model config
TTL_PERMISSION = 30    # 30 sec — permission


class TenantCache:
    """
    Tenant-isolated Redis cache with graceful degradation.
    
    If Redis is unreachable, all operations are no-ops (cache miss).
    """
    
    def __init__(self, redis_url: Optional[str] = None, key_prefix: str = "cache"):
        self._redis_url = redis_url or settings.oauth_redis_url
        self._prefix = key_prefix
        self._client: Optional[redis.Redis] = None
        self._available: bool = True
        self._last_check: float = 0.0
        self._check_interval: float = 30.0
    
    def _get_client(self) -> Optional[redis.Redis]:
        """Lazy-init Redis client with reconnect backoff."""
        now = time.time()
        if not self._available and (now - self._last_check) < self._check_interval:
            return None
        
        if self._client is None:
            try:
                self._client = redis.from_url(self._redis_url, decode_responses=True)
                self._client.ping()
                self._available = True
            except Exception:
                self._available = False
                self._last_check = now
                self._client = None
                return None
        
        if not self._available:
            try:
                self._client.ping()
                self._available = True
                logger.info("Cache reconnected to Redis")
            except Exception:
                self._last_check = now
                return None
        
        return self._client
    
    def _build_key(self, tenant_id: int, namespace: str, key: str) -> str:
        return f"{self._prefix}:{tenant_id}:{namespace}:{key}"
    
    def get(self, tenant_id: int, namespace: str, key: str) -> Optional[Any]:
        """
        Get a cached value.
        
        Returns None on cache miss or Redis failure.
        """
        r = self._get_client()
        if r is None:
            return None
        
        full_key = self._build_key(tenant_id, namespace, key)
        try:
            raw = r.get(full_key)
            if raw is None:
                return None
            return json.loads(raw)
        except Exception as e:
            logger.debug(f"Cache get failed for {full_key}: {e}")
            return None
    
    def set(self, tenant_id: int, namespace: str, key: str, value: Any, ttl: int = 300) -> bool:
        """
        Set a cached value with TTL.
        
        Returns True on success, False on failure.
        """
        r = self._get_client()
        if r is None:
            return False
        
        full_key = self._build_key(tenant_id, namespace, key)
        try:
            r.setex(full_key, ttl, json.dumps(value, default=str))
            return True
        except Exception as e:
            logger.debug(f"Cache set failed for {full_key}: {e}")
            return False
    
    def delete(self, tenant_id: int, namespace: str, key: str) -> bool:
        """Delete a specific key."""
        r = self._get_client()
        if r is None:
            return False
        
        full_key = self._build_key(tenant_id, namespace, key)
        try:
            r.delete(full_key)
            return True
        except Exception as e:
            logger.debug(f"Cache delete failed for {full_key}: {e}")
            return False
    
    def invalidate(self, tenant_id: int, namespace: str) -> int:
        """
        Invalidate all keys for a tenant + namespace.
        
        Returns number of keys deleted, or 0 on failure.
        """
        r = self._get_client()
        if r is None:
            return 0
        
        pattern = self._build_key(tenant_id, namespace, "*")
        try:
            keys = list(r.scan_iter(match=pattern, count=200))
            if keys:
                return r.delete(*keys)
            return 0
        except Exception as e:
            logger.debug(f"Cache invalidate failed for {pattern}: {e}")
            return 0
    
    def is_available(self) -> bool:
        """Check if Redis is reachable."""
        return self._get_client() is not None


# ====== Global instance ======

_cache: Optional[TenantCache] = None


def get_cache() -> TenantCache:
    """Get or create the global tenant cache."""
    global _cache
    if _cache is None:
        _cache = TenantCache()
    return _cache
