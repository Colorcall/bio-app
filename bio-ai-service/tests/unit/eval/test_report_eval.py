"""
单元测试：报告质量评测框架

测试报告评估功能：
1. 评估维度评分
2. 质量等级判定
3. 反馈生成
4. 评测用例库
"""

import pytest
from typing import Dict, Any

from app.eval.report_eval import (
    ReportEvaluator,
    EvaluationDimension,
    QualityLevel,
    EvaluationResult,
    EvaluationCase,
    EvaluationCaseLibrary,
    get_report_evaluator,
    get_case_library,
    evaluate_report,
)
from app.eval.eval_cases import (
    get_case,
    get_all_cases,
    get_cases_by_difficulty,
    SPECIES_RICHNESS_SAMPLE_REPORT,
    POOR_QUALITY_SAMPLE_REPORT,
    SPECIES_RICHNESS_DATA,
)


class TestEvaluationDimension:
    """测试评估维度枚举。"""

    def test_dimensions_exist(self):
        """测试必要的评估维度存在。"""
        assert EvaluationDimension.ACCURACY.value == "accuracy"
        assert EvaluationDimension.COMPLETENESS.value == "completeness"
        assert EvaluationDimension.CONSISTENCY.value == "consistency"
        assert EvaluationDimension.PROFESSIONALITY.value == "professionalism"
        assert EvaluationDimension.ACTIONABILITY.value == "actionability"


class TestQualityLevel:
    """测试质量等级枚举。"""

    def test_levels_exist(self):
        """测试质量等级存在。"""
        assert QualityLevel.EXCELLENT.value == "excellent"
        assert QualityLevel.GOOD.value == "good"
        assert QualityLevel.FAIR.value == "fair"
        assert QualityLevel.POOR.value == "poor"


class TestReportEvaluator:
    """测试报告评估器。"""

    def test_init_with_default_weights(self):
        """测试默认权重初始化。"""
        evaluator = ReportEvaluator()

        total_weight = sum(evaluator.weights.values())
        assert abs(total_weight - 1.0) < 0.01  # 权重总和应接近 1

    def test_init_with_custom_weights(self):
        """测试自定义权重初始化。"""
        custom_weights = {
            EvaluationDimension.ACCURACY: 0.5,
            EvaluationDimension.COMPLETENESS: 0.3,
            EvaluationDimension.CONSISTENCY: 0.2,
        }
        evaluator = ReportEvaluator(weights=custom_weights)

        assert evaluator.weights[EvaluationDimension.ACCURACY] == 0.5

    def test_evaluate_complete_report(self):
        """测试评估完整报告。"""
        evaluator = ReportEvaluator()

        result = evaluator.evaluate(
            report_id="test_report_1",
            report_content=SPECIES_RICHNESS_SAMPLE_REPORT,
            source_data=SPECIES_RICHNESS_DATA,
        )

        assert result.report_id == "test_report_1"
        assert 0 <= result.overall_score <= 100
        assert isinstance(result.quality_level, QualityLevel)
        assert len(result.dimension_scores) == 5  # 5 个维度

    def test_evaluate_poor_report(self):
        """测试评估低质量报告。"""
        evaluator = ReportEvaluator()

        result = evaluator.evaluate(
            report_id="poor_report",
            report_content=POOR_QUALITY_SAMPLE_REPORT,
            source_data=[],
        )

        # 低质量报告应该在某些维度得分较低
        # 由于准确性默认 100 分（无数据验证），主要看其他维度
        completeness_score = next(
            ds for ds in result.dimension_scores
            if ds.dimension == EvaluationDimension.COMPLETENESS
        )
        assert completeness_score.score < 70  # 完整性应该较低
        assert len(result.weaknesses) > 0

    def test_accuracy_evaluation(self):
        """测试数据准确性评估。"""
        evaluator = ReportEvaluator()

        result = evaluator.evaluate(
            report_id="accuracy_test",
            report_content=SPECIES_RICHNESS_SAMPLE_REPORT,
            source_data=SPECIES_RICHNESS_DATA,
            expected_metrics={"species_count": 5},
        )

        accuracy_score = next(
            ds for ds in result.dimension_scores
            if ds.dimension == EvaluationDimension.ACCURACY
        )
        assert accuracy_score.score > 0

    def test_completeness_evaluation(self):
        """测试完整性评估。"""
        evaluator = ReportEvaluator()

        result = evaluator.evaluate(
            report_id="completeness_test",
            report_content=SPECIES_RICHNESS_SAMPLE_REPORT,
            source_data=[],
        )

        completeness_score = next(
            ds for ds in result.dimension_scores
            if ds.dimension == EvaluationDimension.COMPLETENESS
        )

        # 完整报告应该有较高的完整性得分
        assert completeness_score.score >= 50
        # 报告中有"年"字，应该能检测到时间段
        assert completeness_score.details.get("has_numbers") is True

    def test_consistency_evaluation(self):
        """测试一致性评估。"""
        evaluator = ReportEvaluator()

        result = evaluator.evaluate(
            report_id="consistency_test",
            report_content=SPECIES_RICHNESS_SAMPLE_REPORT,
            source_data=[],
        )

        consistency_score = next(
            ds for ds in result.dimension_scores
            if ds.dimension == EvaluationDimension.CONSISTENCY
        )

        # 一致报告应该得分较高
        assert consistency_score.score >= 80

    def test_professionalism_evaluation(self):
        """测试专业性评估。"""
        evaluator = ReportEvaluator()

        result = evaluator.evaluate(
            report_id="professionalism_test",
            report_content=SPECIES_RICHNESS_SAMPLE_REPORT,
            source_data=[],
        )

        professionalism_score = next(
            ds for ds in result.dimension_scores
            if ds.dimension == EvaluationDimension.PROFESSIONALITY
        )

        # 专业报告应该有一定的专业性得分
        assert professionalism_score.score > 0

    def test_actionability_evaluation(self):
        """测试可操作性评估。"""
        evaluator = ReportEvaluator()

        result = evaluator.evaluate(
            report_id="actionability_test",
            report_content=SPECIES_RICHNESS_SAMPLE_REPORT,
            source_data=[],
        )

        actionability_score = next(
            ds for ds in result.dimension_scores
            if ds.dimension == EvaluationDimension.ACTIONABILITY
        )

        # 有建议的报告应该有可操作性得分
        assert actionability_score.score > 0

    def test_quality_level_determination(self):
        """测试质量等级判定。"""
        evaluator = ReportEvaluator()

        # 优秀 (>=90)
        assert evaluator._determine_quality_level(95) == QualityLevel.EXCELLENT
        assert evaluator._determine_quality_level(90) == QualityLevel.EXCELLENT

        # 良好 (75-89)
        assert evaluator._determine_quality_level(85) == QualityLevel.GOOD
        assert evaluator._determine_quality_level(75) == QualityLevel.GOOD

        # 中等 (60-74)
        assert evaluator._determine_quality_level(70) == QualityLevel.FAIR
        assert evaluator._determine_quality_level(60) == QualityLevel.FAIR

        # 较差 (<60)
        assert evaluator._determine_quality_level(50) == QualityLevel.POOR
        assert evaluator._determine_quality_level(0) == QualityLevel.POOR

    def test_feedback_generation(self):
        """测试反馈生成。"""
        evaluator = ReportEvaluator()

        result = evaluator.evaluate(
            report_id="feedback_test",
            report_content=SPECIES_RICHNESS_SAMPLE_REPORT,
            source_data=SPECIES_RICHNESS_DATA,
        )

        # 应该有反馈内容
        assert len(result.strengths) + len(result.weaknesses) > 0

    def test_evaluation_result_to_dict(self):
        """测试评估结果序列化。"""
        evaluator = ReportEvaluator()

        result = evaluator.evaluate(
            report_id="serialize_test",
            report_content=SPECIES_RICHNESS_SAMPLE_REPORT,
            source_data=[],
        )

        result_dict = result.to_dict()

        assert result_dict["report_id"] == "serialize_test"
        assert "overall_score" in result_dict
        assert "quality_level" in result_dict
        assert "dimension_scores" in result_dict
        assert "strengths" in result_dict
        assert "weaknesses" in result_dict


class TestEvaluationCase:
    """测试评测用例类。"""

    def test_case_creation(self):
        """测试用例创建。"""
        case = EvaluationCase(
            case_id="test_case",
            name="测试用例",
            description="用于测试的评测用例",
            difficulty="easy",
            report_type="test",
            expected_metrics={"metric1": 100},
            evaluation_criteria={"min_accuracy": 80},
        )

        assert case.case_id == "test_case"
        assert case.name == "测试用例"
        assert case.difficulty == "easy"

    def test_case_to_dict(self):
        """测试用例序列化。"""
        case = EvaluationCase(
            case_id="test_case",
            name="测试用例",
            description="测试",
            difficulty="medium",
            report_type="test",
            expected_metrics={},
            evaluation_criteria={},
        )

        case_dict = case.to_dict()

        assert case_dict["case_id"] == "test_case"
        assert case_dict["difficulty"] == "medium"


class TestEvaluationCaseLibrary:
    """测试评测用例库。"""

    def test_library_initialization(self):
        """测试用例库初始化。"""
        library = EvaluationCaseLibrary()

        all_cases = library.get_all_cases()
        assert len(all_cases) >= 4  # 至少有 4 个默认用例

    def test_get_case(self):
        """测试获取指定用例。"""
        library = EvaluationCaseLibrary()

        case = library.get_case("species_richness_basic")
        assert case is not None
        assert case.difficulty == "easy"

    def test_get_cases_by_difficulty(self):
        """测试按难度获取用例。"""
        library = EvaluationCaseLibrary()

        easy_cases = library.get_cases_by_difficulty("easy")
        assert len(easy_cases) >= 1

        hard_cases = library.get_cases_by_difficulty("hard")
        assert len(hard_cases) >= 2

    def test_add_case(self):
        """测试添加用例。"""
        library = EvaluationCaseLibrary()

        initial_count = len(library.get_all_cases())

        new_case = EvaluationCase(
            case_id="new_test_case",
            name="新测试用例",
            description="测试",
            difficulty="easy",
            report_type="test",
            expected_metrics={},
            evaluation_criteria={},
        )
        library.add_case(new_case)

        assert len(library.get_all_cases()) == initial_count + 1


class TestGlobalFunctions:
    """测试全局函数。"""

    def test_get_report_evaluator_singleton(self):
        """测试评估器单例模式。"""
        evaluator1 = get_report_evaluator()
        evaluator2 = get_report_evaluator()

        assert evaluator1 is evaluator2

    def test_get_case_library_singleton(self):
        """测试用例库单例模式。"""
        library1 = get_case_library()
        library2 = get_case_library()

        assert library1 is library2

    def test_evaluate_report_convenience(self):
        """测试便捷函数。"""
        result = evaluate_report(
            report_id="convenience_test",
            report_content=SPECIES_RICHNESS_SAMPLE_REPORT,
            source_data=SPECIES_RICHNESS_DATA,
        )

        assert result is not None
        assert result.report_id == "convenience_test"


class TestEvalCases:
    """测试评测用例模块。"""

    def test_get_case(self):
        """测试获取用例。"""
        case = get_case("species_richness_basic")

        assert case is not None
        assert "data" in case
        assert "expected" in case
        assert "sample_report" in case

    def test_get_all_cases(self):
        """测试获取所有用例。"""
        cases = get_all_cases()

        assert len(cases) >= 4
        assert "species_richness_basic" in cases
        assert "trend_analysis_medium" in cases
        assert "diversity_index_hard" in cases
        assert "conservation_priority_hard" in cases

    def test_get_cases_by_difficulty(self):
        """测试按难度筛选用例。"""
        easy_cases = get_cases_by_difficulty("easy")
        assert len(easy_cases) >= 1

        medium_cases = get_cases_by_difficulty("medium")
        assert len(medium_cases) >= 1

        hard_cases = get_cases_by_difficulty("hard")
        assert len(hard_cases) >= 2


class TestFullEvaluationWorkflow:
    """测试完整评估流程。"""

    def test_full_evaluation_with_sample_report(self):
        """测试完整评估流程（使用示例报告）。"""
        evaluator = ReportEvaluator()

        result = evaluator.evaluate(
            report_id="full_test",
            report_content=SPECIES_RICHNESS_SAMPLE_REPORT,
            source_data=SPECIES_RICHNESS_DATA,
            expected_metrics={"species_count": 5, "dominant_species": "松鼠"},
        )

        # 验证评估结果
        assert result.overall_score > 0
        assert result.quality_level in [
            QualityLevel.EXCELLENT,
            QualityLevel.GOOD,
            QualityLevel.FAIR,
        ]
        assert len(result.dimension_scores) == 5
        assert all(0 <= ds.score <= 100 for ds in result.dimension_scores)

        # 验证反馈
        assert len(result.strengths) + len(result.weaknesses) > 0


if __name__ == '__main__':
    pytest.main([__file__, '-v'])
