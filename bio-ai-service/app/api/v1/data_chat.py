"""
数据对话API

提供Text-to-SQL自然语言查询功能
"""

import time
from typing import List, Optional, Any
from datetime import datetime
from pydantic import BaseModel, Field
from fastapi import APIRouter, Depends, HTTPException
from fastapi.responses import StreamingResponse

from app.core.auth import get_current_user, UserInfo
from app.core.response import CommonResult, ErrorCode
from app.core.logging import get_logger
from app.datasource import get_datasource_manager
from app.text2sql import (
    SchemaExtractor,
    SQLGenerator,
    SQLValidator,
    SQLValidationError,
    SQLExecutor,
    SQLExecutionResult,
    ResultInterpreter,
    get_pipeline,
    PipelineOptions,
    UserContext as PipelineUserContext,
)
from app.text2sql.sql_rewriter import SQLRewriter
from app.services.permission_service import get_permission_service, DataPermissionError
from app.core.audit import audit_data_chat, audit_bi_analyze, AuditStatus
from app.core.observability import (
    AnalyzeTraceContext, AnalyzeStage, AnalyzeStatus,
    log_schema_linking, log_permission_check, log_sql_generation,
    log_sql_execution, log_bi_generation
)
from app.models.bi_output import (
    BIOutput, AnalyzeRequest, AnalyzeResponse,
    SemanticAnalysis, VizSpec, SQLPlan, DataResult, BIOutputMeta,
    ChartType, IntentType, Aggregation, SortOrder
)
from app.core.config import settings
from app.api.v1.db_service import (
    db_save_query_history,
    db_list_query_history,
    db_update_query_feedback,
    db_delete_query_history
)

logger = get_logger(__name__)

router = APIRouter(prefix="/data-chat", tags=["数据对话"])


def _try_parse_int(value: Any) -> Optional[int]:
    """Best-effort parse int from value, returns None if not numeric."""
    try:
        if value is None:
            return None
        if isinstance(value, int):
            return value
        s = str(value).strip()
        if not s:
            return None
        return int(s)
    except Exception:
        return None


# ========== 请求/响应模型 ==========

class DataChatRequest(BaseModel):
    """数据对话请求"""
    datasource_id: str = Field(..., alias="datasourceId", description="数据源ID")
    question: str = Field(..., min_length=1, max_length=1000, description="自然语言问题")
    show_sql: bool = Field(True, alias="showSql", description="是否返回生成的SQL")
    interpret_result: bool = Field(True, alias="interpretResult", description="是否AI解读结果")
    primary_tables: Optional[List[str]] = Field(
        None, 
        alias="primaryTables", 
        description="主表列表，指定后优先使用这些表进行查询，自动关联相关表"
    )

    class Config:
        populate_by_name = True


class DataChatResponse(BaseModel):
    """数据对话响应"""
    question: str = Field(..., description="用户问题")
    sql: Optional[str] = Field(None, description="生成的SQL")
    columns: List[str] = Field(default_factory=list, description="列名")
    rows: List[dict] = Field(default_factory=list, description="数据行")
    row_count: int = Field(0, alias="rowCount", description="结果行数")
    execution_time_ms: float = Field(0, alias="executionTimeMs", description="执行耗时(毫秒)")
    interpretation: Optional[str] = Field(None, description="AI解读")
    followup_questions: List[str] = Field(default_factory=list, alias="followupQuestions", description="后续问题建议")
    success: bool = Field(True, description="是否成功")
    error: Optional[str] = Field(None, description="错误信息")

    class Config:
        populate_by_name = True


class SQLExecuteRequest(BaseModel):
    """直接执行SQL请求"""
    datasource_id: str = Field(..., alias="datasourceId", description="数据源ID")
    sql: str = Field(..., min_length=1, max_length=10000, description="SQL语句")

    class Config:
        populate_by_name = True


class SQLExecuteResponse(BaseModel):
    """SQL执行响应"""
    sql: str
    columns: List[str]
    rows: List[dict]
    row_count: int = Field(alias="rowCount")
    execution_time_ms: float = Field(alias="executionTimeMs")
    success: bool
    error: Optional[str] = None
    truncated: bool = False

    class Config:
        populate_by_name = True


# ========== API端点 ==========

class TableInfo(BaseModel):
    """表信息"""
    name: str = Field(description="表名")
    comment: Optional[str] = Field(None, description="表注释")
    row_count: Optional[int] = Field(None, alias="rowCount", description="行数")
    column_count: int = Field(0, alias="columnCount", description="列数")
    
    class Config:
        populate_by_name = True


@router.get("/tables/{datasource_id}", response_model=CommonResult[List[TableInfo]])
async def list_tables(
    datasource_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """
    获取数据源的表列表
    
    用于前端主表选择下拉框
    """
    import time

    start_time = time.time()
    ds_manager = get_datasource_manager()
    
    datasource = await ds_manager.get_datasource(datasource_id, user.tenant_id)
    if not datasource:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在")
    
    schema = await ds_manager.get_schema(
        datasource_id,
        user.tenant_id,
        include_stats=True,
        include_sample=False
    )
    if not schema:
        return CommonResult.error(code=ErrorCode.INTERNAL_ERROR, msg="无法获取数据库Schema")
    
    tables = []
    for table in schema.tables:
        tables.append(TableInfo(
            name=table.name,
            comment=table.comment,
            row_count=table.row_count,
            column_count=len(table.columns)
        ))
    
    # Sort by row_count descending (tables with data first)
    tables.sort(key=lambda t: (t.row_count or 0), reverse=True)
    
    return CommonResult.success(data=tables)


@router.post("/query", response_model=CommonResult[DataChatResponse])
async def data_chat_query(
    request: DataChatRequest,
    user: UserInfo = Depends(get_current_user)
):
    """
    数据对话查询
    
    使用自然语言查询数据库，自动生成SQL并执行
    
    流程:
    1. 获取数据源Schema
    2. 使用统一 Pipeline 执行 Text2SQL
    3. AI解读结果（可选）
    """
    start_time = time.time()
    ds_manager = get_datasource_manager()
    
    # 1. 获取数据源
    datasource = await ds_manager.get_datasource(request.datasource_id, user.tenant_id)
    if not datasource:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在")
    
    # 2. 获取Schema
    schema = await ds_manager.get_schema(
        request.datasource_id,
        user.tenant_id,
        include_stats=True,
        include_sample=False
    )
    if not schema:
        return CommonResult.error(code=ErrorCode.INTERNAL_ERROR, msg="无法获取数据库Schema")
    
    # 3. 获取权限范围
    dept_perm = None
    if settings.enable_dept_permission:
        permission_service = get_permission_service()
        try:
            from app.core.auth import get_current_token
            token = get_current_token()
            if token:
                dept_perm = await permission_service.get_dept_permission(token, _try_parse_int(request.datasource_id))
        except Exception as e:
            logger.warning(f"Permission service unavailable, falling back to admin mode: {e}")

    if dept_perm is None:
        from app.services.permission_service import DeptPermission
        dept_perm = DeptPermission(
            tenant_id=user.tenant_id,
            user_id=user.user_id,
            dept_id=None,
            dept_ids=[],
            is_admin=True,
        )

    # If permission is enabled and user is NOT admin but has no dept scope, deny.
    if settings.enable_dept_permission and (not dept_perm.is_admin) and (not dept_perm.dept_ids):
        audit_data_chat(
            tenant_id=user.tenant_id,
            user_id=user.user_id,
            datasource_id=str(request.datasource_id),
            question=request.question,
            sql=None,
            status=AuditStatus.DENIED,
            response_time_ms=int((time.time() - start_time) * 1000),
            row_count=None,
            error="数据权限范围为空，拒绝执行",
        )
        return CommonResult.success(data=DataChatResponse(
            question=request.question,
            success=False,
            error="数据权限范围为空，拒绝执行"
        ))

    # 4. 获取数据库引擎
    engine = ds_manager.get_engine(request.datasource_id)
    if not engine:
        return CommonResult.error(code=ErrorCode.INTERNAL_ERROR, msg="数据库连接不可用")

    # 5. 使用统一 Pipeline 执行 Text2SQL
    pipeline = get_pipeline()
    user_ctx = PipelineUserContext(
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        is_admin=dept_perm.is_admin,
        dept_ids=dept_perm.dept_ids or [],
    )
    options = PipelineOptions(
        primary_tables=request.primary_tables,
        top_k=settings.schema_link_top_k,
        max_retries=2,
        enable_repair=True,
        enable_tenant_filter=True,
        enable_dept_filter=settings.enable_dept_permission,
        max_rows=settings.sql_max_rows,
        timeout_seconds=settings.sql_timeout_seconds,
    )
    
    pipeline_result = await pipeline.run(
        question=request.question,
        tables=schema.tables,
        engine=engine,
        dialect=datasource.type.value,
        user_ctx=user_ctx,
        options=options,
    )
    
    sql = pipeline_result.final_sql or pipeline_result.generated_sql
    
    # Handle pipeline failure
    if not pipeline_result.success:
        # 保存失败历史
        try:
            db_save_query_history(
                tenant_id=user.tenant_id, user_id=user.user_id,
                datasource_id=request.datasource_id, natural_query=request.question,
                generated_sql=sql, status="failed", error_message=pipeline_result.error
            )
        except Exception as e:
            logger.warning(f"Failed to save query history: {e}")
        
        # Determine audit status based on error stage
        audit_status = AuditStatus.FAILED
        if pipeline_result.error_stage in ["sql_validate", "permission_inject"]:
            audit_status = AuditStatus.DENIED
        
        audit_data_chat(
            tenant_id=user.tenant_id,
            user_id=user.user_id,
            datasource_id=str(request.datasource_id),
            question=request.question,
            sql=sql,
            status=audit_status,
            response_time_ms=int((time.time() - start_time) * 1000),
            row_count=None,
            error=pipeline_result.error,
        )

        return CommonResult.success(data=DataChatResponse(
            question=request.question,
            sql=sql if request.show_sql else None,
            success=False,
            error=pipeline_result.error
        ))
    
    # 6. AI解读结果（可选）
    interpretation = None
    followup_questions = []
    
    if request.interpret_result and pipeline_result.rows:
        interpreter = ResultInterpreter()
        # Create a mock SQLExecutionResult for the interpreter
        from app.text2sql import SQLExecutionResult
        exec_result = SQLExecutionResult(
            success=True,
            columns=pipeline_result.columns,
            rows=pipeline_result.rows,
            row_count=pipeline_result.row_count,
            execution_time_ms=pipeline_result.execution_time_ms,
            truncated=pipeline_result.truncated,
        )
        try:
            interpretation = await interpreter.interpret(
                question=request.question,
                sql=sql,
                result=exec_result
            )
            followup_questions = await interpreter.suggest_followup_questions(
                question=request.question,
                sql=sql,
                result=exec_result
            )
        except Exception as e:
            logger.error(f"Result interpretation failed: {e}")
    
    # 7. 保存查询历史
    import json
    try:
        result_json = json.dumps(pipeline_result.rows[:100], ensure_ascii=False, default=str) if pipeline_result.rows else None
        db_save_query_history(
            tenant_id=user.tenant_id,
            user_id=user.user_id,
            datasource_id=request.datasource_id,
            natural_query=request.question,
            generated_sql=sql,
            execution_result=result_json,
            row_count=pipeline_result.row_count,
            execution_time_ms=int(pipeline_result.execution_time_ms),
            status="success"
        )
    except Exception as e:
        logger.error(f"Failed to save query history: {e}")

    audit_data_chat(
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        datasource_id=str(request.datasource_id),
        question=request.question,
        sql=sql,
        status=AuditStatus.SUCCESS,
        response_time_ms=int((time.time() - start_time) * 1000),
        row_count=pipeline_result.row_count,
        error=None,
    )
    
    return CommonResult.success(data=DataChatResponse(
        question=request.question,
        sql=sql if request.show_sql else None,
        columns=pipeline_result.columns,
        rows=pipeline_result.rows,
        row_count=pipeline_result.row_count,
        execution_time_ms=pipeline_result.execution_time_ms,
        interpretation=interpretation,
        followup_questions=followup_questions,
        success=True
    ))


@router.post("/execute-sql", response_model=CommonResult[SQLExecuteResponse])
async def execute_sql_directly(
    request: SQLExecuteRequest,
    user: UserInfo = Depends(get_current_user)
):
    """
    直接执行SQL
    
    执行用户提供的SQL语句（仅限SELECT）
    """
    ds_manager = get_datasource_manager()
    
    # 获取数据源
    datasource = await ds_manager.get_datasource(request.datasource_id, user.tenant_id)
    if not datasource:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在")
    
    # 校验SQL
    validator = SQLValidator()
    try:
        sql = validator.validate_and_sanitize(request.sql)
    except SQLValidationError as e:
        return CommonResult.success(data=SQLExecuteResponse(
            sql=request.sql,
            columns=[],
            rows=[],
            row_count=0,
            execution_time_ms=0,
            success=False,
            error=f"SQL安全校验失败: {e.message}"
        ))
    
    # 执行SQL
    # 确保 engine 可用（服务重启后需要重建；此处使用轻量 schema 避免额外耗时）
    await ds_manager.get_schema(
        request.datasource_id,
        user.tenant_id,
        include_stats=False,
        include_sample=False
    )
    engine = ds_manager.get_engine(request.datasource_id)
    if not engine:
        return CommonResult.error(code=ErrorCode.INTERNAL_ERROR, msg="数据库连接不可用")
    
    executor = SQLExecutor(engine)
    result = await executor.execute(sql)
    
    logger.info(f"User {user.user_id} executed SQL on datasource {request.datasource_id}")
    
    return CommonResult.success(data=SQLExecuteResponse(
        sql=sql,
        columns=result.columns,
        rows=result.rows,
        row_count=result.row_count,
        execution_time_ms=result.execution_time_ms,
        success=result.success,
        error=result.error,
        truncated=result.truncated
    ))


@router.get("/{datasource_id}/tables", response_model=CommonResult[List[str]])
async def get_table_list(
    datasource_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """
    获取数据源的表列表
    """
    ds_manager = get_datasource_manager()
    
    schema = await ds_manager.get_schema(
        datasource_id,
        user.tenant_id,
        include_stats=False,
        include_sample=False
    )
    if not schema:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在")
    
    table_names = [t.name for t in schema.tables]
    return CommonResult.success(data=table_names)


@router.post("/export-csv")
async def export_result_as_csv(
    request: SQLExecuteRequest,
    user: UserInfo = Depends(get_current_user)
):
    """
    导出查询结果为CSV
    """
    ds_manager = get_datasource_manager()
    
    # 获取数据源
    datasource = await ds_manager.get_datasource(request.datasource_id, user.tenant_id)
    if not datasource:
        raise HTTPException(status_code=404, detail="数据源不存在")
    
    # 校验和执行SQL
    validator = SQLValidator()
    try:
        sql = validator.validate_and_sanitize(request.sql)
    except SQLValidationError as e:
        raise HTTPException(status_code=400, detail=f"SQL校验失败: {e.message}")
    
    # 确保 engine 可用（服务重启后需要重建；此处使用轻量 schema 避免额外耗时）
    await ds_manager.get_schema(
        request.datasource_id,
        user.tenant_id,
        include_stats=False,
        include_sample=False
    )
    engine = ds_manager.get_engine(request.datasource_id)
    if not engine:
        raise HTTPException(status_code=500, detail="数据库连接不可用")
    
    executor = SQLExecutor(engine)
    result = await executor.execute(sql)
    
    if not result.success:
        raise HTTPException(status_code=500, detail=f"SQL执行失败: {result.error}")
    
    # 转换为CSV
    csv_content = executor.result_to_csv(result)
    
    filename = f"query_result_{datetime.now().strftime('%Y%m%d_%H%M%S')}.csv"
    
    return StreamingResponse(
        iter([csv_content]),
        media_type="text/csv",
        headers={"Content-Disposition": f"attachment; filename={filename}"}
    )


# ========== 查询历史API ==========

class QueryHistoryItem(BaseModel):
    """查询历史项"""
    id: int
    datasource_id: str = Field(alias="datasourceId")
    natural_query: str = Field(alias="naturalQuery")
    generated_sql: Optional[str] = Field(None, alias="generatedSql")
    row_count: Optional[int] = Field(None, alias="rowCount")
    execution_time_ms: Optional[int] = Field(None, alias="executionTimeMs")
    status: str
    error_message: Optional[str] = Field(None, alias="errorMessage")
    feedback: Optional[int] = None
    created_at: Optional[datetime] = Field(None, alias="createdAt")

    class Config:
        populate_by_name = True


class QueryHistoryListResponse(BaseModel):
    """查询历史列表响应"""
    items: List[QueryHistoryItem]
    total: int


class FeedbackRequest(BaseModel):
    """反馈请求"""
    feedback: int = Field(..., ge=-1, le=1, description="反馈: 1=好, -1=差, 0=取消")


@router.get("/history", response_model=CommonResult[QueryHistoryListResponse])
async def get_query_history(
    datasource_id: Optional[str] = None,
    limit: int = 50,
    offset: int = 0,
    user: UserInfo = Depends(get_current_user)
):
    """
    获取查询历史
    
    返回当前用户的查询历史记录，用于对比和复用
    """
    histories = db_list_query_history(
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        datasource_id=datasource_id,
        limit=limit,
        offset=offset
    )
    
    items = []
    for h in histories:
        items.append(QueryHistoryItem(
            id=h["id"],
            datasourceId=h["datasource_id"],
            naturalQuery=h["natural_query"],
            generatedSql=h["generated_sql"],
            rowCount=h["row_count"],
            executionTimeMs=h["execution_time_ms"],
            status=h["status"],
            errorMessage=h["error_message"],
            feedback=h["feedback"],
            createdAt=h["created_at"]
        ))
    
    return CommonResult.success(data=QueryHistoryListResponse(
        items=items,
        total=len(items)
    ))


@router.post("/history/{history_id}/feedback", response_model=CommonResult[bool])
async def update_query_feedback(
    history_id: int,
    request: FeedbackRequest,
    user: UserInfo = Depends(get_current_user)
):
    """
    更新查询反馈
    
    用户可以对查询结果进行评价，用于改进Text2SQL效果
    """
    success = db_update_query_feedback(history_id, user.tenant_id, request.feedback)
    if success:
        return CommonResult.success(data=True, msg="反馈已保存")
    return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="历史记录不存在")


@router.delete("/history/{history_id}", response_model=CommonResult[bool])
async def delete_query_history_item(
    history_id: int,
    user: UserInfo = Depends(get_current_user)
):
    """
    删除单条查询历史
    """
    success = db_delete_query_history(history_id, user.tenant_id)
    if success:
        return CommonResult.success(data=True, msg="删除成功")
    return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="历史记录不存在")


# ========== BI 分析 API (P1) ==========

@router.post("/analyze", response_model=CommonResult[BIOutput])
async def analyze_with_bi_output(
    request: AnalyzeRequest,
    user: UserInfo = Depends(get_current_user)
):
    """
    对话式 BI 分析
    
    两阶段生成：
    1. Stage 1: Text2SQL 生成并执行
    2. Stage 2: 生成 BI 输出（语义分析 + 可视化规范 + 洞察 + 追问）
    
    包含行级权限注入（dept_id IN (...)）
    """
    import time
    start_time = time.time()
    
    ds_manager = get_datasource_manager()
    
    # 1. 获取数据源
    datasource = await ds_manager.get_datasource(str(request.datasource_id), user.tenant_id)
    if not datasource:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="数据源不存在")
    
    # 2. 获取权限范围
    permission_service = get_permission_service()
    try:
        from app.core.auth import get_current_token
        token = get_current_token()
        if token:
            dept_perm = await permission_service.get_dept_permission(token, request.datasource_id)
        else:
            # 降级：使用默认权限（管理员）
            from app.services.permission_service import DeptPermission
            dept_perm = DeptPermission(
                tenant_id=user.tenant_id,
                user_id=user.user_id,
                dept_id=None,
                dept_ids=[],
                is_admin=True
            )
            logger.warning("No token available, using default admin permission")
    except DataPermissionError as e:
        # Graceful fallback: treat as admin if permission service unavailable
        logger.warning(f"Permission service unavailable, falling back to admin mode: {e}")
        from app.services.permission_service import DeptPermission
        dept_perm = DeptPermission(
            tenant_id=user.tenant_id,
            user_id=user.user_id,
            dept_id=None,
            dept_ids=[],
            is_admin=True
        )
    
    # 3. 获取 Schema
    schema = await ds_manager.get_schema(
        str(request.datasource_id),
        user.tenant_id,
        include_stats=True,
        include_sample=False
    )
    if not schema:
        return CommonResult.error(code=ErrorCode.INTERNAL_ERROR, msg="无法获取数据库Schema")
    
    # 4. 获取数据库引擎
    engine = ds_manager.get_engine(str(request.datasource_id))
    if not engine:
        return CommonResult.error(code=ErrorCode.INTERNAL_ERROR, msg="数据库连接不可用")
    
    # 5. 使用统一 Pipeline 执行 Text2SQL
    pipeline = get_pipeline()
    user_ctx = PipelineUserContext(
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        is_admin=dept_perm.is_admin,
        dept_ids=dept_perm.dept_ids or [],
    )
    options = PipelineOptions(
        primary_tables=request.primary_tables,
        top_k=settings.schema_link_top_k,
        max_retries=2,
        enable_repair=True,
        enable_tenant_filter=True,
        enable_dept_filter=settings.enable_dept_permission,
        max_rows=settings.sql_max_rows,
        timeout_seconds=settings.sql_timeout_seconds,
    )
    
    pipeline_result = await pipeline.run(
        question=request.question,
        tables=schema.tables,
        engine=engine,
        dialect=datasource.type.value,
        user_ctx=user_ctx,
        options=options,
    )
    
    generated_sql = pipeline_result.generated_sql
    safe_sql = pipeline_result.final_sql or generated_sql
    sql_gen_ms = pipeline_result.trace.stages.get("sql_generate", {}).get("duration_ms", 0)
    exec_ms = pipeline_result.trace.stages.get("sql_execute", {}).get("duration_ms", 0)
    
    # Handle pipeline failure
    if not pipeline_result.success:
        # Determine audit intent based on error stage
        intent = "sql_execute_failed"
        audit_status = AuditStatus.FAILED
        if pipeline_result.error_stage == "sql_validate":
            intent = "validation_failed"
            audit_status = AuditStatus.DENIED
        elif pipeline_result.error_stage == "permission_inject":
            intent = "permission_inject_failed"
            audit_status = AuditStatus.DENIED
        elif pipeline_result.error_stage == "sql_generate":
            intent = "sql_gen_failed"
            audit_status = AuditStatus.FAILED
        
        audit_bi_analyze(
            tenant_id=user.tenant_id,
            user_id=user.user_id,
            datasource_id=str(request.datasource_id),
            question=request.question,
            intent=intent,
            chart_type="unknown",
            status=audit_status,
            response_time_ms=int((time.time() - start_time) * 1000),
            row_count=None,
            error=pipeline_result.error,
        )
        return CommonResult.error(code=ErrorCode.INTERNAL_ERROR, msg=pipeline_result.error)
    
    # 6. Stage 2: 生成 BI 输出 — via Agent Skill Orchestrator
    bi_gen_start = time.time()

    # 6a. Semantic analysis (used for both skill routing and BIOutput)
    semantic = _analyze_semantic(request.question, pipeline_result.columns)

    # 6b. Run skill orchestrator
    skill_name_used: Optional[str] = None
    try:
        from app.agent.skills.builtin import register_builtin_skills
        from app.agent.skills.orchestrator import get_orchestrator
        from app.agent.skills.base import SkillContext, IntentType as SkillIntentType

        register_builtin_skills()

        # Map bi_output IntentType → skill IntentType
        _intent_map = {v.value: v for v in SkillIntentType}
        skill_intent = _intent_map.get(
            semantic.intent.value if hasattr(semantic.intent, 'value') else str(semantic.intent),
            SkillIntentType.UNKNOWN,
        )

        skill_ctx = SkillContext(
            tenant_id=user.tenant_id,
            user_id=user.user_id,
            question=request.question,
            generated_sql=generated_sql,
            safe_sql=safe_sql,
            columns=pipeline_result.columns,
            rows=pipeline_result.rows,
            row_count=pipeline_result.row_count,
            truncated=pipeline_result.truncated,
            intent=skill_intent,
            dimensions=semantic.dimensions,
            metrics=semantic.metrics,
            datasource_id=str(request.datasource_id),
            datasource_type=datasource.type.value if hasattr(datasource.type, 'value') else str(datasource.type),
            sql_gen_ms=int(sql_gen_ms),
            exec_ms=int(exec_ms),
        )

        orchestrator = get_orchestrator()
        skill_result = await orchestrator.run(
            context=skill_ctx,
            requested_skill=getattr(request, 'skill', None),
            mode=getattr(request, 'skill_mode', 'auto'),
        )

        if skill_result.success:
            skill_name_used = skill_result.skill_name

            # Build viz from skill result
            if skill_result.viz_override:
                vo = skill_result.viz_override
                chart_type_str = vo.get("chart_type", "table")
                try:
                    chart_type_enum = ChartType(chart_type_str)
                except ValueError:
                    chart_type_enum = ChartType.TABLE
                viz = VizSpec(
                    chart_type=chart_type_enum,
                    title=request.question[:50],
                    x_field=vo.get("x_field"),
                    y_field=vo.get("y_field"),
                    aggregation=Aggregation.NONE,
                    sort_order=SortOrder.DESC if vo.get("sort_order") == "desc" else SortOrder.NONE,
                )
            else:
                viz = _generate_viz_spec(request.question, pipeline_result.columns, pipeline_result.rows, semantic)

            insights = skill_result.insights or _generate_insights(request.question, pipeline_result.columns, pipeline_result.rows)
            followups = skill_result.followups or []
            report_draft = skill_result.summary if skill_result.summary else None
        else:
            # Skill failed — fall back to legacy helpers
            logger.warning(f"Skill orchestrator failed: {skill_result.error}, using legacy analysis")
            viz = _generate_viz_spec(request.question, pipeline_result.columns, pipeline_result.rows, semantic)
            insights = _generate_insights(request.question, pipeline_result.columns, pipeline_result.rows)
            followups = []
            report_draft = None
    except Exception as skill_exc:
        # Skill framework entirely unavailable — fall back to legacy
        logger.warning(f"Skill framework error: {skill_exc}, using legacy analysis")
        viz = _generate_viz_spec(request.question, pipeline_result.columns, pipeline_result.rows, semantic)
        insights = _generate_insights(request.question, pipeline_result.columns, pipeline_result.rows)
        followups = []
        report_draft = None

    # 6c. If no followups from skills, try ResultInterpreter
    if not followups:
        try:
            interpreter = ResultInterpreter()
            from app.text2sql import SQLExecutionResult
            exec_result = SQLExecutionResult(
                success=True,
                columns=pipeline_result.columns,
                rows=pipeline_result.rows,
                row_count=pipeline_result.row_count,
                execution_time_ms=pipeline_result.execution_time_ms,
                truncated=pipeline_result.truncated,
            )
            followups = await interpreter.suggest_followup_questions(
                question=request.question,
                sql=safe_sql,
                result=exec_result
            )
        except Exception:
            followups = []

    bi_gen_ms = int((time.time() - bi_gen_start) * 1000)
    total_ms = int((time.time() - start_time) * 1000)
    
    # 7. 构建响应
    bi_output = BIOutput(
        query=request.question,
        semantic=semantic,
        sql_plan=SQLPlan(
            generated_sql=generated_sql,
            rewritten_sql=safe_sql if safe_sql != generated_sql else None,
            safe_sql=safe_sql,
            limit=settings.sql_max_rows,
            explain_summary=None,
            permission_applied=safe_sql != generated_sql
        ),
        data=DataResult(
            columns=pipeline_result.columns,
            rows=pipeline_result.rows,
            row_count=pipeline_result.row_count,
            truncated=pipeline_result.truncated
        ),
        viz=viz,
        insights=insights,
        report_draft=report_draft,
        followups=followups,
        skill_name=skill_name_used,
        meta=BIOutputMeta(
            tenant_id=user.tenant_id,
            datasource_id=request.datasource_id,
            model="default",
            latency_ms=total_ms,
            sql_gen_ms=sql_gen_ms,
            exec_ms=exec_ms,
            bi_gen_ms=bi_gen_ms
        )
    )
    
    audit_bi_analyze(
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        datasource_id=str(request.datasource_id),
        question=request.question,
        intent=str(semantic.intent.value) if hasattr(semantic.intent, 'value') else str(semantic.intent),
        chart_type=str(viz.chart_type.value) if hasattr(viz.chart_type, 'value') else str(viz.chart_type),
        status=AuditStatus.SUCCESS,
        response_time_ms=total_ms,
        row_count=pipeline_result.row_count,
        error=None,
    )

    return CommonResult.success(data=bi_output)


class SaveAnalysisResultBody(BaseModel):
    """Request body for saving BI analysis result."""
    question: str = ""
    title: Optional[str] = None
    datasource_id: Optional[str] = None
    sql_plan: Optional[dict] = None
    data: Optional[dict] = None
    viz: Optional[dict] = None
    semantic: Optional[dict] = None
    insights: Optional[list] = None
    followups: Optional[list] = None
    report_draft: Optional[str] = None
    skill_name: Optional[str] = None
    meta: Optional[dict] = None
    # Phase 1: versioning
    parent_id: Optional[str] = None
    version: int = 1
    refinement_notes: Optional[str] = None
    analysis_thread_id: Optional[str] = None
    # Phase 1: NL enhancement
    custom_context: Optional[str] = None
    output_style: Optional[str] = "detailed"
    # Phase 1: concepts
    custom_concepts: Optional[list] = None


@router.post("/save", response_model=CommonResult[dict])
async def save_analysis_result(
    request: SaveAnalysisResultBody,
    user: UserInfo = Depends(get_current_user),
):
    """
    保存BI分析结果到数据库
    """
    import uuid
    from app.repositories.analysis_result_repo import AnalysisResultRepository

    repo = AnalysisResultRepository()
    repo.ensure_columns()

    result_id = str(uuid.uuid4())
    title = request.title or request.question or "未命名分析"
    sql_text = request.sql_plan.get("safeSql") if request.sql_plan else None
    row_count = request.data.get("row_count") if request.data else None
    latency_ms = request.meta.get("latency_ms") if request.meta else None
    model_name = request.meta.get("model") if request.meta else None

    saved = repo.create(
        result_id=result_id,
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        datasource_id=request.datasource_id,
        question=request.question,
        title=title,
        sql_text=sql_text,
        data_json=request.data,
        viz_json=request.viz,
        semantic_json=request.semantic,
        sql_plan_json=request.sql_plan,
        insights=request.insights,
        followups=request.followups,
        report_draft=request.report_draft,
        skill_name=request.skill_name,
        row_count=row_count,
        latency_ms=latency_ms,
        model_name=model_name,
        # Phase 1 fields
        parent_id=request.parent_id,
        version=request.version,
        refinement_notes=request.refinement_notes,
        analysis_thread_id=request.analysis_thread_id,
        custom_context=request.custom_context,
        output_style=request.output_style,
        custom_concepts=request.custom_concepts,
    )

    return CommonResult.success(data={"id": saved["id"]}, msg="分析结果保存成功")


# ====== Phase 1: Refine Analysis ======

class RefineAnalysisBody(BaseModel):
    """Request body for refining an existing analysis."""
    refinement_notes: str = ""
    custom_context: Optional[str] = None
    output_style: Optional[str] = None
    custom_concepts: Optional[list] = None


@router.post("/analysis-results/{result_id}/refine", response_model=CommonResult[dict])
async def refine_analysis(
    result_id: str,
    body: RefineAnalysisBody,
    user: UserInfo = Depends(get_current_user),
):
    """
    Refine an existing analysis result by creating a new version.
    Copies the original data and adds refinement context.
    """
    import uuid
    from app.repositories.analysis_result_repo import AnalysisResultRepository

    repo = AnalysisResultRepository()
    repo.ensure_columns()

    original = repo.get(result_id, tenant_id=user.tenant_id)
    if not original:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="分析结果不存在")

    # Determine thread_id and version
    thread_id = original.get("analysis_thread_id") or result_id
    new_version = (original.get("version") or 1) + 1

    # Merge custom_context: append refinement notes to original context
    merged_context = original.get("custom_context") or ""
    if body.custom_context:
        merged_context = body.custom_context
    if body.refinement_notes:
        merged_context = f"{merged_context}\n\n[优化 #{new_version}]: {body.refinement_notes}".strip()

    new_id = str(uuid.uuid4())
    saved = repo.create(
        result_id=new_id,
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        datasource_id=original.get("datasource_id"),
        question=original.get("question", ""),
        title=f"{original.get('title', '未命名')} (v{new_version})",
        sql_text=original.get("sql_text"),
        data_json=original.get("data"),
        viz_json=original.get("viz"),
        semantic_json=original.get("semantic"),
        sql_plan_json=original.get("sql_plan"),
        insights=original.get("insights"),
        followups=original.get("followups"),
        report_draft=original.get("report_draft"),
        skill_name=original.get("skill_name"),
        row_count=original.get("row_count"),
        latency_ms=original.get("latency_ms"),
        model_name=original.get("model_name"),
        # Versioning
        parent_id=result_id,
        version=new_version,
        refinement_notes=body.refinement_notes,
        analysis_thread_id=thread_id,
        # NL
        custom_context=merged_context,
        output_style=body.output_style or original.get("output_style", "detailed"),
        custom_concepts=body.custom_concepts or original.get("custom_concepts"),
    )

    # Also update original to set thread_id if not set
    if not original.get("analysis_thread_id"):
        try:
            session = repo.get_session()
            from sqlalchemy import text
            session.execute(
                text("UPDATE bio_ai_analysis_result SET analysis_thread_id = :tid WHERE id = :id"),
                {"tid": thread_id, "id": result_id},
            )
            session.commit()
            session.close()
        except Exception:
            pass

    return CommonResult.success(data=saved, msg="分析优化成功")


@router.get("/analysis-results/{result_id}/history", response_model=CommonResult[list])
async def get_analysis_history(
    result_id: str,
    user: UserInfo = Depends(get_current_user),
):
    """Get version history for an analysis result."""
    from app.repositories.analysis_result_repo import AnalysisResultRepository
    repo = AnalysisResultRepository()
    repo.ensure_columns()
    history = repo.get_history(result_id, tenant_id=user.tenant_id)
    return CommonResult.success(data=history)


def _analyze_semantic(question: str, columns: List[str]) -> SemanticAnalysis:
    """简化的语义分析"""
    question_lower = question.lower()
    
    # 识别意图
    intent = IntentType.UNKNOWN
    if any(kw in question_lower for kw in ["趋势", "变化", "走势", "trend"]):
        intent = IntentType.TREND
    elif any(kw in question_lower for kw in ["对比", "比较", "vs", "compare"]):
        intent = IntentType.COMPARISON
    elif any(kw in question_lower for kw in ["分布", "占比", "比例", "distribution"]):
        intent = IntentType.DISTRIBUTION
    elif any(kw in question_lower for kw in ["排名", "top", "排序", "ranking"]):
        intent = IntentType.RANKING
    elif any(kw in question_lower for kw in ["总数", "总量", "总计", "kpi", "指标"]):
        intent = IntentType.KPI
    
    # 简化的维度/指标识别
    dimensions = []
    metrics = []
    for col in columns:
        col_lower = col.lower()
        if any(kw in col_lower for kw in ["id", "name", "type", "date", "time", "category", "dept"]):
            dimensions.append(col)
        elif any(kw in col_lower for kw in ["count", "sum", "avg", "total", "amount", "num"]):
            metrics.append(col)
        else:
            # 默认当作指标
            metrics.append(col)
    
    return SemanticAnalysis(
        intent=intent,
        dimensions=dimensions[:3],
        metrics=metrics[:3]
    )


def _generate_viz_spec(
    question: str,
    columns: List[str],
    rows: List[dict],
    semantic: SemanticAnalysis
) -> VizSpec:
    """生成可视化规范"""
    
    # 根据意图选择图表类型
    chart_type = ChartType.TABLE
    
    if len(columns) >= 2 and len(rows) > 1:
        if semantic.intent == IntentType.TREND:
            chart_type = ChartType.LINE
        elif semantic.intent == IntentType.COMPARISON:
            chart_type = ChartType.BAR
        elif semantic.intent == IntentType.DISTRIBUTION:
            chart_type = ChartType.PIE
        elif semantic.intent == IntentType.RANKING:
            chart_type = ChartType.BAR
        elif semantic.intent == IntentType.KPI and len(rows) == 1:
            chart_type = ChartType.KPI
    
    # 智能选择 x_field 和 y_field
    # y_field 应该是数值列，x_field 应该是分类列
    numeric_cols = []
    categorical_cols = []
    
    if rows:
        for col in columns:
            sample_values = [row.get(col) for row in rows[:10] if row.get(col) is not None]
            if sample_values:
                # Check if numeric
                if all(isinstance(v, (int, float)) for v in sample_values):
                    numeric_cols.append(col)
                else:
                    categorical_cols.append(col)
            else:
                categorical_cols.append(col)
    
    # For bar/line charts: x should be categorical, y should be numeric
    if chart_type in [ChartType.BAR, ChartType.LINE]:
        # Find best x_field: prefer columns with reasonable cardinality
        x_field = None
        if categorical_cols:
            # Prefer categorical column with more unique values (but not too many)
            for col in categorical_cols:
                unique_count = len(set(row.get(col) for row in rows if row.get(col) is not None))
                if 2 <= unique_count <= 50:
                    x_field = col
                    break
            if not x_field:
                x_field = categorical_cols[0]
        else:
            x_field = columns[0] if columns else None
        
        # y_field should be numeric
        y_field = numeric_cols[0] if numeric_cols else (columns[-1] if columns else None)
    else:
        x_field = columns[0] if columns else None
        y_field = columns[1] if len(columns) > 1 else None
    
    return VizSpec(
        chart_type=chart_type,
        title=question[:50],
        x_field=x_field,
        y_field=y_field,
        aggregation=Aggregation.NONE,
        sort_order=SortOrder.DESC if semantic.intent == IntentType.RANKING else SortOrder.NONE
    )


def _generate_insights(question: str, columns: List[str], rows: List[dict]) -> List[str]:
    """生成简化洞察"""
    insights = []
    
    if not rows:
        insights.append("查询结果为空")
        return insights
    
    insights.append(f"共返回 {len(rows)} 条记录")
    
    # 尝试提取数值列的统计
    for col in columns[:3]:
        values = [row.get(col) for row in rows if row.get(col) is not None]
        if values and all(isinstance(v, (int, float)) for v in values):
            total = sum(values)
            avg = total / len(values)
            insights.append(f"{col}：总计 {total:.2f}，平均 {avg:.2f}")
    
    return insights[:5]
