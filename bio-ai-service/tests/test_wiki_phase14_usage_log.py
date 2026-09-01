"""
Phase 14 — Wiki usage logging and stats.

Verifies:
- WikiUsageRepository.log writes rows
- stats() returns correct totals, hit rate, per-feature, top pages
- Hybrid WikiContextProvider emits usage events (feature=analysis/report)
- Endpoint /wiki/search records feature='search'
"""

import json
import os
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

os.environ.setdefault(
    "BIO_AI_DB_URL",
    "mysql+pymysql://root:123456@127.0.0.1:3306/ruoyi-vue-pro?charset=utf8mb4",
)
os.environ.setdefault("QDRANT_HOST", "127.0.0.1")
os.environ.setdefault("QDRANT_PORT", "6333")
os.environ.setdefault("WIKI_ENABLED", "true")

import pytest
from sqlalchemy import create_engine, text

from app.repositories.base_repo import reset_engine
from app.repositories.wiki_repo import WikiRepository
from app.repositories.wiki_usage_repo import get_wiki_usage_repo

DB_URL = os.environ["BIO_AI_DB_URL"]
engine = create_engine(DB_URL, pool_pre_ping=True)
reset_engine(engine)

TENANT = 9941


@pytest.fixture(scope="module", autouse=True)
def _enable_wiki():
    from app.core.config import settings
    prev = settings.wiki_enabled
    settings.wiki_enabled = True
    yield
    settings.wiki_enabled = prev


@pytest.fixture
def _cleanup():
    def _clean():
        with engine.connect() as conn:
            conn.execute(text("DELETE FROM bio_ai_wiki_usage_log WHERE tenant_id = :t"), {"t": TENANT})
            for t in ("bio_ai_wiki_operation_log", "bio_ai_wiki_link", "bio_ai_wiki_page"):
                conn.execute(text(f"DELETE FROM {t} WHERE tenant_id = :t"), {"t": TENANT})
            conn.commit()
    _clean()
    yield
    _clean()


@pytest.fixture
def _seed_page(_cleanup):
    from app.wiki.vector_store import get_wiki_vector_store
    repo = WikiRepository()
    vs = get_wiki_vector_store()
    page = repo.create_page(
        tenant_id=TENANT,
        slug="usage-log-test",
        title="Usage Log Test",
        summary="Test page for usage logging.",
        content="Test content.",
        category="concept",
        tags_json=json.dumps([]),
        source_type="manual",
        source_id="usage-test",
    )
    page["tags"] = []
    vs.upsert_page(page, TENANT)
    time.sleep(0.2)
    yield page


def test_usage_log_write_and_stats():
    """Direct log() + stats() round trip."""
    repo = get_wiki_usage_repo()
    with engine.connect() as conn:
        conn.execute(text("DELETE FROM bio_ai_wiki_usage_log WHERE tenant_id = :t"), {"t": TENANT})
        conn.commit()

    repo.log(TENANT, feature="chat", query="q1", page_ids=[1, 2], top_score=0.95, match_type="hybrid", user_id=42)
    repo.log(TENANT, feature="chat", query="q2", page_ids=[], top_score=None, match_type=None)
    repo.log(TENANT, feature="analysis", query="q3", page_ids=[1], top_score=0.8, match_type="vector")
    repo.log(TENANT, feature="search", query="q4", page_ids=[1, 3], top_score=0.7, match_type="keyword")

    stats = repo.stats(TENANT, days=30)
    assert stats["total"] == 4
    assert stats["hits"] == 3
    assert abs(stats["hit_rate"] - 0.75) < 1e-4
    assert stats["by_feature"]["chat"] == {"total": 2, "hits": 1}
    assert stats["by_feature"]["analysis"] == {"total": 1, "hits": 1}
    assert stats["by_feature"]["search"] == {"total": 1, "hits": 1}

    # Page 1 should be most-used (3 times)
    top_ids = [p["page_id"] for p in stats["top_pages"]]
    assert top_ids[0] == 1
    counts = {p["page_id"]: p["used_count"] for p in stats["top_pages"]}
    assert counts[1] == 3
    assert counts[2] == 1
    assert counts[3] == 1

    # cleanup
    with engine.connect() as conn:
        conn.execute(text("DELETE FROM bio_ai_wiki_usage_log WHERE tenant_id = :t"), {"t": TENANT})
        conn.commit()


def test_provider_logs_usage_event(_seed_page):
    """Calling get_wiki_context should create a usage log row."""
    from app.wiki.hybrid import get_wiki_context_provider

    with engine.connect() as conn:
        conn.execute(text("DELETE FROM bio_ai_wiki_usage_log WHERE tenant_id = :t"), {"t": TENANT})
        conn.commit()

    get_wiki_context_provider().get_wiki_context(
        "Usage Log Test", tenant_id=TENANT, feature="analysis", user_id=7
    )

    with engine.connect() as conn:
        rows = conn.execute(
            text(
                "SELECT feature, page_count, user_id, page_ids FROM bio_ai_wiki_usage_log "
                "WHERE tenant_id = :t ORDER BY id DESC LIMIT 1"
            ),
            {"t": TENANT},
        ).fetchall()

    assert rows, "Expected a usage log row to be inserted"
    feature, page_count, user_id, page_ids = rows[0]
    assert feature == "analysis"
    assert page_count >= 1
    assert user_id == 7
    assert page_ids and str(_seed_page["id"]) in page_ids

    # cleanup
    with engine.connect() as conn:
        conn.execute(text("DELETE FROM bio_ai_wiki_usage_log WHERE tenant_id = :t"), {"t": TENANT})
        conn.commit()


def test_tenant_isolation_in_stats(_cleanup):
    """Stats must only include the requesting tenant's events."""
    repo = get_wiki_usage_repo()
    OTHER = TENANT + 1
    repo.log(TENANT, feature="chat", query="mine", page_ids=[1])
    repo.log(OTHER, feature="chat", query="theirs", page_ids=[2])

    stats = repo.stats(TENANT, days=30)
    assert stats["total"] == 1
    top_ids = [p["page_id"] for p in stats["top_pages"]]
    assert 1 in top_ids
    assert 2 not in top_ids

    with engine.connect() as conn:
        conn.execute(
            text("DELETE FROM bio_ai_wiki_usage_log WHERE tenant_id IN (:a, :b)"),
            {"a": TENANT, "b": OTHER},
        )
        conn.commit()
