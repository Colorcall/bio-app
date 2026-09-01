"""
Model Router - SMMF-like Model Management

Implements task-type based model routing with fallback strategies.
Inspired by DB-GPT's SMMF (Serverless Model Management Framework).

Key features:
1. Task type → Model routing
2. Fallback strategy when primary model fails
3. Model registry with capabilities
4. Observability hooks
"""

from enum import Enum
from typing import Dict, List, Optional, Any, Callable
from dataclasses import dataclass, field
import time

from app.core.logging import get_logger
from app.core.config import settings

logger = get_logger(__name__)


class TaskType(str, Enum):
    """Supported task types for model routing."""
    TEXT2SQL = "text2sql"
    BI_ANALYSIS = "bi_analysis"
    CHAT = "chat"
    EMBEDDING = "embedding"
    CODE_GEN = "code_gen"
    SUMMARIZATION = "summarization"


class ModelCapability(str, Enum):
    """Model capabilities."""
    SQL_GENERATION = "sql_generation"
    CHART_ANALYSIS = "chart_analysis"
    LONG_CONTEXT = "long_context"
    FAST_RESPONSE = "fast_response"
    CHINESE = "chinese"
    STRUCTURED_OUTPUT = "structured_output"


@dataclass
class ModelInfo:
    """Model metadata and capabilities."""
    name: str
    provider: str
    capabilities: List[ModelCapability] = field(default_factory=list)
    max_tokens: int = 4096
    cost_per_1k_tokens: float = 0.0
    avg_latency_ms: int = 1000
    priority: int = 0  # Lower is higher priority
    enabled: bool = True


@dataclass
class RoutingResult:
    """Result of model routing decision."""
    model_name: str
    provider: str
    reason: str
    fallback_models: List[str] = field(default_factory=list)


@dataclass
class ModelCallMetrics:
    """Metrics for a model call."""
    model_name: str
    task_type: TaskType
    success: bool
    latency_ms: int
    tokens_used: int = 0
    error: Optional[str] = None
    timestamp: float = field(default_factory=time.time)


class ModelRegistry:
    """
    Registry of available models with their capabilities.
    """
    
    # Default model configurations
    DEFAULT_MODELS: Dict[str, ModelInfo] = {
        # DeepSeek V4 (recommended, replaces deepseek-chat/reasoner on 2026-07-24)
        "deepseek-v4-flash": ModelInfo(
            name="deepseek-v4-flash",
            provider="deepseek",
            capabilities=[
                ModelCapability.SQL_GENERATION,
                ModelCapability.CHART_ANALYSIS,
                ModelCapability.CHINESE,
                ModelCapability.STRUCTURED_OUTPUT,
                ModelCapability.FAST_RESPONSE,
            ],
            max_tokens=8192,
            cost_per_1k_tokens=0.001,
            avg_latency_ms=600,
            priority=1,
        ),
        "deepseek-v4-pro": ModelInfo(
            name="deepseek-v4-pro",
            provider="deepseek",
            capabilities=[
                ModelCapability.SQL_GENERATION,
                ModelCapability.CHART_ANALYSIS,
                ModelCapability.CHINESE,
                ModelCapability.STRUCTURED_OUTPUT,
                ModelCapability.LONG_CONTEXT,
            ],
            max_tokens=32768,
            cost_per_1k_tokens=0.002,
            avg_latency_ms=1500,
            priority=2,
        ),
        "deepseek-chat": ModelInfo(
            name="deepseek-chat",
            provider="deepseek",
            capabilities=[
                ModelCapability.SQL_GENERATION,
                ModelCapability.CHART_ANALYSIS,
                ModelCapability.CHINESE,
                ModelCapability.STRUCTURED_OUTPUT,
            ],
            max_tokens=8192,
            cost_per_1k_tokens=0.001,
            avg_latency_ms=800,
            priority=3,
        ),
        "qwen-turbo": ModelInfo(
            name="qwen-turbo",
            provider="qwen",
            capabilities=[
                ModelCapability.SQL_GENERATION,
                ModelCapability.CHINESE,
                ModelCapability.FAST_RESPONSE,
            ],
            max_tokens=8192,
            cost_per_1k_tokens=0.0008,
            avg_latency_ms=500,
            priority=2,
        ),
        "qwen-plus": ModelInfo(
            name="qwen-plus",
            provider="qwen",
            capabilities=[
                ModelCapability.SQL_GENERATION,
                ModelCapability.CHART_ANALYSIS,
                ModelCapability.LONG_CONTEXT,
                ModelCapability.CHINESE,
                ModelCapability.STRUCTURED_OUTPUT,
            ],
            max_tokens=32768,
            cost_per_1k_tokens=0.004,
            avg_latency_ms=1200,
            priority=3,
        ),
        "gpt-3.5-turbo": ModelInfo(
            name="gpt-3.5-turbo",
            provider="openai",
            capabilities=[
                ModelCapability.SQL_GENERATION,
                ModelCapability.FAST_RESPONSE,
            ],
            max_tokens=4096,
            cost_per_1k_tokens=0.002,
            avg_latency_ms=600,
            priority=4,
        ),
    }
    
    def __init__(self):
        self._models: Dict[str, ModelInfo] = dict(self.DEFAULT_MODELS)
        self._metrics: List[ModelCallMetrics] = []
    
    def register(self, model: ModelInfo) -> None:
        """Register a new model."""
        self._models[model.name] = model
        logger.info(f"Registered model: {model.name} ({model.provider})")
    
    def get(self, name: str) -> Optional[ModelInfo]:
        """Get model info by name."""
        return self._models.get(name)
    
    def list_by_capability(self, capability: ModelCapability) -> List[ModelInfo]:
        """List models with a specific capability."""
        return [
            m for m in self._models.values()
            if capability in m.capabilities and m.enabled
        ]
    
    def list_enabled(self) -> List[ModelInfo]:
        """List all enabled models."""
        return [m for m in self._models.values() if m.enabled]
    
    def record_metrics(self, metrics: ModelCallMetrics) -> None:
        """Record model call metrics."""
        self._metrics.append(metrics)
        # Keep only last 1000 metrics
        if len(self._metrics) > 1000:
            self._metrics = self._metrics[-1000:]
    
    def get_success_rate(self, model_name: str, window_size: int = 100) -> float:
        """Get recent success rate for a model."""
        recent = [m for m in self._metrics[-window_size:] if m.model_name == model_name]
        if not recent:
            return 1.0  # Assume good if no data
        return sum(1 for m in recent if m.success) / len(recent)


class ModelRouter:
    """
    Routes tasks to appropriate models based on task type and model capabilities.
    Implements fallback strategies for resilience.
    """
    
    # Task type → Required capabilities mapping
    TASK_REQUIREMENTS: Dict[TaskType, List[ModelCapability]] = {
        TaskType.TEXT2SQL: [ModelCapability.SQL_GENERATION],
        TaskType.BI_ANALYSIS: [ModelCapability.SQL_GENERATION, ModelCapability.CHART_ANALYSIS],
        TaskType.CHAT: [ModelCapability.CHINESE],
        TaskType.SUMMARIZATION: [ModelCapability.CHINESE],
        TaskType.CODE_GEN: [ModelCapability.SQL_GENERATION],
    }
    
    # Task type → Preferred model order (can be overridden)
    # V4 models are preferred; legacy deepseek-chat kept as fallback before 2026-07-24 sunset.
    TASK_MODEL_PREFERENCE: Dict[TaskType, List[str]] = {
        TaskType.TEXT2SQL: ["deepseek-v4-pro", "deepseek-v4-flash", "deepseek-chat", "qwen-plus", "qwen-turbo"],
        TaskType.BI_ANALYSIS: ["deepseek-v4-pro", "deepseek-v4-flash", "deepseek-chat", "qwen-plus"],
        TaskType.CHAT: ["deepseek-v4-flash", "deepseek-v4-pro", "deepseek-chat", "qwen-turbo"],
        TaskType.SUMMARIZATION: ["deepseek-v4-flash", "deepseek-v4-pro", "deepseek-chat", "qwen-turbo"],
    }
    
    def __init__(self, registry: Optional[ModelRegistry] = None):
        self.registry = registry or ModelRegistry()
        self._fallback_enabled = True
        self._metrics_callback: Optional[Callable[[ModelCallMetrics], None]] = None
    
    def set_metrics_callback(self, callback: Callable[[ModelCallMetrics], None]) -> None:
        """Set callback for metrics recording."""
        self._metrics_callback = callback
    
    def route(
        self,
        task_type: TaskType,
        context: Optional[Dict[str, Any]] = None
    ) -> RoutingResult:
        """
        Route a task to the most appropriate model.
        
        Args:
            task_type: Type of task to perform
            context: Optional context (e.g., input length, urgency)
            
        Returns:
            RoutingResult with selected model and fallbacks
        """
        context = context or {}
        
        # Get required capabilities for this task
        required_caps = self.TASK_REQUIREMENTS.get(task_type, [])
        
        # Get preferred models for this task
        preferred = self.TASK_MODEL_PREFERENCE.get(task_type, [])
        
        # Filter models that have required capabilities
        candidates = []
        for model_name in preferred:
            model = self.registry.get(model_name)
            if model and model.enabled:
                if all(cap in model.capabilities for cap in required_caps):
                    candidates.append(model)
        
        # If no preferred models available, find any suitable model
        if not candidates:
            for model in self.registry.list_enabled():
                if all(cap in model.capabilities for cap in required_caps):
                    candidates.append(model)
        
        if not candidates:
            logger.warning(f"No suitable model found for task {task_type}")
            # Return first available model as last resort
            all_models = self.registry.list_enabled()
            if all_models:
                return RoutingResult(
                    model_name=all_models[0].name,
                    provider=all_models[0].provider,
                    reason="fallback_last_resort",
                    fallback_models=[]
                )
            raise ValueError(f"No models available for task {task_type}")
        
        # Sort by priority and success rate
        candidates.sort(key=lambda m: (
            m.priority,
            -self.registry.get_success_rate(m.name)
        ))
        
        primary = candidates[0]
        fallbacks = [m.name for m in candidates[1:3]]  # Up to 2 fallbacks
        
        logger.info(f"Routed {task_type} to {primary.name}, fallbacks: {fallbacks}")
        
        return RoutingResult(
            model_name=primary.name,
            provider=primary.provider,
            reason="primary_selection",
            fallback_models=fallbacks
        )
    
    def record_call(
        self,
        model_name: str,
        task_type: TaskType,
        success: bool,
        latency_ms: int,
        tokens_used: int = 0,
        error: Optional[str] = None
    ) -> None:
        """Record a model call for metrics."""
        metrics = ModelCallMetrics(
            model_name=model_name,
            task_type=task_type,
            success=success,
            latency_ms=latency_ms,
            tokens_used=tokens_used,
            error=error
        )
        self.registry.record_metrics(metrics)
        
        if self._metrics_callback:
            self._metrics_callback(metrics)
    
    def get_model_stats(self) -> Dict[str, Dict[str, Any]]:
        """Get statistics for all models."""
        stats = {}
        for model in self.registry.list_enabled():
            success_rate = self.registry.get_success_rate(model.name)
            stats[model.name] = {
                "provider": model.provider,
                "priority": model.priority,
                "success_rate": success_rate,
                "capabilities": [c.value for c in model.capabilities],
            }
        return stats


# Singleton instances
_model_registry: Optional[ModelRegistry] = None
_model_router: Optional[ModelRouter] = None


def get_model_registry() -> ModelRegistry:
    """Get or create model registry singleton."""
    global _model_registry
    if _model_registry is None:
        _model_registry = ModelRegistry()
    return _model_registry


def get_model_router() -> ModelRouter:
    """Get or create model router singleton."""
    global _model_router
    if _model_router is None:
        _model_router = ModelRouter(get_model_registry())
    return _model_router
