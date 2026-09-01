"""
Phase 9 tests — Frontend and Admin UX.
Validates that frontend API client and view files exist and have proper structure.
"""

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

BASE = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
UI_BASE = os.path.join(BASE, "yudao-ui", "yudao-ui-admin-vue3", "src")


def test_wiki_api_client():
    print("[TEST] Wiki API Client File...")
    api_path = os.path.join(UI_BASE, "api", "bio-ai", "wiki.ts")
    assert os.path.exists(api_path), f"Missing: {api_path}"

    with open(api_path) as f:
        content = f.read()

    # Verify key exports exist
    expected_exports = [
        "queryWiki",
        "ingestWikiSource",
        "ingestWikiSourceAsync",
        "batchIngestWiki",
        "reingestWikiSource",
        "getWikiPages",
        "getWikiPage",
        "getWikiPageBySlug",
        "updateWikiPage",
        "deleteWikiPage",
        "getWikiPageGraph",
        "runWikiLint",
        "getWikiStats",
        "promoteAnalysisToWiki",
    ]
    for exp in expected_exports:
        assert exp in content, f"Missing export: {exp}"
    print(f"  All {len(expected_exports)} API exports found")

    # Verify TypeScript interfaces
    expected_types = [
        "WikiPageSummary",
        "WikiPageDetail",
        "WikiQueryRequest",
        "WikiQueryResponse",
        "WikiIngestRequest",
        "WikiIngestResponse",
        "WikiPageUpdateRequest",
        "WikiStatsResponse",
        "WikiLintIssue",
        "WikiLintResponse",
        "WikiGraphResponse",
    ]
    for t in expected_types:
        assert t in content, f"Missing type: {t}"
    print(f"  All {len(expected_types)} TypeScript types found")

    print("  PASS: Wiki API Client File")


def test_wiki_index_view():
    print("[TEST] Wiki Index View...")
    view_path = os.path.join(UI_BASE, "views", "bio-ai", "wiki", "index.vue")
    assert os.path.exists(view_path), f"Missing: {view_path}"

    with open(view_path) as f:
        content = f.read()

    # Verify key UI elements
    assert "Wiki 知识百科" in content
    assert "el-table" in content
    assert "el-drawer" in content
    assert "query-panel" in content
    assert "Wiki 智能问答" in content
    assert "el-dialog" in content  # edit & ingest dialogs
    assert "stats-row" in content
    assert "loadPages" in content
    assert "loadStats" in content
    print("  All key UI elements present")

    print("  PASS: Wiki Index View")


def test_wiki_maintenance_view():
    print("[TEST] Wiki Maintenance View...")
    view_path = os.path.join(UI_BASE, "views", "bio-ai", "wiki", "maintenance.vue")
    assert os.path.exists(view_path), f"Missing: {view_path}"

    with open(view_path) as f:
        content = f.read()

    assert "Wiki 维护管理" in content
    assert "runWikiLint" in content
    assert "lint-result" in content
    assert "el-table" in content
    assert "autoFix" in content
    print("  Maintenance view elements present")

    print("  PASS: Wiki Maintenance View")


def main():
    print("=" * 60)
    print("Wiki Phase 9 Tests")
    print("=" * 60)

    try:
        test_wiki_api_client()
        test_wiki_index_view()
        test_wiki_maintenance_view()

        print()
        print("=" * 60)
        print("ALL PHASE 9 TESTS PASSED")
        print("=" * 60)
    except Exception as e:
        print(f"\nTEST FAILED: {e}")
        import traceback
        traceback.print_exc()
        sys.exit(1)


if __name__ == "__main__":
    main()
