"""
Phase D: Agentic Architecture Tests

Tests tool registry, agent loop, tool call parsing, and API endpoint definitions.
"""

import json
import pytest
from unittest.mock import AsyncMock, MagicMock, patch

from app.agent.tools import (
    ToolDefinition,
    ToolParameter,
    ToolCategory,
    ToolRegistry,
    ToolResult,
    get_tool_registry,
    SEARCH_KB_TOOL,
    QUERY_DB_TOOL,
    ANALYZE_DATA_TOOL,
    LIST_DATASOURCES_TOOL,
    LIST_KB_TOOL,
)
from app.agent.agent_loop import (
    AgentLoop,
    AgentConfig,
    AgentContext,
    AgentResponse,
    AgentStep,
    AgentStepType,
)


class TestToolDefinition:
    """Test tool definition and schema generation."""

    def test_to_openai_function(self):
        tool = ToolDefinition(
            name="test_tool",
            description="A test tool",
            category=ToolCategory.UTILITY,
            parameters=[
                ToolParameter(name="query", type="string", description="Search query"),
                ToolParameter(name="limit", type="integer", description="Max results", required=False, default=10),
            ],
        )
        schema = tool.to_openai_function()

        assert schema["type"] == "function"
        assert schema["function"]["name"] == "test_tool"
        assert schema["function"]["description"] == "A test tool"
        assert "query" in schema["function"]["parameters"]["properties"]
        assert "limit" in schema["function"]["parameters"]["properties"]
        assert "query" in schema["function"]["parameters"]["required"]
        assert "limit" not in schema["function"]["parameters"]["required"]

    def test_enum_parameter(self):
        tool = ToolDefinition(
            name="chart",
            description="Generate chart",
            category=ToolCategory.ANALYSIS,
            parameters=[
                ToolParameter(
                    name="chart_type",
                    type="string",
                    description="Chart type",
                    enum=["bar", "line", "pie"],
                ),
            ],
        )
        schema = tool.to_openai_function()
        assert schema["function"]["parameters"]["properties"]["chart_type"]["enum"] == ["bar", "line", "pie"]

    def test_empty_parameters(self):
        tool = ToolDefinition(
            name="noop",
            description="No-op",
            category=ToolCategory.UTILITY,
            parameters=[],
        )
        schema = tool.to_openai_function()
        assert schema["function"]["parameters"]["properties"] == {}
        assert schema["function"]["parameters"]["required"] == []


class TestToolResult:
    """Test ToolResult serialization."""

    def test_success_result(self):
        r = ToolResult(tool_name="test", success=True, data={"count": 42})
        content = r.to_message_content()
        parsed = json.loads(content)
        assert parsed["count"] == 42

    def test_error_result(self):
        r = ToolResult(tool_name="test", success=False, error="Not found")
        content = r.to_message_content()
        parsed = json.loads(content)
        assert parsed["error"] == "Not found"


class TestToolRegistry:
    """Test tool registry operations."""

    def test_register_and_get(self):
        registry = ToolRegistry()
        tool = ToolDefinition(
            name="my_tool",
            description="My tool",
            category=ToolCategory.UTILITY,
            parameters=[],
        )
        registry.register(tool)

        assert registry.get("my_tool") is tool
        assert registry.get("nonexistent") is None

    def test_list_tools(self):
        registry = ToolRegistry()
        registry.register(ToolDefinition(name="a", description="A", category=ToolCategory.KNOWLEDGE, parameters=[]))
        registry.register(ToolDefinition(name="b", description="B", category=ToolCategory.DATABASE, parameters=[]))

        assert len(registry.list_tools()) == 2
        assert len(registry.list_tools(ToolCategory.KNOWLEDGE)) == 1
        assert len(registry.list_tools(ToolCategory.DATABASE)) == 1
        assert len(registry.list_tools(ToolCategory.ANALYSIS)) == 0

    def test_get_openai_tools(self):
        registry = ToolRegistry()
        registry.register(ToolDefinition(
            name="t1", description="T1", category=ToolCategory.UTILITY,
            parameters=[ToolParameter(name="q", type="string", description="Query")],
        ))
        tools = registry.get_openai_tools()
        assert len(tools) == 1
        assert tools[0]["function"]["name"] == "t1"

    @pytest.mark.asyncio
    async def test_execute_tool(self):
        async def handler(x: int = 0, **kwargs):
            return {"result": x * 2}

        registry = ToolRegistry()
        registry.register(ToolDefinition(
            name="double",
            description="Double a number",
            category=ToolCategory.UTILITY,
            parameters=[ToolParameter(name="x", type="integer", description="Number")],
            handler=handler,
        ))

        result = await registry.execute("double", {"x": 5})
        assert result.success is True
        assert result.data["result"] == 10

    @pytest.mark.asyncio
    async def test_execute_unknown_tool(self):
        registry = ToolRegistry()
        result = await registry.execute("nonexistent", {})
        assert result.success is False
        assert "not found" in result.error

    @pytest.mark.asyncio
    async def test_execute_failing_tool(self):
        async def failing(**kwargs):
            raise ValueError("Intentional failure")

        registry = ToolRegistry()
        registry.register(ToolDefinition(
            name="fail",
            description="Always fails",
            category=ToolCategory.UTILITY,
            parameters=[],
            handler=failing,
        ))

        result = await registry.execute("fail", {})
        assert result.success is False
        assert "Intentional failure" in result.error


class TestBuiltinTools:
    """Test that all built-in tools are properly defined."""

    def test_search_kb_tool(self):
        assert SEARCH_KB_TOOL.name == "search_knowledge_base"
        assert SEARCH_KB_TOOL.category == ToolCategory.KNOWLEDGE
        assert len(SEARCH_KB_TOOL.parameters) >= 2
        assert SEARCH_KB_TOOL.handler is not None

    def test_query_db_tool(self):
        assert QUERY_DB_TOOL.name == "query_database"
        assert QUERY_DB_TOOL.category == ToolCategory.DATABASE
        assert QUERY_DB_TOOL.handler is not None

    def test_analyze_data_tool(self):
        assert ANALYZE_DATA_TOOL.name == "analyze_data"
        assert ANALYZE_DATA_TOOL.category == ToolCategory.ANALYSIS
        assert ANALYZE_DATA_TOOL.handler is not None

    def test_list_datasources_tool(self):
        assert LIST_DATASOURCES_TOOL.name == "list_datasources"
        assert LIST_DATASOURCES_TOOL.category == ToolCategory.UTILITY

    def test_list_kb_tool(self):
        assert LIST_KB_TOOL.name == "list_knowledge_bases"
        assert LIST_KB_TOOL.category == ToolCategory.UTILITY

    def test_global_registry_has_all_tools(self):
        import app.agent.tools as mod
        mod._registry = None  # Reset singleton
        registry = get_tool_registry()
        tools = registry.list_tools()
        names = {t.name for t in tools}
        assert "search_knowledge_base" in names
        assert "query_database" in names
        assert "analyze_data" in names
        assert "list_datasources" in names
        assert "list_knowledge_bases" in names
        mod._registry = None  # Cleanup


class TestAgentLoop:
    """Test agent loop tool call parsing."""

    def test_parse_tool_calls_json_block(self):
        agent = AgentLoop()
        content = '```json\n{"tool_call": {"name": "query_database", "arguments": {"question": "植物数量", "datasource_id": "1"}}}\n```'
        calls = agent._parse_tool_calls(content)
        assert len(calls) == 1
        assert calls[0]["name"] == "query_database"
        assert calls[0]["arguments"]["question"] == "植物数量"

    def test_parse_tool_calls_direct_json(self):
        agent = AgentLoop()
        content = '{"name": "list_datasources", "arguments": {}}'
        calls = agent._parse_tool_calls(content)
        assert len(calls) == 1
        assert calls[0]["name"] == "list_datasources"

    def test_parse_tool_calls_function_call(self):
        agent = AgentLoop()
        content = '{"function_call": {"name": "search_knowledge_base", "arguments": {"query": "保护物种", "kb_id": "kb1"}}}'
        calls = agent._parse_tool_calls(content)
        assert len(calls) == 1
        assert calls[0]["name"] == "search_knowledge_base"

    def test_parse_tool_calls_no_tool(self):
        agent = AgentLoop()
        content = "根据查询结果，共有1234种植物记录。"
        calls = agent._parse_tool_calls(content)
        assert calls == []

    def test_parse_tool_calls_unknown_tool(self):
        agent = AgentLoop()
        content = '{"name": "nonexistent_tool", "arguments": {}}'
        calls = agent._parse_tool_calls(content)
        assert calls == []

    def test_parse_tool_calls_array_format(self):
        agent = AgentLoop()
        content = '[{"name": "list_datasources", "arguments": {}}]'
        calls = agent._parse_tool_calls(content)
        assert len(calls) == 1

    def test_parse_tool_calls_empty(self):
        agent = AgentLoop()
        assert agent._parse_tool_calls("") == []
        assert agent._parse_tool_calls(None) == []

    def test_agent_config_defaults(self):
        config = AgentConfig()
        assert config.max_iterations == 6
        assert config.temperature == 0.3
        assert config.max_tokens == 2048

    def test_agent_context_defaults(self):
        ctx = AgentContext()
        assert ctx.tenant_id == 1
        assert ctx.user_id == 0
        assert ctx.datasource_id is None
        assert ctx.conversation_history == []

    def test_agent_step_types(self):
        assert AgentStepType.THINK.value == "think"
        assert AgentStepType.TOOL_CALL.value == "tool_call"
        assert AgentStepType.TOOL_RESULT.value == "tool_result"
        assert AgentStepType.ANSWER.value == "answer"
        assert AgentStepType.ERROR.value == "error"

    def test_system_prompt_includes_tools(self):
        agent = AgentLoop()
        prompt = agent._build_system_prompt()
        assert "search_knowledge_base" in prompt
        assert "query_database" in prompt
        assert "analyze_data" in prompt
        assert "list_datasources" in prompt


class TestAgentResponse:
    """Test AgentResponse data class."""

    def test_defaults(self):
        r = AgentResponse(answer="test")
        assert r.answer == "test"
        assert r.steps == []
        assert r.tools_used == []
        assert r.total_iterations == 0
        assert r.success is True
        assert r.error is None

    def test_with_steps(self):
        r = AgentResponse(
            answer="结果是42",
            steps=[
                AgentStep(step_type=AgentStepType.TOOL_CALL, tool_name="query_database"),
                AgentStep(step_type=AgentStepType.ANSWER, content="结果是42"),
            ],
            tools_used=["query_database"],
            total_iterations=2,
            total_time_ms=1500.0,
        )
        assert len(r.steps) == 2
        assert r.tools_used == ["query_database"]
