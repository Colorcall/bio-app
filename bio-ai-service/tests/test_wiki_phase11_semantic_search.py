"""
Phase 11 tests — Wiki semantic/hybrid search + tenant isolation.

Covers:
- Vector store upsert/search/delete
- Hybrid search fusion
- Tenant isolation at the search layer
- Existing RAG hybrid.py integration still returns active pages
- Service-level _index_page / reindex_tenant

Prereqs (match other tests):
- MySQL available at 127.0.0.1:3306
- Qdrant available at 127.0.0.1:6333
- Embedding model downloadable (BAAI/bge-small-zh-v1.5 or cached)

Runs stand-alone with: pytest tests/test_wiki_phase11_semantic_search.py -v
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

DB_URL = os.environ["BIO_AI_DB_URL"]
engine = create_engine(DB_URL, pool_pre_ping=True)
reset_engine(engine)

TENANT_A = 9911
TENANT_B = 9912


# ================================================================
# Fixtures
# ================================================================

@pytest.fixture(scope="module", autouse=True)
def _reset_settings():
    """Force enable wiki for these tests."""
    from app.core.config import settings
    prev = settings.wiki_enabled
    settings.wiki_enabled = True
    yield
    settings.wiki_enabled = prev


@pytest.fixture(scope="module")
def repo():
    return WikiRepository()


@pytest.fixture(scope="module")
def vector_store():
    from app.wiki.vector_store import get_wiki_vector_store
    return get_wiki_vector_store()


@pytest.fixture
def cleanup_db():
    """Clean wiki rows for test tenants before + after each test."""
    def _clean():
        with engine.connect() as conn:
            for t in ("bio_ai_wiki_operation_log", "bio_ai_wiki_link", "bio_ai_wiki_page"):
                conn.execute(
                    text(f"DELETE FROM {t} WHERE tenant_id IN (:a, :b)"),
                    {"a": TENANT_A, "b": TENANT_B},
                )
            conn.commit()
    _clean()
    yield
    _clean()


@pytest.fixture
def cleanup_vectors(vector_store):
    """Remove any lingering test tenant vectors from Qdrant."""
    def _clean():
        try:
            from qdrant_client.models import Filter, FieldCondition, MatchAny
            vector_store.ensure_collection()
            vector_store.client.delete(
                collection_name=vector_store.collection_name,
                points_selector=Filter(
                    must=[FieldCondition(
                        key="tenant_id",
                        match=MatchAny(any=[TENANT_A, TENANT_B]),
                    )]
                ),
            )
        except Exception:
            pass
    _clean()
    yield
    _clean()


def _seed_page(repo, tenant_id, slug, title, summary, content, category="species", tags=None):
    tags = tags or []
    return repo.create_page(
        tenant_id=tenant_id,
        slug=slug,
        title=title,
        summary=summary,
        content=content,
        category=category,
        tags_json=json.dumps(tags, ensure_ascii=False),
        source_type="manual",
        source_id=f"test-{slug}",
    )


# ================================================================
# Tests
# ================================================================

def test_vector_store_collection_ready(vector_store):
    """Smoke: collection exists/created."""
    assert vector_store.ensure_collection() is True


def test_vector_store_upsert_and_search(repo, vector_store, cleanup_db, cleanup_vectors):
    """Page upsert is findable via semantic query."""
    page = _seed_page(
        repo,
        TENANT_A,
        slug="dongfang-baiguan",
        title="东方白鹳",
        summary="东方白鹳是大型涉禽，是国家一级保护动物，主要栖息于湿地。",
        content="东方白鹳（学名: Ciconia boyciana）为鹳科鹳属鸟类。它们主要以鱼类为食，"
                "繁殖于中国东北、俄罗斯远东地区。冬季迁徙至中国南方越冬。"
                "东方白鹳喜欢湿地、沼泽、湖泊等环境。",
        category="species",
        tags=["鸟类", "保护动物", "湿地"],
    )
    page["tags"] = ["鸟类", "保护动物", "湿地"]
    assert vector_store.upsert_page(page, TENANT_A)

    # Give Qdrant a beat (usually immediate, but be safe)
    time.sleep(0.2)

    results = vector_store.search("白鹳栖息地", tenant_id=TENANT_A, top_k=5)
    assert results, "Expected at least one vector hit for '白鹳栖息地'"
    assert results[0]["page_id"] == page["id"]
    assert results[0]["score"] > 0


def test_tenant_isolation_in_vector_search(repo, vector_store, cleanup_db, cleanup_vectors):
    """Tenant B's pages must NOT leak into Tenant A's search."""
    page_a = _seed_page(
        repo, TENANT_A, "tenant-a-species", "龙虾A",
        "Tenant A龙虾条目", "仅存在于 Tenant A 的测试页面。"
    )
    page_b = _seed_page(
        repo, TENANT_B, "tenant-b-species", "龙虾B",
        "Tenant B龙虾条目", "仅存在于 Tenant B 的测试页面。"
    )
    page_a["tags"] = []
    page_b["tags"] = []
    vector_store.upsert_page(page_a, TENANT_A)
    vector_store.upsert_page(page_b, TENANT_B)
    time.sleep(0.2)

    hits_a = vector_store.search("龙虾", tenant_id=TENANT_A, top_k=10)
    hits_b = vector_store.search("龙虾", tenant_id=TENANT_B, top_k=10)

    pa_ids = {h["page_id"] for h in hits_a}
    pb_ids = {h["page_id"] for h in hits_b}

    assert page_a["id"] in pa_ids
    assert page_b["id"] not in pa_ids, "Tenant leak: B's page found in A's search"
    assert page_b["id"] in pb_ids
    assert page_a["id"] not in pb_ids, "Tenant leak: A's page found in B's search"


def test_hybrid_search_engine_merges_channels(repo, vector_store, cleanup_db, cleanup_vectors):
    """WikiSearchEngine fuses vector + keyword."""
    from app.wiki.search import get_wiki_search_engine

    p1 = _seed_page(
        repo, TENANT_A, "湿地-protection", "湿地保护概念",
        "湿地保护是生物多样性保护的重要组成部分。",
        "湿地作为地球三大生态系统之一，具有丰富的生物多样性。保护湿地即保护候鸟栖息地。",
        category="concept", tags=["湿地", "保护"],
    )
    p2 = _seed_page(
        repo, TENANT_A, "hedge-policy", "围场管理政策",
        "围场管理不属于湿地范畴但提到湿地字样。",
        "本政策文件含有湿地一词但主要内容是围场管理，与湿地保护关系较弱。",
        category="policy", tags=["政策"],
    )
    p1["tags"] = ["湿地", "保护"]
    p2["tags"] = ["政策"]
    vector_store.upsert_page(p1, TENANT_A)
    vector_store.upsert_page(p2, TENANT_A)
    time.sleep(0.3)

    engine = get_wiki_search_engine()
    hits = engine.search("湿地如何保护", tenant_id=TENANT_A, top_k=5)

    assert hits, "Expected fused hits"
    # p1 should rank above p2 on this semantic query
    ranks = {h.page_id: i for i, h in enumerate(hits)}
    assert p1["id"] in ranks
    assert ranks[p1["id"]] <= ranks.get(p2["id"], 999), \
        "Semantically relevant page should rank first"
    # At least one should be hybrid or vector
    assert any(h.match_type in ("hybrid", "vector") for h in hits)


def test_hybrid_fallback_when_query_empty(repo, vector_store, cleanup_db, cleanup_vectors):
    """Empty query must not crash and returns []."""
    from app.wiki.search import get_wiki_search_engine
    engine = get_wiki_search_engine()
    assert engine.search("", tenant_id=TENANT_A, top_k=5) == []
    assert engine.search("   ", tenant_id=TENANT_A, top_k=5) == []


def test_wiki_context_provider_uses_active_status(repo, vector_store, cleanup_db, cleanup_vectors):
    """Regression: WikiContextProvider filters by status='active' (not 'published')."""
    from app.wiki.hybrid import get_wiki_context_provider
    from app.core.config import settings
    settings.wiki_enabled = True

    page = _seed_page(
        repo, TENANT_A, "gulls-habitat", "海鸥栖息地",
        "海鸥主要栖息于海岸线和沿海湿地。",
        "海鸥是海洋性鸟类，广泛分布于全球各大洋沿岸。",
        category="species", tags=["鸟类"],
    )
    page["tags"] = ["鸟类"]
    vector_store.upsert_page(page, TENANT_A)
    time.sleep(0.2)

    provider = get_wiki_context_provider()
    ctx = provider.get_wiki_context("海鸥在哪里栖息", tenant_id=TENANT_A, max_pages=3)
    assert ctx, "Expected non-empty wiki context (regression for status='published' bug)"
    assert "Wiki知识库" in ctx
    assert "海鸥" in ctx

    sources = provider.get_wiki_sources("海鸥", tenant_id=TENANT_A, max_pages=3)
    assert sources
    assert any(s["wiki_page_id"] == page["id"] for s in sources)
    assert all(s["source"] == "wiki" for s in sources)


def test_service_index_and_delete_round_trip(repo, vector_store, cleanup_db, cleanup_vectors):
    """WikiService.delete_page must also remove the vector."""
    from app.services.wiki_service import get_wiki_service
    svc = get_wiki_service()

    page = _seed_page(
        repo, TENANT_A, "transient-page", "临时页面",
        "临时页面测试摘要", "临时页面测试内容",
    )
    svc._index_page(page["id"], TENANT_A)
    time.sleep(0.1)

    hits_before = vector_store.search("临时页面", tenant_id=TENANT_A, top_k=5)
    assert any(h["page_id"] == page["id"] for h in hits_before)

    assert svc.delete_page(page["id"], TENANT_A) is True
    time.sleep(0.1)

    hits_after = vector_store.search("临时页面", tenant_id=TENANT_A, top_k=5)
    assert not any(h["page_id"] == page["id"] for h in hits_after)


def test_reindex_tenant(repo, vector_store, cleanup_db, cleanup_vectors):
    """reindex_tenant re-embeds all active pages."""
    from app.services.wiki_service import get_wiki_service
    svc = get_wiki_service()

    p1 = _seed_page(repo, TENANT_A, "rt-1", "重建索引页1", "摘要1", "内容1" * 50)
    p2 = _seed_page(repo, TENANT_A, "rt-2", "重建索引页2", "摘要2", "内容2" * 50)
    # Simulate stale vectors by deleting them first
    vector_store.delete_page(p1["id"], TENANT_A)
    vector_store.delete_page(p2["id"], TENANT_A)
    time.sleep(0.1)

    count = svc.reindex_tenant(TENANT_A)
    assert count >= 2
    time.sleep(0.2)

    hits1 = vector_store.search("重建索引页1", tenant_id=TENANT_A, top_k=5)
    hits2 = vector_store.search("重建索引页2", tenant_id=TENANT_A, top_k=5)
    assert any(h["page_id"] == p1["id"] for h in hits1)
    assert any(h["page_id"] == p2["id"] for h in hits2)
