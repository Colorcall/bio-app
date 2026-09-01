"""
Phase 12 tests — use_wiki flag gating across RAG chain.

Verifies:
- ChatRequest accepts use_wiki and useWiki alias
- RAGChain._build_messages respects use_wiki=False (no wiki sources)
- RAGChain._build_messages uses wiki-only path when use_rag=False + use_wiki=True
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

TENANT = 9921


@pytest.fixture(scope="module", autouse=True)
def _force_wiki_enabled():
    from app.core.config import settings
    prev = settings.wiki_enabled
    settings.wiki_enabled = True
    yield
    settings.wiki_enabled = prev


@pytest.fixture
def _seed_wiki_page():
    from app.wiki.vector_store import get_wiki_vector_store
    repo = WikiRepository()
    vs = get_wiki_vector_store()

    # Clean
    with engine.connect() as conn:
        for t in ("bio_ai_wiki_operation_log", "bio_ai_wiki_link", "bio_ai_wiki_page"):
            conn.execute(text(f"DELETE FROM {t} WHERE tenant_id = :t"), {"t": TENANT})
        conn.commit()
    try:
        from qdrant_client.models import Filter, FieldCondition, MatchValue
        vs.ensure_collection()
        vs.client.delete(
            collection_name=vs.collection_name,
            points_selector=Filter(
                must=[FieldCondition(key="tenant_id", match=MatchValue(value=TENANT))]
            ),
        )
    except Exception:
        pass

    page = repo.create_page(
        tenant_id=TENANT,
        slug="use-wiki-flag-test",
        title="Wiki Flag Test Page",
        summary="Summary for wiki flag gating test.",
        content="Content about ecosystem monitoring and biodiversity.",
        category="concept",
        tags_json=json.dumps(["test"]),
        source_type="manual",
        source_id="use-wiki-test",
    )
    page["tags"] = ["test"]
    vs.upsert_page(page, TENANT)
    time.sleep(0.2)
    yield page

    # Teardown
    with engine.connect() as conn:
        for t in ("bio_ai_wiki_operation_log", "bio_ai_wiki_link", "bio_ai_wiki_page"):
            conn.execute(text(f"DELETE FROM {t} WHERE tenant_id = :t"), {"t": TENANT})
        conn.commit()
    try:
        vs.delete_page(page["id"], TENANT)
    except Exception:
        pass


def test_chat_request_accepts_use_wiki():
    """Schema: use_wiki field and useWiki alias both work."""
    from app.models.chat import ChatRequest

    r1 = ChatRequest(message="q", use_wiki=False)
    assert r1.use_wiki is False

    r2 = ChatRequest(message="q", useWiki=False)
    assert r2.use_wiki is False

    r3 = ChatRequest(message="q")
    assert r3.use_wiki is True  # default


def test_build_messages_wiki_disabled_produces_no_wiki_sources(_seed_wiki_page):
    """When use_wiki=False and no kb_ids, chain should not fetch wiki."""
    from app.rag.chain import RAGChain
    chain = RAGChain()
    messages, sources = chain._build_messages(
        query="ecosystem monitoring",
        knowledge_base_id=None,
        knowledge_base_ids=None,
        history=None,
        use_rag=True,
        top_k=5,
        tenant_id=TENANT,
        use_wiki=False,
    )
    # No kb_ids and no wiki → NO_CONTEXT system prompt, zero sources
    assert len(sources) == 0
    assert messages[0]["role"] == "system"
    assert "参考资料" not in messages[0]["content"]


def test_build_messages_wiki_only_path(_seed_wiki_page):
    """use_rag=False, use_wiki=True → wiki-only injection."""
    from app.rag.chain import RAGChain
    chain = RAGChain()
    messages, sources = chain._build_messages(
        query="ecosystem monitoring",
        knowledge_base_id=None,
        knowledge_base_ids=None,
        history=None,
        use_rag=False,
        top_k=5,
        tenant_id=TENANT,
        use_wiki=True,
    )
    # Wiki should be injected
    wiki_sources = [s for s in sources if s.get("source") == "wiki"]
    assert wiki_sources, "Expected wiki-only sources when use_rag=False, use_wiki=True"
    assert any(s["wiki_page_id"] == _seed_wiki_page["id"] for s in wiki_sources)
    assert "Wiki知识库" in messages[0]["content"]
