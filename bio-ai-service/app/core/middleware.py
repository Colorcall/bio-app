"""
中间件模块

包含限流、请求日志、追踪等中间件
"""

import time
import uuid
from collections import defaultdict
from datetime import datetime
from typing import Callable, Dict, Optional

import redis
from fastapi import Request, Response, HTTPException
from starlette.middleware.base import BaseHTTPMiddleware

from .logging import TraceContext, get_logger
from .metrics import REQUEST_COUNT, REQUEST_LATENCY, ACTIVE_REQUESTS, track_error
from .response import CommonResult, ErrorCode


logger = get_logger(__name__)


class RequestLoggingMiddleware(BaseHTTPMiddleware):
    """
    请求日志中间件
    
    记录请求开始/结束、耗时、状态码等信息
    """
    
    async def dispatch(self, request: Request, call_next: Callable) -> Response:
        # 生成或提取追踪ID
        trace_id = request.headers.get("X-Trace-ID") or str(uuid.uuid4())[:8]
        TraceContext.set_trace_id(trace_id)
        
        # 记录请求开始
        start_time = time.perf_counter()
        endpoint = f"{request.method} {request.url.path}"
        
        # 增加活跃请求计数
        ACTIVE_REQUESTS.labels(endpoint=request.url.path).inc()
        
        logger.info(f"Request started: {endpoint}", extra={
            "client_ip": request.client.host if request.client else "-",
            "user_agent": request.headers.get("User-Agent", "-")[:100]
        })
        
        try:
            response = await call_next(request)
            
            # 计算耗时
            duration = time.perf_counter() - start_time
            
            # 记录指标
            REQUEST_COUNT.labels(
                method=request.method,
                endpoint=request.url.path,
                status_code=response.status_code
            ).inc()
            REQUEST_LATENCY.labels(
                method=request.method,
                endpoint=request.url.path
            ).observe(duration)
            
            # 记录请求完成
            logger.info(f"Request completed: {endpoint}", extra={
                "status_code": response.status_code,
                "duration_ms": round(duration * 1000, 2)
            })
            
            # 添加追踪ID到响应头
            response.headers["X-Trace-ID"] = trace_id
            
            return response
            
        except Exception as e:
            duration = time.perf_counter() - start_time
            track_error(type(e).__name__, request.url.path)
            
            logger.error(f"Request failed: {endpoint}", extra={
                "error": str(e),
                "duration_ms": round(duration * 1000, 2)
            }, exc_info=True)
            raise
            
        finally:
            # 减少活跃请求计数
            ACTIVE_REQUESTS.labels(endpoint=request.url.path).dec()
            TraceContext.clear()


class RateLimitMiddleware(BaseHTTPMiddleware):
    """
    限流中间件
    
    基于 Redis 滑动窗口的请求频率限制。
    Redis 不可用时自动回退到内存限流。
    Key 格式: ratelimit:{tenant_id}:{user_id} 或 ratelimit:ip:{client_ip}
    """
    
    # Paths exempt from rate limiting
    EXEMPT_PATHS = {"/ai-api/v1/health", "/ai-api/v1/health/live", "/ai-api/v1/health/ready", "/ai-api/v1/metrics", "/"}
    
    def __init__(self, app, requests_per_minute: int = 60, burst: int = 10):
        super().__init__(app)
        self.requests_per_minute = requests_per_minute
        self.burst = burst
        self.window_size = 60  # 1-minute window
        
        # Redis client (lazy init)
        self._redis: Optional[redis.Redis] = None
        self._redis_available: bool = True
        self._redis_last_check: float = 0.0
        self._redis_check_interval: float = 30.0  # retry every 30s when down
        
        # In-memory fallback: {client_key: [timestamp, ...]}
        self._mem_requests: Dict[str, list] = defaultdict(list)
    
    def _get_redis(self) -> Optional[redis.Redis]:
        """Get or create Redis client, with reconnect logic."""
        now = time.time()
        if not self._redis_available and (now - self._redis_last_check) < self._redis_check_interval:
            return None
        
        if self._redis is None:
            try:
                from .config import settings
                self._redis = redis.from_url(
                    settings.oauth_redis_url,
                    decode_responses=True,
                    socket_timeout=2.0,
                    socket_connect_timeout=2.0,
                )
                self._redis.ping()
                self._redis_available = True
            except Exception:
                self._redis_available = False
                self._redis_last_check = now
                self._redis = None
                return None
        
        # Quick liveness check if previously failed
        if not self._redis_available:
            try:
                self._redis.ping()
                self._redis_available = True
                logger.info("Rate limiter reconnected to Redis")
            except Exception:
                self._redis_last_check = now
                return None
        
        return self._redis
    
    def _get_client_key(self, request: Request) -> str:
        """Build tenant-aware rate limit key."""
        # Prefer tenant_id + user_id (authenticated users)
        tenant_id = getattr(request.state, "tenant_id", None)
        if hasattr(request.state, "user") and request.state.user:
            user_id = request.state.user.user_id
            tid = tenant_id or getattr(request.state.user, "tenant_id", 0)
            return f"ratelimit:{tid}:{user_id}"
        
        # Fallback to IP
        client_ip = request.client.host if request.client else "unknown"
        return f"ratelimit:ip:{client_ip}"
    
    def _check_redis(self, client_key: str, now: float) -> tuple:
        """Redis sliding window check. Returns (current_count, remaining, retry_after)."""
        r = self._get_redis()
        if r is None:
            raise RuntimeError("Redis unavailable")
        
        window_start = now - self.window_size
        pipe = r.pipeline()
        # Remove expired entries
        pipe.zremrangebyscore(client_key, "-inf", window_start)
        # Add current request
        pipe.zadd(client_key, {f"{now}:{uuid.uuid4().hex[:8]}": now})
        # Count requests in window
        pipe.zcard(client_key)
        # Set TTL to auto-cleanup
        pipe.expire(client_key, self.window_size + 1)
        results = pipe.execute()
        
        current_count = results[2]  # zcard result
        remaining = max(0, self.requests_per_minute - current_count)
        
        retry_after = 0
        if current_count > self.requests_per_minute:
            # Find oldest entry to calculate retry_after
            oldest_entries = r.zrangebyscore(client_key, "-inf", "+inf", start=0, num=1, withscores=True)
            if oldest_entries:
                oldest_ts = oldest_entries[0][1]
                retry_after = int(self.window_size - (now - oldest_ts)) + 1
            else:
                retry_after = self.window_size
        
        return current_count, remaining, retry_after
    
    def _check_memory(self, client_key: str, now: float) -> tuple:
        """In-memory fallback sliding window. Returns (current_count, remaining, retry_after)."""
        cutoff = now - self.window_size
        # Cleanup old entries
        self._mem_requests[client_key] = [ts for ts in self._mem_requests[client_key] if ts > cutoff]
        
        current_count = len(self._mem_requests[client_key])
        remaining = max(0, self.requests_per_minute - current_count - 1)
        
        retry_after = 0
        if current_count >= self.requests_per_minute:
            oldest = self._mem_requests[client_key][0] if self._mem_requests[client_key] else now
            retry_after = int(self.window_size - (now - oldest)) + 1
        else:
            self._mem_requests[client_key].append(now)
        
        return current_count, remaining, retry_after
    
    async def dispatch(self, request: Request, call_next: Callable) -> Response:
        # Skip exempt paths
        if request.url.path in self.EXEMPT_PATHS:
            return await call_next(request)
        
        client_key = self._get_client_key(request)
        now = time.time()
        
        # Try Redis first, fallback to memory
        try:
            current_count, remaining, retry_after = self._check_redis(client_key, now)
        except Exception:
            current_count, remaining, retry_after = self._check_memory(client_key, now)
        
        # Reject if over limit
        if current_count > self.requests_per_minute:
            logger.warning(f"Rate limit exceeded for {client_key}")
            raise HTTPException(
                status_code=429,
                detail={
                    "code": ErrorCode.TOO_MANY_REQUESTS,
                    "msg": f"请求过于频繁，请在 {retry_after} 秒后重试"
                },
                headers={"Retry-After": str(max(1, retry_after))}
            )
        
        # Execute request and add rate-limit headers
        response = await call_next(request)
        response.headers["X-RateLimit-Limit"] = str(self.requests_per_minute)
        response.headers["X-RateLimit-Remaining"] = str(remaining)
        response.headers["X-RateLimit-Reset"] = str(int(now) + self.window_size)
        
        return response


class RequestTimeoutMiddleware(BaseHTTPMiddleware):
    """
    请求超时中间件
    
    Enforces a maximum request duration. Configurable per-path overrides.
    Default: 120s for streaming endpoints, 60s for others.
    """
    
    # Paths with longer timeouts (streaming, document processing)
    # Order: longest prefix first for correct matching
    LONG_TIMEOUT_PATHS = [
        ("/ai-api/v1/chat/stream", 180),
        ("/ai-api/v1/agent/chat", 180),
        ("/ai-api/v1/knowledge-bases", 120),
        ("/ai-api/v1/chat", 120),
    ]
    
    # Paths exempt from timeout enforcement
    EXEMPT_PATHS = {"/ai-api/v1/health", "/ai-api/v1/health/live", "/ai-api/v1/health/ready", "/ai-api/v1/metrics", "/"}
    
    def __init__(self, app, default_timeout: float = 60.0):
        super().__init__(app)
        self.default_timeout = default_timeout
    
    def _get_timeout(self, path: str) -> Optional[float]:
        """Get timeout for a path. Returns None for exempt paths."""
        if path in self.EXEMPT_PATHS:
            return None
        
        # Check prefix matches for longer timeout paths (longest prefix first)
        for prefix, timeout in self.LONG_TIMEOUT_PATHS:
            if path.startswith(prefix):
                return timeout
        
        return self.default_timeout
    
    async def dispatch(self, request: Request, call_next: Callable) -> Response:
        import asyncio
        
        timeout = self._get_timeout(request.url.path)
        if timeout is None:
            return await call_next(request)
        
        try:
            return await asyncio.wait_for(call_next(request), timeout=timeout)
        except asyncio.TimeoutError:
            logger.warning(
                f"Request timeout ({timeout}s) for {request.method} {request.url.path}",
                extra={"timeout": timeout}
            )
            from starlette.responses import JSONResponse
            return JSONResponse(
                status_code=504,
                content={
                    "code": ErrorCode.INTERNAL_ERROR,
                    "msg": f"请求处理超时（{timeout}秒），请稍后重试或简化请求",
                    "data": None
                }
            )


class CORSDebugMiddleware(BaseHTTPMiddleware):
    """
    CORS调试中间件（仅用于开发环境）
    
    记录跨域请求详情
    """
    
    async def dispatch(self, request: Request, call_next: Callable) -> Response:
        origin = request.headers.get("Origin")
        
        if origin:
            logger.debug(f"CORS request from {origin}", extra={
                "method": request.method,
                "path": request.url.path
            })
        
        response = await call_next(request)
        return response
