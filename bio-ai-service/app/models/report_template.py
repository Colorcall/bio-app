"""
Report Template Models

Defines report template data structures for the Report Template System.
Reference: DB-GPT chat_dashboard/template patterns
"""

from datetime import datetime
from typing import Optional, List, Dict, Any
from enum import Enum
from pydantic import BaseModel, Field


class TemplateCategory(str, Enum):
    """报告模板分类"""
    BIODIVERSITY = "biodiversity"      # 生物多样性
    CONSERVATION = "conservation"      # 保护状况
    INVENTORY = "inventory"            # 物种清单
    MONITORING = "monitoring"          # 监测报告
    CUSTOM = "custom"                  # 自定义


class SectionType(str, Enum):
    """报告章节类型"""
    TEXT = "text"              # 文本内容
    CHART = "chart"            # 图表
    TABLE = "table"            # 数据表
    KPI = "kpi"                # KPI指标卡
    AI_INSIGHT = "ai_insight"  # AI生成的洞察


class VariableType(str, Enum):
    """模板变量类型"""
    DATE = "date"
    TEXT = "text"
    NUMBER = "number"
    SELECT = "select"
    DATERANGE = "daterange"


# ====== 模板定义模型 ======

class TemplateVariable(BaseModel):
    """模板变量定义"""
    name: str = Field(..., description="变量名")
    label: str = Field(..., description="显示标签")
    type: VariableType = Field(default=VariableType.TEXT, description="变量类型")
    required: bool = Field(default=False, description="是否必填")
    default_value: Optional[Any] = Field(None, alias="defaultValue", description="默认值")
    options: Optional[List[str]] = Field(None, description="选项列表（用于select类型）")
    description: Optional[str] = Field(None, description="变量说明")

    class Config:
        populate_by_name = True


class ChartConfig(BaseModel):
    """图表配置"""
    chart_type: str = Field(default="bar", alias="chartType", description="图表类型")
    x_field: Optional[str] = Field(None, alias="xField", description="X轴字段")
    y_field: Optional[str] = Field(None, alias="yField", description="Y轴字段")
    series_field: Optional[str] = Field(None, alias="seriesField", description="系列字段")
    title: Optional[str] = Field(None, description="图表标题")
    options: Optional[Dict[str, Any]] = Field(None, description="额外配置")

    class Config:
        populate_by_name = True


class ReportSection(BaseModel):
    """报告章节定义"""
    id: str = Field(..., description="章节ID")
    title: str = Field(..., description="章节标题")
    order: int = Field(default=0, description="排序顺序")
    type: SectionType = Field(default=SectionType.TEXT, description="章节类型")
    content_template: Optional[str] = Field(None, alias="contentTemplate", description="内容模板（Markdown）")
    chart_config: Optional[ChartConfig] = Field(None, alias="chartConfig", description="图表配置")
    data_query: Optional[str] = Field(None, alias="dataQuery", description="数据查询SQL")
    ai_prompt: Optional[str] = Field(None, alias="aiPrompt", description="AI生成提示词")
    visible: bool = Field(default=True, description="是否可见")

    class Config:
        populate_by_name = True


class ReportTemplateBase(BaseModel):
    """报告模板基础信息"""
    name: str = Field(..., min_length=1, max_length=100, description="模板名称")
    description: Optional[str] = Field(None, max_length=500, description="模板描述")
    category: TemplateCategory = Field(default=TemplateCategory.CUSTOM, description="模板分类")


class ReportTemplateCreate(ReportTemplateBase):
    """创建报告模板请求"""
    sections: List[ReportSection] = Field(default_factory=list, description="章节定义")
    variables: List[TemplateVariable] = Field(default_factory=list, description="变量定义")


class ReportTemplateUpdate(BaseModel):
    """更新报告模板请求"""
    name: Optional[str] = Field(None, min_length=1, max_length=100, description="模板名称")
    description: Optional[str] = Field(None, max_length=500, description="模板描述")
    category: Optional[TemplateCategory] = Field(None, description="模板分类")
    sections: Optional[List[ReportSection]] = Field(None, description="章节定义")
    variables: Optional[List[TemplateVariable]] = Field(None, description="变量定义")


class ReportTemplate(ReportTemplateBase):
    """报告模板完整信息"""
    id: str = Field(..., description="模板ID")
    tenant_id: int = Field(..., alias="tenantId", description="租户ID")
    created_by: int = Field(..., alias="createdBy", description="创建人ID")
    is_system: bool = Field(default=False, alias="isSystem", description="是否系统预设")
    sections: List[ReportSection] = Field(default_factory=list, description="章节定义")
    variables: List[TemplateVariable] = Field(default_factory=list, description="变量定义")
    created_at: datetime = Field(..., alias="createdAt", description="创建时间")
    updated_at: datetime = Field(..., alias="updatedAt", description="更新时间")

    class Config:
        populate_by_name = True


class ReportTemplateInfo(ReportTemplateBase):
    """报告模板列表项"""
    id: str = Field(..., description="模板ID")
    tenant_id: int = Field(..., alias="tenantId", description="租户ID")
    is_system: bool = Field(default=False, alias="isSystem", description="是否系统预设")
    section_count: int = Field(default=0, alias="sectionCount", description="章节数")
    created_at: datetime = Field(..., alias="createdAt", description="创建时间")

    class Config:
        populate_by_name = True


# ====== 基于模板生成报告 ======

class GenerateFromTemplateRequest(BaseModel):
    """基于模板生成报告请求"""
    title: Optional[str] = Field(None, description="报告标题（可选，默认使用模板名称）")
    variables: Dict[str, Any] = Field(default_factory=dict, description="变量值")
    datasource_id: Optional[str] = Field(None, alias="datasourceId", description="数据源ID")

    class Config:
        populate_by_name = True


# ====== 系统预设模板定义 ======

SYSTEM_TEMPLATES = [
    {
        "id": "sys_species_distribution",
        "name": "物种分布分析报告",
        "description": "分析物种在不同区域的分布情况，包含分布图表和AI洞察",
        "category": TemplateCategory.BIODIVERSITY,
        "is_system": True,
        "sections": [
            {
                "id": "summary",
                "title": "执行摘要",
                "order": 1,
                "type": SectionType.AI_INSIGHT,
                "ai_prompt": "请根据以下物种分布数据生成一段执行摘要，概述主要发现和结论。"
            },
            {
                "id": "overview",
                "title": "数据概览",
                "order": 2,
                "type": SectionType.KPI,
                "data_query": "SELECT COUNT(DISTINCT species_id) as species_count, COUNT(*) as record_count FROM bio_observations WHERE deleted = 0"
            },
            {
                "id": "distribution_chart",
                "title": "物种分布图",
                "order": 3,
                "type": SectionType.CHART,
                "chart_config": {
                    "chart_type": "bar",
                    "x_field": "area_name",
                    "y_field": "species_count",
                    "title": "各区域物种数量分布"
                },
                "data_query": "SELECT area_name, COUNT(DISTINCT species_id) as species_count FROM bio_observations WHERE deleted = 0 GROUP BY area_name ORDER BY species_count DESC LIMIT 10"
            },
            {
                "id": "insights",
                "title": "分析洞察",
                "order": 4,
                "type": SectionType.AI_INSIGHT,
                "ai_prompt": "根据物种分布数据，分析以下内容：1. 物种分布的主要规律 2. 需要重点关注的区域 3. 保护建议"
            }
        ],
        "variables": [
            {
                "name": "date_from",
                "label": "开始日期",
                "type": VariableType.DATE,
                "required": False
            },
            {
                "name": "date_to",
                "label": "结束日期",
                "type": VariableType.DATE,
                "required": False
            }
        ]
    },
    {
        "id": "sys_conservation_status",
        "name": "保护状况评估报告",
        "description": "评估物种保护状况，包含濒危等级分布和保护建议",
        "category": TemplateCategory.CONSERVATION,
        "is_system": True,
        "sections": [
            {
                "id": "summary",
                "title": "执行摘要",
                "order": 1,
                "type": SectionType.AI_INSIGHT,
                "ai_prompt": "请根据保护状况数据生成执行摘要。"
            },
            {
                "id": "status_chart",
                "title": "保护级别分布",
                "order": 2,
                "type": SectionType.CHART,
                "chart_config": {
                    "chart_type": "pie",
                    "x_field": "protection_level",
                    "y_field": "count",
                    "title": "物种保护级别分布"
                },
                "data_query": "SELECT protection_level, COUNT(*) as count FROM bio_species WHERE deleted = 0 AND protection_level IS NOT NULL GROUP BY protection_level"
            },
            {
                "id": "endangered_list",
                "title": "濒危物种清单",
                "order": 3,
                "type": SectionType.TABLE,
                "data_query": "SELECT name, scientific_name, protection_level FROM bio_species WHERE deleted = 0 AND protection_level IN ('一级保护', '二级保护', 'CR', 'EN') ORDER BY protection_level LIMIT 20"
            },
            {
                "id": "recommendations",
                "title": "保护建议",
                "order": 4,
                "type": SectionType.AI_INSIGHT,
                "ai_prompt": "根据濒危物种数据，提出具体的保护措施建议。"
            }
        ],
        "variables": []
    },
    {
        "id": "sys_biodiversity_index",
        "name": "生物多样性指数报告",
        "description": "计算和分析生物多样性指数，包含香农指数、辛普森指数等",
        "category": TemplateCategory.BIODIVERSITY,
        "is_system": True,
        "sections": [
            {
                "id": "summary",
                "title": "摘要",
                "order": 1,
                "type": SectionType.AI_INSIGHT,
                "ai_prompt": "请根据生物多样性指数数据生成分析摘要。"
            },
            {
                "id": "index_kpi",
                "title": "多样性指数",
                "order": 2,
                "type": SectionType.KPI,
                "content_template": "**香农指数**: {{shannon_index}}\n**辛普森指数**: {{simpson_index}}\n**均匀度**: {{evenness}}"
            },
            {
                "id": "trend_chart",
                "title": "指数趋势",
                "order": 3,
                "type": SectionType.CHART,
                "chart_config": {
                    "chart_type": "line",
                    "x_field": "period",
                    "y_field": "index_value",
                    "series_field": "index_type",
                    "title": "生物多样性指数变化趋势"
                }
            },
            {
                "id": "analysis",
                "title": "分析结论",
                "order": 4,
                "type": SectionType.AI_INSIGHT,
                "ai_prompt": "根据生物多样性指数的变化趋势，分析生态系统健康状况和变化原因。"
            }
        ],
        "variables": [
            {
                "name": "area_id",
                "label": "分析区域",
                "type": VariableType.SELECT,
                "required": False,
                "options": ["全部区域", "保护区A", "保护区B"]
            }
        ]
    }
]
