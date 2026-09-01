"""
对话API

提供RAG对话接口
"""

from typing import List, Optional
from fastapi import APIRouter, Depends, Query
from fastapi.responses import StreamingResponse

from app.core.auth import get_current_user, TokenPayload
from app.core.response import CommonResult, ErrorCode
from app.core.logging import get_logger
from app.models.chat import (
    ChatRequest, ChatResponse,
    ConversationInfo, ConversationDetail
)
from app.services.chat_service import get_chat_service


router = APIRouter()
logger = get_logger(__name__)


# ====== 对话 ======

@router.post("/chat")
async def chat(
    request: ChatRequest,
    user: TokenPayload = Depends(get_current_user)
):
    """
    发送对话消息
    
    支持流式和非流式两种模式
    """
    service = get_chat_service()
    
    if request.stream:
        # 流式响应
        return StreamingResponse(
            service.chat_stream(
                request,
                tenant_id=user.tenant_id,
                user_id=user.user_id
            ),
            media_type="text/event-stream",
            headers={
                "Cache-Control": "no-cache",
                "Connection": "keep-alive",
                "X-Accel-Buffering": "no"
            }
        )
    else:
        # 非流式响应
        response = await service.chat(
            request,
            tenant_id=user.tenant_id,
            user_id=user.user_id
        )
        return CommonResult.success(data=response)


@router.post("/chat/simple", response_model=CommonResult[ChatResponse])
async def chat_simple(
    message: str = Query(..., min_length=1, max_length=4000, description="用户消息"),
    knowledge_base_id: Optional[str] = Query(None, description="知识库ID"),
    conversation_id: Optional[str] = Query(None, description="会话ID"),
    user: TokenPayload = Depends(get_current_user)
):
    """
    简单对话接口（非流式）
    
    便于测试，使用GET参数
    """
    service = get_chat_service()
    
    request = ChatRequest(
        message=message,
        knowledge_base_id=knowledge_base_id,
        conversation_id=conversation_id,
        stream=False
    )
    
    response = await service.chat(
        request,
        tenant_id=user.tenant_id,
        user_id=user.user_id
    )
    
    return CommonResult.success(data=response)


# ====== 会话管理 ======

@router.get("/conversations", response_model=CommonResult[List[ConversationInfo]])
async def list_conversations(
    user: TokenPayload = Depends(get_current_user)
):
    """列出当前用户的会话"""
    service = get_chat_service()
    conversations = service.list_conversations(
        tenant_id=user.tenant_id,
        user_id=user.user_id
    )
    return CommonResult.success(data=conversations)


@router.get("/conversations/{conversation_id}", response_model=CommonResult[ConversationDetail])
async def get_conversation(
    conversation_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """获取会话详情（包含消息历史）"""
    service = get_chat_service()
    conversation = service.get_conversation(
        conversation_id,
        tenant_id=user.tenant_id
    )
    
    if not conversation:
        return CommonResult.error(ErrorCode.AI_CHAT_ERROR, "会话不存在")
    
    return CommonResult.success(data=conversation)


@router.delete("/conversations/{conversation_id}", response_model=CommonResult[bool])
async def delete_conversation(
    conversation_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """删除会话"""
    service = get_chat_service()
    success = service.delete_conversation(
        conversation_id,
        tenant_id=user.tenant_id
    )
    
    if not success:
        return CommonResult.error(ErrorCode.AI_CHAT_ERROR, "会话不存在")
    
    return CommonResult.success(data=True, msg="删除成功")


@router.post("/conversations", response_model=CommonResult[ConversationInfo])
async def create_conversation(
    knowledge_base_id: Optional[str] = Query(None, description="关联的知识库ID"),
    title: Optional[str] = Query(None, max_length=100, description="会话标题"),
    user: TokenPayload = Depends(get_current_user)
):
    """创建新会话"""
    service = get_chat_service()
    conversation = service.create_conversation(
        knowledge_base_id=knowledge_base_id,
        title=title,
        tenant_id=user.tenant_id,
        user_id=user.user_id
    )
    return CommonResult.success(data=conversation)
