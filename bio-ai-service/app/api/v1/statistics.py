"""
Bio AI - 统计信息API
用于首页仪表盘展示
"""

import asyncio

from fastapi import APIRouter
from pydantic import BaseModel

from app.core.response import CommonResult
from app.core.tenant import TenantContext
from app.core.logging import get_logger
from app.api.v1.db_service import (
    db_get_api_keys,
    db_list_knowledge_bases,
    db_list_conversations,
    db_list_documents
)

DB_TIMEOUT = 5  # seconds – fail fast when MySQL is down


router = APIRouter(prefix="/statistics", tags=["statistics"])
logger = get_logger(__name__)


class StatisticsOverview(BaseModel):
    """统计概览"""
    modelCount: int = 0
    knowledgeBaseCount: int = 0
    documentCount: int = 0
    conversationCount: int = 0


@router.get("/overview", response_model=CommonResult[StatisticsOverview])
async def get_statistics_overview():
    """
    获取AI服务统计概览
    
    返回:
    - modelCount: 已配置的模型数量（API Key数量）
    - knowledgeBaseCount: 知识库数量
    - documentCount: 文档数量
    - conversationCount: 对话数量
    """
    tenant_id = TenantContext.get_tenant_id_or_default()
    logger.info(f"Getting statistics for tenant: {tenant_id}")
    
    async def _safe_db(fn, *args):
        """Run a blocking DB call in a thread with timeout."""
        try:
            return await asyncio.wait_for(
                asyncio.to_thread(fn, *args), timeout=DB_TIMEOUT
            )
        except Exception as e:
            logger.warning(f"DB call {fn.__name__} failed: {e}")
            return None

    try:
        # 获取API Key数量（代表已配置的模型）
        api_keys = await _safe_db(db_get_api_keys, tenant_id)
        model_count = len(api_keys) if api_keys else 0

        # 获取知识库数量
        knowledge_bases = await _safe_db(db_list_knowledge_bases, tenant_id)
        kb_count = len(knowledge_bases) if knowledge_bases else 0

        # 获取文档数量（所有知识库的文档总数）
        doc_count = 0
        if kb_count > 0:
            for kb in knowledge_bases:
                kb_id = kb.get('id')
                if kb_id:
                    docs = await _safe_db(db_list_documents, kb_id, tenant_id)
                    doc_count += len(docs) if docs else 0

        # 获取对话数量
        conversations = await _safe_db(db_list_conversations, tenant_id)
        conv_count = len(conversations) if conversations else 0

        stats = StatisticsOverview(
            modelCount=model_count,
            knowledgeBaseCount=kb_count,
            documentCount=doc_count,
            conversationCount=conv_count
        )

        logger.info(f"Statistics: {stats}")
        return CommonResult.success(data=stats)

    except Exception as e:
        logger.error(f"Failed to get statistics: {e}")
        return CommonResult.success(data=StatisticsOverview())
