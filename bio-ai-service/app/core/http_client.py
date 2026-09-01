"""
HTTP客户端模块

封装httpx，提供重试、超时、熔断等可靠性机制
"""

import time
import logging
from typing import Optional, Dict, Any, Callable
from enum import Enum
from functools import wraps
from dataclasses import dataclass, field

import httpx
from tenacity import (
    retry,
    stop_after_attempt,
    wait_exponential,
    retry_if_exception_type,
    before_sleep_log
)

from .config import settings
from .metrics import track_java_api, track_llm_call
from .logging import get_logger


logger = get_logger(__name__)


# ====== 熔断器状态 ======

class CircuitState(Enum):
    CLOSED = "closed"      # 正常状态
    OPEN = "open"          # 熔断状态
    HALF_OPEN = "half_open"  # 半开状态


@dataclass
class CircuitBreaker:
    """
    熔断器
    
    当连续失败次数达到阈值时，进入熔断状态，拒绝请求一段时间
    """
    name: str
    failure_threshold: int = 5          # 失败阈值
    recovery_timeout: float = 30.0      # 熔断恢复时间（秒）
    half_open_max_calls: int = 3        # 半开状态最大尝试次数
    
    state: CircuitState = field(default=CircuitState.CLOSED)
    failure_count: int = field(default=0)
    last_failure_time: float = field(default=0.0)
    half_open_calls: int = field(default=0)
    
    def record_success(self):
        """记录成功"""
        self.failure_count = 0
        if self.state == CircuitState.HALF_OPEN:
            self.state = CircuitState.CLOSED
            logger.info(f"Circuit breaker [{self.name}] closed")
    
    def record_failure(self):
        """记录失败"""
        self.failure_count += 1
        self.last_failure_time = time.time()
        
        if self.failure_count >= self.failure_threshold:
            self.state = CircuitState.OPEN
            logger.warning(f"Circuit breaker [{self.name}] opened after {self.failure_count} failures")
    
    def can_execute(self) -> bool:
        """检查是否可以执行"""
        if self.state == CircuitState.CLOSED:
            return True
        
        if self.state == CircuitState.OPEN:
            # 检查是否可以进入半开状态
            if time.time() - self.last_failure_time > self.recovery_timeout:
                self.state = CircuitState.HALF_OPEN
                self.half_open_calls = 0
                logger.info(f"Circuit breaker [{self.name}] half-open")
                return True
            return False
        
        if self.state == CircuitState.HALF_OPEN:
            if self.half_open_calls < self.half_open_max_calls:
                self.half_open_calls += 1
                return True
            return False
        
        return False
    
    def get_state(self) -> Dict[str, Any]:
        """获取熔断器状态"""
        return {
            "name": self.name,
            "state": self.state.value,
            "failure_count": self.failure_count,
            "last_failure_time": self.last_failure_time
        }


# 全局熔断器实例
_circuit_breakers: Dict[str, CircuitBreaker] = {}


def get_circuit_breaker(name: str, **kwargs) -> CircuitBreaker:
    """获取或创建熔断器"""
    if name not in _circuit_breakers:
        _circuit_breakers[name] = CircuitBreaker(name=name, **kwargs)
    return _circuit_breakers[name]


def with_circuit_breaker(breaker_name: str):
    """
    熔断器装饰器
    """
    def decorator(func: Callable):
        @wraps(func)
        async def wrapper(*args, **kwargs):
            breaker = get_circuit_breaker(breaker_name)
            
            if not breaker.can_execute():
                raise CircuitOpenError(f"Circuit breaker [{breaker_name}] is open")
            
            try:
                result = await func(*args, **kwargs)
                breaker.record_success()
                return result
            except Exception as e:
                breaker.record_failure()
                raise
        
        return wrapper
    return decorator


class CircuitOpenError(Exception):
    """熔断器打开异常"""
    pass


# ====== 重试配置 ======

def create_retry_decorator(
    max_attempts: int = 3,
    min_wait: float = 1.0,
    max_wait: float = 10.0,
    retry_exceptions: tuple = (httpx.TimeoutException, httpx.ConnectError)
):
    """创建重试装饰器"""
    return retry(
        stop=stop_after_attempt(max_attempts),
        wait=wait_exponential(multiplier=1, min=min_wait, max=max_wait),
        retry=retry_if_exception_type(retry_exceptions),
        before_sleep=before_sleep_log(logger, logging.WARNING)
    )


# ====== HTTP客户端 ======

class BaseHttpClient:
    """HTTP客户端基类"""
    
    def __init__(
        self,
        base_url: str,
        timeout: float = 30.0,
        headers: Optional[Dict[str, str]] = None
    ):
        self.base_url = base_url.rstrip("/")
        self.timeout = timeout
        self.default_headers = headers or {}
        
        self._client: Optional[httpx.AsyncClient] = None
    
    async def _get_client(self) -> httpx.AsyncClient:
        """获取或创建HTTP客户端"""
        if self._client is None or self._client.is_closed:
            self._client = httpx.AsyncClient(
                base_url=self.base_url,
                timeout=httpx.Timeout(self.timeout),
                headers=self.default_headers
            )
        return self._client
    
    async def close(self):
        """关闭客户端"""
        if self._client and not self._client.is_closed:
            await self._client.aclose()
    
    async def request(
        self,
        method: str,
        path: str,
        **kwargs
    ) -> httpx.Response:
        """发送请求"""
        client = await self._get_client()
        start_time = time.perf_counter()
        
        try:
            response = await client.request(method, path, **kwargs)
            response.raise_for_status()
            return response
        finally:
            duration = time.perf_counter() - start_time
            logger.debug(f"{method} {path} took {duration:.3f}s")
    
    async def get(self, path: str, **kwargs) -> httpx.Response:
        return await self.request("GET", path, **kwargs)
    
    async def post(self, path: str, **kwargs) -> httpx.Response:
        return await self.request("POST", path, **kwargs)
    
    async def put(self, path: str, **kwargs) -> httpx.Response:
        return await self.request("PUT", path, **kwargs)
    
    async def delete(self, path: str, **kwargs) -> httpx.Response:
        return await self.request("DELETE", path, **kwargs)


class JavaApiClient(BaseHttpClient):
    """
    Java后端API客户端
    
    自动携带认证信息和租户ID
    """
    
    def __init__(self):
        super().__init__(
            base_url=settings.java_api_base,
            timeout=10.0
        )
        self._breaker = get_circuit_breaker("java_api", failure_threshold=5, recovery_timeout=30)
    
    async def request(
        self,
        method: str,
        path: str,
        token: Optional[str] = None,
        tenant_id: Optional[int] = None,
        **kwargs
    ) -> httpx.Response:
        """发送请求到Java后端"""
        
        # 检查熔断器
        if not self._breaker.can_execute():
            raise CircuitOpenError("Java API circuit breaker is open")
        
        # 构建请求头
        headers = kwargs.pop("headers", {})
        if token:
            headers["Authorization"] = f"Bearer {token}"
        if tenant_id:
            headers["tenant-id"] = str(tenant_id)
        
        # Phase 3: Propagate trace_id to Java backend
        try:
            from .logging import TraceContext
            trace_id = TraceContext.get_trace_id()
            if trace_id:
                headers["X-Trace-ID"] = trace_id
        except Exception:
            pass
        
        start_time = time.perf_counter()
        status = "success"
        
        try:
            response = await super().request(method, path, headers=headers, **kwargs)
            self._breaker.record_success()
            return response
        except Exception as e:
            status = "error"
            self._breaker.record_failure()
            raise
        finally:
            duration = time.perf_counter() - start_time
            track_java_api(path, status, duration)
    
    @create_retry_decorator(max_attempts=3)
    async def get_with_retry(self, path: str, **kwargs) -> httpx.Response:
        """带重试的GET请求"""
        return await self.get(path, **kwargs)
    
    @create_retry_decorator(max_attempts=2)
    async def post_with_retry(self, path: str, **kwargs) -> httpx.Response:
        """带重试的POST请求"""
        return await self.post(path, **kwargs)


class LLMApiClient(BaseHttpClient):
    """
    LLM API客户端
    
    支持DeepSeek、Qwen等模型
    """
    
    def __init__(self, provider: str = "deepseek"):
        self.provider = provider
        
        if provider == "deepseek":
            base_url = settings.deepseek_api_base
            api_key = settings.deepseek_api_key
        else:
            base_url = "https://dashscope.aliyuncs.com/api/v1"
            api_key = settings.qwen_api_key
        
        super().__init__(
            base_url=base_url,
            timeout=60.0,
            headers={
                "Authorization": f"Bearer {api_key}" if api_key else "",
                "Content-Type": "application/json"
            }
        )
        
        self._breaker = get_circuit_breaker(f"llm_{provider}", failure_threshold=3, recovery_timeout=60)
    
    async def chat_completion(
        self,
        messages: list,
        model: str = "deepseek-chat",
        temperature: float = 0.7,
        max_tokens: int = 2048,
        stream: bool = False
    ) -> Dict[str, Any]:
        """发送聊天请求"""
        
        if not self._breaker.can_execute():
            raise CircuitOpenError(f"LLM {self.provider} circuit breaker is open")
        
        start_time = time.perf_counter()
        status = "success"
        prompt_tokens = 0
        completion_tokens = 0
        
        try:
            response = await self.post(
                "/chat/completions",
                json={
                    "model": model,
                    "messages": messages,
                    "temperature": temperature,
                    "max_tokens": max_tokens,
                    "stream": stream
                }
            )
            
            result = response.json()
            self._breaker.record_success()
            
            # 提取token使用量
            usage = result.get("usage", {})
            prompt_tokens = usage.get("prompt_tokens", 0)
            completion_tokens = usage.get("completion_tokens", 0)
            
            return result
            
        except Exception as e:
            status = "error"
            self._breaker.record_failure()
            raise
        finally:
            duration = time.perf_counter() - start_time
            track_llm_call(self.provider, model, status, duration, prompt_tokens, completion_tokens)


# ====== 全局客户端实例 ======

_java_client: Optional[JavaApiClient] = None
_llm_clients: Dict[str, LLMApiClient] = {}


def get_java_client() -> JavaApiClient:
    """获取Java API客户端"""
    global _java_client
    if _java_client is None:
        _java_client = JavaApiClient()
    return _java_client


def get_llm_client(provider: str = "deepseek") -> LLMApiClient:
    """获取LLM客户端"""
    if provider not in _llm_clients:
        _llm_clients[provider] = LLMApiClient(provider)
    return _llm_clients[provider]


async def close_all_clients():
    """关闭所有客户端"""
    global _java_client
    
    if _java_client:
        await _java_client.close()
        _java_client = None
    
    for client in _llm_clients.values():
        await client.close()
    _llm_clients.clear()
