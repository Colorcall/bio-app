"""
LLM调用模块

支持多模型、流式输出、自动降级
"""

import json
import asyncio
from typing import AsyncGenerator, Optional, List, Dict, Any
from abc import ABC, abstractmethod
from dataclasses import dataclass, field

import httpx

from app.core.logging import get_logger
from app.core.config import settings
from app.core.metrics import track_llm_call
from app.core.http_client import get_circuit_breaker, CircuitOpenError


logger = get_logger(__name__)


@dataclass
class LLMResponse:
    """LLM响应"""
    content: str
    model: str
    usage: Dict[str, int] = field(default_factory=dict)
    finish_reason: str = "stop"


class BaseLLM(ABC):
    """LLM基类"""
    
    @abstractmethod
    async def generate(
        self,
        messages: List[Dict[str, str]],
        temperature: float = 0.7,
        max_tokens: int = 2048,
        response_format: Optional[Dict[str, Any]] = None,
    ) -> LLMResponse:
        """生成响应
        
        Args:
            messages: 消息列表
            temperature: 温度
            max_tokens: 最大token数
            response_format: OpenAI结构化输出格式，例如:
                {"type": "json_object"} 或
                {"type": "json_schema", "json_schema": {"name": "...", "schema": {...}}}
        """
        pass
    
    @abstractmethod
    async def generate_stream(
        self,
        messages: List[Dict[str, str]],
        temperature: float = 0.7,
        max_tokens: int = 2048
    ) -> AsyncGenerator[str, None]:
        """流式生成响应"""
        pass


class OpenAICompatibleLLM(BaseLLM):
    """
    OpenAI兼容的LLM
    
    支持DeepSeek、Qwen等兼容OpenAI API的服务
    """
    
    def __init__(
        self,
        api_key: str,
        api_base: str,
        model: str,
        provider: str = "openai"
    ):
        def _normalize_api_base(base: str, provider_name: str) -> str:
            base = (base or "").strip().rstrip("/")
            # OpenAI-compatible providers generally expose /v1/chat/completions
            # If caller provided host-only URL, append /v1.
            if provider_name in {"deepseek", "openai"}:
                if base.endswith("/v1"):
                    return base
                if base.startswith("https://") or base.startswith("http://"):
                    # Only append when there's no explicit path like /compatible-mode/v1
                    # (e.g. DeepSeek expects /v1)
                    if "/" not in base.replace("https://", "").replace("http://", ""):
                        return f"{base}/v1"
                    # If base already contains a path but not /v1, don't guess
                    return base
            return base

        self.api_key = api_key
        self.api_base = _normalize_api_base(api_base, provider)
        self.model = model
        self.provider = provider
        self.timeout = 300.0
        
        # 熔断器
        self._breaker = get_circuit_breaker(
            f"llm_{provider}",
            failure_threshold=3,
            recovery_timeout=60
        )
    
    async def generate(
        self,
        messages: List[Dict[str, str]],
        temperature: float = 0.7,
        max_tokens: int = 2048,
        response_format: Optional[Dict[str, Any]] = None,
    ) -> LLMResponse:
        """生成响应"""
        import time
        
        if not self._breaker.can_execute():
            raise CircuitOpenError(f"LLM {self.provider} circuit breaker is open")
        
        start_time = time.perf_counter()
        status = "success"
        prompt_tokens = 0
        completion_tokens = 0
        
        try:
            request_body = {
                "model": self.model,
                "messages": messages,
                "temperature": temperature,
                "max_tokens": max_tokens,
                "stream": False
            }
            if response_format:
                request_body["response_format"] = response_format
            
            async with httpx.AsyncClient(timeout=self.timeout, trust_env=False) as client:
                response = await client.post(
                    f"{self.api_base}/chat/completions",
                    headers={
                        "Authorization": f"Bearer {self.api_key}",
                        "Content-Type": "application/json"
                    },
                    json=request_body
                )
                response.raise_for_status()
                data = response.json()
            
            self._breaker.record_success()
            
            # 解析响应
            choice = data["choices"][0]
            usage = data.get("usage", {})
            prompt_tokens = usage.get("prompt_tokens", 0)
            completion_tokens = usage.get("completion_tokens", 0)
            
            return LLMResponse(
                content=choice["message"]["content"],
                model=self.model,
                usage=usage,
                finish_reason=choice.get("finish_reason", "stop")
            )
            
        except Exception as e:
            status = "error"
            self._breaker.record_failure()
            logger.exception(
                "LLM generate error (provider=%s, model=%s, api_base=%s): %s",
                self.provider,
                self.model,
                self.api_base,
                e,
            )
            raise
        finally:
            duration = time.perf_counter() - start_time
            track_llm_call(self.provider, self.model, status, duration, prompt_tokens, completion_tokens)
    
    async def generate_stream(
        self,
        messages: List[Dict[str, str]],
        temperature: float = 0.7,
        max_tokens: int = 2048
    ) -> AsyncGenerator[str, None]:
        """流式生成响应"""
        import time
        
        if not self._breaker.can_execute():
            raise CircuitOpenError(f"LLM {self.provider} circuit breaker is open")
        
        start_time = time.perf_counter()
        status = "success"
        
        try:
            async with httpx.AsyncClient(timeout=self.timeout, trust_env=False) as client:
                async with client.stream(
                    "POST",
                    f"{self.api_base}/chat/completions",
                    headers={
                        "Authorization": f"Bearer {self.api_key}",
                        "Content-Type": "application/json"
                    },
                    json={
                        "model": self.model,
                        "messages": messages,
                        "temperature": temperature,
                        "max_tokens": max_tokens,
                        "stream": True
                    }
                ) as response:
                    response.raise_for_status()
                    
                    async for line in response.aiter_lines():
                        if line.startswith("data: "):
                            data_str = line[6:]
                            if data_str == "[DONE]":
                                break
                            
                            try:
                                data = json.loads(data_str)
                                delta = data["choices"][0].get("delta", {})
                                content = delta.get("content", "")
                                if content:
                                    yield content
                            except json.JSONDecodeError:
                                continue
            
            self._breaker.record_success()
            
        except Exception as e:
            status = "error"
            self._breaker.record_failure()
            logger.exception(
                "LLM stream error (provider=%s, model=%s, api_base=%s): %s",
                self.provider,
                self.model,
                self.api_base,
                e,
            )
            raise
        finally:
            duration = time.perf_counter() - start_time
            track_llm_call(self.provider, self.model, status, duration, 0, 0)


class MockLLM(BaseLLM):
    """
    模拟LLM
    
    用于测试，不依赖外部API
    """
    
    def __init__(self):
        self.model = "mock-model"
    
    async def generate(
        self,
        messages: List[Dict[str, str]],
        temperature: float = 0.7,
        max_tokens: int = 2048,
        response_format: Optional[Dict[str, Any]] = None,
    ) -> LLMResponse:
        """生成模拟响应"""
        user_message = messages[-1]["content"] if messages else ""
        
        response = f"这是对「{user_message[:50]}...」的模拟回复。\n\n"
        response += "在实际部署时，这里会返回真实的LLM响应。"
        
        return LLMResponse(
            content=response,
            model=self.model,
            usage={"prompt_tokens": 100, "completion_tokens": 50, "total_tokens": 150}
        )
    
    async def generate_stream(
        self,
        messages: List[Dict[str, str]],
        temperature: float = 0.7,
        max_tokens: int = 2048
    ) -> AsyncGenerator[str, None]:
        """流式生成模拟响应"""
        user_message = messages[-1]["content"] if messages else ""
        
        response = f"这是对「{user_message[:50]}」的模拟流式回复。\n\n"
        response += "在实际部署时，这里会返回真实的LLM流式响应。"
        
        for char in response:
            yield char
            await asyncio.sleep(0.02)


def _get_api_keys_from_db(tenant_id: int = 1) -> List[Dict[str, Any]]:
    """从数据库获取API Keys"""
    try:
        from app.api.v1.db_service import db_get_api_keys
        keys = db_get_api_keys(tenant_id)
        logger.info(f"Loaded {len(keys)} API keys from database for tenant {tenant_id}")
        for key in keys:
            logger.info(f"  - Provider: {key.get('provider')}, Status: {key.get('status')}, Has API Key: {bool(key.get('api_key'))}")
        return keys
    except Exception as e:
        logger.warning(f"Failed to get API keys from database: {e}")
        import traceback
        logger.warning(traceback.format_exc())
        return []


# Provider配置
_PROVIDER_CONFIG = {
    "deepseek": {
        "base_url": "https://api.deepseek.com",
        "default_model": "deepseek-chat"
    },
    "qwen": {
        "base_url": "https://dashscope.aliyuncs.com/compatible-mode/v1",
        "default_model": "qwen-turbo"
    },
    "openai": {
        "base_url": "https://api.openai.com/v1",
        "default_model": "gpt-3.5-turbo"
    }
}


class LLMManager:
    """
    LLM管理器
    
    支持多模型优先级和自动降级
    从数据库加载API Keys
    """
    
    def __init__(self, tenant_id: int = 1):
        self._tenant_id = tenant_id
        self._llms: Dict[str, BaseLLM] = {}
        self._priority: List[str] = []
        self._init_llms()
    
    def _init_llms(self):
        """从数据库初始化LLM实例"""
        # 从数据库获取API Keys
        api_keys = _get_api_keys_from_db(self._tenant_id)
        
        for key_data in api_keys:
            if key_data.get("status") != "active":
                continue
            
            provider = key_data.get("provider", "").lower()
            api_key = key_data.get("api_key")
            base_url = key_data.get("base_url")
            available_models = key_data.get("available_models", [])
            
            if not api_key or not provider:
                continue
            
            # 获取provider配置
            config = _PROVIDER_CONFIG.get(provider, {})
            if not base_url:
                base_url = config.get("base_url", "")
            
            # 使用第一个可用模型，或默认模型
            model = available_models[0] if available_models else config.get("default_model", f"{provider}-chat")
            
            if base_url and api_key:
                self._llms[provider] = OpenAICompatibleLLM(
                    api_key=api_key,
                    api_base=base_url,
                    model=model,
                    provider=provider
                )
                self._priority.append(provider)
                logger.info(f"Loaded LLM from database: {provider} with model {model}")
        
        # 从settings加载备用配置
        if "deepseek" not in self._llms and settings.deepseek_api_key:
            self._llms["deepseek"] = OpenAICompatibleLLM(
                api_key=settings.deepseek_api_key,
                api_base=settings.deepseek_api_base,
                model="deepseek-chat",
                provider="deepseek"
            )
            self._priority.append("deepseek")
            logger.info("Loaded DeepSeek from settings")
        
        if "qwen" not in self._llms and settings.qwen_api_key:
            self._llms["qwen"] = OpenAICompatibleLLM(
                api_key=settings.qwen_api_key,
                api_base="https://dashscope.aliyuncs.com/compatible-mode/v1",
                model="qwen-turbo",
                provider="qwen"
            )
            self._priority.append("qwen")
            logger.info("Loaded Qwen from settings")
        
        # Mock (兜底)
        self._llms["mock"] = MockLLM()
        self._priority.append("mock")
        
        logger.info(f"Initialized LLMs: {list(self._llms.keys())}, priority: {self._priority}")
    
    def reload(self, tenant_id: int = None):
        """重新加载LLM配置"""
        if tenant_id:
            self._tenant_id = tenant_id
        self._llms.clear()
        self._priority.clear()
        self._init_llms()
    
    def get_llm(self, provider: str = None) -> BaseLLM:
        """获取LLM"""
        if provider and provider in self._llms:
            return self._llms[provider]
        
        # 返回第一个可用的LLM
        for name in self._priority:
            return self._llms[name]
        
        return self._llms["mock"]
    
    async def generate_with_fallback(
        self,
        messages: List[Dict[str, str]],
        temperature: float = 0.7,
        max_tokens: int = 2048,
        response_format: Optional[Dict[str, Any]] = None,
    ) -> LLMResponse:
        """
        带降级的生成
        
        按优先级尝试各个LLM，失败则降级到下一个
        """
        last_error = None
        
        for provider in self._priority:
            llm = self._llms[provider]
            try:
                logger.info(f"Trying LLM: {provider}")
                response = await llm.generate(messages, temperature, max_tokens, response_format=response_format)
                return response
            except Exception as e:
                logger.warning(f"LLM {provider} failed: {e}")
                last_error = e
                continue
        
        # 所有LLM都失败
        raise last_error or Exception("All LLMs failed")
    
    async def generate_stream_with_fallback(
        self,
        messages: List[Dict[str, str]],
        temperature: float = 0.7,
        max_tokens: int = 2048
    ) -> AsyncGenerator[str, None]:
        """
        带降级的流式生成
        """
        last_error = None
        
        for provider in self._priority:
            llm = self._llms[provider]
            try:
                logger.info(f"Trying stream LLM: {provider}")
                async for chunk in llm.generate_stream(messages, temperature, max_tokens):
                    yield chunk
                return  # 成功完成
            except Exception as e:
                logger.warning(f"Stream LLM {provider} failed: {e}")
                last_error = e
                continue
        
        # 所有LLM都失败，返回错误信息
        yield f"\n\n[错误: 所有LLM服务暂不可用 - {last_error}]"


class GatewayLLMManager:
    def __init__(self, tenant_id: int = 1):
        self._tenant_id = tenant_id

    def reload(self, tenant_id: int = None):
        if tenant_id:
            self._tenant_id = tenant_id

    async def generate_with_fallback(
        self,
        messages: List[Dict[str, str]],
        temperature: float = 0.7,
        max_tokens: int = 2048,
        response_format: Optional[Dict[str, Any]] = None,
    ) -> LLMResponse:
        from app.core.model_gateway import get_model_gateway

        task_type = get_model_gateway()._detect_task_type(messages)
        result = await get_model_gateway().chat_completion(
            tenant_id=self._tenant_id,
            messages=messages,
            task_type=task_type,
            temperature=temperature,
            max_tokens=max_tokens,
            response_format=response_format,
        )
        return LLMResponse(content=result.content, model=result.model, usage=result.usage, finish_reason=result.finish_reason)

    async def generate_stream_with_fallback(
        self,
        messages: List[Dict[str, str]],
        temperature: float = 0.7,
        max_tokens: int = 2048,
    ) -> AsyncGenerator[str, None]:
        from app.core.model_gateway import get_model_gateway

        task_type = get_model_gateway()._detect_task_type(messages)
        async for chunk in get_model_gateway().chat_completion_stream(
            tenant_id=self._tenant_id,
            messages=messages,
            task_type=task_type,
            temperature=temperature,
            max_tokens=max_tokens,
        ):
            yield chunk


# 全局LLM管理器
_llm_manager: Optional[LLMManager] = None


def get_llm_manager() -> LLMManager:
    """获取LLM管理器"""
    global _llm_manager
    if _llm_manager is None:
        if settings.enable_model_routing:
            _llm_manager = GatewayLLMManager()
        else:
            _llm_manager = LLMManager()
    return _llm_manager
