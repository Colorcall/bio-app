"""
Report Templates API

Provides CRUD operations for report templates and report generation from templates.
"""

import uuid
from datetime import datetime
from typing import List, Optional, Dict, Any

from fastapi import APIRouter, Depends, HTTPException

from app.core.auth import get_current_user, TokenPayload
from app.core.response import CommonResult, ErrorCode
from app.core.logging import get_logger
from app.models.report_template import (
    ReportTemplate, ReportTemplateCreate, ReportTemplateUpdate,
    ReportTemplateInfo, GenerateFromTemplateRequest,
    TemplateCategory, SectionType, ReportSection,
    SYSTEM_TEMPLATES
)
from app.models.analysis import ReportDetail, ReportStatus, AnalysisResult

router = APIRouter(prefix="/report-templates", tags=["报告模板"])
logger = get_logger(__name__)

# In-memory storage (can be replaced with database)
_templates: Dict[str, Dict[str, Any]] = {}
_initialized = False


def _init_system_templates():
    """Initialize system templates"""
    global _initialized
    if _initialized:
        return
    
    now = datetime.now()
    for tpl in SYSTEM_TEMPLATES:
        template_id = tpl["id"]
        _templates[template_id] = {
            "id": template_id,
            "name": tpl["name"],
            "description": tpl["description"],
            "category": tpl["category"],
            "tenant_id": 0,  # System templates belong to tenant 0
            "created_by": 0,
            "is_system": True,
            "sections": tpl["sections"],
            "variables": tpl["variables"],
            "created_at": now,
            "updated_at": now
        }
    _initialized = True


@router.get("", response_model=CommonResult[List[ReportTemplateInfo]])
async def list_templates(
    category: Optional[TemplateCategory] = None,
    include_system: bool = True,
    user: TokenPayload = Depends(get_current_user)
):
    """
    列出报告模板
    
    返回当前租户可用的模板列表，包括系统预设模板
    """
    _init_system_templates()
    
    result = []
    for tpl_data in _templates.values():
        # Filter by tenant (own templates + system templates)
        if tpl_data["tenant_id"] != user.tenant_id and tpl_data["tenant_id"] != 0:
            continue
        
        # Filter by system flag
        if not include_system and tpl_data["is_system"]:
            continue
        
        # Filter by category
        if category and tpl_data["category"] != category:
            continue
        
        result.append(ReportTemplateInfo(
            id=tpl_data["id"],
            name=tpl_data["name"],
            description=tpl_data.get("description"),
            category=tpl_data["category"],
            tenantId=tpl_data["tenant_id"],
            isSystem=tpl_data["is_system"],
            sectionCount=len(tpl_data.get("sections", [])),
            createdAt=tpl_data["created_at"]
        ))
    
    # Sort: system templates first, then by created_at desc
    result.sort(key=lambda x: (not x.is_system, x.created_at), reverse=True)
    
    return CommonResult.success(data=result)


@router.post("", response_model=CommonResult[ReportTemplate])
async def create_template(
    request: ReportTemplateCreate,
    user: TokenPayload = Depends(get_current_user)
):
    """
    创建报告模板
    """
    _init_system_templates()
    
    template_id = f"tpl_{uuid.uuid4().hex[:12]}"
    now = datetime.now()
    
    # Convert sections to dict format
    sections = [s.model_dump() for s in request.sections]
    variables = [v.model_dump() for v in request.variables]
    
    template_data = {
        "id": template_id,
        "name": request.name,
        "description": request.description,
        "category": request.category,
        "tenant_id": user.tenant_id,
        "created_by": user.user_id,
        "is_system": False,
        "sections": sections,
        "variables": variables,
        "created_at": now,
        "updated_at": now
    }
    
    _templates[template_id] = template_data
    
    logger.info(f"Created template {template_id} for tenant {user.tenant_id}")
    
    return CommonResult.success(data=ReportTemplate(
        id=template_id,
        name=request.name,
        description=request.description,
        category=request.category,
        tenantId=user.tenant_id,
        createdBy=user.user_id,
        isSystem=False,
        sections=request.sections,
        variables=request.variables,
        createdAt=now,
        updatedAt=now
    ))


@router.get("/{template_id}", response_model=CommonResult[ReportTemplate])
async def get_template(
    template_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """
    获取模板详情
    """
    _init_system_templates()
    
    template_data = _templates.get(template_id)
    if not template_data:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="模板不存在")
    
    # Check access (own templates + system templates)
    if template_data["tenant_id"] != user.tenant_id and template_data["tenant_id"] != 0:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="模板不存在")
    
    # Convert sections back to model
    sections = [ReportSection(**s) for s in template_data.get("sections", [])]
    
    return CommonResult.success(data=ReportTemplate(
        id=template_data["id"],
        name=template_data["name"],
        description=template_data.get("description"),
        category=template_data["category"],
        tenantId=template_data["tenant_id"],
        createdBy=template_data["created_by"],
        isSystem=template_data["is_system"],
        sections=sections,
        variables=template_data.get("variables", []),
        createdAt=template_data["created_at"],
        updatedAt=template_data["updated_at"]
    ))


@router.put("/{template_id}", response_model=CommonResult[ReportTemplate])
async def update_template(
    template_id: str,
    request: ReportTemplateUpdate,
    user: TokenPayload = Depends(get_current_user)
):
    """
    更新报告模板
    
    注：系统预设模板不可修改
    """
    _init_system_templates()
    
    template_data = _templates.get(template_id)
    if not template_data:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="模板不存在")
    
    # Check ownership
    if template_data["tenant_id"] != user.tenant_id:
        return CommonResult.error(code=ErrorCode.FORBIDDEN, msg="无权修改此模板")
    
    # System templates cannot be modified
    if template_data["is_system"]:
        return CommonResult.error(code=ErrorCode.FORBIDDEN, msg="系统预设模板不可修改")
    
    # Update fields
    if request.name is not None:
        template_data["name"] = request.name
    if request.description is not None:
        template_data["description"] = request.description
    if request.category is not None:
        template_data["category"] = request.category
    if request.sections is not None:
        template_data["sections"] = [s.model_dump() for s in request.sections]
    if request.variables is not None:
        template_data["variables"] = [v.model_dump() for v in request.variables]
    
    template_data["updated_at"] = datetime.now()
    
    logger.info(f"Updated template {template_id}")
    
    sections = [ReportSection(**s) for s in template_data.get("sections", [])]
    
    return CommonResult.success(data=ReportTemplate(
        id=template_data["id"],
        name=template_data["name"],
        description=template_data.get("description"),
        category=template_data["category"],
        tenantId=template_data["tenant_id"],
        createdBy=template_data["created_by"],
        isSystem=template_data["is_system"],
        sections=sections,
        variables=template_data.get("variables", []),
        createdAt=template_data["created_at"],
        updatedAt=template_data["updated_at"]
    ))


@router.delete("/{template_id}", response_model=CommonResult[bool])
async def delete_template(
    template_id: str,
    user: TokenPayload = Depends(get_current_user)
):
    """
    删除报告模板
    
    注：系统预设模板不可删除
    """
    _init_system_templates()
    
    template_data = _templates.get(template_id)
    if not template_data:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="模板不存在")
    
    # Check ownership
    if template_data["tenant_id"] != user.tenant_id:
        return CommonResult.error(code=ErrorCode.FORBIDDEN, msg="无权删除此模板")
    
    # System templates cannot be deleted
    if template_data["is_system"]:
        return CommonResult.error(code=ErrorCode.FORBIDDEN, msg="系统预设模板不可删除")
    
    del _templates[template_id]
    
    logger.info(f"Deleted template {template_id}")
    
    return CommonResult.success(data=True, msg="删除成功")


@router.post("/{template_id}/generate", response_model=CommonResult[ReportDetail])
async def generate_from_template(
    template_id: str,
    request: GenerateFromTemplateRequest,
    user: TokenPayload = Depends(get_current_user)
):
    """
    基于模板生成报告
    
    使用指定模板和变量值生成分析报告
    """
    _init_system_templates()
    
    template_data = _templates.get(template_id)
    if not template_data:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="模板不存在")
    
    # Check access
    if template_data["tenant_id"] != user.tenant_id and template_data["tenant_id"] != 0:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="模板不存在")
    
    # Generate report
    report_id = f"rpt_{uuid.uuid4().hex[:12]}"
    now = datetime.now()
    
    # Process sections
    sections = template_data.get("sections", [])
    insights = []
    charts = []
    summary_parts = []
    
    for section in sections:
        section_type = section.get("type", SectionType.TEXT)
        section_title = section.get("title", "")
        
        if section_type == SectionType.AI_INSIGHT:
            # Simulate AI insight generation
            prompt = section.get("ai_prompt", "")
            insight_text = f"[{section_title}] 基于模板 '{template_data['name']}' 生成的分析内容。"
            insights.append(insight_text)
            summary_parts.append(f"### {section_title}\n{insight_text}")
        
        elif section_type == SectionType.KPI:
            # Simulate KPI section
            summary_parts.append(f"### {section_title}\n📊 关键指标展示区域")
        
        elif section_type == SectionType.CHART:
            # Simulate chart section
            chart_config = section.get("chart_config", {})
            chart_title = chart_config.get("title", section_title)
            charts.append({
                "chart_type": chart_config.get("chart_type", "bar"),
                "title": chart_title,
                "data": {"labels": ["A", "B", "C"], "values": [10, 20, 30]}
            })
            summary_parts.append(f"### {section_title}\n📈 图表: {chart_title}")
        
        elif section_type == SectionType.TABLE:
            # Simulate table section
            summary_parts.append(f"### {section_title}\n📋 数据表格展示区域")
        
        elif section_type == SectionType.TEXT:
            content = section.get("content_template", "")
            # Simple variable substitution
            for var_name, var_value in request.variables.items():
                content = content.replace(f"{{{{{var_name}}}}}", str(var_value))
            summary_parts.append(f"### {section_title}\n{content}")
    
    # Build report
    report_title = request.title or f"{template_data['name']} - {now.strftime('%Y-%m-%d')}"
    
    result = AnalysisResult(
        summary=f"基于模板 '{template_data['name']}' 生成的分析报告",
        insights=insights or ["报告生成完成"],
        recommendations=["建议1: 持续监测数据变化", "建议2: 关注异常指标"],
        charts=charts,
        raw_data={"template_id": template_id, "variables": request.variables}
    )
    
    html_content = f"""
    <html>
    <head><title>{report_title}</title>
    <style>
        body {{ font-family: Arial, sans-serif; padding: 20px; max-width: 900px; margin: 0 auto; }}
        h1 {{ color: #333; border-bottom: 2px solid #4CAF50; padding-bottom: 10px; }}
        h3 {{ color: #666; margin-top: 30px; }}
        .meta {{ color: #999; font-size: 0.9em; }}
    </style>
    </head>
    <body>
        <h1>{report_title}</h1>
        <p class="meta">生成时间: {now.strftime('%Y-%m-%d %H:%M:%S')} | 模板: {template_data['name']}</p>
        {''.join(f'<div>{part}</div>' for part in summary_parts)}
    </body>
    </html>
    """
    
    report = ReportDetail(
        id=report_id,
        title=report_title,
        analysis_type="custom",
        status=ReportStatus.COMPLETED,
        result=result,
        html_content=html_content,
        created_at=now,
        completed_at=now
    )
    
    logger.info(f"Generated report {report_id} from template {template_id}")
    
    return CommonResult.success(data=report)


@router.get("/categories/list", response_model=CommonResult[List[dict]])
async def list_categories(
    user: TokenPayload = Depends(get_current_user)
):
    """
    获取模板分类列表
    """
    categories = [
        {"value": TemplateCategory.BIODIVERSITY, "label": "生物多样性"},
        {"value": TemplateCategory.CONSERVATION, "label": "保护状况"},
        {"value": TemplateCategory.INVENTORY, "label": "物种清单"},
        {"value": TemplateCategory.MONITORING, "label": "监测报告"},
        {"value": TemplateCategory.CUSTOM, "label": "自定义"},
    ]
    return CommonResult.success(data=categories)
