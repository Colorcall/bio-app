"""
Phase 1 Refactor Tests

Tests for:
- 1.1 Domain repositories (CRUD with SQLite in-memory)
- 1.2 ORM models
- 1.3 Tenant filter event listener
- 1.5 Bare except fixes (verified by grep — no runtime test needed)
- 1.6 Alembic migration config
- 1.7 Workflow persistence via WorkflowRepository
- 1.8 Report persistence via ReportRepository
"""

import json
import uuid
import pytest
from datetime import datetime

from sqlalchemy import create_engine, event, text
from sqlalchemy.orm import sessionmaker

from app.models.db.base import Base
from app.models.db.api_key import BioAiApiKey
from app.models.db.model_config import BioAiModelConfig
from app.models.db.conversation import BioAiConversation
from app.models.db.message import BioAiMessage
from app.models.db.knowledge_base import BioAiKnowledgeBase
from app.models.db.document import BioAiDocument
from app.models.db.datasource import BioAiDatasource
from app.models.db.query_history import BioAiQueryHistory
from app.models.db.audit_log import BioAiAuditLog
from app.models.db.job import BioAiJob
from app.models.db.workflow_definition import BioAiWorkflowDefinition
from app.models.db.report import BioAiReport

from app.repositories.base_repo import BaseRepository, reset_engine
from app.repositories.api_key_repo import ApiKeyRepository
from app.repositories.model_config_repo import ModelConfigRepository
from app.repositories.conversation_repo import ConversationRepository
from app.repositories.knowledge_repo import KnowledgeRepository
from app.repositories.datasource_repo import DatasourceRepository
from app.repositories.query_history_repo import QueryHistoryRepository
from app.repositories.audit_repo import AuditRepository
from app.repositories.job_repo import JobRepository
from app.repositories.workflow_repo import WorkflowRepository
from app.repositories.report_repo import ReportRepository


# ---------------------------------------------------------------------------
# Fixtures
# ---------------------------------------------------------------------------

TENANT_A = 1001
TENANT_B = 2002


@pytest.fixture(autouse=True)
def setup_sqlite_engine():
    """Create an in-memory SQLite DB with all bio_ai_* tables for each test."""
    engine = create_engine("sqlite:///:memory:", echo=False)
    Base.metadata.create_all(engine)
    reset_engine(engine)
    yield engine
    reset_engine(None)


def _make_session_factory(engine):
    return sessionmaker(bind=engine, expire_on_commit=False)


# ===========================================================================
# 1.2  ORM Model Tests
# ===========================================================================

class TestORMModels:
    """Verify that all ORM models can be created in SQLite."""

    def test_all_tables_created(self, setup_sqlite_engine):
        inspector_names = Base.metadata.tables.keys()
        expected = {
            "bio_ai_api_key", "bio_ai_model_config", "bio_ai_conversation",
            "bio_ai_message", "bio_ai_knowledge_base", "bio_ai_document",
            "bio_ai_datasource", "bio_ai_query_history", "bio_ai_audit_log",
            "bio_ai_job", "bio_ai_workflow_definition", "bio_ai_report",
        }
        assert expected.issubset(set(inspector_names))

    def test_api_key_model_persisted(self):
        """Verify defaults fire upon DB INSERT."""
        from app.repositories.base_repo import get_session_factory
        session = get_session_factory()()
        obj = BioAiApiKey(
            tenant_id=TENANT_A, provider="deepseek",
            name="test", api_key="sk-xxx",
        )
        session.add(obj)
        session.commit()
        session.refresh(obj)
        assert obj.provider == "deepseek"
        assert obj.deleted == 0
        assert obj.id is not None
        session.close()

    def test_workflow_definition_model_persisted(self):
        from app.repositories.base_repo import get_session_factory
        session = get_session_factory()()
        obj = BioAiWorkflowDefinition(
            id="wf-1", tenant_id=TENANT_A, name="test workflow",
        )
        session.add(obj)
        session.commit()
        session.refresh(obj)
        assert obj.status == "draft"
        assert obj.version == 1
        session.close()

    def test_report_model_persisted(self):
        from app.repositories.base_repo import get_session_factory
        session = get_session_factory()()
        obj = BioAiReport(
            id="rpt-1", tenant_id=TENANT_A, title="Test Report",
        )
        session.add(obj)
        session.commit()
        session.refresh(obj)
        assert obj.status == "pending"
        session.close()


# ===========================================================================
# 1.1  Repository CRUD Tests
# ===========================================================================

class TestApiKeyRepository:
    def test_create_and_get(self):
        repo = ApiKeyRepository()
        created = repo.create(TENANT_A, "openai", "My Key", "sk-123", "https://api.openai.com")
        assert created["provider"] == "openai"
        assert created["name"] == "My Key"
        fetched = repo.get_by_id(created["id"], TENANT_A)
        assert fetched is not None
        assert fetched["api_key"] == "sk-123"

    def test_tenant_isolation(self):
        repo = ApiKeyRepository()
        repo.create(TENANT_A, "openai", "A-key", "sk-a")
        repo.create(TENANT_B, "deepseek", "B-key", "sk-b")
        a_keys = repo.get_all(TENANT_A)
        b_keys = repo.get_all(TENANT_B)
        assert len(a_keys) == 1
        assert len(b_keys) == 1
        assert a_keys[0]["name"] == "A-key"

    def test_update(self):
        repo = ApiKeyRepository()
        created = repo.create(TENANT_A, "openai", "old", "sk-old")
        updated = repo.update(created["id"], TENANT_A, {"name": "new", "status": "inactive"})
        assert updated["name"] == "new"
        assert updated["status"] == "inactive"

    def test_delete(self):
        repo = ApiKeyRepository()
        created = repo.create(TENANT_A, "openai", "to-delete", "sk-x")
        assert repo.delete(created["id"], TENANT_A) is True
        assert repo.get_by_id(created["id"], TENANT_A) is None

    def test_cross_tenant_access_denied(self):
        repo = ApiKeyRepository()
        created = repo.create(TENANT_A, "openai", "key", "sk-a")
        assert repo.get_by_id(created["id"], TENANT_B) is None
        assert repo.delete(created["id"], TENANT_B) is False


class TestModelConfigRepository:
    def test_upsert_create_and_update(self):
        repo = ModelConfigRepository()
        cfg = repo.upsert("deepseek-chat", TENANT_A, {"enabled": True, "priority": 10})
        assert cfg["model_id"] == "deepseek-chat"
        assert cfg["priority"] == 10
        cfg2 = repo.upsert("deepseek-chat", TENANT_A, {"priority": 20})
        assert cfg2["priority"] == 20

    def test_get_all(self):
        repo = ModelConfigRepository()
        repo.upsert("m1", TENANT_A, {"enabled": True})
        repo.upsert("m2", TENANT_A, {"enabled": False})
        all_cfg = repo.get_all(TENANT_A)
        assert len(all_cfg) == 2
        assert "m1" in all_cfg


class TestConversationRepository:
    def test_create_and_list(self):
        repo = ConversationRepository()
        cid = str(uuid.uuid4())
        repo.create_conversation(cid, TENANT_A, user_id=1, title="Hello")
        convs = repo.list_conversations(TENANT_A)
        assert len(convs) == 1
        assert convs[0]["title"] == "Hello"

    def test_add_and_get_messages(self):
        repo = ConversationRepository()
        cid = str(uuid.uuid4())
        repo.create_conversation(cid, TENANT_A)
        repo.add_message(cid, TENANT_A, "user", "Hi there", {"source": "test"})
        repo.add_message(cid, TENANT_A, "assistant", "Hello!")
        msgs = repo.get_messages(cid, TENANT_A)
        assert len(msgs) == 2
        assert msgs[0]["role"] == "user"
        assert msgs[0]["metadata"] == {"source": "test"}

    def test_delete_conversation_cascades_messages(self):
        repo = ConversationRepository()
        cid = str(uuid.uuid4())
        repo.create_conversation(cid, TENANT_A)
        repo.add_message(cid, TENANT_A, "user", "msg1")
        assert repo.delete_conversation(cid, TENANT_A) is True
        assert repo.get_conversation(cid, TENANT_A) is None
        assert repo.get_messages(cid, TENANT_A) == []

    def test_update_conversation(self):
        repo = ConversationRepository()
        cid = str(uuid.uuid4())
        repo.create_conversation(cid, TENANT_A, title="Old")
        assert repo.update_conversation(cid, TENANT_A, {"title": "New"}) is True
        conv = repo.get_conversation(cid, TENANT_A)
        assert conv["title"] == "New"


class TestKnowledgeRepository:
    def test_kb_crud(self):
        repo = KnowledgeRepository()
        kid = str(uuid.uuid4())
        repo.create_kb(kid, TENANT_A, "Bio KB", "test kb")
        kb = repo.get_kb(kid, TENANT_A)
        assert kb["name"] == "Bio KB"
        assert repo.update_kb(kid, TENANT_A, {"name": "Renamed"}) is True
        assert repo.get_kb(kid, TENANT_A)["name"] == "Renamed"
        assert repo.delete_kb(kid, TENANT_A) is True
        assert repo.get_kb(kid, TENANT_A) is None

    def test_doc_crud(self):
        repo = KnowledgeRepository()
        kid = str(uuid.uuid4())
        did = str(uuid.uuid4())
        repo.create_kb(kid, TENANT_A, "KB")
        repo.create_doc(did, TENANT_A, kid, "file.pdf", "pdf", 1024)
        doc = repo.get_doc(did, TENANT_A)
        assert doc["filename"] == "file.pdf"
        docs = repo.list_docs(kid, TENANT_A)
        assert len(docs) == 1
        assert repo.update_doc(did, TENANT_A, {"status": "completed", "chunk_count": 5}) is True
        assert repo.get_doc(did, TENANT_A)["chunk_count"] == 5
        assert repo.delete_doc(did, TENANT_A) is True
        assert repo.get_doc(did, TENANT_A) is None


class TestDatasourceRepository:
    def test_crud(self):
        repo = DatasourceRepository()
        dsid = str(uuid.uuid4())
        assert repo.create(dsid, TENANT_A, "MyDB", "mysql", "localhost", 3306, "testdb", "root") is True
        ds = repo.get(dsid, TENANT_A)
        assert ds["name"] == "MyDB"
        assert repo.update(dsid, TENANT_A, name="Renamed", status="connected") is True
        assert repo.get(dsid, TENANT_A)["status"] == "connected"
        assert repo.delete(dsid, TENANT_A) is True
        assert repo.get(dsid, TENANT_A) is None

    def test_list(self):
        repo = DatasourceRepository()
        repo.create(str(uuid.uuid4()), TENANT_A, "DS1", "mysql", "h", 3306, "d", "u")
        repo.create(str(uuid.uuid4()), TENANT_A, "DS2", "pg", "h", 5432, "d", "u")
        assert len(repo.list_all(TENANT_A)) == 2


class TestQueryHistoryRepository:
    def test_save_and_list(self):
        repo = QueryHistoryRepository()
        hid = repo.save(TENANT_A, 1, "ds1", "What species?", "SELECT * FROM species", "{}", 10, 50)
        assert hid is not None
        history = repo.list_history(TENANT_A)
        assert len(history) == 1
        assert history[0]["natural_query"] == "What species?"

    def test_update_feedback(self):
        repo = QueryHistoryRepository()
        hid = repo.save(TENANT_A, 1, "ds1", "q", "sql")
        assert repo.update_feedback(hid, TENANT_A, 1) is True
        h = repo.list_history(TENANT_A)
        assert h[0]["feedback"] == 1

    def test_delete(self):
        repo = QueryHistoryRepository()
        hid = repo.save(TENANT_A, 1, "ds1", "q")
        assert repo.delete(hid, TENANT_A) is True
        assert repo.list_history(TENANT_A) == []


class TestAuditRepository:
    def test_save_and_list(self):
        repo = AuditRepository()
        aid = uuid.uuid4().hex[:32]
        assert repo.save(aid, TENANT_A, 1, "query", "success", "datasource", "SELECT...", 100) is True
        logs = repo.list_logs(TENANT_A)
        assert len(logs) == 1
        assert logs[0]["action"] == "query"

    def test_count(self):
        repo = AuditRepository()
        for i in range(5):
            repo.save(uuid.uuid4().hex[:32], TENANT_A, 1, "query", "success")
        assert repo.count(TENANT_A) == 5
        assert repo.count(TENANT_A, action="query") == 5
        assert repo.count(TENANT_A, action="delete") == 0


class TestJobRepository:
    def test_create_and_get(self):
        repo = JobRepository()
        job = repo.create(TENANT_A, "document_process", {"doc_id": "abc"}, created_by=1)
        assert job["type"] == "document_process"
        assert job["status"] == "pending"
        fetched = repo.get(job["id"], TENANT_A)
        assert fetched is not None

    def test_update_and_cancel(self):
        repo = JobRepository()
        job = repo.create(TENANT_A, "embed", {"kb_id": "x"})
        assert repo.update(job["id"], TENANT_A, {"status": "running", "progress": 50}) is True
        j = repo.get(job["id"], TENANT_A)
        assert j["status"] == "running"
        assert j["progress"] == 50
        assert repo.cancel(job["id"], TENANT_A) is True
        assert repo.get(job["id"], TENANT_A)["status"] == "canceled"

    def test_retry(self):
        repo = JobRepository()
        job = repo.create(TENANT_A, "t", {})
        repo.update(job["id"], TENANT_A, {"status": "failed", "error": "boom"})
        assert repo.retry(job["id"], TENANT_A) is True
        j = repo.get(job["id"], TENANT_A)
        assert j["status"] == "pending"
        assert j["error"] is None

    def test_list_and_count(self):
        repo = JobRepository()
        repo.create(TENANT_A, "a", {})
        repo.create(TENANT_A, "b", {})
        assert repo.count(TENANT_A) == 2
        assert len(repo.list_jobs(TENANT_A)) == 2

    def test_get_any_ignores_tenant(self):
        repo = JobRepository()
        job = repo.create(TENANT_A, "x", {})
        assert repo.get_any(job["id"]) is not None

    def test_idempotency_key(self):
        repo = JobRepository()
        repo.create(TENANT_A, "t", {}, idempotency_key="key-1")
        found = repo.get_by_idempotency_key(TENANT_A, "key-1")
        assert found is not None


# ===========================================================================
# 1.7  Workflow Repository Tests
# ===========================================================================

class TestWorkflowRepository:
    def _sample_workflow_data(self, wf_id=None):
        return {
            "id": wf_id or str(uuid.uuid4()),
            "tenant_id": TENANT_A,
            "name": "Test Workflow",
            "description": "A test",
            "nodes": [{"id": "n1", "name": "Start", "type": "start", "config": {}}],
            "edges": [{"id": "e1", "source_node_id": "n1", "target_node_id": "n2"}],
            "input_schema": {"type": "object"},
            "output_schema": {},
            "status": "active",
            "version": 1,
            "execution_count": 0,
            "success_count": 0,
        }

    def test_save_and_get(self):
        repo = WorkflowRepository()
        data = self._sample_workflow_data()
        assert repo.save(data) is True
        fetched = repo.get(data["id"], TENANT_A)
        assert fetched is not None
        assert fetched["name"] == "Test Workflow"
        assert len(fetched["nodes"]) == 1

    def test_update_existing(self):
        repo = WorkflowRepository()
        wid = str(uuid.uuid4())
        data = self._sample_workflow_data(wid)
        repo.save(data)
        data["name"] = "Updated"
        data["execution_count"] = 5
        repo.save(data)
        fetched = repo.get(wid, TENANT_A)
        assert fetched["name"] == "Updated"
        assert fetched["execution_count"] == 5

    def test_list_all(self):
        repo = WorkflowRepository()
        repo.save(self._sample_workflow_data())
        repo.save(self._sample_workflow_data())
        assert len(repo.list_all(TENANT_A)) == 2
        assert len(repo.list_all(TENANT_B)) == 0

    def test_delete(self):
        repo = WorkflowRepository()
        data = self._sample_workflow_data()
        repo.save(data)
        assert repo.delete(data["id"], TENANT_A) is True
        assert repo.get(data["id"], TENANT_A) is None

    def test_update_stats(self):
        repo = WorkflowRepository()
        data = self._sample_workflow_data()
        repo.save(data)
        assert repo.update_stats(data["id"], TENANT_A, 10, 8) is True
        fetched = repo.get(data["id"], TENANT_A)
        assert fetched["execution_count"] == 10
        assert fetched["success_count"] == 8

    def test_tenant_isolation(self):
        repo = WorkflowRepository()
        data = self._sample_workflow_data()
        repo.save(data)
        assert repo.get(data["id"], TENANT_B) is None
        assert repo.delete(data["id"], TENANT_B) is False


# ===========================================================================
# 1.8  Report Repository Tests
# ===========================================================================

class TestReportRepository:
    def test_create_and_get(self):
        repo = ReportRepository()
        rid = str(uuid.uuid4())
        created = repo.create(rid, TENANT_A, user_id=1, title="Species Report",
                              analysis_type="species_distribution", status="pending")
        assert created["title"] == "Species Report"
        fetched = repo.get(rid, TENANT_A)
        assert fetched is not None
        assert fetched["status"] == "pending"

    def test_update(self):
        repo = ReportRepository()
        rid = str(uuid.uuid4())
        repo.create(rid, TENANT_A, title="R")
        assert repo.update(rid, TENANT_A, {
            "status": "completed",
            "result": {"summary": "done"},
            "html_content": "<h1>done</h1>",
            "completed_at": datetime.now(),
        }) is True
        fetched = repo.get(rid, TENANT_A)
        assert fetched["status"] == "completed"
        assert fetched["result"]["summary"] == "done"

    def test_list_reports(self):
        repo = ReportRepository()
        repo.create(str(uuid.uuid4()), TENANT_A, title="R1")
        repo.create(str(uuid.uuid4()), TENANT_A, user_id=5, title="R2")
        repo.create(str(uuid.uuid4()), TENANT_B, title="R3")
        assert len(repo.list_reports(TENANT_A)) == 2
        assert len(repo.list_reports(TENANT_A, user_id=5)) == 1
        assert len(repo.list_reports(TENANT_B)) == 1

    def test_delete(self):
        repo = ReportRepository()
        rid = str(uuid.uuid4())
        repo.create(rid, TENANT_A, title="del")
        assert repo.delete(rid, TENANT_A) is True
        assert repo.get(rid, TENANT_A) is None

    def test_tenant_isolation(self):
        repo = ReportRepository()
        rid = str(uuid.uuid4())
        repo.create(rid, TENANT_A, title="secret")
        assert repo.get(rid, TENANT_B) is None


# ===========================================================================
# 1.3  Tenant Filter Event Listener Tests
# ===========================================================================

class TestTenantFilter:
    def test_bypass_tenant_filter(self):
        from app.core.db_tenant_filter import bypass_tenant_filter
        from app.repositories.base_repo import get_session_factory
        session = get_session_factory()()
        bypass_tenant_filter(session)
        assert getattr(session, "_bypass_tenant_filter", False) is True
        session.close()


# ===========================================================================
# 1.6  Alembic Config Tests
# ===========================================================================

class TestAlembicConfig:
    def test_alembic_ini_exists(self):
        import os
        ini_path = os.path.join(
            os.path.dirname(__file__), "..", "alembic.ini"
        )
        assert os.path.isfile(ini_path), "alembic.ini not found"

    def test_env_py_imports_base(self):
        """Verify that alembic/env.py references our ORM Base."""
        import os
        env_path = os.path.join(
            os.path.dirname(__file__), "..", "alembic", "env.py"
        )
        content = open(env_path).read()
        assert "from app.models.db import Base" in content

    def test_initial_migration_exists(self):
        import os
        migration_path = os.path.join(
            os.path.dirname(__file__), "..", "alembic", "versions",
            "001_initial_bio_ai_tables.py"
        )
        assert os.path.isfile(migration_path)


# ===========================================================================
# BaseRepository helpers
# ===========================================================================

class TestBaseRepository:
    def test_safe_json_loads(self):
        assert BaseRepository._safe_json_loads(None) is None
        assert BaseRepository._safe_json_loads('{"a":1}') == {"a": 1}
        assert BaseRepository._safe_json_loads("not-json") is None
        assert BaseRepository._safe_json_loads({"a": 1}) == {"a": 1}
        assert BaseRepository._safe_json_loads([1, 2]) == [1, 2]

    def test_safe_json_dumps(self):
        assert BaseRepository._safe_json_dumps(None) is None
        dumped = BaseRepository._safe_json_dumps({"a": 1})
        assert json.loads(dumped) == {"a": 1}
