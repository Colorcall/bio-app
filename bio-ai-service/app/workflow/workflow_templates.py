"""
预置工作流模板

提供常用工作流模板，用户可直接使用或基于模板修改
"""

from typing import List, Optional, Dict, Any

from app.workflow.models import (
    NodeType,
    WorkflowStatus,
    WorkflowNode,
    WorkflowEdge,
    WorkflowDefinition
)


class WorkflowTemplates:
    """工作流模板管理器"""
    
    @staticmethod
    def get_smart_qa_template(tenant_id: int) -> WorkflowDefinition:
        """
        智能问答工作流模板
        
        流程：知识库搜索 → 检查结果 → (有结果)LLM回答 / (无结果)SQL查询 → LLM回答
        """
        nodes = [
            # 开始节点
            WorkflowNode(
                id="start",
                name="开始",
                type=NodeType.START,
                position_x=100,
                position_y=200
            ),
            # 知识库搜索
            WorkflowNode(
                id="kb_search",
                name="知识库搜索",
                type=NodeType.TOOL,
                tool_name="knowledge_search",
                tool_params={
                    "knowledge_base_id": "{{kb_id}}",
                    "query": "{{question}}",
                    "top_k": 5
                },
                position_x=250,
                position_y=200
            ),
            # 检查结果
            WorkflowNode(
                id="check_result",
                name="检查搜索结果",
                type=NodeType.CONDITION,
                condition_expr="{{kb_search}}.count > 0",
                position_x=450,
                position_y=200
            ),
            # 有结果分支 - LLM回答
            WorkflowNode(
                id="llm_answer_kb",
                name="基于知识库回答",
                type=NodeType.LLM,
                prompt_template="""根据以下知识库内容回答用户问题：

知识库内容：
{{kb_search.results}}

用户问题：{{question}}

请基于知识库内容准确回答，如果内容不足以回答问题，请说明。""",
                temperature=0.7,
                position_x=400,
                position_y=100
            ),
            # 无结果分支 - SQL查询
            WorkflowNode(
                id="sql_query",
                name="数据库查询",
                type=NodeType.TOOL,
                tool_name="sql_query",
                tool_params={
                    "datasource_id": "{{datasource_id}}",
                    "question": "{{question}}",
                    "interpret": True
                },
                position_x=400,
                position_y=300
            ),
            # SQL查询后LLM回答
            WorkflowNode(
                id="llm_answer_sql",
                name="基于数据回答",
                type=NodeType.LLM,
                prompt_template="""根据数据库查询结果回答用户问题：

查询结果：
{{sql_query}}

用户问题：{{question}}

请基于查询结果给出分析和回答。""",
                temperature=0.7,
                position_x=550,
                position_y=300
            ),
            # 结束节点
            WorkflowNode(
                id="end",
                name="结束",
                type=NodeType.END,
                position_x=700,
                position_y=200
            )
        ]
        
        edges = [
            WorkflowEdge(id="e1", source_node_id="start", target_node_id="kb_search"),
            WorkflowEdge(id="e2", source_node_id="kb_search", target_node_id="check_result"),
            WorkflowEdge(id="e3", source_node_id="check_result", target_node_id="llm_answer_kb", condition_value="true", label="有结果"),
            WorkflowEdge(id="e4", source_node_id="check_result", target_node_id="sql_query", condition_value="false", label="无结果"),
            WorkflowEdge(id="e5", source_node_id="llm_answer_kb", target_node_id="end"),
            WorkflowEdge(id="e6", source_node_id="sql_query", target_node_id="llm_answer_sql"),
            WorkflowEdge(id="e7", source_node_id="llm_answer_sql", target_node_id="end")
        ]
        
        return WorkflowDefinition(
            tenant_id=tenant_id,
            name="智能问答工作流",
            description="先搜索知识库，如果没有结果则查询数据库，最后用AI回答",
            nodes=nodes,
            edges=edges,
            input_schema={
                "question": {"type": "string", "description": "用户问题", "required": True},
                "kb_id": {"type": "string", "description": "知识库ID", "required": False},
                "datasource_id": {"type": "string", "description": "数据源ID", "required": False}
            },
            status=WorkflowStatus.ACTIVE
        )
    
    @staticmethod
    def get_data_analysis_report_template(tenant_id: int) -> WorkflowDefinition:
        """
        数据分析报告工作流模板
        
        流程：查询数据 → AI分析 → 生成报告 → 通知
        """
        nodes = [
            WorkflowNode(
                id="start",
                name="开始",
                type=NodeType.START,
                position_x=100,
                position_y=200
            ),
            WorkflowNode(
                id="query_data",
                name="查询数据",
                type=NodeType.TOOL,
                tool_name="sql_query",
                tool_params={
                    "datasource_id": "{{datasource_id}}",
                    "question": "{{query_question}}",
                    "interpret": False
                },
                position_x=250,
                position_y=200
            ),
            WorkflowNode(
                id="analyze_data",
                name="AI分析",
                type=NodeType.TOOL,
                tool_name="analyze_data",
                tool_params={
                    "data": "{{query_data}}",
                    "question": "{{analysis_goal}}",
                    "analysis_type": "{{analysis_type}}"
                },
                position_x=400,
                position_y=200
            ),
            WorkflowNode(
                id="generate_report",
                name="生成报告",
                type=NodeType.TOOL,
                tool_name="generate_report",
                tool_params={
                    "title": "{{report_title}}",
                    "content": {
                        "数据概况": "{{query_data}}",
                        "分析结果": "{{analyze_data.analysis}}"
                    },
                    "format": "markdown"
                },
                position_x=550,
                position_y=200
            ),
            WorkflowNode(
                id="send_notification",
                name="发送通知",
                type=NodeType.TOOL,
                tool_name="send_notification",
                tool_params={
                    "channel": "log",
                    "title": "报告已生成",
                    "message": "报告【{{report_title}}】已生成完成"
                },
                position_x=700,
                position_y=200
            ),
            WorkflowNode(
                id="end",
                name="结束",
                type=NodeType.END,
                position_x=850,
                position_y=200
            )
        ]
        
        edges = [
            WorkflowEdge(id="e1", source_node_id="start", target_node_id="query_data"),
            WorkflowEdge(id="e2", source_node_id="query_data", target_node_id="analyze_data"),
            WorkflowEdge(id="e3", source_node_id="analyze_data", target_node_id="generate_report"),
            WorkflowEdge(id="e4", source_node_id="generate_report", target_node_id="send_notification"),
            WorkflowEdge(id="e5", source_node_id="send_notification", target_node_id="end")
        ]
        
        return WorkflowDefinition(
            tenant_id=tenant_id,
            name="数据分析报告工作流",
            description="查询数据、AI分析、生成报告、发送通知",
            nodes=nodes,
            edges=edges,
            input_schema={
                "datasource_id": {"type": "string", "description": "数据源ID", "required": True},
                "query_question": {"type": "string", "description": "数据查询问题", "required": True},
                "analysis_goal": {"type": "string", "description": "分析目标", "required": True},
                "analysis_type": {"type": "string", "description": "分析类型", "required": False, "default": "general"},
                "report_title": {"type": "string", "description": "报告标题", "required": True}
            },
            status=WorkflowStatus.ACTIVE
        )
    
    @staticmethod
    def get_species_monitoring_alert_template(tenant_id: int) -> WorkflowDefinition:
        """
        物种监测预警工作流模板
        
        流程：获取数据 → 对比分析 → 条件判断 → (异常)发送预警 / (正常)记录日志
        """
        nodes = [
            WorkflowNode(
                id="start",
                name="开始",
                type=NodeType.START,
                position_x=100,
                position_y=200
            ),
            WorkflowNode(
                id="fetch_current",
                name="获取当前数据",
                type=NodeType.TOOL,
                tool_name="sql_query",
                tool_params={
                    "datasource_id": "{{datasource_id}}",
                    "question": "{{current_query}}",
                    "interpret": False
                },
                position_x=250,
                position_y=200
            ),
            WorkflowNode(
                id="analyze_trend",
                name="趋势分析",
                type=NodeType.TOOL,
                tool_name="analyze_data",
                tool_params={
                    "data": "{{fetch_current}}",
                    "question": "分析数据变化趋势，判断是否存在异常",
                    "analysis_type": "trend"
                },
                position_x=400,
                position_y=200
            ),
            WorkflowNode(
                id="check_anomaly",
                name="异常判断",
                type=NodeType.CONDITION,
                condition_expr="{{analyze_trend}}.analysis contains '异常' or {{analyze_trend}}.analysis contains '下降' or {{analyze_trend}}.analysis contains '风险'",
                position_x=550,
                position_y=200
            ),
            # 异常分支
            WorkflowNode(
                id="human_review",
                name="人工确认",
                type=NodeType.HUMAN,
                human_prompt="检测到潜在异常，请确认是否发送预警？\n\n分析结果：{{analyze_trend.analysis}}",
                timeout_seconds=3600,
                position_x=550,
                position_y=100
            ),
            WorkflowNode(
                id="send_alert",
                name="发送预警",
                type=NodeType.TOOL,
                tool_name="send_notification",
                tool_params={
                    "channel": "webhook",
                    "title": "物种监测预警",
                    "message": "{{analyze_trend.analysis}}",
                    "recipients": ["{{alert_recipients}}"]
                },
                position_x=700,
                position_y=100
            ),
            # 正常分支
            WorkflowNode(
                id="log_normal",
                name="记录正常",
                type=NodeType.TOOL,
                tool_name="send_notification",
                tool_params={
                    "channel": "log",
                    "title": "监测正常",
                    "message": "本次监测未发现异常"
                },
                position_x=700,
                position_y=300
            ),
            WorkflowNode(
                id="end",
                name="结束",
                type=NodeType.END,
                position_x=850,
                position_y=200
            )
        ]
        
        edges = [
            WorkflowEdge(id="e1", source_node_id="start", target_node_id="fetch_current"),
            WorkflowEdge(id="e2", source_node_id="fetch_current", target_node_id="analyze_trend"),
            WorkflowEdge(id="e3", source_node_id="analyze_trend", target_node_id="check_anomaly"),
            WorkflowEdge(id="e4", source_node_id="check_anomaly", target_node_id="human_review", condition_value="true", label="异常"),
            WorkflowEdge(id="e5", source_node_id="check_anomaly", target_node_id="log_normal", condition_value="false", label="正常"),
            WorkflowEdge(id="e6", source_node_id="human_review", target_node_id="send_alert"),
            WorkflowEdge(id="e7", source_node_id="send_alert", target_node_id="end"),
            WorkflowEdge(id="e8", source_node_id="log_normal", target_node_id="end")
        ]
        
        return WorkflowDefinition(
            tenant_id=tenant_id,
            name="物种监测预警工作流",
            description="定期监测物种数据变化，发现异常时发送预警",
            nodes=nodes,
            edges=edges,
            input_schema={
                "datasource_id": {"type": "string", "description": "数据源ID", "required": True},
                "current_query": {"type": "string", "description": "当前数据查询", "required": True},
                "alert_recipients": {"type": "array", "description": "预警接收人", "required": False}
            },
            status=WorkflowStatus.ACTIVE
        )
    
    @classmethod
    def list_templates(cls) -> List[Dict[str, Any]]:
        """列出所有可用模板"""
        return [
            {
                "id": "smart_qa",
                "name": "智能问答工作流",
                "description": "先搜索知识库，如果没有结果则查询数据库",
                "node_count": 7,
                "category": "qa"
            },
            {
                "id": "data_analysis_report",
                "name": "数据分析报告工作流",
                "description": "查询数据、AI分析、生成报告、发送通知",
                "node_count": 6,
                "category": "report"
            },
            {
                "id": "species_monitoring_alert",
                "name": "物种监测预警工作流",
                "description": "监测物种数据变化，异常时发送预警",
                "node_count": 8,
                "category": "monitoring"
            }
        ]
    
    @classmethod
    def get_template(cls, template_id: str, tenant_id: int) -> Optional[WorkflowDefinition]:
        """获取指定模板"""
        templates = {
            "smart_qa": cls.get_smart_qa_template,
            "data_analysis_report": cls.get_data_analysis_report_template,
            "species_monitoring_alert": cls.get_species_monitoring_alert_template
        }
        
        func = templates.get(template_id)
        if func:
            return func(tenant_id)
        return None


# 全局模板管理器
_workflow_templates: Optional[WorkflowTemplates] = None


def get_workflow_templates() -> WorkflowTemplates:
    """获取工作流模板管理器"""
    global _workflow_templates
    if _workflow_templates is None:
        _workflow_templates = WorkflowTemplates()
    return _workflow_templates
