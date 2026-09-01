"""
Text-to-SQL模块

支持自然语言查询数据库
"""

from app.text2sql.schema_extractor import SchemaExtractor
from app.text2sql.sql_generator import SQLGenerator
from app.text2sql.sql_validator import SQLValidator, SQLValidationError
from app.text2sql.sql_executor import SQLExecutor, SQLExecutionResult
from app.text2sql.result_interpreter import ResultInterpreter
from app.text2sql.schema_linker import SchemaLinker, SchemaLinkerConfig, LinkedSchema, get_schema_linker
from app.text2sql.sql_rewriter import SQLRewriter
from app.text2sql.pipeline import (
    Text2SQLPipeline, get_pipeline,
    PipelineResult, PipelineOptions, UserContext, PipelineTrace, PipelineStage
)

__all__ = [
    "SchemaExtractor",
    "SQLGenerator", 
    "SQLValidator",
    "SQLValidationError",
    "SQLExecutor",
    "SQLExecutionResult",
    "ResultInterpreter",
    "SchemaLinker",
    "SchemaLinkerConfig",
    "LinkedSchema",
    "get_schema_linker",
    "SQLRewriter",
    "Text2SQLPipeline",
    "get_pipeline",
    "PipelineResult",
    "PipelineOptions",
    "UserContext",
    "PipelineTrace",
    "PipelineStage",
]
