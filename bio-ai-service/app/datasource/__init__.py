"""
数据源模块

管理外部数据库连接，支持MySQL和PostgreSQL
"""

from app.datasource.models import (
    DatasourceType,
    DatasourceConfig,
    DatasourceInfo,
    TableSchema,
    ColumnInfo,
    DatabaseSchema
)
from app.datasource.connection_manager import (
    DatasourceManager,
    get_datasource_manager
)

__all__ = [
    "DatasourceType",
    "DatasourceConfig", 
    "DatasourceInfo",
    "TableSchema",
    "ColumnInfo",
    "DatabaseSchema",
    "DatasourceManager",
    "get_datasource_manager"
]
