"""
Hybrid Query Engine — combines wiki knowledge with RAG vector-store
context to produce richer answers.

Used by the RAG chain when wiki_enabled is True.
"""

from typing import Dict, List, Optional

from app.core.config import settings
from app.core.logging import get_logger
from app.repositories.wiki_repo import WikiRepository

logger = get_logger(__name__)


class WikiContextProvider:
    """Provides formatted wiki context snippets for RAG augmentation."""

    def __init__(self):
        self._repo = WikiRepository()

    def get_wiki_context(
        self,
        query: str,
        tenant_id: int,
        max_pages: int = 6,
        max_chars: int = 3500,
        feature: str = "chat",
        user_id: Optional[int] = None,
        expand_graph: bool = True,
    ) -> str:
        """
        Search wiki pages and return formatted context string.

        Returns empty string if wiki is disabled or nothing found.
        """
        if not settings.wiki_enabled:
            return ""

        try:
            pages = self._search_relevant(query, tenant_id, max_pages)
            # Graph-aware 1-hop expansion: pull pages directly linked to top hits
            if expand_graph and pages:
                pages = self._expand_via_graph(pages, tenant_id, max_pages)
            # Phase 5: Log usage (best-effort)
            self._log_usage(query, tenant_id, pages, feature=feature, user_id=user_id)
            if not pages:
                return ""

            parts = []
            budget = max_chars
            for page in pages:
                snippet = self._format_page(page, budget)
                if snippet:
                    parts.append(snippet)
                    budget -= len(snippet)
                    if budget <= 0:
                        break

            if parts:
                return "\n\n## Wiki知识库\n\n" + "\n\n---\n\n".join(parts)
            return ""
        except Exception as e:
            logger.warning(f"Wiki context fetch failed (non-critical): {e}")
            return ""

    def get_wiki_sources(
        self,
        query: str,
        tenant_id: int,
        max_pages: int = 6,
        feature: Optional[str] = None,
        user_id: Optional[int] = None,
        expand_graph: bool = True,
    ) -> List[Dict]:
        """Return source metadata for wiki pages matching the query."""
        if not settings.wiki_enabled:
            return []

        try:
            pages = self._search_relevant(query, tenant_id, max_pages)
            if expand_graph and pages:
                pages = self._expand_via_graph(pages, tenant_id, max_pages)
            # Log if feature is specified (avoids duplicate logs when called from get_wiki_context)
            if feature:
                self._log_usage(query, tenant_id, pages, feature=feature, user_id=user_id)
            return [
                {
                    "source": "wiki",
                    "wiki_page_id": p["id"],
                    "title": p.get("title", ""),
                    "slug": p.get("slug", ""),
                    "category": p.get("category", ""),
                    "score": round(float(p.get("_search_score", 0.9)), 4),
                    "match_type": p.get("_match_type", "keyword"),
                    "via": p.get("_via"),
                }
                for p in pages
            ]
        except Exception as e:
            logger.warning(f"Wiki source fetch failed (non-critical): {e}")
            return []

    @staticmethod
    def _log_usage(
        query: str, tenant_id: int, pages: List[Dict],
        feature: str, user_id: Optional[int] = None,
    ) -> None:
        """Record a wiki usage event. Best-effort; never raises."""
        try:
            from app.repositories.wiki_usage_repo import get_wiki_usage_repo
            ids = [p["id"] for p in pages if p.get("id")]
            top_score = None
            match_type = None
            if pages:
                top_score = float(pages[0].get("_search_score") or 0.0)
                match_type = pages[0].get("_match_type")
            get_wiki_usage_repo().log(
                tenant_id=tenant_id,
                feature=feature,
                query=query,
                page_ids=ids,
                top_score=top_score,
                match_type=match_type,
                user_id=user_id,
            )
        except Exception as e:
            logger.debug(f"Wiki usage log failed (non-critical): {e}")

    # ---- Internal ----

    def _expand_via_graph(
        self,
        seed_pages: List[Dict],
        tenant_id: int,
        max_pages: int,
    ) -> List[Dict]:
        """1-hop expansion via wiki_link edges.

        For each seed page, pull outgoing + incoming links and add up to
        ``max_pages // 2`` neighbours. Neighbours are appended to the seed list
        with a derived ``_search_score`` and ``_via`` annotation, while keeping
        the original seeds at the top. This lets the LLM see related pages
        (e.g. parent/related/see_also) even when they didn't rank in vector
        search by themselves — exactly how knowledge-graph-aware RAG works.
        """
        if not seed_pages:
            return seed_pages

        try:
            seed_ids = {int(p["id"]) for p in seed_pages if p.get("id") is not None}
            neighbour_pool: Dict[int, Dict] = {}

            # Walk edges in both directions
            for sp in seed_pages[:3]:  # only expand from top-3 seeds to keep noise low
                pid = sp["id"]
                seed_score = float(sp.get("_search_score") or 0.5)
                for link in self._repo.get_links_from(pid, tenant_id) or []:
                    nid = link["to_page_id"]
                    if nid in seed_ids or nid in neighbour_pool:
                        continue
                    neighbour_pool[nid] = {
                        "_via": f"link:{sp.get('title','')[:20]}->{link.get('relation_type','related')}",
                        "_seed_score": seed_score,
                        "_relation": link.get("relation_type", "related"),
                    }
                for link in self._repo.get_links_to(pid, tenant_id) or []:
                    nid = link["from_page_id"]
                    if nid in seed_ids or nid in neighbour_pool:
                        continue
                    neighbour_pool[nid] = {
                        "_via": f"link:{link.get('relation_type','related')}->{sp.get('title','')[:20]}",
                        "_seed_score": seed_score,
                        "_relation": link.get("relation_type", "related"),
                    }

            if not neighbour_pool:
                return seed_pages

            # Fetch full rows and add at the bottom (lower score so they rank below seeds)
            extra_slots = max(0, max_pages - len(seed_pages))
            if extra_slots == 0:
                # Make room: keep all seeds but cap output to max_pages and add a few neighbours
                extra_slots = min(3, len(neighbour_pool))

            added: List[Dict] = []
            # Sort neighbours by parent seed score then relation type priority
            relation_priority = {"parent": 0, "see_also": 1, "related": 2}
            ranked = sorted(
                neighbour_pool.items(),
                key=lambda kv: (
                    -kv[1]["_seed_score"],
                    relation_priority.get(kv[1]["_relation"], 9),
                ),
            )
            for nid, meta in ranked[:extra_slots]:
                row = self._repo.get_page(nid, tenant_id)
                if not row:
                    continue
                row["_search_score"] = round(meta["_seed_score"] * 0.6, 4)  # decayed
                row["_match_type"] = "graph"
                row["_via"] = meta["_via"]
                added.append(row)

            if added:
                logger.info(
                    f"Wiki graph expansion: +{len(added)} neighbours from {len(seed_pages)} seeds"
                )

            # Community expansion: also pull 1-2 high-PR pages from the top seed's community
            try:
                community_extras = self._community_peers(seed_pages[0], tenant_id, limit=2)
                for row in community_extras:
                    if row["id"] in seed_ids or any(a["id"] == row["id"] for a in added):
                        continue
                    row["_search_score"] = round(float(seed_pages[0].get("_search_score") or 0.5) * 0.5, 4)
                    row["_match_type"] = "community"
                    row["_via"] = f"community:{row.get('community_id')}"
                    added.append(row)
            except Exception as e:
                logger.debug(f"community peer lookup failed: {e}")

            # Cap total at max_pages
            return (seed_pages + added)[:max_pages]
        except Exception as e:
            logger.warning(f"Wiki graph expansion failed (non-critical): {e}")
            return seed_pages

    def _community_peers(self, seed: Dict, tenant_id: int, limit: int = 2) -> List[Dict]:
        """Return top-PageRank pages in the same Louvain community as *seed*.

        Falls back silently when community columns are empty (pre-analyze).
        """
        from sqlalchemy import text
        session = self._repo.get_session()
        try:
            seed_id = int(seed["id"])
            row = session.execute(text(
                "SELECT community_id FROM bio_ai_wiki_page "
                "WHERE id=:id AND tenant_id=:t AND deleted=0"
            ), {"id": seed_id, "t": tenant_id}).fetchone()
            if not row or row[0] is None:
                return []
            cid = int(row[0])
            peers = session.execute(text(
                """
                SELECT id, title, slug, category, community_id, pagerank
                FROM bio_ai_wiki_page
                WHERE tenant_id=:t AND community_id=:c AND id<>:id
                      AND deleted=0 AND status='active'
                ORDER BY pagerank DESC
                LIMIT :n
                """
            ), {"t": tenant_id, "c": cid, "id": seed_id, "n": limit}).fetchall()
            results: List[Dict] = []
            for p in peers:
                r = self._repo.get_page(p[0], tenant_id)
                if r:
                    r["community_id"] = p[4]
                    r["pagerank"] = float(p[5] or 0.0)
                    results.append(r)
            return results
        finally:
            session.close()

    def _search_relevant(self, query: str, tenant_id: int, max_pages: int) -> List[Dict]:
        """Search wiki pages using hybrid (vector + keyword) search.

        Falls back to keyword-only if the search engine fails.
        """
        try:
            from app.wiki.search import get_wiki_search_engine
            hits = get_wiki_search_engine().search(
                query=query[:500],
                tenant_id=tenant_id,
                top_k=max_pages,
                status="active",
            )
            if not hits:
                return []
            # Pull full page rows for content access
            pages: List[Dict] = []
            for h in hits:
                row = self._repo.get_page(h.page_id, tenant_id)
                if row:
                    row["_search_score"] = h.score
                    row["_match_type"] = h.match_type
                    pages.append(row)
            return pages
        except Exception as e:
            logger.warning(f"Hybrid wiki search failed, falling back to keyword: {e}")
            return self._repo.list_pages(
                tenant_id=tenant_id,
                keyword=query[:200],
                status="active",
                limit=max_pages,
            )

    @staticmethod
    def _format_page(page: Dict, budget: int) -> Optional[str]:
        """Format a wiki page as a context snippet within char budget."""
        title = page.get("title", "")
        content = page.get("content", "")
        summary = page.get("summary", "")

        text = summary or content[:500]
        if len(text) > budget:
            text = text[:budget - 20] + "…"

        return f"**{title}**\n{text}"


# Singleton
_wiki_context_provider: Optional[WikiContextProvider] = None


def get_wiki_context_provider() -> WikiContextProvider:
    global _wiki_context_provider
    if _wiki_context_provider is None:
        _wiki_context_provider = WikiContextProvider()
    return _wiki_context_provider
