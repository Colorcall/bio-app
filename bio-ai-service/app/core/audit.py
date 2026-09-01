"""
Audit Logging Module for DataTalk Operations

Provides structured audit logging for compliance and debugging.
Logs are stored in-memory and can be queried via API.
"""

import uuid
from datetime import datetime
from typing import Optional, List, Dict, Any
from enum import Enum
from dataclasses import dataclass, field, asdict
from collections import deque

from app.core.logging import get_logger

logger = get_logger(__name__)

# In-memory audit log storage (max 10000 entries)
_audit_logs: deque = deque(maxlen=10000)

_audit_table_ready: bool = False


class AuditAction(str, Enum):
    """审计操作类型"""
    # DataTalk operations
    DATA_CHAT_QUERY = "data_chat.query"
    DATA_CHAT_ANALYZE = "data_chat.analyze"
    SQL_EXECUTE = "sql.execute"
    SQL_GENERATE = "sql.generate"
    PERMISSION_CHECK = "permission.check"
    
    # Analysis operations
    TREND_ANALYSIS = "analysis.trend"
    QUICK_ANALYSIS = "analysis.quick"
    REPORT_GENERATE = "report.generate"
    
    # Template operations
    TEMPLATE_CREATE = "template.create"
    TEMPLATE_UPDATE = "template.update"
    TEMPLATE_DELETE = "template.delete"
    
    # Knowledge operations
    KNOWLEDGE_SEARCH = "knowledge.search"
    DOCUMENT_UPLOAD = "document.upload"

    # Chat streaming
    CHAT_STREAM = "chat.stream"

    # Model routing
    MODEL_ROUTING = "model.routing"


class AuditStatus(str, Enum):
    """审计状态"""
    SUCCESS = "success"
    FAILED = "failed"
    DENIED = "denied"


@dataclass
class AuditEntry:
    """审计日志条目"""
    id: str = field(default_factory=lambda: uuid.uuid4().hex[:16])
    timestamp: datetime = field(default_factory=datetime.now)
    
    # User context
    tenant_id: int = 0
    user_id: int = 0
    
    # Action details
    action: AuditAction = AuditAction.DATA_CHAT_QUERY
    status: AuditStatus = AuditStatus.SUCCESS
    
    # Request info
    resource: Optional[str] = None  # e.g., datasource_id, template_id
    request_summary: Optional[str] = None  # e.g., truncated question
    
    # Response info
    response_time_ms: int = 0
    row_count: Optional[int] = None
    error_message: Optional[str] = None
    
    # Trace context (Phase 3)
    trace_id: Optional[str] = None
    
    # Additional metadata
    metadata: Dict[str, Any] = field(default_factory=dict)
    
    def to_dict(self) -> Dict[str, Any]:
        """Convert to dictionary"""
        d = asdict(self)
        d['timestamp'] = self.timestamp.isoformat()
        d['action'] = self.action.value
        d['status'] = self.status.value
        return d


def log_audit(
    action: AuditAction,
    tenant_id: int,
    user_id: int,
    status: AuditStatus = AuditStatus.SUCCESS,
    resource: Optional[str] = None,
    request_summary: Optional[str] = None,
    response_time_ms: int = 0,
    row_count: Optional[int] = None,
    error_message: Optional[str] = None,
    **metadata
) -> AuditEntry:
    """
    记录审计日志
    
    Args:
        action: 操作类型
        tenant_id: 租户ID
        user_id: 用户ID
        status: 操作状态
        resource: 资源标识
        request_summary: 请求摘要
        response_time_ms: 响应时间
        row_count: 返回行数
        error_message: 错误信息
        **metadata: 额外元数据
    
    Returns:
        AuditEntry: 审计日志条目
    """
    # Phase 3: Auto-inject trace_id from context
    from app.core.logging import TraceContext
    trace_id = TraceContext.get_trace_id()
    
    entry = AuditEntry(
        tenant_id=tenant_id,
        user_id=user_id,
        action=action,
        status=status,
        resource=resource,
        request_summary=request_summary[:200] if request_summary else None,
        response_time_ms=response_time_ms,
        row_count=row_count,
        error_message=error_message[:500] if error_message else None,
        trace_id=trace_id,
        metadata=metadata
    )
    
    _audit_logs.append(entry)

    # Best-effort DB persistence (Phase 5)
    global _audit_table_ready
    try:
        from app.api.v1.db_service import db_ensure_audit_log_table, db_save_audit_log
        if not _audit_table_ready:
            db_ensure_audit_log_table()
            _audit_table_ready = True

        db_save_audit_log(
            audit_id=entry.id,
            tenant_id=entry.tenant_id,
            user_id=entry.user_id,
            action=entry.action.value,
            status=entry.status.value,
            resource=entry.resource,
            request_summary=entry.request_summary,
            response_time_ms=entry.response_time_ms,
            row_count=entry.row_count,
            error_message=entry.error_message,
            metadata=entry.metadata,
        )
    except Exception as e:
        # Never block business flow on audit persistence errors
        logger.warning(f"Audit DB persistence failed (best-effort): {e}")
    
    # Also log to structured logger
    log_level = "info" if status == AuditStatus.SUCCESS else "warning"
    getattr(logger, log_level)(
        f"[AUDIT] {action.value} | tenant={tenant_id} user={user_id} | "
        f"trace={trace_id} | status={status.value} | resource={resource} | "
        f"time={response_time_ms}ms"
    )
    
    return entry


def query_audit_logs(
    tenant_id: Optional[int] = None,
    user_id: Optional[int] = None,
    action: Optional[AuditAction] = None,
    status: Optional[AuditStatus] = None,
    from_time: Optional[datetime] = None,
    to_time: Optional[datetime] = None,
    limit: int = 100,
    offset: int = 0
) -> List[Dict[str, Any]]:
    """
    查询审计日志
    
    Args:
        tenant_id: 租户ID过滤
        user_id: 用户ID过滤
        action: 操作类型过滤
        status: 状态过滤
        from_time: 开始时间
        to_time: 结束时间
        limit: 返回数量限制
        offset: 偏移量
    
    Returns:
        List of audit entries
    """
    results = []
    
    for entry in reversed(_audit_logs):  # Most recent first
        # Apply filters
        if tenant_id is not None and entry.tenant_id != tenant_id:
            continue
        if user_id is not None and entry.user_id != user_id:
            continue
        if action is not None and entry.action != action:
            continue
        if status is not None and entry.status != status:
            continue
        if from_time is not None and entry.timestamp < from_time:
            continue
        if to_time is not None and entry.timestamp > to_time:
            continue
        
        results.append(entry.to_dict())
        
        if len(results) >= offset + limit:
            break
    
    return results[offset:offset + limit]


def get_audit_stats(
    tenant_id: Optional[int] = None,
    from_time: Optional[datetime] = None
) -> Dict[str, Any]:
    """
    获取审计统计信息
    
    Returns:
        统计数据
    """
    from collections import Counter
    
    action_counts = Counter()
    status_counts = Counter()
    total_time_ms = 0
    count = 0
    
    for entry in _audit_logs:
        if tenant_id is not None and entry.tenant_id != tenant_id:
            continue
        if from_time is not None and entry.timestamp < from_time:
            continue
        
        action_counts[entry.action.value] += 1
        status_counts[entry.status.value] += 1
        total_time_ms += entry.response_time_ms
        count += 1
    
    return {
        "total_entries": count,
        "by_action": dict(action_counts),
        "by_status": dict(status_counts),
        "avg_response_time_ms": round(total_time_ms / count, 2) if count > 0 else 0,
        "success_rate": round(status_counts.get("success", 0) / count * 100, 2) if count > 0 else 0
    }


# Convenience functions for common audit actions

def audit_data_chat(
    tenant_id: int,
    user_id: int,
    datasource_id: str,
    question: str,
    sql: Optional[str],
    status: AuditStatus,
    response_time_ms: int,
    row_count: Optional[int] = None,
    error: Optional[str] = None
):
    """记录DataTalk对话审计"""
    return log_audit(
        action=AuditAction.DATA_CHAT_QUERY,
        tenant_id=tenant_id,
        user_id=user_id,
        status=status,
        resource=datasource_id,
        request_summary=question,
        response_time_ms=response_time_ms,
        row_count=row_count,
        error_message=error,
        sql=sql[:500] if sql else None
    )


def audit_bi_analyze(
    tenant_id: int,
    user_id: int,
    datasource_id: str,
    question: str,
    intent: str,
    chart_type: str,
    status: AuditStatus,
    response_time_ms: int,
    row_count: Optional[int] = None,
    error: Optional[str] = None
):
    """记录BI分析审计"""
    return log_audit(
        action=AuditAction.DATA_CHAT_ANALYZE,
        tenant_id=tenant_id,
        user_id=user_id,
        status=status,
        resource=datasource_id,
        request_summary=question,
        response_time_ms=response_time_ms,
        row_count=row_count,
        error_message=error,
        intent=intent,
        chart_type=chart_type
    )


def audit_trend_analysis(
    tenant_id: int,
    user_id: int,
    metric: str,
    granularity: str,
    status: AuditStatus,
    response_time_ms: int,
    data_points: int = 0,
    anomalies: int = 0,
    error: Optional[str] = None
):
    """记录趋势分析审计"""
    return log_audit(
        action=AuditAction.TREND_ANALYSIS,
        tenant_id=tenant_id,
        user_id=user_id,
        status=status,
        resource=metric,
        request_summary=f"Trend analysis: {metric} by {granularity}",
        response_time_ms=response_time_ms,
        error_message=error,
        granularity=granularity,
        data_points=data_points,
        anomalies_detected=anomalies
    )


def audit_report_generate(
    tenant_id: int,
    user_id: int,
    template_id: str,
    report_title: str,
    status: AuditStatus,
    response_time_ms: int,
    error: Optional[str] = None
):
    """记录报告生成审计"""
    return log_audit(
        action=AuditAction.REPORT_GENERATE,
        tenant_id=tenant_id,
        user_id=user_id,
        status=status,
        resource=template_id,
        request_summary=report_title,
        response_time_ms=response_time_ms,
        error_message=error
    )
