"""
Observability Module - Structured Logging & Audit

Provides structured logging for BI analysis operations,
audit trail functionality, and observability utilities.

Phase 3 implementation for DataTalk BI Permission Upgrade.
"""

import time
import uuid
from datetime import datetime
from typing import Optional, Dict, Any, List
from dataclasses import dataclass, field, asdict
from enum import Enum
import json

from app.core.logging import get_logger
from app.core.metrics import (
    track_bi_analyze,
    track_bi_stage,
    track_sql_gen,
    track_schema_link,
    track_permission_inject
)

logger = get_logger(__name__)


class AnalyzeStage(str, Enum):
    """Stages of BI analysis pipeline."""
    INIT = "init"
    PERMISSION = "permission"
    SCHEMA_LINK = "schema_link"
    SQL_GEN = "sql_gen"
    SQL_VALIDATE = "sql_validate"
    PERMISSION_INJECT = "permission_inject"
    SQL_EXEC = "sql_exec"
    BI_GEN = "bi_gen"
    COMPLETE = "complete"
    ERROR = "error"


class AnalyzeStatus(str, Enum):
    """Status of BI analysis."""
    SUCCESS = "success"
    PARTIAL = "partial"  # SQL succeeded but BI gen failed
    FAILED = "failed"


@dataclass
class StageMetrics:
    """Metrics for a single stage."""
    stage: AnalyzeStage
    start_time: float = field(default_factory=time.time)
    end_time: Optional[float] = None
    duration_ms: int = 0
    success: bool = True
    error: Optional[str] = None
    metadata: Dict[str, Any] = field(default_factory=dict)
    
    def complete(self, success: bool = True, error: Optional[str] = None):
        """Mark stage as complete."""
        self.end_time = time.time()
        self.duration_ms = int((self.end_time - self.start_time) * 1000)
        self.success = success
        self.error = error


@dataclass
class AnalyzeTrace:
    """
    Complete trace of a BI analysis request.
    Used for structured logging and audit.
    """
    trace_id: str = field(default_factory=lambda: str(uuid.uuid4())[:8])
    tenant_id: int = 0
    user_id: int = 0
    datasource_id: str = ""
    question: str = ""
    
    # Timing
    start_time: float = field(default_factory=time.time)
    end_time: Optional[float] = None
    total_duration_ms: int = 0
    
    # Stages
    stages: List[StageMetrics] = field(default_factory=list)
    current_stage: Optional[AnalyzeStage] = None
    
    # Results
    status: AnalyzeStatus = AnalyzeStatus.SUCCESS
    generated_sql: str = ""
    row_count: int = 0
    chart_type: str = "table"
    
    # Permission
    is_admin: bool = False
    dept_ids: List[int] = field(default_factory=list)
    permission_injected: bool = False
    
    # Schema Linking
    total_tables: int = 0
    linked_tables: int = 0
    linking_method: str = ""
    
    # Error tracking
    error_stage: Optional[str] = None
    error_message: Optional[str] = None
    
    def start_stage(self, stage: AnalyzeStage, **metadata) -> StageMetrics:
        """Start a new stage."""
        self.current_stage = stage
        stage_metrics = StageMetrics(stage=stage, metadata=metadata)
        self.stages.append(stage_metrics)
        return stage_metrics
    
    def end_stage(self, success: bool = True, error: Optional[str] = None, **metadata):
        """End current stage."""
        if self.stages:
            current = self.stages[-1]
            current.complete(success, error)
            current.metadata.update(metadata)
            
            # Track metrics
            track_bi_stage(current.stage.value, current.duration_ms / 1000)
            
            if not success:
                self.error_stage = current.stage.value
                self.error_message = error
    
    def complete(self, status: AnalyzeStatus = AnalyzeStatus.SUCCESS):
        """Complete the trace."""
        self.end_time = time.time()
        self.total_duration_ms = int((self.end_time - self.start_time) * 1000)
        self.status = status
        self.current_stage = AnalyzeStage.COMPLETE
        
        # Track final metrics
        track_bi_analyze(
            datasource=self.datasource_id[:8] if self.datasource_id else "unknown",
            status=status.value,
            chart_type=self.chart_type
        )
    
    def to_log_dict(self) -> Dict[str, Any]:
        """Convert to dictionary for structured logging."""
        return {
            "trace_id": self.trace_id,
            "tenant_id": self.tenant_id,
            "user_id": self.user_id,
            "datasource_id": self.datasource_id,
            "question_length": len(self.question),
            "status": self.status.value,
            "total_duration_ms": self.total_duration_ms,
            "stages": [
                {
                    "stage": s.stage.value,
                    "duration_ms": s.duration_ms,
                    "success": s.success,
                    "error": s.error
                }
                for s in self.stages
            ],
            "sql_length": len(self.generated_sql),
            "row_count": self.row_count,
            "chart_type": self.chart_type,
            "is_admin": self.is_admin,
            "permission_injected": self.permission_injected,
            "total_tables": self.total_tables,
            "linked_tables": self.linked_tables,
            "linking_method": self.linking_method,
            "error_stage": self.error_stage,
            "error_message": self.error_message
        }
    
    def log_summary(self):
        """Log a summary of the trace."""
        log_data = self.to_log_dict()
        
        if self.status == AnalyzeStatus.SUCCESS:
            logger.info(
                f"[BI-ANALYZE] trace={self.trace_id} status=success "
                f"duration={self.total_duration_ms}ms rows={self.row_count} "
                f"chart={self.chart_type} tables={self.linked_tables}/{self.total_tables}",
                extra={"bi_trace": log_data}
            )
        else:
            logger.warning(
                f"[BI-ANALYZE] trace={self.trace_id} status={self.status.value} "
                f"duration={self.total_duration_ms}ms error_stage={self.error_stage} "
                f"error={self.error_message}",
                extra={"bi_trace": log_data}
            )


class AnalyzeTraceContext:
    """
    Context manager for BI analysis tracing.
    
    Usage:
        async with AnalyzeTraceContext(tenant_id, user_id, datasource_id, question) as trace:
            trace.start_stage(AnalyzeStage.SCHEMA_LINK)
            # ... do work
            trace.end_stage(success=True, table_count=10)
    """
    
    def __init__(
        self,
        tenant_id: int,
        user_id: int,
        datasource_id: str,
        question: str
    ):
        self.trace = AnalyzeTrace(
            tenant_id=tenant_id,
            user_id=user_id,
            datasource_id=datasource_id,
            question=question
        )
    
    async def __aenter__(self) -> AnalyzeTrace:
        self.trace.start_stage(AnalyzeStage.INIT)
        self.trace.end_stage(success=True)
        return self.trace
    
    async def __aexit__(self, exc_type, exc_val, exc_tb):
        if exc_type:
            self.trace.complete(AnalyzeStatus.FAILED)
            self.trace.error_message = str(exc_val) if exc_val else "Unknown error"
        else:
            # Determine final status
            failed_stages = [s for s in self.trace.stages if not s.success]
            if failed_stages:
                if self.trace.row_count > 0:
                    self.trace.complete(AnalyzeStatus.PARTIAL)
                else:
                    self.trace.complete(AnalyzeStatus.FAILED)
            else:
                self.trace.complete(AnalyzeStatus.SUCCESS)
        
        self.trace.log_summary()
        return False  # Don't suppress exceptions


def log_schema_linking(
    trace: AnalyzeTrace,
    total_tables: int,
    linked_tables: int,
    method: str,
    keywords: Optional[List[str]] = None
):
    """Log schema linking results."""
    trace.total_tables = total_tables
    trace.linked_tables = linked_tables
    trace.linking_method = method
    
    track_schema_link(method=method, table_count=linked_tables)
    
    logger.debug(
        f"[SCHEMA-LINK] trace={trace.trace_id} "
        f"tables={linked_tables}/{total_tables} method={method} "
        f"keywords={keywords[:5] if keywords else []}..."
    )


def log_permission_check(
    trace: AnalyzeTrace,
    is_admin: bool,
    dept_ids: List[int],
    injected: bool
):
    """Log permission check results."""
    trace.is_admin = is_admin
    trace.dept_ids = dept_ids
    trace.permission_injected = injected
    
    track_permission_inject(
        status="success" if injected or is_admin else "skipped",
        is_admin=is_admin
    )
    
    logger.debug(
        f"[PERMISSION] trace={trace.trace_id} "
        f"is_admin={is_admin} dept_count={len(dept_ids)} injected={injected}"
    )


def log_sql_generation(
    trace: AnalyzeTrace,
    sql: str,
    success: bool,
    has_union: bool = False
):
    """Log SQL generation results."""
    trace.generated_sql = sql
    
    track_sql_gen(
        status="success" if success else "failed",
        has_union=has_union
    )
    
    # Log SQL (truncated for safety)
    sql_preview = sql[:200] + "..." if len(sql) > 200 else sql
    logger.debug(
        f"[SQL-GEN] trace={trace.trace_id} "
        f"success={success} has_union={has_union} sql={sql_preview}"
    )


def log_sql_execution(
    trace: AnalyzeTrace,
    row_count: int,
    execution_ms: int,
    success: bool
):
    """Log SQL execution results."""
    trace.row_count = row_count
    
    logger.debug(
        f"[SQL-EXEC] trace={trace.trace_id} "
        f"success={success} rows={row_count} duration={execution_ms}ms"
    )


def log_bi_generation(
    trace: AnalyzeTrace,
    chart_type: str,
    success: bool,
    generation_ms: int
):
    """Log BI generation results."""
    trace.chart_type = chart_type
    
    logger.debug(
        f"[BI-GEN] trace={trace.trace_id} "
        f"success={success} chart={chart_type} duration={generation_ms}ms"
    )
