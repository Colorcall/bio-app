"""
Phase 4 tests — Knowledge ingest integration, JobQueue handler registration,
source mapping, and auto-ingest hook.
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

DB_URL = os.environ["BIO_AI_DB_URL"]
engine = create_engine(DB_URL, pool_pre_ping=True)
reset_engine(engine)

TENANT = 9905


def cleanup():
    with engine.connect() as conn:
        for table in ("bio_ai_wiki_operation_log", "bio_ai_wiki_link", "bio_ai_wiki_page"):
            conn.execute(text(f"DELETE FROM {table} WHERE tenant_id = :t"), {"t": TENANT})
        conn.commit()


# ====================================================================
# Test: Wiki Job Handlers Registered
# ====================================================================

def test_job_handler_registration():
    print("[TEST] Wiki Job Handler Registration...")
    from app.core.config import settings

    original = settings.wiki_enabled
    settings.wiki_enabled = True

    from app.core.job_queue import JobQueue
    from app.wiki.jobs import register_wiki_handlers

    q = JobQueue()
    register_wiki_handlers(q)

    assert "wiki_ingest" in q._handlers
    assert "wiki_reingest" in q._handlers
    assert "wiki_lint" in q._handlers
    print(f"  Handlers: {list(q._handlers.keys())}")

    # Test disabled
    settings.wiki_enabled = False
    q2 = JobQueue()
    register_wiki_handlers(q2)
    assert "wiki_ingest" not in q2._handlers
    print("  Disabled mode skips registration")

    settings.wiki_enabled = original
    print("  PASS: Wiki Job Handler Registration")


# ====================================================================
# Test: Wiki Ingest Handler (mocked LLM)
# ====================================================================

def test_wiki_ingest_handler():
    print("[TEST] Wiki Ingest Handler...")
    from app.core.config import settings
    from app.core.model_gateway import ChatCompletionResult
    from app.core.job_queue import JobHandlerContext
    from app.wiki.jobs import wiki_ingest_handler

    settings.wiki_enabled = True

    mock_llm_response = json.dumps({
        "pages": [
            {"slug": "job-test-page", "title": "Job Test Page", "content": "# Test",
             "summary": "Test summary", "category": "concept", "tags": ["test"]},
        ],
        "links": [],
    })

    mock_gateway = MagicMock()
    mock_gateway.chat_completion = AsyncMock(return_value=ChatCompletionResult(
        content=mock_llm_response, model="mock", provider="mock", usage={},
    ))

    ctx = JobHandlerContext(
        job_id="test-job-1",
        tenant_id=TENANT,
        user_id=None,
        payload={
            "source_id": "doc-job-test",
            "source_type": "document",
            "max_pages": 3,
            "tenant_id": TENANT,
        },
    )

    progress_calls = []
    def mock_progress(p, msg=None):
        progress_calls.append((p, msg))

    with patch("app.services.wiki_service.WikiService._fetch_source_content", return_value="Raw doc text"):
        from app.services.wiki_service import get_wiki_service
        svc = get_wiki_service()
        svc._llm._gateway = mock_gateway

        result = wiki_ingest_handler(ctx, mock_progress)

    assert result["pages_created"] >= 1
    assert len(progress_calls) >= 2  # at least start + finish
    print(f"  Result: {result}")
    print(f"  Progress calls: {len(progress_calls)}")

    print("  PASS: Wiki Ingest Handler")


# ====================================================================
# Test: Wiki Lint Handler
# ====================================================================

def test_wiki_lint_handler():
    print("[TEST] Wiki Lint Handler...")
    from app.core.config import settings
    from app.core.job_queue import JobHandlerContext
    from app.wiki.jobs import wiki_lint_handler

    settings.wiki_enabled = True

    ctx = JobHandlerContext(
        job_id="test-lint-1",
        tenant_id=TENANT,
        user_id=None,
        payload={"tenant_id": TENANT, "fix": False, "scope": "all"},
    )

    progress_calls = []
    result = wiki_lint_handler(ctx, lambda p, msg=None: progress_calls.append((p, msg)))

    assert "total_issues" in result
    assert "issues" in result
    print(f"  Lint result: {result['total_issues']} issues")

    print("  PASS: Wiki Lint Handler")


# ====================================================================
# Test: Source Content Fetching
# ====================================================================

def test_source_content_fetch():
    print("[TEST] Source Content Fetching...")
    from app.services.wiki_service import WikiService

    svc = WikiService()

    # Non-existent doc — should return None gracefully
    result = svc._fetch_source_content("non-existent-id", "document", TENANT)
    assert result is None
    print("  Non-existent doc: None (OK)")

    # Non-existent analysis — should return None gracefully
    result2 = svc._fetch_source_content("non-existent-id", "analysis", TENANT)
    assert result2 is None
    print("  Non-existent analysis: None (OK)")

    # Unknown source type — should return None gracefully
    result3 = svc._fetch_source_content("any-id", "unknown_type", TENANT)
    assert result3 is None
    print("  Unknown type: None (OK)")

    print("  PASS: Source Content Fetching")


# ====================================================================
# Test: Auto-Ingest Hook Flags
# ====================================================================

def test_auto_ingest_hook():
    print("[TEST] Auto-Ingest Hook Flags...")
    from app.core.config import settings
    from app.services.knowledge_service import KnowledgeService

    svc = KnowledgeService()

    # When both flags are off, should be a no-op
    settings.wiki_enabled = False
    settings.wiki_auto_ingest_on_document_process = False
    svc._try_wiki_auto_ingest("doc-123", TENANT)
    print("  Both off: no-op (OK)")

    # When wiki_enabled but auto_ingest off, still no-op
    settings.wiki_enabled = True
    settings.wiki_auto_ingest_on_document_process = False
    svc._try_wiki_auto_ingest("doc-123", TENANT)
    print("  Wiki on, auto-ingest off: no-op (OK)")

    # Reset
    settings.wiki_enabled = False
    settings.wiki_auto_ingest_on_document_process = False

    print("  PASS: Auto-Ingest Hook Flags")


# ====================================================================
# Test: Async Ingest API Route Exists
# ====================================================================

def test_async_ingest_route():
    print("[TEST] Async Ingest API Route...")
    from app.api.v1.wiki import router

    routes = {r.path for r in router.routes}
    assert "/wiki/ingest/async" in routes
    print("  /wiki/ingest/async route found")

    print("  PASS: Async Ingest API Route")


# ====================================================================
# Main
# ====================================================================

def main():
    print("=" * 60)
    print("Wiki Phase 4 Tests")
    print("=" * 60)

    cleanup()

    try:
        test_job_handler_registration()
        test_wiki_ingest_handler()
        test_wiki_lint_handler()
        test_source_content_fetch()
        test_auto_ingest_hook()
        test_async_ingest_route()

        print()
        print("=" * 60)
        print("ALL PHASE 4 TESTS PASSED")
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
