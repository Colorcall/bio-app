import json
from datetime import datetime, timedelta
from typing import Any, Dict, List, Optional
from unittest.mock import MagicMock

import pytest
from fastapi.testclient import TestClient


def _setup_auth_redis_mock(monkeypatch: pytest.MonkeyPatch) -> MagicMock:
    import app.core.auth as auth_module

    mock_redis_client = MagicMock()
    mock_redis_client.get.return_value = None
    mock_redis_client.ping.return_value = True

    monkeypatch.setattr(auth_module.redis, "from_url", MagicMock(return_value=mock_redis_client))
    auth_module._token_validator = None

    return mock_redis_client


def _make_token_json(tenant_id: int, user_id: int = 100) -> str:
    token_data = {
        "accessToken": "phase2-token",
        "userId": user_id,
        "tenantId": tenant_id,
        "userType": 1,
        "expiresTime": (datetime.now() + timedelta(hours=1)).strftime("%Y-%m-%dT%H:%M:%S"),
    }
    return json.dumps(token_data)


class _InMemoryJobStore:
    def __init__(self):
        self.jobs: Dict[str, Dict[str, Any]] = {}

    def create(self, tenant_id: int, job_type: str, payload: Dict[str, Any]) -> Dict[str, Any]:
        import uuid

        job_id = str(uuid.uuid4())
        now = datetime.now()
        job = {
            "id": job_id,
            "tenant_id": tenant_id,
            "type": job_type,
            "status": "pending",
            "progress": 0,
            "payload": payload,
            "result": None,
            "error": None,
            "created_at": now,
            "updated_at": now,
        }
        self.jobs[job_id] = job
        return job

    def get(self, job_id: str, tenant_id: int) -> Optional[Dict[str, Any]]:
        job = self.jobs.get(job_id)
        if not job:
            return None
        if job["tenant_id"] != tenant_id:
            return None
        return job

    def list(self, tenant_id: int) -> List[Dict[str, Any]]:
        return [j for j in self.jobs.values() if j["tenant_id"] == tenant_id]

    def update(self, job_id: str, tenant_id: int, updates: Dict[str, Any]) -> bool:
        job = self.get(job_id, tenant_id)
        if not job:
            return False
        job.update({k: v for k, v in updates.items() if v is not None})
        job["updated_at"] = datetime.now()
        return True


class _FakeJobQueue:
    def __init__(self, store: _InMemoryJobStore):
        self.store = store

    async def start(self) -> None:
        return None

    async def stop(self) -> None:
        return None

    async def create_and_enqueue(
        self,
        tenant_id: int,
        user_id: Optional[int],
        job_type: str,
        payload: Dict[str, Any],
        idempotency_key: Optional[str] = None,
    ) -> Dict[str, Any]:
        return self.store.create(tenant_id=tenant_id, job_type=job_type, payload=payload)

    async def cancel(self, tenant_id: int, job_id: str) -> bool:
        return self.store.update(job_id, tenant_id, {"status": "canceled"})

    async def retry(self, tenant_id: int, job_id: str) -> bool:
        return self.store.update(job_id, tenant_id, {"status": "pending", "progress": 0, "result": None, "error": None})


@pytest.fixture(autouse=True)
def _patch_phase2(monkeypatch: pytest.MonkeyPatch):
    mock_client = _setup_auth_redis_mock(monkeypatch)

    store = _InMemoryJobStore()
    fake_queue = _FakeJobQueue(store)

    import app.api.v1.jobs as jobs_api
    import app.api.v1.knowledge as knowledge_api
    import app.core.job_queue as job_queue_module

    monkeypatch.setattr(job_queue_module, "get_job_queue", lambda: fake_queue)
    monkeypatch.setattr(jobs_api, "get_job_queue", lambda: fake_queue)
    monkeypatch.setattr(knowledge_api, "get_job_queue", lambda: fake_queue)

    monkeypatch.setattr(jobs_api, "db_get_job", store.get)
    monkeypatch.setattr(
        jobs_api,
        "db_list_jobs",
        lambda tenant_id, job_type=None, status=None, limit=50, offset=0: store.list(tenant_id)[offset:offset+limit],
    )
    monkeypatch.setattr(jobs_api, "db_count_jobs", lambda tenant_id, job_type=None, status=None: len(store.list(tenant_id)))
    monkeypatch.setattr(knowledge_api, "db_get_job", store.get)

    yield {"redis": mock_client, "store": store, "queue": fake_queue}


@pytest.fixture()
def client() -> TestClient:
    from app.main import app

    return TestClient(app)


def _assert_common_result_envelope(payload: dict):
    assert isinstance(payload, dict)
    assert "code" in payload
    assert "msg" in payload
    assert "data" in payload


def _auth_headers(tenant_id: int) -> Dict[str, str]:
    return {
        "Authorization": "Bearer phase2-token",
        "tenant-id": str(tenant_id),
    }


class TestPhase2JobsContract:
    def test_create_job_returns_job_id(self, client: TestClient):
        import app.core.auth as auth_module

        validator = auth_module.get_token_validator()
        validator.redis_client.get.return_value = _make_token_json(tenant_id=2, user_id=101)

        resp = client.post(
            "/ai-api/v1/jobs",
            headers=_auth_headers(2),
            json={"type": "document_process", "payload": {"doc_id": "d1"}},
        )
        assert resp.status_code == 200

        body = resp.json()
        _assert_common_result_envelope(body)
        assert body["code"] == 0
        assert "job_id" in body["data"]

    def test_get_job_is_tenant_isolated(self, client: TestClient):
        import app.core.auth as auth_module

        validator = auth_module.get_token_validator()
        validator.redis_client.get.return_value = _make_token_json(tenant_id=2, user_id=101)

        create = client.post(
            "/ai-api/v1/jobs",
            headers=_auth_headers(2),
            json={"type": "document_process", "payload": {"doc_id": "d2"}},
        ).json()
        job_id = create["data"]["job_id"]

        # same tenant can read
        r1 = client.get(f"/ai-api/v1/jobs/{job_id}", headers=_auth_headers(2))
        assert r1.status_code == 200
        assert r1.json()["code"] == 0

        # different tenant cannot read
        validator.redis_client.get.return_value = _make_token_json(tenant_id=3, user_id=102)
        r2 = client.get(f"/ai-api/v1/jobs/{job_id}", headers=_auth_headers(3))
        assert r2.status_code == 200
        assert r2.json()["code"] != 0

    def test_list_jobs(self, client: TestClient):
        import app.core.auth as auth_module

        validator = auth_module.get_token_validator()
        validator.redis_client.get.return_value = _make_token_json(tenant_id=2, user_id=101)

        client.post(
            "/ai-api/v1/jobs",
            headers=_auth_headers(2),
            json={"type": "document_process", "payload": {"doc_id": "d3"}},
        )

        resp = client.get("/ai-api/v1/jobs", headers=_auth_headers(2))
        assert resp.status_code == 200
        body = resp.json()
        _assert_common_result_envelope(body)
        assert body["code"] == 0
        assert isinstance(body["data"], dict)
        assert isinstance(body["data"]["items"], list)
        assert body["data"]["total"] >= 1

    def test_cancel_and_retry(self, client: TestClient):
        import app.core.auth as auth_module

        validator = auth_module.get_token_validator()
        validator.redis_client.get.return_value = _make_token_json(tenant_id=2, user_id=101)

        create = client.post(
            "/ai-api/v1/jobs",
            headers=_auth_headers(2),
            json={"type": "document_process", "payload": {"doc_id": "d4"}},
        ).json()
        job_id = create["data"]["job_id"]

        cancel = client.post(f"/ai-api/v1/jobs/{job_id}/cancel", headers=_auth_headers(2))
        assert cancel.status_code == 200
        assert cancel.json()["code"] == 0

        retry = client.post(f"/ai-api/v1/jobs/{job_id}/retry", headers=_auth_headers(2))
        assert retry.status_code == 200
        assert retry.json()["code"] == 0


class TestPhase2TasksBackwardCompat:
    def test_tasks_endpoint_reads_job(self, client: TestClient, _patch_phase2):
        import app.core.auth as auth_module

        store: _InMemoryJobStore = _patch_phase2["store"]

        validator = auth_module.get_token_validator()
        validator.redis_client.get.return_value = _make_token_json(tenant_id=2, user_id=101)

        job = store.create(tenant_id=2, job_type="document_process", payload={"doc_id": "d5"})

        resp = client.get(f"/ai-api/v1/tasks/{job['id']}", headers=_auth_headers(2))
        assert resp.status_code == 200
        body = resp.json()
        _assert_common_result_envelope(body)
        assert body["code"] == 0
        assert body["data"]["task_id"] == job["id"]
        assert body["data"]["task_type"] == "document_process"
