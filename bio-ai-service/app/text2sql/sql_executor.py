"""
SQL执行器

安全执行SQL查询，支持超时和结果限制
"""

import time
from typing import List, Dict, Any, Optional
from dataclasses import dataclass, field
from datetime import datetime

from sqlalchemy import text
from sqlalchemy.engine import Engine
from sqlalchemy.exc import SQLAlchemyError

from app.core.logging import get_logger

logger = get_logger(__name__)


@dataclass
class SQLExecutionResult:
    """SQL执行结果"""
    success: bool = True
    sql: str = ""
    columns: List[str] = field(default_factory=list)
    rows: List[Dict[str, Any]] = field(default_factory=list)
    row_count: int = 0
    execution_time_ms: float = 0.0
    error: Optional[str] = None
    truncated: bool = False  # 是否因超过限制而截断
    executed_at: datetime = field(default_factory=datetime.now)


class SQLExecutor:
    """
    SQL执行器
    
    安全执行只读SQL查询
    """
    
    def __init__(
        self,
        engine: Engine,
        timeout_seconds: int = 30,
        max_rows: int = 10000
    ):
        self.engine = engine
        self.timeout_seconds = timeout_seconds
        self.max_rows = max_rows
    
    async def execute(self, sql: str) -> SQLExecutionResult:
        """
        执行SQL查询
        
        Args:
            sql: 待执行的SQL语句（已经过校验）
        
        Returns:
            SQLExecutionResult
        """
        start_time = time.perf_counter()
        
        try:
            with self.engine.connect() as conn:
                # 设置查询超时（MySQL）
                try:
                    conn.execute(text(f"SET max_execution_time = {self.timeout_seconds * 1000}"))
                except Exception:
                    pass  # PostgreSQL等不支持此语法
                
                # 执行查询
                result = conn.execute(text(sql))
                
                # 获取列名
                columns = list(result.keys()) if result.keys() else []
                
                # 获取结果
                rows = []
                truncated = False
                for i, row in enumerate(result):
                    if i >= self.max_rows:
                        truncated = True
                        break
                    # 转换为字典
                    row_dict = {}
                    for j, col in enumerate(columns):
                        value = row[j]
                        # 处理特殊类型
                        if isinstance(value, datetime):
                            value = value.isoformat()
                        elif isinstance(value, bytes):
                            value = value.decode('utf-8', errors='replace')
                        row_dict[col] = value
                    rows.append(row_dict)
            
            execution_time = (time.perf_counter() - start_time) * 1000
            
            logger.info(f"SQL executed successfully: {len(rows)} rows in {execution_time:.2f}ms")
            
            return SQLExecutionResult(
                success=True,
                sql=sql,
                columns=columns,
                rows=rows,
                row_count=len(rows),
                execution_time_ms=round(execution_time, 2),
                truncated=truncated,
                executed_at=datetime.now()
            )
            
        except SQLAlchemyError as e:
            execution_time = (time.perf_counter() - start_time) * 1000
            error_msg = str(e.orig) if hasattr(e, 'orig') else str(e)
            logger.error(f"SQL execution failed: {error_msg}")
            
            return SQLExecutionResult(
                success=False,
                sql=sql,
                execution_time_ms=round(execution_time, 2),
                error=error_msg,
                executed_at=datetime.now()
            )
        
        except Exception as e:
            execution_time = (time.perf_counter() - start_time) * 1000
            logger.error(f"Unexpected error during SQL execution: {e}")
            
            return SQLExecutionResult(
                success=False,
                sql=sql,
                execution_time_ms=round(execution_time, 2),
                error=str(e),
                executed_at=datetime.now()
            )
    
    def result_to_markdown(self, result: SQLExecutionResult) -> str:
        """将结果转换为Markdown表格"""
        if not result.success:
            return f"**执行错误**: {result.error}"
        
        if not result.rows:
            return "查询结果为空"
        
        lines = []
        
        # 表头
        header = "| " + " | ".join(result.columns) + " |"
        separator = "|" + "|".join([" --- " for _ in result.columns]) + "|"
        lines.append(header)
        lines.append(separator)
        
        # 数据行（最多显示100行）
        for row in result.rows[:100]:
            cells = [str(row.get(col, "")) for col in result.columns]
            lines.append("| " + " | ".join(cells) + " |")
        
        if len(result.rows) > 100:
            lines.append(f"\n*...共 {result.row_count} 行，仅显示前100行*")
        
        if result.truncated:
            lines.append(f"\n*⚠️ 结果已截断，最多显示 {self.max_rows} 行*")
        
        return "\n".join(lines)
    
    def result_to_csv(self, result: SQLExecutionResult) -> str:
        """将结果转换为CSV格式"""
        if not result.success or not result.rows:
            return ""
        
        import csv
        import io
        
        output = io.StringIO()
        writer = csv.DictWriter(output, fieldnames=result.columns)
        writer.writeheader()
        writer.writerows(result.rows)
        
        return output.getvalue()
