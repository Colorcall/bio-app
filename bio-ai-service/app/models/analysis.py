"""
数据分析模型

定义分析请求、报告等数据结构
"""

from datetime import datetime
from typing import Optional, List, Dict, Any
from enum import Enum
from pydantic import BaseModel, Field


class AnalysisType(str, Enum):
    """分析类型"""
    SPECIES_DISTRIBUTION = "species_distribution"  # 物种分布分析
    BIODIVERSITY_INDEX = "biodiversity_index"      # 生物多样性指数
    HABITAT_ASSESSMENT = "habitat_assessment"      # 栖息地评估
    THREAT_ANALYSIS = "threat_analysis"            # 威胁因素分析
    CONSERVATION_STATUS = "conservation_status"    # 保护状况分析
    TREND_ANALYSIS = "trend_analysis"              # 趋势分析
    CUSTOM = "custom"                               # 自定义分析


class ReportFormat(str, Enum):
    """报告格式"""
    HTML = "html"
    PDF = "pdf"
    JSON = "json"
    MARKDOWN = "markdown"


class ReportStatus(str, Enum):
    """报告状态"""
    PENDING = "pending"
    GENERATING = "generating"
    COMPLETED = "completed"
    FAILED = "failed"


# ====== 请求模型 ======

class AnalysisRequest(BaseModel):
    """分析请求"""
    analysis_type: AnalysisType = Field(..., description="分析类型")
    title: Optional[str] = Field(None, max_length=200, description="报告标题")
    description: Optional[str] = Field(None, max_length=1000, description="分析描述")
    
    # 数据筛选条件
    species_ids: Optional[List[int]] = Field(None, description="物种ID列表")
    area_ids: Optional[List[int]] = Field(None, description="区域ID列表")
    date_from: Optional[datetime] = Field(None, description="开始日期")
    date_to: Optional[datetime] = Field(None, description="结束日期")
    
    # 分析参数
    include_charts: bool = Field(default=True, description="是否包含图表")
    include_ai_insights: bool = Field(default=True, description="是否包含AI分析")
    custom_prompt: Optional[str] = Field(None, max_length=2000, description="自定义分析提示")
    
    # 输出设置
    output_format: ReportFormat = Field(default=ReportFormat.HTML, description="输出格式")


class QuickAnalysisRequest(BaseModel):
    """快速分析请求"""
    question: str = Field(..., min_length=1, max_length=2000, description="分析问题")
    data_context: Optional[Dict[str, Any]] = Field(None, description="数据上下文")
    # Phase 1: Natural language enhancement
    custom_context: Optional[str] = Field(None, max_length=2000, description="用户自定义分析侧重点")
    output_style: Optional[str] = Field("detailed", description="输出风格: summary/detailed/technical")
    # Phase 1: User-defined concepts
    custom_concepts: Optional[List[str]] = Field(default_factory=list, description="应用的自定义概念ID列表")


class RefinementRequest(BaseModel):
    """分析优化请求"""
    new_question: Optional[str] = Field(None, max_length=2000, description="新的分析问题")
    additional_context: Optional[str] = Field(None, max_length=2000, description="额外的分析侧重点")
    output_style: Optional[str] = Field(None, description="输出风格: summary/detailed/technical")
    custom_concepts: Optional[List[str]] = Field(None, description="新的自定义概念ID列表")
    refinement_notes: Optional[str] = Field(None, max_length=500, description="优化说明")
    create_thread: bool = Field(default=False, description="是否创建新的分析线程")
    thread_title: Optional[str] = Field(None, max_length=200, description="线程标题")


# ====== 响应模型 ======

class ChartData(BaseModel):
    """图表数据"""
    chart_type: str  # bar, line, pie, scatter
    title: str
    data: Dict[str, Any]
    options: Optional[Dict[str, Any]] = None


class AnalysisResult(BaseModel):
    """分析结果"""
    summary: str  # 摘要
    insights: List[str]  # 关键发现
    recommendations: List[str]  # 建议
    charts: List[ChartData] = []  # 图表
    raw_data: Optional[Dict[str, Any]] = None  # 原始数据


class ReportInfo(BaseModel):
    """报告信息"""
    id: str
    title: str
    analysis_type: Optional[str] = None
    status: ReportStatus
    output_format: Optional[str] = None
    file_path: Optional[str] = None
    tenant_id: Optional[int] = None
    user_id: Optional[int] = None
    created_at: Optional[datetime] = None
    completed_at: Optional[datetime] = None
    error_message: Optional[str] = None


class ReportDetail(BaseModel):
    """报告详情"""
    id: str
    title: str
    analysis_type: Optional[str] = None
    status: ReportStatus
    output_format: Optional[str] = None
    result: Optional[Dict[str, Any]] = None
    html_content: Optional[str] = None
    tenant_id: Optional[int] = None
    user_id: Optional[int] = None
    created_at: Optional[datetime] = None
    completed_at: Optional[datetime] = None


# ====== 数据模型（从Java后端获取）======

class SpeciesData(BaseModel):
    """物种数据"""
    id: int
    name: str
    scientific_name: Optional[str] = None
    category: Optional[str] = None
    conservation_status: Optional[str] = None
    count: int = 0
    distribution: Optional[List[str]] = None


class SurveyData(BaseModel):
    """调查数据"""
    id: int
    area_name: str
    survey_date: datetime
    species_count: int
    individual_count: int
    coordinates: Optional[Dict[str, float]] = None


class BiodiversityMetrics(BaseModel):
    """生物多样性指标"""
    species_richness: int  # 物种丰富度
    shannon_index: float   # 香农指数
    simpson_index: float   # 辛普森指数
    evenness: float        # 均匀度
    total_individuals: int # 总个体数


# ====== 趋势分析模型 (Enhanced) ======

class Granularity(str, Enum):
    """时间粒度"""
    YEAR = "year"
    QUARTER = "quarter"
    MONTH = "month"
    WEEK = "week"
    DAY = "day"


class CompareType(str, Enum):
    """对比类型"""
    YOY = "yoy"      # 同比 (Year over Year)
    MOM = "mom"      # 环比 (Month over Month)
    CUSTOM = "custom"
    NONE = "none"


class TrendAnalysisRequest(BaseModel):
    """趋势分析请求"""
    metric: str = Field(..., description="指标名称或SQL表达式")
    time_field: str = Field(default="create_time", description="时间字段名")
    time_range_from: Optional[datetime] = Field(None, alias="timeRangeFrom", description="开始时间")
    time_range_to: Optional[datetime] = Field(None, alias="timeRangeTo", description="结束时间")
    granularity: Granularity = Field(default=Granularity.MONTH, description="时间粒度")
    compare_type: CompareType = Field(default=CompareType.NONE, alias="compareType", description="对比类型")
    group_by: Optional[List[str]] = Field(None, alias="groupBy", description="分组维度")
    filters: Optional[Dict[str, Any]] = Field(None, description="筛选条件")
    datasource_id: Optional[str] = Field(None, alias="datasourceId", description="数据源ID")

    class Config:
        populate_by_name = True


class TrendDataPoint(BaseModel):
    """趋势数据点"""
    time: str = Field(..., description="时间标签")
    value: float = Field(..., description="当前值")
    compare_value: Optional[float] = Field(None, alias="compareValue", description="对比值")
    change_rate: Optional[float] = Field(None, alias="changeRate", description="变化率")
    group: Optional[str] = Field(None, description="分组标签")

    class Config:
        populate_by_name = True


class AnomalyPoint(BaseModel):
    """异常点"""
    time: str = Field(..., description="时间")
    value: float = Field(..., description="实际值")
    expected_value: float = Field(..., alias="expectedValue", description="预期值")
    deviation: float = Field(..., description="偏差")
    severity: str = Field(default="medium", description="严重程度: low/medium/high")

    class Config:
        populate_by_name = True


class TrendVizSpec(BaseModel):
    """趋势图表规范"""
    chart_type: str = Field(default="line", alias="chartType", description="图表类型")
    title: str = Field(default="", description="图表标题")
    x_field: str = Field(default="time", alias="xField", description="X轴字段")
    y_field: str = Field(default="value", alias="yField", description="Y轴字段")
    series_field: Optional[str] = Field(None, alias="seriesField", description="系列字段")
    show_compare: bool = Field(default=False, alias="showCompare", description="是否显示对比")
    unit: Optional[str] = Field(None, description="单位")

    class Config:
        populate_by_name = True


class TrendAnalysisResponse(BaseModel):
    """趋势分析响应"""
    metric: str = Field(..., description="指标名称")
    granularity: str = Field(..., description="时间粒度")
    compare_type: str = Field(default="none", alias="compareType", description="对比类型")
    data: List[TrendDataPoint] = Field(default_factory=list, description="趋势数据")
    viz: TrendVizSpec = Field(default_factory=TrendVizSpec, description="图表规范")
    insights: List[str] = Field(default_factory=list, description="洞察")
    anomalies: List[AnomalyPoint] = Field(default_factory=list, description="异常点")
    attribution: Optional[str] = Field(None, description="归因分析")
    summary: Optional[str] = Field(None, description="趋势总结")

    class Config:
        populate_by_name = True
