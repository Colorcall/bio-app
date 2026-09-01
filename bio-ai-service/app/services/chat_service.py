"""
对话服务

管理对话会话和消息
"""

import uuid
from datetime import datetime
from typing import AsyncGenerator, Optional, List, Dict, Any

from app.core.logging import get_logger
from app.core.tenant import TenantContext
from app.core.exceptions import BizException
from app.core.audit import log_audit, AuditAction, AuditStatus
from app.core.response import ErrorCode
from app.models.chat import (
    ChatRequest, ChatResponse, ChatMessage, MessageRole,
    ConversationInfo, ConversationDetail, StreamChunk
)
from app.rag.chain import get_rag_chain
from app.api.v1.db_service import (
    db_create_conversation, db_get_conversation, db_list_conversations,
    db_delete_conversation, db_add_message, db_get_messages, db_update_conversation_title
)


logger = get_logger(__name__)


class ChatService:
    """对话服务 - 使用数据库存储"""
    
    def __init__(self):
        self.rag_chain = get_rag_chain()
    
    # ====== 对话管理 ======
    
    def create_conversation(
        self,
        knowledge_base_id: Optional[str] = None,
        title: Optional[str] = None,
        tenant_id: int = None,
        user_id: int = None
    ) -> ConversationInfo:
        """创建新会话"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        conv_id = str(uuid.uuid4())
        now = datetime.now()
        
        # 保存到数据库
        db_create_conversation(
            conversation_id=conv_id,
            tenant_id=tenant_id,
            user_id=user_id,
            title=title or "新对话",
            knowledge_base_id=knowledge_base_id
        )
        
        logger.info(f"Created conversation: {conv_id}")
        
        return ConversationInfo(
            id=conv_id,
            title=title or "新对话",
            knowledge_base_id=knowledge_base_id,
            message_count=0,
            created_at=now,
            updated_at=now
        )
    
    def get_conversation(
        self,
        conversation_id: str,
        tenant_id: int = None
    ) -> Optional[ConversationDetail]:
        """获取会话详情"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        # 从数据库获取会话
        conv_data = db_get_conversation(conversation_id, tenant_id)
        if not conv_data:
            return None
        
        # 从数据库获取消息
        db_messages = db_get_messages(conversation_id, tenant_id)
        messages = [
            ChatMessage(
                role=MessageRole(m["role"]),
                content=m["content"],
                metadata=m.get("metadata")
            )
            for m in db_messages
        ]
        
        return ConversationDetail(
            id=conv_data["id"],
            title=conv_data["title"],
            knowledge_base_id=conv_data.get("knowledge_base_id"),
            messages=messages,
            created_at=conv_data["created_at"],
            updated_at=conv_data.get("updated_at")
        )
    
    def list_conversations(
        self,
        tenant_id: int = None,
        user_id: int = None
    ) -> List[ConversationInfo]:
        """列出会话"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        # 从数据库获取会话列表
        conversations = db_list_conversations(tenant_id, user_id)
        return [
            ConversationInfo(
                id=c["id"],
                title=c["title"],
                knowledge_base_id=c.get("knowledge_base_id"),
                message_count=c.get("message_count", 0),
                created_at=c.get("created_at"),
                updated_at=c.get("updated_at")
            )
            for c in conversations
        ]
    
    def delete_conversation(
        self,
        conversation_id: str,
        tenant_id: int = None
    ) -> bool:
        """删除会话"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        success = db_delete_conversation(conversation_id, tenant_id)
        if success:
            logger.info(f"Deleted conversation: {conversation_id}")
        return success
    
    def _add_message(
        self,
        conversation_id: str,
        tenant_id: int,
        role: MessageRole,
        content: str,
        metadata: Optional[Dict[str, Any]] = None
    ):
        """添加消息到会话（保存到数据库）"""
        db_add_message(
            conversation_id=conversation_id,
            tenant_id=tenant_id,
            role=role.value,
            content=content,
            metadata=metadata
        )
        
        # 自动更新标题（使用第一条用户消息）
        if role == MessageRole.USER:
            conv = db_get_conversation(conversation_id, tenant_id)
            if conv and conv.get("title") == "新对话":
                new_title = content[:30] + ("..." if len(content) > 30 else "")
                db_update_conversation_title(conversation_id, tenant_id, new_title)
    
    def _get_history(self, conversation_id: str, tenant_id: int) -> List[ChatMessage]:
        """获取会话历史（从数据库）"""
        db_messages = db_get_messages(conversation_id, tenant_id)
        return [
            ChatMessage(
                role=MessageRole(m["role"]),
                content=m["content"],
                metadata=m.get("metadata")
            )
            for m in db_messages
        ]
    
    # ====== 对话执行 ======
    
    async def chat(
        self,
        request: ChatRequest,
        tenant_id: int = None,
        user_id: int = None
    ) -> ChatResponse:
        """
        执行对话（非流式）
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        # 获取或创建会话
        kb_id = request.get_knowledge_base_id()
        if request.conversation_id:
            conv = self.get_conversation(request.conversation_id, tenant_id)
            if not conv:
                raise BizException(ErrorCode.AI_CHAT_ERROR, "会话不存在")
            conversation_id = request.conversation_id
            knowledge_base_id = conv.knowledge_base_id or kb_id
        else:
            conv = self.create_conversation(
                knowledge_base_id=kb_id,
                tenant_id=tenant_id,
                user_id=user_id
            )
            conversation_id = conv.id
            knowledge_base_id = kb_id

        kb_ids = request.knowledge_base_ids if request.use_rag else None
        if not kb_ids and knowledge_base_id and request.use_rag:
            kb_ids = [knowledge_base_id]
        
        # 获取历史
        history = self._get_history(conversation_id, tenant_id)
        
        # 保存用户消息
        self._add_message(conversation_id, tenant_id, MessageRole.USER, request.message)
        
        # 执行RAG
        response, sources = await self.rag_chain.invoke(
            query=request.message,
            knowledge_base_id=knowledge_base_id if request.use_rag else None,
            knowledge_base_ids=kb_ids,
            history=history,
            use_rag=request.use_rag,
            use_wiki=getattr(request, 'use_wiki', True),
            top_k=request.top_k,
            temperature=request.temperature,
            max_tokens=request.max_tokens,
            tenant_id=tenant_id
        )
        
        # 保存助手消息
        self._add_message(
            conversation_id,
            tenant_id,
            MessageRole.ASSISTANT,
            response.content,
            metadata={"sources": sources, "model": response.model}
        )
        
        return ChatResponse(
            conversation_id=conversation_id,
            message=ChatMessage(
                role=MessageRole.ASSISTANT,
                content=response.content,
                metadata={"model": response.model}
            ),
            sources=sources,
            usage=response.usage
        )
    
    async def chat_stream(
        self,
        request: ChatRequest,
        tenant_id: int = None,
        user_id: int = None
    ) -> AsyncGenerator[str, None]:
        """
        执行对话（流式）
        
        返回SSE格式的字符串
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()
        
        # 获取或创建会话
        kb_id = request.get_knowledge_base_id()
        logger.info(f"Chat stream with knowledge_base_id: {kb_id}, use_rag: {request.use_rag}")
        
        if request.conversation_id:
            conv = self.get_conversation(request.conversation_id, tenant_id)
            if not conv:
                yield self._format_sse(StreamChunk(type="error", content="会话不存在"))
                return
            conversation_id = request.conversation_id
            knowledge_base_id = conv.knowledge_base_id or kb_id
        else:
            conv = self.create_conversation(
                knowledge_base_id=kb_id,
                tenant_id=tenant_id,
                user_id=user_id
            )
            conversation_id = conv.id
            knowledge_base_id = kb_id
            log_audit(
                action=AuditAction.CHAT_STREAM,
                tenant_id=tenant_id,
                user_id=user_id or 0,
                status=AuditStatus.SUCCESS,
                resource=conversation_id,
                request_summary=request.message[:200] if request.message else None,
                event="conversation_created",
            )

        kb_ids = request.knowledge_base_ids if request.use_rag else None
        if not kb_ids and knowledge_base_id and request.use_rag:
            kb_ids = [knowledge_base_id]
        
        # 先返回会话ID
        yield self._format_sse(StreamChunk(
            type="conversation",
            metadata={"conversation_id": conversation_id}
        ))
        
        # 获取历史
        history = self._get_history(conversation_id, tenant_id)
        
        # 保存用户消息
        self._add_message(conversation_id, tenant_id, MessageRole.USER, request.message)
        
        # 流式执行RAG
        full_content = ""
        sources = []
        
        try:
            async for chunk in self.rag_chain.stream(
                query=request.message,
                knowledge_base_id=knowledge_base_id if request.use_rag else None,
                knowledge_base_ids=kb_ids,
                history=history,
                use_rag=request.use_rag,
                use_wiki=getattr(request, 'use_wiki', True),
                top_k=request.top_k,
                temperature=request.temperature,
                max_tokens=request.max_tokens,
                tenant_id=tenant_id
            ):
                if chunk.type == "source":
                    sources.append(chunk.source)
                    log_audit(
                        action=AuditAction.CHAT_STREAM,
                        tenant_id=tenant_id,
                        user_id=user_id or 0,
                        status=AuditStatus.SUCCESS,
                        resource=conversation_id,
                        request_summary=request.message[:200] if request.message else None,
                        event="stream_source",
                        source_count=len(sources),
                    )
                elif chunk.type == "delta":
                    full_content += chunk.content or ""

                yield self._format_sse(chunk)
        except Exception as exc:
            log_audit(
                action=AuditAction.CHAT_STREAM,
                tenant_id=tenant_id,
                user_id=user_id or 0,
                status=AuditStatus.FAILED,
                resource=conversation_id,
                request_summary=request.message[:200] if request.message else None,
                error_message=str(exc),
                event="stream_failed",
                source_count=len(sources),
            )
            raise
        
        # 保存助手消息
        if full_content:
            self._add_message(
                conversation_id,
                tenant_id,
                MessageRole.ASSISTANT,
                full_content,
                metadata={"sources": sources}
            )

        log_audit(
            action=AuditAction.CHAT_STREAM,
            tenant_id=tenant_id,
            user_id=user_id or 0,
            status=AuditStatus.SUCCESS,
            resource=conversation_id,
            request_summary=request.message[:200] if request.message else None,
            response_time_ms=0,
            row_count=len(sources) if sources else 0,
            event="stream_completed",
            source_count=len(sources),
            has_response=bool(full_content),
            knowledge_base_ids=kb_ids or [],
            model_id=request.model_id,
        )
    
    def _format_sse(self, chunk: StreamChunk) -> str:
        """格式化为SSE字符串"""
        data = chunk.model_dump(exclude_none=True)
        return f"data: {__import__('json').dumps(data, ensure_ascii=False)}\n\n"


# 全局服务实例
_chat_service: Optional[ChatService] = None


def get_chat_service() -> ChatService:
    """获取对话服务"""
    global _chat_service
    if _chat_service is None:
        _chat_service = ChatService()
    return _chat_service
