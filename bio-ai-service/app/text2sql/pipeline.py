"""
Unified Text2SQL Pipeline

Single source of truth for Text2SQL execution.
Consolidates orchestration from /data-chat/query, /analyze, workflow tools/templates.

Phase A1: Accuracy improvements - unified orchestration
"""

import time
from typing import Optional, List, Dict, Any
from dataclasses import dataclass, field
from enum import Enum

from app.core.logging import get_logger
from app.core.config import settings
from app.datasource.models import TableSchema, DatabaseSchema

logger = get_logger(__name__)


class PipelineStage(str, Enum):
    """Pipeline execution stages."""
    SCHEMA_LINK = "schema_link"
    SQL_GENERATE = "sql_generate"
    SQL_VALIDATE = "sql_validate"
    PERMISSION_INJECT = "permission_inject"
    SQL_EXECUTE = "sql_execute"
    REPAIR = "repair"


@dataclass
class UserContext:
    """User context for pipeline execution."""
    tenant_id: int
    user_id: int
    is_admin: bool = False
    dept_ids: List[int] = field(default_factory=list)
    access_token: Optional[str] = None


@dataclass
class PipelineOptions:
    """Options for pipeline execution."""
    primary_tables: Optional[List[str]] = None
    top_k: int = 10
    max_retries: int = 2
    enable_repair: bool = True
    enable_tenant_filter: bool = True
    enable_dept_filter: bool = True
    max_rows: int = 10000
    timeout_seconds: int = 30


@dataclass
class PipelineTrace:
    """Trace information for pipeline execution."""
    trace_id: str = ""
    stages: Dict[str, Dict[str, Any]] = field(default_factory=dict)
    start_time: float = 0.0
    end_time: float = 0.0
    
    def start_stage(self, stage: PipelineStage) -> None:
        self.stages[stage.value] = {"start_time": time.time(), "success": None}
    
    def end_stage(self, stage: PipelineStage, success: bool, **kwargs) -> None:
        if stage.value in self.stages:
            self.stages[stage.value]["end_time"] = time.time()
            self.stages[stage.value]["success"] = success
            self.stages[stage.value]["duration_ms"] = int(
                (self.stages[stage.value]["end_time"] - self.stages[stage.value]["start_time"]) * 1000
            )
            self.stages[stage.value].update(kwargs)
    
    def get_total_duration_ms(self) -> int:
        if self.end_time and self.start_time:
            return int((self.end_time - self.start_time) * 1000)
        return 0


@dataclass
class PipelineResult:
    """Result of pipeline execution."""
    success: bool = False
    question: str = ""
    
    # SQL stages
    generated_sql: str = ""
    validated_sql: str = ""
    final_sql: str = ""  # After permission injection
    
    # Execution result
    columns: List[str] = field(default_factory=list)
    rows: List[Dict[str, Any]] = field(default_factory=list)
    row_count: int = 0
    execution_time_ms: float = 0.0
    truncated: bool = False
    
    # Metadata
    linked_tables: List[str] = field(default_factory=list)
    linking_method: str = ""
    repair_attempts: int = 0
    
    # Error info
    error: Optional[str] = None
    error_stage: Optional[str] = None
    
    # Trace
    trace: PipelineTrace = field(default_factory=PipelineTrace)


class Text2SQLPipeline:
    """
    Unified Text2SQL Pipeline.
    
    Centralizes:
    - Schema linking
    - SQL generation
    - Validation/sanitization
    - Permission injection (tenant/dept)
    - Execution
    - Error handling + repair
    """
    
    def __init__(self):
        self._schema_linker = None
        self._sql_generator = None
        self._sql_validator = None
        self._sql_rewriter = None
    
    @property
    def schema_linker(self):
        if self._schema_linker is None:
            from app.text2sql.schema_linker import get_schema_linker, SchemaLinkerConfig
            self._schema_linker = get_schema_linker(SchemaLinkerConfig(
                top_k=settings.schema_link_top_k,
                candidate_k=getattr(settings, "schema_link_candidate_k", settings.schema_link_top_k),
                enable_llm_refine=getattr(settings, "enable_schema_link_llm_refine", False),
            ))
        return self._schema_linker
    
    @property
    def sql_generator(self):
        if self._sql_generator is None:
            from app.text2sql.sql_generator import SQLGenerator
            self._sql_generator = SQLGenerator()
        return self._sql_generator
    
    @property
    def sql_validator(self):
        if self._sql_validator is None:
            from app.text2sql.sql_validator import SQLValidator
            self._sql_validator = SQLValidator(max_result_rows=settings.sql_max_rows)
        return self._sql_validator
    
    @property
    def sql_rewriter(self):
        if self._sql_rewriter is None:
            from app.text2sql.sql_rewriter import SQLRewriter
            self._sql_rewriter = SQLRewriter(
                dialect="mysql",
                dept_column="dept_id",
                exempt_tables={t.lower() for t in getattr(settings, "sql_tenant_exempt_tables", [])},
            )
        return self._sql_rewriter
    
    async def run(
        self,
        question: str,
        tables: List[TableSchema],
        engine,
        dialect: str,
        user_ctx: UserContext,
        options: Optional[PipelineOptions] = None,
        schema_info: Optional[Dict[str, List[str]]] = None,
    ) -> PipelineResult:
        """
        Run the Text2SQL pipeline.
        
        Args:
            question: Natural language question
            tables: List of available tables (from datasource schema)
            engine: SQLAlchemy engine for execution
            dialect: Database dialect (mysql, postgresql)
            user_ctx: User context (tenant, permissions)
            options: Pipeline options
            schema_info: Dict of {table_name: [column_names]} for safe injection
        
        Returns:
            PipelineResult with SQL, execution results, and trace
        """
        options = options or PipelineOptions()
        result = PipelineResult(question=question)
        result.trace.trace_id = f"t2s_{int(time.time() * 1000)}"
        result.trace.start_time = time.time()
        
        # Build schema_info if not provided
        if schema_info is None:
            schema_info = {t.name.lower(): [c.name for c in t.columns] for t in tables}
        
        try:
            # Stage 1: Schema Linking
            linked_schema, schema_prompt = await self._stage_schema_link(
                question=question,
                tables=tables,
                options=options,
                result=result,
            )
            
            # Stage 2: SQL Generation
            generated_sql = await self._stage_sql_generate(
                question=question,
                schema_prompt=schema_prompt,
                dialect=dialect,
                result=result,
                primary_tables=options.primary_tables,
            )
            
            if generated_sql.upper().startswith("UNSUPPORTED"):
                result.error = generated_sql
                result.error_stage = PipelineStage.SQL_GENERATE.value
                result.trace.end_time = time.time()
                return result
            
            # Stage 3: SQL Validation
            validated_sql = await self._stage_sql_validate(
                sql=generated_sql,
                dialect=dialect,
                result=result,
            )
            
            # Stage 4: Permission Injection
            final_sql = await self._stage_permission_inject(
                sql=validated_sql,
                user_ctx=user_ctx,
                schema_info=schema_info,
                options=options,
                result=result,
            )
            
            # Stage 5: SQL Execution (with repair loop)
            await self._stage_sql_execute_with_repair(
                sql=final_sql,
                engine=engine,
                question=question,
                schema_prompt=schema_prompt,
                dialect=dialect,
                user_ctx=user_ctx,
                schema_info=schema_info,
                options=options,
                result=result,
            )
            
        except Exception as e:
            logger.error(f"Pipeline failed: {e}")
            result.error = str(e)
            if not result.error_stage:
                result.error_stage = "unknown"
        
        result.trace.end_time = time.time()
        return result
    
    async def _stage_schema_link(
        self,
        question: str,
        tables: List[TableSchema],
        options: PipelineOptions,
        result: PipelineResult,
    ) -> tuple:
        """Stage 1: Schema Linking."""
        result.trace.start_stage(PipelineStage.SCHEMA_LINK)
        
        try:
            if options.primary_tables and len(options.primary_tables) > 0:
                linked_schema = self.schema_linker.link_with_primary_tables(
                    question=question,
                    tables=tables,
                    primary_tables=options.primary_tables,
                    top_k=options.top_k,
                    include_related=True,
                )
                logger.info(f"Primary table linking: {options.primary_tables} -> {len(linked_schema.tables)} tables")
            else:
                linked_schema = self.schema_linker.link_with_fallback(
                    question=question,
                    tables=tables,
                    top_k=options.top_k,
                    fallback_to_all=True,
                    max_fallback_tables=settings.schema_link_fallback_tables,
                )
                logger.info(f"Schema linking: {linked_schema.total_tables_scanned} -> {len(linked_schema.tables)} tables")
            
            schema_prompt = self.schema_linker.to_prompt(linked_schema, include_scores=False)
            
            result.linked_tables = [t.name for t in linked_schema.tables]
            result.linking_method = linked_schema.linking_method
            
            result.trace.end_stage(
                PipelineStage.SCHEMA_LINK,
                success=True,
                table_count=len(linked_schema.tables),
                method=linked_schema.linking_method,
            )
            
            return linked_schema, schema_prompt
            
        except Exception as e:
            logger.error(f"Schema linking failed: {e}")
            result.trace.end_stage(PipelineStage.SCHEMA_LINK, success=False, error=str(e))
            raise
    
    async def _stage_sql_generate(
        self,
        question: str,
        schema_prompt: str,
        dialect: str,
        result: PipelineResult,
        primary_tables: Optional[List[str]] = None,
    ) -> str:
        """Stage 2: SQL Generation."""
        result.trace.start_stage(PipelineStage.SQL_GENERATE)
        
        try:
            sql = await self.sql_generator.generate(
                question=question,
                schema_prompt=schema_prompt,
                dialect=dialect,
                primary_tables=primary_tables,
            )
            
            result.generated_sql = sql
            result.trace.end_stage(
                PipelineStage.SQL_GENERATE,
                success=True,
                sql_length=len(sql),
            )
            
            return sql
            
        except Exception as e:
            logger.error(f"SQL generation failed: {e}")
            result.error = f"SQL生成失败: {e}"
            result.error_stage = PipelineStage.SQL_GENERATE.value
            result.trace.end_stage(PipelineStage.SQL_GENERATE, success=False, error=str(e))
            raise
    
    async def _stage_sql_validate(
        self,
        sql: str,
        dialect: str,
        result: PipelineResult,
    ) -> str:
        """Stage 3: SQL Validation."""
        result.trace.start_stage(PipelineStage.SQL_VALIDATE)
        
        try:
            from app.text2sql.sql_validator import SQLValidator, SQLValidationError
            
            validator = SQLValidator(max_result_rows=settings.sql_max_rows, dialect=dialect)
            validated_sql = validator.validate_and_sanitize(sql)
            
            result.validated_sql = validated_sql
            result.trace.end_stage(PipelineStage.SQL_VALIDATE, success=True)
            
            return validated_sql
            
        except SQLValidationError as e:
            logger.warning(f"SQL validation failed: {e}")
            result.error = f"SQL安全校验失败: {e.message}"
            result.error_stage = PipelineStage.SQL_VALIDATE.value
            result.trace.end_stage(PipelineStage.SQL_VALIDATE, success=False, error=e.message)
            raise
    
    async def _stage_permission_inject(
        self,
        sql: str,
        user_ctx: UserContext,
        schema_info: Dict[str, List[str]],
        options: PipelineOptions,
        result: PipelineResult,
    ) -> str:
        """Stage 4: Permission Injection (tenant + dept)."""
        result.trace.start_stage(PipelineStage.PERMISSION_INJECT)
        
        final_sql = sql
        injected_tenant = False
        injected_dept = False
        
        try:
            # Inject tenant filter
            if options.enable_tenant_filter:
                try:
                    final_sql = self.sql_rewriter.inject_tenant_filter_safe(
                        final_sql,
                        tenant_id=user_ctx.tenant_id,
                        schema_info=schema_info,
                    )
                    injected_tenant = True
                except Exception as e:
                    logger.warning(f"Tenant filter injection skipped: {e}")
            
            # Inject dept filter
            if (options.enable_dept_filter and 
                settings.enable_dept_permission and 
                not user_ctx.is_admin and 
                user_ctx.dept_ids):
                try:
                    final_sql = self.sql_rewriter.inject_dept_filter_safe(
                        final_sql,
                        dept_ids=user_ctx.dept_ids,
                        schema_info=schema_info,
                        is_admin=user_ctx.is_admin,
                    )
                    injected_dept = True
                except Exception as e:
                    logger.warning(f"Dept filter injection skipped: {e}")
            
            # Enforce limit
            final_sql = self.sql_rewriter.enforce_limit(final_sql, max_rows=options.max_rows)
            
            result.final_sql = final_sql
            result.trace.end_stage(
                PipelineStage.PERMISSION_INJECT,
                success=True,
                injected_tenant=injected_tenant,
                injected_dept=injected_dept,
            )
            
            return final_sql
            
        except Exception as e:
            logger.error(f"Permission injection failed: {e}")
            result.error = f"权限注入失败: {e}"
            result.error_stage = PipelineStage.PERMISSION_INJECT.value
            result.trace.end_stage(PipelineStage.PERMISSION_INJECT, success=False, error=str(e))
            raise
    
    async def _stage_sql_execute_with_repair(
        self,
        sql: str,
        engine,
        question: str,
        schema_prompt: str,
        dialect: str,
        user_ctx: UserContext,
        schema_info: Dict[str, List[str]],
        options: PipelineOptions,
        result: PipelineResult,
    ) -> None:
        """Stage 5: SQL Execution with repair loop."""
        from app.text2sql.sql_executor import SQLExecutor
        
        result.trace.start_stage(PipelineStage.SQL_EXECUTE)
        
        executor = SQLExecutor(
            engine,
            timeout_seconds=options.timeout_seconds,
            max_rows=options.max_rows,
        )
        
        current_sql = sql
        exec_result = await executor.execute(current_sql)
        
        # Handle tenant_id column missing error - retry without tenant filter
        if (not exec_result.success and 
            exec_result.error and 
            "Unknown column" in exec_result.error and 
            "tenant_id" in exec_result.error):
            logger.warning(f"SQL failed due to tenant_id missing, retrying without tenant filter")
            
            # Rebuild SQL without tenant filter
            retry_sql = result.validated_sql
            if settings.enable_dept_permission and not user_ctx.is_admin and user_ctx.dept_ids:
                try:
                    retry_sql = self.sql_rewriter.inject_dept_filter_safe(
                        retry_sql,
                        dept_ids=user_ctx.dept_ids,
                        schema_info=schema_info,
                        is_admin=user_ctx.is_admin,
                    )
                except Exception:
                    pass
            retry_sql = self.sql_rewriter.enforce_limit(retry_sql, max_rows=options.max_rows)
            
            exec_result = await executor.execute(retry_sql)
            if exec_result.success:
                current_sql = retry_sql
                result.final_sql = current_sql
        
        # Repair loop for schema-related errors
        if not exec_result.success and options.enable_repair:
            repair_result = await self._repair_and_retry(
                error=exec_result.error,
                question=question,
                schema_prompt=schema_prompt,
                dialect=dialect,
                executor=executor,
                user_ctx=user_ctx,
                schema_info=schema_info,
                options=options,
                result=result,
            )
            if repair_result:
                exec_result = repair_result
        
        if exec_result.success:
            result.success = True
            result.columns = exec_result.columns
            result.rows = exec_result.rows
            result.row_count = exec_result.row_count
            result.execution_time_ms = exec_result.execution_time_ms
            result.truncated = exec_result.truncated
            result.trace.end_stage(
                PipelineStage.SQL_EXECUTE,
                success=True,
                row_count=exec_result.row_count,
                execution_ms=int(exec_result.execution_time_ms),
            )
        else:
            result.error = f"SQL执行失败: {exec_result.error}"
            result.error_stage = PipelineStage.SQL_EXECUTE.value
            result.trace.end_stage(
                PipelineStage.SQL_EXECUTE,
                success=False,
                error=exec_result.error,
            )
    
    async def _repair_and_retry(
        self,
        error: str,
        question: str,
        schema_prompt: str,
        dialect: str,
        executor,
        user_ctx: UserContext,
        schema_info: Dict[str, List[str]],
        options: PipelineOptions,
        result: PipelineResult,
    ):
        """Attempt to repair SQL based on execution error."""
        result.trace.start_stage(PipelineStage.REPAIR)
        
        # Check if error is repairable (schema-related)
        repairable_patterns = [
            "Unknown column",
            "Unknown table",
            "doesn't exist",
            "ambiguous",
            "Duplicate column",
        ]
        
        is_repairable = any(pattern.lower() in error.lower() for pattern in repairable_patterns)
        
        if not is_repairable:
            result.trace.end_stage(PipelineStage.REPAIR, success=False, reason="not_repairable")
            return None
        
        for attempt in range(options.max_retries):
            result.repair_attempts += 1
            logger.info(f"Repair attempt {result.repair_attempts}: {error[:100]}...")
            
            try:
                # Use generate_with_retry which includes error feedback
                repaired_sql = await self.sql_generator.generate_with_retry(
                    question=question,
                    schema_prompt=schema_prompt,
                    error_feedback=error,
                    dialect=dialect,
                    max_retries=0,  # We handle retries ourselves
                )
                
                if repaired_sql.upper().startswith("UNSUPPORTED"):
                    continue
                
                # Validate
                from app.text2sql.sql_validator import SQLValidator, SQLValidationError
                validator = SQLValidator(max_result_rows=options.max_rows, dialect=dialect)
                
                try:
                    repaired_sql = validator.validate_and_sanitize(repaired_sql)
                except SQLValidationError:
                    continue
                
                # Inject permissions
                try:
                    repaired_sql = self.sql_rewriter.inject_tenant_filter_safe(
                        repaired_sql,
                        tenant_id=user_ctx.tenant_id,
                        schema_info=schema_info,
                    )
                except Exception:
                    pass
                
                if settings.enable_dept_permission and not user_ctx.is_admin and user_ctx.dept_ids:
                    try:
                        repaired_sql = self.sql_rewriter.inject_dept_filter_safe(
                            repaired_sql,
                            dept_ids=user_ctx.dept_ids,
                            schema_info=schema_info,
                            is_admin=user_ctx.is_admin,
                        )
                    except Exception:
                        pass
                
                repaired_sql = self.sql_rewriter.enforce_limit(repaired_sql, max_rows=options.max_rows)
                
                # Execute
                exec_result = await executor.execute(repaired_sql)
                
                if exec_result.success:
                    result.final_sql = repaired_sql
                    result.trace.end_stage(
                        PipelineStage.REPAIR,
                        success=True,
                        attempts=result.repair_attempts,
                    )
                    return exec_result
                else:
                    error = exec_result.error  # Update error for next attempt
                    
            except Exception as e:
                logger.warning(f"Repair attempt {result.repair_attempts} failed: {e}")
                continue
        
        result.trace.end_stage(
            PipelineStage.REPAIR,
            success=False,
            attempts=result.repair_attempts,
        )
        return None


# Singleton instance
_pipeline: Optional[Text2SQLPipeline] = None


def get_pipeline() -> Text2SQLPipeline:
    """Get or create the pipeline singleton."""
    global _pipeline
    if _pipeline is None:
        _pipeline = Text2SQLPipeline()
    return _pipeline
