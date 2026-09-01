"""
Summary Analysis Skill - YAML-based

Generic fallback skill that produces a data overview:
  - row/column counts
  - basic statistics for numeric columns
  - value distribution for categorical columns
  - general followup suggestions

Handles: IntentType.UNKNOWN (and any intent as fallback)

Note: Loads prompts and configuration from YAML definition file.
"""

from typing import Any, Dict, List

from app.agent.skills.base import (
    BaseAnalysisSkill,
    IntentType,
    SkillCategory,
    SkillContext,
    SkillResult,
)
from app.agent.prompts.loader import load_skill_definition


class SummaryAnalysisSkill(BaseAnalysisSkill):
    """数据概览分析技能 - 从 YAML 定义加载配置。"""

    def __init__(self):
        self._definition = None
        self._load_attempted = False
        self._load_definition()

    def _load_definition(self):
        """加载或重载技能定义。"""
        self._load_attempted = True
        self._definition = load_skill_definition('summary_analysis')

    @property
    def definition(self):
        """获取技能定义（懒加载）。"""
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
        return "summary_analysis"

    @property
    def description(self) -> str:
        if self.definition:
            return self.definition.description
        return "通用数据概览分析：统计行列数、数值统计、分类分布"

    @property
    def category(self) -> SkillCategory:
        return SkillCategory.ANALYSIS

    @property
    def supported_intents(self) -> List[IntentType]:
        return [IntentType.UNKNOWN]

    @property
    def priority(self) -> int:
        if self.definition:
            return self.definition.priority
        return 0

    @property
    def version(self) -> str:
        if self.definition:
            return self.definition.version
        return "2.0"

    # ------------------------------------------------------------------

    async def _execute(self, context: SkillContext) -> SkillResult:
        rows = context.rows
        columns = context.columns

        if not rows:
            return SkillResult(
                summary=self._get_prompt('empty_data', '查询结果为空，未找到符合条件的数据。'),
                insights=["查询结果为空"],
                confidence=1.0,
            )

        insights: List[str] = []
        insights.append(f"共返回 {context.row_count} 条记录，包含 {len(columns)} 个字段")

        # Classify columns
        numeric_cols, categorical_cols = _classify_columns(columns, rows)

        # Numeric stats
        for col in numeric_cols[:3]:
            vals = [row[col] for row in rows if col in row and isinstance(row[col], (int, float))]
            if vals:
                total = sum(vals)
                avg = total / len(vals)
                mn, mx = min(vals), max(vals)
                insights.append(
                    f"{col}：总计 {total:,.2f}，平均 {avg:,.2f}，"
                    f"范围 [{mn:,.2f}, {mx:,.2f}]"
                )

        # Categorical distribution (top values)
        for col in categorical_cols[:2]:
            vals = [str(row.get(col, "")) for row in rows if row.get(col) is not None]
            if vals:
                unique = len(set(vals))
                insights.append(f"{col}：{unique} 个不同值")

        # Viz suggestion
        viz = None
        if numeric_cols and categorical_cols:
            viz = {
                "chart_type": "bar",
                "x_field": categorical_cols[0],
                "y_field": numeric_cols[0],
            }

        followups = self.definition.followup_questions if self.definition else []
        if not followups:
            followups = [
                f"各{categorical_cols[0]}的{numeric_cols[0]}对比如何？" if categorical_cols and numeric_cols else "数据有哪些趋势？",
                "排名前 10 的记录是什么？",
            ]

        return SkillResult(
            summary=f"数据概览：{insights[0]}。" + ("；".join(insights[1:3]) if len(insights) > 1 else ""),
            insights=insights,
            followups=followups,
            viz_override=viz,
            confidence=0.5,
        )


def _classify_columns(
    columns: List[str],
    rows: List[Dict[str, Any]],
) -> tuple:
    """Classify columns into numeric and categorical based on sample values."""
    numeric = []
    categorical = []
    for col in columns:
        sample = [row.get(col) for row in rows[:20] if row.get(col) is not None]
        if sample and all(isinstance(v, (int, float)) for v in sample):
            numeric.append(col)
        else:
            categorical.append(col)
    return numeric, categorical
