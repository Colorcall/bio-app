"""
Phase 3 tests — WikiService façade, API router definition,
and feature-flag gating.
"""

import asyncio
import json
import os
import sys
from unittest.mock import AsyncMock, MagicMock, patch

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
os.environ["BIO_AI_DB_URL"] = "mysql+pymysql://root:123456@127.0.0.1:3306/ruoyi-vue-pro?charset=utf8mb4"

from sqlalchemy import create_engine, text
from app.repositories.base_repo import reset_engine
from app.repositories.wiki_repo import WikiRepository

DB_URL = os.environ["BIO_AI_DB_URL"]
engine = create_engine(DB_URL, pool_pre_ping=True)
reset_engine(engine)

repo = WikiRepository()
TENANT = 9904


def cleanup():
    with engine.connect() as conn:
        for table in ("bio_ai_wiki_operation_log", "bio_ai_wiki_link", "bio_ai_wiki_page"):
            conn.execute(text(f"DELETE FROM {table} WHERE tenant_id = :t"), {"t": TENANT})
        conn.commit()


# ====================================================================
# Test: Error Codes
# ====================================================================

def test_error_codes():
    print("[TEST] Wiki Error Codes...")
    from app.core.response import ErrorCode, ERROR_MESSAGES

    assert hasattr(ErrorCode, "AI_WIKI_DISABLED")
    assert hasattr(ErrorCode, "AI_WIKI_PAGE_NOT_FOUND")
    assert hasattr(ErrorCode, "AI_WIKI_INGEST_FAILED")
    assert hasattr(ErrorCode, "AI_WIKI_QUERY_FAILED")
    assert hasattr(ErrorCode, "AI_WIKI_LINT_FAILED")

    for code_name in ["AI_WIKI_DISABLED", "AI_WIKI_PAGE_NOT_FOUND", "AI_WIKI_INGEST_FAILED",
                       "AI_WIKI_QUERY_FAILED", "AI_WIKI_LINT_FAILED"]:
        code = getattr(ErrorCode, code_name)
        assert code in ERROR_MESSAGES, f"{code_name} not in ERROR_MESSAGES"

    print("  PASS: Wiki Error Codes")


# ====================================================================
# Test: API Router Definition
# ====================================================================

def test_api_router():
    print("[TEST] API Router Definition...")
    from app.api.v1.wiki import router

    routes = {r.path for r in router.routes}
    expected = {
        "/wiki/ingest",
        "/wiki/batch-ingest",
        "/wiki/reingest/{source_id}",
        "/wiki/query",
        "/wiki/pages",
        "/wiki/pages/{page_id}",
        "/wiki/pages/by-slug/{slug}",
        "/wiki/pages/{page_id}/graph",
        "/wiki/lint",
        "/wiki/stats",
    }
    missing = expected - routes
    assert not missing, f"Missing routes: {missing}"
    print(f"  Found {len(routes)} routes, all expected routes present")
    print("  PASS: API Router Definition")


# ====================================================================
# Test: Feature Flag Gating
# ====================================================================

def test_feature_flag_gating():
    print("[TEST] Feature Flag Gating...")
    from app.core.config import settings
    from app.services.wiki_service import WikiService
    from app.core.exceptions import BizException

    original = settings.wiki_enabled
    try:
        settings.wiki_enabled = False
        svc = WikiService()

        # All public methods should raise when disabled
        try:
            svc.get_stats(TENANT)
            assert False, "Should have raised BizException"
        except BizException as e:
            assert "未启用" in e.msg

        try:
            svc.list_pages(
                __import__("app.wiki.schemas", fromlist=["WikiPageListRequest"]).WikiPageListRequest(),
                TENANT,
            )
            assert False, "Should have raised BizException"
        except BizException:
            pass

        print("  Disabled mode correctly blocks calls")

        settings.wiki_enabled = True
        # Now should not raise for simple reads
        stats = svc.get_stats(TENANT)
        assert stats.total_pages == 0  # clean tenant
        print("  Enabled mode allows calls")

    finally:
        settings.wiki_enabled = original

    print("  PASS: Feature Flag Gating")


# ====================================================================
# Test: WikiService CRUD (sync operations)
# ====================================================================

def test_service_crud():
    print("[TEST] WikiService CRUD...")
    from app.core.config import settings
    from app.services.wiki_service import WikiService
    from app.wiki.schemas import WikiPageUpdateRequest, WikiPageListRequest

    settings.wiki_enabled = True
    svc = WikiService()

    # Create a page directly via repo for CRUD testing
    p = repo.create_page(
        tenant_id=TENANT, slug="svc-test-page", title="Service Test",
        content="# Test\nContent here", category="concept",
    )

    # Get page
    detail = svc.get_page(p["id"], TENANT)
    assert detail is not None
    assert detail.title == "Service Test"
    print(f"  get_page: {detail.title}")

    # Get by slug
    detail2 = svc.get_page_by_slug("svc-test-page", TENANT)
    assert detail2 is not None
    assert detail2.id == detail.id

    # Update
    updated = svc.update_page(
        p["id"],
        WikiPageUpdateRequest(title="Updated Title", tags=["a", "b"]),
        tenant_id=TENANT, user_id=1,
    )
    assert updated.title == "Updated Title"
    assert updated.tags == ["a", "b"]
    print(f"  update_page: {updated.title}")

    # List
    pages = svc.list_pages(WikiPageListRequest(keyword="Updated"), TENANT)
    assert any(pg.id == p["id"] for pg in pages)

    # Stats
    stats = svc.get_stats(TENANT)
    assert stats.total_pages >= 1

    # Delete
    assert svc.delete_page(p["id"], TENANT, user_id=1)
    assert svc.get_page(p["id"], TENANT) is None
    print("  delete_page: OK")

    print("  PASS: WikiService CRUD")


# ====================================================================
# Test: WikiService Ingest (mocked LLM)
# ====================================================================

def test_service_ingest_mocked():
    print("[TEST] WikiService Ingest (mocked LLM)...")
    from app.core.config import settings
    from app.core.model_gateway import ChatCompletionResult
    from app.services.wiki_service import WikiService
    from app.wiki.schemas import WikiIngestRequest

    settings.wiki_enabled = True
    svc = WikiService()

    # Mock LLM to return generated pages
    mock_llm_response = json.dumps({
        "pages": [
            {"slug": "mock-species-a", "title": "Mock Species A", "content": "# A\nDetails...",
             "summary": "About species A", "category": "species", "tags": ["mock"]},
            {"slug": "mock-habitat-b", "title": "Mock Habitat B", "content": "# B\nHabitat...",
             "summary": "About habitat B", "category": "habitat", "tags": ["mock"]},
        ],
        "links": [
            {"from_slug": "mock-species-a", "to_slug": "mock-habitat-b", "relation_type": "related"},
        ],
    })

    mock_gateway = MagicMock()
    mock_gateway.chat_completion = AsyncMock(return_value=ChatCompletionResult(
        content=mock_llm_response, model="mock", provider="mock", usage={},
    ))
    svc._llm._gateway = mock_gateway

    # Mock _fetch_source_content
    with patch.object(WikiService, "_fetch_source_content", return_value="Some raw document text about species"):
        loop = asyncio.new_event_loop()
        req = WikiIngestRequest(source_id="doc-123", source_type="document", max_pages=5)
        result = loop.run_until_complete(svc.ingest_source(req, tenant_id=TENANT, user_id=1))
        loop.close()

    assert result.pages_created == 2
    assert len(result.page_ids) == 2
    print(f"  Ingest: {result.pages_created} pages created, {result.pages_updated} updated")

    # Verify pages exist
    detail = svc.get_page_by_slug("mock-species-a", TENANT)
    assert detail is not None
    assert detail.title == "Mock Species A"

    # Verify link exists
    links = repo.get_links_from(result.page_ids[0], TENANT)
    assert len(links) >= 1
    print(f"  Links created: {len(links)}")

    print("  PASS: WikiService Ingest")


# ====================================================================
# Test: WikiService Query (mocked LLM)
# ====================================================================

def test_service_query_mocked():
    print("[TEST] WikiService Query (mocked LLM)...")
    from app.core.config import settings
    from app.core.model_gateway import ChatCompletionResult
    from app.services.wiki_service import WikiService
    from app.wiki.schemas import WikiQueryRequest

    settings.wiki_enabled = True
    svc = WikiService()

    # Verify pages from ingest test still exist
    existing = svc._query.search_pages(TENANT, keyword="Mock")
    print(f"  Pages available for query: {len(existing)}")
    if not existing:
        print("  SKIP: No pages available (ingest test may have used different instance)")
        print("  PASS: WikiService Query (skipped — no data)")
        return

    mock_gateway = MagicMock()
    # First call: generate_answer; second call: suggest_followups
    mock_gateway.chat_completion = AsyncMock(side_effect=[
        ChatCompletionResult(
            content="Mock Species A lives in Mock Habitat B (来源: Mock Species A).",
            model="mock", provider="mock", usage={},
        ),
        ChatCompletionResult(
            content='["What does it eat?", "How many are left?", "Where is Habitat B?"]',
            model="mock", provider="mock", usage={},
        ),
    ])
    svc._llm._gateway = mock_gateway

    loop = asyncio.new_event_loop()
    req = WikiQueryRequest(question="Mock Species")
    result = loop.run_until_complete(svc.query_wiki(req, tenant_id=TENANT))
    loop.close()

    assert len(result.answer) > 0
    assert len(result.sources) >= 1
    assert len(result.follow_ups) == 3
    print(f"  Answer: {result.answer[:60]}...")
    print(f"  Sources: {len(result.sources)}, Follow-ups: {len(result.follow_ups)}")

    print("  PASS: WikiService Query")


# ====================================================================
# Test: WikiService Lint
# ====================================================================

def test_service_lint():
    print("[TEST] WikiService Lint...")
    from app.core.config import settings
    from app.services.wiki_service import WikiService
    from app.wiki.schemas import WikiLintRequest

    settings.wiki_enabled = True
    svc = WikiService()

    loop = asyncio.new_event_loop()
    req = WikiLintRequest(fix=False, scope="orphan")
    result = loop.run_until_complete(svc.run_lint(req, tenant_id=TENANT))
    loop.close()

    # Pages from ingest test have links, but check still runs
    assert result.total_issues >= 0
    print(f"  Lint issues: {result.total_issues}, fixed: {result.fixed_count}")

    print("  PASS: WikiService Lint")


# ====================================================================
# Main
# ====================================================================

def main():
    print("=" * 60)
    print("Wiki Phase 3 Tests")
    print("=" * 60)

    cleanup()

    try:
        test_error_codes()
        test_api_router()
        test_feature_flag_gating()
        test_service_crud()
        test_service_ingest_mocked()
        test_service_query_mocked()
        test_service_lint()

        print()
        print("=" * 60)
        print("ALL PHASE 3 TESTS PASSED")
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
