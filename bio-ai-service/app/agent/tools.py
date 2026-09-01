"""
Tool Registry for Agent (Phase D)

Defines tools with OpenAI function-calling schemas that the agent can invoke.
Each tool respects tenant isolation, rate limits, and audit logging.
"""

import time
import json
from typing import Any, Callable, Dict, List, Optional, Awaitable
from dataclasses import dataclass, field
from enum import Enum

from app.core.logging import get_logger

logger = get_logger(__name__)


class ToolCategory(str, Enum):
    """Tool categories."""
    KNOWLEDGE = "knowledge"
    DATABASE = "database"
    ANALYSIS = "analysis"
    UTILITY = "utility"


@dataclass
class ToolParameter:
    """Single tool parameter definition."""
    name: str
    type: str  # string, integer, number, boolean, array
    description: str
    required: bool = True
    default: Any = None
    enum: Optional[List[str]] = None


@dataclass
class ToolDefinition:
    """
    Tool definition with OpenAI function-calling schema.
    
    Each tool has:
    - A unique name
    - Description for the LLM
    - Parameter schema
    - An async handler function
    """
    name: str
    description: str
    category: ToolCategory
    parameters: List[ToolParameter]
    handler: Optional[Callable[..., Awaitable[Dict[str, Any]]]] = None
    requires_datasource: bool = False
    requires_knowledge_base: bool = False
    
    def to_openai_function(self) -> Dict[str, Any]:
        """Convert to OpenAI function-calling format."""
        properties = {}
        required = []
        
        for param in self.parameters:
            prop: Dict[str, Any] = {
                "type": param.type,
                "description": param.description,
            }
            if param.enum:
                prop["enum"] = param.enum
            if param.default is not None:
                prop["default"] = param.default
            
            properties[param.name] = prop
            if param.required:
                required.append(param.name)
        
        return {
            "type": "function",
            "function": {
                "name": self.name,
                "description": self.description,
                "parameters": {
                    "type": "object",
                    "properties": properties,
                    "required": required,
                },
            },
        }


@dataclass
class ToolResult:
    """Result of a tool invocation."""
    tool_name: str
    success: bool
    data: Any = None
    error: Optional[str] = None
    execution_time_ms: float = 0.0
    
    def to_message_content(self) -> str:
        """Format as string for LLM consumption."""
        if not self.success:
            return json.dumps({"error": self.error}, ensure_ascii=False)
        return json.dumps(self.data, ensure_ascii=False, default=str)


class ToolRegistry:
    """
    Registry of all available agent tools.
    
    Supports:
    - Registering tools with handlers
    - Generating OpenAI function schemas
    - Executing tools by name with argument validation
    """
    
    def __init__(self):
        self._tools: Dict[str, ToolDefinition] = {}
    
    def register(self, tool: ToolDefinition) -> None:
        """Register a tool."""
        self._tools[tool.name] = tool
        logger.info(f"Registered tool: {tool.name} ({tool.category.value})")
    
    def get(self, name: str) -> Optional[ToolDefinition]:
        """Get tool by name."""
        return self._tools.get(name)
    
    def list_tools(self, category: Optional[ToolCategory] = None) -> List[ToolDefinition]:
        """List all registered tools, optionally filtered by category."""
        tools = list(self._tools.values())
        if category:
            tools = [t for t in tools if t.category == category]
        return tools
    
    def get_openai_tools(self, category: Optional[ToolCategory] = None) -> List[Dict[str, Any]]:
        """Get all tools in OpenAI function-calling format."""
        tools = self.list_tools(category)
        return [t.to_openai_function() for t in tools]
    
    async def execute(
        self,
        tool_name: str,
        arguments: Dict[str, Any],
        context: Optional[Dict[str, Any]] = None,
    ) -> ToolResult:
        """
        Execute a tool by name.
        
        Args:
            tool_name: Name of the tool to execute
            arguments: Tool arguments
            context: Execution context (tenant_id, user_id, etc.)
            
        Returns:
            ToolResult with success/failure and data
        """
        tool = self._tools.get(tool_name)
        if not tool:
            return ToolResult(
                tool_name=tool_name,
                success=False,
                error=f"Tool '{tool_name}' not found",
            )
        
        if not tool.handler:
            return ToolResult(
                tool_name=tool_name,
                success=False,
                error=f"Tool '{tool_name}' has no handler",
            )
        
        start = time.perf_counter()
        try:
            # Merge context into arguments for handler
            merged = {**arguments}
            if context:
                merged["_context"] = context
            
            data = await tool.handler(**merged)
            elapsed = (time.perf_counter() - start) * 1000
            
            logger.info(f"Tool {tool_name} executed in {elapsed:.0f}ms")
            return ToolResult(
                tool_name=tool_name,
                success=True,
                data=data,
                execution_time_ms=elapsed,
            )
        except Exception as e:
            elapsed = (time.perf_counter() - start) * 1000
            logger.error(f"Tool {tool_name} failed: {e}")
            return ToolResult(
                tool_name=tool_name,
                success=False,
                error=str(e),
                execution_time_ms=elapsed,
            )


# ============================================================
# Built-in tool handlers
# ============================================================

async def _handle_search_knowledge_base(
    query: str,
    kb_id: str,
    top_k: int = 5,
    _context: Optional[Dict[str, Any]] = None,
    **kwargs,
) -> Dict[str, Any]:
    """Search knowledge base for relevant documents."""
    from app.rag.retriever import RAGRetriever
    
    ctx = _context or {}
    tenant_id = ctx.get("tenant_id")
    
    retriever = RAGRetriever()
    contexts = retriever.retrieve(
        query=query,
        knowledge_base_id=kb_id,
        top_k=top_k,
        tenant_id=tenant_id,
    )
    
    return {
        "results": [
            {
                "content": c.content[:500],
                "source": c.source,
                "score": round(c.score, 4),
            }
            for c in contexts
        ],
        "total": len(contexts),
    }


async def _handle_query_database(
    question: str,
    datasource_id: str,
    _context: Optional[Dict[str, Any]] = None,
    **kwargs,
) -> Dict[str, Any]:
    """Query database using natural language (Text2SQL)."""
    from app.datasource import get_datasource_manager
    from app.text2sql import get_pipeline, PipelineOptions, UserContext as PipelineUserContext
    from app.core.config import settings
    
    ctx = _context or {}
    tenant_id = ctx.get("tenant_id", 1)
    user_id = ctx.get("user_id", 0)
    
    ds_manager = get_datasource_manager()
    datasource = await ds_manager.get_datasource(str(datasource_id), tenant_id)
    if not datasource:
        raise ValueError(f"Datasource '{datasource_id}' not found")
    
    schema = await ds_manager.get_schema(
        str(datasource_id), tenant_id,
        include_stats=True, include_sample=False,
    )
    if not schema:
        raise ValueError("Cannot get database schema")
    
    engine = ds_manager.get_engine(str(datasource_id))
    if not engine:
        raise ValueError("Database connection unavailable")
    
    pipeline = get_pipeline()
    user_ctx = PipelineUserContext(
        tenant_id=tenant_id,
        user_id=user_id,
        is_admin=True,
        dept_ids=[],
    )
    options = PipelineOptions(
        top_k=settings.schema_link_top_k,
        max_retries=2,
        enable_repair=True,
        enable_tenant_filter=True,
        enable_dept_filter=False,
        max_rows=min(settings.sql_max_rows, 100),
        timeout_seconds=settings.sql_timeout_seconds,
    )
    
    result = await pipeline.run(
        question=question,
        tables=schema.tables,
        engine=engine,
        dialect=datasource.type.value,
        user_ctx=user_ctx,
        options=options,
    )
    
    if not result.success:
        raise ValueError(f"Query failed: {result.error}")
    
    return {
        "sql": result.final_sql,
        "columns": result.columns,
        "rows": result.rows[:50],
        "row_count": result.row_count,
        "truncated": result.truncated,
    }


async def _handle_analyze_data(
    question: str,
    data: Dict[str, Any],
    _context: Optional[Dict[str, Any]] = None,
    **kwargs,
) -> Dict[str, Any]:
    """Analyze query results and provide insights via Agent Skill Orchestrator."""
    columns = data.get("columns", [])
    rows = data.get("rows", [])
    sql = data.get("sql", "")

    ctx = _context or {}
    tenant_id = ctx.get("tenant_id", 1)
    user_id = ctx.get("user_id", 0)

    # Try skill orchestrator first
    try:
        from app.agent.skills.builtin import register_builtin_skills
        from app.agent.skills.orchestrator import get_orchestrator
        from app.agent.skills.base import SkillContext, IntentType as SkillIntentType

        register_builtin_skills()

        skill_ctx = SkillContext(
            tenant_id=tenant_id,
            user_id=user_id,
            question=question,
            generated_sql=sql,
            safe_sql=sql,
            columns=columns,
            rows=rows,
            row_count=len(rows),
            intent=SkillIntentType.UNKNOWN,
        )

        orchestrator = get_orchestrator()
        result = await orchestrator.run(context=skill_ctx)

        if result.success:
            return {
                "summary": result.summary,
                "insights": result.insights,
                "viz_suggestion": result.viz_override or {},
                "followup_questions": result.followups,
                "skill_used": result.skill_name,
            }
    except Exception as e:
        logger.warning(f"Skill orchestrator unavailable in agent tool: {e}")

    # Fallback to ResultInterpreter
    from app.text2sql.result_interpreter import ResultInterpreter
    from app.text2sql.sql_executor import SQLExecutionResult

    exec_result = SQLExecutionResult(
        success=True,
        columns=columns,
        rows=rows,
        row_count=len(rows),
        execution_time_ms=0,
        truncated=False,
    )

    interpreter = ResultInterpreter()
    try:
        structured = await interpreter.interpret_structured(
            question=question,
            sql=sql,
            result=exec_result,
        )
        return {
            "summary": structured.summary,
            "insights": structured.insights,
            "viz_suggestion": structured.viz_suggestion,
            "followup_questions": structured.followup_questions,
        }
    except Exception:
        text = await interpreter.interpret(
            question=question,
            sql=sql,
            result=exec_result,
        )
        return {"summary": text, "insights": [], "viz_suggestion": {}, "followup_questions": []}


async def _handle_list_datasources(
    _context: Optional[Dict[str, Any]] = None,
    **kwargs,
) -> Dict[str, Any]:
    """List available datasources for the current tenant."""
    from app.datasource import get_datasource_manager
    
    ctx = _context or {}
    tenant_id = ctx.get("tenant_id", 1)
    
    ds_manager = get_datasource_manager()
    datasources = await ds_manager.list_datasources(tenant_id)
    
    return {
        "datasources": [
            {
                "id": str(ds.id),
                "name": ds.name,
                "type": ds.type.value if hasattr(ds.type, 'value') else str(ds.type),
            }
            for ds in datasources
        ]
    }


async def _handle_list_knowledge_bases(
    _context: Optional[Dict[str, Any]] = None,
    **kwargs,
) -> Dict[str, Any]:
    """List available knowledge bases for the current tenant."""
    from app.knowledge.kb_manager import get_kb_manager
    
    ctx = _context or {}
    tenant_id = ctx.get("tenant_id", 1)
    
    kb_manager = get_kb_manager()
    kbs = await kb_manager.list_knowledge_bases(tenant_id)
    
    return {
        "knowledge_bases": [
            {
                "id": str(kb.id),
                "name": kb.name,
                "doc_count": kb.doc_count,
            }
            for kb in kbs
        ]
    }


# ============================================================
# Tool definitions
# ============================================================

SEARCH_KB_TOOL = ToolDefinition(
    name="search_knowledge_base",
    description="Search the biodiversity knowledge base for relevant documents and information. "
                "Use this when the user asks about biodiversity concepts, species information, "
                "conservation policies, or any domain knowledge.",
    category=ToolCategory.KNOWLEDGE,
    parameters=[
        ToolParameter(name="query", type="string", description="Search query text"),
        ToolParameter(name="kb_id", type="string", description="Knowledge base ID to search"),
        ToolParameter(name="top_k", type="integer", description="Number of results to return", required=False, default=5),
    ],
    handler=_handle_search_knowledge_base,
    requires_knowledge_base=True,
)

QUERY_DB_TOOL = ToolDefinition(
    name="query_database",
    description="Query the biodiversity database using natural language. "
                "Converts the question to SQL, executes it, and returns structured results. "
                "Use this when the user wants to look up data, statistics, or records from the database.",
    category=ToolCategory.DATABASE,
    parameters=[
        ToolParameter(name="question", type="string", description="Natural language question about the data"),
        ToolParameter(name="datasource_id", type="string", description="Datasource ID to query"),
    ],
    handler=_handle_query_database,
    requires_datasource=True,
)

ANALYZE_DATA_TOOL = ToolDefinition(
    name="analyze_data",
    description="Analyze query results and provide insights, trends, and visualization suggestions. "
                "Use this AFTER query_database to interpret the results for the user.",
    category=ToolCategory.ANALYSIS,
    parameters=[
        ToolParameter(name="question", type="string", description="The original user question"),
        ToolParameter(
            name="data",
            type="object",
            description="Query result data with 'columns', 'rows', and 'sql' fields",
        ),
    ],
    handler=_handle_analyze_data,
)

LIST_DATASOURCES_TOOL = ToolDefinition(
    name="list_datasources",
    description="List all available database datasources the user can query. "
                "Use this when you need to know which datasources are available.",
    category=ToolCategory.UTILITY,
    parameters=[],
    handler=_handle_list_datasources,
)

LIST_KB_TOOL = ToolDefinition(
    name="list_knowledge_bases",
    description="List all available knowledge bases the user can search. "
                "Use this when you need to know which knowledge bases are available.",
    category=ToolCategory.UTILITY,
    parameters=[],
    handler=_handle_list_knowledge_bases,
)


# ============================================================
# Registry singleton
# ============================================================

_registry: Optional[ToolRegistry] = None


def get_tool_registry() -> ToolRegistry:
    """Get or create the global tool registry with all built-in tools."""
    global _registry
    if _registry is None:
        _registry = ToolRegistry()
        _registry.register(SEARCH_KB_TOOL)
        _registry.register(QUERY_DB_TOOL)
        _registry.register(ANALYZE_DATA_TOOL)
        _registry.register(LIST_DATASOURCES_TOOL)
        _registry.register(LIST_KB_TOOL)
    return _registry
