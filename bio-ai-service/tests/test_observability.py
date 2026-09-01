"""
Unit tests for Observability Module

Tests structured logging and metrics for BI analysis.
"""

import pytest
import time
from app.core.observability import (
    AnalyzeTrace,
    AnalyzeTraceContext,
    AnalyzeStage,
    AnalyzeStatus,
    StageMetrics,
    log_schema_linking,
    log_permission_check,
    log_sql_generation,
    log_sql_execution,
    log_bi_generation
)


class TestStageMetrics:
    """Test stage metrics."""
    
    def test_stage_metrics_creation(self):
        """Test creating stage metrics."""
        metrics = StageMetrics(stage=AnalyzeStage.SCHEMA_LINK)
        assert metrics.stage == AnalyzeStage.SCHEMA_LINK
        assert metrics.success is True
        assert metrics.end_time is None
    
    def test_stage_metrics_complete(self):
        """Test completing stage metrics."""
        metrics = StageMetrics(stage=AnalyzeStage.SQL_GEN)
        time.sleep(0.01)  # Small delay
        metrics.complete(success=True)
        
        assert metrics.end_time is not None
        assert metrics.duration_ms >= 0
        assert metrics.success is True
    
    def test_stage_metrics_complete_with_error(self):
        """Test completing stage metrics with error."""
        metrics = StageMetrics(stage=AnalyzeStage.SQL_EXEC)
        metrics.complete(success=False, error="Test error")
        
        assert metrics.success is False
        assert metrics.error == "Test error"


class TestAnalyzeTrace:
    """Test analyze trace."""
    
    def test_trace_creation(self):
        """Test creating analyze trace."""
        trace = AnalyzeTrace(
            tenant_id=1,
            user_id=100,
            datasource_id="test-ds",
            question="Test question"
        )
        
        assert trace.tenant_id == 1
        assert trace.user_id == 100
        assert trace.datasource_id == "test-ds"
        assert trace.question == "Test question"
        assert len(trace.trace_id) == 8
    
    def test_trace_start_stage(self):
        """Test starting a stage."""
        trace = AnalyzeTrace(tenant_id=1, user_id=1, datasource_id="ds", question="q")
        stage = trace.start_stage(AnalyzeStage.SCHEMA_LINK, extra_key="value")
        
        assert trace.current_stage == AnalyzeStage.SCHEMA_LINK
        assert len(trace.stages) == 1
        assert stage.metadata.get("extra_key") == "value"
    
    def test_trace_end_stage(self):
        """Test ending a stage."""
        trace = AnalyzeTrace(tenant_id=1, user_id=1, datasource_id="ds", question="q")
        trace.start_stage(AnalyzeStage.SQL_GEN)
        time.sleep(0.01)
        trace.end_stage(success=True, result_key="result")
        
        assert trace.stages[0].success is True
        assert trace.stages[0].duration_ms >= 0
        assert trace.stages[0].metadata.get("result_key") == "result"
    
    def test_trace_end_stage_with_error(self):
        """Test ending a stage with error."""
        trace = AnalyzeTrace(tenant_id=1, user_id=1, datasource_id="ds", question="q")
        trace.start_stage(AnalyzeStage.SQL_EXEC)
        trace.end_stage(success=False, error="SQL syntax error")
        
        assert trace.stages[0].success is False
        assert trace.error_stage == "sql_exec"
        assert trace.error_message == "SQL syntax error"
    
    def test_trace_complete_success(self):
        """Test completing trace successfully."""
        trace = AnalyzeTrace(tenant_id=1, user_id=1, datasource_id="ds", question="q")
        trace.row_count = 10
        trace.chart_type = "bar"
        trace.complete(AnalyzeStatus.SUCCESS)
        
        assert trace.status == AnalyzeStatus.SUCCESS
        assert trace.total_duration_ms >= 0
        assert trace.current_stage == AnalyzeStage.COMPLETE
    
    def test_trace_complete_failed(self):
        """Test completing trace with failure."""
        trace = AnalyzeTrace(tenant_id=1, user_id=1, datasource_id="ds", question="q")
        trace.complete(AnalyzeStatus.FAILED)
        
        assert trace.status == AnalyzeStatus.FAILED
    
    def test_trace_to_log_dict(self):
        """Test converting trace to log dictionary."""
        trace = AnalyzeTrace(
            tenant_id=1,
            user_id=100,
            datasource_id="test-ds",
            question="Test question"
        )
        trace.row_count = 50
        trace.chart_type = "line"
        trace.is_admin = False
        trace.complete(AnalyzeStatus.SUCCESS)
        
        log_dict = trace.to_log_dict()
        
        assert log_dict["tenant_id"] == 1
        assert log_dict["user_id"] == 100
        assert log_dict["datasource_id"] == "test-ds"
        assert log_dict["status"] == "success"
        assert log_dict["row_count"] == 50
        assert log_dict["chart_type"] == "line"
        assert log_dict["is_admin"] is False
    
    def test_trace_multiple_stages(self):
        """Test trace with multiple stages."""
        trace = AnalyzeTrace(tenant_id=1, user_id=1, datasource_id="ds", question="q")
        
        # Stage 1
        trace.start_stage(AnalyzeStage.SCHEMA_LINK)
        trace.end_stage(success=True)
        
        # Stage 2
        trace.start_stage(AnalyzeStage.SQL_GEN)
        trace.end_stage(success=True)
        
        # Stage 3
        trace.start_stage(AnalyzeStage.SQL_EXEC)
        trace.end_stage(success=True)
        
        assert len(trace.stages) == 3
        assert all(s.success for s in trace.stages)


class TestLoggingHelpers:
    """Test logging helper functions."""
    
    def test_log_schema_linking(self):
        """Test schema linking logging."""
        trace = AnalyzeTrace(tenant_id=1, user_id=1, datasource_id="ds", question="q")
        log_schema_linking(trace, total_tables=100, linked_tables=10, method="keyword", keywords=["test"])
        
        assert trace.total_tables == 100
        assert trace.linked_tables == 10
        assert trace.linking_method == "keyword"
    
    def test_log_permission_check(self):
        """Test permission check logging."""
        trace = AnalyzeTrace(tenant_id=1, user_id=1, datasource_id="ds", question="q")
        log_permission_check(trace, is_admin=False, dept_ids=[1, 2, 3], injected=True)
        
        assert trace.is_admin is False
        assert trace.dept_ids == [1, 2, 3]
        assert trace.permission_injected is True
    
    def test_log_sql_generation(self):
        """Test SQL generation logging."""
        trace = AnalyzeTrace(tenant_id=1, user_id=1, datasource_id="ds", question="q")
        log_sql_generation(trace, sql="SELECT * FROM test", success=True, has_union=False)
        
        assert trace.generated_sql == "SELECT * FROM test"
    
    def test_log_sql_execution(self):
        """Test SQL execution logging."""
        trace = AnalyzeTrace(tenant_id=1, user_id=1, datasource_id="ds", question="q")
        log_sql_execution(trace, row_count=50, execution_ms=100, success=True)
        
        assert trace.row_count == 50
    
    def test_log_bi_generation(self):
        """Test BI generation logging."""
        trace = AnalyzeTrace(tenant_id=1, user_id=1, datasource_id="ds", question="q")
        log_bi_generation(trace, chart_type="bar", success=True, generation_ms=200)
        
        assert trace.chart_type == "bar"


@pytest.mark.asyncio
class TestAnalyzeTraceContext:
    """Test analyze trace context manager."""
    
    async def test_context_success(self):
        """Test context manager with success."""
        async with AnalyzeTraceContext(
            tenant_id=1,
            user_id=100,
            datasource_id="test-ds",
            question="Test question"
        ) as trace:
            trace.row_count = 10
            trace.start_stage(AnalyzeStage.SQL_GEN)
            trace.end_stage(success=True)
        
        assert trace.status == AnalyzeStatus.SUCCESS
    
    async def test_context_with_failed_stage(self):
        """Test context manager with failed stage."""
        async with AnalyzeTraceContext(
            tenant_id=1,
            user_id=100,
            datasource_id="test-ds",
            question="Test question"
        ) as trace:
            trace.start_stage(AnalyzeStage.SQL_EXEC)
            trace.end_stage(success=False, error="SQL error")
        
        assert trace.status == AnalyzeStatus.FAILED
    
    async def test_context_partial_success(self):
        """Test context manager with partial success."""
        async with AnalyzeTraceContext(
            tenant_id=1,
            user_id=100,
            datasource_id="test-ds",
            question="Test question"
        ) as trace:
            trace.row_count = 10  # Has data
            trace.start_stage(AnalyzeStage.SQL_EXEC)
            trace.end_stage(success=True)
            trace.start_stage(AnalyzeStage.BI_GEN)
            trace.end_stage(success=False, error="BI gen failed")
        
        assert trace.status == AnalyzeStatus.PARTIAL


class TestAnalyzeStages:
    """Test analyze stage enum."""
    
    def test_all_stages_defined(self):
        """Test all expected stages are defined."""
        expected = ["init", "permission", "schema_link", "sql_gen", 
                   "sql_validate", "permission_inject", "sql_exec", 
                   "bi_gen", "complete", "error"]
        
        actual = [s.value for s in AnalyzeStage]
        
        for exp in expected:
            assert exp in actual


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
