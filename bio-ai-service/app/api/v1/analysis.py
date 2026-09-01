"""分析API

提供数据分析和报告生成接口
"""

from datetime import datetime, timedelta
from typing import List, Optional, Dict, Any
from fastapi import APIRouter, Depends, Query
from fastapi.responses import HTMLResponse
from pydantic import BaseModel, Field

from app.core.auth import get_current_user, TokenPayload
from app.core.response import CommonResult, ErrorCode
from app.core.logging import get_logger
from app.models.analysis import (
    QuickAnalysisRequest, RefinementRequest,
    ReportInfo, ReportDetail, BiodiversityMetrics,
    TrendAnalysisRequest, TrendAnalysisResponse, TrendDataPoint,
    TrendVizSpec, AnomalyPoint, Granularity, CompareType
)
from app.services.analysis_service import get_analysis_service
from app.services.data_service import get_data_service


router = APIRouter()
logger = get_logger(__name__)


class RagChunkSelection(BaseModel):
    """A selected RAG knowledge chunk to include in the report."""
    content: str = Field(..., min_length=1, max_length=10000, description="RAG chunk content")
    source: str = Field(default="", max_length=500, description="Source document name")
    score: float = Field(default=0.0, ge=0.0, le=1.0, description="Similarity score")
    kb_name: str = Field(default="", max_length=200, description="Knowledge base name")


class ReportFromAnalysisRequest(BaseModel):
    """Request to generate report from saved analysis results."""
    title: str
    format: str = "html"
    include_charts: bool = True
    analysis_result_ids: List[str]
    additional_notes: Optional[str] = None
    rag_chunks: Optional[List[RagChunkSelection]] = None
    # Phase 2: Enhanced report options
    narrative_style: str = "technical"  # "technical" | "executive" | "educational"
    report_template: str = "scientific"  # "scientific" | "management" | "public"
    auto_organize: bool = True
    include_recommendations: bool = False


# ====== 快速分析 ======

@router.post("/analysis/quick", response_model=CommonResult[str])
async def quick_analysis(
    request: QuickAnalysisRequest,
    user: TokenPayload = Depends(get_current_user)
):
    """
    快速分析

    直接回答分析问题，不生成报告
    """
    service = get_analysis_service()
    result = await service.quick_analysis(
        request,
        tenant_id=user.tenant_id,
        user_id=user.user_id
    )
    return CommonResult.success(data=result)


@router.get("/analysis/quick")
async def quick_analysis_get(
    question: str = Query(..., min_length=1, max_length=2000, description="分析问题"),
    custom_context: Optional[str] = Query(None, max_length=2000, description="用户自定义分析侧重点"),
    output_style: str = Query("detailed", description="输出风格: summary/detailed/technical"),
    custom_concepts: Optional[str] = Query(None, description="自定义概念ID列表，逗号分隔"),
    user: TokenPayload = Depends(get_current_user)
):
    """
    快速分析（GET方法）

    便于测试，支持Phase 1参数
    """
    service = get_analysis_service()

    # Parse custom concepts from comma-separated string
    concepts_list = []
    if custom_concepts:
        concepts_list = [c.strip() for c in custom_concepts.split(",") if c.strip()]

    request = QuickAnalysisRequest(
        question=question,
        custom_context=custom_context,
        output_style=output_style,
        custom_concepts=concepts_list
    )
    result = await service.quick_analysis(
        request,
        tenant_id=user.tenant_id,
        user_id=user.user_id
    )
    return CommonResult.success(data=result)


# ====== 数据指标 ======

@router.get("/analysis/metrics", response_model=CommonResult[BiodiversityMetrics])
async def get_biodiversity_metrics(
    user: TokenPayload = Depends(get_current_user)
):
    """
    获取生物多样性指标

    基于当前数据计算香农指数、辛普森指数等
    """
    data_service = get_data_service()

    # 获取物种数据
    species = await data_service.get_species_list(tenant_id=user.tenant_id)

    # 计算指标
    species_counts = {s.name: s.count for s in species if s.count > 0}
    metrics = data_service.calculate_biodiversity_metrics(species_counts)

    return CommonResult.success(data=metrics)


@router.get("/analysis/trends", response_model=CommonResult[dict])
async def get_analysis_trends(
    indicator: str = Query(..., min_length=1, max_length=200, description="指标名称"),
    timeRange: str = Query("month:1", min_length=1, max_length=50, description="时间范围，例如 month:1"),
    user: TokenPayload = Depends(get_current_user),
):
    service = get_data_service()

    date_to = datetime.now()
    date_from = None
    try:
        unit, count_str = timeRange.split(":", 1)
        count = int(count_str)
        if unit == "day":
            date_from = date_to - timedelta(days=count)
        elif unit == "week":
            date_from = date_to - timedelta(weeks=count)
        elif unit == "month":
            date_from = date_to - timedelta(days=30 * count)
        elif unit == "year":
            date_from = date_to - timedelta(days=365 * count)
    except Exception:
        date_from = None

    survey_data = await service.get_survey_data(
        date_from=date_from,
        date_to=date_to,
        tenant_id=user.tenant_id,
    )

    points: List[dict] = []
    for item in survey_data:
        if indicator == "species_count":
            value = item.species_count
        elif indicator == "individual_count":
            value = item.individual_count
        else:
            value = item.species_count
        points.append(
            {
                "time": item.survey_date.isoformat(),
                "value": value,
                "area_name": item.area_name,
            }
        )

    points.sort(key=lambda x: x["time"])
    return CommonResult.success(
        data={
            "indicator": indicator,
            "timeRange": timeRange,
            "points": points,
        }
    )


@router.post("/analysis/trend", response_model=CommonResult[TrendAnalysisResponse])
async def analyze_trend(
    request: TrendAnalysisRequest,
    user: TokenPayload = Depends(get_current_user)
):
    """
    增强版趋势分析

    支持：
    - 多时间粒度（年/季/月/周/日）
    - 同比/环比对比
    - 异常检测
    - 智能洞察生成
    """
    import statistics

    service = get_data_service()

    # 1. 计算时间范围
    date_to = request.time_range_to or datetime.now()
    date_from = request.time_range_from

    if not date_from:
        # 根据粒度设置默认时间范围
        if request.granularity == Granularity.YEAR:
            date_from = date_to - timedelta(days=365 * 5)
        elif request.granularity == Granularity.QUARTER:
            date_from = date_to - timedelta(days=365 * 2)
        elif request.granularity == Granularity.MONTH:
            date_from = date_to - timedelta(days=365)
        elif request.granularity == Granularity.WEEK:
            date_from = date_to - timedelta(weeks=26)
        else:
            date_from = date_to - timedelta(days=30)

    # 2. 获取数据
    survey_data = await service.get_survey_data(
        date_from=date_from,
        date_to=date_to,
        tenant_id=user.tenant_id
    )

    # 3. 按粒度聚合数据
    aggregated = _aggregate_by_granularity(survey_data, request.metric, request.granularity)

    # 4. 计算对比数据（同比/环比）
    data_points = []
    for item in aggregated:
        point = TrendDataPoint(
            time=item["time"],
            value=item["value"],
            group=item.get("group")
        )
        data_points.append(point)

    # 计算环比变化率
    if request.compare_type == CompareType.MOM and len(data_points) > 1:
        for i in range(1, len(data_points)):
            prev_value = data_points[i-1].value
            if prev_value != 0:
                change_rate = (data_points[i].value - prev_value) / prev_value * 100
                data_points[i].change_rate = round(change_rate, 2)
                data_points[i].compare_value = prev_value

    # 5. 异常检测
    anomalies = _detect_anomalies(data_points)

    # 6. 生成洞察
    insights = _generate_trend_insights(data_points, request.metric, anomalies)

    # 7. 生成图表规范
    viz = TrendVizSpec(
        chart_type="line",
        title=f"{request.metric} 趋势分析",
        x_field="time",
        y_field="value",
        series_field="group" if request.group_by else None,
        show_compare=request.compare_type != CompareType.NONE,
        unit=None
    )

    # 8. 生成总结
    summary = None
    if data_points:
        values = [p.value for p in data_points]
        total_change = values[-1] - values[0] if len(values) > 1 else 0
        trend_direction = "上升" if total_change > 0 else ("下降" if total_change < 0 else "持平")
        summary = f"{request.metric}在分析期间总体呈{trend_direction}趋势，变化幅度为{abs(total_change):.2f}"

    return CommonResult.success(data=TrendAnalysisResponse(
        metric=request.metric,
        granularity=request.granularity.value,
        compare_type=request.compare_type.value,
        data=data_points,
        viz=viz,
        insights=insights,
        anomalies=anomalies,
        attribution=None,
        summary=summary
    ))


def _aggregate_by_granularity(survey_data: list, metric: str, granularity: Granularity) -> list:
    """按时间粒度聚合数据"""
    from collections import defaultdict

    grouped = defaultdict(list)

    for item in survey_data:
        survey_date = item.survey_date

        if granularity == Granularity.YEAR:
            key = survey_date.strftime("%Y")
        elif granularity == Granularity.QUARTER:
            quarter = (survey_date.month - 1) // 3 + 1
            key = f"{survey_date.year}-Q{quarter}"
        elif granularity == Granularity.MONTH:
            key = survey_date.strftime("%Y-%m")
        elif granularity == Granularity.WEEK:
            key = survey_date.strftime("%Y-W%W")
        else:
            key = survey_date.strftime("%Y-%m-%d")

        # 获取指标值
        if metric == "species_count":
            value = item.species_count
        elif metric == "individual_count":
            value = item.individual_count
        else:
            value = item.species_count

        grouped[key].append(value)

    # 聚合（求和）
    result = []
    for time_key in sorted(grouped.keys()):
        result.append({
            "time": time_key,
            "value": sum(grouped[time_key])
        })

    return result


def _detect_anomalies(data_points: list) -> list:
    """检测异常点（基于标准差）"""
    import statistics

    if len(data_points) < 5:
        return []

    values = [p.value for p in data_points]
    mean = statistics.mean(values)
    stdev = statistics.stdev(values) if len(values) > 1 else 0

    anomalies = []
    threshold = 2.0  # 2个标准差

    for point in data_points:
        if stdev > 0:
            deviation = abs(point.value - mean) / stdev
            if deviation > threshold:
                severity = "high" if deviation > 3 else "medium"
                anomalies.append(AnomalyPoint(
                    time=point.time,
                    value=point.value,
                    expected_value=round(mean, 2),
                    deviation=round(deviation, 2),
                    severity=severity
                ))

    return anomalies


def _generate_trend_insights(data_points: list, metric: str, anomalies: list) -> list:
    """生成趋势洞察"""
    import statistics

    insights = []

    if not data_points:
        insights.append("暂无足够数据进行趋势分析")
        return insights

    values = [p.value for p in data_points]

    # 基本统计
    insights.append(f"分析周期内共有 {len(data_points)} 个数据点")

    if len(values) > 1:
        # 趋势方向
        first_half = values[:len(values)//2]
        second_half = values[len(values)//2:]

        first_avg = statistics.mean(first_half) if first_half else 0
        second_avg = statistics.mean(second_half) if second_half else 0

        if second_avg > first_avg * 1.1:
            insights.append(f"{metric}呈上升趋势，后半期均值较前半期增长{((second_avg/first_avg)-1)*100:.1f}%")
        elif second_avg < first_avg * 0.9:
            insights.append(f"{metric}呈下降趋势，后半期均值较前半期下降{((1-second_avg/first_avg))*100:.1f}%")
        else:
            insights.append(f"{metric}整体保持平稳")

        # 最大最小值
        max_point = max(data_points, key=lambda p: p.value)
        min_point = min(data_points, key=lambda p: p.value)
        insights.append(f"峰值出现在 {max_point.time}（{max_point.value:.2f}），谷值出现在 {min_point.time}（{min_point.value:.2f}）")

    # 异常提示
    if anomalies:
        insights.append(f"检测到 {len(anomalies)} 个异常数据点，需要关注")

    return insights[:5]


# ====== 报告管理 ======

@router.post("/reports/generate-from-analysis", response_model=CommonResult[dict])
async def generate_report_from_analysis(
    request: ReportFromAnalysisRequest,
    user: TokenPayload = Depends(get_current_user),
):
    """
    从已保存的BI分析结果组装报告
    """
    import uuid
    from app.repositories.analysis_result_repo import AnalysisResultRepository
    from app.repositories.report_repo import ReportRepository
    from app.services.analysis_service import AnalysisService

    result_repo = AnalysisResultRepository()
    report_repo = ReportRepository()

    # Fetch all requested analysis results (preserve order)
    analysis_results = []
    for rid in request.analysis_result_ids:
        r = result_repo.get(rid, tenant_id=user.tenant_id)
        if r:
            analysis_results.append(r)

    if not analysis_results:
        return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg="未找到有效的分析结果")

    # Create report record
    report_id = str(uuid.uuid4())
    report_repo.create(
        report_id=report_id,
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        title=request.title,
        analysis_type="from_analysis",
        status="generating",
        output_format=request.format,
        request_data={
            "mode": "from_analysis",
            "analysis_result_ids": request.analysis_result_ids,
            "include_charts": request.include_charts,
        },
    )

    # Assemble report HTML
    try:
        service = AnalysisService()
        html_content = await service.generate_html_from_analysis_results(
            title=request.title,
            analysis_results=analysis_results,
            include_charts=request.include_charts,
            additional_notes=request.additional_notes,
            rag_chunks=[c.model_dump() for c in request.rag_chunks] if request.rag_chunks else None,
            narrative_style=request.narrative_style,
            report_template=request.report_template,
            auto_organize=request.auto_organize,
            include_recommendations=request.include_recommendations,
            tenant_id=user.tenant_id,
        )

        report_repo.update(report_id, user.tenant_id, {
            "status": "completed",
            "html_content": html_content,
            "result": {
                "sections_count": len(analysis_results),
                "format": request.format,
            },
        })
    except Exception as e:
        report_repo.update(report_id, user.tenant_id, {
            "status": "failed",
            "error_message": str(e),
        })
        return CommonResult.error(500, f"报告生成失败: {e}")

    return CommonResult.success(data={"id": report_id})


class ReportPreviewRequest(BaseModel):
    """Request to preview report executive summary."""
    analysis_result_ids: List[str]
    narrative_style: str = "technical"
    report_template: str = "scientific"
    include_recommendations: bool = False


@router.post("/reports/preview", response_model=CommonResult[dict])
async def preview_report(
    request: ReportPreviewRequest,
    user: TokenPayload = Depends(get_current_user)
):
    """
    预览报告执行摘要

    Phase 2: Executive summary preview before generating full report
    """
    from app.services.analysis_service import AnalysisService

    service = get_analysis_service()

    try:
        # Load analysis results
        from app.repositories.analysis_result_repo import AnalysisResultRepository
        repo = AnalysisResultRepository()
        analyses = []
        for rid in request.analysis_result_ids:
            result = repo.get(rid, tenant_id=user.tenant_id)
            if result:
                analyses.append(result)

        if not analyses:
            return CommonResult.error(400, "未找到有效的分析结果")

        # Generate executive summary preview
        summary = await service.generate_executive_summary(
            title="报告预览",
            analysis_results=analyses,
            narrative_style=request.narrative_style,
            tenant_id=user.tenant_id,
        )

        # Generate suggestions based on template
        template_suggestions = {
            "scientific": ["添加统计显著性检验", "补充方法论细节", "增加参考文献"],
            "management": ["突出关键风险指标", "添加成本效益分析", "明确行动优先级"],
            "public": ["添加更多可视化图表", "简化专业术语", "增加案例故事"],
        }

        return CommonResult.success(data={
            "executive_summary": summary,
            "suggestions": template_suggestions.get(request.report_template, []),
            "analysis_count": len(analyses),
        })
    except Exception as e:
        return CommonResult.error(500, f"预览生成失败: {e}")


@router.get("/reports", response_model=CommonResult[List[ReportInfo]])
async def list_reports(
    user: TokenPayload = Depends(get_current_user)
):
    """列出当前用户的报告"""
    service = get_analysis_service()
    reports = service.list_reports(
        tenant_id=user.tenant_id,
        user_id=user.user_id
    )
    return CommonResult.success(data=reports)


@router.get("/reports/{report_id}", response_model=CommonResult[ReportDetail])
async def get_report(
    report_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """获取报告详情"""
    service = get_analysis_service()
    report = service.get_report(report_id, tenant_id=user.tenant_id)

    if not report:
        return CommonResult.error(ErrorCode.AI_ANALYSIS_ERROR, "报告不存在")

    return CommonResult.success(data=report)


@router.get("/reports/{report_id}/html")
async def get_report_html(
    report_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """
    获取报告HTML

    返回可直接渲染的HTML页面
    """
    service = get_analysis_service()
    report = service.get_report(report_id, tenant_id=user.tenant_id)

    if not report:
        return HTMLResponse(content="<h1>报告不存在</h1>", status_code=404)

    if not report.html_content:
        return HTMLResponse(content="<h1>报告尚未生成</h1>", status_code=400)

    return HTMLResponse(content=report.html_content)


@router.delete("/reports/{report_id}", response_model=CommonResult[bool])
async def delete_report(
    report_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """删除报告"""
    service = get_analysis_service()
    success = service.delete_report(report_id, tenant_id=user.tenant_id)

    if not success:
        return CommonResult.error(ErrorCode.AI_ANALYSIS_ERROR, "报告不存在")

    return CommonResult.success(data=True, msg="删除成功")


# ====== 分析结果持久化 ======

@router.get("/analysis-results", response_model=CommonResult[list])
async def list_analysis_results(
    datasource_id: Optional[str] = None,
    limit: int = Query(default=50, le=200),
    user: TokenPayload = Depends(get_current_user),
):
    """获取当前用户保存的BI分析结果列表"""
    from app.repositories.analysis_result_repo import AnalysisResultRepository
    repo = AnalysisResultRepository()
    # Note: ensure_columns() should be called at startup, not here
    if datasource_id:
        results = repo.list_by_datasource(user.tenant_id, datasource_id, limit=limit)
    else:
        results = repo.list_by_user(user.tenant_id, user.user_id, limit=limit)
    return CommonResult.success(data=results)


@router.get("/analysis-results/{result_id}", response_model=CommonResult[dict])
async def get_analysis_result(
    result_id: str,
    user: TokenPayload = Depends(get_current_user),
):
    """获取单个保存的BI分析结果详情"""
    from app.repositories.analysis_result_repo import AnalysisResultRepository
    repo = AnalysisResultRepository()
    result = repo.get(result_id, tenant_id=user.tenant_id)
    if not result:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="分析结果不存在")
    return CommonResult.success(data=result)


@router.delete("/analysis-results/{result_id}", response_model=CommonResult[bool])
async def delete_analysis_result(
    result_id: str,
    user: TokenPayload = Depends(get_current_user),
):
    """删除保存的BI分析结果"""
    from app.repositories.analysis_result_repo import AnalysisResultRepository
    repo = AnalysisResultRepository()
    success = repo.delete(result_id, tenant_id=user.tenant_id)
    if success:
        return CommonResult.success(data=True, msg="删除成功")
    return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="分析结果不存在")


# ====== Phase 1: Concepts ======

@router.get("/concepts", response_model=CommonResult[dict])
async def list_concepts():
    """列出预定义的分析概念"""
    from app.services.analysis_service import PREDEFINED_CONCEPTS
    return CommonResult.success(data=PREDEFINED_CONCEPTS)


# ====== Phase 1: Iterative Analysis (Refine, History, Thread) ======

class AnalysisSuggestRequest(BaseModel):
    """分析建议请求"""
    data_sample: Dict[str, Any] = Field(..., description="数据样本（前几条记录）")
    columns: List[str] = Field(..., description="列名列表")


@router.post("/analysis/suggest", response_model=CommonResult[list])
async def suggest_analyses(
    request: AnalysisSuggestRequest,
    user: TokenPayload = Depends(get_current_user),
):
    """
    根据数据特征智能推荐分析类型

    Phase 1: 智能分析建议
    """
    service = get_analysis_service()
    suggestions = await service.suggest_analyses(
        data_sample=request.data_sample,
        columns=request.columns
    )
    return CommonResult.success(data=suggestions)


@router.post("/analysis-results/{result_id}/refine", response_model=CommonResult[dict])
async def refine_analysis_result(
    result_id: str,
    request: RefinementRequest,
    user: TokenPayload = Depends(get_current_user),
):
    """
    优化已有分析结果（创建新版本）

    Phase 1: 迭代式分析优化
    """
    from app.repositories.analysis_result_repo import AnalysisResultRepository
    import uuid

    repo = AnalysisResultRepository()

    # 1. 获取原始分析
    original = repo.get(result_id, tenant_id=user.tenant_id)
    if not original:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="分析结果不存在")

    # 2. 确定线程ID
    thread_id = None
    if request.create_thread:
        thread_id = str(uuid.uuid4())
    elif original.get("analysis_thread_id"):
        thread_id = original["analysis_thread_id"]

    # 3. 创建优化后的新分析
    new_result_id = str(uuid.uuid4())

    # 合并参数
    new_question = request.new_question or original.get("question", "")
    new_context = request.additional_context or original.get("custom_context", "")
    new_style = request.output_style or original.get("output_style", "detailed")
    new_concepts = request.custom_concepts or original.get("custom_concepts", [])

    # 计算版本号
    version = original.get("version", 1) + 1

    new_result = repo.create(
        result_id=new_result_id,
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        datasource_id=original.get("datasource_id"),
        question=new_question,
        title=original.get("title"),
        sql_text=original.get("sql_text"),
        data_json=original.get("data"),
        viz_json=original.get("viz"),
        semantic_json=original.get("semantic"),
        sql_plan_json=original.get("sql_plan"),
        insights=original.get("insights"),
        followups=original.get("followups"),
        report_draft=original.get("report_draft"),
        skill_name=original.get("skill_name"),
        row_count=original.get("row_count"),
        latency_ms=original.get("latency_ms"),
        model_name=original.get("model_name"),
        status=original.get("status", "completed"),
        parent_id=result_id,
        version=version,
        refinement_notes=request.refinement_notes,
        analysis_thread_id=thread_id,
        custom_context=new_context,
        output_style=new_style,
        custom_concepts=new_concepts,
    )

    return CommonResult.success(
        data={
            "new_result_id": new_result_id,
            "parent_id": result_id,
            "version": version,
            "thread_id": thread_id,
            "message": "分析优化成功，已创建新版本"
        }
    )


@router.get("/analysis-results/{result_id}/history", response_model=CommonResult[list])
async def get_analysis_history(
    result_id: str,
    user: TokenPayload = Depends(get_current_user),
):
    """
    获取分析结果的版本历史

    Phase 1: 分析版本历史
    """
    from app.repositories.analysis_result_repo import AnalysisResultRepository

    repo = AnalysisResultRepository()
    history = repo.get_history(result_id, tenant_id=user.tenant_id)

    return CommonResult.success(data=history)


@router.get("/analysis-results/thread/{thread_id}", response_model=CommonResult[list])
async def get_analysis_thread(
    thread_id: str,
    user: TokenPayload = Depends(get_current_user),
):
    """
    获取分析线程中的所有分析结果

    Phase 1: 分析线程
    """
    from app.repositories.analysis_result_repo import AnalysisResultRepository

    repo = AnalysisResultRepository()
    analyses = repo.get_thread(thread_id, tenant_id=user.tenant_id)

    return CommonResult.success(data=analyses)
