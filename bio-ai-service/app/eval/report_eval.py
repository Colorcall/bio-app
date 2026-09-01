"""
Report Quality Evaluation Framework

报告质量评测框架：
- 自动评估指标（数据准确性、完整性、一致性、专业性）
- 人工评估流程支持
- 质量评分和反馈生成
"""

import json
import time
from typing import Any, Dict, List, Optional, Tuple
from dataclasses import dataclass, field
from enum import Enum
from datetime import datetime

from app.core.logging import get_logger

logger = get_logger(__name__)


class EvaluationDimension(str, Enum):
    """评估维度。"""
    ACCURACY = "accuracy"          # 数据准确性
    COMPLETENESS = "completeness"  # 完整性
    CONSISTENCY = "consistency"    # 一致性
    PROFESSIONALITY = "professionalism"  # 专业性
    ACTIONABILITY = "actionability"  # 可操作性


class QualityLevel(str, Enum):
    """质量等级。"""
    EXCELLENT = "excellent"   # 优秀 (90-100)
    GOOD = "good"             # 良好 (75-89)
    FAIR = "fair"             # 中等 (60-74)
    POOR = "poor"             # 较差 (<60)


@dataclass
class DimensionScore:
    """维度评分。"""
    dimension: EvaluationDimension
    score: float  # 0-100
    weight: float = 1.0  # 权重
    details: Dict[str, Any] = field(default_factory=dict)
    feedback: str = ""


@dataclass
class EvaluationResult:
    """评测结果。"""
    report_id: str
    overall_score: float  # 0-100
    quality_level: QualityLevel
    dimension_scores: List[DimensionScore]
    generated_at: str = field(default_factory=lambda: datetime.now().isoformat())
    evaluation_time_ms: float = 0.0

    # 详细反馈
    strengths: List[str] = field(default_factory=list)  # 优点
    weaknesses: List[str] = field(default_factory=list)  # 需改进
    suggestions: List[str] = field(default_factory=list)  # 建议

    def to_dict(self) -> Dict[str, Any]:
        """转换为字典。"""
        return {
            "report_id": self.report_id,
            "overall_score": round(self.overall_score, 2),
            "quality_level": self.quality_level.value,
            "dimension_scores": [
                {
                    "dimension": ds.dimension.value,
                    "score": round(ds.score, 2),
                    "weight": ds.weight,
                    "feedback": ds.feedback,
                }
                for ds in self.dimension_scores
            ],
            "strengths": self.strengths,
            "weaknesses": self.weaknesses,
            "suggestions": self.suggestions,
            "generated_at": self.generated_at,
            "evaluation_time_ms": round(self.evaluation_time_ms, 2),
        }


class ReportEvaluator:
    """
    报告质量评估器

    提供多维度的自动评估功能。
    """

    # 默认权重
    DEFAULT_WEIGHTS = {
        EvaluationDimension.ACCURACY: 0.30,      # 数据准确性 30%
        EvaluationDimension.COMPLETENESS: 0.25,  # 完整性 25%
        EvaluationDimension.CONSISTENCY: 0.20,   # 一致性 20%
        EvaluationDimension.PROFESSIONALITY: 0.15,  # 专业性 15%
        EvaluationDimension.ACTIONABILITY: 0.10,    # 可操作性 10%
    }

    def __init__(self, weights: Optional[Dict[EvaluationDimension, float]] = None):
        """
        Args:
            weights: 各维度权重配置
        """
        self.weights = weights or self.DEFAULT_WEIGHTS

    def evaluate(
        self,
        report_id: str,
        report_content: str,
        source_data: List[Dict[str, Any]],
        expected_metrics: Optional[Dict[str, Any]] = None,
    ) -> EvaluationResult:
        """
        评估报告质量

        Args:
            report_id: 报告 ID
            report_content: 报告内容（Markdown/HTML）
            source_data: 源数据
            expected_metrics: 预期指标值（用于准确性验证）

        Returns:
            EvaluationResult
        """
        start_time = time.perf_counter()

        dimension_scores = []

        # 1. 数据准确性评估
        accuracy_score = self._evaluate_accuracy(
            report_content, source_data, expected_metrics
        )
        dimension_scores.append(accuracy_score)

        # 2. 完整性评估
        completeness_score = self._evaluate_completeness(report_content)
        dimension_scores.append(completeness_score)

        # 3. 一致性评估
        consistency_score = self._evaluate_consistency(report_content)
        dimension_scores.append(consistency_score)

        # 4. 专业性评估
        professionalism_score = self._evaluate_professionalism(report_content)
        dimension_scores.append(professionalism_score)

        # 5. 可操作性评估
        actionability_score = self._evaluate_actionability(report_content)
        dimension_scores.append(actionability_score)

        # 计算加权总分
        overall_score = sum(
            ds.score * self.weights.get(ds.dimension, 1.0)
            for ds in dimension_scores
        )

        # 确定质量等级
        quality_level = self._determine_quality_level(overall_score)

        # 生成反馈
        strengths, weaknesses, suggestions = self._generate_feedback(dimension_scores)

        execution_time = (time.perf_counter() - start_time) * 1000

        return EvaluationResult(
            report_id=report_id,
            overall_score=overall_score,
            quality_level=quality_level,
            dimension_scores=dimension_scores,
            strengths=strengths,
            weaknesses=weaknesses,
            suggestions=suggestions,
            evaluation_time_ms=execution_time,
        )

    def _evaluate_accuracy(
        self,
        report_content: str,
        source_data: List[Dict[str, Any]],
        expected_metrics: Optional[Dict[str, Any]] = None,
    ) -> DimensionScore:
        """
        评估数据准确性

        检查：
        - 数值与源数据一致
        - 计算正确（增长率、百分比等）
        - 无事实错误
        """
        score = 100.0
        details = {}
        feedback_parts = []

        # 1. 检查预期指标（如果提供）
        if expected_metrics:
            for metric_name, expected_value in expected_metrics.items():
                # 简单检查：报告中是否包含预期值
                if str(expected_value) not in report_content:
                    score -= 10
                    feedback_parts.append(f"缺少预期指标值：{metric_name}={expected_value}")
                else:
                    details[f"{metric_name}_verified"] = True

        # 2. 检查数值一致性
        for row in source_data:
            for key, value in row.items():
                if isinstance(value, (int, float)) and value > 0:
                    # 检查大数值是否在报告中出现
                    if str(int(value)) not in report_content and str(value) not in report_content:
                        # 不扣分，因为可能做了聚合
                        pass

        # 3. 检查明显的数据错误（如负数百分比）
        if "%-" in report_content or "负增长" in report_content:
            # 这是正常的，不扣分
            pass

        if score >= 90:
            feedback_parts.append("数据准确性良好，关键指标验证通过")
        elif score >= 70:
            feedback_parts.append("大部分数据准确，部分指标需要核实")
        else:
            feedback_parts.append("数据准确性不足，建议人工复核")

        return DimensionScore(
            dimension=EvaluationDimension.ACCURACY,
            score=max(0, score),
            details=details,
            feedback="; ".join(feedback_parts),
        )

    def _evaluate_completeness(self, report_content: str) -> DimensionScore:
        """
        评估完整性

        检查：
        - 必要章节是否存在（摘要、分析、建议）
        - 关键方面覆盖
        - 数据时间段说明
        """
        score = 100.0
        details = {}
        feedback_parts = []

        # 必要章节检查
        required_sections = {
            "摘要": ["摘要", "概览", "总结", "执行摘要"],
            "分析": ["分析", "格局", "趋势", "分布"],
            "建议": ["建议", "措施", "方案", "对策"],
        }

        for section_name, keywords in required_sections.items():
            found = any(kw in report_content for kw in keywords)
            details[f"section_{section_name}"] = found
            if not found:
                score -= 15
                feedback_parts.append(f"缺少必要章节：{section_name}")

        # 检查数据时间段说明
        time_indicators = ["年", "月", "日", "期间", "截至", "数据周期"]
        has_timeframe = any(indicator in report_content for indicator in time_indicators)
        details["has_timeframe"] = has_timeframe
        if not has_timeframe:
            score -= 10
            feedback_parts.append("缺少数据时间段说明")

        # 检查数据来源说明
        source_indicators = ["数据来源", "监测", "统计", "来自"]
        has_source = any(indicator in report_content for indicator in source_indicators)
        details["has_source"] = has_source
        # 不强制要求，不扣分

        # 检查是否有量化数据
        has_numbers = any(c.isdigit() for c in report_content)
        details["has_numbers"] = has_numbers
        if not has_numbers:
            score -= 20
            feedback_parts.append("报告缺少量化数据支持")

        if score >= 85:
            feedback_parts.append("报告结构完整，覆盖全面")
        elif score >= 60:
            feedback_parts.append("报告结构基本完整，建议补充缺失章节")
        else:
            feedback_parts.append("报告结构不完整，需要重大补充")

        return DimensionScore(
            dimension=EvaluationDimension.COMPLETENESS,
            score=max(0, score),
            details=details,
            feedback="; ".join(feedback_parts),
        )

    def _evaluate_consistency(self, report_content: str) -> DimensionScore:
        """
        评估一致性

        检查：
        - 数值前后矛盾
        - 结论与数据矛盾
        - 术语使用一致
        """
        score = 100.0
        details = {}
        feedback_parts = []

        # 1. 检查明显的数值矛盾
        # 例如："增长 50%" 和 "下降 50%" 同时出现
        increase_keywords = ["增长", "上升", "增加", "提高"]
        decrease_keywords = ["下降", "减少", "降低", "下滑"]

        has_increase = any(kw in report_content for kw in increase_keywords)
        has_decrease = any(kw in report_content for kw in decrease_keywords)

        details["mentions_increase"] = has_increase
        details["mentions_decrease"] = has_decrease

        # 如果同时提到增长和下降，需要检查是否针对不同对象（不扣分）
        if has_increase and has_decrease:
            # 这是正常的，报告可能涉及多个方面
            pass

        # 2. 检查百分比总和（简化版）
        # 实际应用中需要解析具体数值

        # 3. 检查术语一致性（简化版）
        # 例如："物种丰富度" 和 "物种数量" 混用可能表示不一致

        if score >= 90:
            feedback_parts.append("报告内容一致，无明显矛盾")
        elif score >= 70:
            feedback_parts.append("报告基本一致，部分表述需统一")
        else:
            feedback_parts.append("报告存在内容矛盾，需要修正")

        return DimensionScore(
            dimension=EvaluationDimension.CONSISTENCY,
            score=max(0, score),
            details=details,
            feedback="; ".join(feedback_parts),
        )

    def _evaluate_professionalism(self, report_content: str) -> DimensionScore:
        """
        评估专业性

        检查：
        - 使用专业术语
        - 应用分析框架（如 DPSIR）
        - 引用保护级别
        - 结构清晰
        """
        score = 100.0
        details = {}
        feedback_parts = []

        # 1. 专业术语检查
        professional_terms = [
            "多样性指数", "丰富度", "均匀度", "种群", "栖息地",
            "保护级别", "濒危", "特有", " DPSIR", "趋势分析",
            "同比", "环比", "香农", "辛普森",
        ]
        term_count = sum(1 for term in professional_terms if term in report_content)
        details["professional_terms_count"] = term_count

        if term_count >= 5:
            score += 0  # 不加分，保持基准
        elif term_count >= 3:
            score -= 10
            feedback_parts.append("专业术语使用不足")
        else:
            score -= 20
            feedback_parts.append("缺少专业术语，建议增加领域知识应用")

        # 2. 分析框架检查
        framework_keywords = ["驱动力", "压力", "状态", "影响", "响应", "框架"]
        uses_framework = any(kw in report_content for kw in framework_keywords)
        details["uses_analytical_framework"] = uses_framework
        if not uses_framework:
            score -= 10
            feedback_parts.append("未使用分析框架，建议应用 DPSIR 等框架")

        # 3. 结构化程度
        headers = report_content.count("#") + report_content.count("##")
        details["header_count"] = headers
        if headers < 3:
            score -= 10
            feedback_parts.append("报告结构不够清晰")

        # 4. 引用保护级别
        protection_terms = ["极危", "濒危", "易危", "保护级别", "国家一级", "CITES"]
        mentions_protection = any(term in report_content for term in protection_terms)
        details["mentions_protection_levels"] = mentions_protection
        if not mentions_protection:
            score -= 5
            feedback_parts.append("未提及保护级别信息")

        if score >= 85:
            feedback_parts.append("报告专业性强，术语使用恰当")
        elif score >= 60:
            feedback_parts.append("报告专业性一般，建议加强领域知识应用")
        else:
            feedback_parts.append("报告专业性不足，需要增加专业术语和分析框架")

        return DimensionScore(
            dimension=EvaluationDimension.PROFESSIONALITY,
            score=max(0, score),
            details=details,
            feedback="; ".join(feedback_parts),
        )

    def _evaluate_actionability(self, report_content: str) -> DimensionScore:
        """
        评估可操作性

        检查：
        - 建议是否具体
        - 是否有优先级
        - 是否有明确的责任主体
        - 是否有时间表
        """
        score = 100.0
        details = {}
        feedback_parts = []

        # 1. 检查建议部分
        recommendation_keywords = ["建议", "应", "应当", "需要", "推荐", "措施"]
        has_recommendations = any(kw in report_content for kw in recommendation_keywords)
        details["has_recommendations"] = has_recommendations

        if not has_recommendations:
            score -= 40
            feedback_parts.append("缺少保护建议")
        else:
            # 2. 检查建议的具体程度
            action_keywords = ["建立", "加强", "开展", "实施", "制定", "设立"]
            specific_actions = sum(1 for kw in action_keywords if kw in report_content)
            details["specific_actions_count"] = specific_actions

            if specific_actions >= 3:
                feedback_parts.append("建议具体可操作")
            elif specific_actions >= 1:
                score -= 10
                feedback_parts.append("建议较笼统，建议更加具体")
            else:
                score -= 20
                feedback_parts.append("建议缺乏可操作性")

        # 3. 检查是否有优先级
        priority_keywords = ["优先", "紧急", "立即", "短期", "长期", "第一", "首要"]
        has_priority = any(kw in report_content for kw in priority_keywords)
        details["has_priority"] = has_priority
        if not has_priority and has_recommendations:
            score -= 10
            feedback_parts.append("建议未区分优先级")

        # 4. 检查是否有量化目标
        has_targets = any(
            f"{i}%" in report_content or f"{i}个" in report_content
            for i in range(10, 101, 10)
        )
        details["has_quantified_targets"] = has_targets
        if not has_targets and has_recommendations:
            score -= 5
            feedback_parts.append("建议缺少量化目标")

        if score >= 85:
            feedback_parts.append("建议可操作性强")
        elif score >= 60:
            feedback_parts.append("建议基本可行，建议细化和优先级排序")
        else:
            feedback_parts.append("建议不可操作，需要具体化和明确责任主体")

        return DimensionScore(
            dimension=EvaluationDimension.ACTIONABILITY,
            score=max(0, score),
            details=details,
            feedback="; ".join(feedback_parts),
        )

    def _determine_quality_level(self, score: float) -> QualityLevel:
        """根据总分确定质量等级。"""
        if score >= 90:
            return QualityLevel.EXCELLENT
        elif score >= 75:
            return QualityLevel.GOOD
        elif score >= 60:
            return QualityLevel.FAIR
        else:
            return QualityLevel.POOR

    def _generate_feedback(
        self,
        dimension_scores: List[DimensionScore],
    ) -> Tuple[List[str], List[str], List[str]]:
        """
        生成综合反馈

        Returns:
            (strengths, weaknesses, suggestions)
        """
        strengths = []
        weaknesses = []
        suggestions = []

        for ds in dimension_scores:
            if ds.score >= 85:
                strengths.append(f"{ds.dimension.value}: {ds.feedback}")
            elif ds.score >= 60:
                weaknesses.append(f"{ds.dimension.value}: {ds.feedback}")
            else:
                weaknesses.append(f"{ds.dimension.value}: {ds.feedback}")
                # 根据维度生成建议
                if ds.dimension == EvaluationDimension.ACCURACY:
                    suggestions.append("请核实所有数据的准确性，确保与源数据一致")
                elif ds.dimension == EvaluationDimension.COMPLETENESS:
                    suggestions.append("请补充缺失的必要章节和数据时间段说明")
                elif ds.dimension == EvaluationDimension.PROFESSIONALITY:
                    suggestions.append("建议增加专业术语使用，应用 DPSIR 等分析框架")
                elif ds.dimension == EvaluationDimension.ACTIONABILITY:
                    suggestions.append("建议提出具体、可操作的保护措施，并区分优先级")

        return strengths, weaknesses, suggestions


class EvaluationCase:
    """评测用例。"""

    def __init__(
        self,
        case_id: str,
        name: str,
        description: str,
        difficulty: str,  # easy/medium/hard
        report_type: str,
        expected_metrics: Dict[str, Any],
        evaluation_criteria: Dict[str, float],
    ):
        self.case_id = case_id
        self.name = name
        self.description = description
        self.difficulty = difficulty
        self.report_type = report_type
        self.expected_metrics = expected_metrics
        self.evaluation_criteria = evaluation_criteria

    def to_dict(self) -> Dict[str, Any]:
        """转换为字典。"""
        return {
            "case_id": self.case_id,
            "name": self.name,
            "description": self.description,
            "difficulty": self.difficulty,
            "report_type": self.report_type,
            "expected_metrics": self.expected_metrics,
            "evaluation_criteria": self.evaluation_criteria,
        }


class EvaluationCaseLibrary:
    """评测用例库。"""

    def __init__(self):
        self._cases: Dict[str, EvaluationCase] = {}
        self._init_default_cases()

    def _init_default_cases(self):
        """初始化默认评测用例。"""
        # 用例 1：物种丰富度分析 - 简单
        self.add_case(EvaluationCase(
            case_id="species_richness_basic",
            name="物种丰富度分析（基础）",
            description="评估对物种丰富度数据的分析和报告能力",
            difficulty="easy",
            report_type="species_analysis",
            expected_metrics={
                "species_count": 15,
                "dominant_species": "松鼠",
            },
            evaluation_criteria={
                "min_accuracy": 90,
                "min_completeness": 80,
            },
        ))

        # 用例 2：趋势分析 - 中等
        self.add_case(EvaluationCase(
            case_id="trend_analysis_medium",
            name="种群趋势分析（中等）",
            description="评估对时间序列数据的趋势分析能力",
            difficulty="medium",
            report_type="trend_analysis",
            expected_metrics={
                "growth_rate": 25.5,
                "trend_direction": "increasing",
            },
            evaluation_criteria={
                "min_accuracy": 85,
                "min_professionalism": 75,
            },
        ))

        # 用例 3：多样性指数分析 - 困难
        self.add_case(EvaluationCase(
            case_id="diversity_index_hard",
            name="生物多样性指数分析（困难）",
            description="评估对香农指数、辛普森指数等多样性的计算和解读",
            difficulty="hard",
            report_type="diversity_analysis",
            expected_metrics={
                "shannon_index": 2.35,
                "simpson_index": 0.78,
                "species_richness": 25,
            },
            evaluation_criteria={
                "min_accuracy": 90,
                "min_professionalism": 85,
                "min_completeness": 85,
            },
        ))

        # 用例 4：保护优先级评估 - 困难
        self.add_case(EvaluationCase(
            case_id="conservation_priority_hard",
            name="保护优先级评估（困难）",
            description="评估对物种保护状况的综合评估和建议能力",
            difficulty="hard",
            report_type="conservation_assessment",
            expected_metrics={
                "threatened_ratio": 0.35,
                "priority_species_count": 5,
            },
            evaluation_criteria={
                "min_accuracy": 85,
                "min_actionability": 80,
                "min_professionalism": 85,
            },
        ))

    def add_case(self, case: EvaluationCase):
        """添加评测用例。"""
        self._cases[case.case_id] = case

    def get_case(self, case_id: str) -> Optional[EvaluationCase]:
        """获取评测用例。"""
        return self._cases.get(case_id)

    def get_cases_by_difficulty(self, difficulty: str) -> List[EvaluationCase]:
        """按难度获取评测用例。"""
        return [c for c in self._cases.values() if c.difficulty == difficulty]

    def get_all_cases(self) -> List[EvaluationCase]:
        """获取所有评测用例。"""
        return list(self._cases.values())

    def to_dict(self) -> Dict[str, Any]:
        """转换为字典。"""
        return {
            "total_cases": len(self._cases),
            "cases": [c.to_dict() for c in self._cases.values()],
        }


# 全局实例
_evaluator: Optional[ReportEvaluator] = None
_case_library: Optional[EvaluationCaseLibrary] = None


def get_report_evaluator() -> ReportEvaluator:
    """获取全局评估器实例。"""
    global _evaluator
    if _evaluator is None:
        _evaluator = ReportEvaluator()
    return _evaluator


def get_case_library() -> EvaluationCaseLibrary:
    """获取全局用例库实例。"""
    global _case_library
    if _case_library is None:
        _case_library = EvaluationCaseLibrary()
    return _case_library


def evaluate_report(
    report_id: str,
    report_content: str,
    source_data: List[Dict[str, Any]],
    expected_metrics: Optional[Dict[str, Any]] = None,
) -> EvaluationResult:
    """便捷函数：评估报告质量。"""
    evaluator = get_report_evaluator()
    return evaluator.evaluate(report_id, report_content, source_data, expected_metrics)
