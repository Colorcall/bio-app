"""
统一响应格式模块

与Java后端 CommonResult 保持一致
"""

from typing import TypeVar, Generic, Optional, Any
from pydantic import BaseModel


T = TypeVar("T")


class CommonResult(BaseModel, Generic[T]):
    """
    统一响应格式，与Java CommonResult对齐
    
    {
        "code": 0,        // 0=成功，其他=错误码
        "msg": "",        // 错误消息
        "data": { ... }   // 实际数据
    }
    """
    code: int = 0
    msg: str = ""
    data: Optional[T] = None
    
    model_config = {
        "populate_by_name": True,
    }
    
    def model_dump(self, **kwargs):
        """Override to serialize with aliases by default"""
        kwargs.setdefault("by_alias", True)
        return super().model_dump(**kwargs)
    
    @classmethod
    def success(cls, data: T = None, msg: str = "") -> "CommonResult[T]":
        """成功响应"""
        return cls(code=0, msg=msg, data=data)
    
    @classmethod
    def error(cls, code: int, msg: str, data: T = None) -> "CommonResult[T]":
        """错误响应"""
        return cls(code=code, msg=msg, data=data)


class ErrorCode:
    """
    错误码定义，与Java系统对齐
    
    格式：1_0xx_yyy_zzz
    - 0xx: 模块编号 (040=AI模块)
    - yyy: 功能编号
    - zzz: 错误序号
    """
    # 通用错误码
    SUCCESS = 0
    BAD_REQUEST = 400
    UNAUTHORIZED = 401
    FORBIDDEN = 403
    NOT_FOUND = 404
    TOO_MANY_REQUESTS = 429
    INTERNAL_ERROR = 500
    SERVICE_UNAVAILABLE = 503
    
    # AI模块错误码 (1_040_xxx_xxx)
    # 认证相关 (001)
    AI_TOKEN_INVALID = 1_040_001_001
    AI_TOKEN_EXPIRED = 1_040_001_002
    AI_TENANT_NOT_FOUND = 1_040_001_003
    
    # 知识库相关 (002)
    AI_KNOWLEDGE_NOT_FOUND = 1_040_002_001
    AI_KNOWLEDGE_CREATE_FAILED = 1_040_002_002
    AI_DOCUMENT_PARSE_FAILED = 1_040_002_003
    AI_DOCUMENT_TOO_LARGE = 1_040_002_004
    AI_DOCUMENT_TYPE_NOT_ALLOWED = 1_040_002_005
    
    # 对话相关 (003)
    AI_CHAT_FAILED = 1_040_003_001
    AI_CHAT_CONTEXT_TOO_LONG = 1_040_003_002
    AI_MODEL_UNAVAILABLE = 1_040_003_003
    
    # 分析相关 (004)
    AI_ANALYSIS_FAILED = 1_040_004_001
    AI_ANALYSIS_ERROR = AI_ANALYSIS_FAILED
    AI_JAVA_API_ERROR = 1_040_004_002
    
    # 报告相关 (005)
    AI_REPORT_GENERATE_FAILED = 1_040_005_001
    
    # 数据源相关 (006)
    AI_DATASOURCE_NOT_FOUND = 1_040_006_001
    AI_DATASOURCE_CONNECTION_FAILED = 1_040_006_002
    AI_DATASOURCE_SCHEMA_FAILED = 1_040_006_003
    
    # Text-to-SQL相关 (007)
    AI_SQL_GENERATE_FAILED = 1_040_007_001
    AI_SQL_VALIDATION_FAILED = 1_040_007_002
    AI_SQL_EXECUTION_FAILED = 1_040_007_003
    AI_SQL_UNSUPPORTED_QUERY = 1_040_007_004
    
    # 工作流相关 (008)
    AI_WORKFLOW_NOT_FOUND = 1_040_008_001
    AI_WORKFLOW_NOT_ACTIVE = 1_040_008_002
    AI_WORKFLOW_EXECUTION_FAILED = 1_040_008_003
    AI_WORKFLOW_NODE_ERROR = 1_040_008_004
    AI_WORKFLOW_TOOL_ERROR = 1_040_008_005
    AI_WORKFLOW_TIMEOUT = 1_040_008_006

    # Wiki相关 (009)
    AI_WIKI_DISABLED = 1_040_009_001
    AI_WIKI_PAGE_NOT_FOUND = 1_040_009_002
    AI_WIKI_INGEST_FAILED = 1_040_009_003
    AI_WIKI_QUERY_FAILED = 1_040_009_004
    AI_WIKI_LINT_FAILED = 1_040_009_005


# 错误码消息映射
ERROR_MESSAGES = {
    ErrorCode.SUCCESS: "成功",
    ErrorCode.BAD_REQUEST: "请求参数错误",
    ErrorCode.UNAUTHORIZED: "未授权",
    ErrorCode.FORBIDDEN: "禁止访问",
    ErrorCode.NOT_FOUND: "资源不存在",
    ErrorCode.TOO_MANY_REQUESTS: "请求过于频繁",
    ErrorCode.INTERNAL_ERROR: "服务器内部错误",
    ErrorCode.SERVICE_UNAVAILABLE: "服务暂不可用",
    
    ErrorCode.AI_TOKEN_INVALID: "Token无效",
    ErrorCode.AI_TOKEN_EXPIRED: "Token已过期",
    ErrorCode.AI_TENANT_NOT_FOUND: "租户不存在",
    
    ErrorCode.AI_KNOWLEDGE_NOT_FOUND: "知识库不存在",
    ErrorCode.AI_KNOWLEDGE_CREATE_FAILED: "创建知识库失败",
    ErrorCode.AI_DOCUMENT_PARSE_FAILED: "文档解析失败",
    ErrorCode.AI_DOCUMENT_TOO_LARGE: "文档大小超出限制",
    ErrorCode.AI_DOCUMENT_TYPE_NOT_ALLOWED: "不支持的文档类型",
    
    ErrorCode.AI_CHAT_FAILED: "对话失败",
    ErrorCode.AI_CHAT_CONTEXT_TOO_LONG: "对话上下文过长",
    ErrorCode.AI_MODEL_UNAVAILABLE: "模型暂不可用",
    
    ErrorCode.AI_ANALYSIS_FAILED: "数据分析失败",
    ErrorCode.AI_ANALYSIS_ERROR: "数据分析失败",
    ErrorCode.AI_JAVA_API_ERROR: "Java API调用失败",
    
    ErrorCode.AI_REPORT_GENERATE_FAILED: "报告生成失败",
    
    ErrorCode.AI_DATASOURCE_NOT_FOUND: "数据源不存在",
    ErrorCode.AI_DATASOURCE_CONNECTION_FAILED: "数据源连接失败",
    ErrorCode.AI_DATASOURCE_SCHEMA_FAILED: "获取数据库Schema失败",
    
    ErrorCode.AI_SQL_GENERATE_FAILED: "SQL生成失败",
    ErrorCode.AI_SQL_VALIDATION_FAILED: "SQL安全校验失败",
    ErrorCode.AI_SQL_EXECUTION_FAILED: "SQL执行失败",
    ErrorCode.AI_SQL_UNSUPPORTED_QUERY: "不支持的查询类型",
    
    ErrorCode.AI_WORKFLOW_NOT_FOUND: "工作流不存在",
    ErrorCode.AI_WORKFLOW_NOT_ACTIVE: "工作流未激活",
    ErrorCode.AI_WORKFLOW_EXECUTION_FAILED: "工作流执行失败",
    ErrorCode.AI_WORKFLOW_NODE_ERROR: "工作流节点执行错误",
    ErrorCode.AI_WORKFLOW_TOOL_ERROR: "工作流工具调用失败",
    ErrorCode.AI_WORKFLOW_TIMEOUT: "工作流执行超时",

    ErrorCode.AI_WIKI_DISABLED: "Wiki模块未启用",
    ErrorCode.AI_WIKI_PAGE_NOT_FOUND: "Wiki页面不存在",
    ErrorCode.AI_WIKI_INGEST_FAILED: "Wiki摄入失败",
    ErrorCode.AI_WIKI_QUERY_FAILED: "Wiki查询失败",
    ErrorCode.AI_WIKI_LINT_FAILED: "Wiki维护检查失败",
}


def get_error_message(code: int) -> str:
    """获取错误码对应的消息"""
    return ERROR_MESSAGES.get(code, "未知错误")
