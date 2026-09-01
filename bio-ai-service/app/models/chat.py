"""
对话数据模型

定义对话、消息等数据结构
"""

from datetime import datetime
from typing import Optional, List, Dict, Any
from enum import Enum
from pydantic import BaseModel, Field


class MessageRole(str, Enum):
    """消息角色"""
    SYSTEM = "system"
    USER = "user"
    ASSISTANT = "assistant"


class ChatMessage(BaseModel):
    """聊天消息"""
    role: MessageRole
    content: str
    metadata: Optional[Dict[str, Any]] = None


class ChatRequest(BaseModel):
    """聊天请求"""
    message: str = Field(..., min_length=1, max_length=4000, description="用户消息")
    knowledge_base_id: Optional[str] = Field(None, description="知识库ID（用于RAG）", alias="knowledgeBaseId")
    knowledge_base_ids: Optional[List[str]] = Field(None, description="知识库ID列表（前端格式）", alias="knowledgeBaseIds")
    conversation_id: Optional[str] = Field(None, description="会话ID（用于多轮对话）", alias="conversationId")
    model_id: Optional[str] = Field(None, description="模型ID", alias="modelId")
    stream: bool = Field(default=True, description="是否流式返回")
    
    # RAG参数
    use_rag: bool = Field(default=True, description="是否使用RAG", alias="useRag")
    use_wiki: bool = Field(default=True, description="是否启用 Wiki 百科检索", alias="useWiki")
    enable_context: bool = Field(default=True, description="是否启用上下文", alias="enableContext")
    top_k: int = Field(default=3, ge=1, le=10, description="检索文档数量", alias="topK")
    
    # 模型参数
    temperature: float = Field(default=0.7, ge=0, le=2, description="生成温度")
    max_tokens: int = Field(default=2048, ge=100, le=8192, description="最大生成长度", alias="maxTokens")
    
    class Config:
        populate_by_name = True  # 允许使用字段名或别名
    
    def get_knowledge_base_id(self) -> Optional[str]:
        """获取知识库ID（优先使用knowledge_base_ids的第一个）"""
        if self.knowledge_base_ids and len(self.knowledge_base_ids) > 0:
            return self.knowledge_base_ids[0]
        return self.knowledge_base_id


class ChatResponse(BaseModel):
    """聊天响应（非流式）"""
    conversation_id: str
    message: ChatMessage
    sources: List[Dict[str, Any]] = []  # RAG来源
    usage: Optional[Dict[str, Any]] = None  # token使用量（可包含嵌套dict）


class StreamChunk(BaseModel):
    """流式响应块"""
    type: str  # delta, source, done, error
    content: Optional[str] = None
    source: Optional[Dict[str, Any]] = None
    metadata: Optional[Dict[str, Any]] = None


class ConversationInfo(BaseModel):
    """会话信息"""
    id: str
    title: Optional[str] = None
    knowledge_base_id: Optional[str] = Field(None, alias="knowledgeBaseId")
    message_count: int = Field(0, alias="messageCount")
    created_at: Optional[datetime] = Field(None, alias="createdAt")
    updated_at: Optional[datetime] = Field(None, alias="updatedAt")
    
    class Config:
        populate_by_name = True
        by_alias = True  # 序列化时使用别名(camelCase)
        json_encoders = {
            datetime: lambda v: v.isoformat() if v else None
        }


class ConversationDetail(BaseModel):
    """会话详情"""
    id: str
    title: Optional[str] = None
    knowledge_base_id: Optional[str] = Field(None, alias="knowledgeBaseId")
    messages: List[ChatMessage] = []
    created_at: Optional[datetime] = Field(None, alias="createdAt")
    updated_at: Optional[datetime] = Field(None, alias="updatedAt")
    
    class Config:
        populate_by_name = True
        by_alias = True  # 序列化时使用别名(camelCase)
        json_encoders = {
            datetime: lambda v: v.isoformat() if v else None
        }
