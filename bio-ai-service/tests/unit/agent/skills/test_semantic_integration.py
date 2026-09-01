"""
单元测试：语义层集成

测试语义层在分析技能中的集成：
1. SemanticContext 功能
2. 生物多样性知识库
3. 提示词增强
"""

import pytest
from typing import Dict, Any, List

from app.agent.skills.semantic_integration import (
    SemanticContext,
    BiodiversityKnowledgeBase,
    enrich_analysis_with_semantics,
    get_semantic_context_for_analysis,
)
from app.text2sql.semantic_layer import SemanticLayerDef, TableSemantic, ColumnSemantic


class TestSemanticContext:
    """测试语义上下文。"""

    def _create_test_semantic_layer(self) -> SemanticLayerDef:
        """创建测试用语义层。"""
        layer = SemanticLayerDef(
            datasource_id="test_ds",
            datasource_name="测试数据源",
            version="1.0",
        )

        # 添加表语义
        table_sem = TableSemantic(
            name="species_monitoring",
            description="物种监测数据表",
            business_domain="monitoring",
            primary_key="id",
        )

        # 添加列语义
        table_sem.columns["species_name"] = ColumnSemantic(
            name="species_name",
            description="物种中文名",
            business_term="物种名称",
            examples=["大熊猫", "金丝猴", "华南虎"],
            is_dimension=True,
        )

        table_sem.columns["count"] = ColumnSemantic(
            name="count",
            description="观测到的个体数量",
            business_term="种群数量",
            is_metric=True,
        )

        table_sem.columns["protection_level"] = ColumnSemantic(
            name="protection_level",
            description="物种保护级别",
            business_term="保护等级",
            enum_values=["极危", "濒危", "易危", "近危", "无危"],
            is_dimension=True,
        )

        table_sem.columns["monitor_date"] = ColumnSemantic(
            name="monitor_date",
            description="监测日期",
            is_dimension=True,
        )

        layer.tables["species_monitoring"] = table_sem

        return layer

    def test_get_column_semantic(self):
        """测试获取列语义。"""
        layer = self._create_test_semantic_layer()
        context = SemanticContext(
            semantic_layer=layer,
            table_name="species_monitoring",
        )

        col_sem = context.get_column_semantic("species_name")

        assert col_sem is not None
        assert col_sem.description == "物种中文名"
        assert col_sem.business_term == "物种名称"

    def test_get_business_term(self):
        """测试获取业务术语。"""
        layer = self._create_test_semantic_layer()
        context = SemanticContext(
            semantic_layer=layer,
            table_name="species_monitoring",
        )

        term = context.get_business_term("species_name")

        assert term == "物种名称"

    def test_get_column_description(self):
        """测试获取列描述。"""
        layer = self._create_test_semantic_layer()
        context = SemanticContext(
            semantic_layer=layer,
            table_name="species_monitoring",
        )

        desc = context.get_column_description("count")

        assert desc == "观测到的个体数量"

    def test_get_enum_values(self):
        """测试获取枚举值。"""
        layer = self._create_test_semantic_layer()
        context = SemanticContext(
            semantic_layer=layer,
            table_name="species_monitoring",
        )

        values = context.get_enum_values("protection_level")

        assert "极危" in values
        assert "濒危" in values
        assert len(values) == 5

    def test_is_dimension(self):
        """测试维度判断。"""
        layer = self._create_test_semantic_layer()
        context = SemanticContext(
            semantic_layer=layer,
            table_name="species_monitoring",
        )

        assert context.is_dimension("species_name") is True
        assert context.is_dimension("monitor_date") is True
        assert context.is_dimension("count") is False

    def test_is_metric(self):
        """测试指标判断。"""
        layer = self._create_test_semantic_layer()
        context = SemanticContext(
            semantic_layer=layer,
            table_name="species_monitoring",
        )

        assert context.is_metric("count") is True
        assert context.is_metric("species_name") is False

    def test_is_metric_heuristic_without_semantic(self):
        """测试无语义层时，is_metric 启发式规则不应将维度列误判为指标。"""
        context = SemanticContext()

        # 常见指标列应返回 True
        assert context.is_metric("count") is True
        assert context.is_metric("total_amount") is True
        assert context.is_metric("数量") is True
        assert context.is_metric("individual_count") is True

        # 维度/描述列不应被识别为指标
        assert context.is_metric("species_name") is False
        assert context.is_metric("protection_level") is False
        assert context.is_metric("date") is False
        assert context.is_metric("monitor_date") is False

    def test_inject_to_prompt(self):
        """测试提示词注入。"""
        layer = self._create_test_semantic_layer()
        context = SemanticContext(
            semantic_layer=layer,
            table_name="species_monitoring",
        )

        base_prompt = "请分析以下数据："
        enhanced = context.inject_to_prompt(base_prompt)

        assert "物种监测数据表" in enhanced
        assert "物种中文名" in enhanced
        assert "观测到的个体数量" in enhanced


class TestBiodiversityKnowledgeBase:
    """测试生物多样性知识库。"""

    def test_get_dpsir_questions(self):
        """测试获取 DPSIR 框架问题。"""
        questions = BiodiversityKnowledgeBase.get_dpsir_questions("drivers")

        assert len(questions) > 0
        assert any("自然因素" in q for q in questions)
        assert any("人为因素" in q for q in questions)

    def test_dpsir_all_categories(self):
        """测试 DPSIR 所有类别。"""
        categories = ["drivers", "pressures", "state", "impacts", "responses"]

        for category in categories:
            questions = BiodiversityKnowledgeBase.get_dpsir_questions(category)
            assert len(questions) > 0

    def test_interpret_protection_level(self):
        """测试保护级别解读。"""
        interpretation = BiodiversityKnowledgeBase.interpret_protection_level("极危")

        assert "极度濒危" in interpretation
        assert "CR" in interpretation

    def test_interpret_shannon_index(self):
        """测试香农指数解读。"""
        # 优秀
        interp = BiodiversityKnowledgeBase.interpret_shannon_index(3.5)
        assert "优秀" in interp

        # 良好
        interp = BiodiversityKnowledgeBase.interpret_shannon_index(2.5)
        assert "良好" in interp

        # 中等
        interp = BiodiversityKnowledgeBase.interpret_shannon_index(1.5)
        assert "中等" in interp

        # 较低
        interp = BiodiversityKnowledgeBase.interpret_shannon_index(0.5)
        assert "较低" in interp

    def test_interpret_growth_rate(self):
        """测试增长率解读。"""
        # 急剧增长
        interp = BiodiversityKnowledgeBase.interpret_growth_rate(60)
        assert "增长显著" in interp

        # 稳定
        interp = BiodiversityKnowledgeBase.interpret_growth_rate(5)
        assert "稳定" in interp

        # 下降
        interp = BiodiversityKnowledgeBase.interpret_growth_rate(-40)
        assert "下降明显" in interp


class TestEnrichAnalysisWithSemantics:
    """测试分析提示词增强。"""

    def test_enrich_with_knowledge(self):
        """测试添加领域知识。"""
        base_prompt = "请分析物种分布数据"
        data = [
            {"species_name": "物种 A", "count": 10},
            {"species_name": "物种 B", "count": 20},
        ]
        columns = ["species_name", "count"]

        enhanced = enrich_analysis_with_semantics(
            base_prompt,
            data,
            columns,
            include_knowledge=True,
            include_metrics=False,
        )

        assert "DPSIR" in enhanced
        assert "保护级别" in enhanced
        assert "多样性指数" in enhanced

    def test_enrich_with_metrics(self):
        """测试添加指标计算。"""
        base_prompt = "请分析物种数据"
        data = [
            {"species_name": "物种 A", "count": 25},
            {"species_name": "物种 B", "count": 25},
            {"species_name": "物种 C", "count": 25},
        ]
        columns = ["species_name", "count"]

        enhanced = enrich_analysis_with_semantics(
            base_prompt,
            data,
            columns,
            include_knowledge=False,
            include_metrics=True,
        )

        assert "物种丰富度" in enhanced
        assert "香农" in enhanced

    def test_enrich_with_semantic_layer(self):
        """测试添加语义层信息。"""
        layer_def = SemanticLayerDef(
            datasource_id="test",
            tables={
                "test_table": TableSemantic(
                    name="test_table",
                    description="测试表",
                    columns={
                        "col1": ColumnSemantic(
                            name="col1",
                            description="测试列 1",
                            business_term="业务术语 1",
                        )
                    },
                )
            },
        )

        context = SemanticContext(
            semantic_layer=layer_def,
            table_name="test_table",
        )

        base_prompt = "请分析数据"
        data = [{"col1": "值 1"}]
        columns = ["col1"]

        enhanced = enrich_analysis_with_semantics(
            base_prompt,
            data,
            columns,
            semantic_context=context,
            include_knowledge=False,
            include_metrics=False,
        )

        assert "测试表" in enhanced
        assert "测试列 1" in enhanced
        assert "业务术语 1" in enhanced


class TestGetSemanticContext:
    """测试语义上下文创建。"""

    def test_get_semantic_context_for_analysis(self):
        """测试创建分析语义上下文。"""
        context = get_semantic_context_for_analysis("test_table")

        assert context.table_name == "test_table"
        assert context.semantic_layer is None


if __name__ == '__main__':
    pytest.main([__file__, '-v'])
