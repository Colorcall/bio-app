"""
Unit tests for Model Router

Tests the SMMF-like model routing functionality.
"""

import pytest
from app.core.model_router import (
    ModelRouter,
    ModelRegistry,
    ModelInfo,
    ModelCapability,
    TaskType,
    RoutingResult,
    ModelCallMetrics,
    get_model_router,
    get_model_registry
)


@pytest.fixture
def registry():
    """Create a fresh model registry."""
    return ModelRegistry()


@pytest.fixture
def router(registry):
    """Create a model router with the registry."""
    return ModelRouter(registry)


class TestModelRegistry:
    """Test model registry functionality."""
    
    def test_default_models_registered(self, registry):
        """Test that default models are registered."""
        assert registry.get("deepseek-chat") is not None
        assert registry.get("qwen-turbo") is not None
    
    def test_register_new_model(self, registry):
        """Test registering a new model."""
        model = ModelInfo(
            name="test-model",
            provider="test",
            capabilities=[ModelCapability.SQL_GENERATION],
            priority=0
        )
        registry.register(model)
        
        assert registry.get("test-model") is not None
        assert registry.get("test-model").provider == "test"
    
    def test_list_by_capability(self, registry):
        """Test listing models by capability."""
        sql_models = registry.list_by_capability(ModelCapability.SQL_GENERATION)
        assert len(sql_models) > 0
        assert all(ModelCapability.SQL_GENERATION in m.capabilities for m in sql_models)
    
    def test_list_enabled(self, registry):
        """Test listing enabled models."""
        enabled = registry.list_enabled()
        assert len(enabled) > 0
        assert all(m.enabled for m in enabled)
    
    def test_record_metrics(self, registry):
        """Test recording model metrics."""
        metrics = ModelCallMetrics(
            model_name="deepseek-chat",
            task_type=TaskType.TEXT2SQL,
            success=True,
            latency_ms=500,
            tokens_used=100
        )
        registry.record_metrics(metrics)
        
        # Should have recorded the metric
        success_rate = registry.get_success_rate("deepseek-chat")
        assert success_rate == 1.0
    
    def test_success_rate_calculation(self, registry):
        """Test success rate calculation."""
        # Record 7 successes and 3 failures
        for i in range(7):
            registry.record_metrics(ModelCallMetrics(
                model_name="test-model",
                task_type=TaskType.TEXT2SQL,
                success=True,
                latency_ms=500
            ))
        for i in range(3):
            registry.record_metrics(ModelCallMetrics(
                model_name="test-model",
                task_type=TaskType.TEXT2SQL,
                success=False,
                latency_ms=500,
                error="Test error"
            ))
        
        success_rate = registry.get_success_rate("test-model")
        assert success_rate == 0.7


class TestModelRouter:
    """Test model router functionality."""
    
    def test_route_text2sql(self, router):
        """Test routing for Text2SQL task."""
        result = router.route(TaskType.TEXT2SQL)
        
        assert isinstance(result, RoutingResult)
        assert result.model_name is not None
        assert result.provider is not None
    
    def test_route_bi_analysis(self, router):
        """Test routing for BI Analysis task."""
        result = router.route(TaskType.BI_ANALYSIS)
        
        assert isinstance(result, RoutingResult)
        # BI Analysis requires chart_analysis capability
        model = router.registry.get(result.model_name)
        assert model is not None
    
    def test_route_chat(self, router):
        """Test routing for Chat task."""
        result = router.route(TaskType.CHAT)
        
        assert isinstance(result, RoutingResult)
        assert result.model_name is not None
    
    def test_fallback_models(self, router):
        """Test that fallback models are provided."""
        result = router.route(TaskType.TEXT2SQL)
        
        # Should have fallback models if multiple are available
        # Note: might be empty if only one model is suitable
        assert isinstance(result.fallback_models, list)
    
    def test_record_call(self, router):
        """Test recording a model call."""
        router.record_call(
            model_name="deepseek-chat",
            task_type=TaskType.TEXT2SQL,
            success=True,
            latency_ms=500,
            tokens_used=100
        )
        
        # Should be recorded in registry
        stats = router.get_model_stats()
        assert "deepseek-chat" in stats
    
    def test_get_model_stats(self, router):
        """Test getting model statistics."""
        stats = router.get_model_stats()
        
        assert len(stats) > 0
        for model_name, model_stats in stats.items():
            assert "provider" in model_stats
            assert "priority" in model_stats
            assert "success_rate" in model_stats
            assert "capabilities" in model_stats
    
    def test_metrics_callback(self, router):
        """Test metrics callback."""
        recorded_metrics = []
        
        def callback(metrics):
            recorded_metrics.append(metrics)
        
        router.set_metrics_callback(callback)
        router.record_call(
            model_name="deepseek-chat",
            task_type=TaskType.TEXT2SQL,
            success=True,
            latency_ms=500
        )
        
        assert len(recorded_metrics) == 1
        assert recorded_metrics[0].model_name == "deepseek-chat"


class TestModelRouterPreferences:
    """Test model routing preferences."""
    
    def test_text2sql_prefers_deepseek(self, router):
        """Test that Text2SQL prefers DeepSeek."""
        result = router.route(TaskType.TEXT2SQL)
        # DeepSeek should be preferred for Text2SQL
        assert result.model_name == "deepseek-chat"
    
    def test_chat_may_prefer_qwen(self, router):
        """Test that Chat may prefer Qwen for speed."""
        result = router.route(TaskType.CHAT)
        # Qwen-turbo is faster, may be preferred
        assert result.model_name in ["qwen-turbo", "deepseek-chat"]


class TestSingletons:
    """Test singleton instances."""
    
    def test_get_model_registry_singleton(self):
        """Test that get_model_registry returns singleton."""
        r1 = get_model_registry()
        r2 = get_model_registry()
        assert r1 is r2
    
    def test_get_model_router_singleton(self):
        """Test that get_model_router returns singleton."""
        m1 = get_model_router()
        m2 = get_model_router()
        assert m1 is m2


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
