"""
Phase F: Evaluation & Quality Framework Tests

Tests expanded eval suite, RAG evaluation metrics, agent evaluation,
and unified eval runner.
"""

import json
import pytest
from pathlib import Path

from tests.eval.rag_eval import (
    RAGEvaluator,
    RAGEvalCase,
    RAGEvalInput,
    RAGMetrics,
    RAGEvalReport,
)
from tests.eval.eval_runner import (
    AgentEvalCase,
    AgentEvalResult,
    AgentEvaluator,
    AgentEvalReport,
    EvalRunner,
    EvalSuiteReport,
)


# ============================================================
# Text2SQL Eval Suite v2
# ============================================================

class TestText2SQLEvalSuiteV2:
    """Test expanded eval suite file."""

    def test_v2_file_exists(self):
        p = Path(__file__).parent / "fixtures" / "text2sql_eval_cases_v2.json"
        assert p.exists(), "v2 eval cases file not found"

    def test_v2_case_count(self):
        p = Path(__file__).parent / "fixtures" / "text2sql_eval_cases_v2.json"
        with open(p, "r", encoding="utf-8") as f:
            data = json.load(f)
        cases = data["cases"]
        assert len(cases) >= 50, f"Expected >= 50 cases, got {len(cases)}"

    def test_v2_categories_expanded(self):
        p = Path(__file__).parent / "fixtures" / "text2sql_eval_cases_v2.json"
        with open(p, "r", encoding="utf-8") as f:
            data = json.load(f)
        categories = set(c["category"] for c in data["cases"])
        assert "count" in categories
        assert "aggregation" in categories
        assert "ranking" in categories
        assert "join" in categories
        assert "filter" in categories
        assert "statistics" in categories
        assert "unsupported" in categories
        assert "list" in categories

    def test_v2_difficulties(self):
        p = Path(__file__).parent / "fixtures" / "text2sql_eval_cases_v2.json"
        with open(p, "r", encoding="utf-8") as f:
            data = json.load(f)
        diffs = set(c["difficulty"] for c in data["cases"])
        assert diffs == {"easy", "medium", "hard"}

    def test_v2_unique_ids(self):
        p = Path(__file__).parent / "fixtures" / "text2sql_eval_cases_v2.json"
        with open(p, "r", encoding="utf-8") as f:
            data = json.load(f)
        ids = [c["id"] for c in data["cases"]]
        assert len(ids) == len(set(ids)), "Duplicate IDs found"

    def test_v2_all_cases_have_required_fields(self):
        p = Path(__file__).parent / "fixtures" / "text2sql_eval_cases_v2.json"
        with open(p, "r", encoding="utf-8") as f:
            data = json.load(f)
        for case in data["cases"]:
            assert "id" in case, f"Missing id in case"
            assert "category" in case, f"Missing category in {case.get('id')}"
            assert "difficulty" in case, f"Missing difficulty in {case.get('id')}"
            assert "question" in case, f"Missing question in {case.get('id')}"
            assert "expected_tables" in case, f"Missing expected_tables in {case.get('id')}"
            assert "expected_sql_pattern" in case, f"Missing pattern in {case.get('id')}"

    def test_v2_metadata_matches(self):
        p = Path(__file__).parent / "fixtures" / "text2sql_eval_cases_v2.json"
        with open(p, "r", encoding="utf-8") as f:
            data = json.load(f)
        meta = data["metadata"]
        assert meta["total_cases"] == len(data["cases"])


# ============================================================
# RAG Evaluator
# ============================================================

class TestRAGEvaluator:
    """Test RAG evaluation metrics."""

    def setup_method(self):
        self.evaluator = RAGEvaluator()

    def test_perfect_answer(self):
        inp = RAGEvalInput(
            case_id="test",
            question="什么是生物多样性?",
            answer="生物多样性是指物种多样性、遗传多样性和生态系统多样性。",
            contexts=["生物多样性是指物种多样性、遗传多样性和生态系统多样性的总和。"],
            expected_keywords=["物种多样性", "遗传多样性", "生态系统多样性"],
        )
        m = self.evaluator.evaluate(inp)
        assert m.faithfulness > 0.5
        assert m.keyword_coverage == 1.0
        assert m.overall > 0.5

    def test_empty_answer(self):
        inp = RAGEvalInput(
            case_id="empty",
            question="什么是生物多样性?",
            answer="",
            contexts=["生物多样性..."],
            expected_keywords=["生物多样性"],
        )
        m = self.evaluator.evaluate(inp)
        assert m.faithfulness == 0.0
        assert m.answer_relevancy == 0.0
        assert m.keyword_coverage == 0.0

    def test_no_context(self):
        inp = RAGEvalInput(
            case_id="no_ctx",
            question="什么是红色名录?",
            answer="红色名录是IUCN的评估体系。",
            contexts=[],
            expected_keywords=["红色名录", "IUCN"],
        )
        m = self.evaluator.evaluate(inp)
        assert m.faithfulness == 0.0
        assert m.context_recall == 0.0

    def test_keyword_coverage_partial(self):
        inp = RAGEvalInput(
            case_id="partial",
            question="保护植物有哪些?",
            answer="银杉是国家一级保护植物。",
            contexts=["银杉是保护植物"],
            expected_keywords=["银杉", "水杉", "珙桐"],
        )
        m = self.evaluator.evaluate(inp)
        assert 0.3 <= m.keyword_coverage <= 0.4  # 1 of 3

    def test_source_accuracy_perfect(self):
        inp = RAGEvalInput(
            case_id="src",
            question="q",
            answer="a",
            contexts=["c"],
            sources=["doc1.pdf", "doc2.pdf"],
            expected_sources=["doc1.pdf"],
        )
        m = self.evaluator.evaluate(inp)
        assert m.source_accuracy == 1.0

    def test_source_accuracy_none(self):
        inp = RAGEvalInput(
            case_id="src_none",
            question="q",
            answer="a",
            contexts=["c"],
            sources=[],
            expected_sources=["doc1.pdf"],
        )
        m = self.evaluator.evaluate(inp)
        assert m.source_accuracy == 0.0

    def test_context_precision_top_relevant(self):
        inp = RAGEvalInput(
            case_id="prec",
            question="生物多样性保护",
            answer="保护",
            contexts=["生物多样性保护是重要的", "无关内容"],
            expected_keywords=["生物多样性", "保护"],
        )
        m = self.evaluator.evaluate(inp)
        assert m.context_precision > 0.0

    def test_generate_report(self):
        results = [
            RAGMetrics(case_id="a", faithfulness=0.8, answer_relevancy=0.9,
                       context_precision=0.7, context_recall=0.6,
                       keyword_coverage=1.0, source_accuracy=1.0, overall=0.85),
            RAGMetrics(case_id="b", faithfulness=0.6, answer_relevancy=0.7,
                       context_precision=0.5, context_recall=0.4,
                       keyword_coverage=0.5, source_accuracy=0.5, overall=0.55),
        ]
        report = self.evaluator.generate_report(results)
        assert report.total_cases == 2
        assert report.avg_faithfulness == pytest.approx(0.7)
        assert report.avg_overall == pytest.approx(0.7)

    def test_generate_report_with_categories(self):
        cases = [
            RAGEvalCase(id="a", question="q1", expected_answer="a1", category="concept"),
            RAGEvalCase(id="b", question="q2", expected_answer="a2", category="method"),
        ]
        results = [
            RAGMetrics(case_id="a", overall=0.9),
            RAGMetrics(case_id="b", overall=0.7),
        ]
        report = self.evaluator.generate_report(results, cases)
        assert "concept" in report.by_category
        assert "method" in report.by_category


# ============================================================
# Agent Evaluator
# ============================================================

class TestAgentEvaluator:
    """Test agent evaluation."""

    def setup_method(self):
        self.evaluator = AgentEvaluator()

    def test_perfect_case(self):
        case = AgentEvalCase(
            id="test",
            question="查询植物数量",
            expected_tools=["query_database"],
            expected_answer_keywords=["植物", "数量"],
        )
        result = AgentEvalResult(
            case_id="test",
            tools_used=["query_database"],
            answer="数据库中共有1234种植物数量记录",
            total_steps=2,
        )
        evaluated = self.evaluator.evaluate(case, result)
        assert evaluated.tool_selection_correct is True
        assert evaluated.task_completed is True
        assert evaluated.keyword_coverage == 1.0
        assert evaluated.score == pytest.approx(1.0)

    def test_wrong_tools(self):
        case = AgentEvalCase(
            id="test",
            question="搜索知识库",
            expected_tools=["search_knowledge_base"],
        )
        result = AgentEvalResult(
            case_id="test",
            tools_used=["query_database"],
            answer="result",
            total_steps=2,
        )
        evaluated = self.evaluator.evaluate(case, result)
        assert evaluated.tool_selection_correct is False
        assert evaluated.task_completed is False

    def test_error_case(self):
        case = AgentEvalCase(
            id="test",
            question="查询",
            expected_tools=["query_database"],
        )
        result = AgentEvalResult(
            case_id="test",
            tools_used=["query_database"],
            answer="",
            total_steps=1,
            error="Connection failed",
        )
        evaluated = self.evaluator.evaluate(case, result)
        assert evaluated.task_completed is False

    def test_generate_report(self):
        results = [
            AgentEvalResult(case_id="a", tool_selection_correct=True,
                            task_completed=True, keyword_coverage=1.0,
                            within_step_limit=True, score=1.0),
            AgentEvalResult(case_id="b", tool_selection_correct=False,
                            task_completed=False, keyword_coverage=0.0,
                            within_step_limit=True, score=0.1),
        ]
        report = self.evaluator.generate_report(results)
        assert report.total_cases == 2
        assert report.task_completion_rate == 0.5
        assert report.tool_selection_accuracy == 0.5


# ============================================================
# Eval Runner
# ============================================================

class TestEvalRunner:
    """Test unified eval runner."""

    def test_run_text2sql_eval(self):
        runner = EvalRunner()
        result = runner.run_text2sql_eval()
        assert "total_cases" in result
        assert "accuracy" in result
        assert result["total_cases"] > 0

    def test_run_rag_eval(self):
        runner = EvalRunner()
        result = runner.run_rag_eval()
        assert "total_cases" in result
        assert "avg_overall" in result
        assert result["total_cases"] > 0
        assert result["avg_overall"] > 0

    def test_run_agent_eval(self):
        runner = EvalRunner()
        result = runner.run_agent_eval()
        assert "total_cases" in result
        assert "task_completion_rate" in result
        assert result["total_cases"] > 0

    def test_run_all(self):
        runner = EvalRunner()
        report = runner.run_all()
        assert report.text2sql is not None
        assert report.rag is not None
        assert report.agent is not None
        assert report.timestamp != ""
        assert report.duration_seconds >= 0
        assert "text2sql_accuracy" in report.summary

    def test_save_report(self, tmp_path):
        runner = EvalRunner(output_dir=str(tmp_path))
        report = runner.run_all()
        path = runner.save_report(report, "test_report.json")
        assert Path(path).exists()

        with open(path, "r", encoding="utf-8") as f:
            data = json.load(f)
        assert "text2sql" in data
        assert "rag" in data
        assert "agent" in data
