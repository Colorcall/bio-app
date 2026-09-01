"""
Phase 2: Resilience & Performance — Tests

Covers:
  2.1 Redis Rate Limiter (with in-memory fallback)
  2.2 PermissionService reuses JavaApiClient
  2.3 Async embedding wrappers
  2.4 Redis Caching Layer (TenantCache)
  2.5 Connection Pool Health Monitoring metrics
  2.6 Graceful Degradation for Qdrant (fallback metric)
  2.7 Request Timeout Middleware
  2.8 Token Usage Tracking
"""

import asyncio
import time
import unittest
from unittest.mock import MagicMock, patch, AsyncMock
from collections import defaultdict


# ---------------------------------------------------------------------------
# 2.1 — Redis Rate Limiter
# ---------------------------------------------------------------------------

class TestRateLimitMiddleware(unittest.TestCase):
    """Test the RateLimitMiddleware in-memory fallback path."""

    def _make_middleware(self, rpm: int = 5):
        from app.core.middleware import RateLimitMiddleware
        # Create with a dummy app; we only test helper methods
        mw = RateLimitMiddleware(app=None, requests_per_minute=rpm)
        # Force Redis unavailable so fallback is used
        mw._redis_available = False
        mw._redis_last_check = time.time()
        return mw

    def test_memory_fallback_allows_under_limit(self):
        mw = self._make_middleware(rpm=5)
        now = time.time()
        count, remaining, retry = mw._check_memory("test:user1", now)
        self.assertEqual(count, 0)
        self.assertEqual(remaining, 4)  # 5 - 0 - 1
        self.assertEqual(retry, 0)

    def test_memory_fallback_blocks_over_limit(self):
        mw = self._make_middleware(rpm=3)
        now = time.time()
        # Fill up the limit
        for _ in range(3):
            mw._check_memory("test:user2", now)
        # 4th request should be blocked
        count, remaining, retry = mw._check_memory("test:user2", now)
        self.assertEqual(count, 3)
        self.assertGreater(retry, 0)

    def test_memory_fallback_cleanup(self):
        mw = self._make_middleware(rpm=3)
        old_time = time.time() - 120  # 2 min ago (outside 60s window)
        mw._mem_requests["test:user3"] = [old_time, old_time + 1]
        now = time.time()
        count, remaining, retry = mw._check_memory("test:user3", now)
        # Old entries should be cleaned up
        self.assertEqual(count, 0)

    def test_client_key_ip_fallback(self):
        mw = self._make_middleware()
        req = MagicMock()
        req.state = MagicMock(spec=[])  # no 'user' attribute
        req.client = MagicMock()
        req.client.host = "192.168.1.1"
        key = mw._get_client_key(req)
        self.assertTrue(key.startswith("ratelimit:ip:"))

    def test_client_key_authenticated_user(self):
        mw = self._make_middleware()
        req = MagicMock()
        user = MagicMock()
        user.user_id = 42
        user.tenant_id = 100
        req.state.user = user
        req.state.tenant_id = 100
        key = mw._get_client_key(req)
        self.assertEqual(key, "ratelimit:100:42")

    def test_exempt_paths(self):
        from app.core.middleware import RateLimitMiddleware
        self.assertIn("/ai-api/v1/health", RateLimitMiddleware.EXEMPT_PATHS)
        self.assertIn("/ai-api/v1/metrics", RateLimitMiddleware.EXEMPT_PATHS)


# ---------------------------------------------------------------------------
# 2.2 — PermissionService reuses JavaApiClient
# ---------------------------------------------------------------------------

class TestPermissionServiceClient(unittest.TestCase):
    """Verify PermissionService uses JavaApiClient instead of raw httpx."""

    @patch("app.services.permission_service.get_java_client")
    def test_uses_java_client(self, mock_get_client):
        mock_client = MagicMock()
        mock_get_client.return_value = mock_client

        from app.services.permission_service import PermissionService
        svc = PermissionService()
        self.assertIs(svc._java_client, mock_client)

    def test_no_httpx_import(self):
        """Ensure httpx is no longer directly imported in permission_service."""
        import inspect
        import app.services.permission_service as mod
        source = inspect.getsource(mod)
        # Should NOT have 'import httpx' at top level anymore
        self.assertNotIn("import httpx", source)


# ---------------------------------------------------------------------------
# 2.3 — Async Embedding Wrappers
# ---------------------------------------------------------------------------

class TestAsyncEmbedding(unittest.TestCase):
    """Test that BaseEmbedder has async wrappers using asyncio.to_thread."""

    def test_embed_text_async_exists(self):
        from app.knowledge.embedder import BaseEmbedder
        self.assertTrue(hasattr(BaseEmbedder, "embed_text_async"))
        self.assertTrue(asyncio.iscoroutinefunction(BaseEmbedder.embed_text_async))

    def test_embed_texts_async_exists(self):
        from app.knowledge.embedder import BaseEmbedder
        self.assertTrue(hasattr(BaseEmbedder, "embed_texts_async"))
        self.assertTrue(asyncio.iscoroutinefunction(BaseEmbedder.embed_texts_async))

    def test_mock_embedder_async(self):
        from app.knowledge.embedder import MockEmbedder
        emb = MockEmbedder(dimension=64)
        result = asyncio.get_event_loop().run_until_complete(
            emb.embed_text_async("hello world")
        )
        self.assertEqual(len(result), 64)
        # Should be normalized
        norm = sum(v * v for v in result) ** 0.5
        self.assertAlmostEqual(norm, 1.0, places=3)

    def test_mock_embedder_batch_async(self):
        from app.knowledge.embedder import MockEmbedder
        emb = MockEmbedder(dimension=32)
        results = asyncio.get_event_loop().run_until_complete(
            emb.embed_texts_async(["a", "b", "c"])
        )
        self.assertEqual(len(results), 3)
        for vec in results:
            self.assertEqual(len(vec), 32)


# ---------------------------------------------------------------------------
# 2.4 — Redis Caching Layer (TenantCache)
# ---------------------------------------------------------------------------

class TestTenantCache(unittest.TestCase):
    """Test TenantCache with Redis unavailable (graceful degradation)."""

    def _make_cache(self):
        from app.core.cache import TenantCache
        cache = TenantCache(redis_url="redis://localhost:1/15")  # unlikely to exist
        cache._available = False
        cache._last_check = time.time()
        return cache

    def test_get_returns_none_when_redis_down(self):
        cache = self._make_cache()
        result = cache.get(1, "schema", "ds1")
        self.assertIsNone(result)

    def test_set_returns_false_when_redis_down(self):
        cache = self._make_cache()
        result = cache.set(1, "schema", "ds1", {"tables": []}, ttl=60)
        self.assertFalse(result)

    def test_delete_returns_false_when_redis_down(self):
        cache = self._make_cache()
        result = cache.delete(1, "schema", "ds1")
        self.assertFalse(result)

    def test_invalidate_returns_zero_when_redis_down(self):
        cache = self._make_cache()
        result = cache.invalidate(1, "schema")
        self.assertEqual(result, 0)

    def test_is_available_false(self):
        cache = self._make_cache()
        self.assertFalse(cache.is_available())

    def test_build_key_format(self):
        from app.core.cache import TenantCache
        cache = TenantCache.__new__(TenantCache)
        cache._prefix = "cache"
        key = cache._build_key(42, "schema", "ds1")
        self.assertEqual(key, "cache:42:schema:ds1")

    def test_get_cache_singleton(self):
        from app.core.cache import get_cache
        c1 = get_cache()
        c2 = get_cache()
        self.assertIs(c1, c2)


# ---------------------------------------------------------------------------
# 2.5 — Connection Pool Health Monitoring
# ---------------------------------------------------------------------------

class TestPoolMetrics(unittest.TestCase):
    """Test that pool metrics functions exist and can be called."""

    def test_collect_pool_stats_exists(self):
        from app.core.metrics import collect_pool_stats
        self.assertTrue(callable(collect_pool_stats))

    def test_collect_pool_stats_with_mock_engine(self):
        from app.core.metrics import collect_pool_stats
        engine = MagicMock()
        engine.pool.size.return_value = 5
        engine.pool.checkedin.return_value = 3
        engine.pool.checkedout.return_value = 2
        engine.pool.overflow.return_value = 0
        # Should not raise
        collect_pool_stats(engine, pool_name="test")

    def test_gauge_metrics_defined(self):
        from app.core.metrics import DB_POOL_SIZE, DB_POOL_CHECKED_IN, DB_POOL_CHECKED_OUT, DB_POOL_OVERFLOW
        self.assertIsNotNone(DB_POOL_SIZE)
        self.assertIsNotNone(DB_POOL_CHECKED_IN)
        self.assertIsNotNone(DB_POOL_CHECKED_OUT)
        self.assertIsNotNone(DB_POOL_OVERFLOW)


# ---------------------------------------------------------------------------
# 2.6 — Graceful Degradation for Qdrant
# ---------------------------------------------------------------------------

class TestQdrantFallback(unittest.TestCase):
    """Test that Qdrant fallback metric is defined and chain handles failures."""

    def test_fallback_metric_exists(self):
        from app.core.metrics import QDRANT_FALLBACK_TOTAL
        self.assertIsNotNone(QDRANT_FALLBACK_TOTAL)

    def test_chain_imports_metric(self):
        """RAGChain should import QDRANT_FALLBACK_TOTAL."""
        import app.rag.chain as chain_mod
        self.assertTrue(hasattr(chain_mod, "QDRANT_FALLBACK_TOTAL"))

    def test_chain_builds_messages_no_rag(self):
        """When use_rag=False, chain should use SYSTEM_PROMPT_NO_CONTEXT."""
        from app.rag.chain import RAGChain, SYSTEM_PROMPT_NO_CONTEXT
        chain = RAGChain.__new__(RAGChain)
        chain.retriever = MagicMock()
        chain.llm_manager = MagicMock()

        messages, sources = chain._build_messages(
            query="hello",
            knowledge_base_id=None,
            knowledge_base_ids=None,
            history=None,
            use_rag=False,
            top_k=5,
            tenant_id=1,
        )
        self.assertEqual(len(sources), 0)
        self.assertEqual(messages[0]["content"], SYSTEM_PROMPT_NO_CONTEXT)


# ---------------------------------------------------------------------------
# 2.7 — Request Timeout Middleware
# ---------------------------------------------------------------------------

class TestRequestTimeoutMiddleware(unittest.TestCase):
    """Test RequestTimeoutMiddleware path matching and timeout values."""

    def _make_middleware(self, timeout=60.0):
        from app.core.middleware import RequestTimeoutMiddleware
        mw = RequestTimeoutMiddleware(app=None, default_timeout=timeout)
        return mw

    def test_exempt_paths_return_none(self):
        mw = self._make_middleware()
        self.assertIsNone(mw._get_timeout("/ai-api/v1/health"))
        self.assertIsNone(mw._get_timeout("/ai-api/v1/metrics"))
        self.assertIsNone(mw._get_timeout("/"))

    def test_default_timeout(self):
        mw = self._make_middleware(timeout=45.0)
        self.assertEqual(mw._get_timeout("/ai-api/v1/data-chat/query"), 45.0)

    def test_long_timeout_for_chat(self):
        mw = self._make_middleware()
        timeout = mw._get_timeout("/ai-api/v1/chat")
        self.assertEqual(timeout, 120)

    def test_long_timeout_for_agent(self):
        mw = self._make_middleware()
        timeout = mw._get_timeout("/ai-api/v1/agent/chat")
        self.assertEqual(timeout, 180)

    def test_long_timeout_for_stream(self):
        mw = self._make_middleware()
        timeout = mw._get_timeout("/ai-api/v1/chat/stream")
        self.assertEqual(timeout, 180)


# ---------------------------------------------------------------------------
# 2.8 — Token Usage Tracking
# ---------------------------------------------------------------------------

class TestTokenBudget(unittest.TestCase):
    """Test token budget module logic."""

    def test_check_budget_unlimited(self):
        """With 0 limits, budget should always allow."""
        from app.core.token_budget import check_budget
        with patch("app.core.token_budget.get_daily_usage") as mock_daily, \
             patch("app.core.token_budget.get_monthly_usage") as mock_monthly:
            # Even if we don't call them, result should be allowed
            result = check_budget(tenant_id=1, daily_limit=0, monthly_limit=0)
            self.assertTrue(result["allowed"])
            self.assertEqual(result["daily_remaining"], -1)
            self.assertEqual(result["monthly_remaining"], -1)

    def test_check_budget_daily_exceeded(self):
        from app.core.token_budget import check_budget
        with patch("app.core.token_budget.get_daily_usage") as mock_daily:
            mock_daily.return_value = {"total_tokens": 15000}
            result = check_budget(tenant_id=1, daily_limit=10000, monthly_limit=0)
            self.assertFalse(result["allowed"])
            self.assertIn("Daily token limit exceeded", result["reason"])
            self.assertEqual(result["daily_remaining"], 0)

    def test_check_budget_daily_within_limit(self):
        from app.core.token_budget import check_budget
        with patch("app.core.token_budget.get_daily_usage") as mock_daily:
            mock_daily.return_value = {"total_tokens": 5000}
            result = check_budget(tenant_id=1, daily_limit=10000, monthly_limit=0)
            self.assertTrue(result["allowed"])
            self.assertEqual(result["daily_remaining"], 5000)

    def test_check_budget_monthly_exceeded(self):
        from app.core.token_budget import check_budget
        with patch("app.core.token_budget.get_daily_usage") as mock_daily, \
             patch("app.core.token_budget.get_monthly_usage") as mock_monthly:
            mock_daily.return_value = {"total_tokens": 1000}
            mock_monthly.return_value = {"total_tokens": 600000}
            result = check_budget(tenant_id=1, daily_limit=10000, monthly_limit=500000)
            self.assertFalse(result["allowed"])
            self.assertIn("Monthly token limit exceeded", result["reason"])

    def test_record_token_usage_skips_zero(self):
        """Should not attempt DB write for zero tokens."""
        from app.core.token_budget import record_token_usage
        with patch("app.core.token_budget._get_engine") as mock_engine:
            record_token_usage(1, "deepseek-chat", 0, 0)
            mock_engine.assert_not_called()

    def test_get_usage_summary_structure(self):
        from app.core.token_budget import get_usage_summary
        with patch("app.core.token_budget.get_daily_usage") as mock_daily, \
             patch("app.core.token_budget.get_monthly_usage") as mock_monthly, \
             patch("app.core.token_budget.get_tenant_budget") as mock_budget:
            mock_daily.return_value = {"total_tokens": 1000, "total_requests": 5}
            mock_monthly.return_value = {"total_tokens": 20000, "total_requests": 100}
            mock_budget.return_value = None  # No budget configured
            summary = get_usage_summary(tenant_id=1)
            self.assertIn("today", summary)
            self.assertIn("this_month", summary)
            self.assertIn("budget", summary)


# ---------------------------------------------------------------------------
# Integration: Verify all Phase 2 modules import cleanly
# ---------------------------------------------------------------------------

class TestPhase2Imports(unittest.TestCase):
    """Smoke test: all Phase 2 modules can be imported."""

    def test_import_middleware(self):
        from app.core.middleware import RateLimitMiddleware, RequestTimeoutMiddleware
        self.assertIsNotNone(RateLimitMiddleware)
        self.assertIsNotNone(RequestTimeoutMiddleware)

    def test_import_cache(self):
        from app.core.cache import TenantCache, get_cache
        self.assertIsNotNone(TenantCache)
        self.assertIsNotNone(get_cache)

    def test_import_token_budget(self):
        from app.core.token_budget import (
            record_token_usage,
            get_daily_usage,
            get_monthly_usage,
            check_budget,
            get_usage_summary,
        )
        self.assertTrue(callable(record_token_usage))
        self.assertTrue(callable(check_budget))

    def test_import_metrics_phase2(self):
        from app.core.metrics import (
            DB_POOL_SIZE,
            DB_POOL_CHECKED_IN,
            DB_POOL_CHECKED_OUT,
            DB_POOL_OVERFLOW,
            QDRANT_FALLBACK_TOTAL,
            RATE_LIMIT_BACKEND,
            collect_pool_stats,
        )
        self.assertIsNotNone(DB_POOL_SIZE)
        self.assertTrue(callable(collect_pool_stats))

    def test_import_embedder_async(self):
        from app.knowledge.embedder import BaseEmbedder
        self.assertTrue(asyncio.iscoroutinefunction(BaseEmbedder.embed_text_async))


if __name__ == "__main__":
    unittest.main()
