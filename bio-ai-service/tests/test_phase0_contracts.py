"""Phase 0 contract tests.

Goal: lock API response contracts + basic middleware behaviors without requiring
external dependencies (Redis/Qdrant/Java).

These tests must be stable and fast.
"""

import json
from datetime import datetime, timedelta
from unittest.mock import MagicMock

import pytest
from fastapi.testclient import TestClient

from app.main import app  # noqa: E402


def _setup_auth_redis_mock(monkeypatch: pytest.MonkeyPatch) -> MagicMock:
    """Patch auth Redis client in a way that is stable regardless of import order."""
    import app.core.auth as auth_module

    mock_redis_client = MagicMock()
    mock_redis_client.get.return_value = None
    mock_redis_client.ping.return_value = True

    monkeypatch.setattr(auth_module.redis, "from_url", MagicMock(return_value=mock_redis_client))
    auth_module._token_validator = None

    return mock_redis_client


@pytest.fixture(autouse=True)
def _reset_mocks(monkeypatch: pytest.MonkeyPatch):
    mock_client = _setup_auth_redis_mock(monkeypatch)
    yield mock_client


@pytest.fixture()
def client() -> TestClient:
    return TestClient(app)


def _assert_common_result_envelope(payload: dict):
    assert isinstance(payload, dict)
    assert "code" in payload
    assert "msg" in payload
    assert "data" in payload


class TestPhase0Contracts:
    def test_health_contract(self, client: TestClient):
        resp = client.get("/ai-api/v1/health")
        assert resp.status_code == 200

        # Trace header should always exist
        assert resp.headers.get("X-Trace-ID")

        body = resp.json()
        _assert_common_result_envelope(body)
        assert body["code"] == 0

        data = body["data"]
        assert data["service"] == "bio-ai-service"
        assert data["status"] in ["healthy", "degraded"]
        assert "timestamp" in data

    def test_metrics_endpoint_basic(self, client: TestClient):
        resp = client.get("/ai-api/v1/metrics")
        assert resp.status_code == 200

        # Prometheus payload
        text = resp.text
        assert "bio_ai_requests_total" in text

    def test_auth_missing_token_returns_401_common_result(self, client: TestClient):
        resp = client.get("/ai-api/v1/health/auth")
        assert resp.status_code == 401

        body = resp.json()
        _assert_common_result_envelope(body)
        assert body["code"] != 0

    def test_auth_invalid_token_returns_401_common_result(self, client: TestClient):
        resp = client.get(
            "/ai-api/v1/health/auth", headers={"Authorization": "Bearer invalid-token"}
        )
        assert resp.status_code == 401

        body = resp.json()
        _assert_common_result_envelope(body)
        assert body["code"] != 0

    def test_auth_valid_token_returns_user(self, client: TestClient):
        import app.core.auth as auth_module

        token_data = {
            "accessToken": "phase0-token",
            "userId": 100,
            "tenantId": 2,
            "userType": 1,
            "expiresTime": (datetime.now() + timedelta(hours=1)).strftime(
                "%Y-%m-%dT%H:%M:%S"
            ),
        }
        validator = auth_module.get_token_validator()
        validator.redis_client.get.return_value = json.dumps(token_data)

        resp = client.get(
            "/ai-api/v1/health/auth",
            headers={"Authorization": "Bearer phase0-token"},
        )
        assert resp.status_code == 200

        body = resp.json()
        _assert_common_result_envelope(body)
        assert body["code"] == 0
        assert body["data"]["user_id"] == 100
        assert body["data"]["tenant_id"] == 2

    def test_tenant_context_token_priority_over_header(self, client: TestClient):
        import app.core.auth as auth_module

        token_data = {
            "accessToken": "phase0-token",
            "userId": 100,
            "tenantId": 2,
            "userType": 1,
            "expiresTime": (datetime.now() + timedelta(hours=1)).strftime(
                "%Y-%m-%dT%H:%M:%S"
            ),
        }
        validator = auth_module.get_token_validator()
        validator.redis_client.get.return_value = json.dumps(token_data)

        resp = client.get(
            "/ai-api/v1/health/tenant",
            headers={
                "Authorization": "Bearer phase0-token",
                "tenant-id": "999",
            },
        )
        assert resp.status_code == 200

        body = resp.json()
        _assert_common_result_envelope(body)
        assert body["code"] == 0

        # Token takes priority
        assert body["data"]["from_token"]["tenant_id"] == 2
        assert body["data"]["tenant_id"] == 2
