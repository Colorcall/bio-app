"""
工作流模型定义

定义工作流节点、边、执行状态等数据模型
"""

import uuid
from enum import Enum
from typing import Optional, List, Dict, Any, Union
from datetime import datetime
from pydantic import BaseModel, Field


class NodeType(str, Enum):
    """节点类型"""
    START = "start"           # 开始节点
    END = "end"               # 结束节点
    LLM = "llm"               # 大模型调用
    TOOL = "tool"             # 工具调用
    CONDITION = "condition"   # 条件判断
    PARALLEL = "parallel"     # 并行分支
    HUMAN = "human"           # 人工确认
    CODE = "code"             # 代码执行
    MERGE = "merge"           # 合并节点


class WorkflowStatus(str, Enum):
    """工作流状态"""
    DRAFT = "draft"           # 草稿
    ACTIVE = "active"         # 已激活
    DISABLED = "disabled"     # 已禁用
    ARCHIVED = "archived"     # 已归档


class ExecutionStatus(str, Enum):
    """执行状态"""
    PENDING = "pending"       # 等待执行
    RUNNING = "running"       # 执行中
    WAITING = "waiting"       # 等待人工确认
    COMPLETED = "completed"   # 已完成
    FAILED = "failed"         # 失败
    CANCELLED = "cancelled"   # 已取消
    TIMEOUT = "timeout"       # 超时


class WorkflowNode(BaseModel):
    """工作流节点"""
    id: str = Field(default_factory=lambda: str(uuid.uuid4())[:8], description="节点ID")
    name: str = Field(..., description="节点名称")
    type: NodeType = Field(..., description="节点类型")
    
    # 节点配置
    config: Dict[str, Any] = Field(default_factory=dict, description="节点配置")
    
    # LLM节点配置
    prompt_template: Optional[str] = Field(None, description="提示词模板")
    model: Optional[str] = Field(None, description="指定模型")
    temperature: Optional[float] = Field(None, description="温度参数")
    
    # 工具节点配置
    tool_name: Optional[str] = Field(None, description="工具名称")
    tool_params: Optional[Dict[str, Any]] = Field(None, description="工具参数")
    
    # 条件节点配置
    condition_expr: Optional[str] = Field(None, description="条件表达式")
    
    # 代码节点配置
    code: Optional[str] = Field(None, description="Python代码")
    
    # 人工节点配置
    human_prompt: Optional[str] = Field(None, description="人工确认提示")
    timeout_seconds: Optional[int] = Field(3600, description="超时时间(秒)")
    
    # 位置（用于前端展示）
    position_x: int = Field(0, description="X坐标")
    position_y: int = Field(0, description="Y坐标")


class WorkflowEdge(BaseModel):
    """工作流边（连接）"""
    id: str = Field(default_factory=lambda: str(uuid.uuid4())[:8], description="边ID")
    source_node_id: str = Field(..., description="源节点ID")
    target_node_id: str = Field(..., description="目标节点ID")
    
    # 条件边（用于条件分支）
    condition_value: Optional[str] = Field(None, description="条件值（true/false）")
    label: Optional[str] = Field(None, description="边标签")


class WorkflowDefinition(BaseModel):
    """工作流定义"""
    id: str = Field(default_factory=lambda: str(uuid.uuid4()), description="工作流ID")
    tenant_id: int = Field(..., description="租户ID")
    name: str = Field(..., min_length=1, max_length=100, description="工作流名称")
    description: Optional[str] = Field(None, max_length=500, description="描述")
    
    # 工作流结构
    nodes: List[WorkflowNode] = Field(default_factory=list, description="节点列表")
    edges: List[WorkflowEdge] = Field(default_factory=list, description="边列表")
    
    # 输入输出定义
    input_schema: Dict[str, Any] = Field(default_factory=dict, description="输入参数Schema")
    output_schema: Dict[str, Any] = Field(default_factory=dict, description="输出参数Schema")
    
    # 状态
    status: WorkflowStatus = Field(WorkflowStatus.DRAFT, description="工作流状态")
    version: int = Field(1, description="版本号")
    
    # 统计
    execution_count: int = Field(0, description="执行次数")
    success_count: int = Field(0, description="成功次数")
    
    # 时间
    created_at: datetime = Field(default_factory=datetime.now, description="创建时间")
    updated_at: datetime = Field(default_factory=datetime.now, description="更新时间")
    
    def get_start_node(self) -> Optional[WorkflowNode]:
        """获取开始节点"""
        for node in self.nodes:
            if node.type == NodeType.START:
                return node
        return None
    
    def get_end_nodes(self) -> List[WorkflowNode]:
        """获取结束节点"""
        return [node for node in self.nodes if node.type == NodeType.END]
    
    def get_node_by_id(self, node_id: str) -> Optional[WorkflowNode]:
        """根据ID获取节点"""
        for node in self.nodes:
            if node.id == node_id:
                return node
        return None
    
    def get_outgoing_edges(self, node_id: str) -> List[WorkflowEdge]:
        """获取节点的出边"""
        return [edge for edge in self.edges if edge.source_node_id == node_id]
    
    def get_incoming_edges(self, node_id: str) -> List[WorkflowEdge]:
        """获取节点的入边"""
        return [edge for edge in self.edges if edge.target_node_id == node_id]


class NodeExecution(BaseModel):
    """节点执行记录"""
    node_id: str = Field(..., description="节点ID")
    node_name: str = Field(..., description="节点名称")
    node_type: NodeType = Field(..., description="节点类型")
    
    status: ExecutionStatus = Field(ExecutionStatus.PENDING, description="执行状态")
    
    # 执行数据
    input_data: Dict[str, Any] = Field(default_factory=dict, description="输入数据")
    output_data: Dict[str, Any] = Field(default_factory=dict, description="输出数据")
    error: Optional[str] = Field(None, description="错误信息")
    
    # 时间
    started_at: Optional[datetime] = Field(None, description="开始时间")
    completed_at: Optional[datetime] = Field(None, description="完成时间")
    duration_ms: Optional[float] = Field(None, description="耗时(毫秒)")


class WorkflowExecution(BaseModel):
    """工作流执行记录"""
    id: str = Field(default_factory=lambda: str(uuid.uuid4()), description="执行ID")
    workflow_id: str = Field(..., description="工作流ID")
    workflow_name: str = Field(..., description="工作流名称")
    tenant_id: int = Field(..., description="租户ID")
    user_id: int = Field(..., description="执行用户ID")
    
    # 执行状态
    status: ExecutionStatus = Field(ExecutionStatus.PENDING, description="执行状态")
    current_node_id: Optional[str] = Field(None, description="当前节点ID")
    
    # 执行数据
    input_data: Dict[str, Any] = Field(default_factory=dict, description="输入参数")
    output_data: Dict[str, Any] = Field(default_factory=dict, description="输出结果")
    context: Dict[str, Any] = Field(default_factory=dict, description="执行上下文")
    
    # 节点执行记录
    node_executions: List[NodeExecution] = Field(default_factory=list, description="节点执行记录")
    
    # 错误信息
    error: Optional[str] = Field(None, description="错误信息")
    
    # 时间
    started_at: Optional[datetime] = Field(None, description="开始时间")
    completed_at: Optional[datetime] = Field(None, description="完成时间")
    duration_ms: Optional[float] = Field(None, description="总耗时(毫秒)")
    
    def get_execution_path(self) -> List[str]:
        """获取执行路径"""
        return [ne.node_name for ne in self.node_executions if ne.status == ExecutionStatus.COMPLETED]


# ========== API请求/响应模型 ==========

class WorkflowCreateRequest(BaseModel):
    """创建工作流请求"""
    name: str = Field(..., min_length=1, max_length=100, description="工作流名称")
    description: Optional[str] = Field(None, max_length=500, description="描述")
    nodes: List[WorkflowNode] = Field(default_factory=list, description="节点列表")
    edges: List[WorkflowEdge] = Field(default_factory=list, description="边列表")
    input_schema: Dict[str, Any] = Field(default_factory=dict, description="输入参数Schema")


class WorkflowUpdateRequest(BaseModel):
    """更新工作流请求"""
    name: Optional[str] = Field(None, min_length=1, max_length=100, description="工作流名称")
    description: Optional[str] = Field(None, max_length=500, description="描述")
    nodes: Optional[List[WorkflowNode]] = Field(None, description="节点列表")
    edges: Optional[List[WorkflowEdge]] = Field(None, description="边列表")
    input_schema: Optional[Dict[str, Any]] = Field(None, description="输入参数Schema")
    status: Optional[WorkflowStatus] = Field(None, description="工作流状态")


class WorkflowExecuteRequest(BaseModel):
    """执行工作流请求"""
    input_data: Dict[str, Any] = Field(default_factory=dict, description="输入参数")
    async_mode: bool = Field(False, description="是否异步执行")


class HumanConfirmRequest(BaseModel):
    """人工确认请求"""
    execution_id: str = Field(..., description="执行ID")
    node_id: str = Field(..., description="节点ID")
    action: str = Field(..., description="操作: approve/reject")
    comment: Optional[str] = Field(None, description="备注")
    data: Optional[Dict[str, Any]] = Field(None, description="附加数据")


class WorkflowExecutionSummary(BaseModel):
    """执行摘要（用于列表）"""
    id: str
    workflow_id: str
    workflow_name: str
    status: ExecutionStatus
    started_at: Optional[datetime]
    completed_at: Optional[datetime]
    duration_ms: Optional[float]
    node_count: int = 0
    error: Optional[str] = None
