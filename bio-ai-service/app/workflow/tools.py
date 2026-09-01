"""
内置工具库

提供工作流可调用的工具集合
"""

from typing import Dict, Any, Optional, List, Callable, Awaitable
from dataclasses import dataclass, field
from abc import ABC, abstractmethod
import json
import httpx

from app.core.logging import get_logger
from app.rag.llm import get_llm_manager

logger = get_logger(__name__)


@dataclass
class ToolParameter:
    """工具参数定义"""
    name: str
    type: str  # string, number, boolean, object, array
    description: str
    required: bool = True
    default: Any = None


@dataclass
class ToolDefinition:
    """工具定义"""
    name: str
    description: str
    parameters: List[ToolParameter] = field(default_factory=list)
    category: str = "general"


class BaseTool(ABC):
    """工具基类"""
    
    @property
    @abstractmethod
    def definition(self) -> ToolDefinition:
        """工具定义"""
        pass
    
    @abstractmethod
    async def execute(self, params: Dict[str, Any], context: Dict[str, Any]) -> Dict[str, Any]:
        """
        执行工具
        
        Args:
            params: 工具参数
            context: 执行上下文（包含租户ID、用户ID等）
        
        Returns:
            执行结果
        """
        pass


class KnowledgeSearchTool(BaseTool):
    """知识库搜索工具"""
    
    @property
    def definition(self) -> ToolDefinition:
        return ToolDefinition(
            name="knowledge_search",
            description="在知识库中搜索相关内容",
            parameters=[
                ToolParameter("knowledge_base_id", "string", "知识库ID"),
                ToolParameter("query", "string", "搜索查询"),
                ToolParameter("top_k", "number", "返回结果数量", required=False, default=5)
            ],
            category="knowledge"
        )
    
    async def execute(self, params: Dict[str, Any], context: Dict[str, Any]) -> Dict[str, Any]:
        """执行知识库搜索"""
        from app.rag.retriever import get_retriever
        
        kb_id = params.get("knowledge_base_id")
        query = params.get("query")
        top_k = params.get("top_k", 5)
        tenant_id = context.get("tenant_id")
        
        if not kb_id or not query:
            return {"success": False, "error": "缺少必要参数"}
        
        try:
            retriever = get_retriever()
            results = await retriever.search(
                knowledge_base_id=kb_id,
                query=query,
                tenant_id=tenant_id,
                top_k=top_k
            )
            
            return {
                "success": True,
                "results": results,
                "count": len(results)
            }
        except Exception as e:
            logger.error(f"Knowledge search failed: {e}")
            return {"success": False, "error": str(e)}


class SQLQueryTool(BaseTool):
    """SQL查询工具（Text-to-SQL）"""
    
    @property
    def definition(self) -> ToolDefinition:
        return ToolDefinition(
            name="sql_query",
            description="使用自然语言查询数据库",
            parameters=[
                ToolParameter("datasource_id", "string", "数据源ID"),
                ToolParameter("question", "string", "查询问题（自然语言）"),
                ToolParameter("interpret", "boolean", "是否AI解读结果", required=False, default=True)
            ],
            category="data"
        )
    
    async def execute(self, params: Dict[str, Any], context: Dict[str, Any]) -> Dict[str, Any]:
        """执行SQL查询 - 使用统一 Pipeline"""
        from app.datasource import get_datasource_manager
        from app.text2sql import (
            get_pipeline, PipelineOptions, UserContext, 
            ResultInterpreter, SQLExecutionResult
        )
        
        ds_id = params.get("datasource_id")
        question = params.get("question")
        interpret = params.get("interpret", True)
        tenant_id = context.get("tenant_id")
        user_id = context.get("user_id", 0)
        
        if not ds_id or not question:
            return {"success": False, "error": "缺少必要参数"}
        
        try:
            ds_manager = get_datasource_manager()
            
            # 获取数据源
            datasource = await ds_manager.get_datasource(ds_id, tenant_id)
            if not datasource:
                return {"success": False, "error": "数据源不存在"}
            
            # 获取Schema
            schema = await ds_manager.get_schema(ds_id, tenant_id, include_stats=True)
            if not schema:
                return {"success": False, "error": "无法获取Schema"}
            
            # 获取引擎
            engine = ds_manager.get_engine(ds_id)
            if not engine:
                return {"success": False, "error": "数据库连接不可用"}
            
            # 使用统一 Pipeline
            pipeline = get_pipeline()
            user_ctx = UserContext(
                tenant_id=tenant_id,
                user_id=user_id,
                is_admin=context.get("is_admin", True),
                dept_ids=context.get("dept_ids", []),
            )
            options = PipelineOptions(
                top_k=10,
                max_retries=2,
                enable_repair=True,
                enable_tenant_filter=True,
                enable_dept_filter=context.get("enable_dept_permission", False),
            )
            
            pipeline_result = await pipeline.run(
                question=question,
                tables=schema.tables,
                engine=engine,
                dialect=datasource.type.value,
                user_ctx=user_ctx,
                options=options,
            )
            
            if not pipeline_result.success:
                return {
                    "success": False, 
                    "error": pipeline_result.error, 
                    "sql": pipeline_result.final_sql or pipeline_result.generated_sql
                }
            
            # AI解读
            interpretation = None
            if interpret and pipeline_result.rows:
                interpreter = ResultInterpreter()
                exec_result = SQLExecutionResult(
                    success=True,
                    columns=pipeline_result.columns,
                    rows=pipeline_result.rows,
                    row_count=pipeline_result.row_count,
                    execution_time_ms=pipeline_result.execution_time_ms,
                    truncated=pipeline_result.truncated,
                )
                interpretation = await interpreter.interpret(
                    question, pipeline_result.final_sql, exec_result
                )
            
            return {
                "success": True,
                "sql": pipeline_result.final_sql,
                "columns": pipeline_result.columns,
                "rows": pipeline_result.rows[:100],
                "row_count": pipeline_result.row_count,
                "interpretation": interpretation
            }
            
        except Exception as e:
            logger.error(f"SQL query failed: {e}")
            return {"success": False, "error": str(e)}


class DataAnalysisTool(BaseTool):
    """数据分析工具"""
    
    @property
    def definition(self) -> ToolDefinition:
        return ToolDefinition(
            name="analyze_data",
            description="使用AI分析数据",
            parameters=[
                ToolParameter("data", "object", "待分析的数据"),
                ToolParameter("question", "string", "分析问题或目标"),
                ToolParameter("analysis_type", "string", "分析类型", required=False, default="general")
            ],
            category="analysis"
        )
    
    async def execute(self, params: Dict[str, Any], context: Dict[str, Any]) -> Dict[str, Any]:
        """执行数据分析 — via Agent Skill Orchestrator with LLM fallback"""
        data = params.get("data")
        question = params.get("question")
        analysis_type = params.get("analysis_type", "general")
        
        if not data or not question:
            return {"success": False, "error": "缺少必要参数"}

        # Extract columns/rows from data if structured
        columns = []
        rows = []
        if isinstance(data, dict):
            columns = data.get("columns", [])
            rows = data.get("rows", [])
        elif isinstance(data, list) and data:
            if isinstance(data[0], dict):
                rows = data
                columns = list(data[0].keys())

        # Try skill orchestrator first
        if columns and rows:
            try:
                from app.agent.skills.builtin import register_builtin_skills
                from app.agent.skills.orchestrator import get_orchestrator
                from app.agent.skills.base import SkillContext, IntentType as SkillIntentType

                register_builtin_skills()

                skill_ctx = SkillContext(
                    tenant_id=context.get("tenant_id", 1),
                    user_id=context.get("user_id", 0),
                    question=question,
                    columns=columns,
                    rows=rows,
                    row_count=len(rows),
                    intent=SkillIntentType.UNKNOWN,
                )

                orchestrator = get_orchestrator()
                result = await orchestrator.run(
                    context=skill_ctx,
                    requested_skill=analysis_type if analysis_type != "general" else None,
                    mode="manual" if analysis_type != "general" else "auto",
                )

                if result.success:
                    return {
                        "success": True,
                        "analysis": result.summary,
                        "insights": result.insights,
                        "followups": result.followups,
                        "viz_suggestion": result.viz_override or {},
                        "analysis_type": analysis_type,
                        "skill_used": result.skill_name,
                    }
            except Exception as e:
                logger.warning(f"Skill orchestrator unavailable in workflow tool: {e}")

        # Fallback to LLM-based analysis
        try:
            llm_manager = get_llm_manager()
            
            prompt = f"""请分析以下数据并回答问题。

## 数据
{json.dumps(data, ensure_ascii=False, indent=2) if isinstance(data, (dict, list)) else str(data)}

## 问题
{question}

## 分析类型
{analysis_type}

请提供详细的分析结果和洞察。
"""
            
            messages = [
                {"role": "system", "content": "你是一个专业的数据分析师，擅长从数据中发现洞察。"},
                {"role": "user", "content": prompt}
            ]
            
            response = await llm_manager.generate_with_fallback(
                messages=messages,
                temperature=0.7,
                max_tokens=2048
            )
            
            return {
                "success": True,
                "analysis": response.content,
                "analysis_type": analysis_type
            }
            
        except Exception as e:
            logger.error(f"Data analysis failed: {e}")
            return {"success": False, "error": str(e)}


class ReportGenerationTool(BaseTool):
    """报告生成工具"""
    
    @property
    def definition(self) -> ToolDefinition:
        return ToolDefinition(
            name="generate_report",
            description="生成分析报告",
            parameters=[
                ToolParameter("title", "string", "报告标题"),
                ToolParameter("content", "object", "报告内容（可包含多个section）"),
                ToolParameter("format", "string", "输出格式", required=False, default="markdown")
            ],
            category="report"
        )
    
    async def execute(self, params: Dict[str, Any], context: Dict[str, Any]) -> Dict[str, Any]:
        """生成报告"""
        title = params.get("title")
        content = params.get("content", {})
        output_format = params.get("format", "markdown")
        
        if not title:
            return {"success": False, "error": "缺少报告标题"}
        
        try:
            # 构建Markdown报告
            report_lines = [f"# {title}\n"]
            report_lines.append(f"生成时间: {context.get('timestamp', 'N/A')}\n")
            
            if isinstance(content, dict):
                for section_title, section_content in content.items():
                    report_lines.append(f"\n## {section_title}\n")
                    if isinstance(section_content, str):
                        report_lines.append(section_content)
                    else:
                        report_lines.append(json.dumps(section_content, ensure_ascii=False, indent=2))
            else:
                report_lines.append(str(content))
            
            report = "\n".join(report_lines)
            
            return {
                "success": True,
                "report": report,
                "format": output_format
            }
            
        except Exception as e:
            logger.error(f"Report generation failed: {e}")
            return {"success": False, "error": str(e)}


class HttpRequestTool(BaseTool):
    """HTTP请求工具"""
    
    @property
    def definition(self) -> ToolDefinition:
        return ToolDefinition(
            name="http_request",
            description="发送HTTP请求",
            parameters=[
                ToolParameter("url", "string", "请求URL"),
                ToolParameter("method", "string", "请求方法", required=False, default="GET"),
                ToolParameter("headers", "object", "请求头", required=False),
                ToolParameter("body", "object", "请求体", required=False),
                ToolParameter("timeout", "number", "超时时间(秒)", required=False, default=30)
            ],
            category="http"
        )
    
    async def execute(self, params: Dict[str, Any], context: Dict[str, Any]) -> Dict[str, Any]:
        """发送HTTP请求"""
        url = params.get("url")
        method = params.get("method", "GET").upper()
        headers = params.get("headers", {})
        body = params.get("body")
        timeout = params.get("timeout", 30)
        
        if not url:
            return {"success": False, "error": "缺少URL"}
        
        # 安全检查：禁止访问内部网络
        if any(x in url.lower() for x in ["localhost", "127.0.0.1", "0.0.0.0", "internal"]):
            return {"success": False, "error": "禁止访问内部网络"}
        
        try:
            async with httpx.AsyncClient(timeout=timeout) as client:
                if method == "GET":
                    response = await client.get(url, headers=headers)
                elif method == "POST":
                    response = await client.post(url, headers=headers, json=body)
                elif method == "PUT":
                    response = await client.put(url, headers=headers, json=body)
                elif method == "DELETE":
                    response = await client.delete(url, headers=headers)
                else:
                    return {"success": False, "error": f"不支持的请求方法: {method}"}
            
            # 尝试解析JSON
            try:
                response_data = response.json()
            except Exception:
                response_data = response.text
            
            return {
                "success": True,
                "status_code": response.status_code,
                "data": response_data,
                "headers": dict(response.headers)
            }
            
        except Exception as e:
            logger.error(f"HTTP request failed: {e}")
            return {"success": False, "error": str(e)}


class SendNotificationTool(BaseTool):
    """发送通知工具"""
    
    @property
    def definition(self) -> ToolDefinition:
        return ToolDefinition(
            name="send_notification",
            description="发送通知消息",
            parameters=[
                ToolParameter("channel", "string", "通知渠道: email/webhook/log"),
                ToolParameter("title", "string", "通知标题"),
                ToolParameter("message", "string", "通知内容"),
                ToolParameter("recipients", "array", "接收者列表", required=False)
            ],
            category="notification"
        )
    
    async def execute(self, params: Dict[str, Any], context: Dict[str, Any]) -> Dict[str, Any]:
        """发送通知"""
        channel = params.get("channel", "log")
        title = params.get("title")
        message = params.get("message")
        recipients = params.get("recipients", [])
        
        if not title or not message:
            return {"success": False, "error": "缺少标题或内容"}
        
        try:
            if channel == "log":
                # 日志通知
                logger.info(f"[Notification] {title}: {message}")
                return {"success": True, "channel": "log", "message": "已记录日志"}
            
            elif channel == "webhook":
                # Webhook通知
                webhook_url = context.get("webhook_url")
                if not webhook_url:
                    return {"success": False, "error": "未配置Webhook URL"}
                
                async with httpx.AsyncClient(timeout=10) as client:
                    await client.post(webhook_url, json={
                        "title": title,
                        "message": message,
                        "timestamp": str(context.get("timestamp"))
                    })
                
                return {"success": True, "channel": "webhook", "message": "已发送Webhook"}
            
            elif channel == "email":
                # 邮件通知（模拟）
                logger.info(f"[Email] To: {recipients}, Subject: {title}")
                return {"success": True, "channel": "email", "message": f"已发送邮件到 {len(recipients)} 个收件人"}
            
            else:
                return {"success": False, "error": f"不支持的通知渠道: {channel}"}
            
        except Exception as e:
            logger.error(f"Send notification failed: {e}")
            return {"success": False, "error": str(e)}


class ToolRegistry:
    """工具注册表"""
    
    def __init__(self):
        self._tools: Dict[str, BaseTool] = {}
        self._register_builtin_tools()
    
    def _register_builtin_tools(self):
        """注册内置工具"""
        builtin_tools = [
            KnowledgeSearchTool(),
            SQLQueryTool(),
            DataAnalysisTool(),
            ReportGenerationTool(),
            HttpRequestTool(),
            SendNotificationTool()
        ]
        
        for tool in builtin_tools:
            self.register(tool)
    
    def register(self, tool: BaseTool):
        """注册工具"""
        self._tools[tool.definition.name] = tool
        logger.debug(f"Registered tool: {tool.definition.name}")
    
    def get(self, name: str) -> Optional[BaseTool]:
        """获取工具"""
        return self._tools.get(name)
    
    def list_tools(self) -> List[ToolDefinition]:
        """列出所有工具"""
        return [tool.definition for tool in self._tools.values()]
    
    def list_by_category(self, category: str) -> List[ToolDefinition]:
        """按分类列出工具"""
        return [
            tool.definition for tool in self._tools.values()
            if tool.definition.category == category
        ]
    
    async def execute(
        self, 
        tool_name: str, 
        params: Dict[str, Any], 
        context: Dict[str, Any]
    ) -> Dict[str, Any]:
        """执行工具"""
        tool = self.get(tool_name)
        if not tool:
            return {"success": False, "error": f"工具不存在: {tool_name}"}
        
        return await tool.execute(params, context)


# 全局工具注册表
_tool_registry: Optional[ToolRegistry] = None


def get_tool_registry() -> ToolRegistry:
    """获取工具注册表"""
    global _tool_registry
    if _tool_registry is None:
        _tool_registry = ToolRegistry()
    return _tool_registry
