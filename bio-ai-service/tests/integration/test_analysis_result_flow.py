"""Integration test: save BI result -> list -> import into report."""

import pytest
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

from app.models.db.base import Base
from app.repositories.analysis_result_repo import AnalysisResultRepository


@pytest.fixture
def repo():
    engine = create_engine("sqlite:///:memory:")
    Base.metadata.create_all(engine)
    factory = sessionmaker(bind=engine, expire_on_commit=False)
    return AnalysisResultRepository(session_factory=factory)


def test_full_flow(repo):
    """Save a BI result, list it, fetch detail, delete it."""
    saved = repo.create(
        result_id="flow-001",
        tenant_id=1,
        user_id=100,
        datasource_id="ds-001",
        question="每月新增物种数量趋势",
        title="物种增长趋势分析",
        data_json={"columns": ["month", "new_species"], "rows": [{"month": "2026-01", "new_species": 5}]},
        viz_json={"chartType": "line", "title": "新增物种趋势"},
        insights=["2月新增物种最多", "整体呈上升趋势"],
        followups=["哪些区域贡献最多新物种？"],
        row_count=12,
    )
    assert saved["id"] == "flow-001"

    results = repo.list_by_user(tenant_id=1, user_id=100)
    assert len(results) == 1
    assert results[0]["title"] == "物种增长趋势分析"
    assert results[0]["insights"] == ["2月新增物种最多", "整体呈上升趋势"]

    detail = repo.get("flow-001", tenant_id=1)
    assert detail["viz"]["chartType"] == "line"
    assert detail["data"]["columns"] == ["month", "new_species"]

    assert repo.delete("flow-001", tenant_id=1) is True
    assert repo.get("flow-001", tenant_id=1) is None
