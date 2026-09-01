"""
Report Evaluation Test Cases

评测用例集：用于测试报告生成质量
"""

from typing import Any, Dict, List


# ============================================================
# 用例 1: 物种丰富度分析（简单）
# ============================================================

SPECIES_RICHNESS_DATA: List[Dict[str, Any]] = [
    {"species_name": "松鼠", "count": 45, "protection_level": "无危"},
    {"species_name": "野兔", "count": 32, "protection_level": "无危"},
    {"species_name": "狐狸", "count": 8, "protection_level": "近危"},
    {"species_name": "鹿", "count": 15, "protection_level": "无危"},
    {"species_name": "野猪", "count": 22, "protection_level": "无危"},
]

SPECIES_RICHNESS_EXPECTED = {
    "species_count": 5,
    "total_individuals": 122,
    "dominant_species": "松鼠",
    "threatened_ratio": 0.0,
}

SPECIES_RICHNESS_SAMPLE_REPORT = """
# 物种丰富度分析报告

## 执行摘要

本次监测共记录到**5 个物种**，总个体数量**122 只**。物种丰富度中等，优势种为松鼠。

## 物种组成

| 物种名称 | 数量 | 保护级别 |
|---------|------|---------|
| 松鼠 | 45 | 无危 |
| 野兔 | 32 | 无危 |
| 狐狸 | 8 | 近危 |
| 鹿 | 15 | 无危 |
| 野猪 | 22 | 无危 |

## 分析

### 物种丰富度

监测区域内共记录 5 个物种，物种丰富度一般。松鼠种群数量最多（45 只），占总数的 36.9%，为优势种。

### 保护状况

5 个物种中，4 个为无危（LC），1 个为近危（NT）。近危物种狐狸数量较少（8 只），需要关注其种群动态。

## 建议

1. **加强监测**：对近危物种狐狸进行重点监测
2. **栖息地保护**：保护现有植被，维持物种多样性
3. **社区参与**：开展科普教育，提高公众保护意识
"""


# ============================================================
# 用例 2: 趋势分析（中等）
# ============================================================

TREND_ANALYSIS_DATA: List[Dict[str, Any]] = [
    {"year": 2020, "species_count": 18, "total_individuals": 850},
    {"year": 2021, "species_count": 20, "total_individuals": 920},
    {"year": 2022, "species_count": 22, "total_individuals": 1050},
    {"year": 2023, "species_count": 25, "total_individuals": 1180},
]

TREND_ANALYSIS_EXPECTED = {
    "species_growth_rate": 38.9,  # (25-18)/18 * 100
    "individuals_growth_rate": 38.8,  # (1180-850)/850 * 100
    "trend_direction": "increasing",
    "avg_annual_growth": 11.6,
}

TREND_ANALYSIS_SAMPLE_REPORT = """
# 生物多样性趋势分析报告

## 总体趋势

2020-2023 年监测数据显示，研究区域内生物多样性呈现**稳步增长趋势**。

### 物种数量变化

- 2020 年：18 种
- 2021 年：20 种（+11.1%）
- 2022 年：22 种（+10.0%）
- 2023 年：25 种（+13.6%）

三年间物种数量从 18 种增长到 25 种，**累计增长 38.9%**，年均增长率约 11.6%。

### 种群数量变化

总个体数量从 850 只增长到 1180 只，**累计增长 38.8%**。

## 趋势解读

### 增长原因分析

1. **保护措施见效**：近年来实施的就地保护政策取得明显成效
2. **栖息地改善**：植被恢复工程为物种提供了更好的生存环境
3. **监测能力提升**：监测技术改进可能也是记录物种增加的因素之一

### 季节性模式

数据显示种群数量在春夏季节达到峰值，秋冬季节略有下降，符合自然规律。

## 预测与建议

### 趋势预测

基于当前增长趋势，预计 2024 年物种数量将达到 28-30 种。

### 保护建议

1. **持续监测**：保持现有监测频率，建立长期数据库
2. **栖息地管理**：继续推进栖息地修复和保护工作
3. **容量评估**：开展栖息地承载力评估，防止过度拥挤
4. **疾病防控**：种群密度增加可能带来疾病传播风险，建议加强监测
"""


# ============================================================
# 用例 3: 多样性指数分析（困难）
# ============================================================

DIVERSITY_INDEX_DATA: List[Dict[str, Any]] = [
    {"species_name": "物种 A", "count": 35},
    {"species_name": "物种 B", "count": 28},
    {"species_name": "物种 C", "count": 22},
    {"species_name": "物种 D", "count": 18},
    {"species_name": "物种 E", "count": 15},
    {"species_name": "物种 F", "count": 12},
    {"species_name": "物种 G", "count": 10},
    {"species_name": "物种 H", "count": 8},
    {"species_name": "物种 I", "count": 6},
    {"species_name": "物种 J", "count": 4},
]

DIVERSITY_INDEX_EXPECTED = {
    "species_richness": 10,
    "shannon_index": 2.17,  # 近似值
    "simpson_index": 0.82,  # 近似值
    "pielou_evenness": 0.94,  # 近似值
    "total_individuals": 158,
}

DIVERSITY_INDEX_SAMPLE_REPORT = """
# 生物多样性指数分析报告

## 执行摘要

本次监测采用 DPSIR 框架进行分析，评估研究区域内的生物多样性状况。

## 多样性指数

### 物种丰富度（Species Richness）

共记录**10 个物种**，总个体数**158 只**。

### 香农多样性指数（Shannon Index）

**H' = 2.17**

根据解读标准：
- H' > 3.0：优秀
- 2.0 < H' ≤ 3.0：良好 ←
- 1.0 < H' ≤ 2.0：中等
- H' ≤ 1.0：较低

该区域香农指数为 2.17，表明**生物多样性良好**。

### 辛普森多样性指数（Simpson Index）

**D = 0.82**

辛普森指数为 0.82，表示随机选取两个个体属于不同物种的概率为 82%，说明**物种分布较为均匀**。

### 皮洛均匀度指数（Pielou Evenness）

**J = 0.94**

均匀度接近 1，说明各物种间多度分布非常均匀，无明显优势种。

## 物种组成分析

| 物种 | 数量 | 相对多度 (%) |
|-----|------|-------------|
| 物种 A | 35 | 22.2% |
| 物种 B | 28 | 17.7% |
| 物种 C | 22 | 13.9% |
| 物种 D | 18 | 11.4% |
| 物种 E | 15 | 9.5% |
| 其他 | 40 | 25.3% |

## 保护建议

1. **维持现状**：当前生物多样性状况良好，建议维持现有保护措施
2. **长期监测**：建立长期监测机制，及时发现变化趋势
3. **栖息地保护**：保护现有生境类型，维持生态平衡
4. **科学研究**：开展物种生态学特性研究，为保护提供科学依据
"""


# ============================================================
# 用例 4: 保护优先级评估（困难）
# ============================================================

CONSERVATION_PRIORITY_DATA: List[Dict[str, Any]] = [
    {"species_name": "华南虎", "count": 2, "protection_level": "极危", "endemism": True},
    {"species_name": "金丝猴", "count": 15, "protection_level": "濒危", "endemism": True},
    {"species_name": "小熊猫", "count": 28, "protection_level": "易危", "endemism": False},
    {"species_name": "黑熊", "count": 45, "protection_level": "易危", "endemism": False},
    {"species_name": "麂子", "count": 67, "protection_level": "近危", "endemism": False},
    {"species_name": "野猪", "count": 120, "protection_level": "无危", "endemism": False},
    {"species_name": "松鼠", "count": 200, "protection_level": "无危", "endemism": False},
]

CONSERVATION_PRIORITY_EXPECTED = {
    "total_species": 7,
    "threatened_count": 4,  # 极危 + 濒危 + 易危
    "threatened_ratio": 0.57,
    "endemic_count": 2,
    "priority_species": ["华南虎", "金丝猴"],  # 极危和濒危
}

CONSERVATION_PRIORITY_SAMPLE_REPORT = """
# 保护优先级评估报告

## 评估概述

本次评估基于物种丰富度、特有种比例、受威胁程度和保护空缺等指标，对研究区域内的物种进行保护优先级排序。

## 物种组成

共记录**7 个物种**，总个体数**477 只**。

### 保护级别分布

| 保护级别 | 物种数 | 占比 |
|---------|-------|------|
| 极危 (CR) | 1 | 14.3% |
| 濒危 (EN) | 1 | 14.3% |
| 易危 (VU) | 2 | 28.6% |
| 近危 (NT) | 1 | 14.3% |
| 无危 (LC) | 2 | 28.6% |

**受威胁物种（极危、濒危、易危）共 4 种，占比 57.1%**，需要重点保护。

### 特有种情况

记录特有种 2 种：华南虎、金丝猴。

## 优先级排序

### 第一优先级：紧急保护

1. **华南虎**（极危，特有种）
   - 种群数量：仅 2 只
   - 保护现状：极度濒危，野外灭绝风险极高
   - 建议：立即采取紧急保护措施

2. **金丝猴**（濒危，特有种）
   - 种群数量：15 只
   - 保护现状：濒危，种群脆弱
   - 建议：加强栖息地保护，开展人工繁育研究

### 第二优先级：重点保护

3. **小熊猫**（易危）
4. **黑熊**（易危）

### 第三优先级：常规监测

5. **麂子**（近危）
6. **野猪**（无危）
7. **松鼠**（无危）

## 保护行动计划

### 紧急措施（0-6 个月）

1. **建立华南虎保护区**：划定核心保护区域，实施 24 小时巡护
2. **种群调查**：开展详细的华南虎、金丝猴种群调查
3. **栖息地评估**：评估关键物种栖息地质量和连通性

### 短期计划（6 个月 -2 年）

1. **栖息地修复**：修复退化的栖息地，建立生态廊道
2. **社区共管**：与周边社区合作，减少人兽冲突
3. **监测体系**：建立完善的物种监测网络

### 长期规划（2-5 年）

1. **生态恢复**：推进大范围生态系统恢复工程
2. **科学研究**：开展物种生态学和遗传学研究
3. **公众教育**：提高公众保护意识，培养保护人才

## 资源分配建议

| 优先级 | 物种 | 建议资金比例 |
|-------|------|-------------|
| 第一优先级 | 华南虎、金丝猴 | 50% |
| 第二优先级 | 小熊猫、黑熊 | 30% |
| 第三优先级 | 其他物种 | 20% |
"""


# ============================================================
# 用例 5: 低质量报告示例（用于测试评估器识别能力）
# ============================================================

POOR_QUALITY_SAMPLE_REPORT = """
# 报告

## 数据

有一些动物。

## 分析

动物数量还可以。

## 建议

保护动物。
"""


# ============================================================
# 用例导出
# ============================================================

EVALUATION_CASES = {
    "species_richness_basic": {
        "name": "物种丰富度分析（简单）",
        "difficulty": "easy",
        "data": SPECIES_RICHNESS_DATA,
        "expected": SPECIES_RICHNESS_EXPECTED,
        "sample_report": SPECIES_RICHNESS_SAMPLE_REPORT,
    },
    "trend_analysis_medium": {
        "name": "趋势分析（中等）",
        "difficulty": "medium",
        "data": TREND_ANALYSIS_DATA,
        "expected": TREND_ANALYSIS_EXPECTED,
        "sample_report": TREND_ANALYSIS_SAMPLE_REPORT,
    },
    "diversity_index_hard": {
        "name": "多样性指数分析（困难）",
        "difficulty": "hard",
        "data": DIVERSITY_INDEX_DATA,
        "expected": DIVERSITY_INDEX_EXPECTED,
        "sample_report": DIVERSITY_INDEX_SAMPLE_REPORT,
    },
    "conservation_priority_hard": {
        "name": "保护优先级评估（困难）",
        "difficulty": "hard",
        "data": CONSERVATION_PRIORITY_DATA,
        "expected": CONSERVATION_PRIORITY_EXPECTED,
        "sample_report": CONSERVATION_PRIORITY_SAMPLE_REPORT,
    },
    "poor_quality_example": {
        "name": "低质量报告示例",
        "difficulty": "test",
        "data": [],
        "expected": {},
        "sample_report": POOR_QUALITY_SAMPLE_REPORT,
    },
}


def get_case(case_id: str) -> dict:
    """获取指定评测用例。"""
    return EVALUATION_CASES.get(case_id)


def get_all_cases() -> dict:
    """获取所有评测用例。"""
    return EVALUATION_CASES.copy()


def get_cases_by_difficulty(difficulty: str) -> dict:
    """按难度筛选评测用例。"""
    return {
        k: v for k, v in EVALUATION_CASES.items()
        if v.get("difficulty") == difficulty
    }
