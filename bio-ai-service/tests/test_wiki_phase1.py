"""
Phase 1 tests for Wiki module: ORM models, repository CRUD, and tenant isolation.
"""

import json
import os
import sys

# Ensure the project root is in the path
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

# Override DB URL for local testing before importing app modules
os.environ["BIO_AI_DB_URL"] = "mysql+pymysql://root:123456@127.0.0.1:3306/ruoyi-vue-pro?charset=utf8mb4"

from sqlalchemy import create_engine, text
from sqlalchemy.orm import sessionmaker

from app.repositories.base_repo import reset_engine
from app.repositories.wiki_repo import WikiRepository
from app.core.config import settings

# ---- Setup ----

DB_URL = os.environ["BIO_AI_DB_URL"]
engine = create_engine(DB_URL, pool_pre_ping=True)
reset_engine(engine)  # Inject test engine

repo = WikiRepository()

TENANT_A = 9901
TENANT_B = 9902


def cleanup():
    """Delete test data from wiki tables for test tenants."""
    with engine.connect() as conn:
        for table in ("bio_ai_wiki_operation_log", "bio_ai_wiki_link", "bio_ai_wiki_page"):
            conn.execute(text(f"DELETE FROM {table} WHERE tenant_id IN (:a, :b)"), {"a": TENANT_A, "b": TENANT_B})
        conn.commit()


def test_config_flags():
    """Verify wiki feature flags exist in Settings."""
    print("[TEST] Config flags...")
    assert hasattr(settings, "wiki_enabled"), "wiki_enabled missing"
    assert hasattr(settings, "wiki_auto_ingest_on_document_process"), "wiki_auto_ingest_on_document_process missing"
    assert hasattr(settings, "wiki_enrich_analysis"), "wiki_enrich_analysis missing"
    assert hasattr(settings, "wiki_stale_page_days"), "wiki_stale_page_days missing"
    print("  PASS: All wiki config flags present")


def test_page_crud():
    """Test create / get / update / list / delete for wiki pages."""
    print("[TEST] Page CRUD...")

    # Create
    page = repo.create_page(
        tenant_id=TENANT_A,
        slug="giant-panda-ecology",
        title="Giant Panda Ecology",
        content="# Giant Panda\nLives in bamboo forests...",
        summary="Overview of giant panda ecology.",
        category="species",
        tags_json=json.dumps(["panda", "endangered"]),
        source_type="manual",
        created_by=1001,
    )
    assert page["id"] is not None, "Page id should be auto-generated"
    assert page["slug"] == "giant-panda-ecology"
    assert page["version"] == 1
    assert page["status"] == "active"
    page_id = page["id"]
    print(f"  Created page id={page_id}")

    # Get by id
    fetched = repo.get_page(page_id, TENANT_A)
    assert fetched is not None, "Should find page by id"
    assert fetched["title"] == "Giant Panda Ecology"

    # Get by slug
    fetched_slug = repo.get_page_by_slug("giant-panda-ecology", TENANT_A)
    assert fetched_slug is not None, "Should find page by slug"
    assert fetched_slug["id"] == page_id

    # Update
    ok = repo.update_page(page_id, TENANT_A, {
        "title": "Giant Panda Ecology (Updated)",
        "quality_score": 85,
    })
    assert ok is True
    updated = repo.get_page(page_id, TENANT_A)
    assert updated["title"] == "Giant Panda Ecology (Updated)"
    assert updated["version"] == 2
    assert updated["quality_score"] == 85
    print(f"  Updated page version={updated['version']}")

    # List
    pages = repo.list_pages(TENANT_A, category="species")
    assert any(p["id"] == page_id for p in pages), "Page should appear in list"

    # List with keyword search
    pages_kw = repo.list_pages(TENANT_A, keyword="Panda")
    assert any(p["id"] == page_id for p in pages_kw), "Keyword search should find the page"

    print("  PASS: Page CRUD")
    return page_id


def test_tenant_isolation(page_id_tenant_a: int):
    """Tenant B should NOT see Tenant A's pages."""
    print("[TEST] Tenant isolation...")

    # Tenant B cannot see Tenant A's page
    assert repo.get_page(page_id_tenant_a, TENANT_B) is None, "Tenant B should not see Tenant A's page"

    # Tenant B list should be empty
    pages_b = repo.list_pages(TENANT_B)
    assert not any(p["id"] == page_id_tenant_a for p in pages_b), "Tenant B list must not include Tenant A pages"

    # Create a page for Tenant B
    page_b = repo.create_page(
        tenant_id=TENANT_B,
        slug="snow-leopard",
        title="Snow Leopard",
        category="species",
    )
    assert page_b["tenant_id"] == TENANT_B

    # Tenant A cannot see Tenant B's page
    assert repo.get_page(page_b["id"], TENANT_A) is None, "Tenant A should not see Tenant B's page"

    print("  PASS: Tenant isolation verified")


def test_link_crud(page_id: int):
    """Test create / get / delete for wiki links."""
    print("[TEST] Link CRUD...")

    # Create a second page for linking
    page2 = repo.create_page(
        tenant_id=TENANT_A,
        slug="bamboo-habitat",
        title="Bamboo Habitat",
        category="habitat",
    )
    page2_id = page2["id"]

    # Create link
    link = repo.create_link(
        tenant_id=TENANT_A,
        from_page_id=page_id,
        to_page_id=page2_id,
        relation_type="related",
        confidence=0.92,
    )
    assert link["id"] is not None
    assert link["relation_type"] == "related"
    link_id = link["id"]
    print(f"  Created link id={link_id}")

    # Get outgoing links
    out_links = repo.get_links_from(page_id, TENANT_A)
    assert len(out_links) >= 1
    assert any(l["to_page_id"] == page2_id for l in out_links)

    # Get incoming links
    in_links = repo.get_links_to(page2_id, TENANT_A)
    assert len(in_links) >= 1
    assert any(l["from_page_id"] == page_id for l in in_links)

    # Tenant B should not see these links
    assert len(repo.get_links_from(page_id, TENANT_B)) == 0, "Tenant B should not see links"

    # Delete link
    assert repo.delete_link(link_id, TENANT_A) is True
    after_delete = repo.get_links_from(page_id, TENANT_A)
    assert not any(l["id"] == link_id for l in after_delete), "Deleted link should not appear"

    print("  PASS: Link CRUD")
    return page2_id


def test_operation_log(page_id: int):
    """Test operation logging."""
    print("[TEST] Operation log...")

    log_entry = repo.log_operation(
        tenant_id=TENANT_A,
        operation="ingest",
        page_id=page_id,
        detail=json.dumps({"source": "manual", "pages_created": 1}),
        operator_id=1001,
        source="api",
    )
    assert log_entry["id"] is not None
    assert log_entry["operation"] == "ingest"
    print(f"  Logged operation id={log_entry['id']}")

    # List operations for page
    ops = repo.list_operations(TENANT_A, page_id=page_id)
    assert len(ops) >= 1
    assert ops[0]["operation"] == "ingest"

    # Tenant B should not see logs
    ops_b = repo.list_operations(TENANT_B, page_id=page_id)
    assert len(ops_b) == 0, "Tenant B should not see Tenant A's logs"

    print("  PASS: Operation log")


def test_page_delete_cascades_links():
    """Deleting a page should soft-delete its links."""
    print("[TEST] Delete page cascades to links...")

    p1 = repo.create_page(tenant_id=TENANT_A, slug="cascade-test-1", title="Cascade Test 1")
    p2 = repo.create_page(tenant_id=TENANT_A, slug="cascade-test-2", title="Cascade Test 2")

    link = repo.create_link(tenant_id=TENANT_A, from_page_id=p1["id"], to_page_id=p2["id"])

    # Verify link exists
    assert len(repo.get_links_from(p1["id"], TENANT_A)) == 1

    # Delete page 1
    repo.delete_page(p1["id"], TENANT_A)

    # Link should be soft-deleted
    remaining = repo.get_links_from(p1["id"], TENANT_A)
    assert len(remaining) == 0, "Links from deleted page should be soft-deleted"

    print("  PASS: Delete cascade")


def test_stats():
    """Test wiki statistics aggregation."""
    print("[TEST] Stats...")

    stats = repo.get_stats(TENANT_A)
    assert "total_pages" in stats
    assert "active_pages" in stats
    assert "link_count" in stats
    assert "categories" in stats
    assert stats["total_pages"] >= 1
    print(f"  Stats: {stats}")
    print("  PASS: Stats")


def main():
    print("=" * 60)
    print("Wiki Phase 1 Tests")
    print("=" * 60)

    cleanup()

    try:
        test_config_flags()
        page_id = test_page_crud()
        test_tenant_isolation(page_id)
        test_link_crud(page_id)
        test_operation_log(page_id)
        test_page_delete_cascades_links()
        test_stats()

        print()
        print("=" * 60)
        print("ALL PHASE 1 TESTS PASSED")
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
