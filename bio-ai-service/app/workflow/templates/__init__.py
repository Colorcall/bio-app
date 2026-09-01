"""
Workflow Templates Package

Contains AWEL-style workflow templates for different use cases.
"""

from app.workflow.workflow_templates import WorkflowTemplates, get_workflow_templates
from app.workflow.templates.data_chat_bi import (
    DataChatBIWorkflow,
    OperatorContext,
    BaseOperator,
    OperatorType,
    SchemaLinkOperator,
    Text2SQLOperator,
    SQLValidateOperator,
    PermissionInjectOperator,
    SQLExecuteOperator,
    BIOutputOperator,
    get_workflow
)

__all__ = [
    # Original templates
    "WorkflowTemplates",
    "get_workflow_templates",
    # Data Chat BI workflow (Phase 4)
    "DataChatBIWorkflow",
    "OperatorContext",
    "BaseOperator",
    "OperatorType",
    "SchemaLinkOperator",
    "Text2SQLOperator",
    "SQLValidateOperator",
    "PermissionInjectOperator",
    "SQLExecuteOperator",
    "BIOutputOperator",
    "get_workflow"
]
