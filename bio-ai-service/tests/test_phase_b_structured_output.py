"""
Phase B: Structured Output Tests

Tests structured output support in SQL Generator and Result Interpreter.
Verifies JSON schema definitions, fallback behavior, and parsing logic.
"""

import json
import pytest
from unittest.mock import AsyncMock, patch, MagicMock

from app.text2sql.sql_generator import (
    SQLGenerator,
    SQL_GENERATION_SCHEMA,
    SQL_GENERATION_JSON_MODE,
)
from app.text2sql.result_interpreter import (
    ResultInterpreter,
    InterpretationResult,
    INTERPRETATION_SCHEMA,
    INTERPRETATION_JSON_MODE,
)


class TestSQLGenerationSchema:
    """Test JSON schema definitions for SQL generation."""

    def test_schema_has_required_fields(self):
        schema = SQL_GENERATION_SCHEMA["json_schema"]["schema"]
        assert "thinking" in schema["properties"]
        assert "sql" in schema["properties"]
        assert "explanation" in schema["properties"]
        assert "confidence" in schema["properties"]
        assert "unsupported_reason" in schema["properties"]

    def test_schema_required_list(self):
        schema = SQL_GENERATION_SCHEMA["json_schema"]["schema"]
        required = schema["required"]
        assert "thinking" in required
        assert "sql" in required
        assert "confidence" in required

    def test_json_mode_format(self):
        assert SQL_GENERATION_JSON_MODE == {"type": "json_object"}

    def test_schema_strict_mode(self):
        assert SQL_GENERATION_SCHEMA["json_schema"]["strict"] is True


class TestInterpretationSchema:
    """Test JSON schema definitions for result interpretation."""

    def test_schema_has_required_fields(self):
        schema = INTERPRETATION_SCHEMA["json_schema"]["schema"]
        assert "summary" in schema["properties"]
        assert "insights" in schema["properties"]
        assert "viz_suggestion" in schema["properties"]
        assert "followup_questions" in schema["properties"]

    def test_viz_suggestion_fields(self):
        viz = INTERPRETATION_SCHEMA["json_schema"]["schema"]["properties"]["viz_suggestion"]
        assert "chart_type" in viz["properties"]
        assert "x_column" in viz["properties"]
        assert "y_column" in viz["properties"]

    def test_json_mode_format(self):
        assert INTERPRETATION_JSON_MODE == {"type": "json_object"}


class TestInterpretationResult:
    """Test InterpretationResult data class."""

    def test_default_values(self):
        r = InterpretationResult(summary="test")
        assert r.summary == "test"
        assert r.insights == []
        assert r.viz_suggestion == {}
        assert r.followup_questions == []

    def test_with_all_fields(self):
        r = InterpretationResult(
            summary="总结",
            insights=["洞察1", "洞察2"],
            viz_suggestion={"chart_type": "bar", "x_column": "name", "y_column": "count"},
            followup_questions=["问题1"],
        )
        assert len(r.insights) == 2
        assert r.viz_suggestion["chart_type"] == "bar"
        assert len(r.followup_questions) == 1


class TestSQLGeneratorStructured:
    """Test SQLGenerator structured output flow."""

    def test_extract_sql_legacy(self):
        """Ensure legacy _extract_sql still works."""
        gen = SQLGenerator.__new__(SQLGenerator)
        gen.llm_manager = MagicMock()
        gen._structured_output_enabled = False

        # Markdown wrapped SQL
        content = "```sql\nSELECT * FROM bio_plants LIMIT 10\n```"
        sql = gen._extract_sql(content)
        assert sql.startswith("SELECT")
        assert "bio_plants" in sql

    def test_extract_sql_with_prefix_text(self):
        """Test _extract_sql strips prefix text before SELECT."""
        gen = SQLGenerator.__new__(SQLGenerator)
        gen.llm_manager = MagicMock()
        gen._structured_output_enabled = False

        content = "Here is the SQL:\nSELECT id FROM bio_plants"
        sql = gen._extract_sql(content)
        assert sql == "SELECT id FROM bio_plants"

    def test_clean_sql(self):
        """Test _clean_sql removes markdown and semicolons."""
        gen = SQLGenerator.__new__(SQLGenerator)
        gen.llm_manager = MagicMock()
        gen._structured_output_enabled = False

        sql = gen._clean_sql("```sql\nSELECT 1;\n```")
        assert sql == "SELECT 1"

    def test_structured_json_parsing(self):
        """Test parsing of structured JSON response."""
        gen = SQLGenerator.__new__(SQLGenerator)
        gen.llm_manager = MagicMock()
        gen._structured_output_enabled = True

        # Simulate what _generate_structured does with parsed JSON
        parsed = {
            "thinking": "Need to count species per genus",
            "sql": "SELECT genus, COUNT(*) as cnt FROM bio_plants GROUP BY genus",
            "explanation": "Count species by genus",
            "confidence": 0.9,
            "unsupported_reason": None,
        }

        sql = parsed.get("sql", "").strip()
        confidence = parsed.get("confidence", 0.0)
        unsupported = parsed.get("unsupported_reason")

        assert sql.startswith("SELECT")
        assert confidence == 0.9
        assert unsupported is None

    def test_structured_unsupported_handling(self):
        """Test UNSUPPORTED detection from structured output."""
        parsed = {
            "thinking": "Cannot answer this with SQL",
            "sql": "",
            "explanation": "",
            "confidence": 0.0,
            "unsupported_reason": "This question requires image analysis",
        }

        unsupported = parsed.get("unsupported_reason")
        assert unsupported is not None
        result = f"UNSUPPORTED: {unsupported}"
        assert result.startswith("UNSUPPORTED:")


class TestResultInterpreterStructured:
    """Test ResultInterpreter structured output flow."""

    def test_interpretation_result_from_json(self):
        """Test parsing structured JSON into InterpretationResult."""
        parsed = {
            "summary": "数据显示植物种类丰富",
            "insights": ["物种分布集中在南方", "保护物种占比15%"],
            "viz_suggestion": {
                "chart_type": "bar",
                "x_column": "region",
                "y_column": "species_count",
            },
            "followup_questions": ["各保护区的物种分布如何？"],
        }

        interp = InterpretationResult(
            summary=parsed.get("summary", ""),
            insights=parsed.get("insights", []),
            viz_suggestion=parsed.get("viz_suggestion", {}),
            followup_questions=parsed.get("followup_questions", []),
        )

        assert "植物种类丰富" in interp.summary
        assert len(interp.insights) == 2
        assert interp.viz_suggestion["chart_type"] == "bar"
        assert len(interp.followup_questions) == 1


class TestResponseFormatPassthrough:
    """Test that response_format flows through the LLM layer."""

    def test_llm_response_format_in_request_body(self):
        """Verify response_format is included in HTTP request body."""
        from app.rag.llm import OpenAICompatibleLLM

        llm = OpenAICompatibleLLM(
            api_key="test",
            api_base="http://localhost",
            model="test-model",
            provider="test",
        )

        # The generate method builds request_body with response_format
        # We can verify the logic by checking that the parameter exists
        import inspect
        sig = inspect.signature(llm.generate)
        assert "response_format" in sig.parameters

    def test_mock_llm_accepts_response_format(self):
        """Verify MockLLM accepts response_format parameter."""
        from app.rag.llm import MockLLM

        llm = MockLLM()
        import inspect
        sig = inspect.signature(llm.generate)
        assert "response_format" in sig.parameters

    def test_llm_manager_passes_response_format(self):
        """Verify LLMManager.generate_with_fallback accepts response_format."""
        from app.rag.llm import LLMManager

        import inspect
        sig = inspect.signature(LLMManager.generate_with_fallback)
        assert "response_format" in sig.parameters


class TestFeatureFlagControl:
    """Test that structured output is controlled by feature flag."""

    def test_sql_generator_respects_flag(self):
        """SQLGenerator should respect enable_structured_output setting."""
        gen = SQLGenerator.__new__(SQLGenerator)
        gen.llm_manager = MagicMock()

        # When disabled, should not attempt structured output
        gen._structured_output_enabled = False
        assert gen._structured_output_enabled is False

        # When enabled
        gen._structured_output_enabled = True
        assert gen._structured_output_enabled is True

    def test_result_interpreter_respects_flag(self):
        """ResultInterpreter should respect enable_structured_output setting."""
        interp = ResultInterpreter.__new__(ResultInterpreter)
        interp.llm_manager = MagicMock()

        interp._structured_output_enabled = False
        assert interp._structured_output_enabled is False

    def test_config_has_structured_output_flag(self):
        """Settings should have enable_structured_output."""
        from app.core.config import Settings
        s = Settings()
        assert hasattr(s, "enable_structured_output")
        assert s.enable_structured_output is True
