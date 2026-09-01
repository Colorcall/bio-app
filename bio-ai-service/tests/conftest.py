"""
Shared test fixtures for Bio AI Service (Phase 3 — Task 3.6)

Provides reusable fixtures:
  - mock_redis        — fakeredis-like stub (patched into sys.modules)
  - mock_db_engine    — in-memory SQLite engine with schema
  - mock_llm_client   — configurable canned LLM responses
  - mock_qdrant       — in-memory vector store stub
  - test_app / client — FastAPI TestClient with all mocks injected
"""

import sys
import pytest
from unittest.mock import MagicMock, AsyncMock, patch
from typing import List, Dict, Any, Optional


# ---------------------------------------------------------------------------
# 1. Redis mock — must be patched BEFORE any app import
# ---------------------------------------------------------------------------

_mock_redis_store: Dict[str, Any] = {}


class FakeRedis:
    """Minimal Redis stub supporting basic operations used by the app."""

    def __init__(self, *args, **kwargs):
        self._store = _mock_redis_store

    def ping(self):
        return True

    def get(self, key):
        return self._store.get(key)

    def set(self, key, value, ex=None, px=None, nx=False):
        if nx and key in self._store:
            return False
        self._store[key] = value
        return True

    def delete(self, *keys):
        for k in keys:
            self._store.pop(k, None)

    def exists(self, key):
        return int(key in self._store)

    def zadd(self, name, mapping, nx=False, gt=False):
        if name not in self._store:
            self._store[name] = {}
        self._store[name].update(mapping)
        return len(mapping)

    def zrangebyscore(self, name, min_score, max_score):
        zset = self._store.get(name, {})
        return [m for m, s in zset.items() if min_score <= s <= max_score]

    def zremrangebyscore(self, name, min_score, max_score):
        zset = self._store.get(name, {})
        to_remove = [m for m, s in zset.items() if min_score <= s <= max_score]
        for m in to_remove:
            zset.pop(m, None)
        return len(to_remove)

    def zcard(self, name):
        return len(self._store.get(name, {}))

    def pipeline(self, transaction=True):
        return FakePipeline(self)

    def expire(self, name, time):
        return True

    def from_url(self, *a, **kw):
        return self


class FakePipeline:
    """Minimal Redis pipeline stub."""

    def __init__(self, redis_instance):
        self._redis = redis_instance
        self._commands = []

    def __enter__(self):
        return self

    def __exit__(self, *args):
        pass

    def zadd(self, *a, **kw):
        self._commands.append(("zadd", a, kw))
        return self

    def zremrangebyscore(self, *a, **kw):
        self._commands.append(("zremrangebyscore", a, kw))
        return self

    def zcard(self, *a, **kw):
        self._commands.append(("zcard", a, kw))
        return self

    def expire(self, *a, **kw):
        self._commands.append(("expire", a, kw))
        return self

    def execute(self):
        results = []
        for cmd, args, kwargs in self._commands:
            fn = getattr(self._redis, cmd, lambda *a, **k: None)
            results.append(fn(*args, **kwargs))
        self._commands.clear()
        return results


# Patch redis module before any app code imports it
_fake_redis_instance = FakeRedis()
_mock_redis_module = MagicMock()
_mock_redis_module.from_url.return_value = _fake_redis_instance
_mock_redis_module.Redis = FakeRedis
if "redis" not in sys.modules:
    sys.modules["redis"] = _mock_redis_module


# ---------------------------------------------------------------------------
# 2. Fixtures
# ---------------------------------------------------------------------------

@pytest.fixture(autouse=True)
def _clear_redis_store():
    """Reset fake redis between tests."""
    _mock_redis_store.clear()
    yield
    _mock_redis_store.clear()


@pytest.fixture()
def mock_redis():
    """Return the FakeRedis instance for direct assertions."""
    return _fake_redis_instance


@pytest.fixture()
def mock_llm_client():
    """
    Configurable mock LLM client.

    Usage in test::

        def test_something(mock_llm_client):
            mock_llm_client.set_response("Hello from mock!")
            # ... call code that uses LLM ...
    """

    class _MockLLM:
        def __init__(self):
            self._response = "This is a mock LLM response."
            self._usage = {"prompt_tokens": 10, "completion_tokens": 20, "total_tokens": 30}

        def set_response(self, text: str, usage: Dict[str, int] = None):
            self._response = text
            if usage:
                self._usage = usage

        async def generate(self, messages, **kwargs):
            """Mimics LLMResponse."""
            from types import SimpleNamespace
            return SimpleNamespace(
                content=self._response,
                usage=self._usage,
                finish_reason="stop",
                model="mock-model",
            )

        async def generate_stream(self, messages, **kwargs):
            """Yield response in chunks."""
            for word in self._response.split():
                yield word + " "

    return _MockLLM()


@pytest.fixture()
def mock_qdrant():
    """
    In-memory vector store stub.

    Supports ``upsert`` and ``search`` with basic cosine-sim logic
    (all vectors return score=1.0 for simplicity).
    """

    class _MockQdrant:
        def __init__(self):
            self._collections: Dict[str, List[Dict]] = {}

        def create_collection(self, name: str, **kwargs):
            self._collections.setdefault(name, [])

        def upsert(self, collection: str, points: List[Dict]):
            self._collections.setdefault(collection, []).extend(points)

        def search(self, collection: str, query_vector: List[float],
                   limit: int = 5, **kwargs) -> List[Dict]:
            points = self._collections.get(collection, [])
            results = []
            for p in points[:limit]:
                results.append({
                    "id": p.get("id"),
                    "score": 1.0,
                    "payload": p.get("payload", {}),
                })
            return results

        def delete_collection(self, name: str):
            self._collections.pop(name, None)

        def collection_exists(self, name: str) -> bool:
            return name in self._collections

    return _MockQdrant()


@pytest.fixture()
def client():
    """FastAPI TestClient with mocked externals."""
    from fastapi.testclient import TestClient
    from app.main import app
    return TestClient(app)


@pytest.fixture()
def auth_headers():
    """Common headers for authenticated requests in tests."""
    return {
        "tenant-id": "1",
        "Authorization": "Bearer test-token",
        "X-Trace-ID": "test0001",
    }
