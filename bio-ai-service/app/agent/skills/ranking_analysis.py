"""
Ranking Analysis Skill - YAML-based

Produces ranked lists from data:
  - sorts by a numeric column
  - highlights top-N and bottom-N
  - calculates cumulative share
  - suggests horizontal bar chart visualization

Handles: IntentType.RANKING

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


class RankingAnalysisSkill(BaseAnalysisSkill):
    """排名分析技能 - 从 YAML 定义加载配置。"""

    def __init__(self):
        self._definition = None
        self._load_attempted = False
        self._load_definition()

    def _load_definition(self):
        self._load_attempted = True
        self._definition = load_skill_definition('ranking_analysis')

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
        return "ranking_analysis"

    @property
    def description(self) -> str:
        if self.definition:
            return self.definition.description
        return "排名分析：按数值列排序，高亮 Top-N 和 Bottom-N"

    @property
    def category(self) -> SkillCategory:
        return SkillCategory.ANALYSIS

    @property
    def supported_intents(self) -> List[IntentType]:
        return [IntentType.RANKING]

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

        label_col = _find_label_column(columns, rows)
        value_col = _find_numeric_column(columns, rows, exclude=label_col)

        if not value_col:
            return SkillResult(
                summary=self._get_prompt('no_result', '未找到数值列用于排名'),
                insights=["需要至少一个数值列"],
                confidence=0.2,
            )

        # Build sortable pairs
        pairs = []
        for row in rows:
            val = row.get(value_col)
            if isinstance(val, (int, float)):
                lbl = str(row.get(label_col, "")) if label_col else str(len(pairs) + 1)
                pairs.append((lbl, val))

        if len(pairs) < 2:
            return SkillResult(
                summary=self._get_prompt('insufficient_data', '有效数据点不足，无法排名'),
                insights=["至少需要 2 个有效数值"],
                confidence=0.2,
            )

        pairs.sort(key=lambda x: x[1], reverse=True)
        total = sum(v for _, v in pairs)

        insights: List[str] = []
        insights.append(f"共 {len(pairs)} 项参与排名（按 {value_col} 降序）")

        # Top 5
        top_n = min(5, len(pairs))
        top_lines = []
        for i, (lbl, val) in enumerate(pairs[:top_n], 1):
            pct = (val / total * 100) if total else 0
            top_lines.append(f"第{i}名：{lbl}（{val:,.2f}，占 {pct:.1f}%）")
        insights.extend(top_lines)

        # Cumulative top-3 share
        if len(pairs) >= 3 and total > 0:
            top3_sum = sum(v for _, v in pairs[:3])
            insights.append(f"前 3 名合计占比 {top3_sum / total * 100:.1f}%")

        # Bottom
        if len(pairs) > 5:
            bot = pairs[-1]
            insights.append(f"末位：{bot[0]}（{bot[1]:,.2f}）")

        viz = {
            "chart_type": "bar",
            "x_field": label_col or columns[0],
            "y_field": value_col,
            "sort_order": "desc",
        }

        summary = (
            f"排名分析：{pairs[0][0]} 以 {pairs[0][1]:,.2f} 排名第一，"
            f"共 {len(pairs)} 项"
        )

        followups = self.definition.followup_questions if self.definition else []
        if not followups:
            followups = [
                f"排名变化的趋势如何？",
                f"排名末尾的项目有什么共同特征？",
            ]

        return SkillResult(
            summary=summary,
            insights=insights,
            followups=followups,
            viz_override=viz,
            confidence=0.85,
        )


def _find_label_column(columns, rows):
    """Find a good label / name column for ranking display."""
    name_keywords = ["name", "title", "label", "category", "type", "dept",
                     "名称", "名字", "类别", "类型", "部门", "地区", "省"]
    for col in columns:
        col_lower = col.lower()
        if any(kw in col_lower for kw in name_keywords):
            return col
    # Fallback: first non-numeric column
    for col in columns:
        sample = [row.get(col) for row in rows[:10] if row.get(col) is not None]
        if sample and not all(isinstance(v, (int, float)) for v in sample):
            return col
    return None


def _find_numeric_column(columns, rows, exclude=None):
    for col in columns:
        if col == exclude:
            continue
        sample = [row.get(col) for row in rows[:10] if row.get(col) is not None]
        if sample and all(isinstance(v, (int, float)) for v in sample):
            return col
    return None
