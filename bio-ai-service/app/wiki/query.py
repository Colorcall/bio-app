"""
Wiki Query Engine — tenant-aware page search, retrieval, and graph assembly.

This layer is repository-driven and does NOT call LLMs directly.
LLM-based answer generation is handled by llm_processor.py.
"""

from typing import Dict, List, Optional, Any

from app.core.logging import get_logger
from app.repositories.wiki_repo import WikiRepository
from app.wiki.schemas import (
    WikiPageSummary,
    WikiPageDetail,
    WikiGraphNode,
    WikiGraphEdge,
    WikiGraphResponse,
    WikiLinkInfo,
)

logger = get_logger(__name__)


class WikiQueryEngine:
    """Tenant-aware wiki query operations backed by WikiRepository."""

    def __init__(self, repo: WikiRepository = None):
        self._repo = repo or WikiRepository()

    # ---- Page Retrieval ----

    def get_page_by_id(self, page_id: int, tenant_id: int) -> Optional[WikiPageDetail]:
        """Fetch a full page by id, including related pages."""
        row = self._repo.get_page(page_id, tenant_id)
        if not row:
            return None
        related = self._get_related_pages(page_id, tenant_id)
        return self._to_detail(row, related)

    def get_page_by_slug(self, slug: str, tenant_id: int) -> Optional[WikiPageDetail]:
        """Fetch a full page by slug, including related pages."""
        row = self._repo.get_page_by_slug(slug, tenant_id)
        if not row:
            return None
        related = self._get_related_pages(row["id"], tenant_id)
        return self._to_detail(row, related)

    # ---- Search / List ----

    def search_pages(
        self,
        tenant_id: int,
        keyword: str = None,
        category: str = None,
        status: str = None,
        page: int = 1,
        page_size: int = 20,
    ) -> List[WikiPageSummary]:
        """Search / list pages with optional filters. Includes link counts."""
        offset = (page - 1) * page_size
        rows = self._repo.list_pages(
            tenant_id=tenant_id,
            category=category,
            status=status,
            keyword=keyword,
            limit=page_size,
            offset=offset,
        )
        if not rows:
            return []
        # Fetch link counts in batch
        page_ids = [r["id"] for r in rows]
        link_counts = self._repo.get_link_counts_batch(page_ids, tenant_id)
        return [self._to_summary(r, link_counts.get(r["id"], {"outgoing": 0, "incoming": 0})) for r in rows]

    def search_for_context(
        self,
        tenant_id: int,
        keyword: str,
        category: str = None,
        max_pages: int = 6,
    ) -> List[Dict[str, Any]]:
        """Search pages and return lightweight dicts for LLM context assembly.

        Uses the hybrid (vector + keyword + graph expansion) engine when available,
        and falls back to plain LIKE matching if it errors.
        """
        # 1. Try hybrid search first (vector + jieba keyword + RRF)
        try:
            from app.wiki.search import get_wiki_search_engine
            hits = get_wiki_search_engine().search(
                query=(keyword or "")[:500],
                tenant_id=tenant_id,
                top_k=max_pages,
                category=category,
            )
            if hits:
                # Load full records (need content for LLM context)
                out: List[Dict[str, Any]] = []
                for h in hits:
                    r = self._repo.get_page(h.page_id, tenant_id)
                    if r:
                        out.append({
                            "id": r["id"],
                            "slug": r["slug"],
                            "title": r["title"],
                            "content": r.get("content", ""),
                            "summary": r.get("summary", ""),
                        })
                if out:
                    return out
        except Exception:
            pass

        # 2. Fallback: keyword LIKE
        rows = self._repo.list_pages(
            tenant_id=tenant_id,
            keyword=keyword,
            category=category,
            limit=max_pages,
            offset=0,
        )
        return [
            {
                "id": r["id"],
                "slug": r["slug"],
                "title": r["title"],
                "content": r.get("content", ""),
                "summary": r.get("summary", ""),
            }
            for r in rows
        ]

    # ---- Related Pages ----

    def get_related_pages(self, page_id: int, tenant_id: int) -> List[WikiPageSummary]:
        """Get pages related to a given page (outgoing + incoming links)."""
        return self._get_related_pages(page_id, tenant_id)

    # ---- Graph ----

    def get_page_graph(self, page_id: int, tenant_id: int, depth: int = 1) -> WikiGraphResponse:
        """Build a graph centred on a page, expanding to the given depth.

        depth=1 returns the page and its direct neighbours.
        """
        visited_ids: set = set()
        nodes: Dict[int, WikiGraphNode] = {}
        edges: List[WikiGraphEdge] = []

        frontier = {page_id}
        for _ in range(depth):
            next_frontier: set = set()
            for pid in frontier:
                if pid in visited_ids:
                    continue
                visited_ids.add(pid)

                # Add node
                if pid not in nodes:
                    page_data = self._repo.get_page(pid, tenant_id)
                    if page_data:
                        nodes[pid] = WikiGraphNode(
                            id=page_data["id"],
                            slug=page_data["slug"],
                            title=page_data["title"],
                            category=page_data.get("category"),
                            status=page_data.get("status", "active"),
                        )

                # Outgoing links
                out_links = self._repo.get_links_from(pid, tenant_id)
                for link in out_links:
                    target = link["to_page_id"]
                    edges.append(WikiGraphEdge(
                        source=pid,
                        target=target,
                        relation_type=link["relation_type"],
                        confidence=link.get("confidence"),
                    ))
                    next_frontier.add(target)

                # Incoming links
                in_links = self._repo.get_links_to(pid, tenant_id)
                for link in in_links:
                    source = link["from_page_id"]
                    edges.append(WikiGraphEdge(
                        source=source,
                        target=pid,
                        relation_type=link["relation_type"],
                        confidence=link.get("confidence"),
                    ))
                    next_frontier.add(source)

            frontier = next_frontier - visited_ids

        # Ensure all edge endpoints have node entries
        for edge in edges:
            for nid in (edge.source, edge.target):
                if nid not in nodes:
                    page_data = self._repo.get_page(nid, tenant_id)
                    if page_data:
                        nodes[nid] = WikiGraphNode(
                            id=page_data["id"],
                            slug=page_data["slug"],
                            title=page_data["title"],
                            category=page_data.get("category"),
                            status=page_data.get("status", "active"),
                        )

        # Deduplicate edges
        seen_edges: set = set()
        unique_edges: List[WikiGraphEdge] = []
        for e in edges:
            key = (e.source, e.target, e.relation_type)
            if key not in seen_edges:
                seen_edges.add(key)
                unique_edges.append(e)

        return WikiGraphResponse(
            nodes=list(nodes.values()),
            edges=unique_edges,
        )

    # ---- Internal Helpers ----

    def _get_related_pages(self, page_id: int, tenant_id: int) -> List[WikiPageSummary]:
        """Collect related pages from outgoing + incoming links."""
        related_ids: set = set()
        for link in self._repo.get_links_from(page_id, tenant_id):
            related_ids.add(link["to_page_id"])
        for link in self._repo.get_links_to(page_id, tenant_id):
            related_ids.add(link["from_page_id"])

        related: List[WikiPageSummary] = []
        for rid in related_ids:
            row = self._repo.get_page(rid, tenant_id)
            if row:
                related.append(self._to_summary(row))
        return related

    @staticmethod
    def _to_summary(row: Dict[str, Any], link_counts: Dict[str, int] = None) -> WikiPageSummary:
        if link_counts is None:
            link_counts = {"outgoing": 0, "incoming": 0}
        return WikiPageSummary(
            id=row["id"],
            slug=row["slug"],
            title=row["title"],
            summary=row.get("summary"),
            category=row.get("category"),
            status=row.get("status", "active"),
            quality_score=row.get("quality_score"),
            view_count=row.get("view_count", 0),
            version=row.get("version", 1),
            tags=row.get("tags"),
            created_at=row.get("created_at"),
            updated_at=row.get("updated_at"),
            source_type=row.get("source_type"),
            source_id=row.get("source_id"),
            outgoing_links=link_counts.get("outgoing", 0),
            incoming_links=link_counts.get("incoming", 0),
        )

    @staticmethod
    def _to_detail(row: Dict[str, Any], related: List[WikiPageSummary] = None) -> WikiPageDetail:
        return WikiPageDetail(
            id=row["id"],
            slug=row["slug"],
            title=row["title"],
            content=row.get("content"),
            summary=row.get("summary"),
            category=row.get("category"),
            status=row.get("status", "active"),
            quality_score=row.get("quality_score"),
            view_count=row.get("view_count", 0),
            version=row.get("version", 1),
            tags=row.get("tags"),
            frontmatter=row.get("frontmatter"),
            source_type=row.get("source_type"),
            source_id=row.get("source_id"),
            created_by=row.get("created_by"),
            last_refreshed_at=row.get("last_refreshed_at"),
            created_at=row.get("created_at"),
            updated_at=row.get("updated_at"),
            related_pages=related or [],
        )
