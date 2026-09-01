"""
Phase 13 — Report HTML includes clickable Wiki entries with data attrs.

Verifies that analysis_service's HTML report generator emits:
  <div class="wiki-entry" data-wiki-page-id="..." data-wiki-slug="..." ...>
when settings.wiki_enrich_reports is enabled and matching wiki pages exist.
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

TENANT = 9931


@pytest.fixture(scope="module", autouse=True)
def _force_flags():
    from app.core.config import settings
    prev_e = settings.wiki_enabled
    prev_r = settings.wiki_enrich_reports
    settings.wiki_enabled = True
    settings.wiki_enrich_reports = True
    yield
    settings.wiki_enabled = prev_e
    settings.wiki_enrich_reports = prev_r


@pytest.fixture
def _seed_wiki():
    from app.wiki.vector_store import get_wiki_vector_store
    repo = WikiRepository()
    vs = get_wiki_vector_store()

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
        slug="report-test-page",
        title="生物多样性报告测试页",
        summary="这是报告渲染测试用的 Wiki 页面。",
        content="Biodiversity report test content.",
        category="concept",
        tags_json=json.dumps(["report-test"]),
        source_type="manual",
        source_id="report-test",
    )
    page["tags"] = ["report-test"]
    vs.upsert_page(page, TENANT)
    time.sleep(0.3)
    yield page
    with engine.connect() as conn:
        for t in ("bio_ai_wiki_operation_log", "bio_ai_wiki_link", "bio_ai_wiki_page"):
            conn.execute(text(f"DELETE FROM {t} WHERE tenant_id = :t"), {"t": TENANT})
        conn.commit()


@pytest.mark.asyncio
async def test_report_html_has_clickable_wiki_entry(_seed_wiki):
    """Rendered report HTML must include data-wiki-page-id for the seeded page."""
    from app.services.analysis_service import get_analysis_service
    svc = get_analysis_service()

    analysis_results = [
        {
            "question": "生物多样性 报告测试",
            "answer": "sample answer text",
            "skill_name": "custom",
            "type": "quick",
        }
    ]

    html = await svc.generate_html_from_analysis_results(
        title="生物多样性测试报告",
        analysis_results=analysis_results,
        include_charts=False,
        additional_notes=None,
        rag_chunks=None,
        narrative_style="technical",
        report_template="scientific",
        auto_organize=False,
        include_recommendations=False,
        tenant_id=TENANT,
    )

    assert html, "Expected non-empty HTML"
    assert 'data-wiki-page-id=' in html, "HTML must include data-wiki-page-id attr for click-through"
    assert 'class="wiki-entry"' in html
    # Page id of seeded page should be present
    assert f'data-wiki-page-id="{_seed_wiki["id"]}"' in html
