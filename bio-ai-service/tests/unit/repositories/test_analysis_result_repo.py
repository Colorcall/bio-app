"""Unit tests for AnalysisResultRepository."""

import pytest
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

from app.models.db.base import Base
from app.models.db.analysis_result import BioAiAnalysisResult
from app.repositories.analysis_result_repo import AnalysisResultRepository


@pytest.fixture()
def repo():
    """Provide an AnalysisResultRepository backed by an in-memory SQLite DB."""
    engine = create_engine("sqlite:///:memory:")
    Base.metadata.create_all(engine)
    factory = sessionmaker(bind=engine, expire_on_commit=False)
    return AnalysisResultRepository(session_factory=factory)


# ---- helpers ----

def _make_result(
    repo,
    result_id="r1",
    tenant_id=1,
    user_id=10,
    datasource_id="ds1",
    question="What species were found?",
    title="Species Report",
    data_json=None,
    viz_json=None,
    insights=None,
):
    return repo.create(
        result_id=result_id,
        tenant_id=tenant_id,
        user_id=user_id,
        datasource_id=datasource_id,
        question=question,
        title=title,
        sql_text="SELECT * FROM species",
        data_json=data_json or [{"name": "Tiger", "count": 5}],
        viz_json=viz_json or {"type": "bar", "x": "name", "y": "count"},
        semantic_json={"table": "species"},
        sql_plan_json={"steps": ["scan"]},
        insights=insights or ["Tiger is most common"],
        followups=["Show trend over time"],
        report_draft="# Species Report\n...",
        skill_name="data_analysis",
        row_count=1,
        latency_ms=320,
        model_name="gpt-4",
        status="completed",
    )


# ---- tests ----

class TestCreateAndGet:
    def test_create_and_get(self, repo):
        created = _make_result(repo)
        fetched = repo.get("r1", tenant_id=1)

        assert fetched is not None
        assert fetched["id"] == "r1"
        assert fetched["tenant_id"] == 1
        assert fetched["user_id"] == 10
        assert fetched["datasource_id"] == "ds1"
        assert fetched["question"] == "What species were found?"
        assert fetched["title"] == "Species Report"
        assert fetched["sql_text"] == "SELECT * FROM species"
        assert fetched["data"] == [{"name": "Tiger", "count": 5}]
        assert fetched["viz"] == {"type": "bar", "x": "name", "y": "count"}
        assert fetched["semantic"] == {"table": "species"}
        assert fetched["sql_plan"] == {"steps": ["scan"]}
        assert fetched["insights"] == ["Tiger is most common"]
        assert fetched["followups"] == ["Show trend over time"]
        assert fetched["report_draft"] == "# Species Report\n..."
        assert fetched["skill_name"] == "data_analysis"
        assert fetched["row_count"] == 1
        assert fetched["latency_ms"] == 320
        assert fetched["model_name"] == "gpt-4"
        assert fetched["status"] == "completed"
        assert fetched["create_time"] is not None

    def test_get_not_found(self, repo):
        assert repo.get("nonexistent", tenant_id=1) is None

    def test_get_wrong_tenant(self, repo):
        _make_result(repo, result_id="r1", tenant_id=1)
        assert repo.get("r1", tenant_id=999) is None


class TestListByUser:
    def test_list_by_user(self, repo):
        _make_result(repo, result_id="r1", user_id=10)
        _make_result(repo, result_id="r2", user_id=10)
        _make_result(repo, result_id="r3", user_id=20)

        user10_results = repo.list_by_user(tenant_id=1, user_id=10)
        assert len(user10_results) == 2
        assert {r["id"] for r in user10_results} == {"r1", "r2"}

        user20_results = repo.list_by_user(tenant_id=1, user_id=20)
        assert len(user20_results) == 1
        assert user20_results[0]["id"] == "r3"

    def test_list_by_user_no_filter(self, repo):
        _make_result(repo, result_id="r1", user_id=10)
        _make_result(repo, result_id="r2", user_id=20)
        all_results = repo.list_by_user(tenant_id=1)
        assert len(all_results) == 2


class TestListByDatasource:
    def test_list_by_datasource(self, repo):
        _make_result(repo, result_id="r1", datasource_id="ds1")
        _make_result(repo, result_id="r2", datasource_id="ds1")
        _make_result(repo, result_id="r3", datasource_id="ds2")

        ds1_results = repo.list_by_datasource(tenant_id=1, datasource_id="ds1")
        assert len(ds1_results) == 2
        assert {r["id"] for r in ds1_results} == {"r1", "r2"}

        ds2_results = repo.list_by_datasource(tenant_id=1, datasource_id="ds2")
        assert len(ds2_results) == 1
        assert ds2_results[0]["id"] == "r3"


class TestSoftDelete:
    def test_soft_delete(self, repo):
        _make_result(repo)

        # First delete succeeds
        assert repo.delete("r1", tenant_id=1) is True

        # After delete, get returns None
        assert repo.get("r1", tenant_id=1) is None

        # Second delete returns False (already deleted)
        assert repo.delete("r1", tenant_id=1) is False

    def test_delete_not_found(self, repo):
        assert repo.delete("nonexistent", tenant_id=1) is False

    def test_deleted_not_in_list(self, repo):
        _make_result(repo, result_id="r1", user_id=10)
        _make_result(repo, result_id="r2", user_id=10)
        repo.delete("r1", tenant_id=1)

        results = repo.list_by_user(tenant_id=1, user_id=10)
        assert len(results) == 1
        assert results[0]["id"] == "r2"
