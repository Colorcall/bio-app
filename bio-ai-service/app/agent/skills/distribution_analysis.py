"""
Distribution Analysis Skill - YAML-based

Analyses how values are distributed across categories:
  - calculates proportions / percentages
  - identifies dominant categories
  - suggests pie chart visualization

Handles: IntentType.DISTRIBUTION

Note: Loads prompts and configuration from YAML definition file.
"""

from typing import Any, Dict, List, Optional
from collections import defaultdict

from app.agent.skills.base import (
    BaseAnalysisSkill,
    IntentType,
    SkillCategory,
    SkillContext,
    SkillResult,
)
from app.agent.prompts.loader import load_skill_definition


class DistributionAnalysisSkill(BaseAnalysisSkill):
    """分布/占比分析技能 - 从 YAML 定义加载配置。"""

    def __init__(self):
        self._definition = None
        self._load_attempted = False
        self._load_definition()

    def _load_definition(self):
        self._load_attempted = True
        self._definition = load_skill_definition('distribution_analysis')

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
        return "distribution_analysis"

    @property
    def description(self) -> str:
        if self.definition:
            return self.definition.description
        return "分布/占比分析：计算各类别占比、识别主导类别"

    @property
    def category(self) -> SkillCategory:
        return SkillCategory.ANALYSIS

    @property
    def supported_intents(self) -> List[IntentType]:
        return [IntentType.DISTRIBUTION]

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
        return context.row_count >= 2

    # ------------------------------------------------------------------

    async def _execute(self, context: SkillContext) -> SkillResult:
        rows = context.rows
        columns = context.columns

        cat_col = _find_categorical_column(columns, rows)
        val_col = _find_numeric_column(columns, rows, exclude=cat_col)

        insights: List[str] = []

        if cat_col and val_col:
            # Aggregate by category
            group_sums: Dict[str, float] = defaultdict(float)
            for row in rows:
                key = str(row.get(cat_col, ""))
                val = row.get(val_col)
                if isinstance(val, (int, float)):
                    group_sums[key] += val

            total = sum(group_sums.values())
            if total == 0:
                return SkillResult(
                    summary="数值总计为零，无法计算分布",
                    insights=["所有值之和为零"],
                    confidence=0.2,
                )

            sorted_groups = sorted(group_sums.items(), key=lambda x: x[1], reverse=True)

            insights.append(f"按 {cat_col} 分布，共 {len(sorted_groups)} 个类别，{val_col} 总计 {total:,.2f}")

            # Top categories
            for name, val in sorted_groups[:5]:
                pct = (val / total) * 100
                insights.append(f"{name}：{val:,.2f}（占比 {pct:.1f}%）")

            # Concentration: top-3 share
            top3_total = sum(v for _, v in sorted_groups[:3])
            top3_pct = (top3_total / total) * 100
            if len(sorted_groups) > 3:
                insights.append(f"前 3 名合计占比 {top3_pct:.1f}%")

            dominant = sorted_groups[0]
            dominant_pct = (dominant[1] / total) * 100

            summary = (
                f"分布分析：{dominant[0]} 占比最高（{dominant_pct:.1f}%），"
                f"共 {len(sorted_groups)} 个类别"
            )

            chart_type = "pie" if len(sorted_groups) <= 10 else "bar"
            viz = {
                "chart_type": chart_type,
                "x_field": cat_col,
                "y_field": val_col,
            }
        elif val_col:
            # Numeric distribution without category — histogram-like stats
            values = [row.get(val_col) for row in rows if isinstance(row.get(val_col), (int, float))]
            if not values:
                return SkillResult(summary="无有效数值数据", confidence=0.1)

            total = sum(values)
            avg = total / len(values)
            mn, mx = min(values), max(values)
            insights.append(f"{val_col} 数值分布：最小 {mn:,.2f}，最大 {mx:,.2f}，平均 {avg:,.2f}")

            summary = f"数值分布：{val_col} 范围 [{mn:,.2f}, {mx:,.2f}]，平均 {avg:,.2f}"
            viz = {
                "chart_type": "bar",
                "x_field": columns[0] if columns else None,
                "y_field": val_col,
            }
        else:
            return SkillResult(
                summary=self._get_prompt('no_result', '未找到合适的列进行分布分析'),
                insights=["需要分类列或数值列"],
                confidence=0.2,
            )

        followups = self.definition.followup_questions if self.definition else []
        if not followups:
            followups = [
                f"各{cat_col}的趋势如何变化？" if cat_col else "数据的趋势如何？",
                "排名前 5 的详情是什么？",
            ]

        return SkillResult(
            summary=summary,
            insights=insights,
            followups=followups,
            viz_override=viz,
            confidence=0.8,
        )


def _find_categorical_column(columns, rows):
    for col in columns:
        sample = [row.get(col) for row in rows[:20] if row.get(col) is not None]
        if not sample:
            continue
        if all(isinstance(v, (int, float)) for v in sample):
            continue
        unique = len(set(str(v) for v in sample))
        if 2 <= unique <= 50:
            return col
    return columns[0] if columns else None


def _find_numeric_column(columns, rows, exclude=None):
    for col in columns:
        if col == exclude:
            continue
        sample = [row.get(col) for row in rows[:10] if row.get(col) is not None]
        if sample and all(isinstance(v, (int, float)) for v in sample):
            return col
    return None
