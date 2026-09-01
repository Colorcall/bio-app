"""
Phase 5 tests — Hybrid Query and RAG Coordination.
Tests WikiContextProvider, RAG chain wiki injection, and hybrid query behavior.
"""

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
os.environ["BIO_AI_DB_URL"] = "mysql+pymysql://root:123456@127.0.0.1:3306/ruoyi-vue-pro?charset=utf8mb4"

from sqlalchemy import create_engine, text
from app.repositories.base_repo import reset_engine
from app.repositories.wiki_repo import WikiRepository

DB_URL = os.environ["BIO_AI_DB_URL"]
engine = create_engine(DB_URL, pool_pre_ping=True)
reset_engine(engine)

repo = WikiRepository()
TENANT = 9906


def cleanup():
    with engine.connect() as conn:
        for table in ("bio_ai_wiki_operation_log", "bio_ai_wiki_link", "bio_ai_wiki_page"):
            conn.execute(text(f"DELETE FROM {table} WHERE tenant_id = :t"), {"t": TENANT})
        conn.commit()


def seed_pages():
    """Create test wiki pages for hybrid query tests."""
    p1 = repo.create_page(
        tenant_id=TENANT, slug="giant-panda", title="大熊猫",
        content="大熊猫是中国特有的珍稀物种，主要栖息在四川、陕西和甘肃的山区竹林中。",
        summary="大熊猫基本信息",
        category="species",
    )
    repo.update_page(p1["id"], TENANT, {"status": "published"})

    p2 = repo.create_page(
        tenant_id=TENANT, slug="bamboo-forest", title="竹林生态系统",
        content="竹林生态系统是大熊猫的主要栖息地，提供丰富的竹子食源。",
        summary="竹林生态系统概述",
        category="habitat",
    )
    repo.update_page(p2["id"], TENANT, {"status": "published"})

    p3 = repo.create_page(
        tenant_id=TENANT, slug="draft-page", title="草稿页面",
        content="This is a draft page.",
        summary="Draft",
        category="concept",
    )
    # p3 stays as default status (draft)
    return p1, p2, p3


# ====================================================================
# Test: WikiContextProvider basics
# ====================================================================

def test_wiki_context_provider():
    print("[TEST] WikiContextProvider...")
    from app.core.config import settings
    from app.wiki.hybrid import WikiContextProvider

    settings.wiki_enabled = True
    provider = WikiContextProvider()

    # Search for existing published pages
    ctx = provider.get_wiki_context("大熊猫", TENANT)
    assert "大熊猫" in ctx
    assert "Wiki知识库" in ctx
    print(f"  Context length: {len(ctx)} chars")

    # Get sources
    sources = provider.get_wiki_sources("大熊猫", TENANT)
    assert len(sources) >= 1
    assert sources[0]["source"] == "wiki"
    assert sources[0]["title"] == "大熊猫"
    print(f"  Sources: {len(sources)}")

    # Should not find draft pages (status filter)
    ctx2 = provider.get_wiki_context("draft", TENANT)
    assert "Draft" not in ctx2 or "草稿" not in ctx2
    print("  Draft pages excluded")

    print("  PASS: WikiContextProvider")


# ====================================================================
# Test: WikiContextProvider disabled
# ====================================================================

def test_wiki_context_disabled():
    print("[TEST] WikiContextProvider Disabled...")
    from app.core.config import settings
    from app.wiki.hybrid import WikiContextProvider

    settings.wiki_enabled = False
    provider = WikiContextProvider()

    ctx = provider.get_wiki_context("大熊猫", TENANT)
    assert ctx == ""
    sources = provider.get_wiki_sources("大熊猫", TENANT)
    assert sources == []
    print("  Disabled: returns empty")

    settings.wiki_enabled = True
    print("  PASS: WikiContextProvider Disabled")


# ====================================================================
# Test: RAG Chain wiki injection methods
# ====================================================================

def test_rag_chain_wiki_methods():
    print("[TEST] RAG Chain Wiki Methods...")
    from app.core.config import settings
    from app.rag.chain import RAGChain

    settings.wiki_enabled = True

    ctx = RAGChain._get_wiki_context("大熊猫", TENANT)
    assert "大熊猫" in ctx
    print(f"  _get_wiki_context: {len(ctx)} chars")

    sources = RAGChain._get_wiki_sources("大熊猫", TENANT)
    assert len(sources) >= 1
    print(f"  _get_wiki_sources: {len(sources)} sources")

    # Disabled
    settings.wiki_enabled = False
    ctx_off = RAGChain._get_wiki_context("大熊猫", TENANT)
    assert ctx_off == ""
    sources_off = RAGChain._get_wiki_sources("大熊猫", TENANT)
    assert sources_off == []
    print("  Disabled mode returns empty")

    settings.wiki_enabled = True
    print("  PASS: RAG Chain Wiki Methods")


# ====================================================================
# Test: Context truncation
# ====================================================================

def test_context_truncation():
    print("[TEST] Context Truncation...")
    from app.core.config import settings
    from app.wiki.hybrid import WikiContextProvider

    settings.wiki_enabled = True
    provider = WikiContextProvider()

    # Very small budget should truncate
    ctx = provider.get_wiki_context("大熊猫", TENANT, max_chars=50)
    assert len(ctx) <= 200  # header + truncated content
    print(f"  Truncated context: {len(ctx)} chars")

    print("  PASS: Context Truncation")


# ====================================================================
# Test: No match returns empty
# ====================================================================

def test_no_match():
    print("[TEST] No Match Returns Empty...")
    from app.core.config import settings
    from app.wiki.hybrid import WikiContextProvider

    settings.wiki_enabled = True
    provider = WikiContextProvider()

    ctx = provider.get_wiki_context("xyzzy_nonexistent_query_12345", TENANT)
    assert ctx == "" or "Wiki" not in ctx
    print("  No match: empty context")

    print("  PASS: No Match Returns Empty")


# ====================================================================
# Main
# ====================================================================

def main():
    print("=" * 60)
    print("Wiki Phase 5 Tests")
    print("=" * 60)

    cleanup()
    seed_pages()

    try:
        test_wiki_context_provider()
        test_wiki_context_disabled()
        test_rag_chain_wiki_methods()
        test_context_truncation()
        test_no_match()

        print()
        print("=" * 60)
        print("ALL PHASE 5 TESTS PASSED")
        print("=" * 60)
    except Exception as e:
        print(f"\nTEST FAILED: {e}")
        import traceback
        traceback.print_exc()
        sys.exit(1)
    finally:
        cleanup()


if __name__ == "__main__":
    main()
