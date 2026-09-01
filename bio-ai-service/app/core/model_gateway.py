from __future__ import annotations

import time
from dataclasses import dataclass
from typing import Any, AsyncGenerator, Dict, List, Optional, Tuple

from app.core.config import settings
from app.core.logging import get_logger
from app.core.audit import log_audit, AuditAction, AuditStatus
import app.core.metrics as metrics
from app.core.model_router import TaskType, get_model_router


logger = get_logger(__name__)


@dataclass
class ChatCompletionResult:
    content: str
    model: str
    provider: str
    usage: Dict[str, int]
    finish_reason: str = "stop"


@dataclass
class ModelRoutingStatus:
    enabled: bool
    task_type: str
    selected_model: str
    provider: str
    reason: str
    fallback_models: List[str]
    available_providers: List[str]
    has_api_key: bool


class ModelGateway:
    def __init__(self):
        self._router = get_model_router()

    async def chat_completion(
        self,
        tenant_id: int,
        messages: List[Dict[str, str]],
        task_type: TaskType = TaskType.CHAT,
        temperature: float = 0.7,
        max_tokens: int = 2048,
        response_format: Optional[Dict[str, Any]] = None,
    ) -> ChatCompletionResult:
        from app.rag.llm import LLMResponse

        candidates = self._build_candidates(task_type)
        last_error: Optional[Exception] = None

        for model_name, provider in candidates:
            start = time.perf_counter()
            status = "success"
            prompt_tokens = 0
            completion_tokens = 0

            try:
                llm = self._create_llm(provider=provider, tenant_id=tenant_id, model_name=model_name)
                response: LLMResponse = await llm.generate(messages=messages, temperature=temperature, max_tokens=max_tokens, response_format=response_format)
                usage = response.usage or {}
                prompt_tokens = int(usage.get("prompt_tokens", 0) or 0)
                completion_tokens = int(usage.get("completion_tokens", 0) or 0)

                self._router.record_call(
                    model_name=model_name,
                    task_type=task_type,
                    success=True,
                    latency_ms=int((time.perf_counter() - start) * 1000),
                    tokens_used=int(usage.get("total_tokens", prompt_tokens + completion_tokens) or 0),
                )

                log_audit(
                    action=AuditAction.MODEL_ROUTING,
                    tenant_id=tenant_id,
                    user_id=0,
                    status=AuditStatus.SUCCESS,
                    resource=model_name,
                    request_summary=task_type.value,
                    response_time_ms=int((time.perf_counter() - start) * 1000),
                    row_count=int(usage.get("total_tokens", prompt_tokens + completion_tokens) or 0),
                    provider=provider,
                    event="route_success",
                )

                # Record token usage for budget tracking
                try:
                    from app.core.token_budget import record_token_usage
                    record_token_usage(tenant_id, model_name, prompt_tokens, completion_tokens)
                except Exception as budget_err:
                    logger.debug(f"Token usage recording failed (non-critical): {budget_err}")

                return ChatCompletionResult(
                    content=response.content,
                    model=model_name,
                    provider=provider,
                    usage=usage,
                    finish_reason=response.finish_reason,
                )

            except Exception as e:
                status = "error"
                last_error = e
                logger.warning(f"ModelGateway call failed: provider={provider}, model={model_name}, error={e}")
                log_audit(
                    action=AuditAction.MODEL_ROUTING,
                    tenant_id=tenant_id,
                    user_id=0,
                    status=AuditStatus.FAILED,
                    resource=model_name,
                    request_summary=task_type.value,
                    error_message=str(e),
                    provider=provider,
                    event="route_failed",
                )
                self._router.record_call(
                    model_name=model_name,
                    task_type=task_type,
                    success=False,
                    latency_ms=int((time.perf_counter() - start) * 1000),
                    tokens_used=0,
                    error=str(e)[:200],
                )
            finally:
                duration = time.perf_counter() - start
                metrics.track_llm_call(provider, model_name, status, duration, prompt_tokens, completion_tokens)

        raise last_error or Exception("All providers failed")

    async def chat_completion_stream(
        self,
        tenant_id: int,
        messages: List[Dict[str, str]],
        task_type: TaskType = TaskType.CHAT,
        temperature: float = 0.7,
        max_tokens: int = 2048,
    ) -> AsyncGenerator[str, None]:
        candidates = self._build_candidates(task_type)
        last_error: Optional[Exception] = None

        for model_name, provider in candidates:
            start = time.perf_counter()
            status = "success"
            accumulated_content = ""
            try:
                llm = self._create_llm(provider=provider, tenant_id=tenant_id, model_name=model_name)
                async for chunk in llm.generate_stream(messages=messages, temperature=temperature, max_tokens=max_tokens):
                    accumulated_content += chunk
                    yield chunk

                # Estimate tokens: prompt from messages, completion from accumulated content
                prompt_text = " ".join([m.get("content", "") for m in messages])
                prompt_tokens = max(1, len(prompt_text) // 4)  # Rough estimate: ~4 chars per token
                completion_tokens = max(1, len(accumulated_content) // 4)
                total_tokens = prompt_tokens + completion_tokens

                self._router.record_call(
                    model_name=model_name,
                    task_type=task_type,
                    success=True,
                    latency_ms=int((time.perf_counter() - start) * 1000),
                    tokens_used=total_tokens,
                )
                log_audit(
                    action=AuditAction.MODEL_ROUTING,
                    tenant_id=tenant_id,
                    user_id=0,
                    status=AuditStatus.SUCCESS,
                    resource=model_name,
                    request_summary=task_type.value,
                    response_time_ms=int((time.perf_counter() - start) * 1000),
                    row_count=total_tokens,
                    provider=provider,
                    event="route_stream_success",
                )

                # Record token usage for budget tracking
                try:
                    from app.core.token_budget import record_token_usage
                    record_token_usage(tenant_id, model_name, prompt_tokens, completion_tokens)
                except Exception as budget_err:
                    logger.debug(f"Token usage recording failed (non-critical): {budget_err}")

                return

            except Exception as e:
                status = "error"
                last_error = e
                logger.warning(f"ModelGateway stream failed: provider={provider}, model={model_name}, error={e}")
                log_audit(
                    action=AuditAction.MODEL_ROUTING,
                    tenant_id=tenant_id,
                    user_id=0,
                    status=AuditStatus.FAILED,
                    resource=model_name,
                    request_summary=task_type.value,
                    error_message=str(e),
                    provider=provider,
                    event="route_stream_failed",
                )
                self._router.record_call(
                    model_name=model_name,
                    task_type=task_type,
                    success=False,
                    latency_ms=int((time.perf_counter() - start) * 1000),
                    tokens_used=0,
                    error=str(e)[:200],
                )
            finally:
                duration = time.perf_counter() - start
                metrics.track_llm_call(provider, model_name, status, duration, 0, 0)

        yield f"\n\n[错误: 所有LLM服务暂不可用 - {last_error}]"

    def embeddings(
        self,
        tenant_id: int,
        texts: List[str],
        provider: str,
        model: str,
    ) -> List[List[float]]:
        if provider == "mock":
            from app.knowledge.embedder import MockEmbedder

            emb = MockEmbedder()
            return emb.embed_texts(texts)

        api_key, base_url = self._get_provider_auth(tenant_id=tenant_id, provider=provider)
        if not api_key:
            raise ValueError(f"No API key for provider: {provider}")

        try:
            import openai

            client = openai.OpenAI(api_key=api_key, base_url=base_url)
            resp = client.embeddings.create(model=model, input=texts)
            return [item.embedding for item in resp.data]
        except ImportError:
            raise ImportError("Please install openai: pip install openai")

    def _detect_task_type(self, messages: List[Dict[str, str]]) -> TaskType:
        content = "\n".join([m.get("content", "") for m in (messages or [])])
        c = content.lower()
        if "sql生成" in content or "生成sql" in c or "数据库类型" in content:
            return TaskType.TEXT2SQL
        if "bi" in c and "analysis" in c:
            return TaskType.BI_ANALYSIS
        return TaskType.CHAT

    def _build_candidates(self, task_type: TaskType) -> List[Tuple[str, str]]:
        routing = self._router.route(task_type)
        candidates = [(routing.model_name, routing.provider)]
        for m in routing.fallback_models:
            mi = self._router.registry.get(m)
            if mi:
                candidates.append((m, mi.provider))
        # Only add mock as last-resort if no real providers are configured
        has_real = any(p not in {"mock", ""} for _, p in candidates)
        if not has_real and ("mock-model", "mock") not in candidates:
            candidates.append(("mock-model", "mock"))
        return candidates

    def _create_llm(self, provider: str, tenant_id: int, model_name: str):
        from app.rag.llm import MockLLM, OpenAICompatibleLLM

        if provider == "mock":
            return MockLLM()

        api_key, base_url = self._get_provider_auth(tenant_id=tenant_id, provider=provider)
        if not api_key:
            raise ValueError(f"No API key for provider: {provider}")

        return OpenAICompatibleLLM(
            api_key=api_key,
            api_base=base_url,
            model=model_name,
            provider=provider,
        )

    def get_routing_status(self, tenant_id: int, task_type: TaskType = TaskType.CHAT) -> ModelRoutingStatus:
        routing = self._router.route(task_type)
        available_providers: List[str] = []
        for model in self._router.registry.list_enabled():
            provider = (model.provider or "").lower()
            if provider in {"mock", ""}:
                continue
            api_key, _ = self._get_provider_auth(tenant_id=tenant_id, provider=provider)
            if api_key and provider not in available_providers:
                available_providers.append(provider)

        return ModelRoutingStatus(
            enabled=settings.enable_model_routing,
            task_type=task_type.value,
            selected_model=routing.model_name,
            provider=routing.provider,
            reason=routing.reason,
            fallback_models=routing.fallback_models,
            available_providers=available_providers,
            has_api_key=bool(available_providers),
        )

    def _get_provider_auth(self, tenant_id: int, provider: str) -> Tuple[Optional[str], Optional[str]]:
        from app.api.v1.db_service import db_get_api_keys

        provider = (provider or "").lower()
        default_base = {
            "deepseek": "https://api.deepseek.com",
            "qwen": "https://dashscope.aliyuncs.com/compatible-mode/v1",
            "openai": "https://api.openai.com/v1",
        }.get(provider)

        try:
            keys = db_get_api_keys(tenant_id)
            for k in keys:
                if (k.get("provider") or "").lower() != provider:
                    continue
                if k.get("status") != "active":
                    continue
                api_key = k.get("api_key")
                base_url = k.get("base_url") or default_base
                if api_key:
                    return api_key, base_url
        except Exception:
            pass

        if provider == "deepseek" and settings.deepseek_api_key:
            return settings.deepseek_api_key, settings.deepseek_api_base
        if provider == "qwen" and settings.qwen_api_key:
            return settings.qwen_api_key, default_base

        return None, default_base


_gateway: Optional[ModelGateway] = None


def get_model_gateway() -> ModelGateway:
    global _gateway
    if _gateway is None:
        _gateway = ModelGateway()
    return _gateway
