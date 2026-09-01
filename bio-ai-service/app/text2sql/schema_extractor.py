"""
Schema提取器

从数据库中提取表结构信息，用于SQL生成
"""

from typing import List, Dict, Any, Optional
from sqlalchemy import inspect
from sqlalchemy.engine import Engine

from app.core.logging import get_logger
from app.datasource.models import TableSchema, ColumnInfo, DatabaseSchema

logger = get_logger(__name__)


class SchemaExtractor:
    """
    数据库Schema提取器
    
    提取表结构、字段信息、外键关系等
    """
    
    def __init__(self, engine: Engine):
        self.engine = engine
        self.inspector = inspect(engine)
    
    def extract_all_tables(self) -> List[TableSchema]:
        """提取所有表的Schema"""
        tables = []
        
        for table_name in self.inspector.get_table_names():
            try:
                table = self.extract_table(table_name)
                if table:
                    tables.append(table)
            except Exception as e:
                logger.warning(f"Failed to extract table {table_name}: {e}")
        
        return tables
    
    def extract_table(self, table_name: str) -> Optional[TableSchema]:
        """提取单个表的Schema"""
        try:
            # 获取主键
            pk_constraint = self.inspector.get_pk_constraint(table_name)
            pk_columns = pk_constraint.get("constrained_columns", []) if pk_constraint else []
            
            # 获取外键
            fk_info = {}
            for fk in self.inspector.get_foreign_keys(table_name):
                for col in fk.get("constrained_columns", []):
                    ref_table = fk.get("referred_table", "")
                    ref_cols = fk.get("referred_columns", [])
                    if ref_cols:
                        fk_info[col] = f"{ref_table}.{ref_cols[0]}"
            
            # 获取列信息
            columns = []
            for col in self.inspector.get_columns(table_name):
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
                table_comment = self.inspector.get_table_comment(table_name).get("text")
            except Exception:
                pass
            
            return TableSchema(
                name=table_name,
                comment=table_comment,
                columns=columns,
                primary_keys=pk_columns,
                foreign_keys=fk_info
            )
            
        except Exception as e:
            logger.error(f"Failed to extract table {table_name}: {e}")
            return None
    
    def get_relevant_tables(self, question: str, all_tables: List[TableSchema]) -> List[TableSchema]:
        """
        根据问题筛选相关表
        
        基于关键词匹配，返回可能相关的表
        """
        question_lower = question.lower()
        relevant = []
        
        for table in all_tables:
            score = 0
            
            # 表名匹配
            if table.name.lower() in question_lower:
                score += 10
            
            # 表注释匹配
            if table.comment and any(word in table.comment.lower() for word in question_lower.split()):
                score += 5
            
            # 列名匹配
            for col in table.columns:
                if col.name.lower() in question_lower:
                    score += 3
                if col.comment and any(word in col.comment.lower() for word in question_lower.split()):
                    score += 2
            
            if score > 0:
                relevant.append((table, score))
        
        # 按相关度排序
        relevant.sort(key=lambda x: x[1], reverse=True)
        
        # 返回最相关的表（最多10个）
        return [t[0] for t in relevant[:10]]
    
    def to_prompt_format(
        self, 
        tables: List[TableSchema], 
        include_sample: bool = True
    ) -> str:
        """
        将Schema转换为LLM Prompt格式
        
        Args:
            tables: 表结构列表
            include_sample: 是否包含样例数据
        
        Returns:
            格式化的Schema字符串
        """
        lines = ["### 数据库表结构\n"]
        
        for table in tables:
            lines.append(f"**表: {table.name}**")
            if table.comment:
                lines.append(f"说明: {table.comment}")
            
            lines.append("字段:")
            for col in table.columns:
                pk_mark = " [主键]" if col.is_primary_key else ""
                fk_mark = f" [外键->{col.foreign_key_ref}]" if col.is_foreign_key else ""
                null_mark = " [可空]" if col.nullable else " [非空]"
                comment = f" - {col.comment}" if col.comment else ""
                lines.append(f"  - {col.name} ({col.type}){pk_mark}{fk_mark}{null_mark}{comment}")
            
            if include_sample and table.sample_data:
                lines.append(f"样例: {table.sample_data[0]}")
            
            lines.append("")
        
        return "\n".join(lines)
    
    def get_table_relationships(self, tables: List[TableSchema]) -> str:
        """
        获取表之间的关系描述
        """
        relationships = []
        
        for table in tables:
            for fk_col, ref in table.foreign_keys.items():
                relationships.append(f"- {table.name}.{fk_col} -> {ref}")
        
        if relationships:
            return "### 表关系\n" + "\n".join(relationships)
        return ""
