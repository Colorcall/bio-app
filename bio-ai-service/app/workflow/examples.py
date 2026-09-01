"""
Workflow Example Templates

Provides 3 ready-to-use workflow examples for users to understand the workflow system:
1. Simple Q&A — basic LLM question answering
2. Knowledge Base Search — search documents and summarize
3. Data Analysis — query database and interpret results

Usage:
    from app.workflow.examples import get_example_workflows, get_default_example
    
    # Get all examples
    examples = get_example_workflows(tenant_id=1)
    
    # Get the default example (Simple Q&A)
    default = get_default_example(tenant_id=1)
"""

from typing import List, Optional
from app.workflow.models import (
    WorkflowDefinition,
    WorkflowNode,
    WorkflowEdge,
    NodeType,
    WorkflowStatus,
)


def create_simple_qa_workflow(tenant_id: int) -> WorkflowDefinition:
    """
    Example 1: Simple Q&A Workflow
    
    A basic workflow demonstrating LLM-based question answering.
    Flow: Start → LLM Answer → End
    
    Input: { "question": "What is biodiversity?" }
    Output: { "answer": "..." }
    """
    nodes = [
        WorkflowNode(
            id="start_1",
            name="开始",
            type=NodeType.START,
            config={"description": "接收用户问题"},
            position_x=100,
            position_y=200,
        ),
        WorkflowNode(
            id="llm_1",
            name="AI 回答",
            type=NodeType.LLM,
            prompt_template="""你是一个生物多样性专家。请回答以下问题：

问题：{{question}}

请用简洁清晰的语言回答，确保答案准确、易于理解。""",
            model=None,  # Use default model
            temperature=0.7,
            config={"output_key": "answer"},
            position_x=300,
            position_y=200,
        ),
        WorkflowNode(
            id="end_1",
            name="结束",
            type=NodeType.END,
            config={"output_mapping": {"answer": "{{llm_1.output}}"}},
            position_x=500,
            position_y=200,
        ),
    ]
    
    edges = [
        WorkflowEdge(
            id="edge_1",
            source_node_id="start_1",
            target_node_id="llm_1",
            label="传递问题",
        ),
        WorkflowEdge(
            id="edge_2",
            source_node_id="llm_1",
            target_node_id="end_1",
            label="返回答案",
        ),
    ]
    
    return WorkflowDefinition(
        tenant_id=tenant_id,
        name="简单问答 (示例)",
        description="基础问答工作流：接收问题 → AI回答 → 返回结果。适合入门学习工作流概念。",
        nodes=nodes,
        edges=edges,
        input_schema={
            "type": "object",
            "properties": {
                "question": {
                    "type": "string",
                    "description": "用户问题",
                    "example": "什么是生物多样性？"
                }
            },
            "required": ["question"]
        },
        output_schema={
            "type": "object",
            "properties": {
                "answer": {
                    "type": "string",
                    "description": "AI 生成的回答"
                }
            }
        },
        status=WorkflowStatus.DRAFT,
    )


def create_knowledge_search_workflow(tenant_id: int) -> WorkflowDefinition:
    """
    Example 2: Knowledge Base Search Workflow
    
    Demonstrates knowledge base integration:
    Flow: Start → Search KB → Condition (has results?) → Summarize / No Results → End
    
    Input: { "query": "濒危物种保护措施" }
    Output: { "summary": "...", "sources": [...] }
    """
    nodes = [
        WorkflowNode(
            id="start_kb",
            name="开始",
            type=NodeType.START,
            config={"description": "接收搜索查询"},
            position_x=50,
            position_y=200,
        ),
        WorkflowNode(
            id="tool_search",
            name="搜索知识库",
            type=NodeType.TOOL,
            tool_name="search_knowledge_base",
            tool_params={"query": "{{query}}", "top_k": 5},
            config={"output_key": "search_results"},
            position_x=200,
            position_y=200,
        ),
        WorkflowNode(
            id="condition_1",
            name="检查结果",
            type=NodeType.CONDITION,
            condition_expr="len(context.get('search_results', [])) > 0",
            config={"description": "判断是否有搜索结果"},
            position_x=400,
            position_y=200,
        ),
        WorkflowNode(
            id="llm_summarize",
            name="总结结果",
            type=NodeType.LLM,
            prompt_template="""根据以下知识库搜索结果，为用户总结关键信息：

用户查询：{{query}}

搜索结果：
{% for doc in search_results %}
- 来源: {{doc.source}}
  内容: {{doc.content}}
{% endfor %}

请提供一个清晰、有条理的总结，并标注信息来源。""",
            temperature=0.5,
            config={"output_key": "summary"},
            position_x=600,
            position_y=100,
        ),
        WorkflowNode(
            id="llm_no_result",
            name="无结果回复",
            type=NodeType.LLM,
            prompt_template="""用户查询了"{{query}}"，但知识库中没有找到相关内容。

请礼貌地告知用户，并建议：
1. 尝试其他关键词
2. 查看系统帮助文档
3. 联系管理员添加相关知识""",
            temperature=0.7,
            config={"output_key": "summary"},
            position_x=600,
            position_y=300,
        ),
        WorkflowNode(
            id="end_kb",
            name="结束",
            type=NodeType.END,
            config={"output_mapping": {
                "summary": "{{summary}}",
                "has_results": "{{len(search_results) > 0}}"
            }},
            position_x=800,
            position_y=200,
        ),
    ]
    
    edges = [
        WorkflowEdge(
            id="e_kb_1",
            source_node_id="start_kb",
            target_node_id="tool_search",
        ),
        WorkflowEdge(
            id="e_kb_2",
            source_node_id="tool_search",
            target_node_id="condition_1",
        ),
        WorkflowEdge(
            id="e_kb_3",
            source_node_id="condition_1",
            target_node_id="llm_summarize",
            condition_value="true",
            label="有结果",
        ),
        WorkflowEdge(
            id="e_kb_4",
            source_node_id="condition_1",
            target_node_id="llm_no_result",
            condition_value="false",
            label="无结果",
        ),
        WorkflowEdge(
            id="e_kb_5",
            source_node_id="llm_summarize",
            target_node_id="end_kb",
        ),
        WorkflowEdge(
            id="e_kb_6",
            source_node_id="llm_no_result",
            target_node_id="end_kb",
        ),
    ]
    
    return WorkflowDefinition(
        tenant_id=tenant_id,
        name="知识库搜索 (示例)",
        description="知识检索工作流：搜索知识库 → 判断结果 → 总结或提示无结果。演示条件分支和工具调用。",
        nodes=nodes,
        edges=edges,
        input_schema={
            "type": "object",
            "properties": {
                "query": {
                    "type": "string",
                    "description": "搜索关键词",
                    "example": "濒危物种保护措施"
                }
            },
            "required": ["query"]
        },
        output_schema={
            "type": "object",
            "properties": {
                "summary": {"type": "string", "description": "搜索结果总结"},
                "has_results": {"type": "boolean", "description": "是否有结果"}
            }
        },
        status=WorkflowStatus.DRAFT,
    )


def create_data_analysis_workflow(tenant_id: int) -> WorkflowDefinition:
    """
    Example 3: Data Analysis Workflow
    
    Demonstrates database query and result interpretation:
    Flow: Start → Query DB → Condition → Interpret Results / Handle Error → Human Review → End
    
    Input: { "question": "统计各类物种数量" }
    Output: { "sql": "...", "interpretation": "...", "reviewed": true }
    """
    nodes = [
        WorkflowNode(
            id="start_da",
            name="开始",
            type=NodeType.START,
            config={"description": "接收数据分析请求"},
            position_x=50,
            position_y=250,
        ),
        WorkflowNode(
            id="tool_query",
            name="查询数据库",
            type=NodeType.TOOL,
            tool_name="query_database",
            tool_params={"question": "{{question}}"},
            config={"output_key": "query_result"},
            position_x=200,
            position_y=250,
        ),
        WorkflowNode(
            id="condition_da",
            name="检查查询状态",
            type=NodeType.CONDITION,
            condition_expr="context.get('query_result', {}).get('success', False)",
            config={"description": "判断数据库查询是否成功"},
            position_x=400,
            position_y=250,
        ),
        WorkflowNode(
            id="llm_interpret",
            name="解读结果",
            type=NodeType.LLM,
            prompt_template="""你是一个数据分析专家。请解读以下数据库查询结果：

用户问题：{{question}}

执行的SQL：
{{query_result.sql}}

查询结果：
{{query_result.data}}

请提供：
1. 数据的核心洞察
2. 关键数字和趋势
3. 可能的后续分析建议""",
            temperature=0.3,
            config={"output_key": "interpretation"},
            position_x=600,
            position_y=150,
        ),
        WorkflowNode(
            id="llm_error",
            name="处理错误",
            type=NodeType.LLM,
            prompt_template="""数据库查询遇到问题：

用户问题：{{question}}
错误信息：{{query_result.error}}

请向用户解释可能的原因，并建议：
1. 调整问题描述
2. 检查数据源是否可用
3. 联系技术支持""",
            temperature=0.5,
            config={"output_key": "interpretation"},
            position_x=600,
            position_y=350,
        ),
        WorkflowNode(
            id="human_review",
            name="人工审核",
            type=NodeType.HUMAN,
            human_prompt="请审核以上数据分析结果，确认无误后点击「通过」发送给用户。",
            timeout_seconds=3600,
            config={"description": "重要数据需人工确认"},
            position_x=800,
            position_y=250,
        ),
        WorkflowNode(
            id="end_da",
            name="结束",
            type=NodeType.END,
            config={"output_mapping": {
                "sql": "{{query_result.sql}}",
                "interpretation": "{{interpretation}}",
                "reviewed": True
            }},
            position_x=1000,
            position_y=250,
        ),
    ]
    
    edges = [
        WorkflowEdge(id="e_da_1", source_node_id="start_da", target_node_id="tool_query"),
        WorkflowEdge(id="e_da_2", source_node_id="tool_query", target_node_id="condition_da"),
        WorkflowEdge(
            id="e_da_3",
            source_node_id="condition_da",
            target_node_id="llm_interpret",
            condition_value="true",
            label="成功",
        ),
        WorkflowEdge(
            id="e_da_4",
            source_node_id="condition_da",
            target_node_id="llm_error",
            condition_value="false",
            label="失败",
        ),
        WorkflowEdge(id="e_da_5", source_node_id="llm_interpret", target_node_id="human_review"),
        WorkflowEdge(id="e_da_6", source_node_id="llm_error", target_node_id="end_da"),
        WorkflowEdge(id="e_da_7", source_node_id="human_review", target_node_id="end_da"),
    ]
    
    return WorkflowDefinition(
        tenant_id=tenant_id,
        name="数据分析 (示例)",
        description="数据分析工作流：自然语言查询 → 执行SQL → 解读结果 → 人工审核。演示完整的数据分析流程。",
        nodes=nodes,
        edges=edges,
        input_schema={
            "type": "object",
            "properties": {
                "question": {
                    "type": "string",
                    "description": "数据分析问题（自然语言）",
                    "example": "统计各类物种的数量"
                }
            },
            "required": ["question"]
        },
        output_schema={
            "type": "object",
            "properties": {
                "sql": {"type": "string", "description": "生成的SQL语句"},
                "interpretation": {"type": "string", "description": "数据解读"},
                "reviewed": {"type": "boolean", "description": "是否已人工审核"}
            }
        },
        status=WorkflowStatus.DRAFT,
    )


# ── Public API ────────────────────────────────────────────────────────


def get_example_workflows(tenant_id: int) -> List[WorkflowDefinition]:
    """
    Get all example workflows for a tenant.
    
    Returns 3 workflow examples:
    1. Simple Q&A (default)
    2. Knowledge Base Search
    3. Data Analysis
    """
    return [
        create_simple_qa_workflow(tenant_id),
        create_knowledge_search_workflow(tenant_id),
        create_data_analysis_workflow(tenant_id),
    ]


def get_default_example(tenant_id: int) -> WorkflowDefinition:
    """
    Get the default example workflow (Simple Q&A).
    
    This is the recommended starting point for users new to workflows.
    """
    return create_simple_qa_workflow(tenant_id)


def get_example_by_name(tenant_id: int, name: str) -> Optional[WorkflowDefinition]:
    """
    Get a specific example by name.
    
    Valid names: 'simple_qa', 'knowledge_search', 'data_analysis'
    """
    examples = {
        "simple_qa": create_simple_qa_workflow,
        "knowledge_search": create_knowledge_search_workflow,
        "data_analysis": create_data_analysis_workflow,
    }
    factory = examples.get(name)
    return factory(tenant_id) if factory else None


# ── Exportable bundles (for marketplace) ──────────────────────────────


def get_example_bundles() -> List[dict]:
    """
    Get example workflows as exportable template bundles.
    
    These can be used to populate the workflow template marketplace
    with starter examples.
    """
    from app.workflow.marketplace import export_workflow
    
    # Use tenant_id=0 as placeholder (will be replaced on import)
    examples = get_example_workflows(tenant_id=0)
    return [export_workflow(wf) for wf in examples]
