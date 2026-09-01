"""
BI Output Models for DataTalk Analyze.
GPT-Vis protocol style chart specifications.

Reference: DB-GPT ChatDashboard patterns
"""

from typing import List, Optional, Dict, Any, Union
from enum import Enum
from pydantic import BaseModel, Field, field_validator


class ChartType(str, Enum):
    """Supported chart types (GPT-Vis protocol)."""
    LINE = "line"
    BAR = "bar"
    PIE = "pie"
    SCATTER = "scatter"
    TABLE = "table"
    KPI = "kpi"
    AREA = "area"


class IntentType(str, Enum):
    """Analysis intent types."""
    TREND = "trend"
    COMPARISON = "comparison"
    DISTRIBUTION = "distribution"
    RANKING = "ranking"
    KPI = "kpi"
    CORRELATION = "correlation"
    UNKNOWN = "unknown"


class Aggregation(str, Enum):
    """Aggregation types."""
    SUM = "sum"
    AVG = "avg"
    COUNT = "count"
    MAX = "max"
    MIN = "min"
    NONE = "none"


class SortOrder(str, Enum):
    """Sort order types."""
    DESC = "desc"
    ASC = "asc"
    NONE = "none"


class SemanticAnalysis(BaseModel):
    """Semantic analysis of the user query."""
    intent: IntentType = Field(default=IntentType.UNKNOWN, description="Analysis intent")
    dimensions: List[str] = Field(default_factory=list, description="Dimension fields")
    metrics: List[str] = Field(default_factory=list, description="Metric fields")
    filters: List[Dict[str, Any]] = Field(default_factory=list, description="Filter conditions")
    time_range: Optional[Dict[str, str]] = Field(default=None, description="Time range if applicable")


class VizSpec(BaseModel):
    """
    Visualization specification (GPT-Vis protocol style).
    Used by frontend to render charts with ECharts.
    """
    chart_type: ChartType = Field(default=ChartType.TABLE, alias="chartType", description="Chart type")
    title: str = Field(default="", description="Chart title")
    x_field: Optional[str] = Field(default=None, alias="xAxis", description="X-axis field name")
    y_field: Optional[str] = Field(default=None, alias="yAxis", description="Y-axis field name")
    series_field: Optional[str] = Field(default=None, alias="seriesField", description="Series field for multi-line/bar")
    color_field: Optional[str] = Field(default=None, alias="colorField", description="Color field for scatter")
    aggregation: Aggregation = Field(default=Aggregation.NONE, description="Aggregation type")
    unit: Optional[str] = Field(default=None, description="Unit (e.g., '种', '万元')")
    sort_order: SortOrder = Field(default=SortOrder.NONE, alias="sortOrder", description="Sort order")

    class Config:
        use_enum_values = True
        populate_by_name = True


class SQLPlan(BaseModel):
    """SQL generation plan details."""
    generated_sql: str = Field(alias="generatedSql", description="Original generated SQL")
    rewritten_sql: Optional[str] = Field(default=None, alias="rewrittenSql", description="SQL after permission injection")
    safe_sql: str = Field(alias="safeSql", description="SQL after permission injection and validation")
    limit: int = Field(default=200, description="Row limit applied")
    explain_summary: Optional[str] = Field(default=None, alias="explanation", description="SQL explanation")
    permission_applied: bool = Field(default=False, alias="permissionApplied", description="Whether permission was applied")

    class Config:
        populate_by_name = True


class DataResult(BaseModel):
    """Query result data."""
    columns: List[str] = Field(default_factory=list, description="Column names")
    rows: List[Dict[str, Any]] = Field(default_factory=list, description="Data rows as list of dicts")
    row_count: int = Field(default=0, description="Total row count")
    truncated: bool = Field(default=False, description="Whether data was truncated")


class BIOutputMeta(BaseModel):
    """Metadata for BI output."""
    tenant_id: int = Field(description="Tenant ID")
    datasource_id: str = Field(description="Datasource ID (UUID string)")
    model: str = Field(default="", description="LLM model used")
    latency_ms: int = Field(default=0, description="Total latency in milliseconds")
    sql_gen_ms: int = Field(default=0, description="SQL generation latency")
    exec_ms: int = Field(default=0, description="SQL execution latency")
    bi_gen_ms: int = Field(default=0, description="BI output generation latency")


class BIOutput(BaseModel):
    """
    Complete BI output response model.
    Contains all analysis results from the two-stage generation.
    """
    result_id: Optional[str] = Field(default=None, alias="resultId", description="Persisted result ID (if saved)")
    query: str = Field(description="Original user query")
    semantic: SemanticAnalysis = Field(default_factory=SemanticAnalysis, description="Semantic analysis")
    sql_plan: SQLPlan = Field(alias="sqlPlan", description="SQL generation details")
    data: DataResult = Field(default_factory=DataResult, description="Query result data")
    viz: VizSpec = Field(default_factory=VizSpec, description="Visualization specification")
    insights: List[str] = Field(default_factory=list, description="Key insights (3-5 items)")
    report_draft: Optional[str] = Field(default=None, alias="reportDraft", description="Markdown report draft")
    followups: List[str] = Field(default_factory=list, description="Suggested follow-up questions")
    skill_name: Optional[str] = Field(default=None, alias="skillName", description="Agent skill(s) used for analysis")
    meta: BIOutputMeta = Field(description="Request metadata")

    class Config:
        use_enum_values = True
        populate_by_name = True


class AnalyzeRequest(BaseModel):
    """Request model for /data-chat/analyze endpoint."""
    question: str = Field(description="Natural language question")
    datasource_id: Union[str, int] = Field(alias="datasourceId", description="Datasource ID")
    show_sql: bool = Field(default=True, alias="showSql", description="Whether to show SQL in response")
    enable_viz: bool = Field(default=True, alias="enableViz", description="Enable visualization")
    enable_insights: bool = Field(default=True, alias="enableInsights", description="Enable insights")
    max_rows: int = Field(default=200, alias="maxRows", description="Max rows to return")
    mode: str = Field(default="fast", description="Analysis mode: 'fast' or 'accurate'")
    primary_tables: Optional[List[str]] = Field(
        default=None, 
        alias="primaryTables", 
        description="主表列表，优先使用这些表进行查询，自动关联相关表"
    )
    skill: Optional[str] = Field(
        default=None,
        description="Explicitly request a specific agent skill (e.g. 'trend_analysis'). "
                    "If omitted, skills are auto-selected based on query intent."
    )
    skill_mode: str = Field(
        default="auto",
        alias="skillMode",
        description="Skill selection mode: 'auto', 'manual', or 'hybrid'"
    )

    @field_validator('datasource_id', mode='before')
    @classmethod
    def coerce_datasource_id(cls, v):
        """Accept both string and int for datasource_id."""
        if isinstance(v, str):
            return v  # Keep as string, will be used as-is
        return str(v)

    class Config:
        populate_by_name = True


class AnalyzeResponse(BaseModel):
    """Response model for /data-chat/analyze endpoint."""
    code: int = Field(default=0, description="Response code")
    msg: str = Field(default="success", description="Response message")
    data: Optional[BIOutput] = Field(default=None, description="BI output data")
