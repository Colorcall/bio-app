"""
SQL校验器

校验SQL安全性，防止危险操作
"""

import re
from typing import Tuple, List, Optional
from enum import Enum

from app.core.logging import get_logger

try:
    import sqlglot
    from sqlglot import exp
    from sqlglot.errors import ParseError
except Exception:  # pragma: no cover
    sqlglot = None
    exp = None
    ParseError = Exception

logger = get_logger(__name__)


class SQLValidationError(Exception):
    """SQL校验错误"""
    
    def __init__(self, message: str, sql: str, violation_type: str):
        super().__init__(message)
        self.message = message  # 保存message属性以便访问
        self.sql = sql
        self.violation_type = violation_type


class ViolationType(str, Enum):
    """违规类型"""
    DDL = "ddl"  # CREATE, DROP, ALTER
    DML = "dml"  # INSERT, UPDATE, DELETE
    DCL = "dcl"  # GRANT, REVOKE
    INJECTION = "injection"  # SQL注入
    DANGEROUS = "dangerous"  # 其他危险操作
    SYNTAX = "syntax"  # 语法错误
    MULTI_STATEMENT = "multi_statement"  # B3: 多语句
    SUSPICIOUS_FUNCTION = "suspicious_function"  # B3: 可疑函数


class SQLValidator:
    """
    SQL安全校验器
    
    只允许SELECT查询，禁止所有修改操作
    """
    
    # 禁止的SQL关键字（DDL）
    FORBIDDEN_DDL = [
        r'\bCREATE\b',
        r'\bDROP\b',
        r'\bALTER\b',
        r'\bTRUNCATE\b',
        r'\bRENAME\b',
    ]
    
    # 禁止的SQL关键字（DML）
    FORBIDDEN_DML = [
        r'\bINSERT\b',
        r'\bUPDATE\b',
        r'\bDELETE\b',
        r'\bREPLACE\b',
        r'\bMERGE\b',
    ]
    
    # 禁止的SQL关键字（DCL）
    FORBIDDEN_DCL = [
        r'\bGRANT\b',
        r'\bREVOKE\b',
    ]
    
    # 禁止的危险操作
    FORBIDDEN_DANGEROUS = [
        r'\bEXEC\b',
        r'\bEXECUTE\b',
        r'\bCALL\b',
        r'\bLOAD\b',
        r'\bINTO\s+OUTFILE\b',
        r'\bINTO\s+DUMPFILE\b',
        r'\bFOR\s+UPDATE\b',
        r'--',  # SQL注释
        r'/\*',  # 块注释
        r';\s*(SELECT|INSERT|UPDATE|DELETE|DROP|CREATE|ALTER)\b',  # 多语句（只匹配SQL关键字）
    ]
    
    # SQL注入特征
    INJECTION_PATTERNS = [
        r"'\s*OR\s+'",
        r"'\s*OR\s+1\s*=\s*1",
        r"'\s*;\s*--",
        r"UNION\s+SELECT.*--",
        r"SLEEP\s*\(",
        r"BENCHMARK\s*\(",
        r"WAITFOR\s+DELAY",
    ]
    
    # B3: Suspicious functions that could be used for attacks
    SUSPICIOUS_FUNCTIONS = [
        "SLEEP",
        "BENCHMARK",
        "LOAD_FILE",
        "INTO_OUTFILE",
        "INTO_DUMPFILE",
        "SYSTEM",
        "EXEC",
        "EXECUTE",
        "SP_EXECUTESQL",
        "XP_CMDSHELL",
        "XP_REGREAD",
        "XP_REGWRITE",
        "DBMS_PIPE",
        "UTL_HTTP",
        "UTL_FILE",
    ]
    
    def __init__(self, max_result_rows: int = 10000, dialect: str = "mysql"):
        self.max_result_rows = max_result_rows
        self.dialect = dialect
    
    def validate(self, sql: str) -> Tuple[bool, Optional[str]]:
        """
        校验SQL安全性
        
        Args:
            sql: 待校验的SQL语句
        
        Returns:
            (是否通过, 错误信息)
        """
        if not sql or not sql.strip():
            return False, "SQL语句为空"
        
        sql_upper = sql.upper().strip()

        # AST 校验（Phase 5）：强制只读 + 禁止多语句
        is_ast_valid, ast_error = self._validate_readonly_ast(sql)
        if not is_ast_valid:
            return False, ast_error
        
        # 检查是否为SELECT语句
        if not self._is_select_statement(sql_upper):
            return False, "只允许SELECT查询语句"
        
        # 检查DDL
        for pattern in self.FORBIDDEN_DDL:
            if re.search(pattern, sql_upper):
                return False, f"禁止使用DDL语句: {pattern}"
        
        # 检查DML
        for pattern in self.FORBIDDEN_DML:
            if re.search(pattern, sql_upper):
                return False, f"禁止使用DML语句: {pattern}"
        
        # 检查DCL
        for pattern in self.FORBIDDEN_DCL:
            if re.search(pattern, sql_upper):
                return False, f"禁止使用DCL语句: {pattern}"
        
        # 检查危险操作
        for pattern in self.FORBIDDEN_DANGEROUS:
            if re.search(pattern, sql_upper):
                return False, f"检测到危险操作: {pattern}"
        
        # 检查SQL注入
        for pattern in self.INJECTION_PATTERNS:
            if re.search(pattern, sql_upper):
                return False, f"检测到可能的SQL注入: {pattern}"
        
        # 检查LIMIT（强制添加限制）
        if not self._has_limit(sql_upper):
            logger.warning(f"SQL没有LIMIT子句，将自动添加LIMIT {self.max_result_rows}")
        
        return True, None

    def _validate_readonly_ast(self, sql: str) -> Tuple[bool, Optional[str]]:
        """Best-effort SQL AST validation using sqlglot.

        Rationale (Phase 5): regex checks are useful but can be bypassed in edge cases.
        AST validation ensures the statement is a single read-only query.
        """
        if sqlglot is None:
            return True, None

        try:
            statements = sqlglot.parse(sql, dialect=self.dialect)
        except ParseError as e:
            return False, f"SQL语法错误: {e}"
        except Exception as e:
            return False, f"SQL语法错误: {e}"

        if not statements:
            return False, "SQL语句为空"
        if len(statements) != 1:
            return False, "禁止执行多语句 SQL"

        stmt = statements[0]

        forbidden_node_names = [
            "Insert",
            "Update",
            "Delete",
            "Create",
            "Drop",
            "Alter",
            "Truncate",
            "Merge",
            "Command",
            "Transaction",
            "Into",
        ]
        for name in forbidden_node_names:
            node_type = getattr(exp, name, None)
            if node_type is None:
                continue
            if stmt.find(node_type) is not None:
                return False, "只允许只读 SELECT 查询，禁止包含写操作"

        # Ensure there is a SELECT somewhere (covers WITH/UNION)
        if stmt.find(exp.Select) is None:
            return False, "只允许SELECT查询语句"

        # Disallow locking reads
        if re.search(r"\bFOR\s+UPDATE\b", sql.upper()):
            return False, "禁止使用 FOR UPDATE（非只读查询）"
        
        # B3: Check for suspicious functions in AST
        suspicious_error = self._check_suspicious_functions(stmt)
        if suspicious_error:
            return False, suspicious_error

        return True, None
    
    def _check_suspicious_functions(self, stmt: exp.Expression) -> Optional[str]:
        """
        B3: Check for suspicious function calls in the AST.
        
        Args:
            stmt: Parsed SQL statement
            
        Returns:
            Error message if suspicious function found, None otherwise
        """
        if exp is None:
            return None
        
        # Find all function calls in the AST
        for func in stmt.find_all(exp.Func):
            func_name = func.name.upper() if hasattr(func, 'name') else ""
            
            # Check against suspicious functions list
            if func_name in self.SUSPICIOUS_FUNCTIONS:
                return f"检测到可疑函数调用: {func_name}"
            
            # Also check the sql_name for Anonymous functions
            if hasattr(func, 'sql_name'):
                sql_name = func.sql_name().upper()
                if sql_name in self.SUSPICIOUS_FUNCTIONS:
                    return f"检测到可疑函数调用: {sql_name}"
        
        return None
    
    def _is_select_statement(self, sql: str) -> bool:
        """检查是否为SELECT语句"""
        sql = sql.strip()
        # 支持SELECT和WITH...SELECT (CTE)
        return sql.startswith('SELECT') or sql.startswith('WITH')
    
    def _has_limit(self, sql: str) -> bool:
        """检查是否有LIMIT子句"""
        return bool(re.search(r'\bLIMIT\s+\d+', sql))
    
    def sanitize(self, sql: str) -> str:
        """
        清理SQL，添加安全限制
        
        Args:
            sql: 原始SQL
        
        Returns:
            清理后的SQL
        """
        sql = sql.strip()
        
        # 移除末尾分号
        if sql.endswith(';'):
            sql = sql[:-1].strip()
        
        # 如果没有LIMIT，添加LIMIT
        if not self._has_limit(sql.upper()):
            # Check if SQL contains UNION - need to wrap in subquery
            if self._has_union(sql.upper()):
                sql = f"SELECT * FROM ({sql}) AS union_result LIMIT {self.max_result_rows}"
            else:
                sql = f"{sql} LIMIT {self.max_result_rows}"
        
        return sql
    
    def _has_union(self, sql: str) -> bool:
        """检查是否有UNION子句"""
        return bool(re.search(r'\bUNION\b', sql))
    
    def validate_and_sanitize(self, sql: str) -> str:
        """
        校验并清理SQL
        
        Args:
            sql: 原始SQL
        
        Returns:
            清理后的SQL
        
        Raises:
            SQLValidationError: 校验失败
        """
        is_valid, error = self.validate(sql)
        
        if not is_valid:
            raise SQLValidationError(
                message=error,
                sql=sql,
                violation_type=self._get_violation_type(error)
            )
        
        return self.sanitize(sql)
    
    def _get_violation_type(self, error: str) -> str:
        """根据错误信息判断违规类型"""
        if "DDL" in error:
            return ViolationType.DDL
        elif "DML" in error:
            return ViolationType.DML
        elif "DCL" in error:
            return ViolationType.DCL
        elif "注入" in error:
            return ViolationType.INJECTION
        elif "多语句" in error:
            return ViolationType.MULTI_STATEMENT
        elif "可疑函数" in error:
            return ViolationType.SUSPICIOUS_FUNCTION
        else:
            return ViolationType.DANGEROUS
