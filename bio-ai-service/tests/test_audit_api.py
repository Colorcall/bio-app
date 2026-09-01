import sys
from datetime import datetime
from unittest.mock import MagicMock

import pytest


# Mock redis before importing app
mock_redis_client = MagicMock()
mock_redis_client.get.return_value = None
mock_redis_client.ping.return_value = True

mock_redis_module = MagicMock()
mock_redis_module.from_url.return_value = mock_redis_client
sys.modules['redis'] = mock_redis_module


@pytest.fixture(autouse=True)
def reset_mock_redis():
    mock_redis_client.get.return_value = None
    mock_redis_client.ping.return_value = True
    yield


@pytest.fixture
def client():
    from fastapi.testclient import TestClient
    from app.main import app

    c = TestClient(app)
    yield c
    c.app.dependency_overrides = {}


def _set_user(client, user_id: int, tenant_id: int, user_type: int):
    from app.core.auth import get_current_user, TokenPayload

    async def _override():
        return TokenPayload(
            raw_token="test-token",
            user_id=user_id,
            tenant_id=tenant_id,
            user_type=user_type,
            expires_time=datetime.now(),
        )

    client.app.dependency_overrides[get_current_user] = _override


class TestAuditLogsApi:
    def test_list_audit_logs_admin_uses_db(self, client, monkeypatch):
        from app.api.v1 import db_service

        count_calls = {}
        list_calls = {}

        def _count(**kwargs):
            count_calls.update(kwargs)
            return 2

        def _list(**kwargs):
            list_calls.update(kwargs)
            return [
                {
                    "id": "a1",
                    "tenant_id": 1,
                    "user_id": 100,
                    "action": "data_chat.query",
                    "status": "success",
                    "resource": "ds1",
                    "request_summary": "q",
                    "response_time_ms": 12,
                    "row_count": 3,
                    "error_message": None,
                    "metadata": {"k": "v"},
                    "created_at": datetime(2026, 1, 3, 10, 0, 0),
                }
            ]

        monkeypatch.setattr(db_service, "db_count_audit_logs", _count)
        monkeypatch.setattr(db_service, "db_list_audit_logs", _list)

        _set_user(client, user_id=1, tenant_id=1, user_type=2)  # ADMIN=2
        resp = client.get(
            "/ai-api/v1/audit/logs",
            params={"userId": 100, "limit": 10, "offset": 0},
        )
        assert resp.status_code == 200
        data = resp.json()
        assert data["code"] == 0
        assert data["data"]["source"] == "db"
        assert data["data"]["total"] == 2
        assert len(data["data"]["items"]) == 1

        # admin uses userId param
        assert count_calls.get("user_id") == 100
        assert list_calls.get("user_id") == 100

    def test_list_audit_logs_member_forces_self(self, client, monkeypatch):
        from app.api.v1 import db_service

        count_calls = {}

        def _count(**kwargs):
            count_calls.update(kwargs)
            return 0

        def _list(**kwargs):
            return []

        monkeypatch.setattr(db_service, "db_count_audit_logs", _count)
        monkeypatch.setattr(db_service, "db_list_audit_logs", _list)

        _set_user(client, user_id=7, tenant_id=1, user_type=1)  # MEMBER=1
        resp = client.get(
            "/ai-api/v1/audit/logs",
            params={"userId": 100},
        )
        assert resp.status_code == 200
        data = resp.json()
        assert data["code"] == 0

        # non-admin always sees self
        assert count_calls.get("user_id") == 7

    def test_list_audit_logs_fallback_to_memory(self, client, monkeypatch):
        from app.api.v1 import db_service
        from app.core import audit as audit_core

        def _count(**kwargs):
            raise Exception("db down")

        monkeypatch.setattr(db_service, "db_count_audit_logs", _count)

        total_items = [
            {
                "id": "m1",
                "timestamp": "2026-01-03T10:00:00",
                "tenant_id": 1,
                "user_id": 1,
                "action": "data_chat.query",
                "status": "success",
                "resource": "ds1",
                "request_summary": "q",
                "response_time_ms": 12,
                "row_count": 3,
                "error_message": None,
                "metadata": {"k": "v"},
            }
        ]

        def _query(**kwargs):
            limit = int(kwargs.get("limit") or 100)
            offset = int(kwargs.get("offset") or 0)
            items = total_items
            return items[offset: offset + limit]

        monkeypatch.setattr(audit_core, "query_audit_logs", _query)

        _set_user(client, user_id=1, tenant_id=1, user_type=2)
        resp = client.get(
            "/ai-api/v1/audit/logs",
            params={"limit": 10, "offset": 0},
        )
        assert resp.status_code == 200
        data = resp.json()
        assert data["code"] == 0
        assert data["data"]["source"] == "memory"
        assert data["data"]["total"] == 1
        assert len(data["data"]["items"]) == 1
