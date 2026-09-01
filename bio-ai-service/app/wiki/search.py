"""
Wiki Search — hybrid (vector + keyword) search with score fusion.

Exposes a single entry point used by:
- The /wiki/search REST endpoint
- WikiContextProvider (RAG injection)
"""

from dataclasses import dataclass, field
from typing import Dict, List, Optional

from app.core.logging import get_logger
from app.repositories.wiki_repo import WikiRepository
from app.wiki.vector_store import get_wiki_vector_store

logger = get_logger(__name__)


@dataclass
class WikiSearchHit:
    page_id: int
    title: str
    slug: str
    summary: str
    category: str
    score: float
    match_type: str  # vector | keyword | hybrid
    page: Dict = field(default_factory=dict)  # optional full page payload
    vector_score: float = 0.0  # raw cosine 0..1 for display (0 if not in vector channel)
    keyword_score: float = 0.0  # normalized keyword score 0..1


_STOPWORDS = {
    "的", "了", "和", "是", "在", "有", "也", "就", "都", "而", "及", "与", "或",
    "中", "什么", "怎么", "如何", "请", "问", "下", "上", "里", "内", "对", "把",
    "the", "a", "an", "of", "to", "and", "or", "in", "on", "at", "for", "is", "are",
}


def _tokenize(query: str) -> List[str]:
    """Tokenizer with Chinese (jieba) support and stopword filtering.

    Falls back to whitespace splitting if jieba is unavailable.
    """
    if not query:
        return []
    raw = (query
           .replace("，", " ").replace("。", " ").replace("？", " ").replace("?", " ")
           .replace("！", " ").replace("、", " ").replace("：", " "))
    tokens: List[str] = []
    try:
        import jieba  # type: ignore
        # Use search mode for higher recall on Chinese
        for tok in jieba.cut_for_search(raw):
            t = tok.strip()
            if not t or t in _STOPWORDS:
                continue
            # Drop pure punctuation/whitespace; keep CJK single chars and ascii len>=2
            if len(t) == 1 and not ("\u4e00" <= t <= "\u9fff"):
                continue
            tokens.append(t)
    except Exception:
        tokens = [t.strip() for t in raw.split() if t.strip() and t.strip() not in _STOPWORDS]
    # Deduplicate while preserving order
    seen = set()
    deduped = []
    for t in tokens:
        if t not in seen:
            seen.add(t)
            deduped.append(t)
    return deduped


class WikiSearchEngine:
    """Hybrid search with Reciprocal Rank Fusion (RRF) between vector and keyword."""

    # RRF constant (Cormack et al. 2009)
    RRF_K = 60

    def __init__(self, repo: WikiRepository = None):
        self._repo = repo or WikiRepository()
        self._vs = get_wiki_vector_store()

    def search(
        self,
        query: str,
        tenant_id: int,
        top_k: int = 5,
        category: Optional[str] = None,
        status: Optional[str] = "active",
        min_score: float = 0.0,
    ) -> List[WikiSearchHit]:
        """Run both vector and keyword searches, fuse, return top_k."""
        if not query or not query.strip():
            return []

        # Over-fetch both channels to improve fusion quality
        fetch_n = max(top_k * 4, 20)

        vec_hits = self._vector_search(query, tenant_id, fetch_n, category, status)
        kw_hits = self._keyword_search(query, tenant_id, fetch_n, category, status)

        fused = self._fuse(vec_hits, kw_hits)

        # Apply min_score on the fused score (normalized 0..1 approximately)
        if min_score > 0:
            fused = [h for h in fused if h.score >= min_score]

        return fused[:top_k]

    # ---- Channels ----

    def _vector_search(
        self, query: str, tenant_id: int, top_k: int,
        category: Optional[str], status: Optional[str],
    ) -> List[WikiSearchHit]:
        try:
            raw = self._vs.search(
                query=query,
                tenant_id=tenant_id,
                top_k=top_k,
                category=category,
                status=status,
            )
            return [
                WikiSearchHit(
                    page_id=r["page_id"],
                    title=r["title"],
                    slug=r["slug"],
                    summary=r["summary"],
                    category=r.get("category", ""),
                    score=r["score"],
                    match_type="vector",
                    vector_score=float(r["score"]),
                )
                for r in raw
                if r.get("page_id")
            ]
        except Exception as e:
            logger.warning(f"Vector channel failed (non-critical): {e}")
            return []

    def _keyword_search(
        self, query: str, tenant_id: int, top_k: int,
        category: Optional[str], status: Optional[str],
    ) -> List[WikiSearchHit]:
        tokens = _tokenize(query)
        if not tokens:
            return []

        # Collect candidates by token (OR semantics), then rank by token hits
        seen: Dict[int, Dict] = {}
        token_hits: Dict[int, int] = {}

        try:
            for tok in tokens:
                rows = self._repo.list_pages(
                    tenant_id=tenant_id,
                    category=category,
                    status=status,
                    keyword=tok,
                    limit=top_k,
                )
                for row in rows:
                    pid = row["id"]
                    seen[pid] = row
                    token_hits[pid] = token_hits.get(pid, 0) + 1

            # Also try full query as a phrase
            rows = self._repo.list_pages(
                tenant_id=tenant_id,
                category=category,
                status=status,
                keyword=query[:100],
                limit=top_k,
            )
            for row in rows:
                pid = row["id"]
                seen[pid] = row
                token_hits[pid] = token_hits.get(pid, 0) + 2  # phrase bonus

            # Rank by token hits
            ranked = sorted(seen.values(), key=lambda r: -token_hits[r["id"]])

            hits = []
            max_hits = max(token_hits.values()) if token_hits else 1
            for row in ranked[:top_k]:
                # Normalize score to approx 0..1 based on relative token hits
                norm = token_hits[row["id"]] / (max_hits + 0.0001)
                hits.append(WikiSearchHit(
                    page_id=row["id"],
                    title=row.get("title", ""),
                    slug=row.get("slug", ""),
                    summary=row.get("summary", ""),
                    category=row.get("category", "") or "",
                    score=float(norm),
                    match_type="keyword",
                    keyword_score=float(norm),
                ))
            return hits
        except Exception as e:
            logger.warning(f"Keyword channel failed (non-critical): {e}")
            return []

    # ---- Fusion ----

    def _fuse(
        self,
        vec_hits: List[WikiSearchHit],
        kw_hits: List[WikiSearchHit],
    ) -> List[WikiSearchHit]:
        """Reciprocal Rank Fusion. Produces a merged list ordered by fused score."""
        vec_rank = {h.page_id: i for i, h in enumerate(vec_hits)}
        kw_rank = {h.page_id: i for i, h in enumerate(kw_hits)}

        all_ids = set(vec_rank) | set(kw_rank)
        fused_scores: Dict[int, float] = {}
        example: Dict[int, WikiSearchHit] = {}

        for pid in all_ids:
            score = 0.0
            channels = []
            if pid in vec_rank:
                score += 1.0 / (self.RRF_K + vec_rank[pid] + 1)
                channels.append("vector")
                example[pid] = vec_hits[vec_rank[pid]]
            if pid in kw_rank:
                score += 1.0 / (self.RRF_K + kw_rank[pid] + 1)
                channels.append("keyword")
                example.setdefault(pid, kw_hits[kw_rank[pid]])
            fused_scores[pid] = score

        # Build hits list
        ordered_ids = sorted(all_ids, key=lambda p: fused_scores[p], reverse=True)
        # Capture per-channel scores for display
        vec_score_by_id = {h.page_id: h.vector_score for h in vec_hits}
        kw_score_by_id = {h.page_id: h.keyword_score for h in kw_hits}
        hits = []
        for pid in ordered_ids:
            base = example[pid]
            match_type = "hybrid" if pid in vec_rank and pid in kw_rank else base.match_type
            vscore = vec_score_by_id.get(pid, 0.0)
            kscore = kw_score_by_id.get(pid, 0.0)
            # Display score: prefer the stronger channel signal (cosine 0..1 or normalised keyword 0..1)
            display_score = max(vscore, kscore)
            hits.append(WikiSearchHit(
                page_id=base.page_id,
                title=base.title,
                slug=base.slug,
                summary=base.summary,
                category=base.category,
                score=round(display_score, 4),
                match_type=match_type,
                vector_score=round(vscore, 4),
                keyword_score=round(kscore, 4),
            ))
        return hits


# ---- Singleton ----

_wiki_search_engine: Optional[WikiSearchEngine] = None


def get_wiki_search_engine() -> WikiSearchEngine:
    global _wiki_search_engine
    if _wiki_search_engine is None:
        _wiki_search_engine = WikiSearchEngine()
    return _wiki_search_engine
