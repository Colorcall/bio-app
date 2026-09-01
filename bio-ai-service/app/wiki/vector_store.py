"""
Wiki Vector Store — Qdrant-backed semantic index for wiki pages.

Uses a dedicated collection `bio_ai_wiki` that is shared across all
tenants; tenant isolation is enforced via payload filter.
"""

import uuid
from typing import List, Optional, Dict, Any

from app.core.config import settings
from app.core.logging import get_logger
from app.knowledge.embedder import get_embedder

logger = get_logger(__name__)

WIKI_COLLECTION = "bio_ai_wiki"


class WikiVectorStore:
    """Dedicated Qdrant collection for wiki page embeddings.

    Document-level embedding (one vector per page). The embedding input is
    `title + summary + content[:800]` to keep it tight and relevant.
    """

    def __init__(self, collection_name: str = WIKI_COLLECTION):
        self.collection_name = collection_name
        self._client = None
        self._embedder = None
        self._ensured = False

    # ---- Lazy getters ----

    @property
    def client(self):
        if self._client is None:
            try:
                from qdrant_client import QdrantClient
                self._client = QdrantClient(
                    host=settings.qdrant_host,
                    port=settings.qdrant_port,
                )
                logger.info(
                    f"WikiVectorStore: connected to Qdrant "
                    f"{settings.qdrant_host}:{settings.qdrant_port}"
                )
            except ImportError as e:
                raise ImportError("qdrant-client not installed") from e
        return self._client

    @property
    def embedder(self):
        if self._embedder is None:
            self._embedder = get_embedder()
        return self._embedder

    # ---- Collection management ----

    def ensure_collection(self) -> bool:
        """Create the wiki collection if missing. Idempotent."""
        if self._ensured:
            return True
        try:
            from qdrant_client.models import VectorParams, Distance

            existing = {c.name for c in self.client.get_collections().collections}
            if self.collection_name not in existing:
                self.client.create_collection(
                    collection_name=self.collection_name,
                    vectors_config=VectorParams(
                        size=self.embedder.dimension,
                        distance=Distance.COSINE,
                    ),
                )
                logger.info(f"Created wiki collection: {self.collection_name}")
            self._ensured = True
            return True
        except Exception as e:
            logger.error(f"Failed to ensure wiki collection: {e}")
            return False

    # ---- Embedding text assembly ----

    @staticmethod
    def _build_embed_text(page: Dict[str, Any]) -> str:
        """Assemble the canonical text used for embedding a wiki page."""
        title = (page.get("title") or "").strip()
        summary = (page.get("summary") or "").strip()
        content = (page.get("content") or "").strip()
        tags = page.get("tags") or []
        if isinstance(tags, str):
            tags_text = tags
        else:
            tags_text = " ".join(tags) if tags else ""

        parts = [title]
        if tags_text:
            parts.append(f"标签: {tags_text}")
        if summary:
            parts.append(summary)
        if content:
            parts.append(content[:800])
        return "\n".join(p for p in parts if p)

    # ---- Upsert ----

    def upsert_page(self, page: Dict[str, Any], tenant_id: int) -> bool:
        """Embed and upsert a single wiki page. Idempotent per page_id."""
        if not self.ensure_collection():
            return False
        try:
            from qdrant_client.models import PointStruct

            text = self._build_embed_text(page)
            if not text:
                logger.warning(f"WikiVectorStore: empty text for page {page.get('id')}")
                return False

            vector = self.embedder.embed_text(text)
            point_id = self._point_id(tenant_id, page["id"])

            payload = {
                "tenant_id": tenant_id,
                "page_id": page["id"],
                "slug": page.get("slug", ""),
                "title": page.get("title", ""),
                "summary": page.get("summary", ""),
                "category": page.get("category") or "",
                "status": page.get("status") or "active",
            }

            self.client.upsert(
                collection_name=self.collection_name,
                points=[PointStruct(id=point_id, vector=vector, payload=payload)],
            )
            logger.debug(
                f"WikiVectorStore: upserted page_id={page['id']} tenant={tenant_id}"
            )
            return True
        except Exception as e:
            logger.error(f"WikiVectorStore upsert failed for page {page.get('id')}: {e}")
            return False

    def delete_page(self, page_id: int, tenant_id: int) -> bool:
        try:
            self.client.delete(
                collection_name=self.collection_name,
                points_selector=[self._point_id(tenant_id, page_id)],
            )
            return True
        except Exception as e:
            logger.warning(f"WikiVectorStore delete failed: {e}")
            return False

    # ---- Search ----

    def search(
        self,
        query: str,
        tenant_id: int,
        top_k: int = 5,
        category: Optional[str] = None,
        min_score: float = 0.0,
        status: Optional[str] = "active",
    ) -> List[Dict[str, Any]]:
        """Semantic search. Returns list of {page_id, title, slug, summary, category, score}."""
        if not self.ensure_collection():
            return []
        if not query or not query.strip():
            return []

        try:
            from qdrant_client.models import Filter, FieldCondition, MatchValue

            query_vector = self.embedder.embed_text(query)

            must_conditions = [
                FieldCondition(key="tenant_id", match=MatchValue(value=tenant_id)),
            ]
            if status:
                must_conditions.append(
                    FieldCondition(key="status", match=MatchValue(value=status))
                )
            if category:
                must_conditions.append(
                    FieldCondition(key="category", match=MatchValue(value=category))
                )

            query_filter = Filter(must=must_conditions)

            kwargs = {
                "collection_name": self.collection_name,
                "query": query_vector,
                "limit": top_k,
                "with_payload": True,
                "query_filter": query_filter,
            }
            if min_score and min_score > 0:
                kwargs["score_threshold"] = min_score

            response = self.client.query_points(**kwargs)
            points = response.points if response else []

            results = []
            for p in points:
                payload = p.payload or {}
                results.append({
                    "page_id": payload.get("page_id"),
                    "title": payload.get("title", ""),
                    "slug": payload.get("slug", ""),
                    "summary": payload.get("summary", ""),
                    "category": payload.get("category", ""),
                    "score": float(p.score),
                })
            logger.info(
                f"WikiVectorStore search: query='{query[:40]}...' tenant={tenant_id} "
                f"results={len(results)}"
            )
            return results
        except Exception as e:
            logger.warning(f"WikiVectorStore search failed: {e}")
            return []

    # ---- Helpers ----

    @staticmethod
    def _point_id(tenant_id: int, page_id: int) -> str:
        """Stable deterministic UUID so upsert is idempotent per (tenant, page)."""
        return str(uuid.uuid5(uuid.NAMESPACE_OID, f"wiki:{tenant_id}:{page_id}"))


# ---- Singleton ----

_wiki_vector_store: Optional[WikiVectorStore] = None


def get_wiki_vector_store() -> WikiVectorStore:
    global _wiki_vector_store
    if _wiki_vector_store is None:
        _wiki_vector_store = WikiVectorStore()
    return _wiki_vector_store
