"""
向量存储

使用Qdrant进行向量存储和检索
"""

import uuid
from typing import List, Optional, Dict, Any
from dataclasses import dataclass

from app.core.logging import get_logger
from app.core.config import settings
from app.core.metrics import track_vector_query
from app.core.tenant import TenantContext
from .embedder import get_embedder, BaseEmbedder


logger = get_logger(__name__)


class CollectionMissingError(Exception):
    """Raised when a Qdrant collection does not exist for a knowledge base."""
    def __init__(self, knowledge_base_id: str, collection_name: str):
        self.knowledge_base_id = knowledge_base_id
        self.collection_name = collection_name
        super().__init__(
            f"Qdrant collection '{collection_name}' for knowledge base "
            f"'{knowledge_base_id}' does not exist. Documents need reprocessing."
        )


@dataclass
class VectorDocument:
    """向量文档"""
    id: str
    content: str
    embedding: List[float]
    metadata: Dict[str, Any]


@dataclass
class SearchHit:
    """搜索命中结果"""
    id: str
    content: str
    score: float
    metadata: Dict[str, Any]


class QdrantVectorStore:
    """
    Qdrant向量存储
    
    支持多租户隔离
    """
    
    def __init__(
        self,
        host: str = None,
        port: int = None,
        collection_prefix: str = "bio_ai"
    ):
        self.host = host or settings.qdrant_host
        self.port = port or settings.qdrant_port
        self.collection_prefix = collection_prefix
        self._client = None
        self._embedder = None
    
    @property
    def client(self):
        """延迟初始化Qdrant客户端"""
        if self._client is None:
            try:
                from qdrant_client import QdrantClient
                self._client = QdrantClient(host=self.host, port=self.port)
                logger.info(f"Connected to Qdrant: {self.host}:{self.port}")
            except ImportError:
                logger.error("qdrant-client not installed")
                raise ImportError("Please install qdrant-client: pip install qdrant-client")
            except Exception as e:
                logger.error(f"Failed to connect to Qdrant: {e}")
                raise
        return self._client
    
    @property
    def embedder(self) -> BaseEmbedder:
        """获取嵌入器"""
        if self._embedder is None:
            self._embedder = get_embedder()
        return self._embedder
    
    def _get_collection_name(self, knowledge_base_id: str) -> str:
        """获取集合名称"""
        return f"{self.collection_prefix}_{knowledge_base_id}"
    
    def create_collection(self, knowledge_base_id: str) -> bool:
        """
        创建集合
        
        Args:
            knowledge_base_id: 知识库ID
            
        Returns:
            是否成功（如果Qdrant不可用，返回True以允许知识库创建）
        """
        try:
            from qdrant_client.models import VectorParams, Distance
            
            collection_name = self._get_collection_name(knowledge_base_id)
            
            # 检查集合是否已存在
            collections = self.client.get_collections().collections
            if any(c.name == collection_name for c in collections):
                logger.info(f"Collection already exists: {collection_name}")
                return True
            
            # 创建集合
            self.client.create_collection(
                collection_name=collection_name,
                vectors_config=VectorParams(
                    size=self.embedder.dimension,
                    distance=Distance.COSINE
                )
            )
            
            logger.info(f"Created collection: {collection_name}")
            return True
            
        except ImportError:
            logger.warning(f"qdrant-client not installed, skipping vector collection creation for {knowledge_base_id}")
            return True  # 允许知识库创建，向量功能稍后可用
        except Exception as e:
            logger.error(f"Failed to create collection: {e}")
            return True  # 允许知识库创建，向量功能可能暂时不可用
    
    def delete_collection(self, knowledge_base_id: str) -> bool:
        """删除集合"""
        try:
            collection_name = self._get_collection_name(knowledge_base_id)
            self.client.delete_collection(collection_name)
            logger.info(f"Deleted collection: {collection_name}")
            return True
        except Exception as e:
            logger.error(f"Failed to delete collection: {e}")
            return False
    
    def upsert(
        self,
        knowledge_base_id: str,
        documents: List[VectorDocument],
        tenant_id: int = None
    ) -> int:
        """
        插入或更新向量
        
        Args:
            knowledge_base_id: 知识库ID
            documents: 文档列表
            tenant_id: 租户ID（强制写入payload）
            
        Returns:
            成功插入的数量
        """
        if not documents:
            return 0
        
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        collection_name = self._get_collection_name(knowledge_base_id)
        
        try:
            from qdrant_client.models import PointStruct
            
            # 确保集合存在（自动创建）
            self._ensure_collection_exists(knowledge_base_id)
            
            points = []
            for doc in documents:
                # 强制添加tenant_id到payload
                payload = {
                    **doc.metadata,
                    "content": doc.content,
                    "tenant_id": tenant_id
                }

                payload.setdefault("knowledge_base_id", knowledge_base_id)
                payload.setdefault("kb_id", knowledge_base_id)

                doc_id = payload.get("document_id") or payload.get("doc_id")
                if doc_id is not None:
                    payload.setdefault("document_id", doc_id)
                    payload.setdefault("doc_id", doc_id)

                payload["chunk_id"] = payload.get("chunk_id") or doc.id
                
                point = PointStruct(
                    id=doc.id,
                    vector=doc.embedding,
                    payload=payload
                )
                points.append(point)
            
            self.client.upsert(
                collection_name=collection_name,
                points=points
            )
            
            logger.info(f"Upserted {len(points)} vectors to {collection_name}")
            return len(points)

        except ImportError as e:
            logger.error(f"Failed to upsert vectors (missing dependency): {e}")
            raise
        except Exception as e:
            logger.error(f"Failed to upsert vectors: {e}")
            raise RuntimeError(f"Qdrant upsert failed: {e}")
    
    def _ensure_collection_exists(self, knowledge_base_id: str) -> bool:
        """确保集合存在，不存在则创建"""
        try:
            from qdrant_client.models import VectorParams, Distance
            
            collection_name = self._get_collection_name(knowledge_base_id)
            
            # 检查集合是否已存在
            collections = self.client.get_collections().collections
            if any(c.name == collection_name for c in collections):
                return True
            
            # 创建集合
            self.client.create_collection(
                collection_name=collection_name,
                vectors_config=VectorParams(
                    size=self.embedder.dimension,
                    distance=Distance.COSINE
                )
            )
            
            logger.info(f"Auto-created collection: {collection_name}")
            return True
            
        except Exception as e:
            logger.error(f"Failed to ensure collection exists: {e}")
            return False
    
    def collection_exists(self, knowledge_base_id: str) -> bool:
        """Check if a Qdrant collection exists for the given knowledge base."""
        try:
            collection_name = self._get_collection_name(knowledge_base_id)
            self.client.get_collection(collection_name)
            return True
        except Exception:
            return False

    def search(
        self,
        knowledge_base_id: str,
        query: str,
        top_k: int = None,
        tenant_id: int = None,
        score_threshold: float = None
    ) -> List[SearchHit]:
        """
        向量搜索
        
        Args:
            knowledge_base_id: 知识库ID
            query: 查询文本
            top_k: 返回数量，默认从配置读取
            tenant_id: 租户ID（强制过滤）
            score_threshold: 分数阈值，默认从配置读取
            
        Returns:
            搜索结果列表
            
        Raises:
            CollectionMissingError: when the Qdrant collection does not exist
        """
        import time
        start_time = time.perf_counter()
        status = "success"
        
        # 使用配置默认值
        top_k = top_k if top_k is not None else settings.search_top_k
        score_threshold = score_threshold if score_threshold is not None else settings.search_score_threshold
        
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        collection_name = self._get_collection_name(knowledge_base_id)
        
        try:
            from qdrant_client.models import Filter, FieldCondition, MatchValue
            
            # Check collection exists — raise specific error if missing
            try:
                coll_info = self.client.get_collection(collection_name)
                points_count = getattr(coll_info, 'points_count', 'N/A')
                logger.info(f"Collection {collection_name}: points={points_count}")
            except Exception as coll_err:
                err_str = str(coll_err)
                if "Not found" in err_str or "404" in err_str or "doesn't exist" in err_str:
                    logger.warning(f"Collection {collection_name} does not exist — documents need reprocessing")
                    raise CollectionMissingError(knowledge_base_id, collection_name)
                logger.warning(f"Collection {collection_name} check failed: {coll_err}")
            
            # 嵌入查询
            query_vector = self.embedder.embed_text(query)
            logger.info(f"Query embedding dimension: {len(query_vector)}")
            
            # 构建租户过滤器（强制隔离）
            logger.info(f"Searching with tenant_id={tenant_id}, top_k={top_k}, score_threshold={score_threshold}")
            tenant_filter = Filter(
                must=[
                    FieldCondition(
                        key="tenant_id",
                        match=MatchValue(value=tenant_id)
                    )
                ]
            )
            
            # Build query kwargs - only include score_threshold if > 0
            query_kwargs = {
                "collection_name": collection_name,
                "query": query_vector,
                "limit": top_k,
                "with_payload": True
            }
            if score_threshold and score_threshold > 0:
                query_kwargs["score_threshold"] = score_threshold
            
            # First try without tenant filter to see if there's data (qdrant-client 1.7+ uses query_points)
            all_response = self.client.query_points(**query_kwargs)
            all_results = all_response.points if all_response else []
            logger.info(f"Search without tenant filter returned {len(all_results)} results")
            if all_results:
                sample_tenant_ids = [r.payload.get('tenant_id') for r in all_results[:3]]
                sample_scores = [r.score for r in all_results[:3]]
                logger.info(f"Sample tenant_ids: {sample_tenant_ids}, scores: {sample_scores}")
            
            # 搜索 with tenant filter (qdrant-client 1.7+ uses query_points)
            query_kwargs["query_filter"] = tenant_filter
            response = self.client.query_points(**query_kwargs)
            results = response.points if response else []
            logger.info(f"Search with tenant filter returned {len(results)} results")
            
            # 转换结果
            hits = []
            for result in results:
                payload = result.payload or {}
                hit = SearchHit(
                    id=str(result.id),
                    content=payload.get("content", ""),
                    score=result.score,
                    metadata={k: v for k, v in payload.items() if k not in ["content", "tenant_id"]}
                )
                hits.append(hit)
            
            logger.info(f"Search returned {len(hits)} results from {collection_name}")
            return hits
            
        except CollectionMissingError:
            status = "collection_missing"
            raise
        except Exception as e:
            status = "error"
            logger.error(f"Search failed: {e}")
            return []
        finally:
            duration = time.perf_counter() - start_time
            track_vector_query(collection_name, status, duration)
    
    def delete_by_document(
        self,
        knowledge_base_id: str,
        document_id: str,
        tenant_id: int = None
    ) -> bool:
        """
        删除文档的所有向量
        
        Args:
            knowledge_base_id: 知识库ID
            document_id: 文档ID
            tenant_id: 租户ID
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        collection_name = self._get_collection_name(knowledge_base_id)
        
        try:
            from qdrant_client.models import Filter, FieldCondition, MatchValue
            
            # 删除指定文档且属于该租户的所有向量
            self.client.delete(
                collection_name=collection_name,
                points_selector=Filter(
                    must=[
                        FieldCondition(key="document_id", match=MatchValue(value=document_id)),
                        FieldCondition(key="tenant_id", match=MatchValue(value=tenant_id))
                    ]
                )
            )
            
            logger.info(f"Deleted vectors for document {document_id}")
            return True
            
        except Exception as e:
            logger.error(f"Failed to delete vectors: {e}")
            return False
    
    def get_collection_info(self, knowledge_base_id: str) -> Optional[Dict[str, Any]]:
        """获取集合信息"""
        try:
            collection_name = self._get_collection_name(knowledge_base_id)
            info = self.client.get_collection(collection_name)
            return {
                "name": collection_name,
                "vectors_count": info.vectors_count,
                "points_count": info.points_count,
                "status": info.status.name
            }
        except Exception as e:
            logger.error(f"Failed to get collection info: {e}")
            return None
    
    def is_connected(self) -> bool:
        """检查连接状态"""
        try:
            self.client.get_collections()
            return True
        except Exception:
            return False


# 全局向量存储实例
_vector_store: Optional[QdrantVectorStore] = None


def get_vector_store() -> QdrantVectorStore:
    """获取向量存储"""
    global _vector_store
    if _vector_store is None:
        _vector_store = QdrantVectorStore()
    return _vector_store
