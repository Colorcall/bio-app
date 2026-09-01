"""
流式响应API

SSE（Server-Sent Events）支持
"""

import asyncio
import json
from typing import AsyncGenerator, Optional
from datetime import datetime

from fastapi import APIRouter, Depends, Query
from sse_starlette.sse import EventSourceResponse

from app.core.auth import get_current_user, get_optional_user, TokenPayload
from app.core.response import CommonResult
from app.core.logging import get_logger


router = APIRouter()
logger = get_logger(__name__)


async def generate_test_events(count: int = 10, delay: float = 0.5) -> AsyncGenerator[str, None]:
    """
    生成测试事件流
    
    用于验证SSE连接
    """
    for i in range(count):
        event_data = {
            "index": i + 1,
            "total": count,
            "timestamp": datetime.now().isoformat(),
            "message": f"这是第 {i + 1} 条测试消息"
        }
        
        yield json.dumps(event_data, ensure_ascii=False)
        await asyncio.sleep(delay)
    
    # 发送完成事件
    yield json.dumps({
        "type": "done",
        "message": "流式传输完成"
    }, ensure_ascii=False)


async def generate_chat_stream(
    message: str,
    user_id: Optional[int] = None,
    tenant_id: Optional[int] = None
) -> AsyncGenerator[str, None]:
    """
    生成聊天流（模拟）
    
    实际实现将在Phase 4中完成
    """
    # 模拟LLM流式响应
    response_text = f"收到您的问题：「{message}」\n\n这是一个模拟的流式响应，真正的LLM集成将在后续阶段实现。"
    
    # 逐字符输出
    for i, char in enumerate(response_text):
        event_data = {
            "type": "delta",
            "content": char,
            "index": i
        }
        yield json.dumps(event_data, ensure_ascii=False)
        await asyncio.sleep(0.05)  # 模拟打字效果
    
    # 发送完成事件
    yield json.dumps({
        "type": "done",
        "total_chars": len(response_text),
        "user_id": user_id,
        "tenant_id": tenant_id
    }, ensure_ascii=False)


@router.get("/stream/test")
async def stream_test(
    count: int = Query(default=5, ge=1, le=20, description="消息数量"),
    delay: float = Query(default=0.3, ge=0.1, le=2.0, description="消息间隔(秒)")
):
    """
    SSE测试端点（无需认证）
    
    用于验证SSE连接是否正常
    """
    logger.info(f"SSE test started: count={count}, delay={delay}")
    
    return EventSourceResponse(
        generate_test_events(count, delay),
        media_type="text/event-stream"
    )


@router.get("/stream/chat")
async def stream_chat(
    message: str = Query(..., description="用户消息"),
    user: Optional[TokenPayload] = Depends(get_optional_user)
):
    """
    流式聊天端点（模拟）
    
    真正的LLM集成将在Phase 4中实现
    """
    user_id = user.user_id if user else None
    tenant_id = user.tenant_id if user else None
    
    logger.info(f"Stream chat started: message={message[:50]}...", extra={
        "user_id": user_id,
        "tenant_id": tenant_id
    })
    
    return EventSourceResponse(
        generate_chat_stream(message, user_id, tenant_id),
        media_type="text/event-stream"
    )


@router.post("/stream/chat")
async def stream_chat_post(
    message: str,
    user: TokenPayload = Depends(get_current_user)
):
    """
    流式聊天端点（POST，需要认证）
    
    用于前端发送较长的消息
    """
    logger.info(f"Stream chat POST started: message={message[:50]}...", extra={
        "user_id": user.user_id,
        "tenant_id": user.tenant_id
    })
    
    return EventSourceResponse(
        generate_chat_stream(message, user.user_id, user.tenant_id),
        media_type="text/event-stream"
    )
