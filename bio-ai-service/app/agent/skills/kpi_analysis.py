"""
KPI Analysis Skill - YAML-based

Analyses single-value or small-result KPI queries:
  - formats key metrics prominently
  - adds contextual labels
  - suggests KPI card visualization

Handles: IntentType.KPI

Note: Loads prompts and configuration from YAML definition file.
"""

from typing import Any, Dict, List, Optional

from app.agent.skills.base import (
    BaseAnalysisSkill,
    IntentType,
    SkillCategory,
    SkillContext,
    SkillResult,
)
from app.agent.prompts.loader import load_skill_definition


class KPIAnalysisSkill(BaseAnalysisSkill):
    """KPI/指标分析技能 - 从 YAML 定义加载配置。"""

    def __init__(self):
        self._definition = None
        self._load_attempted = False
        self._load_definition()

    def _load_definition(self):
        self._load_attempted = True
        self._definition = load_skill_definition('kpi_analysis')

    @property
    def definition(self):
        if self._definition is None and not self._load_attempted:
            self._load_definition()
        return self._definition

    def _get_prompt(self, key: str, default: str) -> str:
        """Safely get a prompt from the YAML definition with a hardcoded fallback."""
        if self.definition:
            return self.definition.get_prompt(key, default)
        return default

    @property
    def name(self) -> str:
        return "kpi_analysis"

    @property
    def description(self) -> str:
        if self.definition:
            return self.definition.description
        return "KPI/指标分析：格式化关键指标，适用于单值或少量汇总数据"

    @property
    def category(self) -> SkillCategory:
        return SkillCategory.ANALYSIS

    @property
    def supported_intents(self) -> List[IntentType]:
        return [IntentType.KPI]

    @property
    def priority(self) -> int:
        if self.definition:
            return self.definition.priority
        return 10

    @property
    def version(self) -> str:
        if self.definition:
            return self.definition.version
        return "2.0"

    def can_handle(self, context: SkillContext) -> bool:
        if not super().can_handle(context):
            return False
        return context.row_count >= 1

    # ------------------------------------------------------------------

    async def _execute(self, context: SkillContext) -> SkillResult:
        rows = context.rows
        columns = context.columns

        if not rows:
            return SkillResult(
                summary=self._get_prompt('empty_data', '无数据'),
                insights=["查询结果为空"],
                confidence=0.1,
            )

        insights: List[str] = []

        # Single-row KPI (most common case)
        if len(rows) == 1:
            row = rows[0]
            kpi_parts = []
            for col in columns:
                val = row.get(col)
                if val is not None:
                    if isinstance(val, (int, float)):
                        kpi_parts.append(f"{col}：{val:,.2f}")
                    else:
                        kpi_parts.append(f"{col}：{val}")
            insights.append("关键指标 — " + ",".join(kpi_parts))

            # Identify the primary numeric metric for KPI card
            numeric_cols = [c for c in columns if isinstance(row.get(c), (int, float))]
            primary_metric = numeric_cols[0] if numeric_cols else columns[0]
            primary_value = row.get(primary_metric)

            summary = f"{primary_metric} = {primary_value:,.2f}" if isinstance(primary_value, (int, float)) else f"{primary_metric} = {primary_value}"

            viz = {
                "chart_type": "kpi",
                "x_field": None,
                "y_field": primary_metric,
            }
        else:
            # Multi-row KPI — summarise each row as a metric card
            for i, row in enumerate(rows[:10]):
                parts = []
                for col in columns:
                    val = row.get(col)
                    if val is not None:
                        if isinstance(val, (int, float)):
                            parts.append(f"{col}={val:,.2f}")
                        else:
                            parts.append(f"{col}={val}")
                insights.append(" | ".join(parts))

            # Find primary numeric column
            numeric_cols = _find_numeric_columns(columns, rows)
            if numeric_cols:
                values = [row.get(numeric_cols[0]) for row in rows if isinstance(row.get(numeric_cols[0]), (int, float))]
                if values:
                    total = sum(values)
                    insights.insert(0, f"{numeric_cols[0]} 合计：{total:,.2f}")

            summary = f"KPI 概览：{len(rows)} 条指标记录"

            viz = {
                "chart_type": "table",
                "x_field": columns[0] if columns else None,
                "y_field": numeric_cols[0] if numeric_cols else (columns[-1] if columns else None),
            }

        followups = self.definition.followup_questions if self.definition else []
        if not followups:
            followups = [
                "这些指标相比上期有什么变化？",
                "影响这些指标的主要因素是什么？",
            ]

        return SkillResult(
            summary=summary,
            insights=insights,
            followups=followups,
            viz_override=viz,
            confidence=0.85,
        )


def _find_numeric_columns(columns, rows):
    result = []
    for col in columns:
        sample = [row.get(col) for row in rows[:10] if row.get(col) is not None]
        if sample and all(isinstance(v, (int, float)) for v in sample):
            result.append(col)
    return result
