"""
Wiki vector-index backfill CLI.

Usage:
    python -m app.wiki.embed_backfill              # all tenants
    python -m app.wiki.embed_backfill --tenant 1   # single tenant
"""

import argparse
import sys

from app.core.logging import get_logger, setup_logging
from app.repositories.wiki_repo import WikiRepository
from app.services.wiki_service import get_wiki_service

logger = get_logger(__name__)


def list_tenants_with_pages(repo: WikiRepository) -> list:
    """Discover distinct tenant_ids that have at least one wiki page."""
    session = repo.get_session()
    try:
        from app.models.db.wiki_page import BioAiWikiPage
        rows = (
            session.query(BioAiWikiPage.tenant_id)
            .filter(BioAiWikiPage.deleted == 0)
            .distinct()
            .all()
        )
        return [r[0] for r in rows]
    finally:
        session.close()


def main():
    parser = argparse.ArgumentParser(description="Backfill wiki vector embeddings.")
    parser.add_argument("--tenant", type=int, help="Only reindex this tenant_id.")
    parser.add_argument("--batch-size", type=int, default=100)
    args = parser.parse_args()

    setup_logging(log_level="INFO", json_format=False)

    repo = WikiRepository()
    svc = get_wiki_service()

    if args.tenant:
        tenants = [args.tenant]
    else:
        tenants = list_tenants_with_pages(repo)

    logger.info(f"Backfilling wiki vectors for tenants: {tenants}")

    total = 0
    for tid in tenants:
        try:
            count = svc.reindex_tenant(tid, batch_size=args.batch_size)
            logger.info(f"  tenant={tid}: indexed {count} pages")
            total += count
        except Exception as e:
            logger.error(f"  tenant={tid}: FAILED — {e}")

    logger.info(f"DONE. Total indexed: {total}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
