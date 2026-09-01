"""
结果解释器

使用LLM解读SQL查询结果
支持结构化输出 (Phase B) 和自由文本回退
"""

from typing import Optional, List, Dict, Any
import json

from app.core.logging import get_logger
from app.core.config import settings
from app.rag.llm import get_llm_manager
from app.text2sql.sql_executor import SQLExecutionResult

logger = get_logger(__name__)


# JSON Schema for structured interpretation output
INTERPRETATION_SCHEMA = {
    "type": "json_schema",
    "json_schema": {
        "name": "result_interpretation",
        "strict": True,
        "schema": {
            "type": "object",
            "properties": {
                "summary": {
                    "type": "string",
                    "description": "Brief summary of key findings in Chinese, under 300 characters"
                },
                "insights": {
                    "type": "array",
                    "items": {"type": "string"},
                    "description": "List of 1-3 key insights or trends"
                },
                "viz_suggestion": {
                    "type": "object",
                    "properties": {
                        "chart_type": {
                            "type": "string",
                            "description": "Suggested chart type: bar, line, pie, scatter, area, or none"
                        },
                        "x_column": {
                            "type": ["string", "null"],
                            "description": "Suggested X-axis column name"
                        },
                        "y_column": {
                            "type": ["string", "null"],
                            "description": "Suggested Y-axis column name"
                        }
                    },
                    "required": ["chart_type", "x_column", "y_column"],
                    "additionalProperties": False
                },
                "followup_questions": {
                    "type": "array",
                    "items": {"type": "string"},
                    "description": "1-3 suggested follow-up analysis questions"
                }
            },
            "required": ["summary", "insights", "viz_suggestion", "followup_questions"],
            "additionalProperties": False
        }
    }
}

INTERPRETATION_JSON_MODE = {"type": "json_object"}


class InterpretationResult:
    """Structured interpretation result."""
    
    def __init__(
        self,
        summary: str,
        insights: List[str] = None,
        viz_suggestion: Dict[str, Any] = None,
        followup_questions: List[str] = None,
    ):
        self.summary = summary
        self.insights = insights or []
        self.viz_suggestion = viz_suggestion or {}
        self.followup_questions = followup_questions or []


class ResultInterpreter:
    """
    查询结果解释器
    
    使用LLM将查询结果解读为自然语言
    Phase B: 支持结构化输出
    """
    
    SYSTEM_PROMPT = """你是一个专业的数据分析师。请根据SQL查询结果，用通俗易懂的自然语言解读数据。

## 要求
1. 简明扼要地总结查询结果的关键发现
2. 指出数据中的重要趋势或异常
3. 如果适用，提供简单的分析建议
4. 使用中文回答
5. 回答控制在300字以内

## 输出格式
直接输出解读文本，不要包含标题或前言。
"""

    SYSTEM_PROMPT_STRUCTURED = """你是一个专业的数据分析师。请根据SQL查询结果，解读数据并返回JSON格式。

## 要求
1. summary: 300字以内的关键发现总结（中文）
2. insights: 1-3个关键洞察
3. viz_suggestion: 图表建议（chart_type可选: bar/line/pie/scatter/area/none, x_column, y_column为具体列名）
4. followup_questions: 1-3个后续分析问题建议
"""

    def __init__(self):
        self.llm_manager = get_llm_manager()
        self._structured_output_enabled = getattr(settings, 'enable_structured_output', True)
    
    async def interpret(
        self,
        question: str,
        sql: str,
        result: SQLExecutionResult,
        max_rows_for_prompt: int = 50
    ) -> str:
        """
        解读查询结果（返回文本摘要）
        
        Args:
            question: 用户原始问题
            sql: 执行的SQL
            result: 查询结果
            max_rows_for_prompt: 用于Prompt的最大行数
        
        Returns:
            自然语言解读
        """
        if not result.success:
            return f"查询执行失败: {result.error}"
        
        if not result.rows:
            return "查询结果为空，没有找到符合条件的数据。"
        
        # Try structured interpretation first
        if self._structured_output_enabled:
            try:
                structured = await self.interpret_structured(question, sql, result, max_rows_for_prompt)
                return structured.summary
            except Exception as e:
                logger.warning(f"Structured interpretation failed, falling back to free-text: {e}")
        
        return await self._interpret_freetext(question, sql, result, max_rows_for_prompt)
    
    async def interpret_structured(
        self,
        question: str,
        sql: str,
        result: SQLExecutionResult,
        max_rows_for_prompt: int = 50
    ) -> InterpretationResult:
        """
        结构化解读查询结果
        
        Returns:
            InterpretationResult with summary, insights, viz_suggestion, followup_questions
        """
        if not result.success or not result.rows:
            return InterpretationResult(
                summary="查询结果为空，没有找到符合条件的数据。" if not result.rows else f"查询执行失败: {result.error}"
            )
        
        rows_for_prompt = result.rows[:max_rows_for_prompt]
        user_prompt = self._build_user_prompt(question, sql, result, rows_for_prompt)
        
        messages = [
            {"role": "system", "content": self.SYSTEM_PROMPT_STRUCTURED},
            {"role": "user", "content": user_prompt}
        ]
        
        # Try json_schema first, fall back to json_object
        response = None
        for fmt in [INTERPRETATION_SCHEMA, INTERPRETATION_JSON_MODE]:
            try:
                response = await self.llm_manager.generate_with_fallback(
                    messages=messages,
                    temperature=0.7,
                    max_tokens=1024,
                    response_format=fmt,
                )
                break
            except Exception as e:
                logger.debug(f"Structured interpretation format {fmt.get('type')} failed: {e}")
                continue
        
        if response is None:
            raise RuntimeError("All structured interpretation formats failed")
        
        parsed = json.loads(response.content)
        
        interp = InterpretationResult(
            summary=parsed.get("summary", ""),
            insights=parsed.get("insights", []),
            viz_suggestion=parsed.get("viz_suggestion", {}),
            followup_questions=parsed.get("followup_questions", []),
        )
        
        logger.info(f"Structured interpretation: {interp.summary[:100]}...")
        return interp
    
    async def _interpret_freetext(
        self,
        question: str,
        sql: str,
        result: SQLExecutionResult,
        max_rows_for_prompt: int = 50
    ) -> str:
        """Free-text interpretation (legacy fallback)."""
        rows_for_prompt = result.rows[:max_rows_for_prompt]
        user_prompt = self._build_user_prompt(question, sql, result, rows_for_prompt)
        
        messages = [
            {"role": "system", "content": self.SYSTEM_PROMPT},
            {"role": "user", "content": user_prompt}
        ]
        
        try:
            response = await self.llm_manager.generate_with_fallback(
                messages=messages,
                temperature=0.7,
                max_tokens=512
            )
            
            interpretation = response.content.strip()
            logger.info(f"Generated interpretation (freetext): {interpretation[:100]}...")
            return interpretation
            
        except Exception as e:
            logger.error(f"Result interpretation failed: {e}")
            return self._basic_interpretation(result)
    
    def _build_user_prompt(
        self,
        question: str,
        sql: str,
        result: SQLExecutionResult,
        rows_for_prompt: List[Dict[str, Any]],
    ) -> str:
        """Build user prompt for interpretation."""
        return f"""## 用户问题
{question}

## 执行的SQL
```sql
{sql}
```

## 查询结果
共 {result.row_count} 行数据{', 以下为前50行' if result.row_count > 50 else ''}:

{self._format_result_for_prompt(result.columns, rows_for_prompt)}

## 请解读上述查询结果
"""
    
    def _format_result_for_prompt(
        self, 
        columns: List[str], 
        rows: List[Dict[str, Any]]
    ) -> str:
        """格式化结果用于Prompt"""
        if not rows:
            return "无数据"
        
        # 使用JSON格式更紧凑
        lines = [f"列: {', '.join(columns)}"]
        lines.append("数据:")
        
        for i, row in enumerate(rows[:20], 1):
            values = [str(row.get(col, ""))[:50] for col in columns]  # 截断长值
            lines.append(f"  {i}. {' | '.join(values)}")
        
        if len(rows) > 20:
            lines.append(f"  ... (共{len(rows)}行)")
        
        return "\n".join(lines)
    
    def _basic_interpretation(self, result: SQLExecutionResult) -> str:
        """基础解读（LLM失败时使用）"""
        if not result.rows:
            return "查询结果为空。"
        
        return f"查询返回了 {result.row_count} 条数据，耗时 {result.execution_time_ms:.2f} 毫秒。"
    
    async def suggest_followup_questions(
        self,
        question: str,
        sql: str,
        result: SQLExecutionResult
    ) -> List[str]:
        """
        生成后续问题建议
        
        If structured output is available, uses interpret_structured's followup_questions.
        Otherwise falls back to separate LLM call.
        """
        if not result.success or not result.rows:
            return []
        
        user_prompt = f"""基于以下查询，建议3个相关的后续分析问题：

用户问题: {question}
SQL: {sql}
结果行数: {result.row_count}
列: {', '.join(result.columns)}

请只返回3个问题，每行一个，不要编号。"""
        
        messages = [
            {"role": "system", "content": "你是一个数据分析师，帮助用户发现更多数据洞察。"},
            {"role": "user", "content": user_prompt}
        ]
        
        try:
            response = await self.llm_manager.generate_with_fallback(
                messages=messages,
                temperature=0.8,
                max_tokens=200
            )
            
            # 解析返回的问题
            questions = [q.strip() for q in response.content.strip().split('\n') if q.strip()]
            return questions[:3]
            
        except Exception as e:
            logger.error(f"Failed to generate followup questions: {e}")
            return []
