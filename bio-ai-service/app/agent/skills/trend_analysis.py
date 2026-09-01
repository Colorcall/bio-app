"""
Trend Analysis Skill

Detects trends in time-series or ordered data:
  - identifies monotonic increase/decrease
  - calculates growth rates
  - highlights max/min periods
  - suggests line chart visualization

Handles: IntentType.TREND

Note: This skill loads prompts and configuration from YAML definition file.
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


class TrendAnalysisSkill(BaseAnalysisSkill):
    """趋势分析技能 - 从 YAML 定义加载配置。"""

    def __init__(self):
        """初始化时加载 YAML 定义。"""
        self._definition = None
        self._load_attempted = False
        self._load_definition()

    def _load_definition(self):
        """加载或重载技能定义。"""
        self._load_attempted = True
        self._definition = load_skill_definition('trend_analysis')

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
        return "trend_analysis"

    @property
    def description(self) -> str:
        if self.definition:
            return self.definition.description
        return "时间序列/趋势分析：识别增长/下降趋势、增长率、峰值/谷值"

    @property
    def category(self) -> SkillCategory:
        return SkillCategory.ANALYSIS

    @property
    def supported_intents(self) -> List[IntentType]:
        return [IntentType.TREND]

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
        """检查是否可以处理给定的上下文。"""
        if not super().can_handle(context):
            return False
        # Need at least 2 rows and 1 numeric column
        if context.row_count < 2:
            return False
        return True

    # ------------------------------------------------------------------

    async def _execute(self, context: SkillContext) -> SkillResult:
        """执行趋势分析。"""
        rows = context.rows
        columns = context.columns

        # Find time/order column and value column
        time_col = _find_time_column(columns, rows)
        value_col = _find_value_column(columns, rows, exclude=time_col)

        if not value_col:
            return SkillResult(
                summary=self._get_prompt('no_result', '未找到可分析趋势的数值列'),
                insights=["数据中没有数值列可用于趋势分析"],
                confidence=0.2,
            )

        values = [row.get(value_col) for row in rows if isinstance(row.get(value_col), (int, float))]
        labels = [str(row.get(time_col, i)) for i, row in enumerate(rows)] if time_col else [str(i) for i in range(len(rows))]

        if len(values) < 2:
            return SkillResult(
                summary=self._get_prompt('insufficient_data', '数据点不足，无法分析趋势'),
                insights=["至少需要 2 个数据点"],
                confidence=0.2,
            )

        insights: List[str] = []

        # Overall direction
        first_val, last_val = values[0], values[-1]
        if first_val != 0:
            change_pct = ((last_val - first_val) / abs(first_val)) * 100
        else:
            change_pct = 0.0

        if change_pct > 5:
            direction = "上升"
        elif change_pct < -5:
            direction = "下降"
        else:
            direction = "基本持平"

        insights.append(
            f"{value_col} 整体呈{direction}趋势，"
            f"从 {first_val:,.2f} 变化到 {last_val:,.2f}（{change_pct:+.1f}%）"
        )

        # Max / min
        max_val = max(values)
        min_val = min(values)
        max_idx = values.index(max_val)
        min_idx = values.index(min_val)
        if max_idx < len(labels):
            insights.append(f"峰值出现在 {labels[max_idx]}，值为 {max_val:,.2f}")
        if min_idx < len(labels) and min_idx != max_idx:
            insights.append(f"谷值出现在 {labels[min_idx]}，值为 {min_val:,.2f}")

        # Period-over-period growth rates (if enough data)
        if len(values) >= 3:
            growths = []
            for i in range(1, len(values)):
                prev = values[i - 1]
                if prev != 0:
                    growths.append(((values[i] - prev) / abs(prev)) * 100)
            if growths:
                avg_growth = sum(growths) / len(growths)
                insights.append(f"平均环比增长率 {avg_growth:+.1f}%")

        # Viz
        viz = {
            "chart_type": "line",
            "x_field": time_col or columns[0],
            "y_field": value_col,
        }

        summary = f"趋势分析：{insights[0]}"

        # 从 YAML 获取后续问题
        followups = self.definition.followup_questions if self.definition else []
        if not followups:
            followups = [
                f"哪些因素导致了{value_col}的{direction}？",
                f"未来{value_col}的预测如何？",
            ]

        return SkillResult(
            summary=summary,
            insights=insights,
            followups=followups,
            viz_override=viz,
            confidence=0.8,
        )


def _find_time_column(columns: List[str], rows: List[Dict[str, Any]]) -> Optional[str]:
    """Heuristic: find a time/date/order column."""
    time_keywords = ["date", "time", "year", "month", "day", "week", "quarter", "period",
                     "日期", "时间", "年", "月", "季度"]
    for col in columns:
        col_lower = col.lower()
        if any(kw in col_lower for kw in time_keywords):
            return col
    # Fallback: first non-numeric column
    for col in columns:
        sample = [row.get(col) for row in rows[:5] if row.get(col) is not None]
        if sample and not all(isinstance(v, (int, float)) for v in sample):
            return col
    return None


def _find_value_column(
    columns: List[str],
    rows: List[Dict[str, Any]],
    exclude: Optional[str] = None,
) -> Optional[str]:
    """Find the first numeric column (excluding the time column)."""
    for col in columns:
        if col == exclude:
            continue
        sample = [row.get(col) for row in rows[:10] if row.get(col) is not None]
        if sample and all(isinstance(v, (int, float)) for v in sample):
            return col
    return None
