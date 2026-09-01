"""
Comparison Analysis Skill - YAML-based

Compares groups/categories across one or more metrics:
  - identifies the highest / lowest group
  - calculates differences and ratios
  - suggests bar chart visualization

Handles: IntentType.COMPARISON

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


class ComparisonAnalysisSkill(BaseAnalysisSkill):
    """分组对比分析技能 - 从 YAML 定义加载配置。"""

    def __init__(self):
        self._definition = None
        self._load_attempted = False
        self._load_definition()

    def _load_definition(self):
        self._load_attempted = True
        self._definition = load_skill_definition('comparison_analysis')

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
        return "comparison_analysis"

    @property
    def description(self) -> str:
        if self.definition:
            return self.definition.description
        return "分组对比分析：比较不同类别/分组在数值指标上的差异"

    @property
    def category(self) -> SkillCategory:
        return SkillCategory.ANALYSIS

    @property
    def supported_intents(self) -> List[IntentType]:
        return [IntentType.COMPARISON]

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

        if not cat_col or not val_col:
            return SkillResult(
                summary=self._get_prompt('no_result', '未找到合适的分类列和数值列用于对比分析'),
                insights=["需要至少一个分类列和一个数值列"],
                confidence=0.2,
            )

        # Group by categorical column
        groups: Dict[str, List[float]] = defaultdict(list)
        for row in rows:
            key = str(row.get(cat_col, ""))
            val = row.get(val_col)
            if isinstance(val, (int, float)):
                groups[key].append(val)

        if len(groups) < 2:
            return SkillResult(
                summary=self._get_prompt('insufficient_groups', f'{cat_col} 只有一个分组，无法进行对比'),
                insights=[f"{cat_col} 分组数不足"],
                confidence=0.3,
            )

        # Calculate group aggregates
        group_totals: Dict[str, float] = {}
        for g, vals in groups.items():
            group_totals[g] = sum(vals)

        sorted_groups = sorted(group_totals.items(), key=lambda x: x[1], reverse=True)
        top_name, top_val = sorted_groups[0]
        bot_name, bot_val = sorted_groups[-1]

        insights: List[str] = []
        insights.append(
            f"共 {len(groups)} 个分组（按 {cat_col}），"
            f"{val_col} 总计从 {bot_val:,.2f} 到 {top_val:,.2f}"
        )
        insights.append(f"最高：{top_name}（{top_val:,.2f}）")
        insights.append(f"最低：{bot_name}（{bot_val:,.2f}）")

        if bot_val != 0:
            ratio = top_val / bot_val
            insights.append(f"最高与最低之比为 {ratio:.1f} 倍")

        # Average per group
        group_avgs = {g: sum(v) / len(v) for g, v in groups.items()}
        overall_avg = sum(group_avgs.values()) / len(group_avgs)
        above_avg = [g for g, a in group_avgs.items() if a > overall_avg]
        if above_avg:
            insights.append(f"高于平均值的分组：{', '.join(above_avg[:5])}")

        viz = {
            "chart_type": "bar",
            "x_field": cat_col,
            "y_field": val_col,
        }

        summary = (
            f"对比分析：按 {cat_col} 分组，{top_name} 的 {val_col} 最高"
            f"（{top_val:,.2f}），{bot_name} 最低（{bot_val:,.2f}）"
        )

        followups = self.definition.followup_questions if self.definition else []
        if not followups:
            followups = [
                f"各{cat_col}的{val_col}占比是多少？",
                f"{top_name}为什么{val_col}最高？",
            ]

        return SkillResult(
            summary=summary,
            insights=insights,
            followups=followups,
            viz_override=viz,
            confidence=0.8,
        )


def _find_categorical_column(
    columns: List[str], rows: List[Dict[str, Any]]
) -> Optional[str]:
    """Find the best categorical column for grouping."""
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


def _find_numeric_column(
    columns: List[str],
    rows: List[Dict[str, Any]],
    exclude: Optional[str] = None,
) -> Optional[str]:
    """Find the first numeric column."""
    for col in columns:
        if col == exclude:
            continue
        sample = [row.get(col) for row in rows[:10] if row.get(col) is not None]
        if sample and all(isinstance(v, (int, float)) for v in sample):
            return col
    return None
