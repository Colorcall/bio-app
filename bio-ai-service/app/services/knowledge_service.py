"""
知识库服务

提供知识库CRUD和文档处理功能
"""

import os
import uuid
import shutil
import hashlib
from pathlib import Path
from datetime import datetime
from typing import List, Optional, Dict, Any

from app.core.logging import get_logger
from app.core.config import settings
from app.core.tenant import TenantContext
from app.core.exceptions import BizException
from app.core.response import ErrorCode
from app.models.knowledge import (
    KnowledgeBaseCreate, KnowledgeBaseUpdate, KnowledgeBaseInfo, KnowledgeBaseConfig,
    DocumentInfo, DocumentStatus, DocumentType, SearchResult, SearchResponse
)
from app.knowledge.loader import get_document_loader, SUPPORTED_EXTENSIONS
from app.knowledge.splitter import get_text_splitter, get_document_text_splitter
from app.knowledge.embedder import get_embedder, get_embedder_factory
from app.knowledge.vector_store import get_vector_store, VectorDocument, CollectionMissingError
from app.api.v1.db_service import (
    db_create_knowledge_base, db_get_knowledge_base, db_list_knowledge_bases,
    db_update_knowledge_base, db_delete_knowledge_base as db_delete_kb,
    db_create_document, db_get_document, db_list_documents,
    db_update_document, db_delete_document as db_delete_doc
)


logger = get_logger(__name__)


# 上传文件存储目录
UPLOAD_DIR = Path("uploads")
UPLOAD_DIR.mkdir(exist_ok=True)


class KnowledgeService:
    """知识库服务"""
    
    def __init__(self):
        self.loader = get_document_loader()
        self.splitter = get_text_splitter()
        self.vector_store = get_vector_store()
    
    # ====== 知识库管理 ======
    
    def create_knowledge_base(
        self,
        data: KnowledgeBaseCreate,
        tenant_id: int = None,
        user_id: int = None
    ) -> KnowledgeBaseInfo:
        """创建知识库"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        kb_id = str(uuid.uuid4())
        now = datetime.now()
        
        # 创建向量集合（允许失败，后续可重试）
        self.vector_store.create_collection(kb_id)
        
        # 保存到数据库
        db_create_knowledge_base(
            kb_id=kb_id,
            tenant_id=tenant_id,
            name=data.name,
            description=data.description,
            created_by=user_id
        )
        
        logger.info(f"Created knowledge base: {kb_id} - {data.name}")
        
        return KnowledgeBaseInfo(
            id=kb_id,
            tenant_id=tenant_id,
            name=data.name,
            description=data.description,
            embeddingModel="text-embedding-v3",
            documentCount=0,
            vectorCount=0,
            status="ready",
            config=KnowledgeBaseConfig(),
            createdAt=now.isoformat() if now else None,
            updatedAt=now.isoformat() if now else None
        )
    
    def get_knowledge_base(
        self,
        kb_id: str,
        tenant_id: int = None
    ) -> Optional[KnowledgeBaseInfo]:
        """获取知识库"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        kb_data = db_get_knowledge_base(kb_id, tenant_id)
        if not kb_data:
            return None
        
        created_at = kb_data.get("created_at")
        updated_at = kb_data.get("updated_at")
        return KnowledgeBaseInfo(
            id=kb_data["id"],
            tenant_id=kb_data.get("tenant_id", tenant_id),
            name=kb_data["name"],
            description=kb_data.get("description"),
            embeddingModel="text-embedding-v3",
            documentCount=kb_data.get("document_count", 0),
            vectorCount=kb_data.get("chunk_count", 0),
            status="ready",
            config=KnowledgeBaseConfig(),
            createdAt=created_at.isoformat() if created_at else None,
            updatedAt=updated_at.isoformat() if updated_at else None
        )
    
    def list_knowledge_bases(
        self,
        tenant_id: int = None
    ) -> List[KnowledgeBaseInfo]:
        """列出知识库"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        kbs = db_list_knowledge_bases(tenant_id)
        result = []
        for kb in kbs:
            created_at = kb.get("created_at")
            updated_at = kb.get("updated_at")
            result.append(KnowledgeBaseInfo(
                id=kb["id"],
                tenant_id=kb.get("tenant_id", tenant_id),
                name=kb["name"],
                description=kb.get("description"),
                embeddingModel="text-embedding-v3",
                documentCount=kb.get("document_count", 0),
                vectorCount=kb.get("chunk_count", 0),
                status="ready",
                config=KnowledgeBaseConfig(),
                createdAt=created_at.isoformat() if created_at else None,
                updatedAt=updated_at.isoformat() if updated_at else None
            ))
        return result
    
    def update_knowledge_base(
        self,
        kb_id: str,
        data: KnowledgeBaseUpdate,
        tenant_id: int = None
    ) -> Optional[KnowledgeBaseInfo]:
        """更新知识库"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        updates = {}
        if data.name is not None:
            updates["name"] = data.name
        if data.description is not None:
            updates["description"] = data.description
        
        if not db_update_knowledge_base(kb_id, tenant_id, updates):
            return None
        
        logger.info(f"Updated knowledge base: {kb_id}")
        return self.get_knowledge_base(kb_id, tenant_id)
    
    def delete_knowledge_base(
        self,
        kb_id: str,
        tenant_id: int = None
    ) -> bool:
        """删除知识库"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        # 删除向量集合
        self.vector_store.delete_collection(kb_id)
        
        # 删除数据库记录（软删除）
        success = db_delete_kb(kb_id, tenant_id)
        
        if success:
            logger.info(f"Deleted knowledge base: {kb_id}")
        return success
    
    # ====== 文档管理 ======
    
    def upload_document(
        self,
        kb_id: str,
        filename: str,
        content: bytes,
        tenant_id: int = None,
        user_id: int = None
    ) -> DocumentInfo:
        """上传文档"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        # 验证知识库
        kb = self.get_knowledge_base(kb_id, tenant_id)
        if not kb:
            raise BizException(ErrorCode.AI_KNOWLEDGE_NOT_FOUND, "知识库不存在")
        
        # 验证文件类型
        ext = Path(filename).suffix.lower()
        if ext not in SUPPORTED_EXTENSIONS:
            raise BizException(
                ErrorCode.AI_DOCUMENT_TYPE_NOT_ALLOWED,
                f"不支持的文件类型: {ext}"
            )
        
        # 验证文件大小
        file_size = len(content)
        max_size = settings.max_upload_size * 1024 * 1024
        if file_size > max_size:
            raise BizException(
                ErrorCode.AI_DOCUMENT_TOO_LARGE,
                f"文件过大: {file_size / 1024 / 1024:.1f}MB (最大 {settings.max_upload_size}MB)"
            )

        content_hash = hashlib.sha256(content).hexdigest()
        existing_docs = db_list_documents(kb_id, tenant_id)
        for d in existing_docs:
            if d.get("filename") != filename:
                continue
            if d.get("file_size") != file_size:
                continue
            file_path = d.get("file_path")
            if not file_path:
                continue
            try:
                existing_bytes = Path(file_path).read_bytes()
            except Exception:
                continue
            if hashlib.sha256(existing_bytes).hexdigest() == content_hash:
                existing = db_get_document(d["id"], tenant_id)
                if existing:
                    return self._to_document_info(existing)
        
        # 保存文件
        doc_id = str(uuid.uuid4())
        doc_dir = UPLOAD_DIR / tenant_id.__str__() / kb_id
        doc_dir.mkdir(parents=True, exist_ok=True)
        
        file_path = doc_dir / f"{doc_id}{ext}"
        with open(file_path, "wb") as f:
            f.write(content)
        
        # 创建文档记录（保存到数据库）
        now = datetime.now()
        db_create_document(
            doc_id=doc_id,
            tenant_id=tenant_id,
            knowledge_base_id=kb_id,
            filename=filename,
            file_type=ext[1:],  # 去掉点
            file_size=file_size,
            file_path=str(file_path),
            created_by=user_id
        )
        
        logger.info(f"Uploaded document: {doc_id} - {filename}")
        
        return DocumentInfo(
            id=doc_id,
            knowledge_base_id=kb_id,
            filename=filename,
            file_type=DocumentType(ext[1:]),
            file_size=file_size,
            status=DocumentStatus.PENDING,
            chunk_count=0,
            created_at=now
        )
    
    def process_document(
        self,
        doc_id: str,
        tenant_id: int = None
    ) -> DocumentInfo:
        """
        处理文档（同步）
        
        解析、分割、嵌入、存储
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        doc_data = db_get_document(doc_id, tenant_id)
        if not doc_data:
            raise BizException(ErrorCode.AI_KNOWLEDGE_NOT_FOUND, "文档不存在")
        
        # 更新状态
        db_update_document(doc_id, tenant_id, {"status": DocumentStatus.PROCESSING.value})
        
        try:
            # 1. 加载文档
            file_path = doc_data["file_path"]
            loaded = self.loader.load(file_path)
            
            # 2. 分割文本
            splitter = get_document_text_splitter(doc_data.get("file_type"))
            chunks = splitter.split(
                loaded.content,
                metadata={
                    "document_id": doc_id,
                    "doc_id": doc_id,
                    "knowledge_base_id": doc_data["knowledge_base_id"],
                    "kb_id": doc_data["knowledge_base_id"],
                    "filename": doc_data["filename"],
                    "file_type": doc_data["file_type"]
                }
            )
            
            if not chunks:
                raise BizException(ErrorCode.AI_DOCUMENT_PARSE_FAILED, "文档解析结果为空")
            
            # 3. 嵌入向量 — use per-KB embedding model (Phase 4 Task 4.2)
            kb_data = db_get_knowledge_base(doc_data["knowledge_base_id"], tenant_id)
            kb_embedding_model = (kb_data or {}).get("embedding_model")
            embedder = get_embedder_factory().get(kb_embedding_model)
            texts = [chunk.content for chunk in chunks]
            embeddings = embedder.embed_texts(texts)
            
            # 4. 存储向量
            vector_docs = []
            for i, (chunk, embedding) in enumerate(zip(chunks, embeddings)):
                # 为每个chunk生成唯一的UUID作为向量ID
                chunk_id = str(uuid.uuid4())
                vector_doc = VectorDocument(
                    id=chunk_id,
                    content=chunk.content,
                    embedding=embedding,
                    metadata={
                        **chunk.metadata,
                        "chunk_index": i,
                        "document_id": doc_id,
                        "doc_id": doc_id,
                        "knowledge_base_id": doc_data["knowledge_base_id"],
                        "kb_id": doc_data["knowledge_base_id"],
                        "chunk_id": chunk_id,
                    }
                )
                vector_docs.append(vector_doc)
            
            inserted = self.vector_store.upsert(
                doc_data["knowledge_base_id"],
                vector_docs,
                tenant_id
            )

            if inserted <= 0:
                raise BizException(ErrorCode.AI_DOCUMENT_PARSE_FAILED, "向量入库失败，请检查 Qdrant 服务是否启动")
            
            # 5. 更新状态（保存到数据库）
            db_update_document(doc_id, tenant_id, {
                "status": DocumentStatus.COMPLETED.value,
                "chunk_count": inserted,
                "processed_at": datetime.now()
            })
            
            # 更新知识库统计
            docs = db_list_documents(doc_data["knowledge_base_id"], tenant_id)
            completed_docs = [d for d in docs if d["status"] == DocumentStatus.COMPLETED.value]
            total_chunks = sum(d.get("chunk_count", 0) for d in completed_docs)
            db_update_knowledge_base(doc_data["knowledge_base_id"], tenant_id, {
                "document_count": len(completed_docs),
                "chunk_count": total_chunks
            })
            
            logger.info(f"Processed document: {doc_id}, {inserted} chunks")

            # Wiki auto-ingest hook (Phase 4)
            self._try_wiki_auto_ingest(doc_id, tenant_id)

        except BizException as e:
            db_update_document(doc_id, tenant_id, {
                "status": DocumentStatus.FAILED.value,
                "error_message": e.msg
            })
            logger.error(f"Failed to process document {doc_id}: {e.msg}")
            raise
        except Exception as e:
            db_update_document(doc_id, tenant_id, {
                "status": DocumentStatus.FAILED.value,
                "error_message": str(e)
            })
            logger.error(f"Failed to process document {doc_id}: {e}")
            raise BizException(ErrorCode.AI_DOCUMENT_PARSE_FAILED, str(e))
        
        # 从数据库获取最新状态
        updated_doc = db_get_document(doc_id, tenant_id)
        return self._to_document_info(updated_doc)
    
    def process_document_with_progress(
        self,
        doc_id: str,
        tenant_id: int = None,
        _progress_callback = None
    ) -> dict:
        """
        处理文档（带进度回调，用于异步任务）
        
        解析、分割、嵌入、存储
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        def update_progress(progress: int, message: str = None):
            if _progress_callback:
                _progress_callback(progress, message)
        
        doc_data = db_get_document(doc_id, tenant_id)
        if not doc_data:
            raise BizException(ErrorCode.AI_KNOWLEDGE_NOT_FOUND, "文档不存在")
        
        # 更新状态
        db_update_document(doc_id, tenant_id, {"status": DocumentStatus.PROCESSING.value})
        update_progress(5, "开始处理文档...")
        
        try:
            # 1. 加载文档
            update_progress(10, "正在解析文档...")
            file_path = doc_data["file_path"]
            loaded = self.loader.load(file_path)
            
            # 2. 分割文本
            update_progress(20, "正在分割文本...")
            splitter = get_document_text_splitter(doc_data.get("file_type"))
            chunks = splitter.split(
                loaded.content,
                metadata={
                    "document_id": doc_id,
                    "doc_id": doc_id,
                    "knowledge_base_id": doc_data["knowledge_base_id"],
                    "kb_id": doc_data["knowledge_base_id"],
                    "filename": doc_data["filename"],
                    "file_type": doc_data["file_type"]
                }
            )
            
            if not chunks:
                raise BizException(ErrorCode.AI_DOCUMENT_PARSE_FAILED, "文档解析结果为空")
            
            # 3. 嵌入向量（最耗时）
            update_progress(30, f"正在生成向量嵌入（共{len(chunks)}个分块）...")
            embedder = get_embedder()
            texts = [chunk.content for chunk in chunks]
            embeddings = embedder.embed_texts(texts)
            update_progress(80, "向量嵌入完成，正在存储...")
            
            # 4. 存储向量
            vector_docs = []
            for i, (chunk, embedding) in enumerate(zip(chunks, embeddings)):
                chunk_id = str(uuid.uuid4())
                vector_doc = VectorDocument(
                    id=chunk_id,
                    content=chunk.content,
                    embedding=embedding,
                    metadata={
                        **chunk.metadata,
                        "chunk_index": i,
                        "document_id": doc_id,
                        "doc_id": doc_id,
                        "knowledge_base_id": doc_data["knowledge_base_id"],
                        "kb_id": doc_data["knowledge_base_id"],
                        "chunk_id": chunk_id,
                    }
                )
                vector_docs.append(vector_doc)
            
            inserted = self.vector_store.upsert(
                doc_data["knowledge_base_id"],
                vector_docs,
                tenant_id
            )

            if inserted <= 0:
                raise BizException(ErrorCode.AI_DOCUMENT_PARSE_FAILED, "向量入库失败，请检查 Qdrant 服务是否启动")
            update_progress(90, "正在更新数据库...")
            
            # 5. 更新状态
            db_update_document(doc_id, tenant_id, {
                "status": DocumentStatus.COMPLETED.value,
                "chunk_count": inserted,
                "processed_at": datetime.now()
            })
            
            # 更新知识库统计
            docs = db_list_documents(doc_data["knowledge_base_id"], tenant_id)
            completed_docs = [d for d in docs if d["status"] == DocumentStatus.COMPLETED.value]
            total_chunks = sum(d.get("chunk_count", 0) for d in completed_docs)
            db_update_knowledge_base(doc_data["knowledge_base_id"], tenant_id, {
                "document_count": len(completed_docs),
                "chunk_count": total_chunks
            })
            
            update_progress(100, "处理完成")
            logger.info(f"Processed document with progress: {doc_id}, {inserted} chunks")
            
            return {
                "document_id": doc_id,
                "chunk_count": inserted,
                "status": "completed"
            }
            
        except BizException as e:
            db_update_document(doc_id, tenant_id, {
                "status": DocumentStatus.FAILED.value,
                "error_message": e.msg
            })
            logger.error(f"Failed to process document {doc_id}: {e.msg}")
            raise
        except Exception as e:
            db_update_document(doc_id, tenant_id, {
                "status": DocumentStatus.FAILED.value,
                "error_message": str(e)
            })
            logger.error(f"Failed to process document {doc_id}: {e}")
            raise BizException(ErrorCode.AI_DOCUMENT_PARSE_FAILED, str(e))
    
    def get_document(
        self,
        doc_id: str,
        tenant_id: int = None
    ) -> Optional[DocumentInfo]:
        """获取文档"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        doc_data = db_get_document(doc_id, tenant_id)
        if not doc_data:
            return None
        
        return self._to_document_info(doc_data)
    
    def list_documents(
        self,
        kb_id: str,
        tenant_id: int = None
    ) -> List[DocumentInfo]:
        """列出文档"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        docs = db_list_documents(kb_id, tenant_id)
        return [self._to_document_info(doc) for doc in docs]
    
    def delete_document(
        self,
        doc_id: str,
        tenant_id: int = None
    ) -> bool:
        """删除文档"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        doc_data = db_get_document(doc_id, tenant_id)
        if not doc_data:
            return False
        
        # 删除向量
        self.vector_store.delete_by_document(
            doc_data["knowledge_base_id"],
            doc_id,
            tenant_id
        )
        
        # 删除文件
        self._delete_document_files(doc_data)
        
        # 从数据库删除
        db_delete_doc(doc_id, tenant_id)
        
        logger.info(f"Deleted document: {doc_id}")
        return True
    
    def _delete_document_files(self, doc_data: Dict):
        """删除文档文件"""
        if doc_data and doc_data.get("file_path"):
            try:
                Path(doc_data["file_path"]).unlink(missing_ok=True)
            except Exception as e:
                logger.warning(f"Failed to delete file: {e}")
    
    def _try_wiki_auto_ingest(self, doc_id: str, tenant_id: int) -> None:
        """Optionally enqueue a wiki ingest job after document processing."""
        try:
            if not settings.wiki_enabled or not settings.wiki_auto_ingest_on_document_process:
                return
            import asyncio
            from app.core.job_queue import get_job_queue
            job_queue = get_job_queue()
            loop = asyncio.get_event_loop()
            if loop.is_running():
                asyncio.ensure_future(job_queue.create_and_enqueue(
                    tenant_id=tenant_id,
                    user_id=None,
                    job_type="wiki_ingest",
                    payload={"source_id": doc_id, "source_type": "document", "tenant_id": tenant_id},
                ))
            else:
                loop.run_until_complete(job_queue.create_and_enqueue(
                    tenant_id=tenant_id,
                    user_id=None,
                    job_type="wiki_ingest",
                    payload={"source_id": doc_id, "source_type": "document", "tenant_id": tenant_id},
                ))
            logger.info(f"Enqueued wiki auto-ingest for document {doc_id}")
        except Exception as e:
            logger.warning(f"Wiki auto-ingest hook failed (non-critical): {e}")

    def _to_document_info(self, doc_data: Dict) -> DocumentInfo:
        """转换为DocumentInfo"""
        return DocumentInfo(
            id=doc_data["id"],
            knowledge_base_id=doc_data["knowledge_base_id"],
            filename=doc_data["filename"],
            file_type=DocumentType(doc_data["file_type"]),
            file_size=doc_data["file_size"],
            status=DocumentStatus(doc_data["status"]),
            chunk_count=doc_data["chunk_count"],
            error_message=doc_data.get("error_message"),
            created_at=doc_data["created_at"],
            processed_at=doc_data.get("processed_at")
        )
    
    # ====== 搜索 ======
    
    def search(
        self,
        kb_id: str,
        query: str,
        top_k: int = None,
        score_threshold: float = None,
        tenant_id: int = None
    ) -> SearchResponse:
        """
        搜索知识库
        
        Args:
            kb_id: 知识库ID
            query: 查询文本
            top_k: 返回数量，默认从配置读取 (settings.search_top_k)
            score_threshold: 分数阈值，默认从配置读取 (settings.search_score_threshold)
            tenant_id: 租户ID
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        # 使用配置默认值
        top_k = top_k if top_k is not None else settings.search_top_k
        score_threshold = score_threshold if score_threshold is not None else settings.search_score_threshold
        
        logger.info(f"Searching knowledge base {kb_id} with query: {query[:50]}..., top_k={top_k}, score_threshold={score_threshold}")
        
        # 验证知识库
        kb = self.get_knowledge_base(kb_id, tenant_id)
        if not kb:
            raise BizException(ErrorCode.AI_KNOWLEDGE_NOT_FOUND, "知识库不存在")
        
        # 搜索 — auto-recover if Qdrant collection is missing
        try:
            hits = self.vector_store.search(
                kb_id,
                query,
                top_k=top_k,
                score_threshold=score_threshold,
                tenant_id=tenant_id
            )
        except CollectionMissingError:
            logger.warning(f"Collection missing for kb={kb_id}, auto-reprocessing documents...")
            docs = db_list_documents(kb_id, tenant_id)
            completed_docs = [d for d in docs if d["status"] == DocumentStatus.COMPLETED.value]
            if completed_docs:
                reprocess_result = self.reprocess_all_documents(kb_id, tenant_id)
                logger.info(f"Auto-reprocess result: {reprocess_result}")
                if reprocess_result.get("success", 0) > 0:
                    hits = self.vector_store.search(
                        kb_id,
                        query,
                        top_k=top_k,
                        score_threshold=score_threshold,
                        tenant_id=tenant_id
                    )
                else:
                    logger.error(f"Auto-reprocess failed for kb={kb_id}")
                    hits = []
            else:
                logger.info(f"No completed documents in kb={kb_id}, nothing to reprocess")
                hits = []
        
        # 转换结果
        results = [
            SearchResult(
                chunk_id=hit.id,
                document_id=hit.metadata.get("document_id", ""),
                knowledge_base_id=kb_id,
                content=hit.content,
                score=hit.score,
                metadata=hit.metadata
            )
            for hit in hits
        ]
        
        return SearchResponse(
            query=query,
            results=results,
            total=len(results)
        )


    # ====== 重新处理 ======
    
    def reprocess_document(
        self,
        doc_id: str,
        tenant_id: int = None
    ) -> DocumentInfo:
        """
        重新处理文档（删除旧向量，重新分块嵌入）
        
        用于配置更新后重新处理已有文档
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        doc_data = db_get_document(doc_id, tenant_id)
        if not doc_data:
            raise BizException(ErrorCode.AI_KNOWLEDGE_NOT_FOUND, "文档不存在")
        
        # 删除旧向量
        self.vector_store.delete_by_document(
            doc_data["knowledge_base_id"],
            doc_id,
            tenant_id
        )
        
        logger.info(f"Deleted old vectors for document {doc_id}, starting reprocess...")
        
        # 重新处理
        return self.process_document(doc_id, tenant_id)
    
    def reprocess_all_documents(
        self,
        kb_id: str,
        tenant_id: int = None,
        progress_callback = None
    ) -> Dict[str, Any]:
        """
        重新处理知识库中的所有文档
        
        Args:
            kb_id: 知识库ID
            tenant_id: 租户ID
            progress_callback: 进度回调函数 (processed, total, current_doc_name) -> None
            
        Returns:
            处理结果统计
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        # 获取所有文档
        docs = db_list_documents(kb_id, tenant_id)
        total = len(docs)
        processed = 0
        success = 0
        failed = 0
        errors = []
        
        logger.info(f"Starting reprocess of {total} documents in knowledge base {kb_id}")
        
        for doc in docs:
            doc_id = doc["id"]
            filename = doc["filename"]
            
            try:
                self.reprocess_document(doc_id, tenant_id)
                success += 1
            except Exception as e:
                failed += 1
                errors.append({"doc_id": doc_id, "filename": filename, "error": str(e)})
                logger.error(f"Failed to reprocess document {doc_id}: {e}")
            
            processed += 1
            if progress_callback:
                progress_callback(processed, total, filename)
        
        logger.info(f"Reprocess completed: {success} success, {failed} failed out of {total}")
        
        return {
            "total": total,
            "success": success,
            "failed": failed,
            "errors": errors
        }


# 全局服务实例
_knowledge_service: Optional[KnowledgeService] = None


def get_knowledge_service() -> KnowledgeService:
    """获取知识库服务"""
    global _knowledge_service
    if _knowledge_service is None:
        _knowledge_service = KnowledgeService()
    return _knowledge_service
