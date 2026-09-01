"""
工作流模块测试

测试工作流引擎、工具、模板等功能
"""

import pytest
from unittest.mock import AsyncMock, MagicMock, patch
from datetime import datetime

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
from app.workflow.engine import WorkflowEngine
from app.workflow.tools import ToolRegistry, BaseTool, ToolDefinition, ToolParameter
from app.workflow.templates import WorkflowTemplates


class TestWorkflowModels:
    """工作流模型测试"""
    
    def test_workflow_node_creation(self):
        """测试创建节点"""
        node = WorkflowNode(
            id="test_node",
            name="测试节点",
            type=NodeType.LLM,
            prompt_template="你好，{{name}}"
        )
        
        assert node.id == "test_node"
        assert node.name == "测试节点"
        assert node.type == NodeType.LLM
        assert node.prompt_template == "你好，{{name}}"
    
    def test_workflow_edge_creation(self):
        """测试创建边"""
        edge = WorkflowEdge(
            id="e1",
            source_node_id="node1",
            target_node_id="node2",
            condition_value="true"
        )
        
        assert edge.source_node_id == "node1"
        assert edge.target_node_id == "node2"
        assert edge.condition_value == "true"
    
    def test_workflow_definition_creation(self):
        """测试创建工作流定义"""
        workflow = WorkflowDefinition(
            tenant_id=1,
            name="测试工作流",
            description="这是一个测试工作流",
            nodes=[
                WorkflowNode(id="start", name="开始", type=NodeType.START),
                WorkflowNode(id="end", name="结束", type=NodeType.END)
            ],
            edges=[
                WorkflowEdge(id="e1", source_node_id="start", target_node_id="end")
            ]
        )
        
        assert workflow.name == "测试工作流"
        assert len(workflow.nodes) == 2
        assert len(workflow.edges) == 1
    
    def test_get_start_node(self):
        """测试获取开始节点"""
        workflow = WorkflowDefinition(
            tenant_id=1,
            name="测试",
            nodes=[
                WorkflowNode(id="start", name="开始", type=NodeType.START),
                WorkflowNode(id="llm", name="LLM", type=NodeType.LLM),
                WorkflowNode(id="end", name="结束", type=NodeType.END)
            ],
            edges=[]
        )
        
        start_node = workflow.get_start_node()
        assert start_node is not None
        assert start_node.id == "start"
    
    def test_get_end_nodes(self):
        """测试获取结束节点"""
        workflow = WorkflowDefinition(
            tenant_id=1,
            name="测试",
            nodes=[
                WorkflowNode(id="start", name="开始", type=NodeType.START),
                WorkflowNode(id="end1", name="结束1", type=NodeType.END),
                WorkflowNode(id="end2", name="结束2", type=NodeType.END)
            ],
            edges=[]
        )
        
        end_nodes = workflow.get_end_nodes()
        assert len(end_nodes) == 2
    
    def test_get_outgoing_edges(self):
        """测试获取出边"""
        workflow = WorkflowDefinition(
            tenant_id=1,
            name="测试",
            nodes=[
                WorkflowNode(id="start", name="开始", type=NodeType.START),
                WorkflowNode(id="node1", name="节点1", type=NodeType.LLM),
                WorkflowNode(id="node2", name="节点2", type=NodeType.LLM)
            ],
            edges=[
                WorkflowEdge(id="e1", source_node_id="start", target_node_id="node1"),
                WorkflowEdge(id="e2", source_node_id="start", target_node_id="node2")
            ]
        )
        
        outgoing = workflow.get_outgoing_edges("start")
        assert len(outgoing) == 2


class TestWorkflowEngine:
    """工作流引擎测试"""
    
    def test_save_and_get_workflow(self):
        """测试保存和获取工作流"""
        engine = WorkflowEngine()
        
        workflow = WorkflowDefinition(
            tenant_id=1,
            name="测试工作流"
        )
        
        engine.save_workflow(workflow)
        
        retrieved = engine.get_workflow(workflow.id, 1)
        assert retrieved is not None
        assert retrieved.name == "测试工作流"
    
    def test_list_workflows(self):
        """测试列出工作流"""
        engine = WorkflowEngine()
        
        workflow1 = WorkflowDefinition(tenant_id=1, name="工作流1")
        workflow2 = WorkflowDefinition(tenant_id=1, name="工作流2")
        workflow3 = WorkflowDefinition(tenant_id=2, name="工作流3")  # 不同租户
        
        engine.save_workflow(workflow1)
        engine.save_workflow(workflow2)
        engine.save_workflow(workflow3)
        
        workflows = engine.list_workflows(1)
        assert len(workflows) == 2
    
    def test_delete_workflow(self):
        """测试删除工作流"""
        engine = WorkflowEngine()
        
        workflow = WorkflowDefinition(tenant_id=1, name="待删除工作流")
        engine.save_workflow(workflow)
        
        deleted = engine.delete_workflow(workflow.id, 1)
        assert deleted is True
        
        retrieved = engine.get_workflow(workflow.id, 1)
        assert retrieved is None
    
    def test_safe_eval_equal(self):
        """测试安全表达式求值 - 相等"""
        engine = WorkflowEngine()
        
        assert engine._safe_eval("'a' == 'a'") is True
        assert engine._safe_eval("'a' == 'b'") is False
    
    def test_safe_eval_not_equal(self):
        """测试安全表达式求值 - 不等"""
        engine = WorkflowEngine()
        
        assert engine._safe_eval("'a' != 'b'") is True
        assert engine._safe_eval("'a' != 'a'") is False
    
    def test_safe_eval_greater(self):
        """测试安全表达式求值 - 大于"""
        engine = WorkflowEngine()
        
        assert engine._safe_eval("10 > 5") is True
        assert engine._safe_eval("5 > 10") is False
    
    def test_safe_eval_less(self):
        """测试安全表达式求值 - 小于"""
        engine = WorkflowEngine()
        
        assert engine._safe_eval("5 < 10") is True
        assert engine._safe_eval("10 < 5") is False
    
    def test_safe_eval_boolean(self):
        """测试安全表达式求值 - 布尔值"""
        engine = WorkflowEngine()
        
        assert engine._safe_eval("true") is True
        assert engine._safe_eval("false") is False
        assert engine._safe_eval("True") is True
        assert engine._safe_eval("False") is False


class TestToolRegistry:
    """工具注册表测试"""
    
    def test_builtin_tools_registered(self):
        """测试内置工具已注册"""
        registry = ToolRegistry()
        tools = registry.list_tools()
        
        # 应该有内置工具
        assert len(tools) > 0
        
        # 检查一些核心工具
        tool_names = [t.name for t in tools]
        assert "knowledge_search" in tool_names
        assert "sql_query" in tool_names
        assert "analyze_data" in tool_names
    
    def test_get_tool(self):
        """测试获取工具"""
        registry = ToolRegistry()
        
        tool = registry.get("knowledge_search")
        assert tool is not None
        assert tool.definition.name == "knowledge_search"
    
    def test_get_nonexistent_tool(self):
        """测试获取不存在的工具"""
        registry = ToolRegistry()
        
        tool = registry.get("nonexistent_tool")
        assert tool is None
    
    def test_list_by_category(self):
        """测试按分类列出工具"""
        registry = ToolRegistry()
        
        data_tools = registry.list_by_category("data")
        assert len(data_tools) > 0
        
        for tool in data_tools:
            assert tool.category == "data"
    
    def test_custom_tool_registration(self):
        """测试自定义工具注册"""
        registry = ToolRegistry()
        
        class CustomTool(BaseTool):
            @property
            def definition(self):
                return ToolDefinition(
                    name="custom_tool",
                    description="自定义工具",
                    category="custom"
                )
            
            async def execute(self, params, context):
                return {"success": True}
        
        registry.register(CustomTool())
        
        tool = registry.get("custom_tool")
        assert tool is not None
        assert tool.definition.name == "custom_tool"


class TestWorkflowTemplates:
    """工作流模板测试"""
    
    def test_list_templates(self):
        """测试列出模板"""
        templates = WorkflowTemplates.list_templates()
        
        assert len(templates) > 0
        
        template_ids = [t["id"] for t in templates]
        assert "smart_qa" in template_ids
        assert "data_analysis_report" in template_ids
    
    def test_get_smart_qa_template(self):
        """测试获取智能问答模板"""
        workflow = WorkflowTemplates.get_smart_qa_template(tenant_id=1)
        
        assert workflow is not None
        assert workflow.name == "智能问答工作流"
        assert len(workflow.nodes) > 0
        assert len(workflow.edges) > 0
        
        # 检查有开始和结束节点
        assert workflow.get_start_node() is not None
        assert len(workflow.get_end_nodes()) > 0
    
    def test_get_data_analysis_template(self):
        """测试获取数据分析模板"""
        workflow = WorkflowTemplates.get_data_analysis_report_template(tenant_id=1)
        
        assert workflow is not None
        assert "数据分析" in workflow.name
    
    def test_get_monitoring_template(self):
        """测试获取监测预警模板"""
        workflow = WorkflowTemplates.get_species_monitoring_alert_template(tenant_id=1)
        
        assert workflow is not None
        assert "监测" in workflow.name or "预警" in workflow.name
    
    def test_get_template_by_id(self):
        """测试根据ID获取模板"""
        workflow = WorkflowTemplates.get_template("smart_qa", tenant_id=1)
        
        assert workflow is not None
        assert workflow.tenant_id == 1
    
    def test_get_nonexistent_template(self):
        """测试获取不存在的模板"""
        workflow = WorkflowTemplates.get_template("nonexistent", tenant_id=1)
        
        assert workflow is None


class TestWorkflowExecution:
    """工作流执行测试"""
    
    def test_execution_creation(self):
        """测试创建执行记录"""
        execution = WorkflowExecution(
            workflow_id="wf1",
            workflow_name="测试工作流",
            tenant_id=1,
            user_id=1,
            input_data={"question": "测试问题"}
        )
        
        assert execution.workflow_id == "wf1"
        assert execution.status == ExecutionStatus.PENDING
        assert execution.input_data["question"] == "测试问题"
    
    def test_node_execution_creation(self):
        """测试创建节点执行记录"""
        node_exec = NodeExecution(
            node_id="node1",
            node_name="测试节点",
            node_type=NodeType.LLM,
            input_data={"prompt": "你好"}
        )
        
        assert node_exec.node_id == "node1"
        assert node_exec.status == ExecutionStatus.PENDING
    
    def test_get_execution_path(self):
        """测试获取执行路径"""
        execution = WorkflowExecution(
            workflow_id="wf1",
            workflow_name="测试",
            tenant_id=1,
            user_id=1,
            node_executions=[
                NodeExecution(
                    node_id="n1",
                    node_name="开始",
                    node_type=NodeType.START,
                    status=ExecutionStatus.COMPLETED
                ),
                NodeExecution(
                    node_id="n2",
                    node_name="LLM节点",
                    node_type=NodeType.LLM,
                    status=ExecutionStatus.COMPLETED
                ),
                NodeExecution(
                    node_id="n3",
                    node_name="结束",
                    node_type=NodeType.END,
                    status=ExecutionStatus.RUNNING
                )
            ]
        )
        
        path = execution.get_execution_path()
        assert len(path) == 2
        assert "开始" in path
        assert "LLM节点" in path


class TestDataChatBIWorkflow:
    """Data Chat BI工作流测试 (Phase 4)"""
    
    def test_operator_context_creation(self):
        """测试创建操作上下文"""
        from app.workflow.templates.data_chat_bi import OperatorContext
        from app.core.observability import AnalyzeTrace
        
        trace = AnalyzeTrace(tenant_id=1, user_id=1, datasource_id="ds", question="q")
        ctx = OperatorContext(
            trace=trace,
            tenant_id=1,
            user_id=100,
            datasource_id="test-ds",
            question="查询物种数量"
        )
        
        assert ctx.tenant_id == 1
        assert ctx.user_id == 100
        assert ctx.question == "查询物种数量"
        assert ctx.generated_sql == ""
        assert ctx.is_admin is False
    
    def test_schema_link_operator_creation(self):
        """测试创建Schema Link操作"""
        from app.workflow.templates.data_chat_bi import SchemaLinkOperator, OperatorType
        
        op = SchemaLinkOperator()
        assert op.name == "schema_link"
        assert op.op_type == OperatorType.TOOL
    
    def test_text2sql_operator_creation(self):
        """测试创建Text2SQL操作"""
        from app.workflow.templates.data_chat_bi import Text2SQLOperator, OperatorType
        
        op = Text2SQLOperator()
        assert op.name == "text2sql"
        assert op.op_type == OperatorType.LLM
    
    def test_sql_validate_operator_creation(self):
        """测试创建SQL验证操作"""
        from app.workflow.templates.data_chat_bi import SQLValidateOperator, OperatorType
        
        op = SQLValidateOperator()
        assert op.name == "validate"
        assert op.op_type == OperatorType.TOOL
    
    def test_permission_inject_operator_creation(self):
        """测试创建权限注入操作"""
        from app.workflow.templates.data_chat_bi import PermissionInjectOperator, OperatorType
        
        op = PermissionInjectOperator()
        assert op.name == "permission"
        assert op.op_type == OperatorType.TOOL
    
    def test_sql_execute_operator_creation(self):
        """测试创建SQL执行操作"""
        from app.workflow.templates.data_chat_bi import SQLExecuteOperator, OperatorType
        
        op = SQLExecuteOperator()
        assert op.name == "execute"
        assert op.op_type == OperatorType.TOOL
    
    def test_bi_output_operator_creation(self):
        """测试创建BI输出操作"""
        from app.workflow.templates.data_chat_bi import BIOutputOperator, OperatorType
        
        op = BIOutputOperator()
        assert op.name == "bi_output"
        assert op.op_type == OperatorType.LLM
    
    def test_workflow_creation(self):
        """测试创建工作流"""
        from app.workflow.templates.data_chat_bi import DataChatBIWorkflow
        
        workflow = DataChatBIWorkflow()
        assert len(workflow.operators) == 6
        
        op_names = [op.name for op in workflow.operators]
        assert "schema_link" in op_names
        assert "text2sql" in op_names
        assert "validate" in op_names
        assert "permission" in op_names
        assert "execute" in op_names
        assert "bi_output" in op_names
    
    def test_get_workflow_singleton(self):
        """测试获取工作流单例"""
        from app.workflow.templates.data_chat_bi import get_workflow
        
        wf1 = get_workflow()
        wf2 = get_workflow()
        assert wf1 is wf2


class TestFeatureFlags:
    """Feature Flags测试 (Phase 4)"""
    
    def test_feature_flags_exist(self):
        """测试Feature Flags配置存在"""
        from app.core.config import settings
        
        assert hasattr(settings, "enable_dept_permission")
        assert hasattr(settings, "enable_bi_analyze")
        assert hasattr(settings, "enable_schema_linking")
        assert hasattr(settings, "enable_model_routing")
    
    def test_feature_flags_defaults(self):
        """测试Feature Flags默认值"""
        from app.core.config import settings
        
        assert settings.enable_dept_permission is True
        assert settings.enable_bi_analyze is True
        assert settings.enable_schema_linking is True
        assert settings.enable_model_routing is True
    
    def test_schema_linking_config(self):
        """测试Schema Linking配置"""
        from app.core.config import settings
        
        assert hasattr(settings, "schema_link_top_k")
        assert hasattr(settings, "schema_link_fallback_tables")
        assert settings.schema_link_top_k == 10
        assert settings.schema_link_fallback_tables == 15
    
    def test_sql_config(self):
        """测试SQL配置"""
        from app.core.config import settings
        
        assert hasattr(settings, "sql_max_rows")
        assert hasattr(settings, "sql_timeout_seconds")
        assert settings.sql_max_rows == 200
        assert settings.sql_timeout_seconds == 30


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
