import pytest


def _reset_llm_singleton():
    import app.rag.llm as llm_module

    llm_module._llm_manager = None


@pytest.fixture(autouse=True)
def _isolate(monkeypatch: pytest.MonkeyPatch):
    # Avoid redis/qdrant dependencies if imported transitively
    import sys
    from unittest.mock import MagicMock

    if 'redis' not in sys.modules:
        mock_redis_module = MagicMock()
        mock_redis_module.from_url.return_value = MagicMock()
        sys.modules['redis'] = mock_redis_module

    # Ensure singleton resets per test
    _reset_llm_singleton()
    yield
    _reset_llm_singleton()


class TestPhase3ModelGatewayContracts:
    def test_enable_flag_uses_gateway_manager(self, monkeypatch: pytest.MonkeyPatch):
        from app.core.config import settings
        import app.rag.llm as llm_module

        monkeypatch.setattr(settings, 'enable_model_routing', True)
        llm_module._llm_manager = None

        mgr = llm_module.get_llm_manager()
        assert mgr.__class__.__name__ == 'GatewayLLMManager'

    def test_disable_flag_uses_legacy_manager(self, monkeypatch: pytest.MonkeyPatch):
        from app.core.config import settings
        import app.rag.llm as llm_module

        monkeypatch.setattr(settings, 'enable_model_routing', False)
        llm_module._llm_manager = None

        mgr = llm_module.get_llm_manager()
        assert mgr.__class__.__name__ == 'LLMManager'

    @pytest.mark.anyio
    async def test_gateway_fallback_to_mock_without_api_keys(self, monkeypatch: pytest.MonkeyPatch):
        from app.core.config import settings
        import app.rag.llm as llm_module
        import app.api.v1.db_service as db_service

        monkeypatch.setattr(settings, 'enable_model_routing', True)
        monkeypatch.setattr(settings, 'deepseek_api_key', None)
        monkeypatch.setattr(settings, 'qwen_api_key', None)
        monkeypatch.setattr(db_service, 'db_get_api_keys', lambda tenant_id: [])
        llm_module._llm_manager = None

        mgr = llm_module.get_llm_manager()
        resp = await mgr.generate_with_fallback(
            messages=[{'role': 'user', 'content': '什么是生物多样性？'}],
            temperature=0.1,
            max_tokens=128,
        )

        assert resp.model == 'mock-model'
        assert isinstance(resp.content, str)
        assert resp.content

    @pytest.mark.anyio
    async def test_gateway_records_llm_metrics(self, monkeypatch: pytest.MonkeyPatch):
        from app.core.config import settings
        import app.rag.llm as llm_module
        import app.core.metrics as metrics_module
        import app.api.v1.db_service as db_service

        calls = []

        def _track(provider: str, model: str, status: str, duration: float, prompt_tokens: int = 0, completion_tokens: int = 0):
            calls.append({'provider': provider, 'model': model, 'status': status})

        monkeypatch.setattr(metrics_module, 'track_llm_call', _track)
        monkeypatch.setattr(settings, 'enable_model_routing', True)
        monkeypatch.setattr(settings, 'deepseek_api_key', None)
        monkeypatch.setattr(settings, 'qwen_api_key', None)
        monkeypatch.setattr(db_service, 'db_get_api_keys', lambda tenant_id: [])
        llm_module._llm_manager = None

        mgr = llm_module.get_llm_manager()
        resp = await mgr.generate_with_fallback(
            messages=[{'role': 'user', 'content': '测试metrics'}],
            temperature=0.1,
            max_tokens=32,
        )
        assert resp.model == 'mock-model'

        assert any(c['provider'] == 'mock' and c['model'] == 'mock-model' and c['status'] == 'success' for c in calls)
