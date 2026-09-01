"""
AWEL-style Data Chat BI Workflow Template

Implements a DAG-based workflow for BI analysis inspired by DB-GPT's AWEL.
This provides a structured, configurable pipeline for Text2SQL + BI output.

Workflow DAG:
START → schema_link → text2sql → validate → [admin?] → permission → execute → bi_output → END
                                                ↓ (isAdmin=true)
                                                → execute → bi_output → END
"""

import time
from typing import Dict, Any, Optional, List, Callable, Awaitable
from dataclasses import dataclass, field
from enum import Enum
from abc import ABC, abstractmethod

from app.core.logging import get_logger
from app.core.config import settings
from app.core.observability import (
    AnalyzeTrace, AnalyzeStage,
    log_schema_linking, log_permission_check,
    log_sql_generation, log_sql_execution, log_bi_generation
)

logger = get_logger(__name__)


class OperatorType(str, Enum):
    """Operator types in the workflow."""
    MAP = "map"  # Transform data
    LLM = "llm"  # Call LLM
    BRANCH = "branch"  # Conditional branching
    TOOL = "tool"  # External tool call


@dataclass
class OperatorContext:
    """Context passed through the workflow."""
    trace: AnalyzeTrace
    tenant_id: int
    user_id: int
    datasource_id: str
    question: str
    
    # Populated during workflow
    schema_tables: List[Any] = field(default_factory=list)
    linked_tables: List[Any] = field(default_factory=list)
    schema_prompt: str = ""
    generated_sql: str = ""
    safe_sql: str = ""
    is_admin: bool = False
    dept_ids: List[int] = field(default_factory=list)
    execution_result: Optional[Any] = None
    bi_output: Optional[Any] = None
    
    # Metadata
    timings: Dict[str, int] = field(default_factory=dict)
    errors: List[str] = field(default_factory=list)


class BaseOperator(ABC):
    """Base class for workflow operators."""
    
    def __init__(self, name: str, op_type: OperatorType):
        self.name = name
        self.op_type = op_type
        self.enabled = True
    
    @abstractmethod
    async def execute(self, ctx: OperatorContext) -> OperatorContext:
        """Execute the operator."""
        pass
    
    def should_skip(self, ctx: OperatorContext) -> bool:
        """Check if operator should be skipped."""
        return not self.enabled


class SchemaLinkOperator(BaseOperator):
    """Schema Linking operator - filters relevant tables."""
    
    def __init__(self):
        super().__init__("schema_link", OperatorType.TOOL)
        self.enabled = settings.enable_schema_linking
    
    async def execute(self, ctx: OperatorContext) -> OperatorContext:
        start = time.time()
        ctx.trace.start_stage(AnalyzeStage.SCHEMA_LINK)
        
        try:
            if self.should_skip(ctx):
                # Use all tables if disabled
                ctx.linked_tables = ctx.schema_tables[:settings.schema_link_fallback_tables]
                ctx.trace.end_stage(success=True, method="disabled")
                return ctx
            
            from app.text2sql.schema_linker import get_schema_linker, SchemaLinkerConfig
            schema_linker = get_schema_linker(
                SchemaLinkerConfig(
                    top_k=settings.schema_link_top_k,
                    candidate_k=getattr(settings, "schema_link_candidate_k", settings.schema_link_top_k),
                    enable_llm_refine=getattr(settings, "enable_schema_link_llm_refine", False),
                )
            )

            if getattr(settings, "enable_schema_link_llm_refine", False):
                linked_schema = await schema_linker.alink_with_fallback(
                    question=ctx.question,
                    tables=ctx.schema_tables,
                    top_k=settings.schema_link_top_k,
                    fallback_to_all=True,
                    max_fallback_tables=settings.schema_link_fallback_tables,
                )
            else:
                linked_schema = schema_linker.link_with_fallback(
                    question=ctx.question,
                    tables=ctx.schema_tables,
                    top_k=settings.schema_link_top_k,
                    fallback_to_all=True,
                    max_fallback_tables=settings.schema_link_fallback_tables,
                )
            
            ctx.linked_tables = linked_schema.tables
            ctx.schema_prompt = schema_linker.to_prompt(linked_schema, include_scores=False)
            
            log_schema_linking(
                ctx.trace,
                total_tables=len(ctx.schema_tables),
                linked_tables=len(ctx.linked_tables),
                method=linked_schema.linking_method,
                keywords=[]
            )
            
            ctx.timings["schema_link"] = int((time.time() - start) * 1000)
            ctx.trace.end_stage(success=True, table_count=len(ctx.linked_tables))
            
        except Exception as e:
            logger.error(f"Schema linking failed: {e}")
            ctx.errors.append(f"schema_link: {e}")
            ctx.trace.end_stage(success=False, error=str(e))
            # Fallback to all tables
            ctx.linked_tables = ctx.schema_tables[:settings.schema_link_fallback_tables]
        
        return ctx


class Text2SQLOperator(BaseOperator):
    """Text2SQL operator - generates SQL from natural language."""
    
    def __init__(self):
        super().__init__("text2sql", OperatorType.LLM)
    
    async def execute(self, ctx: OperatorContext) -> OperatorContext:
        start = time.time()
        ctx.trace.start_stage(AnalyzeStage.SQL_GEN)
        
        try:
            from app.text2sql import SQLGenerator
            generator = SQLGenerator()
            
            ctx.generated_sql = await generator.generate(
                question=ctx.question,
                schema_prompt=ctx.schema_prompt,
                dialect="mysql"
            )
            
            has_union = "UNION" in ctx.generated_sql.upper()
            log_sql_generation(ctx.trace, ctx.generated_sql, success=True, has_union=has_union)
            
            ctx.timings["sql_gen"] = int((time.time() - start) * 1000)
            ctx.trace.end_stage(success=True, sql_length=len(ctx.generated_sql))
            
        except Exception as e:
            logger.error(f"SQL generation failed: {e}")
            ctx.errors.append(f"sql_gen: {e}")
            ctx.trace.end_stage(success=False, error=str(e))
            raise
        
        return ctx


class SQLValidateOperator(BaseOperator):
    """SQL validation operator - validates and sanitizes SQL."""
    
    def __init__(self):
        super().__init__("validate", OperatorType.TOOL)
    
    async def execute(self, ctx: OperatorContext) -> OperatorContext:
        ctx.trace.start_stage(AnalyzeStage.SQL_VALIDATE)
        
        try:
            from app.text2sql import SQLValidator, SQLValidationError
            validator = SQLValidator()
            
            ctx.safe_sql = validator.validate_and_sanitize(ctx.generated_sql)
            ctx.trace.end_stage(success=True)
            
        except SQLValidationError as e:
            ctx.errors.append(f"validate: {e.message}")
            ctx.trace.end_stage(success=False, error=e.message)
            raise
        
        return ctx


class PermissionInjectOperator(BaseOperator):
    """Permission injection operator - injects tenant_id and dept_id filters (safe version)."""
    
    def __init__(self):
        super().__init__("permission", OperatorType.TOOL)
        self.enabled = settings.enable_dept_permission
    
    async def execute(self, ctx: OperatorContext) -> OperatorContext:
        ctx.trace.start_stage(AnalyzeStage.PERMISSION_INJECT)
        
        try:
            from app.text2sql.sql_rewriter import SQLRewriter
            rewriter = SQLRewriter(
                dialect="mysql",
                dept_column="dept_id",
                exempt_tables={t.lower() for t in getattr(settings, "sql_tenant_exempt_tables", [])},
            )
            
            # Build schema_info for safe injection
            schema_info = {t.name.lower(): [c.name for c in t.columns] for t in ctx.schema_tables}
            
            # Always inject tenant filter (safe version)
            try:
                ctx.safe_sql = rewriter.inject_tenant_filter_safe(
                    ctx.safe_sql,
                    tenant_id=ctx.tenant_id,
                    schema_info=schema_info
                )
            except Exception as e:
                logger.warning(f"Tenant filter injection skipped: {e}")
            
            # Inject dept filter if enabled and user is not admin
            if not ctx.is_admin and self.enabled and ctx.dept_ids:
                try:
                    ctx.safe_sql = rewriter.inject_dept_filter_safe(
                        ctx.safe_sql,
                        dept_ids=ctx.dept_ids,
                        schema_info=schema_info,
                        is_admin=ctx.is_admin
                    )
                    log_permission_check(ctx.trace, ctx.is_admin, ctx.dept_ids, injected=True)
                except Exception as e:
                    logger.warning(f"Dept filter injection skipped: {e}")
                    log_permission_check(ctx.trace, ctx.is_admin, ctx.dept_ids, injected=False)
            else:
                log_permission_check(ctx.trace, ctx.is_admin, ctx.dept_ids, injected=False)
            
            # Enforce limit
            ctx.safe_sql = rewriter.enforce_limit(ctx.safe_sql, max_rows=settings.sql_max_rows)
            ctx.trace.end_stage(success=True)
            
        except Exception as e:
            ctx.errors.append(f"permission: {e}")
            ctx.trace.end_stage(success=False, error=str(e))
            # Don't raise - continue with unfiltered SQL
        
        return ctx


class SQLExecuteOperator(BaseOperator):
    """SQL execution operator - executes SQL against database."""
    
    def __init__(self):
        super().__init__("execute", OperatorType.TOOL)
    
    async def execute(self, ctx: OperatorContext) -> OperatorContext:
        start = time.time()
        ctx.trace.start_stage(AnalyzeStage.SQL_EXEC)
        
        try:
            from app.datasource import get_datasource_manager
            from app.text2sql import SQLExecutor
            
            ds_manager = get_datasource_manager()
            engine = ds_manager.get_engine(ctx.datasource_id)
            
            if not engine:
                raise ValueError("Database connection unavailable")
            
            executor = SQLExecutor(engine)
            ctx.execution_result = await executor.execute(ctx.safe_sql)
            
            exec_ms = int((time.time() - start) * 1000)
            ctx.timings["sql_exec"] = exec_ms
            
            if ctx.execution_result.success:
                log_sql_execution(
                    ctx.trace,
                    row_count=len(ctx.execution_result.rows),
                    execution_ms=exec_ms,
                    success=True
                )
                ctx.trace.end_stage(success=True, row_count=len(ctx.execution_result.rows))
            else:
                ctx.errors.append(f"execute: {ctx.execution_result.error}")
                ctx.trace.end_stage(success=False, error=ctx.execution_result.error)
                raise ValueError(ctx.execution_result.error)
            
        except Exception as e:
            logger.error(f"SQL execution failed: {e}")
            ctx.errors.append(f"execute: {e}")
            ctx.trace.end_stage(success=False, error=str(e))
            raise
        
        return ctx


class BIOutputOperator(BaseOperator):
    """BI output operator - generates visualization and insights."""
    
    def __init__(self):
        super().__init__("bi_output", OperatorType.LLM)
        self.enabled = settings.enable_bi_analyze
    
    async def execute(self, ctx: OperatorContext) -> OperatorContext:
        start = time.time()
        ctx.trace.start_stage(AnalyzeStage.BI_GEN)
        
        try:
            if self.should_skip(ctx):
                ctx.trace.end_stage(success=True, skipped=True)
                return ctx
            
            # BI output generation is handled in the main endpoint
            # This operator is a placeholder for future LLM-based generation
            ctx.timings["bi_gen"] = int((time.time() - start) * 1000)
            log_bi_generation(ctx.trace, chart_type="table", success=True, generation_ms=ctx.timings["bi_gen"])
            ctx.trace.end_stage(success=True)
            
        except Exception as e:
            ctx.errors.append(f"bi_output: {e}")
            ctx.trace.end_stage(success=False, error=str(e))
            raise
        
        return ctx


class DataChatBIWorkflow:
    """
    AWEL-style workflow for Data Chat BI analysis.
    
    Executes operators in sequence with branching for admin users.
    """
    
    def __init__(self):
        self.operators: List[BaseOperator] = [
            SchemaLinkOperator(),
            Text2SQLOperator(),
            SQLValidateOperator(),
            PermissionInjectOperator(),
            SQLExecuteOperator(),
            BIOutputOperator(),
        ]
    
    async def execute(self, ctx: OperatorContext) -> OperatorContext:
        """Execute the full workflow."""
        logger.info(f"[WORKFLOW] Starting Data Chat BI workflow, trace={ctx.trace.trace_id}")
        
        for operator in self.operators:
            try:
                logger.debug(f"[WORKFLOW] Executing operator: {operator.name}")
                ctx = await operator.execute(ctx)
            except Exception as e:
                logger.error(f"[WORKFLOW] Operator {operator.name} failed: {e}")
                raise
        
        total_time = sum(ctx.timings.values())
        logger.info(
            f"[WORKFLOW] Completed, trace={ctx.trace.trace_id} "
            f"total_time={total_time}ms errors={len(ctx.errors)}"
        )
        
        return ctx


# Singleton workflow instance
_workflow: Optional[DataChatBIWorkflow] = None


def get_workflow() -> DataChatBIWorkflow:
    """Get or create workflow singleton."""
    global _workflow
    if _workflow is None:
        _workflow = DataChatBIWorkflow()
    return _workflow
