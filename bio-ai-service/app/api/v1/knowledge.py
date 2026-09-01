"""
知识库API

提供知识库管理、文档上传、搜索等接口
"""

from typing import List, Optional
from fastapi import APIRouter, Depends, UploadFile, File, Query, HTTPException

from app.core.auth import get_current_user, TokenPayload
from app.core.response import CommonResult, ErrorCode
from app.core.logging import get_logger
from app.core.job_queue import get_job_queue
from app.api.v1.db_service import db_get_job
from app.models.knowledge import (
    KnowledgeBaseCreate, KnowledgeBaseUpdate, KnowledgeBaseInfo,
    DocumentInfo, DocumentUploadResponse, DocumentStatus,
    KnowledgeQuery, SearchResponse
)
from app.services.knowledge_service import get_knowledge_service


router = APIRouter()
logger = get_logger(__name__)


# ====== 知识库管理 ======

@router.post("/knowledge-bases", response_model=CommonResult[KnowledgeBaseInfo])
async def create_knowledge_base(
    data: KnowledgeBaseCreate,
    user: TokenPayload = Depends(get_current_user)
):
    """创建知识库"""
    service = get_knowledge_service()
    kb = service.create_knowledge_base(
        data,
        tenant_id=user.tenant_id,
        user_id=user.user_id
    )
    return CommonResult.success(data=kb)


@router.get("/knowledge-bases", response_model=CommonResult[List[KnowledgeBaseInfo]])
async def list_knowledge_bases(
    user: TokenPayload = Depends(get_current_user)
):
    """列出知识库"""
    service = get_knowledge_service()
    kbs = service.list_knowledge_bases(tenant_id=user.tenant_id)
    logger.info(f"Returning {len(kbs)} knowledge bases for tenant {user.tenant_id}")
    for kb in kbs:
        logger.info(f"  KB: {kb.id} - {kb.name}")
    return CommonResult.success(data=kbs)


@router.get("/knowledge-bases/{kb_id}", response_model=CommonResult[KnowledgeBaseInfo])
async def get_knowledge_base(
    kb_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """获取知识库详情"""
    service = get_knowledge_service()
    kb = service.get_knowledge_base(kb_id, tenant_id=user.tenant_id)
    if not kb:
        return CommonResult.error(ErrorCode.AI_KNOWLEDGE_NOT_FOUND, "知识库不存在")
    return CommonResult.success(data=kb)


@router.put("/knowledge-bases/{kb_id}", response_model=CommonResult[KnowledgeBaseInfo])
async def update_knowledge_base(
    kb_id: str,
    data: KnowledgeBaseUpdate,
    user: TokenPayload = Depends(get_current_user)
):
    """更新知识库"""
    service = get_knowledge_service()
    kb = service.update_knowledge_base(kb_id, data, tenant_id=user.tenant_id)
    if not kb:
        return CommonResult.error(ErrorCode.AI_KNOWLEDGE_NOT_FOUND, "知识库不存在")
    return CommonResult.success(data=kb)


@router.delete("/knowledge-bases/{kb_id}", response_model=CommonResult[bool])
async def delete_knowledge_base(
    kb_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """删除知识库"""
    service = get_knowledge_service()
    success = service.delete_knowledge_base(kb_id, tenant_id=user.tenant_id)
    if not success:
        return CommonResult.error(ErrorCode.AI_KNOWLEDGE_NOT_FOUND, "知识库不存在")
    return CommonResult.success(data=True, msg="删除成功")


# ====== 文档管理 ======

@router.post("/knowledge-bases/{kb_id}/documents", response_model=CommonResult[DocumentUploadResponse])
async def upload_document(
    kb_id: str,
    file: UploadFile = File(...),
    auto_process: bool = Query(default=True, description="是否自动处理文档"),
    user: TokenPayload = Depends(get_current_user)
):
    """
    上传文档到知识库
    
    支持PDF、Word、Excel、TXT、Markdown等格式
    """
    service = get_knowledge_service()
    
    # 读取文件内容
    content = await file.read()
    
    # 上传文档
    doc = service.upload_document(
        kb_id,
        file.filename,
        content,
        tenant_id=user.tenant_id,
        user_id=user.user_id
    )
    
    # 自动处理
    if auto_process:
        try:
            doc = service.process_document(doc.id, tenant_id=user.tenant_id)
            message = f"上传并处理成功，生成 {doc.chunk_count} 个分块"
        except Exception as e:
            message = f"上传成功，但处理失败: {str(e)}"
    else:
        message = "上传成功，等待处理"
    
    return CommonResult.success(data=DocumentUploadResponse(
        document_id=doc.id,
        filename=doc.filename,
        status=doc.status,
        message=message
    ))


@router.post("/knowledge-bases/{kb_id}/documents/async")
async def upload_document_async(
    kb_id: str,
    file: UploadFile = File(...),
    user: TokenPayload = Depends(get_current_user)
):
    """
    异步上传并处理文档
    
    文件上传后立即返回任务ID，处理在后台进行
    通过 /tasks/{task_id} 查询处理进度
    """
    service = get_knowledge_service()
    job_queue = get_job_queue()
    
    # 读取文件内容
    content = await file.read()
    
    # 上传文档（不自动处理）
    doc = service.upload_document(
        kb_id,
        file.filename,
        content,
        tenant_id=user.tenant_id,
        user_id=user.user_id
    )
    
    # 提交异步处理任务
    job = await job_queue.create_and_enqueue(
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        job_type="document_process",
        payload={
            "doc_id": doc.id,
            "tenant_id": user.tenant_id,
            "user_id": user.user_id,
            "filename": file.filename,
            "knowledge_base_id": kb_id,
        },
        idempotency_key=None,
    )
    
    return CommonResult.success(data={
        "document_id": doc.id,
        "job_id": job["id"],
        "task_id": job["id"],
        "filename": doc.filename,
        "status": "processing",
        "message": "文档已上传，正在后台处理"
    })


@router.get("/tasks/{task_id}")
async def get_task_status(
    task_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """
    获取任务处理状态
    
    用于轮询异步任务的进度
    """
    job = db_get_job(task_id, user.tenant_id)
    if not job:
        return CommonResult.error(ErrorCode.NOT_FOUND, "任务不存在")

    status = job.get("status")
    created_at = job.get("created_at")
    updated_at = job.get("updated_at")
    completed_at = None
    if status in ["completed", "failed", "canceled"]:
        completed_at = updated_at

    return CommonResult.success(data={
        "task_id": job["id"],
        "task_type": job.get("type"),
        "status": status,
        "progress": job.get("progress", 0),
        "message": "",
        "result": job.get("result"),
        "error": job.get("error"),
        "created_at": created_at.isoformat() if created_at else None,
        "completed_at": completed_at.isoformat() if completed_at else None,
        "metadata": job.get("payload") or {},
    })


@router.post("/knowledge-bases/{kb_id}/documents/batch", response_model=CommonResult[List[DocumentUploadResponse]])
async def upload_documents_batch(
    kb_id: str,
    files: List[UploadFile] = File(...),
    auto_process: bool = Query(default=True, description="是否自动处理文档"),
    user: TokenPayload = Depends(get_current_user)
):
    """
    批量上传文档到知识库
    
    支持PDF、Word、Excel、TXT、Markdown等格式
    """
    service = get_knowledge_service()
    results = []
    
    for file in files:
        try:
            # 读取文件内容
            content = await file.read()
            
            # 上传文档
            doc = service.upload_document(
                kb_id,
                file.filename,
                content,
                tenant_id=user.tenant_id,
                user_id=user.user_id
            )
            
            # 自动处理
            if auto_process:
                try:
                    doc = service.process_document(doc.id, tenant_id=user.tenant_id)
                    message = f"上传并处理成功，生成 {doc.chunk_count} 个分块"
                except Exception as e:
                    message = f"上传成功，但处理失败: {str(e)}"
            else:
                message = "上传成功，等待处理"
            
            results.append(DocumentUploadResponse(
                document_id=doc.id,
                filename=doc.filename,
                status=doc.status,
                message=message
            ))
        except Exception as e:
            logger.error(f"上传文件 {file.filename} 失败: {e}")
            results.append(DocumentUploadResponse(
                document_id="",
                filename=file.filename,
                status=DocumentStatus.ERROR,
                message=f"上传失败: {str(e)}"
            ))
    
    return CommonResult.success(data=results)


@router.get("/knowledge-bases/{kb_id}/documents", response_model=CommonResult[List[DocumentInfo]])
async def list_documents(
    kb_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """列出知识库的文档"""
    service = get_knowledge_service()
    docs = service.list_documents(kb_id, tenant_id=user.tenant_id)
    return CommonResult.success(data=docs)


@router.get("/documents/{doc_id}", response_model=CommonResult[DocumentInfo])
async def get_document(
    doc_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """获取文档详情"""
    service = get_knowledge_service()
    doc = service.get_document(doc_id, tenant_id=user.tenant_id)
    if not doc:
        return CommonResult.error(ErrorCode.AI_KNOWLEDGE_NOT_FOUND, "文档不存在")
    return CommonResult.success(data=doc)


@router.get("/knowledge-bases/{kb_id}/documents/{doc_id}", response_model=CommonResult[DocumentInfo])
async def get_document_in_kb(
    kb_id: str,
    doc_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """获取知识库中的文档详情"""
    service = get_knowledge_service()
    doc = service.get_document(doc_id, tenant_id=user.tenant_id)
    if not doc:
        return CommonResult.error(ErrorCode.AI_KNOWLEDGE_NOT_FOUND, "文档不存在")
    return CommonResult.success(data=doc)


@router.post("/documents/{doc_id}/process", response_model=CommonResult[DocumentInfo])
async def process_document(
    doc_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """
    处理文档
    
    解析、分割、嵌入、存储到向量库
    """
    service = get_knowledge_service()
    doc = service.process_document(doc_id, tenant_id=user.tenant_id)
    return CommonResult.success(data=doc, msg=f"处理成功，生成 {doc.chunk_count} 个分块")


@router.post("/knowledge-bases/{kb_id}/documents/{doc_id}/reprocess", response_model=CommonResult[DocumentInfo])
async def reprocess_document_in_kb(
    kb_id: str,
    doc_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """
    重新处理知识库中的文档
    
    删除旧的向量数据，使用新的分块配置重新处理
    适用于调整分块参数后重新处理已有文档
    """
    service = get_knowledge_service()
    doc = service.reprocess_document(doc_id, tenant_id=user.tenant_id)
    return CommonResult.success(data=doc, msg=f"重新处理成功，生成 {doc.chunk_count} 个分块")


@router.post("/knowledge-bases/{kb_id}/reprocess-all")
async def reprocess_all_documents_in_kb(
    kb_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """
    重新处理知识库中的所有文档
    
    删除所有旧向量数据，使用新的分块配置重新处理所有文档
    注意：对于大量文档可能需要较长时间
    """
    service = get_knowledge_service()
    result = service.reprocess_all_documents(kb_id, tenant_id=user.tenant_id)
    return CommonResult.success(
        data=result,
        msg=f"重新处理完成: {result['success']} 成功, {result['failed']} 失败"
    )


@router.delete("/documents/{doc_id}", response_model=CommonResult[bool])
async def delete_document(
    doc_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """删除文档"""
    service = get_knowledge_service()
    success = service.delete_document(doc_id, tenant_id=user.tenant_id)
    if not success:
        return CommonResult.error(ErrorCode.AI_KNOWLEDGE_NOT_FOUND, "文档不存在")
    return CommonResult.success(data=True, msg="删除成功")


@router.delete("/knowledge-bases/{kb_id}/documents/{doc_id}", response_model=CommonResult[bool])
async def delete_document_in_kb(
    kb_id: str,
    doc_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """删除知识库中的文档"""
    service = get_knowledge_service()
    success = service.delete_document(doc_id, tenant_id=user.tenant_id)
    if not success:
        return CommonResult.error(ErrorCode.AI_KNOWLEDGE_NOT_FOUND, "文档不存在")
    return CommonResult.success(data=True, msg="删除成功")


# ====== 搜索 ======

# 跨知识库搜索（必须在参数化路由之前定义）
from pydantic import BaseModel

class CrossKnowledgeBaseQuery(BaseModel):
    """跨知识库搜索请求"""
    knowledgeBaseIds: List[str]
    query: str
    topK: int = 5
    scoreThreshold: float = 0.5


@router.post("/knowledge-bases/search", response_model=CommonResult[SearchResponse])
async def search_across_knowledge_bases(
    request: CrossKnowledgeBaseQuery,
    user: TokenPayload = Depends(get_current_user)
):
    """
    跨知识库搜索
    
    在多个知识库中搜索并合并结果
    """
    service = get_knowledge_service()
    all_results = []
    
    for kb_id in request.knowledgeBaseIds:
        try:
            result = service.search(
                kb_id,
                request.query,
                top_k=request.topK,
                score_threshold=request.scoreThreshold,
                tenant_id=user.tenant_id
            )
            if result and result.results:
                all_results.extend(result.results)
        except Exception as e:
            logger.warning(f"Search failed for knowledge base {kb_id}: {e}")
            continue
    
    # 按分数排序并限制结果数量
    all_results.sort(key=lambda x: x.score, reverse=True)
    all_results = all_results[:request.topK]
    
    return CommonResult.success(data=SearchResponse(
        query=request.query,
        results=all_results,
        total=len(all_results)
    ))


# 单知识库搜索
@router.post("/knowledge-bases/{kb_id}/search", response_model=CommonResult[SearchResponse])
async def search_knowledge_base(
    kb_id: str,
    query: KnowledgeQuery,
    user: TokenPayload = Depends(get_current_user)
):
    """
    搜索知识库
    
    使用向量相似度搜索返回最相关的内容
    """
    service = get_knowledge_service()
    result = service.search(
        kb_id,
        query.query,
        top_k=query.top_k,
        score_threshold=query.score_threshold,
        tenant_id=user.tenant_id
    )
    return CommonResult.success(data=result)


@router.get("/knowledge-bases/{kb_id}/search", response_model=CommonResult[SearchResponse])
async def search_knowledge_base_get(
    kb_id: str,
    q: str = Query(..., min_length=1, max_length=2000, description="查询内容"),
    top_k: int = Query(default=5, ge=1, le=20, description="返回数量"),
    user: TokenPayload = Depends(get_current_user)
):
    """
    搜索知识库（GET方法）
    
    便于简单测试
    """
    service = get_knowledge_service()
    result = service.search(
        kb_id,
        q,
        top_k=top_k,
        tenant_id=user.tenant_id
    )
    return CommonResult.success(data=result)


