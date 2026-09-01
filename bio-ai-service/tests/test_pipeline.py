"""
Tests for Text2SQL Pipeline module.
"""

import pytest
from unittest.mock import Mock, AsyncMock, patch, MagicMock
from dataclasses import dataclass
from typing import List

from app.text2sql.pipeline import (
    Text2SQLPipeline, get_pipeline,
    PipelineResult, PipelineOptions, UserContext, PipelineTrace, PipelineStage
)


class TestPipelineDataclasses:
    """Test pipeline data structures."""
    
    def test_user_context_creation(self):
        """Test UserContext creation."""
        ctx = UserContext(tenant_id=1, user_id=100, is_admin=True, dept_ids=[1, 2, 3])
        assert ctx.tenant_id == 1
        assert ctx.user_id == 100
        assert ctx.is_admin is True
        assert ctx.dept_ids == [1, 2, 3]
    
    def test_user_context_defaults(self):
        """Test UserContext default values."""
        ctx = UserContext(tenant_id=1, user_id=100)
        assert ctx.is_admin is False
        assert ctx.dept_ids == []
        assert ctx.access_token is None
    
    def test_pipeline_options_defaults(self):
        """Test PipelineOptions default values."""
        opts = PipelineOptions()
        assert opts.primary_tables is None
        assert opts.top_k == 10
        assert opts.max_retries == 2
        assert opts.enable_repair is True
        assert opts.enable_tenant_filter is True
        assert opts.enable_dept_filter is True
        assert opts.max_rows == 10000
        assert opts.timeout_seconds == 30
    
    def test_pipeline_options_custom(self):
        """Test PipelineOptions with custom values."""
        opts = PipelineOptions(
            primary_tables=["users", "orders"],
            top_k=5,
            max_retries=3,
            enable_repair=False,
        )
        assert opts.primary_tables == ["users", "orders"]
        assert opts.top_k == 5
        assert opts.max_retries == 3
        assert opts.enable_repair is False
    
    def test_pipeline_result_defaults(self):
        """Test PipelineResult default values."""
        result = PipelineResult()
        assert result.success is False
        assert result.question == ""
        assert result.generated_sql == ""
        assert result.columns == []
        assert result.rows == []
        assert result.row_count == 0
        assert result.error is None
    
    def test_pipeline_trace_stages(self):
        """Test PipelineTrace stage tracking."""
        trace = PipelineTrace()
        trace.start_stage(PipelineStage.SCHEMA_LINK)
        trace.end_stage(PipelineStage.SCHEMA_LINK, success=True, table_count=5)
        
        assert PipelineStage.SCHEMA_LINK.value in trace.stages
        assert trace.stages[PipelineStage.SCHEMA_LINK.value]["success"] is True
        assert trace.stages[PipelineStage.SCHEMA_LINK.value]["table_count"] == 5
        assert "duration_ms" in trace.stages[PipelineStage.SCHEMA_LINK.value]


class TestPipelineSingleton:
    """Test pipeline singleton behavior."""
    
    def test_get_pipeline_returns_instance(self):
        """Test get_pipeline returns a Text2SQLPipeline instance."""
        pipeline = get_pipeline()
        assert isinstance(pipeline, Text2SQLPipeline)
    
    def test_get_pipeline_is_singleton(self):
        """Test get_pipeline returns the same instance."""
        pipeline1 = get_pipeline()
        pipeline2 = get_pipeline()
        assert pipeline1 is pipeline2


class TestPipelineStages:
    """Test individual pipeline stage enum."""
    
    def test_pipeline_stage_values(self):
        """Test PipelineStage enum values."""
        assert PipelineStage.SCHEMA_LINK.value == "schema_link"
        assert PipelineStage.SQL_GENERATE.value == "sql_generate"
        assert PipelineStage.SQL_VALIDATE.value == "sql_validate"
        assert PipelineStage.PERMISSION_INJECT.value == "permission_inject"
        assert PipelineStage.SQL_EXECUTE.value == "sql_execute"
        assert PipelineStage.REPAIR.value == "repair"


class TestPipelineProperties:
    """Test pipeline lazy property initialization."""
    
    def test_pipeline_has_required_properties(self):
        """Test pipeline has all required properties."""
        pipeline = Text2SQLPipeline()
        
        # Check properties exist (they are lazy-loaded)
        assert hasattr(pipeline, 'schema_linker')
        assert hasattr(pipeline, 'sql_generator')
        assert hasattr(pipeline, 'sql_validator')
        assert hasattr(pipeline, 'sql_rewriter')
