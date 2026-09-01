"""
Metrics Service for Biodiversity Analysis

基于语义层自动计算生物多样性指标：
- 物种丰富度（Species Richness）
- 多样性指数（Shannon Index, Simpson Index）
- 均匀度指数（Pielou Evenness）
- 年度增长率、同比/环比
- 保护级别分布
"""

import math
import threading
from typing import Any, Callable, Dict, List, Optional
from dataclasses import dataclass, field

from app.core.logging import get_logger

logger = get_logger(__name__)


@dataclass
class MetricResult:
    """指标计算结果。"""
    metric_name: str
    metric_name_cn: str
    value: float
    unit: str = ""
    description: str = ""
    interpretation: str = ""  # 结果解读
    formula: str = ""  # 计算公式
    quality: str = "normal"  # normal/warning/critical


class MetricsService:
    """
    生物多样性指标计算服务

    基于语义层定义自动识别和计算指标。
    """

    def __init__(self):
        self._metric_registry = self._register_metrics()

    def _register_metrics(self) -> Dict[str, Callable]:
        """注册可用的指标计算方法。"""
        return {
            "species_richness": self.calculate_species_richness,
            "shannon_index": self.calculate_shannon_index,
            "simpson_index": self.calculate_simpson_index,
            "pielou_evenness": self.calculate_pielou_evenness,
            "growth_rate": self.calculate_growth_rate,
            "yoy_growth": self.calculate_yoy_growth,
            "mom_growth": self.calculate_mom_growth,
            "protection_level_distribution": self.calculate_protection_distribution,
        }

    def calculate_species_richness(
        self,
        data: List[Dict[str, Any]],
        species_column: str = "species_name",
        **kwargs
    ) -> MetricResult:
        """
        计算物种丰富度（物种数量）

        Args:
            data: 数据列表
            species_column: 物种名称列

        Returns:
            MetricResult
        """
        species_set = set()
        for row in data:
            species = row.get(species_column)
            if species:
                species_set.add(str(species))

        richness = len(species_set)

        interpretation = f"共记录 {richness} 个物种。"
        if richness < 5:
            quality = "warning"
            interpretation += " 物种数量较少，可能需要扩大监测范围。"
        elif richness > 20:
            quality = "normal"
            interpretation += " 物种丰富度良好。"
        else:
            quality = "normal"

        return MetricResult(
            metric_name="species_richness",
            metric_name_cn="物种丰富度",
            value=float(richness),
            unit="种",
            description="记录到的物种总数",
            interpretation=interpretation,
            formula="S = count(distinct species)",
            quality=quality,
        )

    def calculate_shannon_index(
        self,
        data: List[Dict[str, Any]],
        species_column: str = "species_name",
        count_column: str = "count",
        **kwargs
    ) -> MetricResult:
        """
        计算香农多样性指数（Shannon Index）

        H' = -Σ(pi * ln(pi))

        其中 pi 是第 i 个物种的相对多度

        Args:
            data: 数据列表
            species_column: 物种名称列
            count_column: 数量/多度列

        Returns:
            MetricResult
        """
        # 计算每个物种的总数
        species_totals: Dict[str, float] = {}
        total_count = 0

        for row in data:
            species = row.get(species_column)
            count = float(row.get(count_column, 1))
            if species:
                species_totals[str(species)] = species_totals.get(str(species), 0) + count
                total_count += count

        if total_count == 0 or len(species_totals) == 0:
            return MetricResult(
                metric_name="shannon_index",
                metric_name_cn="香农多样性指数",
                value=0.0,
                description="无法计算：数据为空",
                quality="warning",
            )

        # 计算香农指数
        h_prime = 0.0
        for count in species_totals.values():
            if count > 0:
                pi = count / total_count
                h_prime -= pi * math.log(pi)

        # 解读
        if h_prime < 1.0:
            quality = "warning"
            interpretation = f"香农指数为 {h_prime:.3f}，生物多样性较低。"
        elif h_prime < 2.0:
            quality = "normal"
            interpretation = f"香农指数为 {h_prime:.3f}，生物多样性中等。"
        elif h_prime < 3.0:
            quality = "normal"
            interpretation = f"香农指数为 {h_prime:.3f}，生物多样性良好。"
        else:
            quality = "normal"
            interpretation = f"香农指数为 {h_prime:.3f}，生物多样性优秀。"

        return MetricResult(
            metric_name="shannon_index",
            metric_name_cn="香农多样性指数",
            value=h_prime,
            description="衡量群落物种多样性，考虑物种丰富度和均匀度",
            interpretation=interpretation,
            formula="H' = -Σ(pi × ln(pi))",
            quality=quality,
        )

    def calculate_simpson_index(
        self,
        data: List[Dict[str, Any]],
        species_column: str = "species_name",
        count_column: str = "count",
        **kwargs
    ) -> MetricResult:
        """
        计算辛普森多样性指数（Simpson Index）

        D = 1 - Σ(pi²)

        表示随机选取两个个体属于不同物种的概率

        Args:
            data: 数据列表
            species_column: 物种名称列
            count_column: 数量/多度列

        Returns:
            MetricResult
        """
        species_totals: Dict[str, float] = {}
        total_count = 0

        for row in data:
            species = row.get(species_column)
            count = float(row.get(count_column, 1))
            if species:
                species_totals[str(species)] = species_totals.get(str(species), 0) + count
                total_count += count

        if total_count == 0 or len(species_totals) == 0:
            return MetricResult(
                metric_name="simpson_index",
                metric_name_cn="辛普森多样性指数",
                value=0.0,
                description="无法计算：数据为空",
                quality="warning",
            )

        # 计算辛普森指数
        sum_pi_squared = sum((count / total_count) ** 2 for count in species_totals.values())
        simpson_d = 1 - sum_pi_squared

        # 解读
        if simpson_d < 0.5:
            quality = "warning"
            interpretation = f"辛普森指数为 {simpson_d:.3f}，优势种明显。"
        elif simpson_d < 0.7:
            quality = "normal"
            interpretation = f"辛普森指数为 {simpson_d:.3f}，物种分布较均匀。"
        else:
            quality = "normal"
            interpretation = f"辛普森指数为 {simpson_d:.3f}，物种分布非常均匀。"

        return MetricResult(
            metric_name="simpson_index",
            metric_name_cn="辛普森多样性指数",
            value=simpson_d,
            description="随机选取两个个体属于不同物种的概率",
            interpretation=interpretation,
            formula="D = 1 - Σ(pi²)",
            quality=quality,
        )

    def calculate_pielou_evenness(
        self,
        data: List[Dict[str, Any]],
        species_column: str = "species_name",
        count_column: str = "count",
        **kwargs
    ) -> MetricResult:
        """
        计算皮洛均匀度指数（Pielou Evenness）

        J = H' / ln(S)

        其中 H'是香农指数，S 是物种总数

        Args:
            data: 数据列表
            species_column: 物种名称列
            count_column: 数量/多度列

        Returns:
            MetricResult
        """
        # 先计算香农指数
        shannon_result = self.calculate_shannon_index(data, species_column, count_column)

        # 计算物种数
        species_set = set()
        for row in data:
            species = row.get(species_column)
            if species:
                species_set.add(str(species))

        s = len(species_set)

        if s <= 1:
            return MetricResult(
                metric_name="pielou_evenness",
                metric_name_cn="皮洛均匀度指数",
                value=1.0,
                description="单一物种，均匀度为 1",
                quality="normal",
            )

        if shannon_result.quality == "warning":
            return MetricResult(
                metric_name="pielou_evenness",
                metric_name_cn="皮洛均匀度指数",
                value=0.0,
                description=f"无法计算：{shannon_result.description}",
                quality="warning",
            )

        h_prime = shannon_result.value
        j = h_prime / math.log(s)

        # 解读
        if j < 0.3:
            quality = "warning"
            interpretation = f"均匀度为 {j:.3f}，物种分布很不均匀。"
        elif j < 0.6:
            quality = "normal"
            interpretation = f"均匀度为 {j:.3f}，物种分布较不均匀。"
        elif j < 0.8:
            quality = "normal"
            interpretation = f"均匀度为 {j:.3f}，物种分布较均匀。"
        else:
            quality = "normal"
            interpretation = f"均匀度为 {j:.3f}，物种分布非常均匀。"

        return MetricResult(
            metric_name="pielou_evenness",
            metric_name_cn="皮洛均匀度指数",
            value=j,
            description="衡量物种间多度分布的均匀程度",
            interpretation=interpretation,
            formula="J = H' / ln(S)",
            quality=quality,
        )

    def calculate_growth_rate(
        self,
        data: List[Dict[str, Any]],
        value_column: str = "count",
        time_column: str = "date",
        **kwargs
    ) -> MetricResult:
        """
        计算增长率

        Args:
            data: 数据列表（按时间排序）
            value_column: 数值列
            time_column: 时间列

        Returns:
            MetricResult
        """
        if len(data) < 2:
            return MetricResult(
                metric_name="growth_rate",
                metric_name_cn="增长率",
                value=0.0,
                unit="%",
                description="数据不足，无法计算增长率",
                quality="warning",
            )

        sorted_data = sorted(data, key=lambda r: str(r.get(time_column, "")))
        values = [float(row.get(value_column, 0)) for row in sorted_data]

        first_value = values[0]
        last_value = values[-1]

        if first_value == 0:
            if last_value == 0:
                growth_rate = 0.0
            else:
                return MetricResult(
                    metric_name="growth_rate",
                    metric_name_cn="增长率",
                    value=0.0,
                    unit="%",
                    description="初期值为零，无法计算增长率",
                    quality="warning",
                )
        else:
            growth_rate = ((last_value - first_value) / first_value) * 100

        # 解读
        if growth_rate > 50:
            quality = "warning"
            interpretation = f"增长率为 {growth_rate:.1f}%，增长显著，需要关注原因。"
        elif growth_rate > 10:
            quality = "normal"
            interpretation = f"增长率为 {growth_rate:.1f}%，呈稳步增长趋势。"
        elif growth_rate > -10:
            quality = "normal"
            interpretation = f"增长率为 {growth_rate:.1f}%，基本保持稳定。"
        elif growth_rate > -30:
            quality = "warning"
            interpretation = f"增长率为 {growth_rate:.1f}%，呈下降趋势，需要关注。"
        else:
            quality = "critical"
            interpretation = f"增长率为 {growth_rate:.1f}%，下降明显，建议调查原因。"

        return MetricResult(
            metric_name="growth_rate",
            metric_name_cn="增长率",
            value=growth_rate,
            unit="%",
            description=f"从{first_value}变化到{last_value}的增长率",
            interpretation=interpretation,
            formula="增长率 = ((末期值 - 初期值) / 初期值) × 100%",
            quality=quality,
        )

    def calculate_yoy_growth(
        self,
        data: List[Dict[str, Any]],
        value_column: str = "count",
        year_column: str = "year",
        **kwargs
    ) -> MetricResult:
        """
        计算同比增长率（Year-over-Year）

        Args:
            data: 数据列表
            value_column: 数值列
            year_column: 年份列

        Returns:
            MetricResult
        """
        if len(data) < 2:
            return MetricResult(
                metric_name="yoy_growth",
                metric_name_cn="同比增长率",
                value=0.0,
                unit="%",
                description="数据不足，无法计算同比增长",
                quality="warning",
            )

        # 按年份聚合
        year_totals: Dict[int, float] = {}
        for row in data:
            year = row.get(year_column)
            value = float(row.get(value_column, 0))
            if year:
                year_totals[int(year)] = year_totals.get(int(year), 0) + value

        if len(year_totals) < 2:
            return MetricResult(
                metric_name="yoy_growth",
                metric_name_cn="同比增长率",
                value=0.0,
                unit="%",
                description="年份数据不足",
                quality="warning",
            )

        # 计算最新年份与上年的同比增长
        sorted_years = sorted(year_totals.keys())
        last_year = sorted_years[-1]
        prev_year = sorted_years[-2]

        last_value = year_totals[last_year]
        prev_value = year_totals[prev_year]

        if prev_value == 0:
            if last_value == 0:
                yoy_growth = 0.0
            else:
                return MetricResult(
                    metric_name="yoy_growth",
                    metric_name_cn="同比增长率",
                    value=0.0,
                    unit="%",
                    description=f"{prev_year}年数据为零，无法计算同比增长率",
                    quality="warning",
                )
        else:
            yoy_growth = ((last_value - prev_value) / prev_value) * 100

        # 解读
        if yoy_growth > 20:
            interpretation = f"{last_year}年较{prev_year}年增长 {yoy_growth:.1f}%，增长显著。"
        elif yoy_growth > 0:
            interpretation = f"{last_year}年较{prev_year}年增长 {yoy_growth:.1f}%。"
        elif yoy_growth > -20:
            interpretation = f"{last_year}年较{prev_year}年下降 {-yoy_growth:.1f}%。"
        else:
            interpretation = f"{last_year}年较{prev_year}年下降 {-yoy_growth:.1f}%，下降明显。"

        return MetricResult(
            metric_name="yoy_growth",
            metric_name_cn="同比增长率",
            value=yoy_growth,
            unit="%",
            description=f"{last_year}年较{prev_year}年的增长率",
            interpretation=interpretation,
            formula="同比增长 = ((本期值 - 同期值) / 同期值) × 100%",
            quality="normal" if abs(yoy_growth) < 20 else "warning",
        )

    def calculate_mom_growth(
        self,
        data: List[Dict[str, Any]],
        value_column: str = "count",
        month_column: str = "month",
        **kwargs
    ) -> MetricResult:
        """
        计算环比增长率（Month-over-Month）

        Args:
            data: 数据列表
            value_column: 数值列
            month_column: 月份列

        Returns:
            MetricResult
        """
        if len(data) < 2:
            return MetricResult(
                metric_name="mom_growth",
                metric_name_cn="环比增长率",
                value=0.0,
                unit="%",
                description="数据不足，无法计算环比增长",
                quality="warning",
            )

        sorted_data = sorted(data, key=lambda r: str(r.get(month_column, "")))
        last_value = float(sorted_data[-1].get(value_column, 0))
        prev_value = float(sorted_data[-2].get(value_column, 0))

        if prev_value == 0:
            if last_value == 0:
                mom_growth = 0.0
            else:
                return MetricResult(
                    metric_name="mom_growth",
                    metric_name_cn="环比增长率",
                    value=0.0,
                    unit="%",
                    description="上期值为零，无法计算环比增长率",
                    quality="warning",
                )
        else:
            mom_growth = ((last_value - prev_value) / prev_value) * 100

        return MetricResult(
            metric_name="mom_growth",
            metric_name_cn="环比增长率",
            value=mom_growth,
            unit="%",
            description="本月较上月的增长率",
            interpretation=f"本月较上月变化 {mom_growth:.1f}%",
            formula="环比增长 = ((本期值 - 上期值) / 上期值) × 100%",
            quality="normal" if abs(mom_growth) < 20 else "warning",
        )

    def calculate_protection_distribution(
        self,
        data: List[Dict[str, Any]],
        protection_column: str = "protection_level",
        **kwargs
    ) -> MetricResult:
        """
        计算保护级别分布

        Args:
            data: 数据列表
            protection_column: 保护级别列

        Returns:
            MetricResult
        """
        distribution: Dict[str, int] = {}
        total = 0

        for row in data:
            level = row.get(protection_column)
            if level:
                level_str = str(level)
                distribution[level_str] = distribution.get(level_str, 0) + 1
                total += 1

        if total == 0:
            return MetricResult(
                metric_name="protection_distribution",
                metric_name_cn="保护级别分布",
                value=0.0,
                description="无保护级别数据",
                quality="warning",
            )

        # 计算受威胁物种比例
        threatened_levels = ["濒危", "极危", "易危", "EN", "CR", "VU"]
        threatened_count = sum(
            count for level, count in distribution.items()
            if any(t in level for t in threatened_levels)
        )

        threatened_ratio = threatened_count / total if total > 0 else 0

        if threatened_ratio > 0.3:
            quality = "critical"
            interpretation = f"受威胁物种占比 {threatened_ratio*100:.1f}%，需要重点保护。"
        elif threatened_ratio > 0.1:
            quality = "warning"
            interpretation = f"受威胁物种占比 {threatened_ratio*100:.1f}%，需要关注。"
        else:
            quality = "normal"
            interpretation = f"受威胁物种占比 {threatened_ratio*100:.1f}%。"

        return MetricResult(
            metric_name="protection_distribution",
            metric_name_cn="保护级别分布",
            value=threatened_ratio,
            description=f"共{total}个物种，{len(distribution)}个保护级别",
            interpretation=interpretation,
            formula="受威胁物种比例 = 受威胁物种数 / 总物种数",
            quality=quality,
        )

    def get_metric(self, metric_name: str) -> Optional[callable]:
        """获取指定指标的计算方法。"""
        return self._metric_registry.get(metric_name)

    def calculate(
        self,
        metric_name: str,
        data: List[Dict[str, Any]],
        **kwargs
    ) -> Optional[MetricResult]:
        """
        计算指定指标

        Args:
            metric_name: 指标名称
            data: 数据列表
            **kwargs: 额外的列名配置

        Returns:
            MetricResult 或 None（如果指标不存在）
        """
        metric_func = self.get_metric(metric_name)
        if not metric_func:
            logger.warning(f"指标不存在：{metric_name}")
            return None

        try:
            return metric_func(data, **kwargs)
        except Exception as e:
            logger.error(f"计算指标 {metric_name} 失败：{e}")
            return MetricResult(
                metric_name=metric_name,
                metric_name_cn=metric_name,
                value=0.0,
                description=f"计算失败：{e}",
                quality="warning",
            )

    def calculate_all_applicable(
        self,
        data: List[Dict[str, Any]],
        columns: Optional[List[str]] = None,
        **kwargs
    ) -> List[MetricResult]:
        """
        自动计算所有适用的指标

        Args:
            data: 数据列表
            columns: 列名列表（用于判断适用哪些指标）
            **kwargs: 额外的列名配置

        Returns:
            MetricResult 列表
        """
        results = []

        # 基础指标总是尝试计算
        if data:
            species_col = self._detect_species_column(data, columns)
            if species_col:
                results.append(self.calculate_species_richness(data, species_column=species_col))

                count_col = self._detect_count_column(data, columns)
                if count_col:
                    results.append(self.calculate_shannon_index(data, species_column=species_col, count_column=count_col))
                    results.append(self.calculate_simpson_index(data, species_column=species_col, count_column=count_col))
                    results.append(self.calculate_pielou_evenness(data, species_column=species_col, count_column=count_col))

        # 时间序列指标
        time_col = self._detect_time_column(data, columns)
        if time_col and data:
            value_col = self._detect_count_column(data, columns)
            if value_col:
                results.append(self.calculate_growth_rate(data, value_column=value_col, time_column=time_col))

        # 保护级别指标
        protection_col = self._detect_protection_column(data, columns)
        if protection_col and data:
            results.append(self.calculate_protection_distribution(data, protection_column=protection_col))

        return results

    def _detect_species_column(
        self,
        data: List[Dict[str, Any]],
        columns: Optional[List[str]] = None
    ) -> Optional[str]:
        """检测物种名称列。"""
        candidates = ["species_name", "species", "name", "zh_name", "cn_name", "物种类别", "物种名称", "监测物种"]
        cols_to_check = columns or list(data[0].keys()) if data else []

        for col in cols_to_check:
            if col.lower() in candidates or "species" in col.lower() or "种" in col:
                return col
        return None

    def _detect_count_column(
        self,
        data: List[Dict[str, Any]],
        columns: Optional[List[str]] = None
    ) -> Optional[str]:
        """检测数量/多度列。"""
        candidates = ["count", "num", "amount", "quantity", "数量", "个体数", "多度"]
        cols_to_check = columns or list(data[0].keys()) if data else []

        for col in cols_to_check:
            if col.lower() in candidates or "count" in col.lower():
                return col
        return None

    def _detect_time_column(
        self,
        data: List[Dict[str, Any]],
        columns: Optional[List[str]] = None
    ) -> Optional[str]:
        """检测时间列。"""
        candidates = ["date", "time", "year", "month", "datetime", "日期", "时间", "年份", "月份"]
        cols_to_check = columns or list(data[0].keys()) if data else []

        for col in cols_to_check:
            if col.lower() in candidates or any(kw in col.lower() for kw in ["date", "time", "年", "月"]):
                return col
        return None

    def _detect_protection_column(
        self,
        data: List[Dict[str, Any]],
        columns: Optional[List[str]] = None
    ) -> Optional[str]:
        """检测保护级别列。"""
        candidates = ["protection_level", "protection", "level", "保护级别", "保护等级", "等级"]
        cols_to_check = columns or list(data[0].keys()) if data else []

        for col in cols_to_check:
            if col.lower() in candidates or "保护" in col or "level" in col.lower():
                return col
        return None


# 全局服务实例
_metrics_service: Optional[MetricsService] = None
_metrics_service_lock = threading.Lock()


def get_metrics_service() -> MetricsService:
    """获取全局指标服务实例。"""
    global _metrics_service
    if _metrics_service is None:
        with _metrics_service_lock:
            if _metrics_service is None:
                _metrics_service = MetricsService()
    return _metrics_service
