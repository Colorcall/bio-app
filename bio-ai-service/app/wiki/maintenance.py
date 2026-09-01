"""
Wiki Maintenance Module — orphan, stale, broken-link, and quality checks.

This module performs read-only analysis against the wiki repository.
Actual fixes (refresh, delete, relink) are triggered by the service layer.
"""

from datetime import datetime, timedelta
from typing import List, Optional

from app.core.config import settings
from app.core.logging import get_logger
from app.repositories.wiki_repo import WikiRepository
from app.wiki.schemas import WikiLintIssue

logger = get_logger(__name__)


class WikiMaintenanceEngine:
    """Stateless maintenance checks for the wiki."""

    def __init__(self, repo: WikiRepository = None):
        self._repo = repo or WikiRepository()

    def find_stale_pages(self, tenant_id: int) -> List[WikiLintIssue]:
        """Find pages that haven't been refreshed within the configured threshold."""
        stale_days = settings.wiki_stale_page_days
        cutoff = datetime.now() - timedelta(days=stale_days)

        # Get all active pages
        pages = self._repo.list_pages(tenant_id=tenant_id, status="active", limit=10000)
        issues: List[WikiLintIssue] = []

        for page in pages:
            refreshed = page.get("last_refreshed_at") or page.get("updated_at") or page.get("created_at")
            if refreshed and refreshed < cutoff:
                issues.append(WikiLintIssue(
                    page_id=page["id"],
                    slug=page["slug"],
                    issue_type="stale",
                    description=f"Page has not been updated in {stale_days}+ days (last: {refreshed})",
                    severity="warning",
                    auto_fixable=True,
                ))
        return issues

    def find_orphan_pages(self, tenant_id: int) -> List[WikiLintIssue]:
        """Find pages with no incoming or outgoing links."""
        pages = self._repo.list_pages(tenant_id=tenant_id, limit=10000)
        issues: List[WikiLintIssue] = []

        for page in pages:
            pid = page["id"]
            out_links = self._repo.get_links_from(pid, tenant_id)
            in_links = self._repo.get_links_to(pid, tenant_id)
            if not out_links and not in_links:
                issues.append(WikiLintIssue(
                    page_id=pid,
                    slug=page["slug"],
                    issue_type="orphan",
                    description="Page has no links to or from other pages",
                    severity="info",
                    auto_fixable=False,
                ))
        return issues

    def find_broken_links(self, tenant_id: int) -> List[WikiLintIssue]:
        """Find links that point to deleted or non-existent pages."""
        pages = self._repo.list_pages(tenant_id=tenant_id, limit=10000)
        issues: List[WikiLintIssue] = []
        valid_ids = {p["id"] for p in pages}

        for page in pages:
            pid = page["id"]
            out_links = self._repo.get_links_from(pid, tenant_id)
            for link in out_links:
                if link["to_page_id"] not in valid_ids:
                    issues.append(WikiLintIssue(
                        page_id=pid,
                        slug=page["slug"],
                        issue_type="broken_link",
                        description=f"Link to page id={link['to_page_id']} which does not exist or is deleted",
                        severity="warning",
                        auto_fixable=True,
                    ))
        return issues

    def find_low_quality_pages(
        self,
        tenant_id: int,
        threshold: int = 40,
    ) -> List[WikiLintIssue]:
        """Find pages with a quality score below the given threshold."""
        pages = self._repo.list_pages(tenant_id=tenant_id, limit=10000)
        issues: List[WikiLintIssue] = []

        for page in pages:
            score = page.get("quality_score")
            if score is not None and score < threshold:
                issues.append(WikiLintIssue(
                    page_id=page["id"],
                    slug=page["slug"],
                    issue_type="low_quality",
                    description=f"Quality score {score} is below threshold {threshold}",
                    severity="warning",
                    auto_fixable=True,
                ))
        return issues

    def find_duplicate_slugs(self, tenant_id: int) -> List[WikiLintIssue]:
        """Find pages with very similar titles (potential duplicates).

        Note: The DB enforces unique (tenant_id, slug), so true slug duplicates
        won't exist.  This checks for near-duplicate titles instead.
        """
        pages = self._repo.list_pages(tenant_id=tenant_id, limit=10000)
        issues: List[WikiLintIssue] = []
        title_map: dict = {}

        for page in pages:
            normalised = page["title"].strip().lower()
            if normalised in title_map:
                issues.append(WikiLintIssue(
                    page_id=page["id"],
                    slug=page["slug"],
                    issue_type="duplicate",
                    description=f"Title is near-duplicate of page id={title_map[normalised]} ('{normalised}')",
                    severity="info",
                    auto_fixable=False,
                ))
            else:
                title_map[normalised] = page["id"]

        return issues

    def run_all_checks(self, tenant_id: int, scope: str = "all") -> List[WikiLintIssue]:
        """Run all or scoped maintenance checks and return combined issues."""
        issues: List[WikiLintIssue] = []

        checks = {
            "stale": self.find_stale_pages,
            "orphan": self.find_orphan_pages,
            "broken_link": self.find_broken_links,
            "quality": self.find_low_quality_pages,
            "duplicate": self.find_duplicate_slugs,
        }

        if scope == "all":
            for check in checks.values():
                issues.extend(check(tenant_id))
        elif scope in checks:
            issues.extend(checks[scope](tenant_id))
        else:
            logger.warning(f"Unknown maintenance scope: {scope}, running all checks")
            for check in checks.values():
                issues.extend(check(tenant_id))

        return issues
