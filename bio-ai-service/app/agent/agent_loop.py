"""
Agent Loop (Phase D)

Implements a tool-calling agent that autonomously orchestrates tools
to answer user queries. Uses the ReAct pattern:
  Observe → Think → Act → Observe → ... → Answer

Safety:
- Max iteration limit to prevent runaway loops
- Tenant isolation enforced per tool call
- Audit logging for each tool invocation
"""

import json
import time
from typing import Any, AsyncGenerator, Dict, List, Optional
from dataclasses import dataclass, field
from enum import Enum

from app.core.logging import get_logger
from app.core.config import settings
from app.agent.tools import ToolRegistry, ToolResult, get_tool_registry

logger = get_logger(__name__)


class AgentStepType(str, Enum):
    """Type of agent step."""
    THINK = "think"
    TOOL_CALL = "tool_call"
    TOOL_RESULT = "tool_result"
    ANSWER = "answer"
    ERROR = "error"


@dataclass
class AgentStep:
    """Single step in agent execution."""
    step_type: AgentStepType
    content: str = ""
    tool_name: Optional[str] = None
    tool_args: Optional[Dict[str, Any]] = None
    tool_result: Optional[ToolResult] = None
    timestamp_ms: float = 0.0


@dataclass
class AgentConfig:
    """Agent configuration."""
    max_iterations: int = 6
    temperature: float = 0.3
    max_tokens: int = 2048
    system_prompt: Optional[str] = None


@dataclass
class AgentContext:
    """Execution context for the agent."""
    tenant_id: int = 1
    user_id: int = 0
    datasource_id: Optional[str] = None
    knowledge_base_id: Optional[str] = None
    conversation_history: List[Dict[str, str]] = field(default_factory=list)


@dataclass
class AgentResponse:
    """Final agent response."""
    answer: str
    steps: List[AgentStep] = field(default_factory=list)
    total_iterations: int = 0
    total_time_ms: float = 0.0
    tools_used: List[str] = field(default_factory=list)
    success: bool = True
    error: Optional[str] = None


DEFAULT_SYSTEM_PROMPT = """你是一个生物多样性数据分析智能助手。你可以使用以下工具来回答用户的问题：

## 可用工具
{tool_descriptions}

## 工作流程
1. 分析用户问题，判断需要使用哪些工具
2. 调用合适的工具获取信息
3. 如果需要，可以连续调用多个工具（例如先查询数据库，再分析结果）
4. 基于获取的信息，给出完整、准确的回答

## 注意事项
- 如果用户询问数据库中的数据，使用 query_database 工具
- 如果用户询问知识性问题，使用 search_knowledge_base 工具
- 查询数据后，可以使用 analyze_data 工具提供深入分析
- 如果不确定可用的数据源或知识库，先使用 list_datasources 或 list_knowledge_bases
- 始终使用中文回答
- 回答应简洁、准确、有数据支撑
"""


class AgentLoop:
    """
    Tool-calling agent loop.
    
    Uses LLM with function calling to autonomously decide which tools
    to invoke and how to combine their results into an answer.
    """
    
    def __init__(
        self,
        config: Optional[AgentConfig] = None,
        registry: Optional[ToolRegistry] = None,
    ):
        self.config = config or AgentConfig()
        self.registry = registry or get_tool_registry()
    
    def _build_system_prompt(self) -> str:
        """Build system prompt with tool descriptions."""
        if self.config.system_prompt:
            return self.config.system_prompt
        
        tools = self.registry.list_tools()
        tool_desc_lines = []
        for t in tools:
            params = ", ".join(f"{p.name}: {p.type}" for p in t.parameters)
            tool_desc_lines.append(f"- **{t.name}**({params}): {t.description}")
        
        return DEFAULT_SYSTEM_PROMPT.format(
            tool_descriptions="\n".join(tool_desc_lines)
        )
    
    async def run(
        self,
        query: str,
        context: AgentContext,
    ) -> AgentResponse:
        """
        Run the agent loop to answer a user query.
        
        Args:
            query: User question
            context: Execution context with tenant/user/datasource info
            
        Returns:
            AgentResponse with answer and execution trace
        """
        from app.rag.llm import get_llm_manager
        
        start_time = time.perf_counter()
        steps: List[AgentStep] = []
        tools_used: List[str] = []
        
        llm = get_llm_manager()
        
        # Build messages
        system_prompt = self._build_system_prompt()
        messages: List[Dict[str, Any]] = [
            {"role": "system", "content": system_prompt},
        ]
        
        # Add conversation history (via ConversationMemory — sliding window + summary)
        from app.services.conversation_memory import get_conversation_memory
        memory = get_conversation_memory()
        if context.conversation_history:
            from app.models.chat import ChatMessage, MessageRole
            chat_msgs = []
            for msg in context.conversation_history:
                role = msg.get("role", "user")
                content = msg.get("content", "")
                try:
                    chat_msgs.append(ChatMessage(role=MessageRole(role), content=content))
                except ValueError:
                    chat_msgs.append(ChatMessage(role=MessageRole.USER, content=content))
            history_msgs = memory._select_history(
                history=chat_msgs,
                summary=None,
                budget=memory.config.max_history_tokens,
            )
            messages.extend(history_msgs)
        
        # Add current query
        messages.append({"role": "user", "content": query})
        
        # Get OpenAI-format tools
        openai_tools = self.registry.get_openai_tools()
        
        tool_context = {
            "tenant_id": context.tenant_id,
            "user_id": context.user_id,
        }
        
        for iteration in range(self.config.max_iterations):
            logger.info(f"Agent iteration {iteration + 1}/{self.config.max_iterations}")
            
            try:
                # Call LLM with tools
                response = await llm.generate_with_fallback(
                    messages=messages,
                    temperature=self.config.temperature,
                    max_tokens=self.config.max_tokens,
                    response_format=None,  # Don't force JSON - let tool calling work
                )
                
                content = response.content or ""
                
                # Check if LLM wants to call a tool (parse from content)
                tool_calls = self._parse_tool_calls(content)
                
                if not tool_calls:
                    # No tool calls — this is the final answer
                    steps.append(AgentStep(
                        step_type=AgentStepType.ANSWER,
                        content=content,
                        timestamp_ms=(time.perf_counter() - start_time) * 1000,
                    ))
                    
                    return AgentResponse(
                        answer=content,
                        steps=steps,
                        total_iterations=iteration + 1,
                        total_time_ms=(time.perf_counter() - start_time) * 1000,
                        tools_used=list(set(tools_used)),
                        success=True,
                    )
                
                # Execute tool calls
                for tc in tool_calls:
                    tool_name = tc["name"]
                    tool_args = tc["arguments"]
                    
                    # Inject context-specific defaults
                    if context.datasource_id and "datasource_id" in {p.name for p in (self.registry.get(tool_name) or ToolDefinition(name="", description="", category=ToolCategory.UTILITY, parameters=[])).parameters}:
                        tool_args.setdefault("datasource_id", context.datasource_id)
                    if context.knowledge_base_id and "kb_id" in {p.name for p in (self.registry.get(tool_name) or ToolDefinition(name="", description="", category=ToolCategory.UTILITY, parameters=[])).parameters}:
                        tool_args.setdefault("kb_id", context.knowledge_base_id)
                    
                    steps.append(AgentStep(
                        step_type=AgentStepType.TOOL_CALL,
                        content=f"Calling {tool_name}",
                        tool_name=tool_name,
                        tool_args=tool_args,
                        timestamp_ms=(time.perf_counter() - start_time) * 1000,
                    ))
                    
                    # Execute the tool
                    result = await self.registry.execute(
                        tool_name=tool_name,
                        arguments=tool_args,
                        context=tool_context,
                    )
                    
                    tools_used.append(tool_name)
                    
                    steps.append(AgentStep(
                        step_type=AgentStepType.TOOL_RESULT,
                        content=result.to_message_content()[:2000],
                        tool_name=tool_name,
                        tool_result=result,
                        timestamp_ms=(time.perf_counter() - start_time) * 1000,
                    ))
                    
                    # Add tool result to messages for next iteration
                    messages.append({"role": "assistant", "content": content})
                    messages.append({
                        "role": "user",
                        "content": f"[Tool Result: {tool_name}]\n{result.to_message_content()[:2000]}\n\n请基于以上工具结果继续回答用户问题。如果信息足够，直接给出最终回答（不要再调用工具）。",
                    })
                
            except Exception as e:
                logger.error(f"Agent iteration {iteration + 1} failed: {e}")
                steps.append(AgentStep(
                    step_type=AgentStepType.ERROR,
                    content=str(e),
                    timestamp_ms=(time.perf_counter() - start_time) * 1000,
                ))
                
                return AgentResponse(
                    answer=f"抱歉，处理您的问题时遇到了错误: {e}",
                    steps=steps,
                    total_iterations=iteration + 1,
                    total_time_ms=(time.perf_counter() - start_time) * 1000,
                    tools_used=list(set(tools_used)),
                    success=False,
                    error=str(e),
                )
        
        # Max iterations reached
        last_content = steps[-1].content if steps else "无法完成分析"
        return AgentResponse(
            answer=f"已达到最大分析步骤数({self.config.max_iterations})。基于已获取的信息:\n\n{last_content}",
            steps=steps,
            total_iterations=self.config.max_iterations,
            total_time_ms=(time.perf_counter() - start_time) * 1000,
            tools_used=list(set(tools_used)),
            success=True,
        )
    
    async def run_stream(
        self,
        query: str,
        context: AgentContext,
    ) -> AsyncGenerator[Dict[str, Any], None]:
        """
        Stream agent execution events.
        
        Yields SSE-formatted events for each step.
        """
        result = await self.run(query, context)
        
        # Yield steps as events
        for step in result.steps:
            yield {
                "event": step.step_type.value,
                "data": {
                    "content": step.content[:1000],
                    "tool_name": step.tool_name,
                    "timestamp_ms": step.timestamp_ms,
                },
            }
        
        # Yield final answer
        yield {
            "event": "done",
            "data": {
                "answer": result.answer,
                "tools_used": result.tools_used,
                "total_iterations": result.total_iterations,
                "total_time_ms": result.total_time_ms,
                "success": result.success,
            },
        }
    
    def _parse_tool_calls(self, content: str) -> List[Dict[str, Any]]:
        """
        Parse tool calls from LLM response content.
        
        Supports multiple formats:
        1. JSON block with tool_call/function_call structure
        2. Markdown-wrapped JSON
        3. Direct tool invocation pattern
        """
        if not content:
            return []
        
        # Try to find JSON tool call patterns
        # Pattern 1: {"tool_call": {"name": "...", "arguments": {...}}}
        # Pattern 2: {"function_call": {"name": "...", "arguments": {...}}}
        # Pattern 3: [{"name": "...", "arguments": {...}}]
        
        # Remove markdown code blocks
        import re
        json_blocks = re.findall(r'```(?:json)?\s*(\{.*?\})\s*```', content, re.DOTALL)
        
        for block in json_blocks:
            parsed = self._try_parse_tool_call(block)
            if parsed:
                return parsed
        
        # Try the whole content as JSON
        parsed = self._try_parse_tool_call(content.strip())
        if parsed:
            return parsed
        
        # Try to find inline JSON
        json_match = re.search(r'\{[^{}]*"(?:tool_call|function_call|name)"[^{}]*\}', content)
        if json_match:
            parsed = self._try_parse_tool_call(json_match.group())
            if parsed:
                return parsed
        
        return []
    
    def _try_parse_tool_call(self, text: str) -> Optional[List[Dict[str, Any]]]:
        """Try to parse text as a tool call."""
        try:
            data = json.loads(text)
        except (json.JSONDecodeError, TypeError):
            return None
        
        # Format: {"tool_call": {"name": "...", "arguments": {...}}}
        if isinstance(data, dict):
            tc = data.get("tool_call") or data.get("function_call")
            if isinstance(tc, dict) and "name" in tc:
                name = tc["name"]
                args = tc.get("arguments", {})
                if isinstance(args, str):
                    try:
                        args = json.loads(args)
                    except json.JSONDecodeError:
                        args = {}
                if self.registry.get(name):
                    return [{"name": name, "arguments": args}]
            
            # Format: {"name": "...", "arguments": {...}}
            if "name" in data and self.registry.get(data["name"]):
                args = data.get("arguments", {})
                if isinstance(args, str):
                    try:
                        args = json.loads(args)
                    except json.JSONDecodeError:
                        args = {}
                return [{"name": data["name"], "arguments": args}]
        
        # Format: [{"name": "...", "arguments": {...}}]
        if isinstance(data, list):
            calls = []
            for item in data:
                if isinstance(item, dict) and "name" in item and self.registry.get(item["name"]):
                    args = item.get("arguments", {})
                    if isinstance(args, str):
                        try:
                            args = json.loads(args)
                        except json.JSONDecodeError:
                            args = {}
                    calls.append({"name": item["name"], "arguments": args})
            if calls:
                return calls
        
        return None


# Singleton
_agent: Optional[AgentLoop] = None


def get_agent(config: Optional[AgentConfig] = None) -> AgentLoop:
    """Get or create agent singleton."""
    global _agent
    if _agent is None:
        _agent = AgentLoop(config=config)
    return _agent
