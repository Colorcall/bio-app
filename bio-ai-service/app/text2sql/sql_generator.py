"""
SQL生成器

使用LLM将自然语言转换为SQL
支持结构化输出 (Phase B) 和自由文本回退
"""

from typing import Optional, List, Dict, Any
import re
import json

from app.core.logging import get_logger
from app.core.config import settings
from app.rag.llm import get_llm_manager, LLMResponse
from app.datasource.models import TableSchema

logger = get_logger(__name__)


# JSON Schema for structured SQL generation output
SQL_GENERATION_SCHEMA = {
    "type": "json_schema",
    "json_schema": {
        "name": "sql_generation",
        "strict": True,
        "schema": {
            "type": "object",
            "properties": {
                "thinking": {
                    "type": "string",
                    "description": "Brief reasoning about which tables and joins to use"
                },
                "sql": {
                    "type": "string",
                    "description": "The generated SQL SELECT statement, no semicolons"
                },
                "explanation": {
                    "type": "string",
                    "description": "One-line explanation of what the SQL does"
                },
                "confidence": {
                    "type": "number",
                    "description": "Confidence score 0.0-1.0"
                },
                "unsupported_reason": {
                    "type": ["string", "null"],
                    "description": "If the question cannot be answered with SQL, explain why. Otherwise null."
                }
            },
            "required": ["thinking", "sql", "explanation", "confidence", "unsupported_reason"],
            "additionalProperties": False
        }
    }
}

# Simpler JSON mode fallback (for providers that don't support json_schema)
SQL_GENERATION_JSON_MODE = {"type": "json_object"}


class SQLGenerator:
    """
    SQL生成器
    
    使用LLM将自然语言问题转换为SQL查询
    Phase B: 支持结构化输出，自动回退到自由文本
    """
    
    SYSTEM_PROMPT = """你是一个专业的SQL生成助手。根据用户的自然语言问题和数据库表结构，生成正确的SQL查询语句。

## 规则
1. 只生成一条SELECT查询语句，禁止生成INSERT、UPDATE、DELETE、DROP等修改数据的语句
2. SQL语句必须语法正确，可以直接执行
3. 使用正确的表名和列名，与提供的Schema完全一致
4. 合理使用JOIN、GROUP BY、ORDER BY、UNION ALL等子句
5. 对于中文问题，注意理解业务含义
6. 如果问题无法用SQL回答，返回"UNSUPPORTED: 原因"
7. 禁止使用分号，只生成一条完整的SQL语句

## 输出格式
只输出一条SQL语句，不要包含任何解释、markdown标记或分号。
如果需要合并多个结果，使用UNION ALL而不是多条语句。

## 示例
问题：查询物种数量最多的前10个保护区
输出：
SELECT r.name, COUNT(s.id) as species_count 
FROM reserve r 
LEFT JOIN species s ON s.reserve_id = r.id 
GROUP BY r.id, r.name 
ORDER BY species_count DESC 
LIMIT 10
"""

    SYSTEM_PROMPT_STRUCTURED = """你是一个专业的SQL生成助手。根据用户的自然语言问题和数据库表结构，生成正确的SQL查询语句。

## 规则
1. 只生成一条SELECT查询语句，禁止生成INSERT、UPDATE、DELETE、DROP等修改数据的语句
2. SQL语句必须语法正确，可以直接执行
3. 使用正确的表名和列名，与提供的Schema完全一致
4. 合理使用JOIN、GROUP BY、ORDER BY、UNION ALL等子句
5. 对于中文问题，注意理解业务含义
6. 禁止使用分号，只生成一条完整的SQL语句
7. 如果需要合并多个结果，使用UNION ALL而不是多条语句

## 输出要求
返回JSON格式，包含以下字段：
- thinking: 简要分析思路（用哪些表、如何JOIN）
- sql: 生成的SQL语句（不含分号和markdown标记）
- explanation: 一句话解释SQL的含义
- confidence: 置信度 0.0-1.0
- unsupported_reason: 如果无法用SQL回答，填写原因；否则为null
"""

    def __init__(self):
        self.llm_manager = get_llm_manager()
        self._structured_output_enabled = getattr(settings, 'enable_structured_output', True)
    
    async def generate(
        self,
        question: str,
        schema_prompt: str,
        dialect: str = "mysql",
        max_tokens: int = 1024,
        primary_tables: Optional[List[str]] = None,
    ) -> str:
        """
        生成SQL查询
        
        Args:
            question: 用户的自然语言问题
            schema_prompt: 数据库Schema的Prompt格式字符串
            dialect: 数据库方言 (mysql, postgresql)
            max_tokens: 最大token数
            primary_tables: 用户明确指定的主表列表，必须优先使用
        
        Returns:
            生成的SQL语句
        """
        if self._structured_output_enabled:
            try:
                return await self._generate_structured(question, schema_prompt, dialect, max_tokens, primary_tables)
            except Exception as e:
                logger.warning(f"Structured output failed, falling back to free-text: {e}")
        
        return await self._generate_freetext(question, schema_prompt, dialect, max_tokens, primary_tables)
    
    @staticmethod
    def _build_primary_tables_hint(primary_tables: Optional[List[str]]) -> str:
        """Build a strong instruction to restrict SQL to the specified primary tables."""
        if not primary_tables:
            return ""
        tables_str = "、".join(primary_tables)
        return f"""\n## ⚠️ 重要约束
用户明确指定只分析以下数据表：{tables_str}
请严格遵守：
1. 必须以这些表为核心进行查询，不得使用其他不相关的表
2. 如需JOIN辅助表（如分类表、关联表），可以JOIN，但主查询对象必须是上述指定表
3. 禁止将查询目标替换为其他数据模块的表（如指定动物表时不得查植物表）\n"""

    async def _generate_structured(
        self,
        question: str,
        schema_prompt: str,
        dialect: str = "mysql",
        max_tokens: int = 1024,
        primary_tables: Optional[List[str]] = None,
    ) -> str:
        """Generate SQL using structured JSON output."""
        primary_hint = self._build_primary_tables_hint(primary_tables)
        user_prompt = f"""## 数据库类型
{dialect.upper()}

{schema_prompt}{primary_hint}
## 用户问题
{question}
"""
        messages = [
            {"role": "system", "content": self.SYSTEM_PROMPT_STRUCTURED},
            {"role": "user", "content": user_prompt}
        ]
        
        # Try json_schema first, fall back to json_object
        response = None
        for fmt in [SQL_GENERATION_SCHEMA, SQL_GENERATION_JSON_MODE]:
            try:
                response = await self.llm_manager.generate_with_fallback(
                    messages=messages,
                    temperature=0.1,
                    max_tokens=max_tokens,
                    response_format=fmt,
                )
                break
            except Exception as e:
                logger.debug(f"Structured output format {fmt.get('type')} failed: {e}")
                continue
        
        if response is None:
            raise RuntimeError("All structured output formats failed")
        
        # Parse JSON response
        parsed = json.loads(response.content)
        
        sql = parsed.get("sql", "").strip()
        confidence = parsed.get("confidence", 0.0)
        unsupported = parsed.get("unsupported_reason")
        thinking = parsed.get("thinking", "")
        explanation = parsed.get("explanation", "")
        
        logger.info(
            f"Structured SQL gen: confidence={confidence:.2f}, "
            f"thinking={thinking[:80]}, explanation={explanation[:80]}"
        )
        
        if unsupported:
            return f"UNSUPPORTED: {unsupported}"
        
        if not sql:
            raise ValueError("Structured output returned empty SQL")
        
        # Clean up any accidental semicolons or markdown
        sql = self._clean_sql(sql)
        
        logger.info(f"Generated SQL (structured, confidence={confidence:.2f}): {sql[:200]}...")
        return sql
    
    async def _generate_freetext(
        self,
        question: str,
        schema_prompt: str,
        dialect: str = "mysql",
        max_tokens: int = 1024,
        primary_tables: Optional[List[str]] = None,
    ) -> str:
        """Generate SQL using free-text output (legacy fallback)."""
        primary_hint = self._build_primary_tables_hint(primary_tables)
        user_prompt = f"""## 数据库类型
{dialect.upper()}

{schema_prompt}{primary_hint}
## 用户问题
{question}

## 生成SQL
"""
        messages = [
            {"role": "system", "content": self.SYSTEM_PROMPT},
            {"role": "user", "content": user_prompt}
        ]
        
        try:
            response = await self.llm_manager.generate_with_fallback(
                messages=messages,
                temperature=0.1,
                max_tokens=max_tokens
            )
            
            sql = self._extract_sql(response.content)
            logger.info(f"Generated SQL (freetext): {sql[:200]}...")
            return sql
            
        except Exception as e:
            logger.error(f"SQL generation failed: {e}")
            raise
    
    def _clean_sql(self, sql: str) -> str:
        """Clean up SQL from structured output."""
        sql = sql.strip()
        sql = re.sub(r'```sql\s*', '', sql)
        sql = re.sub(r'```\s*', '', sql)
        if ';' in sql:
            sql = sql[:sql.find(';')].strip()
        return sql
    
    def _extract_sql(self, content: str) -> str:
        """从LLM响应中提取SQL (legacy free-text parsing)"""
        # 移除markdown代码块标记
        content = re.sub(r'```sql\s*', '', content)
        content = re.sub(r'```\s*', '', content)
        
        # 移除开头的解释文本
        lines = content.strip().split('\n')
        sql_lines = []
        started = False
        
        for line in lines:
            line_upper = line.strip().upper()
            # 检测SQL语句开始
            if line_upper.startswith(('SELECT', 'WITH', 'UNSUPPORTED')):
                started = True
            if started:
                sql_lines.append(line)
        
        sql = '\n'.join(sql_lines).strip() if sql_lines else content.strip()
        
        # 安全处理：只保留第一条SQL语句（去除分号后的内容）
        # 但保留UNION语句
        if ';' in sql:
            # 找到第一个分号的位置，只保留之前的内容
            first_semicolon = sql.find(';')
            sql = sql[:first_semicolon].strip()
        
        return sql
    
    async def generate_with_retry(
        self,
        question: str,
        schema_prompt: str,
        error_feedback: Optional[str] = None,
        dialect: str = "mysql",
        max_retries: int = 2
    ) -> str:
        """
        带重试的SQL生成
        
        如果SQL执行失败，使用错误反馈重新生成
        """
        for attempt in range(max_retries + 1):
            # 第一次尝试
            if attempt == 0:
                sql = await self.generate(question, schema_prompt, dialect)
            else:
                # 带错误反馈的重试
                retry_prompt = f"""## 数据库类型
{dialect.upper()}

{schema_prompt}

## 用户问题
{question}

## 上次生成的SQL执行出错
错误信息: {error_feedback}

请修正SQL并重新生成：
"""
                messages = [
                    {"role": "system", "content": self.SYSTEM_PROMPT},
                    {"role": "user", "content": retry_prompt}
                ]
                
                response = await self.llm_manager.generate_with_fallback(
                    messages=messages,
                    temperature=0.1,
                    max_tokens=1024
                )
                sql = self._extract_sql(response.content)
            
            # 检查是否为不支持的查询
            if sql.upper().startswith("UNSUPPORTED"):
                return sql
            
            return sql
        
        return sql
