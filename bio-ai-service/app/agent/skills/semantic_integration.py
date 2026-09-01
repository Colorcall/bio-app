"""
Semantic Layer Integration for Analysis Skills

将语义层能力集成到分析技能中：
- 注入列描述和业务术语到技能提示词
- 基于语义层识别指标和维度
- 自动计算领域特定指标
"""

from typing import Any, Dict, List, Optional
from pathlib import Path

from app.core.logging import get_logger
from app.text2sql.semantic_layer import SemanticLayerDef, TableSemantic, ColumnSemantic
from app.services.metrics_service import get_metrics_service, MetricResult

logger = get_logger(__name__)


class SemanticContext:
    """
    语义上下文，用于在技能执行时提供语义层信息。
    """

    def __init__(
        self,
        semantic_layer: Optional[SemanticLayerDef] = None,
        table_name: Optional[str] = None,
        column_mapping: Optional[Dict[str, str]] = None
    ):
        """
        Args:
            semantic_layer: 语义层定义
            table_name: 当前分析的表名
            column_mapping: 列名映射（别名 -> 实际列名）
        """
        self.semantic_layer = semantic_layer
        self.table_name = table_name
        self.column_mapping = column_mapping or {}

    def get_table_semantic(self) -> Optional[TableSemantic]:
        """获取当前表的语义定义。"""
        if not self.semantic_layer or not self.table_name:
            return None
        return self.semantic_layer.tables.get(self.table_name)

    def get_column_semantic(self, column_name: str) -> Optional[ColumnSemantic]:
        """获取指定列的语义定义。"""
        table_sem = self.get_table_semantic()
        if not table_sem:
            return None

        # 先尝试直接查找
        col_sem = table_sem.columns.get(column_name)
        if col_sem:
            return col_sem

        # 尝试通过映射查找
        actual_name = self.column_mapping.get(column_name)
        if actual_name:
            return table_sem.columns.get(actual_name)

        return None

    def get_business_term(self, column_name: str) -> str:
        """获取列的业务术语。"""
        col_sem = self.get_column_semantic(column_name)
        if col_sem and col_sem.business_term:
            return col_sem.business_term
        return column_name

    def get_column_description(self, column_name: str) -> str:
        """获取列的描述。"""
        col_sem = self.get_column_semantic(column_name)
        if col_sem and col_sem.description:
            return col_sem.description
        return ""

    def get_enum_values(self, column_name: str) -> List[str]:
        """获取枚举列的可选值。"""
        col_sem = self.get_column_semantic(column_name)
        if col_sem and col_sem.enum_values:
            return col_sem.enum_values
        return []

    def is_dimension(self, column_name: str) -> bool:
        """判断列是否为维度。"""
        col_sem = self.get_column_semantic(column_name)
        if col_sem:
            return col_sem.is_dimension
        # 启发式判断
        col_lower = column_name.lower()
        return any(kw in col_lower for kw in ["name", "type", "status", "category", "dept", "date", "time", "id"])

    def is_metric(self, column_name: str) -> bool:
        """判断列是否为指标。"""
        col_sem = self.get_column_semantic(column_name)
        if col_sem:
            return col_sem.is_metric
        # 启发式判断：常见数值指标关键词
        col_lower = column_name.lower()
        metric_keywords = ["count", "num", "amount", "total", "sum", "avg", "rate", "ratio",
                           "数量", "个体数", "多度", "总数", "均值", "比率", "比例", "增长率"]
        return any(kw in col_lower for kw in metric_keywords)

    def inject_to_prompt(self, prompt: str) -> str:
        """
        将语义层信息注入到提示词中。

        Args:
            prompt: 原始提示词

        Returns:
            增强后的提示词
        """
        if not self.semantic_layer:
            return prompt

        # 添加语义层信息
        semantic_section = "\n\n### 数据语义信息\n"

        table_sem = self.get_table_semantic()
        if table_sem:
            semantic_section += f"\n**表 {self.table_name}**: {table_sem.description}\n"
            semantic_section += f"业务域：{table_sem.business_domain}\n"

            # 添加列语义
            cols_with_desc = [(k, v) for k, v in table_sem.columns.items() if v.description]
            if cols_with_desc:
                semantic_section += "\n**字段语义**:\n"
                for cname, cdef in cols_with_desc:
                    parts = [f"- {cname}: {cdef.description}"]
                    if cdef.business_term:
                        parts.append(f"（业务术语：{cdef.business_term}）")
                    if cdef.enum_values:
                        parts.append(f"，可选值：{', '.join(cdef.enum_values)}")
                    semantic_section += " ".join(parts) + "\n"

            # 添加数据提示
            if table_sem.data_hints:
                semantic_section += "\n**数据提示**:\n"
                for hint in table_sem.data_hints:
                    semantic_section += f"- {hint}\n"

        return prompt + semantic_section


class BiodiversityKnowledgeBase:
    """
    生物多样性领域知识库

    提供领域特定的知识框架和解读规则。
    """

    # DPSIR 分析框架
    DPSIR_FRAMEWORK = {
        "drivers": {
            "title": "驱动力",
            "questions": [
                "哪些自然因素影响了物种分布？（地理、气候）",
                "哪些人为因素影响了物种分布？（保护活动、人类干扰）",
                "监测方法是否有变化？"
            ]
        },
        "pressures": {
            "title": "压力",
            "questions": [
                "物种面临哪些威胁？",
                "栖息地是否丧失或破碎化？",
                "是否存在过度利用？",
                "是否有外来物种入侵？"
            ]
        },
        "state": {
            "title": "状态",
            "questions": [
                "种群数量趋势如何？",
                "分布范围是否变化？",
                "保护等级是什么？"
            ]
        },
        "impacts": {
            "title": "影响",
            "questions": [
                "对生态系统功能的影响？",
                "生物多样性丧失风险？",
                "对社会经济的影响？"
            ]
        },
        "responses": {
            "title": "响应",
            "questions": [
                "需要哪些就地保护措施？",
                "是否需要迁地保护？",
                "需要哪些法律法规支持？",
                "如何促进社区参与？"
            ]
        }
    }

    # 保护级别解读
    PROTECTION_LEVEL_INTERPRETATIONS = {
        "极危": "CR - 极度濒危，野外灭绝风险极高",
        "濒危": "EN - 濒危，野外灭绝风险高",
        "易危": "VU - 易危，野外灭绝风险中等",
        "近危": "NT - 接近受威胁阈值",
        "无危": "LC - 目前风险较低",
        "国家一级": "国家重点保护野生动物一级",
        "国家二级": "国家重点保护野生动物二级",
        "CITES I": "濒危野生动植物种国际贸易公约附录 I",
        "CITES II": "濒危野生动植物种国际贸易公约附录 II",
        "CITES III": "濒危野生动植物种国际贸易公约附录 III",
    }

    # 多样性指数解读阈值
    DIVERSITY_THRESHOLDS = {
        "shannon": {
            "excellent": (3.0, "生物多样性优秀"),
            "good": (2.0, "生物多样性良好"),
            "moderate": (1.0, "生物多样性中等"),
            "low": (0, "生物多样性较低"),
        },
        "simpson": {
            "high": (0.7, "物种分布非常均匀"),
            "moderate": (0.5, "物种分布较均匀"),
            "low": (0, "优势种明显"),
        },
        "pielou": {
            "high": (0.8, "物种分布非常均匀"),
            "moderate": (0.6, "物种分布较均匀"),
            "low": (0.3, "物种分布不均匀"),
            "very_low": (0, "物种分布很不均匀"),
        }
    }

    # 增长率解读
    GROWTH_INTERPRETATIONS = {
        "surge": (50, "增长显著，需要关注原因（可能是入侵物种或监测方法变化）"),
        "increase": (10, "呈稳步增长趋势"),
        "stable": (-10, "基本保持稳定"),
        "decline": (-30, "呈下降趋势，需要关注"),
        "sharp_decline": (float('-inf'), "下降明显，建议立即调查原因"),
    }

    @classmethod
    def get_dpsir_questions(cls, category: str) -> List[str]:
        """获取 DPSIR 框架指定类别的问题列表。"""
        cat = cls.DPSIR_FRAMEWORK.get(category, {})
        return cat.get("questions", [])

    @classmethod
    def interpret_protection_level(cls, level: str) -> str:
        """解读保护级别。"""
        return cls.PROTECTION_LEVEL_INTERPRETATIONS.get(
            level, f"保护级别：{level}"
        )

    @classmethod
    def interpret_shannon_index(cls, value: float) -> str:
        """解读香农指数。"""
        thresholds = cls.DIVERSITY_THRESHOLDS["shannon"]
        for key, (threshold, interpretation) in sorted(
            thresholds.items(), key=lambda x: x[1][0], reverse=True
        ):
            if value >= threshold:
                return f"香农指数 {value:.3f}：{interpretation}"
        return f"香农指数 {value:.3f}"

    @classmethod
    def interpret_growth_rate(cls, rate: float) -> str:
        """解读增长率。"""
        for key, (threshold, interpretation) in cls.GROWTH_INTERPRETATIONS.items():
            if rate >= threshold:
                return f"增长率 {rate:.1f}%：{interpretation}"
        return f"增长率 {rate:.1f}%"


def enrich_analysis_with_semantics(
    base_prompt: str,
    data: List[Dict[str, Any]],
    columns: List[str],
    semantic_context: Optional[SemanticContext] = None,
    include_knowledge: bool = True,
    include_metrics: bool = True,
) -> str:
    """
    使用语义层信息丰富分析提示词

    Args:
        base_prompt: 基础提示词
        data: 数据
        columns: 列名
        semantic_context: 语义上下文
        include_knowledge: 是否包含领域知识
        include_metrics: 是否计算并包含指标

    Returns:
        增强后的提示词
    """
    enhanced = base_prompt

    # 1. 注入语义层信息
    if semantic_context:
        enhanced = semantic_context.inject_to_prompt(enhanced)

    # 2. 添加领域知识
    if include_knowledge:
        knowledge_section = "\n\n### 生物多样性领域知识\n"
        knowledge_section += """
**分析框架建议:**
- 使用 DPSIR 框架（驱动力 - 压力 - 状态 - 影响 - 响应）进行系统分析
- 关注物种保护级别和受威胁状况
- 考虑栖息地因素和人为影响

**保护级别参考:**
- 极危 (CR) > 濒危 (EN) > 易危 (VU) > 近危 (NT) > 无危 (LC)
- 国家一级保护 > 国家二级保护

**多样性指数解读:**
- 香农指数 > 3.0：优秀；2.0-3.0：良好；1.0-2.0：中等；< 1.0：较低
- 辛普森指数 > 0.7：均匀；0.5-0.7：较均匀；< 0.5：优势种明显
"""
        enhanced += knowledge_section

    # 3. 计算并添加指标
    if include_metrics and data:
        metrics_service = get_metrics_service()
        metrics = metrics_service.calculate_all_applicable(data, columns)

        if metrics:
            metrics_section = "\n\n### 自动计算指标\n"
            for metric in metrics:
                metrics_section += f"\n**{metric.metric_name_cn}**: {metric.value}"
                if metric.unit:
                    metrics_section += f" {metric.unit}"
                if metric.interpretation:
                    metrics_section += f" — {metric.interpretation}"
            enhanced += metrics_section

    return enhanced


def get_semantic_context_for_analysis(
    table_name: str,
    semantic_layer: Optional[SemanticLayerDef] = None
) -> SemanticContext:
    """
    为分析任务创建语义上下文

    Args:
        table_name: 分析的表名
        semantic_layer: 语义层定义

    Returns:
        SemanticContext
    """
    return SemanticContext(
        semantic_layer=semantic_layer,
        table_name=table_name,
    )


# 便捷函数：从数据库加载语义层
def load_semantic_layer_for_datasource(
    tenant_id: int,
    datasource_id: str
) -> Optional[SemanticLayerDef]:
    """
    从数据库加载指定数据源的语义层

    Args:
        tenant_id: 租户 ID
        datasource_id: 数据源 ID

    Returns:
        SemanticLayerDef 或 None
    """
    from app.text2sql.semantic_layer import db_get_semantic_layer
    return db_get_semantic_layer(tenant_id, datasource_id)
