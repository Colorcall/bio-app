"""
单元测试：指标计算服务

测试生物多样性指标计算功能：
1. 物种丰富度
2. 香农多样性指数
3. 辛普森多样性指数
4. 皮洛均匀度指数
5. 增长率
6. 保护级别分布
"""

import pytest
from typing import List, Dict, Any

from app.services.metrics_service import (
    MetricsService,
    MetricResult,
    get_metrics_service,
)


class TestSpeciesRichness:
    """测试物种丰富度计算。"""

    def test_basic_richness(self):
        """测试基础物种丰富度计算。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "count": 10},
            {"species_name": "物种 B", "count": 20},
            {"species_name": "物种 C", "count": 15},
        ]

        result = service.calculate_species_richness(data)

        assert result.metric_name == "species_richness"
        assert result.value == 3
        assert result.unit == "种"
        # 3 个物种较少，quality 为 warning
        assert result.quality == "warning"

    def test_empty_data(self):
        """测试空数据。"""
        service = MetricsService()
        data: List[Dict[str, Any]] = []

        result = service.calculate_species_richness(data)

        assert result.value == 0
        assert result.quality == "warning"

    def test_single_species(self):
        """测试单一物种。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "count": 10},
            {"species_name": "物种 A", "count": 20},
        ]

        result = service.calculate_species_richness(data)

        assert result.value == 1
        assert result.quality == "warning"


class TestShannonIndex:
    """测试香农多样性指数计算。"""

    def test_basic_shannon(self):
        """测试基础香农指数计算。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "count": 25},
            {"species_name": "物种 B", "count": 25},
            {"species_name": "物种 C", "count": 25},
            {"species_name": "物种 D", "count": 25},
        ]

        result = service.calculate_shannon_index(data)

        # 4 个物种均匀分布，H' = ln(4) ≈ 1.386
        assert result.metric_name == "shannon_index"
        assert 1.3 < result.value < 1.4
        assert result.quality == "normal"

    def test_uneven_distribution(self):
        """测试不均匀分布。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "count": 97},
            {"species_name": "物种 B", "count": 1},
            {"species_name": "物种 C", "count": 1},
            {"species_name": "物种 D", "count": 1},
        ]

        result = service.calculate_shannon_index(data)

        # 优势种明显，指数较低
        assert result.value < 0.5
        assert result.quality == "warning"

    def test_empty_data(self):
        """测试空数据。"""
        service = MetricsService()
        data: List[Dict[str, Any]] = []

        result = service.calculate_shannon_index(data)

        assert result.value == 0.0
        assert result.quality == "warning"


class TestSimpsonIndex:
    """测试辛普森多样性指数计算。"""

    def test_basic_simpson(self):
        """测试基础辛普森指数计算。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "count": 25},
            {"species_name": "物种 B", "count": 25},
            {"species_name": "物种 C", "count": 25},
            {"species_name": "物种 D", "count": 25},
        ]

        result = service.calculate_simpson_index(data)

        # 4 个物种均匀分布，D = 1 - 4*(0.25)^2 = 1 - 0.25 = 0.75
        assert 0.7 < result.value < 0.8
        assert result.quality == "normal"

    def test_dominant_species(self):
        """测试优势种情况。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "count": 97},
            {"species_name": "物种 B", "count": 1},
            {"species_name": "物种 C", "count": 1},
        ]

        result = service.calculate_simpson_index(data)

        # 优势种明显，指数较低
        assert result.value < 0.1
        assert result.quality == "warning"


class TestPielouEvenness:
    """测试皮洛均匀度指数计算。"""

    def test_shannon_failure_propagates_warning(self):
        """测试香农指数计算失败时，均匀度指数应传播警告而非返回错误值 0.0。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "count": 0},
            {"species_name": "物种 B", "count": 0},
        ]

        result = service.calculate_pielou_evenness(data)

        assert result.quality == "warning"
        assert "无法计算" in result.description

    def test_perfect_evenness(self):
        """测试完全均匀分布。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "count": 25},
            {"species_name": "物种 B", "count": 25},
            {"species_name": "物种 C", "count": 25},
            {"species_name": "物种 D", "count": 25},
        ]

        result = service.calculate_pielou_evenness(data)

        # 均匀分布，J 应接近 1
        assert result.value > 0.9
        assert result.quality == "normal"

    def test_uneven_distribution(self):
        """测试不均匀分布。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "count": 97},
            {"species_name": "物种 B", "count": 1},
            {"species_name": "物种 C", "count": 1},
            {"species_name": "物种 D", "count": 1},
        ]

        result = service.calculate_pielou_evenness(data)

        # 不均匀分布，J 较低
        assert result.value < 0.5
        assert result.quality in ["warning", "normal"]


class TestGrowthRate:
    """测试增长率计算。"""

    def test_positive_growth(self):
        """测试正增长。"""
        service = MetricsService()
        data = [
            {"date": "2023-01", "count": 100},
            {"date": "2023-02", "count": 120},
            {"date": "2023-03", "count": 160},  # 增长率 60% > 50%
        ]

        result = service.calculate_growth_rate(data)

        assert result.value == 60.0  # (160-100)/100 * 100 = 60%
        assert result.quality == "warning"  # 增长显著

    def test_negative_growth(self):
        """测试负增长。"""
        service = MetricsService()
        data = [
            {"date": "2023-01", "count": 100},
            {"date": "2023-02", "count": 90},
            {"date": "2023-03", "count": 70},
        ]

        result = service.calculate_growth_rate(data)

        assert result.value == -30.0  # (70-100)/100 * 100 = -30%
        assert result.quality == "critical"  # 下降明显

    def test_stable(self):
        """测试稳定情况。"""
        service = MetricsService()
        data = [
            {"date": "2023-01", "count": 100},
            {"date": "2023-02", "count": 102},
            {"date": "2023-03", "count": 98},
        ]

        result = service.calculate_growth_rate(data)

        assert -10 < result.value < 10
        assert result.quality == "normal"

    def test_insufficient_data(self):
        """测试数据不足。"""
        service = MetricsService()
        data = [{"date": "2023-01", "count": 100}]

        result = service.calculate_growth_rate(data)

        assert result.value == 0.0
        assert result.quality == "warning"

    def test_zero_base_value_no_inf(self):
        """测试初期值为零时，不应返回 float('inf')。"""
        service = MetricsService()
        data = [
            {"date": "2023-01", "count": 0},
            {"date": "2023-02", "count": 100},
        ]

        result = service.calculate_growth_rate(data)

        assert result.value != float('inf')
        assert result.quality == "warning"
        assert "初期值为零" in result.description

    def test_unsorted_data_sorted_by_time_column(self):
        """测试乱序数据会按 time_column 排序后再计算。"""
        service = MetricsService()
        data = [
            {"date": "2023-03", "count": 130},
            {"date": "2023-01", "count": 100},
            {"date": "2023-02", "count": 115},
        ]

        result = service.calculate_growth_rate(data, value_column="count", time_column="date")

        # 排序后：100 → 130，增长率 = 30%
        assert result.value == 30.0


class TestMOMGrowth:
    """测试环比增长率计算。"""

    def test_zero_prev_value_no_inf(self):
        """测试上期值为零时，不应返回 float('inf')。"""
        service = MetricsService()
        data = [
            {"month": "2023-01", "count": 0},
            {"month": "2023-02", "count": 100},
        ]

        result = service.calculate_mom_growth(data)

        assert result.value != float('inf')
        assert result.quality == "warning"
        assert "上期值为零" in result.description

    def test_unsorted_data_sorted_by_month_column(self):
        """测试乱序数据会按 month_column 排序后再计算。"""
        service = MetricsService()
        data = [
            {"month": "2023-03", "count": 130},
            {"month": "2023-01", "count": 100},
            {"month": "2023-02", "count": 115},
        ]

        result = service.calculate_mom_growth(data, value_column="count", month_column="month")

        # 排序后：2023-02=115 → 2023-03=130
        expected = (130 - 115) / 115 * 100
        assert abs(result.value - expected) < 0.01


class TestYOYGrowth:
    """测试同比增长率计算。"""

    def test_yoy_positive(self):
        """测试同比增长。"""
        service = MetricsService()
        data = [
            {"year": 2022, "count": 1000},
            {"year": 2023, "count": 1200},
        ]

        result = service.calculate_yoy_growth(data)

        assert result.value == 20.0

    def test_yoy_negative(self):
        """测试同比下降。"""
        service = MetricsService()
        data = [
            {"year": 2022, "count": 1000},
            {"year": 2023, "count": 800},
        ]

        result = service.calculate_yoy_growth(data)

        assert result.value == -20.0

    def test_zero_prev_year_value_no_inf(self):
        """测试上年值为零时，不应返回 float('inf')。"""
        service = MetricsService()
        data = [
            {"year": 2022, "count": 0},
            {"year": 2023, "count": 100},
        ]

        result = service.calculate_yoy_growth(data)

        assert result.value != float('inf')
        assert result.quality == "warning"
        assert "2022" in result.description


class TestProtectionDistribution:
    """测试保护级别分布计算。"""

    def test_threatened_species(self):
        """测试受威胁物种比例。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "protection_level": "极危"},
            {"species_name": "物种 B", "protection_level": "濒危"},
            {"species_name": "物种 C", "protection_level": "无危"},
            {"species_name": "物种 D", "protection_level": "无危"},
        ]

        result = service.calculate_protection_distribution(data)

        # 2/4 = 50% 受威胁
        assert result.value == 0.5
        assert result.quality == "critical"

    def test_low_threat(self):
        """测试低受威胁比例。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "protection_level": "无危"},
            {"species_name": "物种 B", "protection_level": "无危"},
            {"species_name": "物种 C", "protection_level": "无危"},
            {"species_name": "物种 D", "protection_level": "近危"},
        ]

        result = service.calculate_protection_distribution(data)

        # 0/4 = 0% 受威胁（近危不算受威胁）
        assert result.value == 0.0
        assert result.quality == "normal"


class TestCalculateAllApplicable:
    """测试自动计算所有适用指标。"""

    def test_auto_detect_species_metrics(self):
        """测试自动检测物种相关指标。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "count": 25},
            {"species_name": "物种 B", "count": 25},
            {"species_name": "物种 C", "count": 25},
        ]

        results = service.calculate_all_applicable(data)

        metric_names = [r.metric_name for r in results]
        assert "species_richness" in metric_names
        assert "shannon_index" in metric_names
        assert "simpson_index" in metric_names
        assert "pielou_evenness" in metric_names

    def test_auto_detect_time_series(self):
        """测试自动检测时间序列指标。"""
        service = MetricsService()
        data = [
            {"date": "2023-01", "count": 100},
            {"date": "2023-02", "count": 120},
            {"date": "2023-03", "count": 150},
        ]

        results = service.calculate_all_applicable(data)

        metric_names = [r.metric_name for r in results]
        assert "growth_rate" in metric_names

    def test_auto_detect_protection(self):
        """测试自动检测保护级别指标。"""
        service = MetricsService()
        data = [
            {"species_name": "物种 A", "protection_level": "极危"},
            {"species_name": "物种 B", "protection_level": "无危"},
        ]

        results = service.calculate_all_applicable(data)

        metric_names = [r.metric_name for r in results]
        assert "protection_distribution" in metric_names


class TestGlobalService:
    """测试全局服务函数。"""

    def test_singleton(self):
        """测试单例模式。"""
        service1 = get_metrics_service()
        service2 = get_metrics_service()

        assert service1 is service2

    def test_thread_safety(self):
        """测试多线程并发获取单例时的线程安全性。"""
        import threading
        import app.services.metrics_service as ms_module

        original = ms_module._metrics_service
        ms_module._metrics_service = None

        results = []
        errors = []

        def get_service():
            try:
                svc = get_metrics_service()
                results.append(id(svc))
            except Exception as e:
                errors.append(e)

        threads = [threading.Thread(target=get_service) for _ in range(20)]
        for t in threads:
            t.start()
        for t in threads:
            t.join()

        ms_module._metrics_service = original

        assert len(errors) == 0
        assert len(set(results)) == 1


class TestMetricResult:
    """测试 MetricResult 数据类。"""

    def test_metric_result_creation(self):
        """测试指标结果创建。"""
        result = MetricResult(
            metric_name="test_metric",
            metric_name_cn="测试指标",
            value=42.0,
            unit="个",
            description="测试描述",
            interpretation="测试结果解读",
            formula="test = count(*)",
            quality="normal",
        )

        assert result.metric_name == "test_metric"
        assert result.metric_name_cn == "测试指标"
        assert result.value == 42.0
        assert result.unit == "个"


if __name__ == '__main__':
    pytest.main([__file__, '-v'])
