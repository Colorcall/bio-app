"""
Phase C: RAG Quality Upgrade Tests

Tests hybrid search (BM25 + Vector with RRF), reranker module,
and retriever hybrid mode.
"""

import pytest
from unittest.mock import MagicMock, patch

from app.rag.reranker import (
    BM25Index,
    ScoredChunk,
    HybridRetriever,
    reciprocal_rank_fusion,
    get_hybrid_retriever,
)
from app.rag.retriever import RAGRetriever, RetrievedContext


class TestReciprocalRankFusion:
    """Test RRF fusion algorithm."""

    def test_rrf_empty_inputs(self):
        result = reciprocal_rank_fusion([], [])
        assert result == []

    def test_rrf_vector_only(self):
        vector = [("doc1", 0.9), ("doc2", 0.8), ("doc3", 0.7)]
        result = reciprocal_rank_fusion(vector, [])
        assert len(result) == 3
        assert result[0][0] == "doc1"  # Highest rank should be first

    def test_rrf_bm25_only(self):
        bm25 = [("doc1", 5.0), ("doc2", 3.0)]
        result = reciprocal_rank_fusion([], bm25)
        assert len(result) == 2
        assert result[0][0] == "doc1"

    def test_rrf_fusion_boosts_overlap(self):
        """Documents appearing in both lists should get higher fused scores."""
        vector = [("doc1", 0.9), ("doc2", 0.8), ("doc3", 0.7)]
        bm25 = [("doc2", 5.0), ("doc4", 3.0), ("doc1", 2.0)]

        result = reciprocal_rank_fusion(vector, bm25)
        scores = {doc_id: score for doc_id, score in result}

        # doc1 and doc2 appear in both lists, should have higher scores
        assert scores["doc1"] > scores["doc3"]  # doc3 only in vector
        assert scores["doc2"] > scores["doc4"]  # doc4 only in bm25

    def test_rrf_preserves_all_documents(self):
        """All unique documents from both lists should appear."""
        vector = [("a", 1.0), ("b", 0.5)]
        bm25 = [("c", 3.0), ("b", 2.0)]

        result = reciprocal_rank_fusion(vector, bm25)
        doc_ids = {doc_id for doc_id, _ in result}
        assert doc_ids == {"a", "b", "c"}

    def test_rrf_custom_k(self):
        """Different k values should produce different scores but same ranking."""
        vector = [("doc1", 0.9)]
        bm25 = [("doc1", 5.0)]

        result_k60 = reciprocal_rank_fusion(vector, bm25, k=60)
        result_k10 = reciprocal_rank_fusion(vector, bm25, k=10)

        # Score should be higher with smaller k
        assert result_k10[0][1] > result_k60[0][1]


class TestBM25Index:
    """Test BM25 index operations."""

    def test_build_empty_index(self):
        idx = BM25Index()
        count = idx.build_index("kb1", [])
        assert count == 0
        assert not idx.has_index("kb1")

    def test_build_and_search(self):
        idx = BM25Index()
        docs = [
            {"id": "1", "content": "植物物种多样性研究报告", "metadata": {}},
            {"id": "2", "content": "动物保护区管理方案", "metadata": {}},
            {"id": "3", "content": "生物多样性指数分析方法", "metadata": {}},
        ]
        count = idx.build_index("kb1", docs)
        assert count == 3
        assert idx.has_index("kb1")

        # Search for plant-related content
        results = idx.search("kb1", "植物多样性", top_k=2)
        assert len(results) > 0
        # First result should be the plant document
        first_doc, first_score = results[0]
        assert first_score > 0

    def test_search_nonexistent_index(self):
        idx = BM25Index()
        results = idx.search("nonexistent", "test query")
        assert results == []

    def test_remove_index(self):
        idx = BM25Index()
        docs = [{"id": "1", "content": "test", "metadata": {}}]
        idx.build_index("kb1", docs)
        assert idx.has_index("kb1")

        idx.remove_index("kb1")
        assert not idx.has_index("kb1")

    def test_multiple_indexes(self):
        idx = BM25Index()
        docs1 = [{"id": "1", "content": "植物", "metadata": {}}]
        docs2 = [{"id": "2", "content": "动物", "metadata": {}}]

        idx.build_index("kb1", docs1)
        idx.build_index("kb2", docs2)

        assert idx.has_index("kb1")
        assert idx.has_index("kb2")

        idx.remove_index("kb1")
        assert not idx.has_index("kb1")
        assert idx.has_index("kb2")


class TestScoredChunk:
    """Test ScoredChunk dataclass."""

    def test_default_scores(self):
        chunk = ScoredChunk(id="1", content="test", metadata={})
        assert chunk.vector_score == 0.0
        assert chunk.bm25_score == 0.0
        assert chunk.rerank_score == 0.0
        assert chunk.fused_score == 0.0

    def test_with_scores(self):
        chunk = ScoredChunk(
            id="1",
            content="test",
            metadata={"filename": "doc.pdf"},
            vector_score=0.85,
            bm25_score=3.2,
            fused_score=0.032,
        )
        assert chunk.vector_score == 0.85
        assert chunk.bm25_score == 3.2
        assert chunk.fused_score == 0.032


class TestRetrievedContext:
    """Test RetrievedContext with retrieval_method field."""

    def test_default_method(self):
        ctx = RetrievedContext(
            content="test", source="doc.pdf", score=0.9, metadata={}
        )
        assert ctx.retrieval_method == "vector"

    def test_hybrid_method(self):
        ctx = RetrievedContext(
            content="test",
            source="doc.pdf",
            score=0.5,
            metadata={},
            retrieval_method="hybrid",
        )
        assert ctx.retrieval_method == "hybrid"


class TestRAGRetrieverHybridFlag:
    """Test RAGRetriever hybrid search configuration."""

    def test_hybrid_flag_default_false(self):
        """Hybrid search should be off by default."""
        from app.core.config import Settings
        s = Settings()
        assert s.search_hybrid is False

    def test_config_has_hybrid_flag(self):
        from app.core.config import Settings
        s = Settings()
        assert hasattr(s, "search_hybrid")


class TestHybridRetrieverUnit:
    """Test HybridRetriever methods."""

    def test_build_bm25_index(self):
        hr = HybridRetriever()
        docs = [
            {"id": "1", "content": "植物分类学基础", "metadata": {}},
            {"id": "2", "content": "动物行为学研究", "metadata": {}},
        ]
        count = hr.build_bm25_index("kb_test", docs)
        assert count == 2
        assert hr.bm25_index.has_index("kb_test")

    def test_singleton(self):
        """get_hybrid_retriever should return the same instance."""
        import app.rag.reranker as mod
        # Reset singleton
        mod._hybrid_retriever = None
        r1 = get_hybrid_retriever()
        r2 = get_hybrid_retriever()
        assert r1 is r2
        # Cleanup
        mod._hybrid_retriever = None
