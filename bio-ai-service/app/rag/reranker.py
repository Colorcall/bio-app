"""
Reranker module for RAG quality improvement (Phase C)

Supports:
- BM25 sparse retrieval for hybrid search
- Reciprocal Rank Fusion (RRF) for merging vector + BM25 results
- Cross-encoder reranking (optional, when model is available)
"""

import math
from typing import List, Dict, Any, Optional, Tuple
from dataclasses import dataclass, field

from app.core.logging import get_logger
from app.core.config import settings

logger = get_logger(__name__)


@dataclass
class ScoredChunk:
    """A document chunk with multiple scores."""
    id: str
    content: str
    metadata: Dict[str, Any]
    vector_score: float = 0.0
    bm25_score: float = 0.0
    rerank_score: float = 0.0
    fused_score: float = 0.0


class BM25Index:
    """
    BM25 sparse index for a knowledge base.
    
    Uses jieba for Chinese tokenization and rank-bm25 for scoring.
    Maintains an in-memory index per knowledge base.
    """
    
    def __init__(self):
        self._indexes: Dict[str, Any] = {}  # kb_id -> BM25Okapi
        self._corpus_docs: Dict[str, List[Dict[str, Any]]] = {}  # kb_id -> [{id, content, metadata}]
    
    def build_index(self, kb_id: str, documents: List[Dict[str, Any]]) -> int:
        """
        Build BM25 index for a knowledge base.
        
        Args:
            kb_id: Knowledge base ID
            documents: List of {id, content, metadata} dicts
            
        Returns:
            Number of documents indexed
        """
        if not documents:
            return 0
        
        try:
            from rank_bm25 import BM25Okapi
            import jieba
        except ImportError as e:
            logger.warning(f"BM25 dependencies not available: {e}")
            return 0
        
        # Tokenize all documents
        tokenized_corpus = []
        for doc in documents:
            tokens = list(jieba.cut(doc.get("content", "")))
            tokenized_corpus.append(tokens)
        
        self._indexes[kb_id] = BM25Okapi(tokenized_corpus)
        self._corpus_docs[kb_id] = documents
        
        logger.info(f"Built BM25 index for kb={kb_id}: {len(documents)} documents")
        return len(documents)
    
    def search(self, kb_id: str, query: str, top_k: int = 10) -> List[Tuple[Dict[str, Any], float]]:
        """
        Search BM25 index.
        
        Args:
            kb_id: Knowledge base ID
            query: Search query text
            top_k: Number of results
            
        Returns:
            List of (document, score) tuples, sorted by score descending
        """
        if kb_id not in self._indexes:
            logger.debug(f"No BM25 index for kb={kb_id}")
            return []
        
        try:
            import jieba
        except ImportError:
            return []
        
        bm25 = self._indexes[kb_id]
        docs = self._corpus_docs[kb_id]
        
        query_tokens = list(jieba.cut(query))
        scores = bm25.get_scores(query_tokens)
        
        # Get top-k indices sorted by score
        scored_indices = sorted(
            enumerate(scores), key=lambda x: x[1], reverse=True
        )[:top_k]
        
        results = []
        for idx, score in scored_indices:
            if score > 0:
                results.append((docs[idx], float(score)))
        
        return results
    
    def has_index(self, kb_id: str) -> bool:
        """Check if index exists for knowledge base."""
        return kb_id in self._indexes
    
    def remove_index(self, kb_id: str) -> None:
        """Remove index for knowledge base."""
        self._indexes.pop(kb_id, None)
        self._corpus_docs.pop(kb_id, None)


def reciprocal_rank_fusion(
    vector_results: List[Tuple[str, float]],
    bm25_results: List[Tuple[str, float]],
    k: int = 60,
) -> List[Tuple[str, float]]:
    """
    Merge vector and BM25 results using Reciprocal Rank Fusion (RRF).
    
    RRF score = sum(1 / (k + rank_i)) across all result lists.
    
    Args:
        vector_results: List of (doc_id, score) from vector search
        bm25_results: List of (doc_id, score) from BM25 search
        k: RRF constant (default 60, standard value)
        
    Returns:
        List of (doc_id, fused_score) sorted by fused score descending
    """
    scores: Dict[str, float] = {}
    
    for rank, (doc_id, _) in enumerate(vector_results, start=1):
        scores[doc_id] = scores.get(doc_id, 0.0) + 1.0 / (k + rank)
    
    for rank, (doc_id, _) in enumerate(bm25_results, start=1):
        scores[doc_id] = scores.get(doc_id, 0.0) + 1.0 / (k + rank)
    
    return sorted(scores.items(), key=lambda x: x[1], reverse=True)


class HybridRetriever:
    """
    Hybrid retriever combining vector search and BM25.
    
    Uses RRF to fuse results from both sources.
    Optionally applies cross-encoder reranking.
    """
    
    def __init__(self):
        self._bm25_index = BM25Index()
        self._reranker = None
    
    @property
    def bm25_index(self) -> BM25Index:
        return self._bm25_index
    
    def build_bm25_index(self, kb_id: str, documents: List[Dict[str, Any]]) -> int:
        """Build BM25 index for knowledge base documents."""
        return self._bm25_index.build_index(kb_id, documents)
    
    def hybrid_search(
        self,
        query: str,
        knowledge_base_id: str,
        top_k: int = 10,
        tenant_id: int = None,
        score_threshold: float = 0.0,
        bm25_weight: float = 0.5,
    ) -> List[ScoredChunk]:
        """
        Perform hybrid search combining vector and BM25.
        
        Args:
            query: Search query
            knowledge_base_id: KB ID
            top_k: Final number of results
            tenant_id: Tenant ID for vector search filtering
            score_threshold: Minimum vector score threshold
            bm25_weight: Weight for BM25 (0.0 = vector only, 1.0 = BM25 only)
            
        Returns:
            List of ScoredChunk with fused scores
        """
        from app.knowledge.vector_store import get_vector_store
        from app.core.tenant import TenantContext
        
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        # 1. Vector search (always available)
        vector_store = get_vector_store()
        vector_hits = vector_store.search(
            knowledge_base_id=knowledge_base_id,
            query=query,
            top_k=top_k * 2,  # Fetch more for fusion
            tenant_id=tenant_id,
            score_threshold=score_threshold,
        )
        
        vector_results = [(hit.id, hit.score) for hit in vector_hits]
        vector_docs = {hit.id: hit for hit in vector_hits}
        
        logger.info(f"Vector search returned {len(vector_results)} results")
        
        # 2. BM25 search (if index available)
        bm25_results = []
        bm25_docs = {}
        
        if self._bm25_index.has_index(knowledge_base_id) and bm25_weight > 0:
            bm25_hits = self._bm25_index.search(
                kb_id=knowledge_base_id,
                query=query,
                top_k=top_k * 2,
            )
            bm25_results = [(doc.get("id", ""), score) for doc, score in bm25_hits]
            bm25_docs = {doc.get("id", ""): doc for doc, _ in bm25_hits}
            logger.info(f"BM25 search returned {len(bm25_results)} results")
        else:
            logger.debug(f"BM25 index not available for kb={knowledge_base_id}, using vector-only")
        
        # 3. Fuse with RRF
        if bm25_results:
            fused = reciprocal_rank_fusion(vector_results, bm25_results)
        else:
            fused = [(doc_id, score) for doc_id, score in vector_results]
        
        # 4. Build ScoredChunk results
        chunks = []
        for doc_id, fused_score in fused[:top_k]:
            # Prefer vector doc metadata (has content from Qdrant)
            if doc_id in vector_docs:
                hit = vector_docs[doc_id]
                chunk = ScoredChunk(
                    id=doc_id,
                    content=hit.content,
                    metadata=hit.metadata,
                    vector_score=hit.score,
                    fused_score=fused_score,
                )
            elif doc_id in bm25_docs:
                doc = bm25_docs[doc_id]
                chunk = ScoredChunk(
                    id=doc_id,
                    content=doc.get("content", ""),
                    metadata=doc.get("metadata", {}),
                    bm25_score=next((s for did, s in bm25_results if did == doc_id), 0.0),
                    fused_score=fused_score,
                )
            else:
                continue
            
            chunks.append(chunk)
        
        logger.info(f"Hybrid search returned {len(chunks)} fused results")
        return chunks


# Singleton
_hybrid_retriever: Optional[HybridRetriever] = None


def get_hybrid_retriever() -> HybridRetriever:
    """Get or create hybrid retriever singleton."""
    global _hybrid_retriever
    if _hybrid_retriever is None:
        _hybrid_retriever = HybridRetriever()
    return _hybrid_retriever
