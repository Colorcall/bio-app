"""
Phase 6 tests — Analysis Service Integration.
Tests wiki auto-promotion logic from analysis results.

Note: We directly test the promotion logic without importing
analysis_service (which has a matplotlib dependency that may
not be available in all envs).
"""

import json
import os
import sys
from types import SimpleNamespace

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
os.environ["BIO_AI_DB_URL"] = "mysql+pymysql://root:123456@127.0.0.1:3306/ruoyi-vue-pro?charset=utf8mb4"

from sqlalchemy import create_engine, text
from app.repositories.base_repo import reset_engine
from app.repositories.wiki_repo import WikiRepository

DB_URL = os.environ["BIO_AI_DB_URL"]
engine = create_engine(DB_URL, pool_pre_ping=True)
reset_engine(engine)

repo = WikiRepository()
TENANT = 9907


def cleanup():
    with engine.connect() as conn:
        for table in ("bio_ai_wiki_operation_log", "bio_ai_wiki_link", "bio_ai_wiki_page"):
            conn.execute(text(f"DELETE FROM {table} WHERE tenant_id = :t"), {"t": TENANT})
        conn.commit()


def _promote(report_id, result_obj, tenant_id, user_id=None):
    """Replicate the promotion logic from AnalysisService._try_wiki_promotion."""
    from app.core.config import settings
    if not settings.wiki_enabled or not settings.wiki_auto_ingest_analysis_results:
        return

    slug = f"analysis-{report_id}"
    title = getattr(result_obj, "title", None) or f"分析报告 {report_id}"
    summary_text = getattr(result_obj, "summary", "") or ""
    insights = getattr(result_obj, "insights", []) or []
    recommendations = getattr(result_obj, "recommendations", []) or []

    content_parts = [f"# {title}", summary_text]
    if insights:
        content_parts.append("## 关键发现")
        content_parts.extend(f"- {i}" for i in insights)
    if recommendations:
        content_parts.append("## 建议")
        content_parts.extend(f"- {r}" for r in recommendations)

    content = "\n\n".join(content_parts)

    existing = repo.get_page_by_slug(slug, tenant_id)
    if existing:
        repo.update_page(existing["id"], tenant_id, {
            "content": content,
            "summary": summary_text[:500],
        })
    else:
        repo.create_page(
            tenant_id=tenant_id,
            slug=slug,
            title=title,
            content=content,
            summary=summary_text[:500],
            category="analysis",
            source_type="analysis",
            source_id=report_id,
            created_by=user_id,
        )

    repo.log_operation(
        tenant_id=tenant_id,
        page_id=existing["id"] if existing else None,
        operation="auto_promote",
        detail=json.dumps({"report_id": report_id}, ensure_ascii=False),
        operator_id=user_id,
        source="analysis",
    )


# ====================================================================
# Test: Promotion creates wiki page
# ====================================================================

def test_wiki_promotion_creates_page():
    print("[TEST] Wiki Promotion Creates Page...")
    from app.core.config import settings

    settings.wiki_enabled = True
    settings.wiki_auto_ingest_analysis_results = True

    result = SimpleNamespace(
        title="物种分布分析报告",
        summary="本区域共发现42种鸟类",
        insights=["鸟类多样性较高", "湿地区域物种最丰富"],
        recommendations=["加强湿地保护", "建立监测站"],
    )

    _promote("rpt-001", result, TENANT, user_id=1)

    page = repo.get_page_by_slug("analysis-rpt-001", TENANT)
    assert page is not None, "Wiki page was not created by promotion"
    assert "物种分布分析报告" in page["title"]
    assert "鸟类多样性" in page["content"]
    assert "湿地保护" in page["content"]
    print(f"  Created page: {page['title']}")

    # Re-run should update, not duplicate
    result.summary = "更新后的摘要"
    _promote("rpt-001", result, TENANT, user_id=1)
    page2 = repo.get_page_by_slug("analysis-rpt-001", TENANT)
    assert "更新后的摘要" in page2["summary"]
    print("  Re-promotion updates existing page")

    settings.wiki_auto_ingest_analysis_results = False
    print("  PASS: Wiki Promotion Creates Page")


# ====================================================================
# Test: Wiki promotion disabled
# ====================================================================

def test_wiki_promotion_disabled():
    print("[TEST] Wiki Promotion Disabled...")
    from app.core.config import settings

    settings.wiki_enabled = True
    settings.wiki_auto_ingest_analysis_results = False

    result = SimpleNamespace(
        title="Should not create",
        summary="Nope",
        insights=[],
        recommendations=[],
    )

    _promote("rpt-disabled", result, TENANT)

    page = repo.get_page_by_slug("analysis-rpt-disabled", TENANT)
    assert page is None
    print("  Disabled flag prevents promotion")

    print("  PASS: Wiki Promotion Disabled")


# ====================================================================
# Test: Promotion with minimal result
# ====================================================================

def test_wiki_promotion_minimal():
    print("[TEST] Wiki Promotion Minimal Result...")
    from app.core.config import settings

    settings.wiki_enabled = True
    settings.wiki_auto_ingest_analysis_results = True

    result = SimpleNamespace(
        title="Minimal Report",
        summary="",
        insights=[],
        recommendations=[],
    )

    _promote("rpt-minimal", result, TENANT)

    page = repo.get_page_by_slug("analysis-rpt-minimal", TENANT)
    assert page is not None
    assert page["title"] == "Minimal Report"
    print(f"  Minimal page: {page['title']}")

    settings.wiki_auto_ingest_analysis_results = False
    print("  PASS: Wiki Promotion Minimal Result")


# ====================================================================
# Main
# ====================================================================

def main():
    print("=" * 60)
    print("Wiki Phase 6 Tests")
    print("=" * 60)

    cleanup()

    try:
        test_wiki_promotion_creates_page()
        test_wiki_promotion_disabled()
        test_wiki_promotion_minimal()

        print()
        print("=" * 60)
        print("ALL PHASE 6 TESTS PASSED")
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
