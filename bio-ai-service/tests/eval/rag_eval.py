"""
RAG Evaluation Framework (Phase F)

Implements RAGAS-inspired metrics for evaluating RAG quality:
- Faithfulness: Is the answer grounded in the retrieved context?
- Answer Relevancy: Does the answer address the question?
- Context Precision: Are the top-ranked contexts relevant?
- Context Recall: Are all needed contexts retrieved?

All metrics are computed locally without external API calls for unit testing.
For LLM-based evaluation, use the EvalRunner.
"""

import re
import math
from typing import Any, Dict, List, Optional
from dataclasses import dataclass, field


@dataclass
class RAGEvalCase:
    """Single RAG evaluation case."""
    id: str
    question: str
    expected_answer: str
    expected_keywords: List[str] = field(default_factory=list)
    expected_sources: List[str] = field(default_factory=list)
    category: str = "general"
    difficulty: str = "medium"
    notes: str = ""


@dataclass
class RAGEvalInput:
    """Input for evaluating a single RAG response."""
    case_id: str
    question: str
    answer: str
    contexts: List[str] = field(default_factory=list)
    sources: List[str] = field(default_factory=list)
    expected_answer: str = ""
    expected_keywords: List[str] = field(default_factory=list)
    expected_sources: List[str] = field(default_factory=list)


@dataclass
class RAGMetrics:
    """Computed metrics for a single RAG evaluation."""
    case_id: str
    faithfulness: float = 0.0       # 0-1, answer grounded in context
    answer_relevancy: float = 0.0   # 0-1, answer addresses the question
    context_precision: float = 0.0  # 0-1, top contexts are relevant
    context_recall: float = 0.0     # 0-1, needed info is in contexts
    keyword_coverage: float = 0.0   # 0-1, expected keywords in answer
    source_accuracy: float = 0.0    # 0-1, expected sources retrieved
    overall: float = 0.0            # Weighted average


@dataclass
class RAGEvalReport:
    """Aggregated RAG evaluation report."""
    total_cases: int = 0
    avg_faithfulness: float = 0.0
    avg_answer_relevancy: float = 0.0
    avg_context_precision: float = 0.0
    avg_context_recall: float = 0.0
    avg_keyword_coverage: float = 0.0
    avg_source_accuracy: float = 0.0
    avg_overall: float = 0.0
    results: List[RAGMetrics] = field(default_factory=list)
    by_category: Dict[str, Dict[str, float]] = field(default_factory=dict)


class RAGEvaluator:
    """
    Evaluator for RAG pipeline quality.

    Computes metrics using heuristic methods (no LLM needed for basic eval).
    """

    def __init__(self, weights: Optional[Dict[str, float]] = None):
        self.weights = weights or {
            "faithfulness": 0.25,
            "answer_relevancy": 0.25,
            "context_precision": 0.15,
            "context_recall": 0.15,
            "keyword_coverage": 0.10,
            "source_accuracy": 0.10,
        }

    def evaluate(self, inp: RAGEvalInput) -> RAGMetrics:
        """Evaluate a single RAG response."""
        metrics = RAGMetrics(case_id=inp.case_id)

        metrics.faithfulness = self._compute_faithfulness(inp.answer, inp.contexts)
        metrics.answer_relevancy = self._compute_answer_relevancy(inp.question, inp.answer)
        metrics.context_precision = self._compute_context_precision(
            inp.question, inp.contexts, inp.expected_keywords
        )
        metrics.context_recall = self._compute_context_recall(
            inp.expected_keywords, inp.contexts
        )
        metrics.keyword_coverage = self._compute_keyword_coverage(
            inp.expected_keywords, inp.answer
        )
        metrics.source_accuracy = self._compute_source_accuracy(
            inp.expected_sources, inp.sources
        )

        # Weighted overall
        metrics.overall = sum(
            getattr(metrics, k) * v for k, v in self.weights.items()
        )
        return metrics

    def generate_report(
        self, results: List[RAGMetrics], cases: Optional[List[RAGEvalCase]] = None
    ) -> RAGEvalReport:
        """Generate aggregated report."""
        n = len(results)
        if n == 0:
            return RAGEvalReport()

        report = RAGEvalReport(
            total_cases=n,
            results=results,
            avg_faithfulness=sum(r.faithfulness for r in results) / n,
            avg_answer_relevancy=sum(r.answer_relevancy for r in results) / n,
            avg_context_precision=sum(r.context_precision for r in results) / n,
            avg_context_recall=sum(r.context_recall for r in results) / n,
            avg_keyword_coverage=sum(r.keyword_coverage for r in results) / n,
            avg_source_accuracy=sum(r.source_accuracy for r in results) / n,
            avg_overall=sum(r.overall for r in results) / n,
        )

        # Group by category if cases provided
        if cases:
            case_map = {c.id: c for c in cases}
            cat_scores: Dict[str, List[float]] = {}
            for r in results:
                c = case_map.get(r.case_id)
                cat = c.category if c else "unknown"
                cat_scores.setdefault(cat, []).append(r.overall)
            for cat, scores in cat_scores.items():
                report.by_category[cat] = {
                    "avg_overall": sum(scores) / len(scores),
                    "count": float(len(scores)),
                }

        return report

    def print_report(self, report: RAGEvalReport) -> None:
        """Print RAG evaluation report."""
        print("\n" + "=" * 60)
        print("RAG EVALUATION REPORT")
        print("=" * 60)
        print(f"\nTotal cases: {report.total_cases}")
        print(f"Overall Score: {report.avg_overall:.3f}")
        print(f"  Faithfulness:       {report.avg_faithfulness:.3f}")
        print(f"  Answer Relevancy:   {report.avg_answer_relevancy:.3f}")
        print(f"  Context Precision:  {report.avg_context_precision:.3f}")
        print(f"  Context Recall:     {report.avg_context_recall:.3f}")
        print(f"  Keyword Coverage:   {report.avg_keyword_coverage:.3f}")
        print(f"  Source Accuracy:    {report.avg_source_accuracy:.3f}")

        if report.by_category:
            print("\nBy Category:")
            for cat, stats in sorted(report.by_category.items()):
                print(f"  {cat}: {stats['avg_overall']:.3f} (n={int(stats['count'])})")

        print("\n" + "=" * 60)

    # ============================================================
    # Metric implementations (heuristic, no LLM)
    # ============================================================

    def _compute_faithfulness(self, answer: str, contexts: List[str]) -> float:
        """
        Measure how much the answer is grounded in retrieved contexts.
        
        Heuristic: fraction of answer sentences that have word overlap with contexts.
        """
        if not answer or not contexts:
            return 0.0

        combined_context = " ".join(contexts).lower()
        context_words = set(self._tokenize(combined_context))
        if not context_words:
            return 0.0

        sentences = self._split_sentences(answer)
        if not sentences:
            return 0.0

        grounded = 0
        for sent in sentences:
            sent_words = set(self._tokenize(sent.lower()))
            if not sent_words:
                continue
            overlap = len(sent_words & context_words) / len(sent_words)
            if overlap >= 0.3:  # At least 30% word overlap
                grounded += 1

        return grounded / len(sentences) if sentences else 0.0

    def _compute_answer_relevancy(self, question: str, answer: str) -> float:
        """
        Measure how relevant the answer is to the question.
        
        Heuristic: word overlap between question keywords and answer.
        """
        if not question or not answer:
            return 0.0

        q_words = set(self._tokenize(question.lower()))
        a_words = set(self._tokenize(answer.lower()))

        # Remove stopwords
        stopwords = {"的", "了", "在", "是", "我", "有", "和", "就", "不", "人", "都",
                      "一", "一个", "上", "也", "很", "到", "说", "要", "去", "你",
                      "会", "着", "没有", "看", "好", "自己", "这", "the", "a", "is",
                      "of", "and", "to", "in", "for", "that", "it", "?", "。", "，"}
        q_words -= stopwords
        a_words -= stopwords

        if not q_words:
            return 0.5  # Can't tell

        overlap = len(q_words & a_words)
        return min(1.0, overlap / len(q_words))

    def _compute_context_precision(
        self, question: str, contexts: List[str], keywords: List[str]
    ) -> float:
        """
        Measure whether top-ranked contexts are relevant.
        
        Heuristic: weighted precision at k (higher weight for top contexts).
        """
        if not contexts:
            return 0.0

        q_words = set(self._tokenize(question.lower()))
        kw_words = set(w.lower() for w in keywords)
        target_words = q_words | kw_words

        if not target_words:
            return 0.5

        precision_sum = 0.0
        weight_sum = 0.0
        for i, ctx in enumerate(contexts):
            weight = 1.0 / (i + 1)  # DCG-style weighting
            ctx_words = set(self._tokenize(ctx.lower()))
            overlap = len(target_words & ctx_words)
            relevance = min(1.0, overlap / max(1, len(target_words)))
            precision_sum += relevance * weight
            weight_sum += weight

        return precision_sum / weight_sum if weight_sum > 0 else 0.0

    def _compute_context_recall(
        self, expected_keywords: List[str], contexts: List[str]
    ) -> float:
        """
        Measure whether all expected information is present in contexts.
        
        Heuristic: fraction of expected keywords found in contexts.
        """
        if not expected_keywords:
            return 1.0  # Nothing expected, so recall is perfect

        combined = " ".join(contexts).lower()
        found = sum(1 for kw in expected_keywords if kw.lower() in combined)
        return found / len(expected_keywords)

    def _compute_keyword_coverage(
        self, expected_keywords: List[str], answer: str
    ) -> float:
        """Fraction of expected keywords present in the answer."""
        if not expected_keywords:
            return 1.0

        answer_lower = answer.lower()
        found = sum(1 for kw in expected_keywords if kw.lower() in answer_lower)
        return found / len(expected_keywords)

    def _compute_source_accuracy(
        self, expected_sources: List[str], actual_sources: List[str]
    ) -> float:
        """Fraction of expected sources found in actual sources."""
        if not expected_sources:
            return 1.0
        if not actual_sources:
            return 0.0

        actual_set = {s.lower() for s in actual_sources}
        found = sum(1 for s in expected_sources if s.lower() in actual_set)
        return found / len(expected_sources)

    # ============================================================
    # Helpers
    # ============================================================

    @staticmethod
    def _tokenize(text: str) -> List[str]:
        """Simple tokenizer for Chinese + English mixed text."""
        # Split on whitespace and punctuation, keep Chinese chars as single tokens
        tokens = []
        for char in re.findall(r'[\u4e00-\u9fff]|[a-zA-Z0-9]+', text):
            tokens.append(char)
        return tokens

    @staticmethod
    def _split_sentences(text: str) -> List[str]:
        """Split text into sentences."""
        sents = re.split(r'[。！？\.\!\?\n]+', text)
        return [s.strip() for s in sents if s.strip()]
