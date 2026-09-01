"""Tests for analysis result API endpoint registration."""

import pytest


def test_save_analysis_result_endpoint_exists():
    """Verify the save endpoint is registered in data_chat router."""
    from app.api.v1.data_chat import router
    paths = [r.path for r in router.routes if hasattr(r, 'path')]
    assert any('/save' in p for p in paths), f"No /save route found in data_chat. Routes: {paths}"


def test_list_analysis_results_endpoint_exists():
    """Verify the list endpoint is registered in analysis router."""
    from app.api.v1.analysis import router
    paths = [r.path for r in router.routes if hasattr(r, 'path')]
    assert any('analysis-result' in p for p in paths), f"No analysis-results route found in analysis. Routes: {paths}"


def test_get_analysis_result_endpoint_exists():
    """Verify the get-by-id endpoint is registered in analysis router."""
    from app.api.v1.analysis import router
    paths = [r.path for r in router.routes if hasattr(r, 'path')]
    assert any('analysis-results/{result_id}' in p for p in paths), f"No analysis-results/{{result_id}} route found in analysis. Routes: {paths}"


def test_delete_analysis_result_endpoint_exists():
    """Verify the delete endpoint is registered in analysis router."""
    from app.api.v1.analysis import router
    methods_by_path = {}
    for r in router.routes:
        if hasattr(r, 'path') and 'analysis-results/{result_id}' in r.path:
            methods = getattr(r, 'methods', set())
            methods_by_path[r.path] = methods
    has_delete = any('DELETE' in m for m in methods_by_path.values())
    assert has_delete, f"No DELETE analysis-results/{{result_id}} route found. Path methods: {methods_by_path}"
