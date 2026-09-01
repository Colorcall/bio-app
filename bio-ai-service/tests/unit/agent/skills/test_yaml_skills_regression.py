"""
回归测试：验证 YAML 重构后的技能执行结果

测试所有 6 个重构后的技能，确保：
1. 技能可以正常实例化
2. YAML 定义正确加载
3. 技能执行结果符合预期

注意：技能执行测试使用 asyncio.run() 直接运行，不依赖 pytest-asyncio。
"""

import pytest
import asyncio
from typing import List

from app.agent.skills.base import SkillContext, IntentType
from app.agent.skills.trend_analysis import TrendAnalysisSkill
from app.agent.skills.summary_analysis import SummaryAnalysisSkill
from app.agent.skills.comparison_analysis import ComparisonAnalysisSkill
from app.agent.skills.distribution_analysis import DistributionAnalysisSkill
from app.agent.skills.ranking_analysis import RankingAnalysisSkill
from app.agent.skills.kpi_analysis import KPIAnalysisSkill


class TestSkillInstantiation:
    """测试技能实例化。"""

    def test_trend_analysis_instantiation(self):
        skill = TrendAnalysisSkill()
        assert skill.name == 'trend_analysis'
        assert skill.version == '2.0'
        assert skill.definition is not None

    def test_summary_analysis_instantiation(self):
        skill = SummaryAnalysisSkill()
        assert skill.name == 'summary_analysis'
        assert skill.version == '2.0'
        assert skill.definition is not None

    def test_comparison_analysis_instantiation(self):
        skill = ComparisonAnalysisSkill()
        assert skill.name == 'comparison_analysis'
        assert skill.version == '2.0'
        assert skill.definition is not None

    def test_distribution_analysis_instantiation(self):
        skill = DistributionAnalysisSkill()
        assert skill.name == 'distribution_analysis'
        assert skill.version == '2.0'
        assert skill.definition is not None

    def test_ranking_analysis_instantiation(self):
        skill = RankingAnalysisSkill()
        assert skill.name == 'ranking_analysis'
        assert skill.version == '2.0'
        assert skill.definition is not None

    def test_kpi_analysis_instantiation(self):
        skill = KPIAnalysisSkill()
        assert skill.name == 'kpi_analysis'
        assert skill.version == '2.0'
        assert skill.definition is not None


class TestSkillExecution:
    """测试技能执行。"""

    def _create_context(
        self,
        columns: List[str],
        rows: list,
        intent: IntentType = IntentType.UNKNOWN
    ) -> SkillContext:
        """创建测试上下文。"""
        return SkillContext(
            tenant_id=1,
            question="测试查询",
            intent=intent,
            columns=columns,
            rows=rows,
            row_count=len(rows)
        )

    def test_trend_analysis_execution(self):
        """测试趋势分析执行。"""
        skill = TrendAnalysisSkill()
        context = self._create_context(
            columns=['month', 'species_count'],
            rows=[
                {'month': '2024-01', 'species_count': 150},
                {'month': '2024-02', 'species_count': 165},
                {'month': '2024-03', 'species_count': 180},
            ],
            intent=IntentType.TREND
        )

        result = asyncio.run(skill._execute(context))

        assert result.success
        assert '上升趋势' in result.summary or '呈' in result.summary
        assert len(result.insights) > 0
        assert result.confidence >= 0.5
        assert result.viz_override is not None
        assert result.viz_override.get('chart_type') == 'line'

    def test_summary_analysis_execution(self):
        """测试数据概览分析执行。"""
        skill = SummaryAnalysisSkill()
        context = self._create_context(
            columns=['area', 'species_count'],
            rows=[
                {'area': 'A 区', 'species_count': 150},
                {'area': 'B 区', 'species_count': 120},
                {'area': 'C 区', 'species_count': 180},
            ],
            intent=IntentType.UNKNOWN
        )

        result = asyncio.run(skill._execute(context))

        assert result.success
        assert '3 条记录' in result.summary
        assert len(result.insights) > 0

    def test_comparison_analysis_execution(self):
        """测试对比分析执行。"""
        skill = ComparisonAnalysisSkill()
        context = self._create_context(
            columns=['category', 'count'],
            rows=[
                {'category': '乔木', 'count': 150},
                {'category': '灌木', 'count': 120},
                {'category': '草本', 'count': 80},
            ],
            intent=IntentType.COMPARISON
        )

        result = asyncio.run(skill._execute(context))

        assert result.success
        assert '3 个分组' in result.summary or '分组' in result.summary
        assert len(result.insights) >= 3
        assert result.viz_override is not None
        assert result.viz_override.get('chart_type') == 'bar'

    def test_distribution_analysis_execution(self):
        """测试分布分析执行。"""
        skill = DistributionAnalysisSkill()
        context = self._create_context(
            columns=['protection_level', 'species_count'],
            rows=[
                {'protection_level': '一级保护', 'species_count': 10},
                {'protection_level': '二级保护', 'species_count': 25},
                {'protection_level': '无保护', 'species_count': 300},
            ],
            intent=IntentType.DISTRIBUTION
        )

        result = asyncio.run(skill._execute(context))

        assert result.success
        assert '占比' in result.summary
        assert len(result.insights) > 0
        assert result.viz_override is not None
        assert result.viz_override.get('chart_type') in ['pie', 'bar']

    def test_ranking_analysis_execution(self):
        """测试排名分析执行。"""
        skill = RankingAnalysisSkill()
        context = self._create_context(
            columns=['area', 'species_count'],
            rows=[
                {'area': 'A 区', 'species_count': 150},
                {'area': 'B 区', 'species_count': 120},
                {'area': 'C 区', 'species_count': 180},
                {'area': 'D 区', 'species_count': 90},
            ],
            intent=IntentType.RANKING
        )

        result = asyncio.run(skill._execute(context))

        assert result.success
        assert '排名第一' in result.summary
        assert len(result.insights) >= 3
        # 检查是否包含排名信息（格式："第 X 名"，X 可能是阿拉伯数字或中文数字）
        has_ranking = any('第' in insight and '名' in insight for insight in result.insights)
        assert has_ranking, f"未找到排名信息，insights: {result.insights}"

    def test_kpi_analysis_execution_single_row(self):
        """测试 KPI 分析执行（单行）。"""
        skill = KPIAnalysisSkill()
        context = self._create_context(
            columns=['total_species', 'total_records'],
            rows=[
                {'total_species': 1250, 'total_records': 5000},
            ],
            intent=IntentType.KPI
        )

        result = asyncio.run(skill._execute(context))

        assert result.success
        assert len(result.insights) > 0
        assert result.viz_override is not None
        assert result.viz_override.get('chart_type') == 'kpi'

    def test_kpi_analysis_execution_multi_row(self):
        """测试 KPI 分析执行（多行）。"""
        skill = KPIAnalysisSkill()
        context = self._create_context(
            columns=['area', 'species_count'],
            rows=[
                {'area': 'A 区', 'species_count': 150},
                {'area': 'B 区', 'species_count': 120},
                {'area': 'C 区', 'species_count': 180},
            ],
            intent=IntentType.KPI
        )

        result = asyncio.run(skill._execute(context))

        assert result.success
        assert 'KPI 概览' in result.summary or '指标' in result.summary


class TestYamlDefinitionLoading:
    """测试 YAML 定义加载。"""

    def test_all_skills_have_definitions(self):
        """验证所有技能都有对应的 YAML 定义。"""
        skills = [
            TrendAnalysisSkill(),
            SummaryAnalysisSkill(),
            ComparisonAnalysisSkill(),
            DistributionAnalysisSkill(),
            RankingAnalysisSkill(),
            KPIAnalysisSkill(),
        ]

        for skill in skills:
            assert skill.definition is not None, f"{skill.name} 的 YAML 定义未加载"
            assert skill.definition.name == skill.name
            assert skill.definition.version == skill.version

    def test_definitions_have_few_shot_examples(self):
        """验证 YAML 定义包含 few-shot 示例。"""
        skills = [
            TrendAnalysisSkill(),
            SummaryAnalysisSkill(),
            ComparisonAnalysisSkill(),
            DistributionAnalysisSkill(),
            RankingAnalysisSkill(),
            KPIAnalysisSkill(),
        ]

        for skill in skills:
            examples = skill.definition.few_shot_examples
            assert len(examples) >= 2, f"{skill.name} 的 few-shot 示例不足"

    def test_definitions_have_followup_questions(self):
        """验证 YAML 定义包含后续问题。"""
        skills = [
            TrendAnalysisSkill(),
            SummaryAnalysisSkill(),
            ComparisonAnalysisSkill(),
            DistributionAnalysisSkill(),
            RankingAnalysisSkill(),
            KPIAnalysisSkill(),
        ]

        for skill in skills:
            questions = skill.definition.followup_questions
            assert len(questions) >= 2, f"{skill.name} 的后续问题不足"

    def test_definitions_have_visualization_hints(self):
        """验证 YAML 定义包含可视化提示。"""
        skills = [
            TrendAnalysisSkill(),
            SummaryAnalysisSkill(),
            ComparisonAnalysisSkill(),
            DistributionAnalysisSkill(),
            RankingAnalysisSkill(),
            KPIAnalysisSkill(),
        ]

        for skill in skills:
            viz_hints = skill.definition.visualization_hints
            assert len(viz_hints) > 0, f"{skill.name} 的可视化提示为空"


if __name__ == '__main__':
    pytest.main([__file__, '-v'])
