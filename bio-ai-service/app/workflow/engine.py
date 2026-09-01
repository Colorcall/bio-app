"""
工作流执行引擎

负责DAG工作流的执行、状态管理、条件分支等
"""

import time
import asyncio
from typing import Dict, Any, Optional, List
from datetime import datetime
from copy import deepcopy

from app.core.logging import get_logger
from app.rag.llm import get_llm_manager
from app.repositories.workflow_repo import WorkflowRepository
from app.workflow.models import (
    NodeType,
    ExecutionStatus,
    WorkflowDefinition,
    WorkflowNode,
    WorkflowEdge,
    WorkflowExecution,
    NodeExecution
)
from app.workflow.tools import get_tool_registry

logger = get_logger(__name__)


class WorkflowEngine:
    """
    工作流执行引擎
    
    支持:
    - DAG结构执行
    - 条件分支
    - 并行执行
    - 人工确认节点
    - 执行状态持久化
    """
    
    def __init__(self):
        self._executions: Dict[str, WorkflowExecution] = {}
        self._workflows: Dict[str, WorkflowDefinition] = {}  # in-memory cache
        self._pending_human_nodes: Dict[str, Dict[str, Any]] = {}  # {execution_id: {node_id: ...}}
        self._repo = WorkflowRepository()
    
    # ========== 工作流管理 ==========
    
    def save_workflow(self, workflow: WorkflowDefinition):
        """保存工作流定义 (persisted to DB)"""
        self._workflows[workflow.id] = workflow
        try:
            self._repo.save({
                "id": workflow.id,
                "tenant_id": workflow.tenant_id,
                "name": workflow.name,
                "description": workflow.description,
                "nodes": [n.model_dump() for n in workflow.nodes],
                "edges": [e.model_dump() for e in workflow.edges],
                "input_schema": workflow.input_schema,
                "output_schema": workflow.output_schema,
                "status": workflow.status.value if hasattr(workflow.status, 'value') else workflow.status,
                "version": workflow.version,
                "execution_count": workflow.execution_count,
                "success_count": workflow.success_count,
            })
        except Exception as e:
            logger.warning(f"Failed to persist workflow {workflow.id} to DB: {e}")
    
    def get_workflow(self, workflow_id: str, tenant_id: int) -> Optional[WorkflowDefinition]:
        """获取工作流定义 (from cache or DB)"""
        # Check in-memory cache first
        workflow = self._workflows.get(workflow_id)
        if workflow and workflow.tenant_id == tenant_id:
            return workflow
        # Fallback to DB
        try:
            data = self._repo.get(workflow_id, tenant_id)
            if data:
                wf = self._dict_to_workflow(data)
                self._workflows[wf.id] = wf
                return wf
        except Exception as e:
            logger.warning(f"Failed to load workflow {workflow_id} from DB: {e}")
        return None
    
    def list_workflows(self, tenant_id: int) -> List[WorkflowDefinition]:
        """列出租户的所有工作流 (from DB)"""
        try:
            rows = self._repo.list_all(tenant_id)
            workflows = []
            for data in rows:
                wf = self._dict_to_workflow(data)
                self._workflows[wf.id] = wf  # refresh cache
                workflows.append(wf)
            return workflows
        except Exception as e:
            logger.warning(f"Failed to list workflows from DB: {e}")
            # Fallback to in-memory
            return [wf for wf in self._workflows.values() if wf.tenant_id == tenant_id]
    
    def delete_workflow(self, workflow_id: str, tenant_id: int) -> bool:
        """删除工作流 (soft-delete in DB)"""
        removed_from_cache = self._workflows.pop(workflow_id, None) is not None
        try:
            return self._repo.delete(workflow_id, tenant_id) or removed_from_cache
        except Exception as e:
            logger.warning(f"Failed to delete workflow {workflow_id} from DB: {e}")
            return removed_from_cache
    
    @staticmethod
    def _dict_to_workflow(data: Dict[str, Any]) -> WorkflowDefinition:
        """Convert DB dict back to WorkflowDefinition pydantic model."""
        nodes = [WorkflowNode(**n) for n in (data.get("nodes") or [])]
        edges = [WorkflowEdge(**e) for e in (data.get("edges") or [])]
        return WorkflowDefinition(
            id=data["id"],
            tenant_id=data["tenant_id"],
            name=data["name"],
            description=data.get("description"),
            nodes=nodes,
            edges=edges,
            input_schema=data.get("input_schema") or {},
            output_schema=data.get("output_schema") or {},
            status=data.get("status", "draft"),
            version=data.get("version", 1),
            execution_count=data.get("execution_count", 0),
            success_count=data.get("success_count", 0),
        )
    
    # ========== 工作流执行 ==========
    
    async def execute(
        self,
        workflow: WorkflowDefinition,
        input_data: Dict[str, Any],
        user_id: int,
        async_mode: bool = False
    ) -> WorkflowExecution:
        """
        执行工作流
        
        Args:
            workflow: 工作流定义
            input_data: 输入参数
            user_id: 执行用户ID
            async_mode: 是否异步执行
        
        Returns:
            WorkflowExecution
        """
        # 创建执行记录
        execution = WorkflowExecution(
            workflow_id=workflow.id,
            workflow_name=workflow.name,
            tenant_id=workflow.tenant_id,
            user_id=user_id,
            status=ExecutionStatus.RUNNING,
            input_data=input_data,
            context={"tenant_id": workflow.tenant_id, "user_id": user_id},
            started_at=datetime.now()
        )
        
        self._executions[execution.id] = execution
        
        # 更新工作流统计
        workflow.execution_count += 1
        
        if async_mode:
            # 异步执行
            asyncio.create_task(self._execute_workflow(execution, workflow))
            return execution
        else:
            # 同步执行
            await self._execute_workflow(execution, workflow)
            return execution
    
    async def _execute_workflow(
        self,
        execution: WorkflowExecution,
        workflow: WorkflowDefinition
    ):
        """执行工作流主流程"""
        try:
            # 获取开始节点
            start_node = workflow.get_start_node()
            if not start_node:
                raise ValueError("工作流缺少开始节点")
            
            # 初始化上下文
            execution.context["input"] = execution.input_data
            execution.context["timestamp"] = datetime.now().isoformat()
            
            # 从开始节点开始执行
            await self._execute_node(execution, workflow, start_node)
            
            # 检查最终状态
            if execution.status == ExecutionStatus.RUNNING:
                execution.status = ExecutionStatus.COMPLETED
                execution.completed_at = datetime.now()
                execution.duration_ms = (
                    execution.completed_at - execution.started_at
                ).total_seconds() * 1000
                
                # 更新成功计数
                workflow.success_count += 1
            
            logger.info(f"Workflow {workflow.id} execution {execution.id} completed")
            
        except Exception as e:
            logger.error(f"Workflow execution failed: {e}")
            execution.status = ExecutionStatus.FAILED
            execution.error = str(e)
            execution.completed_at = datetime.now()
            if execution.started_at:
                execution.duration_ms = (
                    execution.completed_at - execution.started_at
                ).total_seconds() * 1000
    
    async def _execute_node(
        self,
        execution: WorkflowExecution,
        workflow: WorkflowDefinition,
        node: WorkflowNode
    ):
        """执行单个节点"""
        start_time = time.perf_counter()
        
        # 创建节点执行记录
        node_exec = NodeExecution(
            node_id=node.id,
            node_name=node.name,
            node_type=node.type,
            status=ExecutionStatus.RUNNING,
            input_data=deepcopy(execution.context),
            started_at=datetime.now()
        )
        execution.node_executions.append(node_exec)
        execution.current_node_id = node.id
        
        logger.info(f"Executing node: {node.name} ({node.type})")
        
        try:
            # 根据节点类型执行
            if node.type == NodeType.START:
                result = await self._execute_start_node(node, execution)
            elif node.type == NodeType.END:
                result = await self._execute_end_node(node, execution)
                node_exec.status = ExecutionStatus.COMPLETED
                return  # 结束节点不继续
            elif node.type == NodeType.LLM:
                result = await self._execute_llm_node(node, execution)
            elif node.type == NodeType.TOOL:
                result = await self._execute_tool_node(node, execution)
            elif node.type == NodeType.CONDITION:
                result = await self._execute_condition_node(node, execution, workflow)
                node_exec.output_data = result
                node_exec.status = ExecutionStatus.COMPLETED
                node_exec.completed_at = datetime.now()
                node_exec.duration_ms = (time.perf_counter() - start_time) * 1000
                return  # 条件节点内部处理后续节点
            elif node.type == NodeType.PARALLEL:
                result = await self._execute_parallel_node(node, execution, workflow)
            elif node.type == NodeType.HUMAN:
                result = await self._execute_human_node(node, execution)
                if execution.status == ExecutionStatus.WAITING:
                    node_exec.status = ExecutionStatus.WAITING
                    return  # 等待人工确认
            elif node.type == NodeType.CODE:
                result = await self._execute_code_node(node, execution)
            elif node.type == NodeType.MERGE:
                result = await self._execute_merge_node(node, execution)
            else:
                raise ValueError(f"不支持的节点类型: {node.type}")
            
            # 更新节点执行记录
            node_exec.output_data = result
            node_exec.status = ExecutionStatus.COMPLETED
            node_exec.completed_at = datetime.now()
            node_exec.duration_ms = (time.perf_counter() - start_time) * 1000
            
            # 更新上下文
            execution.context[node.id] = result
            
            # 获取下一个节点并执行
            await self._execute_next_nodes(execution, workflow, node)
            
        except Exception as e:
            logger.error(f"Node {node.name} execution failed: {e}")
            node_exec.status = ExecutionStatus.FAILED
            node_exec.error = str(e)
            node_exec.completed_at = datetime.now()
            node_exec.duration_ms = (time.perf_counter() - start_time) * 1000
            raise
    
    async def _execute_next_nodes(
        self,
        execution: WorkflowExecution,
        workflow: WorkflowDefinition,
        current_node: WorkflowNode
    ):
        """执行后续节点"""
        outgoing_edges = workflow.get_outgoing_edges(current_node.id)
        
        for edge in outgoing_edges:
            next_node = workflow.get_node_by_id(edge.target_node_id)
            if next_node:
                await self._execute_node(execution, workflow, next_node)
    
    # ========== 节点类型执行器 ==========
    
    async def _execute_start_node(
        self,
        node: WorkflowNode,
        execution: WorkflowExecution
    ) -> Dict[str, Any]:
        """执行开始节点"""
        return {"message": "工作流开始", "input": execution.input_data}
    
    async def _execute_end_node(
        self,
        node: WorkflowNode,
        execution: WorkflowExecution
    ) -> Dict[str, Any]:
        """执行结束节点"""
        # 汇总输出
        execution.output_data = execution.context.copy()
        return {"message": "工作流结束"}
    
    async def _execute_llm_node(
        self,
        node: WorkflowNode,
        execution: WorkflowExecution
    ) -> Dict[str, Any]:
        """执行LLM节点"""
        llm_manager = get_llm_manager()
        
        # 构建提示词
        prompt = node.prompt_template or ""
        
        # 替换变量
        for key, value in execution.context.items():
            if isinstance(value, str):
                prompt = prompt.replace(f"{{{{{key}}}}}", value)
            elif isinstance(value, dict) and "output" in value:
                prompt = prompt.replace(f"{{{{{key}}}}}", str(value.get("output", "")))
        
        messages = [{"role": "user", "content": prompt}]
        
        response = await llm_manager.generate_with_fallback(
            messages=messages,
            temperature=node.temperature or 0.7,
            max_tokens=2048
        )
        
        return {
            "output": response.content,
            "model": response.model,
            "usage": response.usage
        }
    
    async def _execute_tool_node(
        self,
        node: WorkflowNode,
        execution: WorkflowExecution
    ) -> Dict[str, Any]:
        """执行工具节点"""
        tool_registry = get_tool_registry()
        
        tool_name = node.tool_name
        if not tool_name:
            raise ValueError("工具节点缺少tool_name")
        
        # 解析参数（支持变量替换）
        params = deepcopy(node.tool_params or {})
        params = self._resolve_variables(params, execution.context)
        
        # 执行工具
        result = await tool_registry.execute(tool_name, params, execution.context)
        
        return result
    
    async def _execute_condition_node(
        self,
        node: WorkflowNode,
        execution: WorkflowExecution,
        workflow: WorkflowDefinition
    ) -> Dict[str, Any]:
        """执行条件节点"""
        condition_expr = node.condition_expr or ""
        
        # 简单的条件求值
        # 支持: {{var}} == "value", {{var}} > 0, {{var}}.success == true
        try:
            # 替换变量
            expr = condition_expr
            for key, value in execution.context.items():
                if isinstance(value, dict):
                    # 支持 {{var}}.key 格式
                    for sub_key, sub_value in value.items():
                        expr = expr.replace(f"{{{{{key}}}}}.{sub_key}", repr(sub_value))
                    expr = expr.replace(f"{{{{{key}}}}}", repr(value))
                else:
                    expr = expr.replace(f"{{{{{key}}}}}", repr(value))
            
            # 安全的表达式求值
            result = self._safe_eval(expr)
            condition_result = "true" if result else "false"
            
        except Exception as e:
            logger.warning(f"Condition evaluation failed: {e}")
            condition_result = "false"
        
        # 获取对应分支的边
        outgoing_edges = workflow.get_outgoing_edges(node.id)
        
        for edge in outgoing_edges:
            if edge.condition_value == condition_result:
                next_node = workflow.get_node_by_id(edge.target_node_id)
                if next_node:
                    await self._execute_node(execution, workflow, next_node)
                break
        
        return {"condition": condition_expr, "result": condition_result}
    
    async def _execute_parallel_node(
        self,
        node: WorkflowNode,
        execution: WorkflowExecution,
        workflow: WorkflowDefinition
    ) -> Dict[str, Any]:
        """执行并行节点"""
        outgoing_edges = workflow.get_outgoing_edges(node.id)
        
        # 创建并行任务
        tasks = []
        for edge in outgoing_edges:
            next_node = workflow.get_node_by_id(edge.target_node_id)
            if next_node:
                task = self._execute_node(execution, workflow, next_node)
                tasks.append(task)
        
        # 并行执行
        if tasks:
            await asyncio.gather(*tasks, return_exceptions=True)
        
        return {"parallel_branches": len(tasks)}
    
    async def _execute_human_node(
        self,
        node: WorkflowNode,
        execution: WorkflowExecution
    ) -> Dict[str, Any]:
        """执行人工确认节点"""
        # 设置执行状态为等待
        execution.status = ExecutionStatus.WAITING
        
        # 记录待确认信息
        if execution.id not in self._pending_human_nodes:
            self._pending_human_nodes[execution.id] = {}
        
        self._pending_human_nodes[execution.id][node.id] = {
            "node_id": node.id,
            "node_name": node.name,
            "prompt": node.human_prompt,
            "timeout": node.timeout_seconds,
            "created_at": datetime.now().isoformat()
        }
        
        logger.info(f"Waiting for human confirmation on node: {node.name}")
        
        return {
            "waiting": True,
            "prompt": node.human_prompt,
            "timeout_seconds": node.timeout_seconds
        }
    
    async def _execute_code_node(
        self,
        node: WorkflowNode,
        execution: WorkflowExecution
    ) -> Dict[str, Any]:
        """执行代码节点"""
        code = node.code or ""
        
        if not code:
            return {"output": None}
        
        # 安全的代码执行环境
        safe_globals = {
            "__builtins__": {
                "len": len,
                "str": str,
                "int": int,
                "float": float,
                "list": list,
                "dict": dict,
                "bool": bool,
                "sum": sum,
                "min": min,
                "max": max,
                "range": range,
                "enumerate": enumerate,
                "zip": zip,
                "sorted": sorted,
                "filter": filter,
                "map": map,
            }
        }
        
        safe_locals = {
            "context": execution.context,
            "input": execution.input_data,
            "result": None
        }
        
        try:
            exec(code, safe_globals, safe_locals)
            return {"output": safe_locals.get("result")}
        except Exception as e:
            logger.error(f"Code execution failed: {e}")
            return {"output": None, "error": str(e)}
    
    async def _execute_merge_node(
        self,
        node: WorkflowNode,
        execution: WorkflowExecution
    ) -> Dict[str, Any]:
        """执行合并节点"""
        # 合并节点只是同步点，不做特殊处理
        return {"message": "分支已合并"}
    
    # ========== 辅助方法 ==========
    
    def _resolve_variables(self, params: Dict[str, Any], context: Dict[str, Any]) -> Dict[str, Any]:
        """解析变量替换"""
        resolved = {}
        for key, value in params.items():
            if isinstance(value, str):
                for ctx_key, ctx_value in context.items():
                    if isinstance(ctx_value, str):
                        value = value.replace(f"{{{{{ctx_key}}}}}", ctx_value)
                    elif isinstance(ctx_value, dict):
                        for sub_key, sub_value in ctx_value.items():
                            if isinstance(sub_value, str):
                                value = value.replace(f"{{{{{ctx_key}.{sub_key}}}}}", sub_value)
                resolved[key] = value
            elif isinstance(value, dict):
                resolved[key] = self._resolve_variables(value, context)
            else:
                resolved[key] = value
        return resolved
    
    def _safe_eval(self, expr: str) -> bool:
        """安全的表达式求值"""
        # 简单的条件判断
        expr = expr.strip()
        
        # 处理 == 比较
        if "==" in expr:
            parts = expr.split("==", 1)
            left = parts[0].strip().strip("'\"")
            right = parts[1].strip().strip("'\"")
            return left == right
        
        # 处理 != 比较
        if "!=" in expr:
            parts = expr.split("!=", 1)
            left = parts[0].strip().strip("'\"")
            right = parts[1].strip().strip("'\"")
            return left != right
        
        # 处理 > 比较
        if ">" in expr and ">=" not in expr:
            parts = expr.split(">", 1)
            try:
                return float(parts[0].strip()) > float(parts[1].strip())
            except ValueError:
                return False
        
        # 处理 < 比较
        if "<" in expr and "<=" not in expr:
            parts = expr.split("<", 1)
            try:
                return float(parts[0].strip()) < float(parts[1].strip())
            except ValueError:
                return False
        
        # 布尔值
        if expr.lower() in ("true", "1", "yes"):
            return True
        if expr.lower() in ("false", "0", "no", "none", "null"):
            return False
        
        return bool(expr)
    
    # ========== 人工确认 ==========
    
    async def handle_human_confirmation(
        self,
        execution_id: str,
        node_id: str,
        action: str,
        data: Optional[Dict[str, Any]] = None
    ) -> bool:
        """处理人工确认"""
        execution = self._executions.get(execution_id)
        if not execution:
            return False
        
        if execution.status != ExecutionStatus.WAITING:
            return False
        
        pending = self._pending_human_nodes.get(execution_id, {}).get(node_id)
        if not pending:
            return False
        
        # 更新上下文
        execution.context[f"{node_id}_human"] = {
            "action": action,
            "data": data,
            "confirmed_at": datetime.now().isoformat()
        }
        
        # 清除待确认记录
        del self._pending_human_nodes[execution_id][node_id]
        
        if action == "approve":
            # 继续执行
            execution.status = ExecutionStatus.RUNNING
            
            # 获取工作流定义
            workflow = self._workflows.get(execution.workflow_id)
            if workflow:
                node = workflow.get_node_by_id(node_id)
                if node:
                    # 继续执行后续节点
                    await self._execute_next_nodes(execution, workflow, node)
            
            return True
        else:
            # 取消执行
            execution.status = ExecutionStatus.CANCELLED
            execution.error = "用户拒绝"
            execution.completed_at = datetime.now()
            return True
    
    # ========== 执行记录查询 ==========
    
    def get_execution(self, execution_id: str, tenant_id: int) -> Optional[WorkflowExecution]:
        """获取执行记录"""
        execution = self._executions.get(execution_id)
        if execution and execution.tenant_id == tenant_id:
            return execution
        return None
    
    def list_executions(
        self,
        tenant_id: int,
        workflow_id: Optional[str] = None,
        status: Optional[ExecutionStatus] = None,
        limit: int = 50
    ) -> List[WorkflowExecution]:
        """列出执行记录"""
        executions = [
            e for e in self._executions.values()
            if e.tenant_id == tenant_id
        ]
        
        if workflow_id:
            executions = [e for e in executions if e.workflow_id == workflow_id]
        
        if status:
            executions = [e for e in executions if e.status == status]
        
        # 按时间倒序
        executions.sort(key=lambda x: x.started_at or datetime.min, reverse=True)
        
        return executions[:limit]


# 全局工作流引擎
_workflow_engine: Optional[WorkflowEngine] = None


def get_workflow_engine() -> WorkflowEngine:
    """获取工作流引擎"""
    global _workflow_engine
    if _workflow_engine is None:
        _workflow_engine = WorkflowEngine()
    return _workflow_engine
