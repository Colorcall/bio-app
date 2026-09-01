"""
知识库数据模型

定义知识库、文档、分块等数据结构
"""

from datetime import datetime
from typing import Optional, List, Dict, Any
from enum import Enum
from pydantic import BaseModel, Field


class DocumentStatus(str, Enum):
    """文档状态"""
    PENDING = "pending"           # 待处理
    PROCESSING = "processing"     # 处理中
    COMPLETED = "completed"       # 已完成
    FAILED = "failed"             # 失败


class DocumentType(str, Enum):
    """文档类型"""
    PDF = "pdf"
    DOCX = "docx"
    DOC = "doc"
    XLSX = "xlsx"
    XLS = "xls"
    TXT = "txt"
    MD = "md"
    CSV = "csv"


# ====== 请求模型 ======

class KnowledgeBaseCreate(BaseModel):
    """创建知识库请求"""
    name: str = Field(..., min_length=1, max_length=100, description="知识库名称")
    description: Optional[str] = Field(None, max_length=500, description="知识库描述")
    
    class Config:
        json_schema_extra = {
            "example": {
                "name": "生物多样性知识库",
                "description": "包含物种信息、生态数据等"
            }
        }


class KnowledgeBaseUpdate(BaseModel):
    """更新知识库请求"""
    name: Optional[str] = Field(None, min_length=1, max_length=100)
    description: Optional[str] = Field(None, max_length=500)


class DocumentUploadResponse(BaseModel):
    """文档上传响应"""
    document_id: str
    filename: str
    status: DocumentStatus
    message: str


class KnowledgeQuery(BaseModel):
    """知识库查询请求"""
    query: str = Field(..., min_length=1, max_length=2000, description="查询内容")
    knowledge_base_id: Optional[str] = Field(None, description="限定知识库ID", alias="knowledgeBaseId")
    top_k: int = Field(default=5, ge=1, le=20, description="返回结果数量", alias="topK")
    score_threshold: float = Field(default=0.5, ge=0, le=1, description="相似度阈值", alias="scoreThreshold")
    
    class Config:
        populate_by_name = True  # 允许使用字段名或别名


# ====== 响应模型 ======

class KnowledgeBaseConfig(BaseModel):
    """知识库配置"""
    chunkSize: int = 500
    chunkOverlap: int = 50
    topK: int = 5
    scoreThreshold: float = 0.5


class KnowledgeBaseInfo(BaseModel):
    """知识库信息"""
    id: str
    tenant_id: int
    name: str
    description: Optional[str] = None
    embeddingModel: str = "text-embedding-v3"
    documentCount: int = 0
    vectorCount: int = 0
    status: str = "ready"
    config: KnowledgeBaseConfig = KnowledgeBaseConfig()
    createdAt: Optional[str] = None
    updatedAt: Optional[str] = None
    
    class Config:
        # 允许从字典创建时使用别名
        populate_by_name = True


class DocumentInfo(BaseModel):
    """文档信息"""
    id: str
    knowledge_base_id: str
    filename: str
    file_type: DocumentType
    file_size: int  # bytes
    status: DocumentStatus
    chunk_count: int = 0
    error_message: Optional[str] = None
    created_at: datetime
    processed_at: Optional[datetime] = None


class ChunkInfo(BaseModel):
    """分块信息"""
    id: str
    document_id: str
    content: str
    chunk_index: int
    metadata: Dict[str, Any] = {}


class SearchResult(BaseModel):
    """搜索结果"""
    chunk_id: str
    document_id: str
    knowledge_base_id: str
    content: str
    score: float
    metadata: Dict[str, Any] = {}


class SearchResponse(BaseModel):
    """搜索响应"""
    query: str
    results: List[SearchResult]
    total: int


# ====== 内部模型 ======

class DocumentChunk(BaseModel):
    """文档分块（内部使用）"""
    content: str
    chunk_index: int
    metadata: Dict[str, Any] = {}
    
    # 向量（嵌入后填充）
    embedding: Optional[List[float]] = None


class ProcessingTask(BaseModel):
    """处理任务（内部使用）"""
    task_id: str
    document_id: str
    knowledge_base_id: str
    tenant_id: int
    user_id: int
    file_path: str
    file_type: DocumentType
    status: DocumentStatus = DocumentStatus.PENDING
    created_at: datetime = Field(default_factory=datetime.now)
