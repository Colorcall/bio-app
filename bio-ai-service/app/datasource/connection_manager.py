"""
数据源连接管理器

管理数据库连接池，支持多租户隔离
"""

import os
import time
import uuid
from typing import Dict, Optional, List, Any
from datetime import datetime
from contextlib import asynccontextmanager

from sqlalchemy import create_engine, text, inspect
from sqlalchemy.engine import Engine
from sqlalchemy.pool import QueuePool
from sqlalchemy.exc import SQLAlchemyError

from app.core.logging import get_logger
from app.core.config import settings
from app.api.v1.db_service import (
    db_create_datasource,
    db_get_datasource,
    db_list_datasources,
    db_update_datasource,
    db_delete_datasource
)
from app.datasource.models import (
    DatasourceType,
    DatasourceConfig,
    DatasourceInfo,
    DatasourceCreateRequest,
    DatasourceUpdateRequest,
    DatasourceTestResponse,
    TableSchema,
    ColumnInfo,
    DatabaseSchema
)

logger = get_logger(__name__)


class DatasourceManager:
    """
    数据源管理器
    
    管理多个数据源连接，支持多租户隔离
    """
    
    def __init__(self):
        # 存储: {datasource_id: DatasourceInfo}
        self._datasources: Dict[str, DatasourceInfo] = {}
        # 连接池: {datasource_id: Engine}
        self._engines: Dict[str, Engine] = {}
        # 密码存储: {datasource_id: password} (内存中加密存储)
        self._passwords: Dict[str, str] = {}
        # Schema缓存（完整/轻量）
        self._schema_cache_full: Dict[str, DatabaseSchema] = {}
        self._schema_cache_light: Dict[str, DatabaseSchema] = {}

    def _ensure_engine(self, datasource_id: str, ds: DatasourceInfo, password: str) -> Engine:
        """确保数据源 Engine 可用（服务重启后会重建）"""
        engine = self._engines.get(datasource_id)
        if engine is not None:
            return engine

        config = DatasourceCreateRequest(
            name=ds.name,
            type=ds.type,
            host=ds.host,
            port=ds.port,
            database=ds.database,
            username=ds.username,
            password=password,
            description=ds.description
        )
        self._create_engine(datasource_id, config)
        return self._engines[datasource_id]
    
    def _build_connection_url(
        self, 
        ds_type: DatasourceType, 
        host: str, 
        port: int, 
        database: str, 
        username: str, 
        password: str
    ) -> str:
        """构建数据库连接URL"""
        host = self._normalize_host_for_runtime(ds_type=ds_type, host=host)
        if ds_type == DatasourceType.MYSQL:
            return f"mysql+pymysql://{username}:{password}@{host}:{port}/{database}?charset=utf8mb4"
        elif ds_type == DatasourceType.POSTGRESQL:
            return f"postgresql+psycopg2://{username}:{password}@{host}:{port}/{database}"
        elif ds_type == DatasourceType.SQLITE:
            return f"sqlite:///{database}"
        else:
            raise ValueError(f"Unsupported datasource type: {ds_type}")

    @staticmethod
    def _is_running_in_docker() -> bool:
        """Best-effort detection for running inside a Docker container."""
        if os.path.exists("/.dockerenv"):
            return True
        try:
            with open("/proc/1/cgroup", "r", encoding="utf-8") as f:
                content = f.read()
            return "docker" in content or "containerd" in content
        except Exception:
            return False

    def _normalize_host_for_runtime(self, ds_type: DatasourceType, host: str) -> str:
        """Normalize host for container runtime.

        If running inside Docker, the host value "localhost"/"127.0.0.1" points to the
        container itself. For connecting to services on the Docker host (Mac/Windows),
        use host.docker.internal.
        """
        if ds_type == DatasourceType.SQLITE:
            return host
        if not host:
            return host
        if not self._is_running_in_docker():
            return host

        normalized = host.strip().lower()
        if normalized in {"localhost", "127.0.0.1", "0.0.0.0"}:
            return "host.docker.internal"
        return host
    
    async def test_connection(
        self, 
        ds_type: DatasourceType,
        host: str,
        port: int,
        database: str,
        username: str,
        password: str
    ) -> DatasourceTestResponse:
        """测试数据库连接"""
        start_time = time.perf_counter()
        
        try:
            url = self._build_connection_url(ds_type, host, port, database, username, password)
            engine = create_engine(
                url,
                pool_pre_ping=True,
                pool_size=1,
                max_overflow=0,
                connect_args={"connect_timeout": 10}
            )
            
            with engine.connect() as conn:
                # 获取数据库版本
                if ds_type == DatasourceType.MYSQL:
                    result = conn.execute(text("SELECT VERSION()"))
                elif ds_type == DatasourceType.POSTGRESQL:
                    result = conn.execute(text("SELECT version()"))
                else:
                    result = conn.execute(text("SELECT 1"))
                
                version = result.scalar()
            
            engine.dispose()
            latency = (time.perf_counter() - start_time) * 1000
            
            return DatasourceTestResponse(
                success=True,
                message="连接成功",
                latency_ms=round(latency, 2),
                version=str(version) if version else None
            )
            
        except Exception as e:
            latency = (time.perf_counter() - start_time) * 1000
            logger.error(f"Connection test failed: {e}")
            return DatasourceTestResponse(
                success=False,
                message=f"连接失败: {str(e)}",
                latency_ms=round(latency, 2)
            )
    
    async def create_datasource(
        self,
        tenant_id: int,
        request: DatasourceCreateRequest
    ) -> DatasourceInfo:
        """创建数据源"""
        # 先测试连接
        test_result = await self.test_connection(
            request.type,
            request.host,
            request.port,
            request.database,
            request.username,
            request.password
        )
        
        if not test_result.success:
            raise ValueError(f"数据源连接测试失败: {test_result.message}")
        
        # 生成ID
        datasource_id = str(uuid.uuid4())
        
        # 创建数据源信息
        now = datetime.now()
        
        # 获取表数量
        table_count = 0
        try:
            url = self._build_connection_url(
                request.type, request.host, request.port,
                request.database, request.username, request.password
            )
            temp_engine = create_engine(url, pool_pre_ping=True, pool_size=1)
            inspector = inspect(temp_engine)
            table_count = len(inspector.get_table_names())
            temp_engine.dispose()
        except Exception as e:
            logger.warning(f"Failed to get table count: {e}")
        
        # 保存到数据库
        db_create_datasource(
            ds_id=datasource_id,
            tenant_id=tenant_id,
            name=request.name,
            ds_type=request.type.value if hasattr(request.type, 'value') else str(request.type),
            host=request.host,
            port=request.port,
            database=request.database,
            username=request.username,
            password=request.password,
            description=request.description,
            status="connected",
            table_count=table_count
        )
        
        # 创建返回对象
        datasource = DatasourceInfo(
            id=datasource_id,
            tenant_id=tenant_id,
            name=request.name,
            type=request.type,
            host=request.host,
            port=request.port,
            database=request.database,
            username=request.username,
            description=request.description,
            status="connected",
            table_count=table_count,
            last_connected_at=now,
            created_at=now,
            updated_at=now
        )
        
        # 缓存密码和连接池
        self._passwords[datasource_id] = request.password
        self._create_engine(datasource_id, request)
        
        logger.info(f"Created datasource: {datasource_id} for tenant {tenant_id}")
        return datasource
    
    def _create_engine(self, datasource_id: str, config: DatasourceCreateRequest):
        """创建数据库引擎"""
        url = self._build_connection_url(
            config.type,
            config.host,
            config.port,
            config.database,
            config.username,
            config.password
        )
        
        engine = create_engine(
            url,
            poolclass=QueuePool,
            pool_pre_ping=True,
            pool_size=5,
            max_overflow=10,
            pool_timeout=30,
            pool_recycle=1800,  # Recycle connections every 30 minutes
            connect_args={
                "connect_timeout": 30,
                "read_timeout": 60,
                "write_timeout": 60
            }
        )
        
        self._engines[datasource_id] = engine
    
    async def get_datasource(self, datasource_id: str, tenant_id: int) -> Optional[DatasourceInfo]:
        """获取数据源信息"""
        data = db_get_datasource(datasource_id, tenant_id)
        if not data:
            return None
        
        # 缓存密码
        if data.get("password"):
            self._passwords[datasource_id] = data["password"]

        ds = DatasourceInfo(
            id=data["id"],
            tenant_id=data["tenant_id"],
            name=data["name"],
            type=DatasourceType(data["type"]),
            host=data["host"],
            port=data["port"],
            database=data["database"],
            username=data["username"],
            description=data.get("description"),
            status=data.get("status", "disconnected"),
            table_count=data.get("table_count", 0),
            last_connected_at=data.get("last_connected_at"),
            created_at=data.get("created_at"),
            updated_at=data.get("updated_at")
        )

        # 缓存 datasource（避免后续 refresh/schema 需要重复查库）
        self._datasources[datasource_id] = ds
        return ds
    
    async def list_datasources(self, tenant_id: int) -> List[DatasourceInfo]:
        """获取租户的所有数据源"""
        rows = db_list_datasources(tenant_id)
        result = []
        for data in rows:
            ds = DatasourceInfo(
                id=data["id"],
                tenant_id=data["tenant_id"],
                name=data["name"],
                type=DatasourceType(data["type"]),
                host=data["host"],
                port=data["port"],
                database=data["database"],
                username=data["username"],
                description=data.get("description"),
                status=data.get("status", "disconnected"),
                table_count=data.get("table_count", 0),
                last_connected_at=data.get("last_connected_at"),
                created_at=data.get("created_at"),
                updated_at=data.get("updated_at")
            )
            self._datasources[ds.id] = ds
            result.append(ds)
        return result

    async def list_all_datasources(self) -> List[DatasourceInfo]:
        """获取所有租户的数据源（仅租户1调用）"""
        from app.api.v1.db_service import db_list_all_datasources
        rows = db_list_all_datasources()
        result = []
        for data in rows:
            ds = DatasourceInfo(
                id=data["id"],
                tenant_id=data["tenant_id"],
                name=data["name"],
                type=DatasourceType(data["type"]),
                host=data["host"],
                port=data["port"],
                database=data["database"],
                username=data["username"],
                description=data.get("description"),
                status=data.get("status", "disconnected"),
                table_count=data.get("table_count", 0),
                last_connected_at=data.get("last_connected_at"),
                created_at=data.get("created_at"),
                updated_at=data.get("updated_at")
            )
            self._datasources[ds.id] = ds
            result.append(ds)
        return result

    async def refresh_status(self, datasource_id: str, tenant_id: int) -> Optional[DatasourceInfo]:
        """刷新数据源连接状态 + 表数量"""
        ds = await self.get_datasource(datasource_id, tenant_id)
        if not ds:
            return None

        password = self._passwords.get(datasource_id, "")
        # 确保 engine 可用（否则无法取表数量）
        engine = self._ensure_engine(datasource_id, ds, password)

        # 测试连接
        test_result = await self.test_connection(
            ds_type=ds.type,
            host=ds.host,
            port=ds.port,
            database=ds.database,
            username=ds.username,
            password=password
        )

        now = datetime.now()
        status = "connected" if test_result.success else "disconnected"
        table_count = ds.table_count
        if test_result.success:
            try:
                inspector = inspect(engine)
                table_count = len(inspector.get_table_names())
            except Exception as e:
                logger.warning(f"Failed to refresh table count for datasource {datasource_id}: {e}")

        # 更新 DB
        db_update_datasource(
            datasource_id,
            tenant_id,
            status=status,
            last_connected_at=now if test_result.success else None,
            table_count=table_count
        )

        # 更新内存
        ds.status = status
        ds.table_count = table_count
        ds.last_connected_at = now if test_result.success else None
        ds.updated_at = now
        self._datasources[datasource_id] = ds

        # 清除缓存（避免表结构变化导致旧缓存）
        self._schema_cache_full.pop(datasource_id, None)
        self._schema_cache_light.pop(datasource_id, None)
        return ds

    async def list_tables(self, datasource_id: str, tenant_id: int) -> Optional[List[str]]:
        """获取表列表"""
        ds = await self.get_datasource(datasource_id, tenant_id)
        if not ds:
            return None
        password = self._passwords.get(datasource_id, "")
        engine = self._ensure_engine(datasource_id, ds, password)
        inspector = inspect(engine)
        return inspector.get_table_names()

    async def get_table_schema(
        self, datasource_id: str, tenant_id: int, table_name: str
    ) -> Optional[TableSchema]:
        """获取单表 schema"""
        schema = await self.get_schema(datasource_id, tenant_id, use_cache=False)
        if not schema:
            return None
        for t in schema.tables:
            if t.name == table_name:
                return t
        return None
    
    async def update_datasource(
        self,
        datasource_id: str,
        tenant_id: int,
        request: DatasourceUpdateRequest
    ) -> Optional[DatasourceInfo]:
        """更新数据源"""
        ds = await self.get_datasource(datasource_id, tenant_id)
        if not ds:
            return None
        
        # 更新字段
        update_data = request.model_dump(exclude_unset=True)
        
        # 更新数据库
        db_update_datasource(datasource_id, tenant_id, **update_data)
        
        # 更新内存缓存
        for key, value in update_data.items():
            if value is not None:
                if key == "password":
                    self._passwords[datasource_id] = value
                else:
                    setattr(ds, key, value)
        
        ds.updated_at = datetime.now()
        
        # 如果连接参数变化，重建连接池
        if any(k in update_data for k in ["host", "port", "database", "username", "password"]):
            await self._rebuild_engine(datasource_id)
            # 清除Schema缓存
            self._schema_cache_full.pop(datasource_id, None)
            self._schema_cache_light.pop(datasource_id, None)
        
        return ds
    
    async def _rebuild_engine(self, datasource_id: str):
        """重建数据库引擎"""
        ds = self._datasources.get(datasource_id)
        if not ds:
            return
        
        # 关闭旧连接
        old_engine = self._engines.pop(datasource_id, None)
        if old_engine:
            old_engine.dispose()
        
        # 创建新连接
        password = self._passwords.get(datasource_id, "")
        config = DatasourceCreateRequest(
            name=ds.name,
            type=ds.type,
            host=ds.host,
            port=ds.port,
            database=ds.database,
            username=ds.username,
            password=password,
            description=ds.description
        )
        self._create_engine(datasource_id, config)
    
    async def delete_datasource(self, datasource_id: str, tenant_id: int) -> bool:
        """删除数据源"""
        # 从数据库删除
        deleted = db_delete_datasource(datasource_id, tenant_id)
        if not deleted:
            return False
        
        # 关闭连接
        engine = self._engines.pop(datasource_id, None)
        if engine:
            engine.dispose()
        
        # 清除缓存
        self._passwords.pop(datasource_id, None)
        self._schema_cache_full.pop(datasource_id, None)
        self._schema_cache_light.pop(datasource_id, None)
        
        logger.info(f"Deleted datasource: {datasource_id}")
        return True
    
    def get_engine(self, datasource_id: str) -> Optional[Engine]:
        """获取数据库引擎"""
        return self._engines.get(datasource_id)
    
    async def get_schema(
        self, 
        datasource_id: str, 
        tenant_id: int,
        use_cache: bool = True,
        include_stats: bool = True,
        include_sample: bool = True
    ) -> Optional[DatabaseSchema]:
        """获取数据库Schema"""
        ds = await self.get_datasource(datasource_id, tenant_id)
        if not ds:
            return None
        
        cache = self._schema_cache_full if (include_stats or include_sample) else self._schema_cache_light

        # 检查缓存
        if use_cache and datasource_id in cache:
            cached = cache[datasource_id]
            # 缓存1小时
            if (datetime.now() - cached.extracted_at).seconds < 3600:
                return cached
        
        # 提取Schema
        password = self._passwords.get(datasource_id, "")
        engine = self._ensure_engine(datasource_id, ds, password)
        
        try:
            schema = await self._extract_schema(
                engine,
                datasource_id,
                ds.database,
                include_stats=include_stats,
                include_sample=include_sample
            )
            cache[datasource_id] = schema
            return schema
        except Exception as e:
            logger.error(f"Failed to extract schema: {e}")
            return None
    
    async def _extract_schema(
        self, 
        engine: Engine, 
        datasource_id: str,
        database: str,
        include_stats: bool = True,
        include_sample: bool = True
    ) -> DatabaseSchema:
        """提取数据库Schema"""
        inspector = inspect(engine)
        tables = []
        
        for table_name in inspector.get_table_names():
            # 获取列信息
            columns = []
            pk_columns = [pk for pk in inspector.get_pk_constraint(table_name).get("constrained_columns", [])]
            fk_info = {}
            for fk in inspector.get_foreign_keys(table_name):
                for col in fk.get("constrained_columns", []):
                    ref_table = fk.get("referred_table", "")
                    ref_cols = fk.get("referred_columns", [])
                    if ref_cols:
                        fk_info[col] = f"{ref_table}.{ref_cols[0]}"
            
            for col in inspector.get_columns(table_name):
                columns.append(ColumnInfo(
                    name=col["name"],
                    type=str(col["type"]),
                    nullable=col.get("nullable", True),
                    default=str(col.get("default")) if col.get("default") else None,
                    comment=col.get("comment"),
                    is_primary_key=col["name"] in pk_columns,
                    is_foreign_key=col["name"] in fk_info,
                    foreign_key_ref=fk_info.get(col["name"])
                ))
            
            # 获取表注释
            table_comment = None
            try:
                table_comment = inspector.get_table_comment(table_name).get("text")
            except Exception:
                pass
            
            row_count = None
            sample_data = None

            if include_stats:
                try:
                    with engine.connect() as conn:
                        result = conn.execute(text(f"SELECT COUNT(*) FROM `{table_name}` LIMIT 1"))
                        row_count = result.scalar()
                except Exception:
                    pass

            if include_sample:
                try:
                    with engine.connect() as conn:
                        result = conn.execute(text(f"SELECT * FROM `{table_name}` LIMIT 3"))
                        rows = result.fetchall()
                        if rows:
                            sample_data = [dict(row._mapping) for row in rows]
                except Exception:
                    pass
            
            tables.append(TableSchema(
                name=table_name,
                comment=table_comment,
                columns=columns,
                primary_keys=pk_columns,
                foreign_keys=fk_info,
                row_count=row_count,
                sample_data=sample_data
            ))
        
        return DatabaseSchema(
            datasource_id=datasource_id,
            database=database,
            tables=tables,
            extracted_at=datetime.now()
        )
    
    def schema_to_prompt(self, schema: DatabaseSchema, exclude_empty: bool = True) -> str:
        """
        将Schema转换为LLM Prompt格式
        
        Args:
            schema: 数据库Schema
            exclude_empty: 是否排除空表（row_count=0的表）
        """
        lines = [f"### 数据库: {schema.database}\n"]
        
        # 添加生物多样性数据库的特殊关系说明
        bio_tables = {'bio_classification', 'bio_plants', 'bio_animals'}
        table_names = {t.name for t in schema.tables}
        if bio_tables & table_names:
            lines.append("### 重要关系说明:")
            lines.append("- bio_plants.genus_id 关联 bio_classification.id (植物的属)")
            lines.append("- bio_animals.genus_id 关联 bio_classification.id (动物的属)")
            lines.append("- bio_classification.family 字段包含科名称(如'胡桃科')")
            lines.append("- **重要**: 查询植物统计时用INNER JOIN bio_plants; 查询动物统计时用INNER JOIN bio_animals")
            lines.append("")
            lines.append("### SQL示例(必须严格按照以下格式):")
            lines.append("- 查询植物科属种统计: SELECT bc.family AS 科, COUNT(DISTINCT bc.id) AS 属数量, COUNT(bp.plant_id) AS 种数量 FROM bio_classification bc INNER JOIN bio_plants bp ON bp.genus_id = bc.id WHERE bc.family IS NOT NULL GROUP BY bc.family")
            lines.append("- 查询动物科属种统计: SELECT bc.family AS 科, COUNT(DISTINCT bc.id) AS 属数量, COUNT(ba.animal_id) AS 种数量 FROM bio_classification bc INNER JOIN bio_animals ba ON ba.genus_id = bc.id WHERE bc.family IS NOT NULL GROUP BY bc.family")
            lines.append("")
        
        # 过滤并排序表（有数据的表优先）
        tables_to_include = []
        for table in schema.tables:
            # 排除空表
            if exclude_empty and table.row_count is not None and table.row_count == 0:
                continue
            tables_to_include.append(table)
        
        # 按行数降序排列，让重要的表优先展示
        tables_to_include.sort(key=lambda t: t.row_count or 0, reverse=True)
        
        for table in tables_to_include:
            # 显示表名和行数
            row_info = f" (约{table.row_count}行)" if table.row_count is not None else ""
            lines.append(f"**表名: {table.name}**{row_info}")
            if table.comment:
                lines.append(f"说明: {table.comment}")
            
            lines.append("字段:")
            for col in table.columns:
                pk_mark = " [PK]" if col.is_primary_key else ""
                fk_mark = f" [FK->{col.foreign_key_ref}]" if col.is_foreign_key else ""
                comment = f" - {col.comment}" if col.comment else ""
                lines.append(f"  - {col.name} ({col.type}){pk_mark}{fk_mark}{comment}")
            
            if table.sample_data:
                lines.append(f"样例数据: {table.sample_data[0] if table.sample_data else '{}'}")
            lines.append("")
        
        return "\n".join(lines)


# 全局数据源管理器
_datasource_manager: Optional[DatasourceManager] = None


def get_datasource_manager() -> DatasourceManager:
    """获取数据源管理器"""
    global _datasource_manager
    if _datasource_manager is None:
        _datasource_manager = DatasourceManager()
    return _datasource_manager
