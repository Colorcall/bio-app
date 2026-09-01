"""Phase 1 contract tests.

Goal: verify /config, /health/live, /health/ready endpoints work correctly
and return the expected response structure.
"""

import sys
from unittest.mock import MagicMock, patch, AsyncMock

import pytest
from fastapi.testclient import TestClient


# Mock redis BEFORE importing app
mock_redis_client = MagicMock()
mock_redis_client.get.return_value = None
mock_redis_client.ping.return_value = True

mock_redis_module = MagicMock()
mock_redis_module.from_url.return_value = mock_redis_client
sys.modules["redis"] = mock_redis_module

from app.main import app  # noqa: E402
from app.core.health_checker import DependencyHealth, DependencyStatus  # noqa: E402


@pytest.fixture()
def client() -> TestClient:
    return TestClient(app)


def _assert_common_result_envelope(payload: dict):
    assert isinstance(payload, dict)
    assert "code" in payload
    assert "msg" in payload
    assert "data" in payload


class TestPhase1LivenessProbe:
    """Liveness probe tests"""

    def test_liveness_returns_ok(self, client: TestClient):
        """Liveness probe should always return ok when service is running"""
        resp = client.get("/ai-api/v1/health/live")
        assert resp.status_code == 200

        body = resp.json()
        _assert_common_result_envelope(body)
        assert body["code"] == 0
        assert body["data"]["status"] == "ok"


class TestPhase1ReadinessProbe:
    """Readiness probe tests"""

    def test_readiness_structure(self, client: TestClient):
        """Readiness probe returns correct structure"""
        resp = client.get("/ai-api/v1/health/ready")
        assert resp.status_code == 200

        body = resp.json()
        _assert_common_result_envelope(body)
        assert body["code"] == 0
        assert "status" in body["data"]
        assert "deps" in body["data"]
        assert "redis" in body["data"]["deps"]

    def test_readiness_with_redis_ok(self, client: TestClient):
        """Readiness returns ok when Redis is connected"""
        mock_redis_client.ping.return_value = True

        with patch("app.core.auth.get_token_validator") as mock_validator:
            mock_validator.return_value.is_connected.return_value = True

            resp = client.get("/ai-api/v1/health/ready")
            body = resp.json()

            assert body["code"] == 0
            assert body["data"]["status"] == "ok"
            assert body["data"]["deps"]["redis"] == "ok"


class TestPhase1ConfigEndpoint:
    """Config endpoint tests"""

    def test_config_structure(self, client: TestClient):
        """Config endpoint returns expected structure"""
        with patch("app.core.health_checker.HealthChecker.check_all", new_callable=AsyncMock) as mock_check:
            mock_check.return_value = {
                "redis": DependencyHealth(name="redis", status=DependencyStatus.OK, latency_ms=1.0),
                "mysql": DependencyHealth(name="mysql", status=DependencyStatus.OK, latency_ms=2.0),
                "qdrant": DependencyHealth(name="qdrant", status=DependencyStatus.DOWN, message="timeout"),
                "java_api": DependencyHealth(name="java_api", status=DependencyStatus.OK, latency_ms=5.0),
            }

            resp = client.get("/ai-api/v1/config")
            assert resp.status_code == 200

            body = resp.json()
            _assert_common_result_envelope(body)
            assert body["code"] == 0

            data = body["data"]
            assert "version" in data
            assert "build_time" in data
            assert "git_commit" in data
            assert "features" in data
            assert "deps" in data
            assert "model_routing" in data

    def test_config_features_structure(self, client: TestClient):
        """Config endpoint returns feature flags"""
        with patch("app.core.health_checker.HealthChecker.check_all", new_callable=AsyncMock) as mock_check:
            mock_check.return_value = {
                "redis": DependencyHealth(name="redis", status=DependencyStatus.OK),
                "mysql": DependencyHealth(name="mysql", status=DependencyStatus.OK),
                "qdrant": DependencyHealth(name="qdrant", status=DependencyStatus.OK),
                "java_api": DependencyHealth(name="java_api", status=DependencyStatus.OK),
            }

            resp = client.get("/ai-api/v1/config")
            body = resp.json()

            features = body["data"]["features"]
            assert "enable_dept_permission" in features
            assert "enable_bi_analyze" in features
            assert "enable_schema_linking" in features
            assert "enable_model_routing" in features

    def test_config_deps_structure(self, client: TestClient):
        """Config endpoint returns dependency health info"""
        with patch("app.core.health_checker.HealthChecker.check_all", new_callable=AsyncMock) as mock_check:
            mock_check.return_value = {
                "redis": DependencyHealth(name="redis", status=DependencyStatus.OK, latency_ms=1.5, message="Connected"),
                "mysql": DependencyHealth(name="mysql", status=DependencyStatus.DOWN, message="Connection refused"),
                "qdrant": DependencyHealth(name="qdrant", status=DependencyStatus.DEGRADED, latency_ms=500.0),
                "java_api": DependencyHealth(name="java_api", status=DependencyStatus.OK, latency_ms=10.0),
            }

            resp = client.get("/ai-api/v1/config")
            body = resp.json()

            deps = body["data"]["deps"]
            assert "redis" in deps
            assert "mysql" in deps
            assert "qdrant" in deps
            assert "java_api" in deps
            assert "llm" in deps

            # Check redis structure
            redis_dep = deps["redis"]
            assert redis_dep["name"] == "redis"
            assert redis_dep["status"] == "ok"
            assert redis_dep["latency_ms"] == 1.5

            # Check mysql is down
            mysql_dep = deps["mysql"]
            assert mysql_dep["status"] == "down"
            assert "refused" in mysql_dep["message"].lower()


class TestPhase1HealthCheckerUnit:
    """Unit tests for HealthChecker"""

    def test_dependency_status_enum(self):
        """DependencyStatus enum has expected values"""
        assert DependencyStatus.OK.value == "ok"
        assert DependencyStatus.DEGRADED.value == "degraded"
        assert DependencyStatus.DOWN.value == "down"
        assert DependencyStatus.UNKNOWN.value == "unknown"

    def test_dependency_health_to_dict(self):
        """DependencyHealth serializes correctly"""
        health = DependencyHealth(
            name="test",
            status=DependencyStatus.OK,
            latency_ms=1.5,
            message="Connected",
            details={"host": "localhost"}
        )

        d = health.to_dict()
        assert d["name"] == "test"
        assert d["status"] == "ok"
        assert d["latency_ms"] == 1.5
        assert d["message"] == "Connected"
        assert d["details"]["host"] == "localhost"
