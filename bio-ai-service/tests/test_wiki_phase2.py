"""
Phase 2 tests for Wiki module: schemas, query engine, maintenance engine,
and LLM processor (mocked via ModelGateway mock provider).
"""

import asyncio
import json
import os
import sys
from datetime import datetime, timedelta
from unittest.mock import AsyncMock, patch, MagicMock

# Ensure the project root is in the path
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

# Override DB URL for local testing before importing app modules
os.environ["BIO_AI_DB_URL"] = "mysql+pymysql://root:123456@127.0.0.1:3306/ruoyi-vue-pro?charset=utf8mb4"

from sqlalchemy import create_engine, text

from app.repositories.base_repo import reset_engine
from app.repositories.wiki_repo import WikiRepository

# ---- Setup DB ----

DB_URL = os.environ["BIO_AI_DB_URL"]
engine = create_engine(DB_URL, pool_pre_ping=True)
reset_engine(engine)

repo = WikiRepository()
TENANT = 9903


def cleanup():
    with engine.connect() as conn:
        for table in ("bio_ai_wiki_operation_log", "bio_ai_wiki_link", "bio_ai_wiki_page"):
            conn.execute(text(f"DELETE FROM {table} WHERE tenant_id = :t"), {"t": TENANT})
        conn.commit()


def seed_data():
    """Create test pages and links for query / maintenance tests."""
    p1 = repo.create_page(
        tenant_id=TENANT, slug="amur-tiger", title="Amur Tiger",
        content="# Amur Tiger\nThe Amur tiger is a population of *Panthera tigris*...",
        summary="Overview of the Amur tiger.", category="species",
        tags_json=json.dumps(["tiger", "endangered"]), created_by=1,
    )
    p2 = repo.create_page(
        tenant_id=TENANT, slug="temperate-forest", title="Temperate Forest",
        content="# Temperate Forest\nTemperate forests are found in...",
        summary="Temperate forest ecosystem.", category="habitat",
        tags_json=json.dumps(["forest", "ecosystem"]),
    )
    p3 = repo.create_page(
        tenant_id=TENANT, slug="cites-convention", title="CITES Convention",
        content="# CITES\nThe Convention on International Trade in Endangered Species...",
        summary="Overview of CITES.", category="policy",
    )
    # Orphan page — no links
    p4 = repo.create_page(
        tenant_id=TENANT, slug="orphan-topic", title="Orphan Topic",
        content="# Orphan\nThis page has no links.", category="concept",
    )
    # Low quality page
    p5 = repo.create_page(
        tenant_id=TENANT, slug="stub-page", title="Stub Page",
        content="TODO", category="concept",
    )
    repo.update_page(p5["id"], TENANT, {"quality_score": 20})

    # Links
    repo.create_link(TENANT, p1["id"], p2["id"], relation_type="related", confidence=0.9)
    repo.create_link(TENANT, p1["id"], p3["id"], relation_type="see_also", confidence=0.7)
    repo.create_link(TENANT, p2["id"], p3["id"], relation_type="related")

    return p1, p2, p3, p4, p5


# ====================================================================
# Test: Schemas
# ====================================================================

def test_schemas():
    """Validate that Pydantic schemas can be instantiated and serialized."""
    print("[TEST] Schemas...")

    from app.wiki.schemas import (
        WikiIngestRequest, WikiQueryRequest, WikiPageSummary,
        WikiPageDetail, WikiGraphResponse, WikiLintIssue,
        WikiLintResponse, WikiStatsResponse, WikiCategory,
        WikiPageStatus, WikiSourceType, WikiOperation,
        WikiPageListRequest, WikiPageUpdateRequest,
    )

    # Enums
    assert WikiCategory.SPECIES.value == "species"
    assert WikiPageStatus.ACTIVE.value == "active"
    assert WikiSourceType.DOCUMENT.value == "document"
    assert WikiOperation.INGEST.value == "ingest"

    # Request models
    req = WikiIngestRequest(source_id="abc-123", source_type="document", max_pages=3)
    assert req.source_id == "abc-123"

    qreq = WikiQueryRequest(question="What is a panda?")
    assert qreq.max_pages == 5  # default

    update = WikiPageUpdateRequest(title="New Title", tags=["a", "b"])
    assert update.tags == ["a", "b"]

    listreq = WikiPageListRequest(keyword="tiger", page=2, page_size=10)
    assert listreq.page == 2

    # Response models
    summary = WikiPageSummary(id=1, slug="test", title="Test", status="active")
    assert summary.version == 1  # default

    detail = WikiPageDetail(id=1, slug="test", title="Test", content="# Hello")
    assert detail.related_pages == []

    graph = WikiGraphResponse()
    assert graph.nodes == []

    lint_issue = WikiLintIssue(issue_type="stale", description="Old page")
    assert lint_issue.severity == "warning"

    lint_resp = WikiLintResponse(total_issues=2, issues=[lint_issue])
    assert lint_resp.fixed_count == 0

    stats = WikiStatsResponse(total_pages=10, active_pages=8, categories={"species": 5})
    d = stats.model_dump()
    assert d["total_pages"] == 10

    print("  PASS: All schema models validated")


# ====================================================================
# Test: Constants
# ====================================================================

def test_constants():
    """Verify prompt templates have correct placeholders."""
    print("[TEST] Constants...")

    from app.wiki.constants import (
        PAGE_GENERATION_SYSTEM, PAGE_GENERATION_USER,
        SUMMARIZE_SYSTEM, SUMMARIZE_USER,
        ANSWER_SYSTEM, ANSWER_USER,
        FOLLOWUP_SYSTEM, FOLLOWUP_USER,
        LINT_SYSTEM, LINT_USER,
    )

    # Verify system prompts are non-empty strings
    for name, prompt in [
        ("PAGE_GENERATION_SYSTEM", PAGE_GENERATION_SYSTEM),
        ("SUMMARIZE_SYSTEM", SUMMARIZE_SYSTEM),
        ("ANSWER_SYSTEM", ANSWER_SYSTEM),
        ("FOLLOWUP_SYSTEM", FOLLOWUP_SYSTEM),
        ("LINT_SYSTEM", LINT_SYSTEM),
    ]:
        assert isinstance(prompt, str) and len(prompt) > 10, f"{name} is empty or too short"

    # Verify user templates have expected placeholders
    assert "{max_pages}" in PAGE_GENERATION_USER
    assert "{source_content}" in PAGE_GENERATION_USER
    assert "{title}" in SUMMARIZE_USER
    assert "{content}" in SUMMARIZE_USER
    assert "{question}" in ANSWER_USER
    assert "{pages_context}" in ANSWER_USER
    assert "{question}" in FOLLOWUP_USER
    assert "{answer}" in FOLLOWUP_USER
    assert "{slug}" in LINT_USER
    assert "{content}" in LINT_USER

    print("  PASS: All prompt templates validated")


# ====================================================================
# Test: Query Engine
# ====================================================================

def test_query_engine(p1, p2, p3, p4, p5):
    """Test WikiQueryEngine search, retrieval, and graph assembly."""
    print("[TEST] Query Engine...")

    from app.wiki.query import WikiQueryEngine

    qe = WikiQueryEngine(repo=repo)

    # Get by id
    detail = qe.get_page_by_id(p1["id"], TENANT)
    assert detail is not None
    assert detail.slug == "amur-tiger"
    assert len(detail.related_pages) == 2  # linked to p2 and p3
    print(f"  get_page_by_id: found '{detail.title}' with {len(detail.related_pages)} related")

    # Get by slug
    detail_slug = qe.get_page_by_slug("temperate-forest", TENANT)
    assert detail_slug is not None
    assert detail_slug.title == "Temperate Forest"

    # Tenant isolation
    assert qe.get_page_by_id(p1["id"], 9999) is None

    # Search by keyword
    results = qe.search_pages(TENANT, keyword="tiger")
    assert any(r.slug == "amur-tiger" for r in results), "Should find tiger page"

    # Search by category
    results_cat = qe.search_pages(TENANT, category="habitat")
    assert any(r.slug == "temperate-forest" for r in results_cat)

    # Search for context (lightweight dicts)
    ctx = qe.search_for_context(TENANT, keyword="tiger", max_pages=3)
    assert len(ctx) >= 1
    assert "content" in ctx[0]

    # Related pages
    related = qe.get_related_pages(p1["id"], TENANT)
    slugs = {r.slug for r in related}
    assert "temperate-forest" in slugs
    assert "cites-convention" in slugs

    # Graph
    graph = qe.get_page_graph(p1["id"], TENANT, depth=1)
    assert len(graph.nodes) >= 3  # p1 + p2 + p3
    assert len(graph.edges) >= 2  # p1->p2, p1->p3
    print(f"  Graph: {len(graph.nodes)} nodes, {len(graph.edges)} edges")

    # Deeper graph
    graph2 = qe.get_page_graph(p1["id"], TENANT, depth=2)
    assert len(graph2.nodes) >= 3
    # depth=2 should also pick up p2->p3 link
    assert len(graph2.edges) >= 3
    print(f"  Graph depth=2: {len(graph2.nodes)} nodes, {len(graph2.edges)} edges")

    print("  PASS: Query Engine")


# ====================================================================
# Test: Maintenance Engine
# ====================================================================

def test_maintenance_engine(p1, p2, p3, p4, p5):
    """Test WikiMaintenanceEngine checks."""
    print("[TEST] Maintenance Engine...")

    from app.wiki.maintenance import WikiMaintenanceEngine

    me = WikiMaintenanceEngine(repo=repo)

    # Orphan detection — p4 should be orphan
    orphans = me.find_orphan_pages(TENANT)
    orphan_ids = {i.page_id for i in orphans}
    assert p4["id"] in orphan_ids, f"Page {p4['id']} should be orphan"
    assert p5["id"] in orphan_ids, f"Page {p5['id']} should also be orphan (no links)"
    assert p1["id"] not in orphan_ids, f"Page {p1['id']} should NOT be orphan"
    print(f"  Orphans found: {len(orphans)}")

    # Low quality detection
    low_q = me.find_low_quality_pages(TENANT, threshold=40)
    low_q_ids = {i.page_id for i in low_q}
    assert p5["id"] in low_q_ids, f"Page {p5['id']} (score=20) should be low quality"
    print(f"  Low quality found: {len(low_q)}")

    # Stale detection — all pages are new, so none should be stale
    stale = me.find_stale_pages(TENANT)
    assert len(stale) == 0, "No pages should be stale (all just created)"
    print(f"  Stale found: {len(stale)} (expected 0)")

    # Broken links — none should exist in our test data
    broken = me.find_broken_links(TENANT)
    assert len(broken) == 0, "No broken links expected"
    print(f"  Broken links found: {len(broken)} (expected 0)")

    # Duplicate detection — no duplicates in test data
    dupes = me.find_duplicate_slugs(TENANT)
    assert len(dupes) == 0, "No duplicates expected"

    # Run all checks
    all_issues = me.run_all_checks(TENANT, scope="all")
    assert len(all_issues) >= 3  # at least 2 orphans + 1 low quality
    print(f"  All checks: {len(all_issues)} total issues")

    # Scoped check
    orphan_only = me.run_all_checks(TENANT, scope="orphan")
    assert all(i.issue_type == "orphan" for i in orphan_only)

    print("  PASS: Maintenance Engine")


# ====================================================================
# Test: LLM Processor (mocked)
# ====================================================================

def test_llm_processor_mocked():
    """Test WikiLLMProcessor with mocked ModelGateway."""
    print("[TEST] LLM Processor (mocked)...")

    from app.core.model_gateway import ChatCompletionResult
    from app.wiki.llm_processor import WikiLLMProcessor, _safe_parse_json

    # Test _safe_parse_json
    assert _safe_parse_json('{"a":1}') == {"a": 1}
    assert _safe_parse_json('```json\n{"a":1}\n```') == {"a": 1}
    assert _safe_parse_json('some text {"a":1} more text') == {"a": 1}
    assert _safe_parse_json('["a","b"]') == ["a", "b"]
    assert _safe_parse_json('not json at all') is None
    print("  _safe_parse_json: OK")

    # Mock the gateway
    mock_gateway = MagicMock()
    processor = WikiLLMProcessor()
    processor._gateway = mock_gateway

    loop = asyncio.new_event_loop()

    # Test generate_pages_from_source
    mock_response = ChatCompletionResult(
        content=json.dumps({
            "pages": [
                {"slug": "test-slug", "title": "Test", "content": "# Test", "summary": "A test", "category": "concept", "tags": ["test"]}
            ],
            "links": []
        }),
        model="mock", provider="mock", usage={},
    )
    mock_gateway.chat_completion = AsyncMock(return_value=mock_response)
    result = loop.run_until_complete(processor.generate_pages_from_source(
        tenant_id=TENANT, source_content="Some source text", max_pages=3,
    ))
    assert len(result["pages"]) == 1
    assert result["pages"][0]["slug"] == "test-slug"
    print("  generate_pages_from_source: OK")

    # Test generate_summary
    mock_gateway.chat_completion = AsyncMock(return_value=ChatCompletionResult(
        content="This is a summary of the page.", model="mock", provider="mock", usage={},
    ))
    summary = loop.run_until_complete(processor.generate_summary(
        tenant_id=TENANT, title="Test", content="Some content",
    ))
    assert "summary" in summary.lower()
    print("  generate_summary: OK")

    # Test generate_answer
    mock_gateway.chat_completion = AsyncMock(return_value=ChatCompletionResult(
        content="The Amur tiger lives in temperate forests.", model="mock", provider="mock", usage={},
    ))
    answer = loop.run_until_complete(processor.generate_answer(
        tenant_id=TENANT, question="Where does the Amur tiger live?",
        pages_context="# Amur Tiger\nLives in temperate forests.",
    ))
    assert "tiger" in answer.lower()
    print("  generate_answer: OK")

    # Test suggest_followups
    mock_gateway.chat_completion = AsyncMock(return_value=ChatCompletionResult(
        content='["What is its diet?", "How many are left?", "Where is its habitat?"]',
        model="mock", provider="mock", usage={},
    ))
    followups = loop.run_until_complete(processor.suggest_followups(
        tenant_id=TENANT, question="Tell me about Amur tiger", answer="...",
    ))
    assert len(followups) == 3
    print("  suggest_followups: OK")

    # Test lint_page
    mock_gateway.chat_completion = AsyncMock(return_value=ChatCompletionResult(
        content=json.dumps({
            "quality_score": 75,
            "issues": [{"type": "incomplete", "description": "Missing habitat info", "severity": "warning", "auto_fixable": False}],
            "suggested_links": ["temperate-forest"],
        }),
        model="mock", provider="mock", usage={},
    ))
    lint = loop.run_until_complete(processor.lint_page(
        tenant_id=TENANT, slug="amur-tiger", title="Amur Tiger",
        content="# Amur Tiger\n...", category="species", version=1,
    ))
    assert lint["quality_score"] == 75
    assert len(lint["issues"]) == 1
    assert lint["suggested_links"] == ["temperate-forest"]
    print("  lint_page: OK")

    # Test fallback on malformed JSON
    mock_gateway.chat_completion = AsyncMock(return_value=ChatCompletionResult(
        content="This is not JSON", model="mock", provider="mock", usage={},
    ))
    bad_result = loop.run_until_complete(processor.generate_pages_from_source(
        tenant_id=TENANT, source_content="Something", max_pages=1,
    ))
    assert bad_result == {"pages": [], "links": []}
    print("  Fallback on malformed JSON: OK")

    loop.close()
    print("  PASS: LLM Processor (mocked)")


# ====================================================================
# Main
# ====================================================================

def main():
    print("=" * 60)
    print("Wiki Phase 2 Tests")
    print("=" * 60)

    cleanup()

    try:
        test_schemas()
        test_constants()

        # Seed data for query + maintenance tests
        p1, p2, p3, p4, p5 = seed_data()

        test_query_engine(p1, p2, p3, p4, p5)
        test_maintenance_engine(p1, p2, p3, p4, p5)
        test_llm_processor_mocked()

        print()
        print("=" * 60)
        print("ALL PHASE 2 TESTS PASSED")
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
