"""
Tests for Workflow Example Templates

Verifies:
1. All 3 examples are created correctly
2. Each example has valid structure (start/end nodes, edges)
3. Default example loads correctly
4. Examples can be exported as marketplace bundles
"""

import pytest
from app.workflow.examples import (
    get_example_workflows,
    get_default_example,
    get_example_by_name,
    get_example_bundles,
    create_simple_qa_workflow,
    create_knowledge_search_workflow,
    create_data_analysis_workflow,
)
from app.workflow.models import NodeType, WorkflowStatus
from app.workflow.marketplace import validate_bundle, import_workflow


class TestWorkflowExamples:
    """Test workflow example creation and structure"""
    
    def test_get_example_workflows_returns_three(self):
        """Should return exactly 3 example workflows"""
        examples = get_example_workflows(tenant_id=1)
        assert len(examples) == 3
    
    def test_get_example_workflows_different_ids(self):
        """Each example should have a unique ID"""
        examples = get_example_workflows(tenant_id=1)
        ids = [wf.id for wf in examples]
        assert len(ids) == len(set(ids)), "Workflow IDs should be unique"
    
    def test_get_example_workflows_correct_tenant(self):
        """All examples should have the specified tenant_id"""
        examples = get_example_workflows(tenant_id=99)
        for wf in examples:
            assert wf.tenant_id == 99
    
    def test_get_default_example(self):
        """Default example should be Simple Q&A"""
        default = get_default_example(tenant_id=1)
        assert default is not None
        assert "问答" in default.name or "Q&A" in default.name.upper()
    
    def test_get_example_by_name_valid(self):
        """Should return workflow for valid example names"""
        for name in ["simple_qa", "knowledge_search", "data_analysis"]:
            wf = get_example_by_name(tenant_id=1, name=name)
            assert wf is not None, f"Example '{name}' should exist"
            assert wf.tenant_id == 1
    
    def test_get_example_by_name_invalid(self):
        """Should return None for invalid example name"""
        wf = get_example_by_name(tenant_id=1, name="nonexistent")
        assert wf is None


class TestSimpleQAWorkflow:
    """Test Simple Q&A example structure"""
    
    @pytest.fixture
    def workflow(self):
        return create_simple_qa_workflow(tenant_id=1)
    
    def test_has_start_node(self, workflow):
        """Should have exactly one START node"""
        start_nodes = [n for n in workflow.nodes if n.type == NodeType.START]
        assert len(start_nodes) == 1
    
    def test_has_end_node(self, workflow):
        """Should have exactly one END node"""
        end_nodes = [n for n in workflow.nodes if n.type == NodeType.END]
        assert len(end_nodes) == 1
    
    def test_has_llm_node(self, workflow):
        """Should have at least one LLM node"""
        llm_nodes = [n for n in workflow.nodes if n.type == NodeType.LLM]
        assert len(llm_nodes) >= 1
    
    def test_llm_has_prompt_template(self, workflow):
        """LLM node should have a prompt template"""
        llm_node = next(n for n in workflow.nodes if n.type == NodeType.LLM)
        assert llm_node.prompt_template is not None
        assert len(llm_node.prompt_template) > 10
    
    def test_edges_connect_all_nodes(self, workflow):
        """All nodes should be connected by edges"""
        node_ids = {n.id for n in workflow.nodes}
        edge_sources = {e.source_node_id for e in workflow.edges}
        edge_targets = {e.target_node_id for e in workflow.edges}
        
        # Start should be a source, End should be a target
        start_id = workflow.get_start_node().id
        end_ids = {n.id for n in workflow.get_end_nodes()}
        
        assert start_id in edge_sources
        assert end_ids & edge_targets  # At least one end node is targeted
    
    def test_has_input_schema(self, workflow):
        """Should define input schema with 'question'"""
        assert workflow.input_schema is not None
        props = workflow.input_schema.get("properties", {})
        assert "question" in props
    
    def test_status_is_draft(self, workflow):
        """New example should be in DRAFT status"""
        assert workflow.status == WorkflowStatus.DRAFT


class TestKnowledgeSearchWorkflow:
    """Test Knowledge Search example structure"""
    
    @pytest.fixture
    def workflow(self):
        return create_knowledge_search_workflow(tenant_id=1)
    
    def test_has_tool_node(self, workflow):
        """Should have TOOL node for KB search"""
        tool_nodes = [n for n in workflow.nodes if n.type == NodeType.TOOL]
        assert len(tool_nodes) >= 1
    
    def test_tool_node_configured(self, workflow):
        """Tool node should have tool_name configured"""
        tool_node = next(n for n in workflow.nodes if n.type == NodeType.TOOL)
        assert tool_node.tool_name == "search_knowledge_base"
    
    def test_has_condition_node(self, workflow):
        """Should have CONDITION node for result checking"""
        condition_nodes = [n for n in workflow.nodes if n.type == NodeType.CONDITION]
        assert len(condition_nodes) >= 1
    
    def test_condition_has_expression(self, workflow):
        """Condition node should have condition_expr"""
        cond_node = next(n for n in workflow.nodes if n.type == NodeType.CONDITION)
        assert cond_node.condition_expr is not None
    
    def test_has_branching_edges(self, workflow):
        """Should have edges with condition_value for branching"""
        cond_edges = [e for e in workflow.edges if e.condition_value is not None]
        assert len(cond_edges) >= 2  # true and false branches


class TestDataAnalysisWorkflow:
    """Test Data Analysis example structure"""
    
    @pytest.fixture
    def workflow(self):
        return create_data_analysis_workflow(tenant_id=1)
    
    def test_has_human_node(self, workflow):
        """Should have HUMAN node for review"""
        human_nodes = [n for n in workflow.nodes if n.type == NodeType.HUMAN]
        assert len(human_nodes) >= 1
    
    def test_human_node_has_prompt(self, workflow):
        """Human node should have human_prompt"""
        human_node = next(n for n in workflow.nodes if n.type == NodeType.HUMAN)
        assert human_node.human_prompt is not None
    
    def test_has_query_tool(self, workflow):
        """Should have TOOL node for database query"""
        tool_nodes = [n for n in workflow.nodes if n.type == NodeType.TOOL]
        assert len(tool_nodes) >= 1
        tool_names = [n.tool_name for n in tool_nodes]
        assert "query_database" in tool_names
    
    def test_has_multiple_llm_nodes(self, workflow):
        """Should have multiple LLM nodes (interpret + error handling)"""
        llm_nodes = [n for n in workflow.nodes if n.type == NodeType.LLM]
        assert len(llm_nodes) >= 2


class TestExampleBundles:
    """Test marketplace bundle export"""
    
    def test_get_example_bundles_returns_three(self):
        """Should export 3 bundles"""
        bundles = get_example_bundles()
        assert len(bundles) == 3
    
    def test_bundles_are_valid(self):
        """All bundles should pass validation"""
        bundles = get_example_bundles()
        for bundle in bundles:
            errors = validate_bundle(bundle)
            assert errors == [], f"Bundle validation failed: {errors}"
    
    def test_bundles_have_format_version(self):
        """All bundles should have format_version"""
        bundles = get_example_bundles()
        for bundle in bundles:
            assert "format_version" in bundle
            assert bundle["format_version"] == "1.0"
    
    def test_bundles_can_be_reimported(self):
        """Bundles should be importable back to workflows"""
        bundles = get_example_bundles()
        for bundle in bundles:
            workflow = import_workflow(bundle, tenant_id=42)
            assert workflow is not None
            assert workflow.tenant_id == 42
            assert workflow.status == WorkflowStatus.DRAFT


class TestWorkflowStructureIntegrity:
    """Test structural integrity across all examples"""
    
    @pytest.fixture
    def all_workflows(self):
        return get_example_workflows(tenant_id=1)
    
    def test_all_have_names(self, all_workflows):
        """All workflows should have names"""
        for wf in all_workflows:
            assert wf.name is not None
            assert len(wf.name) > 0
    
    def test_all_have_descriptions(self, all_workflows):
        """All workflows should have descriptions"""
        for wf in all_workflows:
            assert wf.description is not None
            assert len(wf.description) > 10
    
    def test_all_nodes_have_positions(self, all_workflows):
        """All nodes should have position coordinates"""
        for wf in all_workflows:
            for node in wf.nodes:
                assert node.position_x >= 0
                assert node.position_y >= 0
    
    def test_all_edges_reference_valid_nodes(self, all_workflows):
        """All edges should reference existing nodes"""
        for wf in all_workflows:
            node_ids = {n.id for n in wf.nodes}
            for edge in wf.edges:
                assert edge.source_node_id in node_ids, \
                    f"Edge {edge.id} references invalid source: {edge.source_node_id}"
                assert edge.target_node_id in node_ids, \
                    f"Edge {edge.id} references invalid target: {edge.target_node_id}"
    
    def test_no_orphan_nodes(self, all_workflows):
        """No nodes should be disconnected (except START can have no incoming)"""
        for wf in all_workflows:
            for node in wf.nodes:
                incoming = wf.get_incoming_edges(node.id)
                outgoing = wf.get_outgoing_edges(node.id)
                
                if node.type == NodeType.START:
                    assert len(outgoing) > 0, f"START node {node.id} has no outgoing edges"
                elif node.type == NodeType.END:
                    assert len(incoming) > 0, f"END node {node.id} has no incoming edges"
                else:
                    assert len(incoming) > 0 or len(outgoing) > 0, \
                        f"Node {node.id} ({node.name}) is orphaned"
