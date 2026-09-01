"""
工作流编排模块

支持DAG形式的Agent工作流编排与执行

Phase 6 Enhancements:
- Enhanced tool registry with JSON Schema declarations
- Workflow execution DB persistence with tenant isolation
- HUMAN node approval audit logging
- Template versioning support
"""

from app.workflow.models import (
    NodeType,
    WorkflowStatus,
    ExecutionStatus,
    WorkflowNode,
    WorkflowEdge,
    WorkflowDefinition,
    WorkflowExecution,
    NodeExecution
)
from app.workflow.engine import WorkflowEngine, get_workflow_engine
from app.workflow.tools import ToolRegistry, get_tool_registry
from app.workflow.templates import WorkflowTemplates, get_workflow_templates

# Phase 6: Enhanced components
from app.workflow.registry import (
    EnhancedToolRegistry,
    get_enhanced_tool_registry,
    ToolMetadata,
    ToolPermission,
    ToolCategory,
    ParameterSchema,
    OutputSchema,
)
from app.workflow.execution_store import (
    db_save_workflow_execution,
    db_save_node_execution,
    db_save_human_approval,
    db_list_workflow_executions,
    db_get_execution_with_nodes,
)
from app.workflow.template_versioning import (
    TemplateManager,
    get_template_manager,
    TemplateStatus,
)

__all__ = [
    # Models
    "NodeType",
    "WorkflowStatus",
    "ExecutionStatus",
    "WorkflowNode",
    "WorkflowEdge",
    "WorkflowDefinition",
    "WorkflowExecution",
    "NodeExecution",
    # Engine
    "WorkflowEngine",
    "get_workflow_engine",
    # Tools
    "ToolRegistry",
    "get_tool_registry",
    # Templates
    "WorkflowTemplates",
    "get_workflow_templates",
    # Phase 6: Enhanced Tool Registry
    "EnhancedToolRegistry",
    "get_enhanced_tool_registry",
    "ToolMetadata",
    "ToolPermission",
    "ToolCategory",
    "ParameterSchema",
    "OutputSchema",
    # Phase 6: Execution Store
    "db_save_workflow_execution",
    "db_save_node_execution",
    "db_save_human_approval",
    "db_list_workflow_executions",
    "db_get_execution_with_nodes",
    # Phase 6: Template Versioning
    "TemplateManager",
    "get_template_manager",
    "TemplateStatus",
]
