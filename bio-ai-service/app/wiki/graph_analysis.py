"""
Wiki Graph Analysis — community detection, centrality, god nodes, surprising
connections, and suggested questions.

Runs over the bipartite (pages ↔ concepts) + (pages ↔ pages) graph populated
by ``graph_builder.py``. Uses NetworkX ≥ 3.0 (Louvain modularity optimisation)
so no extra native deps are required.
"""

from __future__ import annotations

import json
from dataclasses import dataclass
from typing import Dict, List, Optional, Tuple

from sqlalchemy import text

from app.core.logging import get_logger
from app.repositories.base_repo import BaseRepository
from app.repositories.wiki_repo import WikiRepository
from app.models.db import BioAiWikiPage, BioAiWikiConcept

logger = get_logger(__name__)


# ---------------- Node + edge types ----------------


@dataclass
class GraphNode:
    id: str           # "p:<page_id>" or "c:<concept_id>"
    label: str
    type: str         # page | concept
    category: str = ""
    community: Optional[int] = None
    pagerank: float = 0.0
    degree: int = 0


@dataclass
class GraphEdge:
    source: str
    target: str
    relation: str
    weight: float = 1.0
    confidence: str = "EXTRACTED"  # EXTRACTED | INFERRED | AMBIGUOUS


# ---------------- Repo helpers ----------------


class WikiAnalysisRepo(BaseRepository):

    def apply_page_metrics(
        self, tenant_id: int, metrics: Dict[int, Dict[str, float | int]]
    ) -> int:
        session = self.get_session()
        try:
            for pid, m in metrics.items():
                session.query(BioAiWikiPage).filter(
                    BioAiWikiPage.tenant_id == tenant_id,
                    BioAiWikiPage.id == pid,
                ).update({
                    "community_id": m.get("community"),
                    "pagerank": m.get("pagerank"),
                    "degree": m.get("degree"),
                })
            session.commit()
            return len(metrics)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()

    def apply_concept_metrics(
        self, tenant_id: int, metrics: Dict[int, Dict[str, float | int]]
    ) -> int:
        session = self.get_session()
        try:
            for cid, m in metrics.items():
                session.query(BioAiWikiConcept).filter(
                    BioAiWikiConcept.tenant_id == tenant_id,
                    BioAiWikiConcept.id == cid,
                ).update({
                    "community_id": m.get("community"),
                    "pagerank": m.get("pagerank"),
                    "degree": m.get("degree"),
                })
            session.commit()
            return len(metrics)
        except Exception:
            session.rollback()
            raise
        finally:
            session.close()


# ---------------- Analyzer ----------------


class WikiGraphAnalyzer:
    """Builds a NetworkX graph from DB, runs community + centrality, persists back."""

    def __init__(self):
        self._repo = WikiRepository()
        self._arepo = WikiAnalysisRepo()

    # -- Public --

    def analyze(self, tenant_id: int) -> Dict:
        """Full pipeline: build graph → Louvain → PageRank → persist → return stats."""
        import networkx as nx

        G, pages, concepts = self._build_graph(tenant_id)
        if G.number_of_nodes() == 0:
            return {"nodes": 0, "edges": 0, "communities": 0}

        # Degree
        degrees = dict(G.degree())

        # Community detection (Louvain - modularity, deterministic with seed)
        communities: Dict[str, int] = {}
        num_communities = 0
        try:
            comms = nx.community.louvain_communities(
                G,
                weight="weight",
                seed=42,
                resolution=1.0,
            )
            for i, cset in enumerate(comms):
                for nid in cset:
                    communities[nid] = i
            num_communities = len(comms)
        except Exception as e:
            logger.warning(f"Louvain failed, falling back to connected_components: {e}")
            for i, cset in enumerate(nx.connected_components(G)):
                for nid in cset:
                    communities[nid] = i
            num_communities = len({c for c in communities.values()})

        # PageRank
        try:
            pr = nx.pagerank(G, weight="weight", max_iter=100, alpha=0.85)
        except Exception as e:
            logger.warning(f"PageRank failed: {e}")
            pr = {n: 0.0 for n in G.nodes()}

        # Persist back
        page_metrics: Dict[int, Dict] = {}
        concept_metrics: Dict[int, Dict] = {}
        for n in G.nodes():
            m = {
                "community": communities.get(n),
                "pagerank": float(pr.get(n, 0.0)),
                "degree": int(degrees.get(n, 0)),
            }
            if n.startswith("p:"):
                page_metrics[int(n[2:])] = m
            elif n.startswith("c:"):
                concept_metrics[int(n[2:])] = m

        if page_metrics:
            self._arepo.apply_page_metrics(tenant_id, page_metrics)
        if concept_metrics:
            self._arepo.apply_concept_metrics(tenant_id, concept_metrics)

        # Stats
        god_nodes = self._compute_god_nodes(G, degrees, pr, pages, concepts, top_n=6)
        surprising = self._compute_surprising(G, communities, pr, pages, concepts, top_n=6)
        suggested_qs = self._suggest_questions(god_nodes, surprising)

        return {
            "nodes": G.number_of_nodes(),
            "edges": G.number_of_edges(),
            "communities": num_communities,
            "pages": len(pages),
            "concepts": len(concepts),
            "god_nodes": god_nodes,
            "surprising_connections": surprising,
            "suggested_questions": suggested_qs,
        }

    def get_graph_data(self, tenant_id: int) -> Dict:
        """Return nodes/edges JSON suitable for vis.js rendering."""
        import networkx as nx  # noqa: F401  (ensure installed)

        G, pages, concepts = self._build_graph(tenant_id)

        page_meta = {p["id"]: p for p in pages}
        concept_meta = {c["id"]: c for c in concepts}

        nodes: List[Dict] = []
        for n in G.nodes():
            kind = "page" if n.startswith("p:") else "concept"
            if kind == "page":
                meta = page_meta.get(int(n[2:]), {})
                nodes.append({
                    "id": n,
                    "label": (meta.get("title") or "")[:40],
                    "type": "page",
                    "category": meta.get("category") or "",
                    "community": meta.get("community_id"),
                    "pagerank": float(meta.get("pagerank") or 0.0),
                    "degree": int(meta.get("degree") or 0),
                    "slug": meta.get("slug"),
                    "page_id": int(n[2:]),
                })
            else:
                meta = concept_meta.get(int(n[2:]), {})
                nodes.append({
                    "id": n,
                    "label": (meta.get("name") or "")[:40],
                    "type": "concept",
                    "concept_type": meta.get("concept_type") or "concept",
                    "community": meta.get("community_id"),
                    "pagerank": float(meta.get("pagerank") or 0.0),
                    "degree": int(meta.get("degree") or 0),
                    "concept_id": int(n[2:]),
                })

        edges: List[Dict] = []
        for u, v, d in G.edges(data=True):
            edges.append({
                "source": u,
                "target": v,
                "relation": d.get("relation", "related"),
                "weight": float(d.get("weight", 1.0)),
                "confidence": d.get("confidence", "EXTRACTED"),
            })

        return {"nodes": nodes, "edges": edges}

    # -- Internal --

    def _build_graph(self, tenant_id: int):
        import networkx as nx

        G = nx.Graph()

        # Pull all pages + concepts + edges via raw SQL (fastest)
        session = self._repo.get_session()
        try:
            pages = [
                dict(r._mapping) for r in session.execute(text(
                    """
                    SELECT id, title, slug, category, community_id, pagerank, degree
                    FROM bio_ai_wiki_page
                    WHERE tenant_id = :t AND deleted = 0 AND status = 'active'
                    """
                ), {"t": tenant_id}).fetchall()
            ]
            concepts = [
                dict(r._mapping) for r in session.execute(text(
                    """
                    SELECT id, name, concept_type, community_id, pagerank, degree
                    FROM bio_ai_wiki_concept
                    WHERE tenant_id = :t AND deleted = 0
                    """
                ), {"t": tenant_id}).fetchall()
            ]
            page_links = session.execute(text(
                """
                SELECT from_page_id, to_page_id, relation_type, confidence,
                       COALESCE(confidence_label, 'EXTRACTED') AS clabel
                FROM bio_ai_wiki_link
                WHERE tenant_id = :t AND deleted = 0
                """
            ), {"t": tenant_id}).fetchall()
            concept_links = session.execute(text(
                """
                SELECT page_id, concept_id, relation, confidence, weight
                FROM bio_ai_wiki_concept_link
                WHERE tenant_id = :t AND deleted = 0
                """
            ), {"t": tenant_id}).fetchall()
        finally:
            session.close()

        for p in pages:
            G.add_node(f"p:{p['id']}", kind="page", label=p.get("title") or "")
        for c in concepts:
            G.add_node(f"c:{c['id']}", kind="concept", label=c.get("name") or "")

        for row in page_links:
            u, v = f"p:{row.from_page_id}", f"p:{row.to_page_id}"
            if G.has_node(u) and G.has_node(v):
                w = float(row.confidence or 0.7)
                G.add_edge(u, v, relation=row.relation_type or "related",
                           weight=w, confidence=row.clabel)

        for row in concept_links:
            u, v = f"p:{row.page_id}", f"c:{row.concept_id}"
            if G.has_node(u) and G.has_node(v):
                w = float(row.weight or 1.0)
                G.add_edge(u, v, relation=row.relation or "mentions",
                           weight=w, confidence=row.confidence or "EXTRACTED")

        return G, pages, concepts

    @staticmethod
    def _compute_god_nodes(
        G, degrees: Dict, pr: Dict, pages: List[Dict], concepts: List[Dict], top_n: int = 6
    ) -> List[Dict]:
        page_title = {f"p:{p['id']}": p.get("title") for p in pages}
        concept_name = {f"c:{c['id']}": c.get("name") for c in concepts}
        scored = []
        for n in G.nodes():
            score = 0.6 * pr.get(n, 0.0) + 0.4 * (degrees.get(n, 0) / max(1, G.number_of_nodes()))
            scored.append((n, score))
        scored.sort(key=lambda kv: kv[1], reverse=True)
        out = []
        for n, s in scored[:top_n]:
            out.append({
                "id": n,
                "label": page_title.get(n) or concept_name.get(n) or n,
                "type": "page" if n.startswith("p:") else "concept",
                "degree": int(degrees.get(n, 0)),
                "pagerank": round(pr.get(n, 0.0), 5),
                "score": round(s, 5),
            })
        return out

    @staticmethod
    def _compute_surprising(
        G, communities: Dict[str, int], pr: Dict,
        pages: List[Dict], concepts: List[Dict], top_n: int = 6,
    ) -> List[Dict]:
        """Cross-community edges — connect otherwise-separate clusters."""
        page_title = {f"p:{p['id']}": p.get("title") for p in pages}
        concept_name = {f"c:{c['id']}": c.get("name") for c in concepts}

        candidates = []
        for u, v, d in G.edges(data=True):
            cu = communities.get(u)
            cv = communities.get(v)
            if cu is None or cv is None or cu == cv:
                continue
            bridge_score = (pr.get(u, 0.0) + pr.get(v, 0.0)) * float(d.get("weight", 1.0))
            candidates.append((bridge_score, u, v, d))
        candidates.sort(key=lambda x: x[0], reverse=True)

        out = []
        for score, u, v, d in candidates[:top_n]:
            out.append({
                "source": u,
                "source_label": page_title.get(u) or concept_name.get(u) or u,
                "target": v,
                "target_label": page_title.get(v) or concept_name.get(v) or v,
                "relation": d.get("relation", "related"),
                "confidence": d.get("confidence", "EXTRACTED"),
                "score": round(score, 5),
                "why": f"Connects cluster {communities.get(u)} → {communities.get(v)}",
            })
        return out

    @staticmethod
    def _suggest_questions(god_nodes: List[Dict], surprising: List[Dict]) -> List[str]:
        out: List[str] = []
        if god_nodes:
            top = god_nodes[0]["label"]
            out.append(f"围绕「{top}」有哪些关键联系？")
        for s in surprising[:3]:
            out.append(f"「{s['source_label']}」与「{s['target_label']}」之间是什么关系？")
        if len(god_nodes) >= 2:
            a, b = god_nodes[0]["label"], god_nodes[1]["label"]
            out.append(f"比较「{a}」和「{b}」的异同？")
        out.append("按社区列出知识图谱中的主要主题？")
        # Dedup
        seen = set()
        final = []
        for q in out:
            if q not in seen:
                seen.add(q)
                final.append(q)
        return final[:5]


# ---------------- Singleton ----------------


_analyzer: Optional[WikiGraphAnalyzer] = None


def get_wiki_graph_analyzer() -> WikiGraphAnalyzer:
    global _analyzer
    if _analyzer is None:
        _analyzer = WikiGraphAnalyzer()
    return _analyzer
