"""
数据源模型定义

定义数据源配置、表结构等数据模型
"""

from enum import Enum
from typing import Optional, List, Dict, Any
from datetime import datetime
from pydantic import BaseModel, Field


class DatasourceType(str, Enum):
    """数据源类型"""
    MYSQL = "mysql"
    POSTGRESQL = "postgresql"
    SQLITE = "sqlite"


class DatasourceConfig(BaseModel):
    """数据源配置"""
    name: str = Field(..., description="数据源名称")
    type: DatasourceType = Field(..., description="数据库类型")
    host: str = Field(..., description="主机地址")
    port: int = Field(..., description="端口")
    database: str = Field(..., description="数据库名")
    username: str = Field(..., description="用户名")
    password: str = Field(..., description="密码")
    description: Optional[str] = Field(None, description="描述")
    
    # 连接参数
    charset: str = Field("utf8mb4", description="字符集")
    connect_timeout: int = Field(10, description="连接超时(秒)")
    read_timeout: int = Field(30, description="读取超时(秒)")


class DatasourceInfo(BaseModel):
    """数据源信息"""
    id: str = Field(..., description="数据源ID")
    tenant_id: int = Field(..., description="租户ID")
    tenant_name: Optional[str] = Field(None, alias="tenantName", description="租户名称")
    name: str = Field(..., description="数据源名称")
    type: DatasourceType = Field(..., description="数据库类型")
    host: str = Field(..., description="主机地址")
    port: int = Field(..., description="端口")
    database: str = Field(..., description="数据库名")
    username: str = Field(..., description="用户名")
    # 密码不返回
    description: Optional[str] = Field(None, description="描述")
    status: str = Field("unknown", description="连接状态: connected/disconnected/unknown")
    table_count: int = Field(0, alias="tableCount", description="表数量")
    last_connected_at: Optional[datetime] = Field(None, alias="lastConnectedAt", description="最后连接时间")
    created_at: datetime = Field(default_factory=datetime.now, alias="createdAt", description="创建时间")
    updated_at: datetime = Field(default_factory=datetime.now, alias="updatedAt", description="更新时间")

    class Config:
        populate_by_name = True


class ColumnInfo(BaseModel):
    """列信息"""
    name: str = Field(..., description="列名")
    type: str = Field(..., description="数据类型")
    nullable: bool = Field(True, description="是否可空")
    default: Optional[str] = Field(None, description="默认值")
    comment: Optional[str] = Field(None, description="注释")
    is_primary_key: bool = Field(False, alias="isPrimaryKey", description="是否主键")
    is_foreign_key: bool = Field(False, alias="isForeignKey", description="是否外键")
    foreign_key_ref: Optional[str] = Field(None, alias="foreignKeyRef", description="外键引用表.列")

    class Config:
        populate_by_name = True


class TableSchema(BaseModel):
    """表结构信息"""
    name: str = Field(..., description="表名")
    comment: Optional[str] = Field(None, description="表注释")
    columns: List[ColumnInfo] = Field(default_factory=list, description="列信息")
    primary_keys: List[str] = Field(default_factory=list, alias="primaryKeys", description="主键列")
    foreign_keys: Dict[str, str] = Field(default_factory=dict, alias="foreignKeys", description="外键映射")
    row_count: Optional[int] = Field(None, alias="rowCount", description="行数(估算)")
    sample_data: Optional[List[Dict[str, Any]]] = Field(None, alias="sampleData", description="样例数据")

    class Config:
        populate_by_name = True


class DatabaseSchema(BaseModel):
    """数据库Schema"""
    datasource_id: str = Field(..., description="数据源ID")
    database: str = Field(..., description="数据库名")
    tables: List[TableSchema] = Field(default_factory=list, description="表结构列表")
    extracted_at: datetime = Field(default_factory=datetime.now, description="提取时间")


# ========== API请求/响应模型 ==========

class DatasourceCreateRequest(BaseModel):
    """创建数据源请求"""
    name: str = Field(..., min_length=1, max_length=100, description="数据源名称")
    type: DatasourceType = Field(..., description="数据库类型")
    host: str = Field(..., description="主机地址")
    port: int = Field(..., ge=1, le=65535, description="端口")
    database: str = Field(..., description="数据库名")
    username: str = Field(..., description="用户名")
    password: str = Field(..., description="密码")
    description: Optional[str] = Field(None, max_length=500, description="描述")
    target_tenant_id: Optional[int] = Field(None, description="目标租户ID（仅租户1可用，为其他租户创建数据源）")


class DatasourceUpdateRequest(BaseModel):
    """更新数据源请求"""
    name: Optional[str] = Field(None, min_length=1, max_length=100, description="数据源名称")
    host: Optional[str] = Field(None, description="主机地址")
    port: Optional[int] = Field(None, ge=1, le=65535, description="端口")
    database: Optional[str] = Field(None, description="数据库名")
    username: Optional[str] = Field(None, description="用户名")
    password: Optional[str] = Field(None, description="密码")
    description: Optional[str] = Field(None, max_length=500, description="描述")


class DatasourceTestRequest(BaseModel):
    """测试数据源连接请求"""
    type: DatasourceType = Field(..., description="数据库类型")
    host: str = Field(..., description="主机地址")
    port: int = Field(..., ge=1, le=65535, description="端口")
    database: str = Field(..., description="数据库名")
    username: str = Field(..., description="用户名")
    password: str = Field(..., description="密码")


class DatasourceTestResponse(BaseModel):
    """测试数据源连接响应"""
    success: bool = Field(..., description="连接是否成功")
    message: str = Field(..., description="连接消息")
    latency_ms: Optional[float] = Field(None, description="连接延迟(毫秒)")
    version: Optional[str] = Field(None, description="数据库版本")
