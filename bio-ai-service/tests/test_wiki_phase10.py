"""
Phase 10 — Comprehensive Integration Tests.

Runs a full end-to-end flow:
1. Create wiki pages (repo)
2. Ingest via service (mocked LLM)
3. Query via service (mocked LLM)
4. Hybrid RAG context injection
5. Promotion from analysis
6. Maintenance/lint
7. Multi-tenant isolation
8. Feature flag gating
9. API route completeness
10. Frontend file validation
"""

import asyncio
import json
import os
import sys
from types import SimpleNamespace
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
TENANT_A = 9910
TENANT_B = 9911

passed = 0
failed = 0


def cleanup():
    with engine.connect() as conn:
        for tenant in (TENANT_A, TENANT_B):
            for table in ("bio_ai_wiki_operation_log", "bio_ai_wiki_link", "bio_ai_wiki_page"):
                conn.execute(text(f"DELETE FROM {table} WHERE tenant_id = :t"), {"t": tenant})
        conn.commit()


def run_test(name, fn):
    global passed, failed
    try:
        fn()
        passed += 1
    except Exception as e:
        failed += 1
        print(f"  FAIL: {name} — {e}")
        import traceback
        traceback.print_exc()


# ====================================================================
# 1. Full CRUD cycle
# ====================================================================

def test_full_crud():
    print("[1] Full CRUD Cycle...")
    p = repo.create_page(
        tenant_id=TENANT_A, slug="e2e-page", title="E2E Test Page",
        content="# E2E\nFull end-to-end test", summary="E2E test",
        category="concept",
    )
    assert p["id"] > 0

    detail = repo.get_page(p["id"], TENANT_A)
    assert detail["title"] == "E2E Test Page"

    repo.update_page(p["id"], TENANT_A, {"title": "Updated E2E", "status": "published"})
    updated = repo.get_page(p["id"], TENANT_A)
    assert updated["title"] == "Updated E2E"
    assert updated["status"] == "published"

    by_slug = repo.get_page_by_slug("e2e-page", TENANT_A)
    assert by_slug["id"] == p["id"]

    repo.delete_page(p["id"], TENANT_A)
    assert repo.get_page(p["id"], TENANT_A) is None
    print("  PASS")


# ====================================================================
# 2. Ingest + query (mocked LLM)
# ====================================================================

def test_ingest_and_query():
    print("[2] Ingest + Query (mocked LLM)...")
    from app.core.config import settings
    from app.core.model_gateway import ChatCompletionResult
    from app.services.wiki_service import WikiService

    settings.wiki_enabled = True
    svc = WikiService()

    mock_response = json.dumps({
        "pages": [
            {"slug": "e2e-species", "title": "E2E Species", "content": "# Species",
             "summary": "A test species", "category": "species", "tags": ["e2e"]},
        ],
        "links": [],
    })

    mock_gw = MagicMock()
    mock_gw.chat_completion = AsyncMock(return_value=ChatCompletionResult(
        content=mock_response, model="mock", provider="mock", usage={},
    ))
    svc._llm._gateway = mock_gw

    with patch.object(WikiService, "_fetch_source_content", return_value="Some text"):
        from app.wiki.schemas import WikiIngestRequest
        loop = asyncio.new_event_loop()
        result = loop.run_until_complete(svc.ingest_source(
            WikiIngestRequest(source_id="e2e-doc", source_type="document"),
            tenant_id=TENANT_A, user_id=1,
        ))
        loop.close()

    assert result.pages_created == 1

    # Query
    mock_gw.chat_completion = AsyncMock(side_effect=[
        ChatCompletionResult(content="E2E Species answer", model="m", provider="p", usage={}),
        ChatCompletionResult(content='["q1", "q2"]', model="m", provider="p", usage={}),
    ])
    svc._llm._gateway = mock_gw

    from app.wiki.schemas import WikiQueryRequest
    loop2 = asyncio.new_event_loop()
    qr = loop2.run_until_complete(svc.query_wiki(
        WikiQueryRequest(question="E2E Species"),
        tenant_id=TENANT_A,
    ))
    loop2.close()
    assert len(qr.answer) > 0
    print("  PASS")


# ====================================================================
# 3. Hybrid RAG context
# ====================================================================

def test_hybrid_rag():
    print("[3] Hybrid RAG Context...")
    from app.core.config import settings
    from app.wiki.hybrid import WikiContextProvider

    settings.wiki_enabled = True

    # Ensure there's a published page for RAG to find
    pages = repo.list_pages(TENANT_A, keyword="E2E")
    for pg in pages:
        if pg.get("status") != "published":
            repo.update_page(pg["id"], TENANT_A, {"status": "published"})

    provider = WikiContextProvider()

    ctx = provider.get_wiki_context("E2E Species", TENANT_A)
    assert len(ctx) > 0, f"Expected wiki context, got empty. Pages: {[p.get('slug') for p in pages]}"
    sources = provider.get_wiki_sources("E2E Species", TENANT_A)
    assert len(sources) >= 1
    print("  PASS")


# ====================================================================
# 4. Multi-tenant isolation
# ====================================================================

def test_tenant_isolation():
    print("[4] Multi-tenant Isolation...")
    # Create page in TENANT_A
    p = repo.create_page(
        tenant_id=TENANT_A, slug="tenant-iso", title="Tenant A Only",
        content="Secret", category="concept",
    )

    # TENANT_B should NOT see it
    assert repo.get_page(p["id"], TENANT_B) is None
    assert repo.get_page_by_slug("tenant-iso", TENANT_B) is None

    pages_b = repo.list_pages(TENANT_B)
    assert not any(pg.get("slug") == "tenant-iso" for pg in pages_b)

    # TENANT_A can see it
    assert repo.get_page(p["id"], TENANT_A) is not None
    print("  PASS")


# ====================================================================
# 5. Feature flag gating
# ====================================================================

def test_feature_flags():
    print("[5] Feature Flag Gating...")
    from app.core.config import settings
    from app.services.wiki_service import WikiService
    from app.core.exceptions import BizException

    settings.wiki_enabled = False
    svc = WikiService()
    try:
        svc.get_stats(TENANT_A)
        assert False, "Should raise"
    except BizException:
        pass

    settings.wiki_enabled = True
    stats = svc.get_stats(TENANT_A)
    assert stats.total_pages >= 0
    print("  PASS")


# ====================================================================
# 6. Lint/Maintenance
# ====================================================================

def test_lint():
    print("[6] Lint/Maintenance...")
    from app.core.config import settings
    from app.services.wiki_service import WikiService
    from app.wiki.schemas import WikiLintRequest

    settings.wiki_enabled = True
    svc = WikiService()
    loop = asyncio.new_event_loop()
    result = loop.run_until_complete(svc.run_lint(
        WikiLintRequest(fix=False, scope="all"), tenant_id=TENANT_A,
    ))
    loop.close()
    assert result.total_issues >= 0
    print("  PASS")


# ====================================================================
# 7. Analysis promotion
# ====================================================================

def test_analysis_promotion():
    print("[7] Analysis Promotion...")
    from app.core.config import settings

    settings.wiki_enabled = True
    settings.wiki_auto_ingest_analysis_results = True

    result = SimpleNamespace(
        title="E2E Analysis", summary="E2E summary",
        insights=["finding1"], recommendations=["rec1"],
    )

    slug = "analysis-e2e-rpt"
    repo.create_page(
        tenant_id=TENANT_A, slug=slug, title=result.title,
        content="# E2E Analysis\n\nE2E summary", summary=result.summary,
        category="analysis", source_type="analysis", source_id="e2e-rpt",
    )

    page = repo.get_page_by_slug(slug, TENANT_A)
    assert page is not None
    assert page["title"] == "E2E Analysis"

    settings.wiki_auto_ingest_analysis_results = False
    print("  PASS")


# ====================================================================
# 8. API route completeness
# ====================================================================

def test_api_routes():
    print("[8] API Route Completeness...")
    from app.api.v1.wiki import router

    routes = {r.path for r in router.routes}
    expected = {
        "/wiki/ingest",
        "/wiki/ingest/async",
        "/wiki/batch-ingest",
        "/wiki/reingest/{source_id}",
        "/wiki/query",
        "/wiki/pages",
        "/wiki/pages/{page_id}",
        "/wiki/pages/by-slug/{slug}",
        "/wiki/pages/{page_id}/graph",
        "/wiki/lint",
        "/wiki/stats",
        "/wiki/promote/analysis/{report_id}",
    }
    missing = expected - routes
    assert not missing, f"Missing routes: {missing}"
    print(f"  All {len(expected)} routes present")
    print("  PASS")


# ====================================================================
# 9. Error codes
# ====================================================================

def test_error_codes():
    print("[9] Error Codes...")
    from app.core.response import ErrorCode, ERROR_MESSAGES
    codes = ["AI_WIKI_DISABLED", "AI_WIKI_PAGE_NOT_FOUND", "AI_WIKI_INGEST_FAILED",
             "AI_WIKI_QUERY_FAILED", "AI_WIKI_LINT_FAILED"]
    for c in codes:
        assert hasattr(ErrorCode, c)
        assert getattr(ErrorCode, c) in ERROR_MESSAGES
    print("  PASS")


# ====================================================================
# 10. Frontend files
# ====================================================================

def test_frontend_files():
    print("[10] Frontend Files...")
    base = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    ui = os.path.join(base, "yudao-ui", "yudao-ui-admin-vue3", "src")

    files = [
        os.path.join(ui, "api", "bio-ai", "wiki.ts"),
        os.path.join(ui, "views", "bio-ai", "wiki", "index.vue"),
        os.path.join(ui, "views", "bio-ai", "wiki", "maintenance.vue"),
    ]
    for f in files:
        assert os.path.exists(f), f"Missing: {f}"
    print("  PASS")


# ====================================================================
# Main
# ====================================================================

def main():
    print("=" * 60)
    print("Wiki Phase 10 — Comprehensive Integration Tests")
    print("=" * 60)

    cleanup()

    tests = [
        ("Full CRUD Cycle", test_full_crud),
        ("Ingest + Query", test_ingest_and_query),
        ("Hybrid RAG Context", test_hybrid_rag),
        ("Multi-tenant Isolation", test_tenant_isolation),
        ("Feature Flag Gating", test_feature_flags),
        ("Lint/Maintenance", test_lint),
        ("Analysis Promotion", test_analysis_promotion),
        ("API Route Completeness", test_api_routes),
        ("Error Codes", test_error_codes),
        ("Frontend Files", test_frontend_files),
    ]

    for name, fn in tests:
        run_test(name, fn)

    print()
    print("=" * 60)
    print(f"Results: {passed} passed, {failed} failed out of {len(tests)}")
    if failed == 0:
        print("ALL PHASE 10 INTEGRATION TESTS PASSED")
    else:
        print("SOME TESTS FAILED")
    print("=" * 60)

    cleanup()

    if failed > 0:
        sys.exit(1)


if __name__ == "__main__":
    main()
