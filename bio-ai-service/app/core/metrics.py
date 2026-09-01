"""
Prometheus指标模块

提供请求计数、延迟、错误率等监控指标
"""

import time
from functools import wraps
from typing import Callable

from prometheus_client import Counter, Histogram, Gauge, Info, generate_latest, CONTENT_TYPE_LATEST
from fastapi import APIRouter, Response


# ====== 指标定义 ======

# 请求计数器
REQUEST_COUNT = Counter(
    "bio_ai_requests_total",
    "Total number of requests",
    ["method", "endpoint", "status_code"]
)

# 请求延迟直方图
REQUEST_LATENCY = Histogram(
    "bio_ai_request_duration_seconds",
    "Request duration in seconds",
    ["method", "endpoint"],
    buckets=(0.01, 0.05, 0.1, 0.25, 0.5, 1.0, 2.5, 5.0, 10.0)
)

# 错误计数器
ERROR_COUNT = Counter(
    "bio_ai_errors_total",
    "Total number of errors",
    ["type", "endpoint"]
)

# 活跃请求数
ACTIVE_REQUESTS = Gauge(
    "bio_ai_active_requests",
    "Number of active requests",
    ["endpoint"]
)

# LLM调用指标
LLM_REQUEST_COUNT = Counter(
    "bio_ai_llm_requests_total",
    "Total number of LLM API calls",
    ["provider", "model", "status"]
)

LLM_LATENCY = Histogram(
    "bio_ai_llm_request_duration_seconds",
    "LLM API call duration in seconds",
    ["provider", "model"],
    buckets=(0.5, 1.0, 2.0, 5.0, 10.0, 30.0, 60.0)
)

LLM_TOKENS = Counter(
    "bio_ai_llm_tokens_total",
    "Total number of tokens used",
    ["provider", "model", "type"]  # type: prompt/completion
)

# Java API调用指标
JAVA_API_COUNT = Counter(
    "bio_ai_java_api_requests_total",
    "Total number of Java API calls",
    ["endpoint", "status"]
)

JAVA_API_LATENCY = Histogram(
    "bio_ai_java_api_duration_seconds",
    "Java API call duration in seconds",
    ["endpoint"],
    buckets=(0.01, 0.05, 0.1, 0.25, 0.5, 1.0, 2.5)
)

# 向量库指标
VECTOR_QUERY_COUNT = Counter(
    "bio_ai_vector_queries_total",
    "Total number of vector queries",
    ["collection", "status"]
)

VECTOR_QUERY_LATENCY = Histogram(
    "bio_ai_vector_query_duration_seconds",
    "Vector query duration in seconds",
    ["collection"],
    buckets=(0.01, 0.05, 0.1, 0.25, 0.5, 1.0)
)

# 服务信息
SERVICE_INFO = Info(
    "bio_ai_service",
    "Service information"
)

# ====== BI Analysis Metrics (Phase 3) ======

# BI分析请求计数
BI_ANALYZE_COUNT = Counter(
    "bio_ai_bi_analyze_total",
    "Total number of BI analyze requests",
    ["datasource", "status", "chart_type"]
)

# BI分析延迟直方图
BI_ANALYZE_LATENCY = Histogram(
    "bio_ai_bi_analyze_duration_seconds",
    "BI analyze request duration in seconds",
    ["stage"],  # schema_link, sql_gen, sql_exec, bi_gen
    buckets=(0.1, 0.5, 1.0, 2.0, 5.0, 10.0, 30.0)
)

# SQL生成指标
SQL_GEN_COUNT = Counter(
    "bio_ai_sql_gen_total",
    "Total number of SQL generation attempts",
    ["status", "has_union"]
)

# Schema Linking指标
SCHEMA_LINK_COUNT = Counter(
    "bio_ai_schema_link_total",
    "Total number of schema linking operations",
    ["method"]  # keyword, fallback
)

SCHEMA_LINK_TABLES = Histogram(
    "bio_ai_schema_link_tables",
    "Number of tables after schema linking",
    buckets=(1, 3, 5, 10, 15, 20, 50)
)

# 权限注入指标
PERMISSION_INJECT_COUNT = Counter(
    "bio_ai_permission_inject_total",
    "Total number of permission injection operations",
    ["status", "is_admin"]
)

# ====== DataTalk Metrics (Phase 7) ======

# DataTalk查询计数（按查询意图分类）
DATATALK_QUERY_COUNT = Counter(
    "bio_ai_datatalk_queries_total",
    "Total number of DataTalk queries by intent",
    ["intent", "status"]  # intent: trend/comparison/distribution/ranking/kpi/unknown
)

# DataTalk响应时间分布
DATATALK_RESPONSE_TIME = Histogram(
    "bio_ai_datatalk_response_seconds",
    "DataTalk query response time distribution",
    ["intent"],
    buckets=(0.5, 1.0, 2.0, 3.0, 5.0, 10.0, 20.0, 30.0)
)

# 趋势分析指标
TREND_ANALYSIS_COUNT = Counter(
    "bio_ai_trend_analysis_total",
    "Total number of trend analysis requests",
    ["granularity", "compare_type", "status"]
)

# 报告生成指标
REPORT_GEN_COUNT = Counter(
    "bio_ai_report_gen_total",
    "Total number of report generation requests",
    ["template_id", "status"]
)

# 异常检测指标
ANOMALY_DETECTED = Counter(
    "bio_ai_anomalies_detected_total",
    "Total number of anomalies detected in trend analysis",
    ["severity"]  # low/medium/high
)


# ====== Connection Pool Metrics (Phase 2) ======

DB_POOL_SIZE = Gauge(
    "bio_ai_db_pool_size",
    "SQLAlchemy connection pool size",
    ["pool_name"]
)

DB_POOL_CHECKED_IN = Gauge(
    "bio_ai_db_pool_checked_in",
    "SQLAlchemy connections currently checked in (idle)",
    ["pool_name"]
)

DB_POOL_CHECKED_OUT = Gauge(
    "bio_ai_db_pool_checked_out",
    "SQLAlchemy connections currently checked out (in use)",
    ["pool_name"]
)

DB_POOL_OVERFLOW = Gauge(
    "bio_ai_db_pool_overflow",
    "SQLAlchemy connection pool overflow count",
    ["pool_name"]
)

# Qdrant fallback metric
QDRANT_FALLBACK_TOTAL = Counter(
    "bio_ai_qdrant_fallback_total",
    "Times RAG fell back to LLM-only due to Qdrant issues",
    ["reason"]  # unreachable, collection_missing
)

# Rate limiter backend metric
RATE_LIMIT_BACKEND = Counter(
    "bio_ai_ratelimit_backend_total",
    "Rate limit checks by backend type",
    ["backend"]  # redis, memory
)


# ====== 辅助函数 ======

def collect_pool_stats(engine, pool_name: str = "bio_ai"):
    """Collect SQLAlchemy pool statistics into Prometheus gauges."""
    try:
        pool = engine.pool
        DB_POOL_SIZE.labels(pool_name=pool_name).set(pool.size())
        DB_POOL_CHECKED_IN.labels(pool_name=pool_name).set(pool.checkedin())
        DB_POOL_CHECKED_OUT.labels(pool_name=pool_name).set(pool.checkedout())
        DB_POOL_OVERFLOW.labels(pool_name=pool_name).set(pool.overflow())
    except Exception:
        pass  # pool may not support all methods (e.g. NullPool)


def init_metrics():
    """初始化指标"""
    SERVICE_INFO.info({
        "version": "1.0.0",
        "service": "bio-ai-service"
    })


def track_request(method: str, endpoint: str, status_code: int, duration: float):
    """记录请求指标"""
    REQUEST_COUNT.labels(method=method, endpoint=endpoint, status_code=status_code).inc()
    REQUEST_LATENCY.labels(method=method, endpoint=endpoint).observe(duration)


def track_error(error_type: str, endpoint: str):
    """记录错误指标"""
    ERROR_COUNT.labels(type=error_type, endpoint=endpoint).inc()


def track_llm_call(provider: str, model: str, status: str, duration: float, 
                   prompt_tokens: int = 0, completion_tokens: int = 0):
    """记录LLM调用指标"""
    LLM_REQUEST_COUNT.labels(provider=provider, model=model, status=status).inc()
    LLM_LATENCY.labels(provider=provider, model=model).observe(duration)
    if prompt_tokens > 0:
        LLM_TOKENS.labels(provider=provider, model=model, type="prompt").inc(prompt_tokens)
    if completion_tokens > 0:
        LLM_TOKENS.labels(provider=provider, model=model, type="completion").inc(completion_tokens)


def track_java_api(endpoint: str, status: str, duration: float):
    """记录Java API调用指标"""
    JAVA_API_COUNT.labels(endpoint=endpoint, status=status).inc()
    JAVA_API_LATENCY.labels(endpoint=endpoint).observe(duration)


def track_vector_query(collection: str, status: str, duration: float):
    """记录向量查询指标"""
    VECTOR_QUERY_COUNT.labels(collection=collection, status=status).inc()
    VECTOR_QUERY_LATENCY.labels(collection=collection).observe(duration)


def track_bi_analyze(datasource: str, status: str, chart_type: str = "unknown"):
    """记录BI分析请求"""
    BI_ANALYZE_COUNT.labels(datasource=datasource, status=status, chart_type=chart_type).inc()


def track_bi_stage(stage: str, duration: float):
    """记录BI分析各阶段延迟"""
    BI_ANALYZE_LATENCY.labels(stage=stage).observe(duration)


def track_sql_gen(status: str, has_union: bool = False):
    """记录SQL生成"""
    SQL_GEN_COUNT.labels(status=status, has_union=str(has_union).lower()).inc()


def track_schema_link(method: str, table_count: int):
    """记录Schema Linking"""
    SCHEMA_LINK_COUNT.labels(method=method).inc()
    SCHEMA_LINK_TABLES.observe(table_count)


def track_permission_inject(status: str, is_admin: bool):
    """记录权限注入"""
    PERMISSION_INJECT_COUNT.labels(status=status, is_admin=str(is_admin).lower()).inc()


def track_datatalk_query(intent: str, status: str, duration: float):
    """记录DataTalk查询"""
    DATATALK_QUERY_COUNT.labels(intent=intent, status=status).inc()
    DATATALK_RESPONSE_TIME.labels(intent=intent).observe(duration)


def track_trend_analysis(granularity: str, compare_type: str, status: str):
    """记录趋势分析"""
    TREND_ANALYSIS_COUNT.labels(
        granularity=granularity, 
        compare_type=compare_type, 
        status=status
    ).inc()


def track_report_gen(template_id: str, status: str):
    """记录报告生成"""
    REPORT_GEN_COUNT.labels(template_id=template_id, status=status).inc()


def track_anomaly(severity: str, count: int = 1):
    """记录异常检测"""
    ANOMALY_DETECTED.labels(severity=severity).inc(count)


# ====== 装饰器 ======

def timed(metric_name: str = None):
    """
    计时装饰器
    
    自动记录函数执行时间到日志
    """
    def decorator(func: Callable):
        @wraps(func)
        async def async_wrapper(*args, **kwargs):
            start = time.perf_counter()
            try:
                result = await func(*args, **kwargs)
                return result
            finally:
                duration = time.perf_counter() - start
                import logging
                logger = logging.getLogger(func.__module__)
                logger.debug(f"{metric_name or func.__name__} took {duration:.3f}s")
        
        @wraps(func)
        def sync_wrapper(*args, **kwargs):
            start = time.perf_counter()
            try:
                result = func(*args, **kwargs)
                return result
            finally:
                duration = time.perf_counter() - start
                import logging
                logger = logging.getLogger(func.__module__)
                logger.debug(f"{metric_name or func.__name__} took {duration:.3f}s")
        
        if asyncio_iscoroutinefunction(func):
            return async_wrapper
        return sync_wrapper
    return decorator


def asyncio_iscoroutinefunction(func):
    """检查是否为异步函数"""
    import asyncio
    return asyncio.iscoroutinefunction(func)


# ====== 路由 ======

router = APIRouter()


@router.get("/metrics")
async def metrics():
    """Prometheus指标端点"""
    return Response(
        content=generate_latest(),
        media_type=CONTENT_TYPE_LATEST
    )


@router.get("/audit-logs")
async def get_audit_logs(
    tenant_id: int = None,
    user_id: int = None,
    action: str = None,
    status: str = None,
    limit: int = 100,
    offset: int = 0
):
    """
    查询审计日志
    
    Returns recent audit log entries with optional filters.
    """
    from app.core.audit import query_audit_logs, AuditAction, AuditStatus
    
    action_enum = None
    if action:
        try:
            action_enum = AuditAction(action)
        except ValueError:
            pass
    
    status_enum = None
    if status:
        try:
            status_enum = AuditStatus(status)
        except ValueError:
            pass
    
    logs = query_audit_logs(
        tenant_id=tenant_id,
        user_id=user_id,
        action=action_enum,
        status=status_enum,
        limit=limit,
        offset=offset
    )
    
    return {"code": 0, "msg": "", "data": logs}


@router.get("/audit-stats")
async def get_audit_stats(tenant_id: int = None):
    """
    获取审计统计信息
    
    Returns aggregated statistics for audit logs.
    """
    from app.core.audit import get_audit_stats
    from datetime import datetime, timedelta
    
    # Last 24 hours stats
    from_time = datetime.now() - timedelta(hours=24)
    stats = get_audit_stats(tenant_id=tenant_id, from_time=from_time)
    
    return {"code": 0, "msg": "", "data": stats}
