"""
Agent API (Phase D)

Provides tool-calling agent endpoint with streaming support.
"""

import json
from typing import List, Optional
from pydantic import BaseModel, Field
from fastapi import APIRouter, Depends
from fastapi.responses import StreamingResponse

from app.core.auth import get_current_user, UserInfo
from app.core.response import CommonResult, ErrorCode
from app.core.logging import get_logger

logger = get_logger(__name__)

router = APIRouter(prefix="/agent", tags=["智能助手"])


class AgentRequest(BaseModel):
    """Agent request."""
    message: str = Field(..., min_length=1, max_length=4000, description="用户消息")
    datasource_id: Optional[str] = Field(None, alias="datasourceId", description="数据源ID")
    knowledge_base_id: Optional[str] = Field(None, alias="knowledgeBaseId", description="知识库ID")
    conversation_history: Optional[List[dict]] = Field(
        None, alias="conversationHistory", description="对话历史"
    )
    stream: bool = Field(False, description="是否流式响应")
    max_iterations: int = Field(6, alias="maxIterations", ge=1, le=10, description="最大推理步数")

    class Config:
        populate_by_name = True


class AgentStepOutput(BaseModel):
    """Single agent step in response."""
    step_type: str = Field(alias="stepType")
    content: str
    tool_name: Optional[str] = Field(None, alias="toolName")
    timestamp_ms: float = Field(alias="timestampMs")

    class Config:
        populate_by_name = True


class AgentResponseModel(BaseModel):
    """Agent response."""
    answer: str
    steps: List[AgentStepOutput]
    tools_used: List[str] = Field(alias="toolsUsed")
    total_iterations: int = Field(alias="totalIterations")
    total_time_ms: float = Field(alias="totalTimeMs")
    success: bool

    class Config:
        populate_by_name = True


@router.post("/chat", response_model=CommonResult[AgentResponseModel])
async def agent_chat(
    request: AgentRequest,
    user: UserInfo = Depends(get_current_user),
):
    """
    智能助手对话

    使用工具调用的 Agent 架构，自主决定调用哪些工具来回答用户问题。
    支持：知识库搜索、数据库查询、数据分析等。
    """
    from app.agent.agent_loop import AgentLoop, AgentConfig, AgentContext

    config = AgentConfig(max_iterations=request.max_iterations)
    agent = AgentLoop(config=config)

    context = AgentContext(
        tenant_id=user.tenant_id,
        user_id=user.user_id,
        datasource_id=request.datasource_id,
        knowledge_base_id=request.knowledge_base_id,
        conversation_history=request.conversation_history or [],
    )

    if request.stream:
        return StreamingResponse(
            _stream_agent(agent, request.message, context),
            media_type="text/event-stream",
            headers={
                "Cache-Control": "no-cache",
                "Connection": "keep-alive",
                "X-Accel-Buffering": "no",
            },
        )

    result = await agent.run(request.message, context)

    steps = [
        AgentStepOutput(
            stepType=s.step_type.value,
            content=s.content[:1000],
            toolName=s.tool_name,
            timestampMs=s.timestamp_ms,
        )
        for s in result.steps
    ]

    return CommonResult.success(data=AgentResponseModel(
        answer=result.answer,
        steps=steps,
        toolsUsed=result.tools_used,
        totalIterations=result.total_iterations,
        totalTimeMs=result.total_time_ms,
        success=result.success,
    ))


async def _stream_agent(agent, query: str, context):
    """Stream agent execution as SSE events."""
    async for event in agent.run_stream(query, context):
        yield f"data: {json.dumps(event, ensure_ascii=False, default=str)}\n\n"
    yield "data: [DONE]\n\n"


@router.get("/tools", response_model=CommonResult)
async def list_agent_tools(
    user: UserInfo = Depends(get_current_user),
):
    """列出所有可用的 Agent 工具。"""
    from app.agent.tools import get_tool_registry

    registry = get_tool_registry()
    tools = registry.list_tools()

    tool_list = [
        {
            "name": t.name,
            "description": t.description,
            "category": t.category.value,
            "parameters": [
                {
                    "name": p.name,
                    "type": p.type,
                    "description": p.description,
                    "required": p.required,
                }
                for p in t.parameters
            ],
        }
        for t in tools
    ]

    return CommonResult.success(data=tool_list)
