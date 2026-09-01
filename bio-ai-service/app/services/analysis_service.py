"""
分析服务

执行数据分析和生成报告
"""

import html as html_module
import json
import uuid
import base64
import io
from datetime import datetime
from typing import Optional, List, Dict, Any

from app.core.logging import get_logger

# Chart generation
try:
    import matplotlib
    matplotlib.use('Agg')  # Non-interactive backend
    import matplotlib.pyplot as plt
    import numpy as np

    # Configure Chinese fonts for matplotlib
    plt.rcParams['font.sans-serif'] = ['Noto Sans CJK SC', 'WenQuanYi Zen Hei', 'WenQuanYi Micro Hei', 'SimHei', 'DejaVu Sans']
    plt.rcParams['axes.unicode_minus'] = False  # Fix minus sign display
    plt.rcParams['font.family'] = 'sans-serif'

    MATPLOTLIB_AVAILABLE = True
except ImportError:
    MATPLOTLIB_AVAILABLE = False
from app.core.tenant import TenantContext
from app.core.exceptions import BizException
from app.core.response import ErrorCode
from app.models.analysis import (
    AnalysisType, AnalysisRequest, AnalysisResult, ChartData,
    ReportInfo, ReportDetail, ReportFormat, ReportStatus,
    QuickAnalysisRequest
)
from app.rag.llm import get_llm_manager
from app.repositories.report_repo import ReportRepository
from .data_service import get_data_service


logger = get_logger(__name__)


# In-memory cache (kept as fallback; primary storage is now DB)
_reports: Dict[str, Dict[str, Any]] = {}
_report_repo = ReportRepository()


# 分析提示词模板
ANALYSIS_PROMPTS = {
    AnalysisType.SPECIES_DISTRIBUTION: """
请分析以下物种分布数据，提供专业的生态学见解：

## 物种数据
{data}

请从以下方面进行分析：
1. 物种分布特点和规律
2. 区域生物多样性评估
3. 主要威胁因素
4. 保护建议

请用专业但易懂的语言回答。
""",

    AnalysisType.BIODIVERSITY_INDEX: """
请分析以下生物多样性指标数据：

## 多样性指标
- 物种丰富度: {species_richness}
- 香农指数: {shannon_index}
- 辛普森指数: {simpson_index}
- 均匀度: {evenness}
- 总个体数: {total_individuals}

## 物种组成
{species_composition}

请解释：
1. 各指标的含义和当前数值的意义
2. 该区域生物多样性水平评估
3. 与其他典型区域的对比
4. 改善建议
""",

    AnalysisType.CONSERVATION_STATUS: """
请分析以下保护状况数据：

## 物种保护状况
{data}

请分析：
1. 各保护等级物种的分布情况
2. 最需要关注的物种
3. 保护工作的重点和优先级
4. 具体保护措施建议
""",

    AnalysisType.HABITAT_ASSESSMENT: """
请分析以下栖息地评估数据：

## 栖息地与物种数据
{data}

请分析：
1. 主要栖息地类型及其分布
2. 栖息地质量评估（优、良、差）
3. 栖息地变化趋势与威胁
4. 关键栖息地保护优先级
5. 栖息地恢复与改善建议
""",

    AnalysisType.THREAT_ANALYSIS: """
请分析以下物种威胁因素数据：

## 物种与威胁数据
{data}

请分析：
1. 主要威胁类型（栖息地丧失、过度捕猎、入侵物种、气候变化等）
2. 各威胁因素的影响程度排序
3. 受威胁最严重的物种及其现状
4. 短期与长期威胁趋势
5. 针对性应对策略与保护措施
""",

    AnalysisType.TREND_ANALYSIS: """
请分析以下生物多样性趋势数据：

## 时间序列数据
{data}

请分析：
1. 物种数量与多样性的总体变化趋势
2. 关键时间节点与异常波动
3. 季节性规律或周期性特征
4. 趋势驱动因素分析
5. 未来趋势预测与保护建议
""",

    AnalysisType.CUSTOM: """
{custom_prompt}

## 相关数据
{data}
"""
}


# Phase 1: Predefined biodiversity concepts
PREDEFINED_CONCEPTS = {
    "shannon_diversity": {
        "name": "Shannon多样性指数",
        "description": "衡量物种多样性，考虑物种丰富度和均匀度，值越高表示多样性越好",
        "prompt_template": "计算Shannon多样性指数: H' = -Σ(pi × ln(pi))，其中pi为第i个物种的个体比例",
    },
    "endemic_richness": {
        "name": "特有种丰富度",
        "description": "统计某一区域内特有种的数量和分布，特有种是仅在该区域发现的物种",
        "prompt_template": "识别并统计该区域内的特有种（endemic species），分析其分布特征",
    },
    "habitat_fragmentation": {
        "name": "栖息地破碎化指数",
        "description": "评估栖息地破碎化程度及其对物种的影响",
        "prompt_template": "分析栖息地破碎化程度，计算斑块数量和平均斑块面积，评估连通性",
    },
    "conservation_priority": {
        "name": "保护优先级评估",
        "description": "基于物种濒危程度和生态重要性评估保护优先级",
        "prompt_template": "综合IUCN红色名录等级、种群趋势和生态功能，评估物种保护优先级",
    },
    "population_trend": {
        "name": "种群趋势分析",
        "description": "分析物种种群数量随时间的变化趋势",
        "prompt_template": "分析种群数量的时间序列变化，识别增长、下降或稳定趋势及其驱动因素",
    },
}


class AnalysisService:
    """分析服务"""

    def __init__(self):
        self.data_service = get_data_service()
        self.llm_manager = get_llm_manager()

    async def quick_analysis(
        self,
        request: QuickAnalysisRequest,
        tenant_id: int = None,
        user_id: int = None
    ) -> str:
        """
        快速分析

        直接调用LLM回答分析问题
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()

        # 获取数据上下文
        if request.data_context:
            context = f"\n## 数据上下文\n{request.data_context}"
        else:
            # 默认获取一些基础数据
            species = await self.data_service.get_species_list(tenant_id=tenant_id)
            species_info = "\n".join([
                f"- {s.name} ({s.scientific_name}): {s.conservation_status}, 数量约{s.count}"
                for s in species[:5]
            ])
            context = f"\n## 参考数据\n{species_info}"

        # Phase 1: Inject custom context
        custom_section = ""
        if request.custom_context:
            custom_section = f"\n## 用户特别关注点\n{request.custom_context}\n请重点考虑以上方面。\n"

        # Phase 1: Output style instructions
        style_instruction = ""
        if request.output_style == "summary":
            style_instruction = "\n请提供简洁的总结，控制在3-5个要点。"
        elif request.output_style == "technical":
            style_instruction = "\n请提供详细的技术分析，包括统计方法和数据来源。"
        else:  # detailed
            style_instruction = "\n请提供专业、全面的分析。"

        # Phase 1: Apply custom concepts
        concepts_section = ""
        if request.custom_concepts:
            concept_descriptions = []
            for cid in request.custom_concepts:
                if cid in PREDEFINED_CONCEPTS:
                    concept = PREDEFINED_CONCEPTS[cid]
                    concept_descriptions.append(f"- {concept['name']}: {concept['description']} (计算方法: {concept['prompt_template']})")
            if concept_descriptions:
                concepts_section = f"\n## 应用的分析概念\n" + "\n".join(concept_descriptions) + "\n"

        # Phase 8: Wiki context enrichment for analysis
        wiki_section = ""
        try:
            if settings.wiki_enabled and settings.wiki_enrich_analysis:
                from app.wiki.hybrid import get_wiki_context_provider
                wiki_ctx = get_wiki_context_provider().get_wiki_context(
                    request.question, tenant_id, max_pages=3, max_chars=1500,
                    feature="analysis", user_id=user_id,
                )
                if wiki_ctx:
                    wiki_section = wiki_ctx
        except Exception as _we:
            logger.warning(f"Wiki analysis enrichment failed (non-critical): {_we}")

        # 构建提示词
        prompt = f"""你是生物多样性领域的专家。请基于以下数据回答问题。

{context}
{wiki_section}
{custom_section}{concepts_section}
## 问题
{request.question}
{style_instruction}
"""

        messages = [
            {"role": "system", "content": "你是生物多样性领域的AI专家助手。"},
            {"role": "user", "content": prompt}
        ]

        response = await self.llm_manager.generate_with_fallback(messages)
        return response.content

    async def suggest_analyses(
        self,
        data_sample: Dict[str, Any],
        columns: List[str]
    ) -> List[Dict[str, Any]]:
        """
        根据数据特征智能推荐分析类型

        Phase 1: Smart recommendations based on data characteristics
        """
        suggestions = []

        # Normalize column names for matching
        column_names = [c.lower() for c in columns]
        column_set = set(column_names)

        # Check for geographic data (species distribution analysis)
        geo_keywords = {'lat', 'latitude', 'lng', 'longitude', 'lon', 'x', 'y', 'coord', 'coordinates', 'geo', 'location'}
        if any(kw in col for col in column_names for kw in geo_keywords):
            suggestions.append({
                'type': 'species_distribution',
                'name': '物种分布分析',
                'reason': '检测到地理坐标数据，可进行物种分布分析',
                'confidence': 0.92,
                'description': '分析物种在地理空间上的分布模式和聚集特征'
            })

        # Check for temporal data (trend analysis)
        time_keywords = {'date', 'time', 'year', 'month', 'day', 'timestamp', 'period', 'season'}
        if any(kw in col for col in column_names for kw in time_keywords):
            suggestions.append({
                'type': 'trend_analysis',
                'name': '趋势分析',
                'reason': '检测到时间数据，可进行趋势分析',
                'confidence': 0.88,
                'description': '分析物种数量、多样性等指标随时间的变化趋势'
            })

        # Check for species-related data (biodiversity analysis)
        species_keywords = {'species', 'name', 'scientific_name', 'taxon', '物种', '名称'}
        if any(kw in col for col in column_names for kw in species_keywords):
            suggestions.append({
                'type': 'biodiversity_index',
                'name': '生物多样性指数分析',
                'reason': '检测到物种数据，可进行多样性分析',
                'confidence': 0.90,
                'description': '计算香农指数、辛普森指数等生物多样性指标'
            })

            # Also suggest conservation status if status-related columns exist
            status_keywords = {'status', 'conservation', 'iucn', '保护', '等级'}
            if any(kw in col for col in column_names for kw in status_keywords):
                suggestions.append({
                    'type': 'conservation_status',
                    'name': '保护状况分析',
                    'reason': '检测到保护等级数据，可进行保护状况分析',
                    'confidence': 0.85,
                    'description': '分析不同保护等级物种的分布和保护优先级'
                })

        # Check for habitat/area data
        habitat_keywords = {'habitat', 'area', 'region', 'zone', 'habitat_type', '栖息地', '区域'}
        if any(kw in col for col in column_names for kw in habitat_keywords):
            suggestions.append({
                'type': 'habitat_assessment',
                'name': '栖息地评估',
                'reason': '检测到栖息地类型数据，可进行栖息地评估',
                'confidence': 0.87,
                'description': '评估栖息地质量、类型分布及对物种的影响'
            })

        # Check for threat-related data
        threat_keywords = {'threat', 'risk', 'threat_level', 'pressure', '威胁', '风险'}
        if any(kw in col for col in column_names for kw in threat_keywords):
            suggestions.append({
                'type': 'threat_analysis',
                'name': '威胁因素分析',
                'reason': '检测到威胁数据，可进行威胁因素分析',
                'confidence': 0.84,
                'description': '识别和评估影响物种生存的主要威胁因素'
            })

        # Check for count/abundance data
        count_keywords = {'count', 'abundance', 'population', 'number', 'quantity', '数量', '种群'}
        if any(kw in col for col in column_names for kw in count_keywords):
            # If we have time data, suggest trend analysis
            if any(s['type'] == 'trend_analysis' for s in suggestions):
                for s in suggestions:
                    if s['type'] == 'trend_analysis':
                        s['reason'] += '，结合数量数据可进行种群趋势预测'
                        s['confidence'] = min(0.95, s['confidence'] + 0.05)

        # Sort by confidence
        suggestions.sort(key=lambda x: x['confidence'], reverse=True)

        logger.info(f"Generated {len(suggestions)} analysis suggestions from {len(columns)} columns")
        return suggestions

    async def create_analysis(
        self,
        request: AnalysisRequest,
        tenant_id: int = None,
        user_id: int = None
    ) -> ReportInfo:
        """
        创建分析报告
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()

        report_id = str(uuid.uuid4())
        now = datetime.now()

        title = request.title or self._generate_title(request.analysis_type)

        report_data = {
            "id": report_id,
            "title": title,
            "analysis_type": request.analysis_type,
            "status": ReportStatus.PENDING,
            "output_format": request.output_format,
            "request": request.model_dump(),
            "tenant_id": tenant_id,
            "user_id": user_id,
            "result": None,
            "html_content": None,
            "file_path": None,
            "error_message": None,
            "created_at": now,
            "completed_at": None
        }

        _reports[report_id] = report_data

        # Persist to DB (Phase 1.8)
        try:
            _report_repo.create(
                report_id=report_id,
                tenant_id=tenant_id,
                user_id=user_id,
                title=title,
                analysis_type=request.analysis_type.value if hasattr(request.analysis_type, 'value') else str(request.analysis_type),
                status="pending",
                output_format=request.output_format.value if hasattr(request.output_format, 'value') else str(request.output_format) if request.output_format else None,
                request_data=request.model_dump(),
            )
        except Exception as e:
            logger.warning(f"Failed to persist report {report_id} to DB: {e}")

        logger.info(f"Created analysis report: {report_id}")

        return ReportInfo(**report_data)

    async def execute_analysis(
        self,
        report_id: str,
        tenant_id: int = None
    ) -> ReportDetail:
        """
        执行分析
        """
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()

        report_data = _reports.get(report_id)
        if not report_data or report_data["tenant_id"] != tenant_id:
            raise BizException(ErrorCode.AI_ANALYSIS_ERROR, "报告不存在")

        report_data["status"] = ReportStatus.GENERATING

        try:
            request = AnalysisRequest(**report_data["request"])

            # 1. 获取数据
            species_data = await self.data_service.get_species_list(
                species_ids=request.species_ids,
                tenant_id=tenant_id
            )

            survey_data = await self.data_service.get_survey_data(
                area_ids=request.area_ids,
                date_from=request.date_from,
                date_to=request.date_to,
                tenant_id=tenant_id
            )

            # 2. 计算指标
            species_counts = {s.name: s.count for s in species_data if s.count > 0}
            metrics = self.data_service.calculate_biodiversity_metrics(species_counts)

            # 3. 执行分析
            result = await self._run_analysis(
                analysis_type=request.analysis_type,
                species_data=species_data,
                survey_data=survey_data,
                metrics=metrics,
                custom_prompt=request.custom_prompt,
                include_charts=request.include_charts,
                include_ai_insights=request.include_ai_insights
            )

            # 4. 生成HTML
            html_content = self._generate_html(
                title=report_data["title"],
                result=result,
                metrics=metrics
            )

            # 5. 更新报告
            report_data["result"] = result.model_dump()
            report_data["html_content"] = html_content
            report_data["status"] = ReportStatus.COMPLETED
            report_data["completed_at"] = datetime.now()

            # Persist completed state to DB (Phase 1.8)
            try:
                _report_repo.update(report_id, tenant_id, {
                    "status": "completed",
                    "result": result.model_dump(),
                    "html_content": html_content,
                    "completed_at": datetime.now(),
                })
            except Exception as db_err:
                logger.warning(f"Failed to persist report completion to DB: {db_err}")

            logger.info(f"Completed analysis report: {report_id}")

            # Phase 6: Wiki auto-promotion hook
            self._try_wiki_promotion(report_id, result, tenant_id, report_data.get("user_id"))

        except Exception as e:
            report_data["status"] = ReportStatus.FAILED
            report_data["error_message"] = str(e)
            # Persist failed state to DB (Phase 1.8)
            try:
                _report_repo.update(report_id, tenant_id, {
                    "status": "failed",
                    "error_message": str(e),
                })
            except Exception as db_err:
                logger.warning(f"Failed to persist report failure to DB: {db_err}")
            logger.error(f"Failed to execute analysis {report_id}: {e}")
            raise BizException(ErrorCode.AI_ANALYSIS_ERROR, str(e))

        return self._to_report_detail(report_data)

    async def _run_analysis(
        self,
        analysis_type: AnalysisType,
        species_data: list,
        survey_data: list,
        metrics,
        custom_prompt: Optional[str],
        include_charts: bool,
        include_ai_insights: bool
    ) -> AnalysisResult:
        """执行具体分析"""

        # 准备数据摘要
        data_summary = self._prepare_data_summary(species_data, survey_data)

        # 获取AI分析
        insights = []
        recommendations = []

        if include_ai_insights:
            ai_analysis = await self._get_ai_analysis(
                analysis_type, data_summary, metrics, custom_prompt
            )
            insights, recommendations = self._parse_ai_response(ai_analysis)

        # 生成图表数据
        charts = []
        if include_charts:
            charts = self._generate_charts(species_data, survey_data, metrics)

        # 生成摘要
        summary = self._generate_summary(species_data, survey_data, metrics)

        return AnalysisResult(
            summary=summary,
            insights=insights,
            recommendations=recommendations,
            charts=charts,
            raw_data={
                "species_count": len(species_data),
                "survey_count": len(survey_data),
                "metrics": metrics.model_dump()
            }
        )

    async def _get_ai_analysis(
        self,
        analysis_type: AnalysisType,
        data_summary: str,
        metrics,
        custom_prompt: Optional[str]
    ) -> str:
        """获取AI分析"""

        prompt_template = ANALYSIS_PROMPTS.get(analysis_type, ANALYSIS_PROMPTS[AnalysisType.CUSTOM])

        if analysis_type == AnalysisType.BIODIVERSITY_INDEX:
            prompt = prompt_template.format(
                species_richness=metrics.species_richness,
                shannon_index=metrics.shannon_index,
                simpson_index=metrics.simpson_index,
                evenness=metrics.evenness,
                total_individuals=metrics.total_individuals,
                species_composition=data_summary
            )
        elif analysis_type == AnalysisType.CUSTOM:
            prompt = prompt_template.format(
                custom_prompt=custom_prompt or "请分析以下数据",
                data=data_summary
            )
        else:
            prompt = prompt_template.format(data=data_summary)

        messages = [
            {"role": "system", "content": "你是生物多样性领域的专业分析师。"},
            {"role": "user", "content": prompt}
        ]

        response = await self.llm_manager.generate_with_fallback(
            messages,
            temperature=0.3,
            max_tokens=2048
        )

        return response.content

    def _prepare_data_summary(self, species_data: list, survey_data: list) -> str:
        """准备数据摘要"""
        lines = []

        if species_data:
            lines.append("### 物种数据")
            for s in species_data[:10]:
                lines.append(f"- {s.name} ({s.scientific_name})")
                lines.append(f"  - 类别: {s.category}")
                lines.append(f"  - 保护状态: {s.conservation_status}")
                lines.append(f"  - 估计数量: {s.count}")
                if s.distribution:
                    lines.append(f"  - 分布: {', '.join(s.distribution)}")

        if survey_data:
            lines.append("\n### 调查数据")
            for s in survey_data[:5]:
                lines.append(f"- {s.area_name}")
                lines.append(f"  - 调查日期: {s.survey_date.strftime('%Y-%m-%d')}")
                lines.append(f"  - 物种数: {s.species_count}")
                lines.append(f"  - 个体数: {s.individual_count}")

        return "\n".join(lines)

    def _parse_ai_response(self, response: str) -> tuple[List[str], List[str]]:
        """解析AI响应提取见解和建议"""
        insights = []
        recommendations = []

        lines = response.split("\n")
        current_section = None

        for line in lines:
            line = line.strip()
            if not line:
                continue

            lower = line.lower()
            if "发现" in lower or "insight" in lower or "分析" in lower:
                current_section = "insights"
            elif "建议" in lower or "recommend" in lower or "措施" in lower:
                current_section = "recommendations"
            elif line.startswith(("-", "•", "*", "1", "2", "3", "4", "5")):
                clean_line = line.lstrip("-•*0123456789. ")
                if clean_line:
                    if current_section == "recommendations":
                        recommendations.append(clean_line)
                    else:
                        insights.append(clean_line)

        # 如果解析失败，将整个响应作为一个见解
        if not insights:
            insights = [response[:500] + "..." if len(response) > 500 else response]

        return insights, recommendations

    def _generate_charts(self, species_data: list, survey_data: list, metrics) -> List[ChartData]:
        """生成图表数据"""
        charts = []

        # 物种保护状态分布图
        if species_data:
            status_counts = {}
            for s in species_data:
                status = s.conservation_status or "未知"
                status_counts[status] = status_counts.get(status, 0) + 1

            charts.append(ChartData(
                chart_type="pie",
                title="物种保护状态分布",
                data={
                    "labels": list(status_counts.keys()),
                    "values": list(status_counts.values())
                }
            ))

        # 调查区域物种数对比图
        if survey_data:
            charts.append(ChartData(
                chart_type="bar",
                title="各保护区物种数量",
                data={
                    "labels": [s.area_name for s in survey_data],
                    "values": [s.species_count for s in survey_data]
                }
            ))

        return charts

    def _generate_summary(self, species_data: list, survey_data: list, metrics) -> str:
        """生成摘要"""
        summary_parts = []

        if species_data:
            summary_parts.append(f"本次分析涵盖 {len(species_data)} 个物种")

        if survey_data:
            total_species = sum(s.species_count for s in survey_data)
            total_individuals = sum(s.individual_count for s in survey_data)
            summary_parts.append(
                f"涉及 {len(survey_data)} 个调查区域，"
                f"共记录 {total_species} 种生物，{total_individuals} 个个体"
            )

        if metrics.species_richness > 0:
            summary_parts.append(
                f"生物多样性指标：香农指数 {metrics.shannon_index}，"
                f"辛普森指数 {metrics.simpson_index}"
            )

        return "。".join(summary_parts) + "。" if summary_parts else "暂无数据摘要。"

    def _generate_html(self, title: str, result: AnalysisResult, metrics) -> str:
        """生成HTML报告"""
        charts_html = ""
        for chart in result.charts:
            charts_html += f"""
            <div class="chart-container">
                <h3>{chart.title}</h3>
                <div class="chart-data">
                    <pre>{chart.data}</pre>
                </div>
            </div>
            """

        insights_html = "".join(f"<li>{i}</li>" for i in result.insights)
        recommendations_html = "".join(f"<li>{r}</li>" for r in result.recommendations)

        return f"""
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>{title}</title>
    <style>
        body {{ font-family: 'Microsoft YaHei', sans-serif; margin: 40px; line-height: 1.6; }}
        h1 {{ color: #2c3e50; border-bottom: 2px solid #3498db; padding-bottom: 10px; }}
        h2 {{ color: #34495e; margin-top: 30px; }}
        .summary {{ background: #f8f9fa; padding: 20px; border-radius: 8px; margin: 20px 0; }}
        .metrics {{ display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 20px; }}
        .metric-card {{ background: #fff; border: 1px solid #e0e0e0; border-radius: 8px; padding: 20px; text-align: center; }}
        .metric-value {{ font-size: 2em; color: #3498db; font-weight: bold; }}
        .metric-label {{ color: #7f8c8d; }}
        ul {{ padding-left: 20px; }}
        li {{ margin: 10px 0; }}
        .chart-container {{ background: #f8f9fa; padding: 20px; margin: 20px 0; border-radius: 8px; }}
        .footer {{ margin-top: 40px; padding-top: 20px; border-top: 1px solid #e0e0e0; color: #7f8c8d; font-size: 0.9em; }}
    </style>
</head>
<body>
    <h1>{title}</h1>

    <div class="summary">
        <h2>摘要</h2>
        <p>{result.summary}</p>
    </div>

    <h2>生物多样性指标</h2>
    <div class="metrics">
        <div class="metric-card">
            <div class="metric-value">{metrics.species_richness}</div>
            <div class="metric-label">物种丰富度</div>
        </div>
        <div class="metric-card">
            <div class="metric-value">{metrics.shannon_index}</div>
            <div class="metric-label">香农指数</div>
        </div>
        <div class="metric-card">
            <div class="metric-value">{metrics.simpson_index}</div>
            <div class="metric-label">辛普森指数</div>
        </div>
        <div class="metric-card">
            <div class="metric-value">{metrics.evenness}</div>
            <div class="metric-label">均匀度</div>
        </div>
    </div>

    <h2>关键发现</h2>
    <ul>{insights_html}</ul>

    <h2>保护建议</h2>
    <ul>{recommendations_html}</ul>

    {charts_html}

    <div class="footer">
        <p>生成时间: {datetime.now().strftime('%Y-%m-%d %H:%M:%S')}</p>
        <p>本报告由 Bio AI Service 自动生成</p>
    </div>
</body>
</html>
"""

    def _generate_title(self, analysis_type: AnalysisType) -> str:
        """生成报告标题"""
        titles = {
            AnalysisType.SPECIES_DISTRIBUTION: "物种分布分析报告",
            AnalysisType.BIODIVERSITY_INDEX: "生物多样性指数分析报告",
            AnalysisType.HABITAT_ASSESSMENT: "栖息地评估报告",
            AnalysisType.THREAT_ANALYSIS: "威胁因素分析报告",
            AnalysisType.CONSERVATION_STATUS: "保护状况分析报告",
            AnalysisType.TREND_ANALYSIS: "趋势分析报告",
            AnalysisType.CUSTOM: "自定义分析报告"
        }
        return titles.get(analysis_type, "分析报告")

    def get_report(
        self,
        report_id: str,
        tenant_id: int = None
    ) -> Optional[ReportDetail]:
        """获取报告 (from cache or DB)"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()

        # Check in-memory cache first
        report_data = _reports.get(report_id)
        if report_data and report_data["tenant_id"] == tenant_id:
            return self._to_report_detail(report_data)

        # Fallback to DB (Phase 1.8)
        try:
            db_data = _report_repo.get(report_id, tenant_id)
            if db_data:
                report_data = {
                    "id": db_data["id"],
                    "title": db_data["title"],
                    "analysis_type": db_data.get("analysis_type"),
                    "status": db_data.get("status", "pending"),
                    "output_format": db_data.get("output_format"),
                    "request": db_data.get("request"),
                    "tenant_id": db_data["tenant_id"],
                    "user_id": db_data.get("user_id"),
                    "result": db_data.get("result"),
                    "html_content": db_data.get("html_content"),
                    "file_path": db_data.get("file_path"),
                    "error_message": db_data.get("error_message"),
                    "created_at": db_data.get("created_at"),
                    "completed_at": db_data.get("completed_at"),
                }
                _reports[report_id] = report_data
                return self._to_report_detail(report_data)
        except Exception as e:
            logger.warning(f"Failed to load report {report_id} from DB: {e}")

        return None

    def list_reports(
        self,
        tenant_id: int = None,
        user_id: int = None
    ) -> List[ReportInfo]:
        """列出报告 (from DB)"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()

        try:
            db_rows = _report_repo.list_reports(tenant_id, user_id=user_id)
            result = []
            for r in db_rows:
                result.append(ReportInfo(
                    id=r["id"],
                    title=r["title"],
                    analysis_type=r.get("analysis_type"),
                    status=r.get("status", "pending"),
                    output_format=r.get("output_format"),
                    tenant_id=r["tenant_id"],
                    user_id=r.get("user_id"),
                    created_at=r.get("created_at"),
                    completed_at=r.get("completed_at"),
                ))
            return result
        except Exception as e:
            logger.warning(f"Failed to list reports from DB, falling back to cache: {e}")
            # Fallback to in-memory
            result = []
            for report_data in _reports.values():
                if report_data["tenant_id"] == tenant_id:
                    if user_id is None or report_data.get("user_id") == user_id:
                        result.append(ReportInfo(**{
                            k: v for k, v in report_data.items()
                            if k in ReportInfo.model_fields
                        }))
            return sorted(result, key=lambda x: x.created_at, reverse=True)

    def delete_report(
        self,
        report_id: str,
        tenant_id: int = None
    ) -> bool:
        """删除报告 (soft-delete in DB)"""
        tenant_id = tenant_id or TenantContext.get_tenant_id_or_default()

        removed_from_cache = _reports.pop(report_id, None) is not None
        try:
            deleted = _report_repo.delete(report_id, tenant_id) or removed_from_cache
            if deleted:
                logger.info(f"Deleted report: {report_id}")
            return deleted
        except Exception as e:
            logger.warning(f"Failed to delete report {report_id} from DB: {e}")
            return removed_from_cache

    async def generate_executive_summary(
        self,
        title: str,
        analysis_results: list,
        narrative_style: str = "technical",
        tenant_id: int = 1,
    ) -> str:
        """Use LLM to generate an executive summary from analysis results."""
        style_map = {
            "executive": "请用简洁的高管摘要风格，重点突出关键发现和决策建议",
            "educational": "请用通俗易懂的教育性风格，解释专业概念并提供背景信息",
            "technical": "请用专业的技术报告风格，包含数据来源和分析方法",
        }
        style_instruction = style_map.get(narrative_style, style_map["technical"])

        # Collect key findings from all results
        findings = []
        for r in analysis_results:
            q = r.get("title") or r.get("question", "")
            insights = r.get("insights", [])
            draft = r.get("report_draft", "")
            if q:
                findings.append(f"- 分析主题: {q}")
            for ins in insights[:3]:
                findings.append(f"  • {ins}")
            if draft:
                findings.append(f"  摘要: {draft[:200]}")

        findings_text = "\n".join(findings) if findings else "暂无具体发现"
        messages = [
            {"role": "system", "content": f"你是专业的生物多样性数据分析报告撰写专家。{style_instruction}。"},
            {"role": "user", "content": (
                f"请为以下报告《{title}》生成一个执行摘要（200-400字）：\n\n"
                f"主要分析发现：\n{findings_text}\n\n"
                "请输出一段完整的执行摘要，涵盖主要发现、关键指标和整体结论。"
            )},
        ]
        try:
            from app.core.model_gateway import get_model_gateway
            from app.core.model_router import TaskType
            gateway = get_model_gateway()
            result = await gateway.chat_completion(
                tenant_id=tenant_id,
                messages=messages,
                task_type=TaskType.SUMMARIZATION,
                max_tokens=600,
            )
            return result.content
        except Exception as e:
            logger.warning(f"Executive summary LLM call failed: {e}")
            return f"本报告综合了 {len(analysis_results)} 项生物多样性分析结果，详见各章节内容。"

    async def generate_section_narrative(
        self,
        prev_section: Optional[dict],
        curr_section: dict,
        next_section: Optional[dict],
        narrative_style: str = "technical",
        tenant_id: int = 1,
    ) -> str:
        """Use LLM to generate a contextual transition narrative between sections."""
        curr_title = curr_section.get("title") or curr_section.get("question", "")
        curr_insights = curr_section.get("insights", [])
        curr_draft = curr_section.get("report_draft", "")

        context_parts = [f"当前分析主题: {curr_title}"]
        if curr_insights:
            context_parts.append("关键洞察: " + "; ".join(str(i) for i in curr_insights[:3]))
        if curr_draft:
            context_parts.append(f"分析摘要: {curr_draft[:150]}")
        if next_section:
            next_title = next_section.get("title") or next_section.get("question", "")
            context_parts.append(f"下一节主题: {next_title}")

        style_map = {
            "executive": "简洁、结论导向",
            "educational": "解释性、背景丰富",
            "technical": "精准、数据驱动",
        }
        style = style_map.get(narrative_style, "精准、数据驱动")

        messages = [
            {"role": "system", "content": f"你是专业生态学报告撰写专家，风格要求: {style}。"},
            {"role": "user", "content": (
                f"请为以下分析章节生成一段简短的过渡性解读（50-100字），"
                f"总结本节核心发现并自然衔接下一节（如有）：\n\n"
                + "\n".join(context_parts)
            )},
        ]
        try:
            from app.core.model_gateway import get_model_gateway
            from app.core.model_router import TaskType
            gateway = get_model_gateway()
            result = await gateway.chat_completion(
                tenant_id=tenant_id,
                messages=messages,
                task_type=TaskType.SUMMARIZATION,
                max_tokens=200,
            )
            return result.content
        except Exception as e:
            logger.warning(f"Section narrative LLM call failed: {e}")
            return ""

    async def generate_recommendations(
        self,
        title: str,
        analysis_results: list,
        narrative_style: str = "technical",
        tenant_id: int = 1,
    ) -> str:
        """Use LLM to generate data-driven recommendations."""
        findings = []
        for r in analysis_results:
            q = r.get("title") or r.get("question", "")
            insights = r.get("insights", [])
            if q:
                findings.append(f"主题: {q}")
            for ins in insights[:2]:
                findings.append(f"  • {ins}")

        findings_text = "\n".join(findings) if findings else "见各节分析"
        messages = [
            {"role": "system", "content": "你是生物多样性保护领域的专家顾问，提供切实可行的保护建议。"},
            {"role": "user", "content": (
                f"基于以下生物多样性分析报告《{title}》的发现，"
                f"请提供3-5条具体的保护行动建议（每条50字以内）：\n\n{findings_text}"
            )},
        ]
        try:
            from app.core.model_gateway import get_model_gateway
            from app.core.model_router import TaskType
            gateway = get_model_gateway()
            result = await gateway.chat_completion(
                tenant_id=tenant_id,
                messages=messages,
                task_type=TaskType.SUMMARIZATION,
                max_tokens=400,
            )
            return result.content
        except Exception as e:
            logger.warning(f"Recommendations LLM call failed: {e}")
            return ""

    def _generate_chart_html(self, viz: dict, data: dict, esc) -> Optional[str]:
        """Generate chart as base64 embedded HTML image using matplotlib."""
        if not MATPLOTLIB_AVAILABLE:
            return None

        try:
            if not viz or not data:
                return None

            chart_type = viz.get("chartType", "bar")
            title = viz.get("title", "图表")
            x_field = viz.get("xAxis", "")
            y_field = viz.get("yAxis", "")

            rows = data.get("rows", [])
            if not rows or len(rows) == 0:
                return None

            # Extract data for chart
            labels = []
            values = []
            for row in rows[:20]:  # Limit to top 20 for readability
                label = row.get(x_field, "")
                value = row.get(y_field, 0)
                if label and value is not None:
                    try:
                        values.append(float(value))
                        labels.append(str(label))
                    except (ValueError, TypeError):
                        continue

            if not labels or not values:
                return None

            # Create figure
            fig, ax = plt.subplots(figsize=(10, 6), dpi=100)

            if chart_type == "bar":
                bars = ax.bar(labels, values, color='#3182ce', edgecolor='#2c5282', linewidth=0.5)
                ax.set_xlabel(x_field, fontsize=12)
                ax.set_ylabel(y_field, fontsize=12)
                # Add value labels on bars
                for bar in bars:
                    height = bar.get_height()
                    ax.text(bar.get_x() + bar.get_width()/2., height,
                           f'{int(height)}',
                           ha='center', va='bottom', fontsize=9)
            elif chart_type == "pie":
                # For pie charts, limit to top 10
                if len(labels) > 10:
                    labels = labels[:10]
                    values = values[:10]
                colors = plt.cm.Set3(range(len(labels)))
                wedges, texts, autotexts = ax.pie(values, labels=labels, autopct='%1.1f%%',
                                                    colors=colors, startangle=90)
                for autotext in autotexts:
                    autotext.set_fontsize(9)
                ax.axis('equal')
            elif chart_type == "line":
                ax.plot(labels, values, marker='o', color='#3182ce', linewidth=2, markersize=6)
                ax.set_xlabel(x_field, fontsize=12)
                ax.set_ylabel(y_field, fontsize=12)
                ax.grid(True, alpha=0.3)
            else:
                # Default to bar
                ax.bar(labels, values, color='#3182ce')
                ax.set_xlabel(x_field, fontsize=12)
                ax.set_ylabel(y_field, fontsize=12)

            ax.set_title(title, fontsize=14, fontweight='bold', pad=15)

            # Rotate x labels if many items
            if len(labels) > 5:
                plt.xticks(rotation=45, ha='right')

            # Adjust layout
            plt.tight_layout()

            # Save to buffer
            buffer = io.BytesIO()
            fig.savefig(buffer, format='png', bbox_inches='tight',
                       facecolor='white', edgecolor='none')
            buffer.seek(0)

            # Convert to base64
            img_base64 = base64.b64encode(buffer.read()).decode('utf-8')

            plt.close(fig)

            # Return HTML img tag
            return f'<div class="chart-container" style="text-align:center;margin:20px 0;"><img src="data:image/png;base64,{img_base64}" style="max-width:100%;height:auto;" /><div style="font-size:12px;color:#666;margin-top:8px;">{esc(title)}</div></div>'

        except Exception as e:
            logger.warning(f"Chart generation failed: {e}")
            return None

    async def generate_html_from_analysis_results(
        self,
        title: str,
        analysis_results: list,
        include_charts: bool = True,
        additional_notes: Optional[str] = None,
        rag_chunks: Optional[list] = None,
        narrative_style: str = "technical",
        report_template: str = "scientific",
        auto_organize: bool = True,
        include_recommendations: bool = False,
        tenant_id: int = 1,
    ) -> str:
        """从已保存的BI分析结果列表生成HTML报告（Phase 2增强版）"""
        esc = html_module.escape

        # Phase 2: Template-specific styling
        template_styles = {
            "scientific": {
                "font_family": "'Times New Roman', Georgia, serif",
                "title_style": "font-size: 24px; font-weight: bold; color: #1a1a1a; border-bottom: 2px solid #333; padding-bottom: 10px;",
                "section_style": "margin-top: 30px;",
                "show_abstract": True,
                "show_keywords": True,
            },
            "management": {
                "font_family": "'Segoe UI', Arial, sans-serif",
                "title_style": "font-size: 28px; font-weight: bold; color: #2c3e50; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); -webkit-background-clip: text; -webkit-text-fill-color: transparent;",
                "section_style": "margin-top: 25px; background: #f8f9fa; padding: 15px; border-radius: 8px;",
                "show_abstract": False,
                "show_keywords": False,
            },
            "public": {
                "font_family": "'Helvetica Neue', Arial, sans-serif",
                "title_style": "font-size: 32px; font-weight: bold; color: #e74c3c; text-align: center;",
                "section_style": "margin-top: 20px; border-left: 4px solid #3498db; padding-left: 15px;",
                "show_abstract": False,
                "show_keywords": False,
            },
        }
        style = template_styles.get(report_template, template_styles["scientific"])

        # Phase 2: Auto-organize sections by analysis type
        if auto_organize and len(analysis_results) > 1:
            type_priority = {
                "species_distribution": 1, "biodiversity_index": 2,
                "trend_analysis": 3, "conservation_status": 4,
                "habitat_assessment": 5, "threat_analysis": 6,
            }
            analysis_results = sorted(
                analysis_results,
                key=lambda r: type_priority.get(r.get("skill_name", ""), 99)
            )

        # Phase 2: Generate executive summary via LLM
        executive_summary = await self.generate_executive_summary(
            title=title,
            analysis_results=analysis_results,
            narrative_style=narrative_style,
            tenant_id=tenant_id,
        )

        # Phase 2: Generate template-specific abstract
        abstract_html = ""
        if style.get("show_abstract"):
            abstract_html = f'<div class="abstract"><h3>摘要</h3><p>{esc(executive_summary[:300])}</p></div>'

        # Phase 2: Generate keywords based on analysis types
        keywords_html = ""
        if style.get("show_keywords"):
            analysis_types = list(set(r.get("skill_name", "") for r in analysis_results if r.get("skill_name")))
            keywords = ["生物多样性", "生态保护", "数据分析"] + analysis_types[:3]
            keywords_html = f'<div class="keywords"><strong>关键词:</strong> {", ".join(esc(k) for k in keywords)}</div>'

        # Phase 2: Generate recommendations if requested
        recommendations_html = ""
        if include_recommendations:
            rec_text = await self.generate_recommendations(
                title=title,
                analysis_results=analysis_results,
                narrative_style=narrative_style,
                tenant_id=tenant_id,
            )
            if rec_text:
                recommendations_html = (
                    '<div class="recommendations">\n'
                    '<h2>保护建议</h2>\n'
                    f'<div class="rec-content">{esc(rec_text)}</div>\n'
                    '</div>\n<hr/>\n'
                )

        sections_html = ""

        for i, result in enumerate(analysis_results, 1):
            # Each result is a dict from the repository
            section_title = result.get("title") or result.get("question", f"分析 {i}")
            insights = result.get("insights", [])
            report_draft = result.get("report_draft", "")
            data = result.get("data")
            viz = result.get("viz")

            # Phase 2: Generate section narrative via LLM
            prev_r = analysis_results[i - 2] if i > 1 else None
            next_r = analysis_results[i] if i < len(analysis_results) else None
            narrative = await self.generate_section_narrative(
                prev_section=prev_r,
                curr_section=result,
                next_section=next_r,
                narrative_style=narrative_style,
                tenant_id=tenant_id,
            )

            sections_html += f'<div class="section">\n'
            sections_html += f'<h2>{i}. {esc(str(section_title))}</h2>\n'

            if narrative:
                sections_html += f'<div class="narrative">{esc(narrative)}</div>\n'

            if report_draft:
                sections_html += f'<div class="draft">{esc(str(report_draft))}</div>\n'

            if insights:
                sections_html += '<h3>关键洞察</h3>\n<ul>\n'
                for insight in insights:
                    sections_html += f'<li>{esc(str(insight))}</li>\n'
                sections_html += '</ul>\n'

            if data and data.get("rows") and data.get("columns"):
                cols = data["columns"]
                rows = data["rows"][:50]  # Limit to 50 rows in report
                sections_html += '<h3>数据结果</h3>\n'
                sections_html += '<table border="1" cellpadding="4" cellspacing="0">\n<tr>'
                for col in cols:
                    sections_html += f'<th>{esc(str(col))}</th>'
                sections_html += '</tr>\n'
                for row in rows:
                    sections_html += '<tr>'
                    for col in cols:
                        sections_html += f'<td>{esc(str(row.get(col, "")))}</td>'
                    sections_html += '</tr>\n'
                sections_html += '</table>\n'

            if include_charts and viz:
                chart_html = self._generate_chart_html(viz, data, esc)
                if chart_html:
                    sections_html += chart_html
                else:
                    viz_title = viz.get("title", "可视化") if isinstance(viz, dict) else "可视化"
                    sections_html += f'<div class="chart-placeholder">[图表: {esc(str(viz_title))}]\n</div>\n'

            sections_html += '</div>\n<hr/>\n'

        # RAG knowledge base chunks
        rag_html = ""
        if rag_chunks:
            rag_html += '<div class="section">\n<h2>知识库参考内容</h2>\n'
            for j, chunk in enumerate(rag_chunks, 1):
                try:
                    # Validate chunk structure
                    if not isinstance(chunk, dict):
                        logger.warning(f"Invalid RAG chunk type at index {j}: {type(chunk)}")
                        continue

                    chunk_content = str(chunk.get("content", ""))
                    chunk_source = str(chunk.get("source", ""))
                    chunk_kb = str(chunk.get("kb_name", ""))
                    score = float(chunk.get("score", 0))

                    # Validate content length and score range
                    MAX_CONTENT_LENGTH = 10000
                    if len(chunk_content) > MAX_CONTENT_LENGTH:  # Limit content length
                        chunk_content = chunk_content[:MAX_CONTENT_LENGTH] + "..."
                        logger.warning(f"RAG chunk content truncated at index {j}")

                    MIN_SCORE, MAX_SCORE = 0.0, 1.0
                    if not (MIN_SCORE <= score <= MAX_SCORE):
                        logger.warning(f"Invalid RAG chunk score at index {j}: {score}")
                        score = max(MIN_SCORE, min(MAX_SCORE, score))  # Clamp to valid range

                    # Skip empty chunks
                    if not chunk_content.strip():
                        logger.warning(f"Empty RAG chunk content at index {j}")
                        continue

                    chunk_content = esc(chunk_content)
                    chunk_source = esc(chunk_source)
                    chunk_kb = esc(chunk_kb)

                    meta_parts = []
                    if chunk_kb:
                        meta_parts.append(f"知识库: {chunk_kb}")
                    if chunk_source:
                        meta_parts.append(f"来源: {chunk_source}")
                    if score > 0:
                        # Use dynamic precision for score display
                        if score >= 0.01:
                            score_str = f"{score:.2f}"
                        else:
                            score_str = f"{score:.3f}"
                        meta_parts.append(f"相似度: {score_str}")

                    meta_str = " | ".join(meta_parts) if meta_parts else "未知来源"
                    rag_html += f'<div class="rag-chunk">\n'
                    rag_html += f'<div class="rag-meta"><strong>{j}.</strong> {meta_str}</div>\n'
                    rag_html += f'<div class="rag-content">{chunk_content}</div>\n'
                    rag_html += f'</div>\n'

                except Exception as e:
                    logger.error(f"Error processing RAG chunk at index {j}: {e}")
                    rag_html += f'<div class="rag-chunk error">\n'
                    rag_html += f'<div class="rag-meta"><strong>{j}.</strong> 处理错误</div>\n'
                    rag_html += f'<div class="rag-content">无法显示此知识库内容</div>\n'
                    rag_html += f'</div>\n'
            rag_html += '</div>\n<hr/>\n'

        # Phase 7: Wiki knowledge enrichment for reports
        wiki_html = ""
        try:
            from app.core.config import settings as _cfg
            if _cfg.wiki_enabled and _cfg.wiki_enrich_reports:
                from app.wiki.hybrid import get_wiki_context_provider
                provider = get_wiki_context_provider()
                # Build query from title + first analysis question
                wiki_query = title
                if analysis_results:
                    first_q = analysis_results[0].get("question", "")
                    if first_q:
                        wiki_query += " " + first_q
                wiki_pages = provider.get_wiki_sources(wiki_query, tenant_id, max_pages=5, feature="report")
                if wiki_pages:
                    wiki_html = '<div class="section wiki-section">\n<h2>Wiki知识百科参考</h2>\n'
                    from app.repositories.wiki_repo import WikiRepository
                    _wiki_repo = WikiRepository()
                    for wp in wiki_pages:
                        pg_id = wp.get("wiki_page_id")
                        page_data = _wiki_repo.get_page(pg_id, tenant_id)
                        if page_data:
                            pg_title = esc(page_data.get("title", ""))
                            pg_summary = esc(page_data.get("summary", "") or page_data.get("content", "")[:200])
                            pg_slug = esc(page_data.get("slug", ""))
                            pg_category = esc(page_data.get("category", "") or "")
                            score_val = wp.get("score")
                            score_attr = f' data-wiki-score="{float(score_val):.3f}"' if score_val is not None else ""
                            wiki_html += (
                                f'<div class="wiki-entry" '
                                f'data-wiki-page-id="{pg_id}" '
                                f'data-wiki-slug="{pg_slug}"'
                                f'{score_attr}>\n'
                                f'<h3>{pg_title}</h3>\n'
                                f'<p class="wiki-slug">/{pg_slug}'
                                f'{f" &middot; {pg_category}" if pg_category else ""}'
                                f'</p>\n'
                                f'<p>{pg_summary}</p>\n'
                                f'</div>\n'
                            )
                    wiki_html += '</div>\n<hr/>\n'
        except Exception as wiki_err:
            logger.warning(f"Wiki enrichment for report failed (non-critical): {wiki_err}")

        notes_html = ""
        if additional_notes:
            notes_html = f'<div class="notes"><h3>补充说明</h3><p>{esc(str(additional_notes))}</p></div>\n'

        # Build subtitle
        subtitle_parts = []
        if analysis_results:
            subtitle_parts.append(f"{len(analysis_results)} 项分析结果")
        if rag_chunks:
            subtitle_parts.append(f"{len(rag_chunks)} 条知识库参考")
        subtitle = "、".join(subtitle_parts)

        safe_title = esc(str(title))
        # Phase 2: Template-specific styling in HTML
        font_family = style.get("font_family", "'Segoe UI', sans-serif")
        title_style = style.get("title_style", "")
        section_style = style.get("section_style", "margin-top: 30px;")
        template_label = {"scientific": "学术论文", "management": "管理简报", "public": "公众传播"}.get(report_template, report_template)

        html = f"""<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8">
<title>{safe_title}</title>
<style>
  body {{ font-family: {font_family}; max-width: 960px; margin: 0 auto; padding: 24px; color: #1a202c; }}
  h1 {{ {title_style} }}
  h2 {{ color: #2b6cb0; margin-top: 28px; font-size: 1.25rem; }}
  h3 {{ color: #2d3748; font-size: 1rem; }}
  .section {{ {section_style} margin-bottom: 36px; padding: 20px; border-radius: 8px; border: 1px solid #e2e8f0; }}
  .executive-summary {{ background: linear-gradient(135deg, #ebf8ff, #e6fffa); border-left: 4px solid #3182ce; padding: 16px 20px; margin: 20px 0; border-radius: 6px; }}
  .executive-summary h2 {{ color: #2b6cb0; margin-top: 0; }}
  .executive-summary p {{ line-height: 1.8; margin: 0; }}
  .narrative {{ background: #f7fafc; border-left: 3px solid #68d391; padding: 10px 14px; margin: 10px 0; border-radius: 4px; font-style: italic; color: #4a5568; line-height: 1.7; }}
  table {{ border-collapse: collapse; width: 100%; margin: 16px 0; font-size: 14px; box-shadow: 0 1px 3px rgba(0,0,0,0.1); border-radius: 8px; overflow: hidden; }}
             th {{ background: #1e40af; color: #ffffff; text-align: left; padding: 12px 16px; border: none; font-weight: 600; font-size: 13px; text-transform: uppercase; letter-spacing: 0.5px; }}
             td {{ padding: 10px 16px; border-bottom: 1px solid #e2e8f0; color: #1f2937; background: #ffffff; }}
             tr:nth-child(even) td {{ background: #f8fafc; }}
             tr:hover td {{ background: #eff6ff; }}
             tr:last-child td {{ border-bottom: none; }}
  .chart-placeholder {{ background: #f0f9ff; border: 1px dashed #3182ce; padding: 20px; text-align: center; margin: 12px 0; border-radius: 6px; color: #3182ce; }}
  .draft {{ background: #fefce8; border-left: 3px solid #eab308; padding: 10px 15px; margin: 10px 0; border-radius: 4px; }}
  .notes {{ background: #f0fdf4; border-left: 3px solid #22c55e; padding: 10px 15px; border-radius: 4px; }}
  .recommendations {{ background: #fff5f5; border: 1px solid #feb2b2; border-radius: 8px; padding: 16px 20px; margin: 20px 0; }}
  .recommendations h2 {{ color: #c53030; margin-top: 0; }}
  .rec-content {{ line-height: 1.8; white-space: pre-wrap; }}
  .rag-chunk {{ background: #faf5ff; border: 1px solid #d8b4fe; border-radius: 6px; padding: 12px 16px; margin: 10px 0; }}
  .rag-meta {{ color: #7c3aed; font-size: 13px; margin-bottom: 8px; }}
  .rag-content {{ line-height: 1.6; white-space: pre-wrap; }}
  .badge {{ display: inline-block; background: #ebf8ff; color: #2b6cb0; border-radius: 4px; padding: 2px 8px; font-size: 12px; margin-left: 8px; }}
  .abstract {{ background: #f8fafc; border: 1px solid #cbd5e0; padding: 16px; margin: 16px 0; border-radius: 6px; }}
  .abstract h3 {{ color: #4a5568; margin-top: 0; }}
  .keywords {{ font-size: 14px; color: #4a5568; margin: 10px 0; padding: 8px; background: #edf2f7; border-radius: 4px; }}
  .wiki-section {{ background: #fffbeb; border: 1px solid #fbbf24; }}
  .wiki-entry {{ background: #fef3c7; border-left: 3px solid #f59e0b; padding: 10px 14px; margin: 10px 0; border-radius: 4px; cursor: pointer; transition: all 0.15s; }}
  .wiki-entry:hover {{ background: #fde68a; border-left-color: #d97706; transform: translateX(2px); }}
  .wiki-entry h3 {{ color: #92400e; margin: 0 0 4px 0; }}
  .wiki-slug {{ font-size: 12px; color: #b45309; margin: 0 0 6px 0; font-family: monospace; }}
</style>
</head>
<body>
<h1>{safe_title}</h1>
<p><em>生成时间: {datetime.now().strftime('%Y-%m-%d %H:%M')} &nbsp;|&nbsp; 由 {subtitle}组装 &nbsp;|&nbsp; 叙述风格: {esc(narrative_style)} &nbsp;|&nbsp; 模板: {template_label}</em></p>
{abstract_html}
{keywords_html}
<div class="executive-summary">
  <h2>执行摘要</h2>
  <p>{esc(executive_summary)}</p>
</div>
<hr/>
{sections_html}
{recommendations_html}
{rag_html}
{wiki_html}
{notes_html}
</body>
</html>"""
        return html

    def _to_report_detail(self, report_data: Dict) -> ReportDetail:
        """转换为ReportDetail"""
        return ReportDetail(
            id=report_data["id"],
            title=report_data["title"],
            analysis_type=report_data.get("analysis_type"),
            status=report_data["status"],
            result=report_data.get("result"),
            html_content=report_data.get("html_content"),
            created_at=report_data.get("created_at"),
            completed_at=report_data.get("completed_at")
        )

    def _try_wiki_promotion(
        self, report_id: str, result, tenant_id: int, user_id: int = None
    ) -> None:
        """Phase 6: Optionally promote analysis result to a wiki page."""
        try:
            from app.core.config import settings
            if not settings.wiki_enabled or not settings.wiki_auto_ingest_analysis_results:
                return

            from app.repositories.wiki_repo import WikiRepository
            import json as _json

            repo = WikiRepository()
            slug = f"analysis-{report_id}"
            title = getattr(result, "title", None) or f"分析报告 {report_id}"
            summary_text = getattr(result, "summary", "") or ""
            insights = getattr(result, "insights", []) or []
            recommendations = getattr(result, "recommendations", []) or []

            content_parts = [f"# {title}", summary_text]
            if insights:
                content_parts.append("## 关键发现")
                content_parts.extend(f"- {i}" for i in insights)
            if recommendations:
                content_parts.append("## 建议")
                content_parts.extend(f"- {r}" for r in recommendations)

            content = "\n\n".join(content_parts)

            existing = repo.get_page_by_slug(slug, tenant_id)
            if existing:
                repo.update_page(existing["id"], tenant_id, {
                    "content": content,
                    "summary": summary_text[:500],
                })
            else:
                repo.create_page(
                    tenant_id=tenant_id,
                    slug=slug,
                    title=title,
                    content=content,
                    summary=summary_text[:500],
                    category="analysis",
                    source_type="analysis",
                    source_id=report_id,
                    created_by=user_id,
                )

            repo.log_operation(
                tenant_id=tenant_id,
                page_id=existing["id"] if existing else None,
                operation="auto_promote",
                detail=_json.dumps({"report_id": report_id}, ensure_ascii=False),
                operator_id=user_id,
                source="analysis",
            )
            logger.info(f"Wiki auto-promoted analysis {report_id}")
        except Exception as e:
            logger.warning(f"Wiki promotion hook failed (non-critical): {e}")


# 全局服务实例
_analysis_service: Optional[AnalysisService] = None


def get_analysis_service() -> AnalysisService:
    """获取分析服务"""
    global _analysis_service
    if _analysis_service is None:
        _analysis_service = AnalysisService()
    return _analysis_service
