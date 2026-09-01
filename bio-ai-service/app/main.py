"""
Bio AI Service - FastAPI 主入口

生物多样性AI智能服务
"""

from contextlib import asynccontextmanager
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.core.config import settings
from app.core.tenant import TenantMiddleware
from app.core.exceptions import register_exception_handlers
from app.core.logging import setup_logging, get_logger
from app.core.middleware import RequestLoggingMiddleware, RateLimitMiddleware, RequestTimeoutMiddleware
from app.core.metrics import router as metrics_router, init_metrics
from app.core.http_client import close_all_clients
from app.api.v1 import health
from app.api.v1 import stream
from app.api.v1 import knowledge
from app.api.v1 import jobs
from app.api.v1 import chat
from app.api.v1 import analysis
from app.api.v1 import datasource
from app.api.v1 import data_chat
from app.api.v1 import audit
from app.api.v1 import workflow
from app.api.v1 import model
from app.api.v1 import report_templates
from app.api.v1 import statistics
from app.api.v1 import agent
from app.api.v1 import semantic_layer
from app.api.v1 import ws
from app.api.v1 import usage
from app.api.v1 import tenant_db_user
from app.api.v1 import wiki


# 配置JSON日志
setup_logging(log_level=settings.log_level, json_format=not settings.debug)
logger = get_logger(__name__)


@asynccontextmanager
async def lifespan(app: FastAPI):
    """应用生命周期管理"""
    import os
    from app.core.startup import run_startup_checks, check_llm_availability

    # Phase 7: Startup self-check
    startup_check_enabled = os.environ.get("STARTUP_CHECK", "true").lower() == "true"

    if startup_check_enabled:
        # Run dependency health checks
        await run_startup_checks(fail_fast=False)
        # Check LLM availability
        await check_llm_availability()
    else:
        logger.info("Bio AI Service starting (startup checks disabled)...")
        logger.info(f"Debug mode: {settings.debug}")

    from app.api.v1.db_service import db_ensure_job_table
    from app.api.v1.db_service import db_ensure_audit_log_table
    from app.core.job_queue import get_job_queue

    # Phase 6: Ensure workflow tables
    from app.workflow.execution_store import db_ensure_workflow_execution_table
    from app.workflow.template_versioning import db_ensure_template_tables

    # Phase 2: Ensure token usage table
    try:
        from app.core.token_budget import db_ensure_token_usage_table
        db_ensure_token_usage_table()
    except Exception as e:
        logger.warning(f"Ensure bio_ai_token_usage table failed: {e}")

    try:
        db_ensure_job_table()
    except Exception as e:
        logger.warning(f"Ensure bio_ai_job table failed: {e}")

    try:
        db_ensure_audit_log_table()
    except Exception as e:
        logger.warning(f"Ensure bio_ai_audit_log table failed: {e}")

    try:
        db_ensure_workflow_execution_table()
    except Exception as e:
        logger.warning(f"Ensure workflow execution tables failed: {e}")

    try:
        db_ensure_template_tables()
    except Exception as e:
        logger.warning(f"Ensure template tables failed: {e}")

    # Ensure tenant DB user table
    try:
        from app.api.v1.db_service import db_ensure_tenant_db_user_table
        db_ensure_tenant_db_user_table()
    except Exception as e:
        logger.warning(f"Ensure bio_ai_tenant_db_user table failed: {e}")

    # Helper function to ensure database tables with proper connection management
    async def ensure_table_exists(table_model, table_name: str):
        """Ensure database table exists with proper connection management"""
        try:
            from app.models.db.base import Base
            from app.repositories.base_repo import BaseRepository
            from sqlalchemy import inspect as sa_inspect

            repo = BaseRepository()
            session = repo.get_session()
            try:
                engine = session.bind
                inspector = sa_inspect(engine)
                if not inspector.has_table(table_name):
                    Base.metadata.create_all(engine, tables=[table_model.__table__])
                    logger.info(f"Created {table_name} table")
            finally:
                session.close()
        except Exception as e:
            logger.warning(f"Ensure {table_name} table failed: {e}")

    # Ensure analysis result table
    try:
        from app.models.db.analysis_result import BioAiAnalysisResult
        await ensure_table_exists(BioAiAnalysisResult, "bio_ai_analysis_result")
    except Exception as e:
        logger.warning(f"Failed to import or create bio_ai_analysis_result table: {e}")

    # Phase 1: Ensure analysis result table columns (versioning, NL, concepts)
    try:
        from app.repositories.analysis_result_repo import AnalysisResultRepository
        repo = AnalysisResultRepository()
        repo.ensure_columns()
        logger.info("Analysis result table columns verified")
    except Exception as e:
        logger.warning(f"Failed to ensure analysis result columns: {e}")

    # Ensure report table
    try:
        from app.models.db.report import BioAiReport
        await ensure_table_exists(BioAiReport, "bio_ai_report")
    except Exception as e:
        logger.warning(f"Failed to import or create bio_ai_report table: {e}")

    # Ensure wiki tables
    try:
        from app.models.db.wiki_page import BioAiWikiPage
        from app.models.db.wiki_link import BioAiWikiLink
        from app.models.db.wiki_operation_log import BioAiWikiOperationLog
        await ensure_table_exists(BioAiWikiPage, "bio_ai_wiki_page")
        await ensure_table_exists(BioAiWikiLink, "bio_ai_wiki_link")
        await ensure_table_exists(BioAiWikiOperationLog, "bio_ai_wiki_operation_log")
    except Exception as e:
        logger.warning(f"Failed to ensure wiki tables: {e}")

    try:
        await get_job_queue().start()
    except Exception as e:
        logger.warning(f"Start JobQueue failed: {e}")

    # 初始化指标
    init_metrics()

    # Phase 4.8: OpenTelemetry
    try:
        from app.core.telemetry import setup_telemetry
        setup_telemetry(app)
    except Exception as e:
        logger.warning(f"OpenTelemetry setup failed: {e}")

    logger.info("Bio AI Service started successfully")

    yield

    # 关闭时
    logger.info("Bio AI Service shutting down...")
    try:
        from app.core.job_queue import get_job_queue
        await get_job_queue().stop()
    except Exception:
        pass
    await close_all_clients()
    # Phase 4.8: Shutdown OTel
    try:
        from app.core.telemetry import shutdown_telemetry
        shutdown_telemetry()
    except Exception:
        pass


# 创建FastAPI应用
app = FastAPI(
    title="Bio AI Service",
    description="生物多样性AI智能服务 - 提供知识库管理、RAG对话、数据分析、报告生成等功能",
    version="1.0.0",
    docs_url="/ai-api/v1/docs" if settings.debug else None,
    redoc_url="/ai-api/v1/redoc" if settings.debug else None,
    openapi_url="/ai-api/v1/openapi.json" if settings.debug else None,
    lifespan=lifespan
)


# CORS配置
default_origins = [
    "http://localhost:5175",  # Admin前端
    "http://localhost:5174",  # Website前端
    "http://localhost:80",
    "http://localhost:8080",
]
allow_origins = default_origins
if settings.cors_allow_origins:
    allow_origins = [
        origin.strip()
        for origin in settings.cors_allow_origins.split(",")
        if origin.strip()
    ] or default_origins
    logger.info(f"Using CORS allowlist from env: {allow_origins}")

app.add_middleware(
    CORSMiddleware,
    allow_origins=allow_origins,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["Authorization", "Content-Type", "tenant-id", "X-Trace-ID", "*"],
    expose_headers=["X-Trace-ID", "X-RateLimit-Limit", "X-RateLimit-Remaining", "X-RateLimit-Reset", "*"],
)

# 请求超时中间件 (Phase 2)
app.add_middleware(RequestTimeoutMiddleware, default_timeout=60.0)

# 限流中间件
app.add_middleware(RateLimitMiddleware, requests_per_minute=settings.rate_limit)

# 请求日志中间件
app.add_middleware(RequestLoggingMiddleware)

# 租户中间件
app.add_middleware(TenantMiddleware)

# 注册异常处理器
register_exception_handlers(app)


# 注册路由
app.include_router(
    health.router,
    prefix="/ai-api/v1",
    tags=["健康检查"]
)

app.include_router(
    stream.router,
    prefix="/ai-api/v1",
    tags=["流式响应"]
)

app.include_router(
    metrics_router,
    prefix="/ai-api/v1",
    tags=["监控指标"]
)

app.include_router(
    knowledge.router,
    prefix="/ai-api/v1",
    tags=["知识库"]
)

app.include_router(
    jobs.router,
    prefix="/ai-api/v1",
    tags=["后台任务"]
)

app.include_router(
    chat.router,
    prefix="/ai-api/v1",
    tags=["对话"]
)

app.include_router(
    analysis.router,
    prefix="/ai-api/v1",
    tags=["数据分析"]
)

app.include_router(
    datasource.router,
    prefix="/ai-api/v1",
    tags=["数据源管理"]
)

app.include_router(
    data_chat.router,
    prefix="/ai-api/v1",
    tags=["数据对话"]
)

app.include_router(
    audit.router,
    prefix="/ai-api/v1",
    tags=["审计日志"]
)

app.include_router(
    workflow.router,
    prefix="/ai-api/v1",
    tags=["工作流"]
)

app.include_router(
    model.router,
    prefix="/ai-api/v1",
    tags=["模型配置"]
)

app.include_router(
    report_templates.router,
    prefix="/ai-api/v1",
    tags=["报告模板"]
)

app.include_router(
    statistics.router,
    prefix="/ai-api/v1",
    tags=["统计信息"]
)

app.include_router(
    agent.router,
    prefix="/ai-api/v1",
    tags=["智能助手"]
)

app.include_router(
    semantic_layer.router,
    prefix="/ai-api/v1",
    tags=["语义层"]
)

app.include_router(
    ws.router,
    prefix="/ai-api/v1",
    tags=["WebSocket"]
)

app.include_router(
    usage.router,
    prefix="/ai-api/v1",
    tags=["用量统计"]
)

app.include_router(
    tenant_db_user.router,
    prefix="/ai-api/v1",
    tags=["租户数据库用户"]
)

app.include_router(
    wiki.router,
    prefix="/ai-api/v1",
    tags=["Wiki知识百科"]
)


# Phase 3: Enhance OpenAPI schema with auto-injected headers
from app.core.openapi import enhance_openapi_schema
enhance_openapi_schema(app)

# Phase 3: API deprecation headers middleware
from app.core.deprecation import DeprecationMiddleware
app.add_middleware(DeprecationMiddleware)


# 根路径重定向到健康检查
@app.get("/")
async def root():
    """根路径"""
    return {"message": "Bio AI Service is running", "docs": "/ai-api/v1/docs"}


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(
        "app.main:app",
        host=settings.service_host,
        port=settings.service_port,
        reload=settings.debug
    )
