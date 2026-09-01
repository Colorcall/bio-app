"""
RAG检索器

从向量库检索相关文档
Phase C: 支持混合检索 (BM25 + Vector) 和重排序
"""

from typing import List, Optional, Dict, Any
from dataclasses import dataclass

from app.core.logging import get_logger
from app.core.config import settings
from app.core.tenant import TenantContext
from app.knowledge.vector_store import get_vector_store, SearchHit, CollectionMissingError


logger = get_logger(__name__)


@dataclass
class RetrievedContext:
    """检索到的上下文"""
    content: str
    source: str
    score: float
    metadata: Dict[str, Any]
    retrieval_method: str = "vector"  # vector, hybrid, bm25


class RAGRetriever:
    """
    RAG检索器
    
    从知识库检索相关文档片段
    Phase C: 支持混合检索模式
    """
    
    def __init__(self):
        self.vector_store = get_vector_store()
        self._enable_hybrid = getattr(settings, 'search_hybrid', False)
        self._enable_rerank = getattr(settings, 'search_rerank', False)
    
    def retrieve(
        self,
        query: str,
        knowledge_base_id: str,
        top_k: int = 5,
        score_threshold: float = 0.3,
        tenant_id: int = None,
        use_hybrid: bool = None,
    ) -> List[RetrievedContext]:
        """
        检索相关文档
        
        Args:
            query: 查询文本
            knowledge_base_id: 知识库ID
            top_k: 返回数量
            score_threshold: 分数阈值
            tenant_id: 租户ID
            use_hybrid: 是否使用混合检索 (None = 使用配置默认值)
            
        Returns:
            检索到的上下文列表
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        use_hybrid = use_hybrid if use_hybrid is not None else self._enable_hybrid
        
        logger.info(f"Retrieving context for query: {query[:50]}... (hybrid={use_hybrid})")
        
        if use_hybrid:
            return self._retrieve_hybrid(query, knowledge_base_id, top_k, score_threshold, tenant_id)
        
        return self._retrieve_vector(query, knowledge_base_id, top_k, score_threshold, tenant_id)
    
    def _retrieve_vector(
        self,
        query: str,
        knowledge_base_id: str,
        top_k: int,
        score_threshold: float,
        tenant_id: int,
    ) -> List[RetrievedContext]:
        """Vector-only retrieval (original behavior)."""
        try:
            hits = self.vector_store.search(
                knowledge_base_id=knowledge_base_id,
                query=query,
                top_k=top_k,
                tenant_id=tenant_id,
                score_threshold=score_threshold
            )
        except CollectionMissingError:
            logger.warning(f"Collection missing for kb={knowledge_base_id}, attempting auto-reprocess...")
            hits = self._auto_reprocess_and_search(
                knowledge_base_id, query, top_k, score_threshold, tenant_id
            )
        
        contexts = []
        for hit in hits:
            ctx = RetrievedContext(
                content=hit.content,
                source=hit.metadata.get("filename", "unknown"),
                score=hit.score,
                metadata=hit.metadata,
                retrieval_method="vector",
            )
            contexts.append(ctx)
        
        logger.info(f"Vector retrieval: {len(contexts)} contexts")
        return contexts
    
    def _auto_reprocess_and_search(
        self,
        knowledge_base_id: str,
        query: str,
        top_k: int,
        score_threshold: float,
        tenant_id: int,
    ) -> List[SearchHit]:
        """Auto-reprocess documents when Qdrant collection is missing, then retry search."""
        try:
            from app.services.knowledge_service import get_knowledge_service
            service = get_knowledge_service()
            result = service.reprocess_all_documents(knowledge_base_id, tenant_id)
            logger.info(f"Auto-reprocess for kb={knowledge_base_id}: {result}")
            if result.get("success", 0) > 0:
                return self.vector_store.search(
                    knowledge_base_id=knowledge_base_id,
                    query=query,
                    top_k=top_k,
                    tenant_id=tenant_id,
                    score_threshold=score_threshold,
                )
        except Exception as e:
            logger.error(f"Auto-reprocess failed for kb={knowledge_base_id}: {e}")
        return []
    
    def _retrieve_hybrid(
        self,
        query: str,
        knowledge_base_id: str,
        top_k: int,
        score_threshold: float,
        tenant_id: int,
    ) -> List[RetrievedContext]:
        """Hybrid retrieval using BM25 + Vector with RRF fusion."""
        try:
            from app.rag.reranker import get_hybrid_retriever
            
            hybrid = get_hybrid_retriever()
            chunks = hybrid.hybrid_search(
                query=query,
                knowledge_base_id=knowledge_base_id,
                top_k=top_k,
                tenant_id=tenant_id,
                score_threshold=score_threshold,
            )
            
            contexts = []
            for chunk in chunks:
                ctx = RetrievedContext(
                    content=chunk.content,
                    source=chunk.metadata.get("filename", "unknown"),
                    score=chunk.fused_score,
                    metadata=chunk.metadata,
                    retrieval_method="hybrid",
                )
                contexts.append(ctx)
            
            logger.info(f"Hybrid retrieval: {len(contexts)} contexts")
            return contexts
            
        except Exception as e:
            logger.warning(f"Hybrid retrieval failed, falling back to vector: {e}")
            return self._retrieve_vector(query, knowledge_base_id, top_k, score_threshold, tenant_id)
    
    def format_context(self, contexts: List[RetrievedContext]) -> str:
        """
        格式化上下文为提示词
        
        Args:
            contexts: 检索到的上下文列表
            
        Returns:
            格式化的上下文字符串
        """
        if not contexts:
            return ""
        
        formatted_parts = []
        for i, ctx in enumerate(contexts, 1):
            part = f"[来源{i}: {ctx.source}]\n{ctx.content}"
            formatted_parts.append(part)
        
        return "\n\n---\n\n".join(formatted_parts)
    
    def get_sources(self, contexts: List[RetrievedContext]) -> List[Dict[str, Any]]:
        """
        获取来源信息
        
        用于前端展示引用来源
        """
        sources = []
        for ctx in contexts:
            source = {
                "filename": ctx.source,
                "content_preview": ctx.content[:200] + "..." if len(ctx.content) > 200 else ctx.content,
                "score": round(ctx.score, 3),
                "document_id": ctx.metadata.get("document_id"),
                "chunk_index": ctx.metadata.get("chunk_index"),
                "chunk_id": ctx.metadata.get("chunk_id") or ctx.metadata.get("id"),
                "start_char": ctx.metadata.get("start_char"),
                "end_char": ctx.metadata.get("end_char"),
            }
            sources.append(source)
        return sources


# 全局检索器实例
_retriever: Optional[RAGRetriever] = None


def get_retriever() -> RAGRetriever:
    """获取检索器"""
    global _retriever
    if _retriever is None:
        _retriever = RAGRetriever()
    return _retriever
