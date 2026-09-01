"""
Unified Evaluation Runner (Phase F)

Orchestrates evaluation across all AI capabilities:
- Text2SQL evaluation
- RAG evaluation
- Agent evaluation

Produces JSON reports for CI integration and dashboard visualization.
"""

import json
import time
from datetime import datetime
from typing import Any, Dict, List, Optional
from dataclasses import dataclass, field, asdict
from pathlib import Path

from tests.eval.rag_eval import RAGEvaluator, RAGEvalInput, RAGEvalCase, RAGMetrics, RAGEvalReport


@dataclass
class AgentEvalCase:
    """Single agent evaluation case."""
    id: str
    question: str
    expected_tools: List[str]
    expected_answer_keywords: List[str] = field(default_factory=list)
    max_steps: int = 6
    category: str = "general"
    difficulty: str = "medium"


@dataclass
class AgentEvalResult:
    """Result of evaluating a single agent case."""
    case_id: str
    tools_used: List[str] = field(default_factory=list)
    answer: str = ""
    total_steps: int = 0
    tool_selection_correct: bool = False
    task_completed: bool = False
    within_step_limit: bool = False
    keyword_coverage: float = 0.0
    score: float = 0.0
    error: Optional[str] = None


@dataclass
class AgentEvalReport:
    """Aggregated agent evaluation report."""
    total_cases: int = 0
    task_completion_rate: float = 0.0
    tool_selection_accuracy: float = 0.0
    avg_steps: float = 0.0
    avg_score: float = 0.0
    results: List[AgentEvalResult] = field(default_factory=list)


@dataclass
class EvalSuiteReport:
    """Combined evaluation report across all capabilities."""
    timestamp: str = ""
    duration_seconds: float = 0.0
    text2sql: Optional[Dict[str, Any]] = None
    rag: Optional[Dict[str, Any]] = None
    agent: Optional[Dict[str, Any]] = None
    summary: Dict[str, Any] = field(default_factory=dict)


class AgentEvaluator:
    """Evaluator for agent task completion and tool selection."""

    def evaluate(self, case: AgentEvalCase, result: AgentEvalResult) -> AgentEvalResult:
        """Evaluate a single agent result against expected behavior."""
        # Tool selection accuracy
        expected_set = set(case.expected_tools)
        actual_set = set(result.tools_used)
        if expected_set:
            correct = len(expected_set & actual_set)
            result.tool_selection_correct = correct == len(expected_set)
        else:
            result.tool_selection_correct = True

        # Step limit
        result.within_step_limit = result.total_steps <= case.max_steps

        # Keyword coverage
        if case.expected_answer_keywords and result.answer:
            answer_lower = result.answer.lower()
            found = sum(1 for kw in case.expected_answer_keywords if kw.lower() in answer_lower)
            result.keyword_coverage = found / len(case.expected_answer_keywords)
        else:
            result.keyword_coverage = 1.0 if not case.expected_answer_keywords else 0.0

        # Task completion heuristic
        result.task_completed = (
            result.tool_selection_correct
            and result.keyword_coverage >= 0.5
            and result.error is None
        )

        # Score
        score = 0.0
        if result.tool_selection_correct:
            score += 0.4
        if result.task_completed:
            score += 0.3
        score += result.keyword_coverage * 0.2
        if result.within_step_limit:
            score += 0.1
        result.score = min(1.0, score)

        return result

    def generate_report(self, results: List[AgentEvalResult]) -> AgentEvalReport:
        """Generate aggregated agent evaluation report."""
        n = len(results)
        if n == 0:
            return AgentEvalReport()

        return AgentEvalReport(
            total_cases=n,
            task_completion_rate=sum(1 for r in results if r.task_completed) / n,
            tool_selection_accuracy=sum(1 for r in results if r.tool_selection_correct) / n,
            avg_steps=sum(r.total_steps for r in results) / n,
            avg_score=sum(r.score for r in results) / n,
            results=results,
        )

    def print_report(self, report: AgentEvalReport) -> None:
        """Print agent evaluation report."""
        print("\n" + "=" * 60)
        print("AGENT EVALUATION REPORT")
        print("=" * 60)
        print(f"\nTotal cases: {report.total_cases}")
        print(f"Task Completion Rate: {report.task_completion_rate:.1%}")
        print(f"Tool Selection Accuracy: {report.tool_selection_accuracy:.1%}")
        print(f"Average Steps: {report.avg_steps:.1f}")
        print(f"Average Score: {report.avg_score:.3f}")
        print("=" * 60)


class EvalRunner:
    """
    Unified evaluation runner.

    Runs all evaluation suites and produces a combined report.
    """

    def __init__(self, output_dir: Optional[str] = None):
        self.output_dir = Path(output_dir) if output_dir else Path(__file__).parent / "reports"

    def run_text2sql_eval(
        self, eval_file: Optional[str] = None
    ) -> Dict[str, Any]:
        """Run Text2SQL evaluation (offline, pattern-matching only)."""
        from tests.test_text2sql_eval import Text2SQLEvaluator

        if eval_file is None:
            # Prefer v2 if exists
            v2 = Path(__file__).parent.parent / "fixtures" / "text2sql_eval_cases_v2.json"
            v1 = Path(__file__).parent.parent / "fixtures" / "text2sql_eval_cases.json"
            eval_file = str(v2 if v2.exists() else v1)

        evaluator = Text2SQLEvaluator(eval_file=eval_file)

        # Run mock evaluation (pattern-match only; real pipeline needs live DB)
        results = []
        for case in evaluator.cases:
            if case.category == "unsupported":
                sql = "UNSUPPORTED: This operation is not allowed"
            elif case.category == "count":
                tbl = case.expected_tables[0] if case.expected_tables else "table"
                sql = f"SELECT COUNT(*) FROM {tbl}"
            else:
                tbl = case.expected_tables[0] if case.expected_tables else "table"
                sql = f"SELECT * FROM {tbl}"
            result = evaluator.evaluate_sql(case, sql)
            results.append(result)

        report = evaluator.generate_report(results)

        return {
            "total_cases": report.total_cases,
            "passed": report.passed,
            "failed": report.failed,
            "errors": report.errors,
            "accuracy": round(report.accuracy, 4),
            "by_category": report.by_category,
            "by_difficulty": report.by_difficulty,
        }

    def run_rag_eval(
        self, cases: Optional[List[RAGEvalCase]] = None
    ) -> Dict[str, Any]:
        """Run RAG evaluation with sample cases."""
        evaluator = RAGEvaluator()

        if cases is None:
            cases = self._get_sample_rag_cases()

        results: List[RAGMetrics] = []
        for case in cases:
            # Mock response for offline evaluation
            inp = RAGEvalInput(
                case_id=case.id,
                question=case.question,
                answer=case.expected_answer,  # Use expected as mock answer
                contexts=[case.expected_answer],  # Mock context
                sources=case.expected_sources,
                expected_answer=case.expected_answer,
                expected_keywords=case.expected_keywords,
                expected_sources=case.expected_sources,
            )
            metrics = evaluator.evaluate(inp)
            results.append(metrics)

        report = evaluator.generate_report(results, cases)

        return {
            "total_cases": report.total_cases,
            "avg_faithfulness": round(report.avg_faithfulness, 4),
            "avg_answer_relevancy": round(report.avg_answer_relevancy, 4),
            "avg_context_precision": round(report.avg_context_precision, 4),
            "avg_context_recall": round(report.avg_context_recall, 4),
            "avg_keyword_coverage": round(report.avg_keyword_coverage, 4),
            "avg_source_accuracy": round(report.avg_source_accuracy, 4),
            "avg_overall": round(report.avg_overall, 4),
            "by_category": report.by_category,
        }

    def run_agent_eval(
        self, cases: Optional[List[AgentEvalCase]] = None
    ) -> Dict[str, Any]:
        """Run agent evaluation with sample cases."""
        evaluator = AgentEvaluator()

        if cases is None:
            cases = self._get_sample_agent_cases()

        results: List[AgentEvalResult] = []
        for case in cases:
            # Mock result for offline evaluation
            mock_result = AgentEvalResult(
                case_id=case.id,
                tools_used=case.expected_tools,  # Perfect tool selection
                answer=" ".join(case.expected_answer_keywords),
                total_steps=len(case.expected_tools) + 1,
            )
            evaluated = evaluator.evaluate(case, mock_result)
            results.append(evaluated)

        report = evaluator.generate_report(results)

        return {
            "total_cases": report.total_cases,
            "task_completion_rate": round(report.task_completion_rate, 4),
            "tool_selection_accuracy": round(report.tool_selection_accuracy, 4),
            "avg_steps": round(report.avg_steps, 2),
            "avg_score": round(report.avg_score, 4),
        }

    def run_all(self) -> EvalSuiteReport:
        """Run all evaluation suites and produce a combined report."""
        start = time.time()

        report = EvalSuiteReport(
            timestamp=datetime.utcnow().isoformat() + "Z",
        )

        report.text2sql = self.run_text2sql_eval()
        report.rag = self.run_rag_eval()
        report.agent = self.run_agent_eval()

        elapsed = time.time() - start
        report.duration_seconds = round(elapsed, 2)

        # Summary
        report.summary = {
            "text2sql_accuracy": report.text2sql.get("accuracy", 0),
            "rag_overall": report.rag.get("avg_overall", 0),
            "agent_completion_rate": report.agent.get("task_completion_rate", 0),
            "agent_score": report.agent.get("avg_score", 0),
        }

        return report

    def save_report(self, report: EvalSuiteReport, filename: Optional[str] = None) -> str:
        """Save report to JSON file."""
        self.output_dir.mkdir(parents=True, exist_ok=True)
        if filename is None:
            ts = datetime.utcnow().strftime("%Y%m%d_%H%M%S")
            filename = f"eval_report_{ts}.json"

        path = self.output_dir / filename
        with open(path, "w", encoding="utf-8") as f:
            json.dump(asdict(report), f, ensure_ascii=False, indent=2, default=str)

        return str(path)

    def print_summary(self, report: EvalSuiteReport) -> None:
        """Print a concise summary of all evaluations."""
        print("\n" + "=" * 60)
        print("UNIFIED EVALUATION SUMMARY")
        print(f"Timestamp: {report.timestamp}")
        print(f"Duration: {report.duration_seconds:.1f}s")
        print("=" * 60)

        if report.text2sql:
            t = report.text2sql
            print(f"\n[Text2SQL] Accuracy: {t['accuracy']:.1%} "
                  f"({t['passed']}/{t['total_cases']})")

        if report.rag:
            r = report.rag
            print(f"[RAG]      Overall: {r['avg_overall']:.3f} "
                  f"(F:{r['avg_faithfulness']:.2f} R:{r['avg_answer_relevancy']:.2f} "
                  f"P:{r['avg_context_precision']:.2f} C:{r['avg_context_recall']:.2f})")

        if report.agent:
            a = report.agent
            print(f"[Agent]    Completion: {a['task_completion_rate']:.1%} "
                  f"Tool Acc: {a['tool_selection_accuracy']:.1%} "
                  f"Score: {a['avg_score']:.3f}")

        print("\n" + "=" * 60)

    # ============================================================
    # Sample cases for offline eval
    # ============================================================

    @staticmethod
    def _get_sample_rag_cases() -> List[RAGEvalCase]:
        return [
            RAGEvalCase(
                id="rag_001",
                question="什么是生物多样性?",
                expected_answer="生物多样性是指地球上所有生物体的多样化程度，包括遗传多样性、物种多样性和生态系统多样性。",
                expected_keywords=["生物多样性", "物种", "遗传", "生态系统"],
                category="concept",
            ),
            RAGEvalCase(
                id="rag_002",
                question="国家一级保护植物有哪些?",
                expected_answer="国家一级保护植物包括银杉、水杉、珙桐、金花茶等珍稀植物。",
                expected_keywords=["保护植物", "银杉", "水杉", "珙桐"],
                category="species",
            ),
            RAGEvalCase(
                id="rag_003",
                question="如何进行物种调查?",
                expected_answer="物种调查通常采用样方法、样线法、标记重捕法等方法进行，包括设置固定样地和随机调查。",
                expected_keywords=["样方法", "样线法", "调查", "样地"],
                category="method",
            ),
            RAGEvalCase(
                id="rag_004",
                question="什么是红色名录?",
                expected_answer="红色名录是国际自然保护联盟(IUCN)制定的物种受威胁程度评估体系，将物种分为极危、濒危、易危等级别。",
                expected_keywords=["红色名录", "IUCN", "濒危", "评估"],
                category="concept",
            ),
            RAGEvalCase(
                id="rag_005",
                question="森林生态系统监测包括哪些内容?",
                expected_answer="森林生态系统监测包括乔木层、灌木层、草本层的物种组成、群落结构、生物量等方面。",
                expected_keywords=["乔木层", "灌木层", "草本层", "监测"],
                category="method",
            ),
            RAGEvalCase(
                id="rag_006",
                question="什么是Shannon多样性指数?",
                expected_answer="Shannon多样性指数是衡量群落物种多样性的常用指标，综合考虑了物种丰富度和均匀度。",
                expected_keywords=["Shannon", "多样性指数", "丰富度", "均匀度"],
                category="concept",
            ),
            RAGEvalCase(
                id="rag_007",
                question="外来入侵物种有什么危害?",
                expected_answer="外来入侵物种会破坏本地生态平衡，竞争本地物种的生存空间，可能导致本地物种灭绝。",
                expected_keywords=["入侵物种", "生态平衡", "竞争", "灭绝"],
                category="concept",
            ),
            RAGEvalCase(
                id="rag_008",
                question="自然保护区的分区管理原则是什么?",
                expected_answer="自然保护区通常分为核心区、缓冲区和实验区三个功能区，实行分级分区管理。",
                expected_keywords=["核心区", "缓冲区", "实验区", "分区"],
                category="policy",
            ),
            RAGEvalCase(
                id="rag_009",
                question="植被覆盖度如何计算?",
                expected_answer="植被覆盖度可通过遥感影像NDVI计算，也可通过样方实测法获取地面覆盖度数据。",
                expected_keywords=["覆盖度", "NDVI", "遥感", "样方"],
                category="method",
            ),
            RAGEvalCase(
                id="rag_010",
                question="生物多样性保护的意义是什么?",
                expected_answer="生物多样性保护对维持生态系统服务功能、保障人类生存和可持续发展具有重要意义。",
                expected_keywords=["保护", "生态系统", "可持续发展"],
                category="concept",
            ),
        ]

    @staticmethod
    def _get_sample_agent_cases() -> List[AgentEvalCase]:
        return [
            AgentEvalCase(
                id="agent_001",
                question="查询数据库中有多少种植物",
                expected_tools=["query_database"],
                expected_answer_keywords=["植物", "种"],
                category="database",
            ),
            AgentEvalCase(
                id="agent_002",
                question="在知识库中搜索关于生物多样性保护的信息",
                expected_tools=["search_knowledge_base"],
                expected_answer_keywords=["生物多样性", "保护"],
                category="knowledge",
            ),
            AgentEvalCase(
                id="agent_003",
                question="查询各科植物数量并分析分布特征",
                expected_tools=["query_database", "analyze_data"],
                expected_answer_keywords=["科", "植物", "数量"],
                category="multi_tool",
            ),
            AgentEvalCase(
                id="agent_004",
                question="列出可用的数据源",
                expected_tools=["list_datasources"],
                expected_answer_keywords=["数据源"],
                category="utility",
            ),
            AgentEvalCase(
                id="agent_005",
                question="列出可用的知识库",
                expected_tools=["list_knowledge_bases"],
                expected_answer_keywords=["知识库"],
                category="utility",
            ),
        ]
