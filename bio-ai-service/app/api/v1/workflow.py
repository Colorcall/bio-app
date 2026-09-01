"""
工作流API

提供工作流CRUD、执行、状态查询等功能
"""

from typing import List, Optional, Dict, Any
from fastapi import APIRouter, Depends, HTTPException, Request
from pydantic import BaseModel, Field

from app.core.auth import get_current_user, UserInfo
from app.core.response import CommonResult, ErrorCode
from app.core.logging import get_logger
from app.workflow import (
    WorkflowEngine,
    get_workflow_engine,
    WorkflowDefinition,
    WorkflowExecution,
    WorkflowStatus,
    ExecutionStatus,
    WorkflowNode,
    WorkflowEdge
)
from app.workflow.models import (
    WorkflowCreateRequest,
    WorkflowUpdateRequest,
    WorkflowExecuteRequest,
    HumanConfirmRequest,
    WorkflowExecutionSummary
)
from app.workflow.tools import get_tool_registry, ToolDefinition
from app.workflow.templates import get_workflow_templates

logger = get_logger(__name__)

router = APIRouter(prefix="/workflow", tags=["工作流"])


# ========== 工作流定义API (基础路由) ==========

@router.post("", response_model=CommonResult[WorkflowDefinition])
async def create_workflow(
    request: WorkflowCreateRequest,
    user: UserInfo = Depends(get_current_user)
):
    """
    创建工作流
    
    创建新的工作流定义
    """
    engine = get_workflow_engine()
    
    workflow = WorkflowDefinition(
        tenant_id=user.tenant_id,
        name=request.name,
        description=request.description,
        nodes=request.nodes,
        edges=request.edges,
        input_schema=request.input_schema,
        status=WorkflowStatus.DRAFT
    )
    
    engine.save_workflow(workflow)
    logger.info(f"User {user.user_id} created workflow: {workflow.id}")
    
    return CommonResult.success(data=workflow, msg="工作流创建成功")


@router.get("", response_model=CommonResult[List[WorkflowDefinition]])
async def list_workflows(
    status: Optional[WorkflowStatus] = None,
    user: UserInfo = Depends(get_current_user)
):
    """
    获取工作流列表
    
    获取当前租户的所有工作流
    """
    engine = get_workflow_engine()
    workflows = engine.list_workflows(user.tenant_id)
    
    if status:
        workflows = [wf for wf in workflows if wf.status == status]
    
    return CommonResult.success(data=workflows)


@router.get("/executions", response_model=CommonResult[List[WorkflowExecutionSummary]])
async def list_executions(
    workflow_id: Optional[str] = None,
    status: Optional[ExecutionStatus] = None,
    limit: int = 50,
    user: UserInfo = Depends(get_current_user)
):
    """
    获取执行记录列表
    """
    engine = get_workflow_engine()
    
    executions = engine.list_executions(
        tenant_id=user.tenant_id,
        workflow_id=workflow_id,
        status=status,
        limit=limit
    )
    
    # 转换为摘要格式
    summaries = [
        WorkflowExecutionSummary(
            id=e.id,
            workflow_id=e.workflow_id,
            workflow_name=e.workflow_name,
            status=e.status,
            started_at=e.started_at,
            completed_at=e.completed_at,
            duration_ms=e.duration_ms,
            node_count=len(e.node_executions),
            error=e.error
        )
        for e in executions
    ]
    
    return CommonResult.success(data=summaries)


@router.get("/executions/{execution_id}", response_model=CommonResult[WorkflowExecution])
async def get_execution(
    execution_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """
    获取执行详情
    """
    engine = get_workflow_engine()
    execution = engine.get_execution(execution_id, user.tenant_id)
    
    if not execution:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="执行记录不存在")
    
    return CommonResult.success(data=execution)


@router.post("/executions/{execution_id}/confirm", response_model=CommonResult[bool])
async def human_confirm(
    execution_id: str,
    request: HumanConfirmRequest,
    user: UserInfo = Depends(get_current_user)
):
    """
    人工确认
    
    处理人工确认节点的响应
    """
    engine = get_workflow_engine()
    
    success = await engine.handle_human_confirmation(
        execution_id=execution_id,
        node_id=request.node_id,
        action=request.action,
        data=request.data
    )
    
    if not success:
        return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg="确认失败，执行记录不存在或状态不正确")
    
    logger.info(f"User {user.user_id} confirmed node {request.node_id} with action {request.action}")
    return CommonResult.success(data=True, msg="确认成功")


@router.post("/executions/{execution_id}/cancel", response_model=CommonResult[bool])
async def cancel_execution(
    execution_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """
    取消执行
    """
    engine = get_workflow_engine()
    execution = engine.get_execution(execution_id, user.tenant_id)
    
    if not execution:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="执行记录不存在")
    
    if execution.status not in [ExecutionStatus.PENDING, ExecutionStatus.RUNNING, ExecutionStatus.WAITING]:
        return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg="当前状态无法取消")
    
    execution.status = ExecutionStatus.CANCELLED
    execution.error = "用户取消"
    
    return CommonResult.success(data=True, msg="已取消执行")


# ========== 工具API ==========

@router.get("/tools", response_model=CommonResult[List[Dict[str, Any]]])
async def list_tools(
    category: Optional[str] = None,
    user: UserInfo = Depends(get_current_user)
):
    """
    获取可用工具列表
    """
    registry = get_tool_registry()
    
    if category:
        tools = registry.list_by_category(category)
    else:
        tools = registry.list_tools()
    
    # 转换为字典格式
    tool_list = [
        {
            "name": t.name,
            "description": t.description,
            "category": t.category,
            "parameters": [
                {
                    "name": p.name,
                    "type": p.type,
                    "description": p.description,
                    "required": p.required,
                    "default": p.default
                }
                for p in t.parameters
            ]
        }
        for t in tools
    ]
    
    return CommonResult.success(data=tool_list)


# ========== 模板API ==========

@router.get("/templates", response_model=CommonResult[List[Dict[str, Any]]])
async def list_templates(
    user: UserInfo = Depends(get_current_user)
):
    """
    获取工作流模板列表
    """
    templates = get_workflow_templates()
    template_list = templates.list_templates()
    
    return CommonResult.success(data=template_list)


# ========== Template Marketplace API (Phase 4 Task 4.4) ==========

@router.get("/templates/{template_id}/export", response_model=CommonResult[Dict[str, Any]])
async def export_template(
    template_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """
    导出工作流模板为JSON

    Returns a portable JSON bundle that can be imported into any tenant.
    """
    from app.workflow.marketplace import export_workflow

    templates = get_workflow_templates()
    workflow = templates.get_template(template_id, user.tenant_id)

    if not workflow:
        # Also try saved workflows
        engine = get_workflow_engine()
        workflow = engine.get_workflow(template_id, user.tenant_id)

    if not workflow:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="模板或工作流不存在")

    bundle = export_workflow(workflow)
    logger.info(f"User {user.user_id} exported template/workflow: {template_id}")
    return CommonResult.success(data=bundle, msg="导出成功")


@router.post("/templates/import", response_model=CommonResult[WorkflowDefinition])
async def import_template(
    bundle: Dict[str, Any],
    name: Optional[str] = None,
    user: UserInfo = Depends(get_current_user)
):
    """
    导入工作流模板JSON

    Accepts a portable JSON bundle and creates a new DRAFT workflow.
    """
    from app.workflow.marketplace import import_workflow, validate_bundle

    errors = validate_bundle(bundle)
    if errors:
        return CommonResult.error(
            code=ErrorCode.BAD_REQUEST,
            msg=f"无效的模板格式: {'; '.join(errors)}"
        )

    try:
        workflow = import_workflow(bundle, tenant_id=user.tenant_id, name_override=name)
    except ValueError as e:
        return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg=str(e))

    engine = get_workflow_engine()
    engine.save_workflow(workflow)

    logger.info(f"User {user.user_id} imported template as workflow: {workflow.id}")
    return CommonResult.success(data=workflow, msg="导入成功")


@router.post("/templates/{template_id}/use", response_model=CommonResult[WorkflowDefinition])
async def use_template(
    template_id: str,
    name: Optional[str] = None,
    user: UserInfo = Depends(get_current_user)
):
    """
    使用模板创建工作流
    
    基于模板创建新的工作流
    """
    templates = get_workflow_templates()
    workflow = templates.get_template(template_id, user.tenant_id)
    
    if not workflow:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="模板不存在")
    
    # 自定义名称
    if name:
        workflow.name = name
    
    # 保存工作流
    engine = get_workflow_engine()
    engine.save_workflow(workflow)
    
    logger.info(f"User {user.user_id} created workflow from template: {template_id}")
    return CommonResult.success(data=workflow, msg="工作流创建成功")


# ========== 示例工作流API ==========

class ExampleInfo(BaseModel):
    """Example workflow info"""
    id: str = Field(..., description="示例ID")
    name: str = Field(..., description="示例名称")
    description: str = Field(..., description="示例描述")
    node_count: int = Field(..., alias="nodeCount", description="节点数量")
    has_condition: bool = Field(False, alias="hasCondition", description="包含条件分支")
    has_human_review: bool = Field(False, alias="hasHumanReview", description="包含人工审核")
    
    model_config = {"populate_by_name": True, "by_alias": True}


@router.get("/examples/list", response_model=CommonResult[List[ExampleInfo]])
async def list_examples(
    request: Request
):
    """
    获取示例工作流列表
    
    返回可用的示例工作流，方便用户学习和快速开始
    示例为静态数据，不需要认证
    """
    from app.workflow.examples import get_example_workflows
    from app.workflow.models import NodeType
    
    # 从请求头获取tenant_id，默认为1
    tenant_id = int(request.headers.get("tenant-id", "1"))
    examples = get_example_workflows(tenant_id)
    
    result = []
    example_ids = ["simple_qa", "knowledge_search", "data_analysis"]
    
    for i, wf in enumerate(examples):
        has_condition = any(n.type == NodeType.CONDITION for n in wf.nodes)
        has_human = any(n.type == NodeType.HUMAN for n in wf.nodes)
        
        result.append(ExampleInfo(
            id=example_ids[i],
            name=wf.name,
            description=wf.description or "",
            node_count=len(wf.nodes),
            has_condition=has_condition,
            has_human_review=has_human,
        ))
    
    return CommonResult.success(data=result)


@router.get("/examples/default", response_model=CommonResult[WorkflowDefinition])
async def get_default_example(
    user: UserInfo = Depends(get_current_user)
):
    """
    获取默认示例工作流
    
    返回「简单问答」示例，这是学习工作流的最佳起点
    """
    from app.workflow.examples import get_default_example as get_default
    
    workflow = get_default(user.tenant_id)
    return CommonResult.success(data=workflow)


@router.post("/examples/{example_id}/create", response_model=CommonResult[WorkflowDefinition])
async def create_from_example(
    example_id: str,
    name: Optional[str] = None,
    user: UserInfo = Depends(get_current_user)
):
    """
    从示例创建工作流
    
    基于示例模板创建新的工作流（保存到数据库）
    
    可用示例:
    - simple_qa: 简单问答
    - knowledge_search: 知识库搜索  
    - data_analysis: 数据分析
    """
    from app.workflow.examples import get_example_by_name
    
    workflow = get_example_by_name(user.tenant_id, example_id)
    
    if not workflow:
        return CommonResult.error(
            code=ErrorCode.NOT_FOUND,
            msg=f"示例不存在: {example_id}。可用示例: simple_qa, knowledge_search, data_analysis"
        )
    
    if name:
        workflow.name = name
    
    engine = get_workflow_engine()
    engine.save_workflow(workflow)
    
    logger.info(f"User {user.user_id} created workflow from example: {example_id} -> {workflow.id}")
    return CommonResult.success(data=workflow, msg=f"从示例「{workflow.name}」创建成功")


# ========== 工作流定义API (带ID路由，必须放在最后避免路径冲突) ==========

@router.get("/{workflow_id}", response_model=CommonResult[WorkflowDefinition])
async def get_workflow(
    workflow_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """
    获取工作流详情
    """
    engine = get_workflow_engine()
    workflow = engine.get_workflow(workflow_id, user.tenant_id)
    
    if not workflow:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="工作流不存在")
    
    return CommonResult.success(data=workflow)


@router.put("/{workflow_id}", response_model=CommonResult[WorkflowDefinition])
async def update_workflow(
    workflow_id: str,
    request: WorkflowUpdateRequest,
    user: UserInfo = Depends(get_current_user)
):
    """
    更新工作流
    """
    engine = get_workflow_engine()
    workflow = engine.get_workflow(workflow_id, user.tenant_id)
    
    if not workflow:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="工作流不存在")
    
    update_data = request.model_dump(exclude_unset=True)
    for key, value in update_data.items():
        if value is not None:
            setattr(workflow, key, value)
    
    workflow.version += 1
    from datetime import datetime
    workflow.updated_at = datetime.now()
    
    engine.save_workflow(workflow)
    logger.info(f"User {user.user_id} updated workflow: {workflow_id}")
    
    return CommonResult.success(data=workflow, msg="工作流更新成功")


@router.delete("/{workflow_id}", response_model=CommonResult[bool])
async def delete_workflow(
    workflow_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """
    删除工作流
    """
    engine = get_workflow_engine()
    
    deleted = engine.delete_workflow(workflow_id, user.tenant_id)
    
    if not deleted:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="工作流不存在")
    
    logger.info(f"User {user.user_id} deleted workflow: {workflow_id}")
    return CommonResult.success(data=True, msg="工作流删除成功")


@router.post("/{workflow_id}/activate", response_model=CommonResult[WorkflowDefinition])
async def activate_workflow(
    workflow_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """
    激活工作流
    """
    engine = get_workflow_engine()
    workflow = engine.get_workflow(workflow_id, user.tenant_id)
    
    if not workflow:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="工作流不存在")
    
    workflow.status = WorkflowStatus.ACTIVE
    engine.save_workflow(workflow)
    
    return CommonResult.success(data=workflow, msg="工作流已激活")


@router.post("/{workflow_id}/disable", response_model=CommonResult[WorkflowDefinition])
async def disable_workflow(
    workflow_id: str,
    user: UserInfo = Depends(get_current_user)
):
    """
    禁用工作流
    """
    engine = get_workflow_engine()
    workflow = engine.get_workflow(workflow_id, user.tenant_id)
    
    if not workflow:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="工作流不存在")
    
    workflow.status = WorkflowStatus.DISABLED
    engine.save_workflow(workflow)
    
    return CommonResult.success(data=workflow, msg="工作流已禁用")


@router.post("/{workflow_id}/execute", response_model=CommonResult[WorkflowExecution])
async def execute_workflow(
    workflow_id: str,
    request: WorkflowExecuteRequest,
    user: UserInfo = Depends(get_current_user)
):
    """
    执行工作流
    """
    engine = get_workflow_engine()
    workflow = engine.get_workflow(workflow_id, user.tenant_id)
    
    if not workflow:
        return CommonResult.error(code=ErrorCode.NOT_FOUND, msg="工作流不存在")
    
    if workflow.status != WorkflowStatus.ACTIVE:
        return CommonResult.error(code=ErrorCode.BAD_REQUEST, msg="工作流未激活，无法执行")
    
    try:
        execution = await engine.execute(
            workflow=workflow,
            input_data=request.input_data,
            user_id=user.user_id,
            async_mode=request.async_mode
        )
        
        logger.info(f"User {user.user_id} executed workflow: {workflow_id}, execution: {execution.id}")
        return CommonResult.success(data=execution, msg="工作流执行已启动" if request.async_mode else "工作流执行完成")
        
    except Exception as e:
        logger.error(f"Workflow execution failed: {e}")
        return CommonResult.error(code=ErrorCode.INTERNAL_ERROR, msg=f"工作流执行失败: {str(e)}")
