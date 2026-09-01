"""
Phase 6 Workflow Tests

Tests for:
- Enhanced Tool Registry with schema declarations
- Workflow execution persistence
- Template versioning
- HUMAN node approval audit
"""

import pytest
from unittest.mock import MagicMock, patch

from app.workflow.registry import (
    EnhancedToolRegistry,
    get_enhanced_tool_registry,
    ToolMetadata,
    ToolPermission,
    ToolCategory,
    ParameterSchema,
    OutputSchema,
)
from app.workflow.models import (
    NodeType,
    WorkflowStatus,
    ExecutionStatus,
    WorkflowNode,
    WorkflowEdge,
    WorkflowDefinition,
    WorkflowExecution,
    NodeExecution,
)


class TestEnhancedToolRegistry:
    """Enhanced Tool Registry tests (Phase 6)"""
    
    def test_registry_initialization(self):
        """Test registry initializes with builtin tools"""
        registry = EnhancedToolRegistry()
        tools = registry.list_all()
        
        assert len(tools) > 0
        tool_names = [t.name for t in tools]
        assert "knowledge_search" in tool_names
        assert "sql_query" in tool_names
        assert "analyze_data" in tool_names
        assert "generate_report" in tool_names
    
    def test_get_tool_metadata(self):
        """Test getting tool metadata"""
        registry = EnhancedToolRegistry()
        
        metadata = registry.get_metadata("knowledge_search")
        
        assert metadata is not None
        assert metadata.name == "knowledge_search"
        assert metadata.category == ToolCategory.KNOWLEDGE
        assert len(metadata.input_schema) > 0
        assert metadata.output_schema is not None
    
    def test_tool_input_schema(self):
        """Test tool input schema structure"""
        registry = EnhancedToolRegistry()
        
        metadata = registry.get_metadata("sql_query")
        
        assert metadata is not None
        # Check input parameters
        param_names = [p.name for p in metadata.input_schema]
        assert "datasource_id" in param_names
        assert "question" in param_names
        assert "interpret" in param_names
        
        # Check required flag
        ds_param = next(p for p in metadata.input_schema if p.name == "datasource_id")
        assert ds_param.required is True
        
        interpret_param = next(p for p in metadata.input_schema if p.name == "interpret")
        assert interpret_param.required is False
        assert interpret_param.default is True
    
    def test_tool_json_schema_generation(self):
        """Test JSON Schema generation for tools"""
        registry = EnhancedToolRegistry()
        
        metadata = registry.get_metadata("analyze_data")
        json_schema = metadata.get_input_json_schema()
        
        assert json_schema["type"] == "object"
        assert "properties" in json_schema
        assert "required" in json_schema
        assert "data" in json_schema["properties"]
        assert "question" in json_schema["properties"]
    
    def test_validate_input_valid(self):
        """Test input validation with valid params"""
        registry = EnhancedToolRegistry()
        
        params = {
            "knowledge_base_id": "kb-123",
            "query": "test query",
            "top_k": 5
        }
        
        is_valid, error = registry.validate_input("knowledge_search", params)
        
        assert is_valid is True
        assert error is None
    
    def test_validate_input_missing_required(self):
        """Test input validation with missing required param"""
        registry = EnhancedToolRegistry()
        
        params = {
            "query": "test query"
            # Missing knowledge_base_id
        }
        
        is_valid, error = registry.validate_input("knowledge_search", params)
        
        assert is_valid is False
        assert "knowledge_base_id" in error
    
    def test_validate_input_wrong_type(self):
        """Test input validation with wrong type"""
        registry = EnhancedToolRegistry()
        
        params = {
            "knowledge_base_id": "kb-123",
            "query": "test",
            "top_k": "not a number"  # Should be integer
        }
        
        is_valid, error = registry.validate_input("knowledge_search", params)
        
        assert is_valid is False
        assert "top_k" in error
    
    def test_validate_input_out_of_range(self):
        """Test input validation with value out of range"""
        registry = EnhancedToolRegistry()
        
        params = {
            "knowledge_base_id": "kb-123",
            "query": "test",
            "top_k": 100  # Max is 20
        }
        
        is_valid, error = registry.validate_input("knowledge_search", params)
        
        assert is_valid is False
        assert "top_k" in error
    
    def test_validate_input_invalid_enum(self):
        """Test input validation with invalid enum value"""
        registry = EnhancedToolRegistry()
        
        params = {
            "data": {"test": 1},
            "question": "analyze this",
            "analysis_type": "invalid_type"  # Not in enum
        }
        
        is_valid, error = registry.validate_input("analyze_data", params)
        
        assert is_valid is False
        assert "analysis_type" in error
    
    def test_list_by_category(self):
        """Test listing tools by category"""
        registry = EnhancedToolRegistry()
        
        data_tools = registry.list_by_category(ToolCategory.DATA)
        
        assert len(data_tools) > 0
        for tool in data_tools:
            assert tool.category == ToolCategory.DATA
    
    def test_list_available_by_permissions(self):
        """Test listing available tools by user permissions"""
        registry = EnhancedToolRegistry()
        
        # Regular user with data read permission
        user_permissions = {"public", "data_read"}
        user_scopes = {"kb:read", "data:query"}
        
        available = registry.list_available(user_permissions, user_scopes)
        
        assert len(available) > 0
        # Should include knowledge_search and sql_query
        names = [t.name for t in available]
        assert "knowledge_search" in names
        assert "sql_query" in names
    
    def test_list_available_restricted_tool(self):
        """Test restricted tool not available to regular user"""
        registry = EnhancedToolRegistry()
        
        # Regular user without admin permission
        user_permissions = {"public"}
        user_scopes = set()
        
        available = registry.list_available(user_permissions, user_scopes)
        
        # http_request requires tenant_admin permission
        names = [t.name for t in available]
        assert "http_request" not in names
    
    def test_get_openapi_spec(self):
        """Test OpenAPI specification generation"""
        registry = EnhancedToolRegistry()
        
        spec = registry.get_openapi_spec()
        
        assert "version" in spec
        assert "tools" in spec
        assert len(spec["tools"]) > 0
        
        # Check tool spec structure
        kb_search_spec = spec["tools"].get("knowledge_search")
        assert kb_search_spec is not None
        assert "name" in kb_search_spec
        assert "description" in kb_search_spec
        assert "input_schema" in kb_search_spec
        assert "output_schema" in kb_search_spec
    
    def test_tool_async_flag(self):
        """Test async execution flag on tools"""
        registry = EnhancedToolRegistry()
        
        # sql_query should be async capable
        sql_tool = registry.get_metadata("sql_query")
        assert sql_tool.is_async is True
        
        # knowledge_search is sync
        kb_tool = registry.get_metadata("knowledge_search")
        assert kb_tool.is_async is False
    
    def test_tool_timeout(self):
        """Test tool timeout settings"""
        registry = EnhancedToolRegistry()
        
        # Report generation has longer timeout
        report_tool = registry.get_metadata("generate_report")
        assert report_tool.timeout_seconds >= 120


class TestParameterSchema:
    """Parameter schema tests"""
    
    def test_string_parameter_schema(self):
        """Test string parameter JSON schema"""
        param = ParameterSchema(
            name="query",
            type="string",
            description="Search query",
            required=True,
            pattern=r"^[a-zA-Z0-9\s]+$"
        )
        
        schema = param.to_json_schema()
        
        assert schema["type"] == "string"
        assert schema["description"] == "Search query"
        assert schema["pattern"] == r"^[a-zA-Z0-9\s]+$"
    
    def test_integer_parameter_schema(self):
        """Test integer parameter JSON schema with range"""
        param = ParameterSchema(
            name="top_k",
            type="integer",
            description="Number of results",
            required=False,
            default=5,
            min_value=1,
            max_value=100
        )
        
        schema = param.to_json_schema()
        
        assert schema["type"] == "integer"
        assert schema["default"] == 5
        assert schema["minimum"] == 1
        assert schema["maximum"] == 100
    
    def test_enum_parameter_schema(self):
        """Test enum parameter JSON schema"""
        param = ParameterSchema(
            name="format",
            type="string",
            description="Output format",
            required=False,
            default="json",
            enum=["json", "xml", "csv"]
        )
        
        schema = param.to_json_schema()
        
        assert schema["enum"] == ["json", "xml", "csv"]
        assert schema["default"] == "json"
    
    def test_array_parameter_schema(self):
        """Test array parameter JSON schema"""
        param = ParameterSchema(
            name="ids",
            type="array",
            description="List of IDs",
            items_type="string"
        )
        
        schema = param.to_json_schema()
        
        assert schema["type"] == "array"
        assert schema["items"]["type"] == "string"


class TestToolMetadata:
    """Tool metadata tests"""
    
    def test_tool_metadata_to_dict(self):
        """Test tool metadata serialization"""
        metadata = ToolMetadata(
            name="test_tool",
            description="A test tool",
            version="2.0.0",
            category=ToolCategory.DATA,
            permissions={ToolPermission.PUBLIC, ToolPermission.DATA_READ},
            required_scopes={"data:read"},
            is_async=True,
            timeout_seconds=30,
            input_schema=[
                ParameterSchema(
                    name="input1",
                    type="string",
                    description="First input",
                    required=True,
                )
            ],
            output_schema=OutputSchema(
                type="object",
                description="Result object",
                properties={"result": {"type": "string"}},
            ),
        )
        
        d = metadata.to_dict()
        
        assert d["name"] == "test_tool"
        assert d["version"] == "2.0.0"
        assert d["category"] == "data"
        assert "public" in d["permissions"]
        assert d["is_async"] is True
        assert d["input_schema"]["type"] == "object"
        assert "input1" in d["input_schema"]["properties"]


class TestWorkflowModels:
    """Workflow model tests"""
    
    def test_workflow_definition_get_start_node(self):
        """Test getting start node from workflow"""
        nodes = [
            WorkflowNode(id="start", name="Start", type=NodeType.START),
            WorkflowNode(id="tool1", name="Tool 1", type=NodeType.TOOL),
            WorkflowNode(id="end", name="End", type=NodeType.END),
        ]
        
        workflow = WorkflowDefinition(
            tenant_id=1,
            name="Test Workflow",
            nodes=nodes,
            edges=[],
        )
        
        start = workflow.get_start_node()
        
        assert start is not None
        assert start.id == "start"
        assert start.type == NodeType.START
    
    def test_workflow_definition_get_end_nodes(self):
        """Test getting end nodes from workflow"""
        nodes = [
            WorkflowNode(id="start", name="Start", type=NodeType.START),
            WorkflowNode(id="end1", name="End 1", type=NodeType.END),
            WorkflowNode(id="end2", name="End 2", type=NodeType.END),
        ]
        
        workflow = WorkflowDefinition(
            tenant_id=1,
            name="Test Workflow",
            nodes=nodes,
            edges=[],
        )
        
        ends = workflow.get_end_nodes()
        
        assert len(ends) == 2
        for node in ends:
            assert node.type == NodeType.END
    
    def test_workflow_definition_get_outgoing_edges(self):
        """Test getting outgoing edges"""
        nodes = [
            WorkflowNode(id="start", name="Start", type=NodeType.START),
            WorkflowNode(id="tool1", name="Tool 1", type=NodeType.TOOL),
            WorkflowNode(id="tool2", name="Tool 2", type=NodeType.TOOL),
        ]
        edges = [
            WorkflowEdge(id="e1", source_node_id="start", target_node_id="tool1"),
            WorkflowEdge(id="e2", source_node_id="start", target_node_id="tool2"),
            WorkflowEdge(id="e3", source_node_id="tool1", target_node_id="tool2"),
        ]
        
        workflow = WorkflowDefinition(
            tenant_id=1,
            name="Test Workflow",
            nodes=nodes,
            edges=edges,
        )
        
        outgoing = workflow.get_outgoing_edges("start")
        
        assert len(outgoing) == 2
        target_ids = [e.target_node_id for e in outgoing]
        assert "tool1" in target_ids
        assert "tool2" in target_ids
    
    def test_node_execution_record(self):
        """Test node execution record"""
        from datetime import datetime
        
        node_exec = NodeExecution(
            node_id="tool1",
            node_name="Tool 1",
            node_type=NodeType.TOOL,
            status=ExecutionStatus.COMPLETED,
            input_data={"param": "value"},
            output_data={"result": "success"},
            started_at=datetime.now(),
            completed_at=datetime.now(),
            duration_ms=150.5,
        )
        
        assert node_exec.node_id == "tool1"
        assert node_exec.status == ExecutionStatus.COMPLETED
        assert node_exec.duration_ms == 150.5
    
    def test_workflow_execution_path(self):
        """Test getting execution path"""
        execution = WorkflowExecution(
            workflow_id="wf-1",
            workflow_name="Test",
            tenant_id=1,
            user_id=1,
            status=ExecutionStatus.COMPLETED,
            node_executions=[
                NodeExecution(
                    node_id="start",
                    node_name="Start",
                    node_type=NodeType.START,
                    status=ExecutionStatus.COMPLETED,
                ),
                NodeExecution(
                    node_id="tool1",
                    node_name="Tool 1",
                    node_type=NodeType.TOOL,
                    status=ExecutionStatus.COMPLETED,
                ),
                NodeExecution(
                    node_id="end",
                    node_name="End",
                    node_type=NodeType.END,
                    status=ExecutionStatus.COMPLETED,
                ),
            ],
        )
        
        path = execution.get_execution_path()
        
        assert path == ["Start", "Tool 1", "End"]


class TestToolRegistrySingleton:
    """Test singleton pattern"""
    
    def test_get_enhanced_tool_registry_singleton(self):
        """Test singleton returns same instance"""
        registry1 = get_enhanced_tool_registry()
        registry2 = get_enhanced_tool_registry()
        
        assert registry1 is registry2


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
