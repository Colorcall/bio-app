"""
Phase 1 Tests: Agent Skill Framework Foundation

Tests base models, registry, router, and orchestrator without real LLM calls.
"""

import asyncio
import pytest
from typing import List

from app.agent.skills.base import (
    BaseAnalysisSkill,
    IntentType,
    SkillCategory,
    SkillContext,
    SkillResult,
)
from app.agent.skills.registry import SkillRegistry
from app.agent.skills.router import SkillRouter
from app.agent.skills.orchestrator import AgentSkillOrchestrator


# ------------------------------------------------------------------
# Dummy skills for testing
# ------------------------------------------------------------------

class DummyTrendSkill(BaseAnalysisSkill):
    @property
    def name(self) -> str:
        return "dummy_trend"

    @property
    def description(self) -> str:
        return "Dummy trend skill for testing"

    @property
    def category(self) -> SkillCategory:
        return SkillCategory.ANALYSIS

    @property
    def supported_intents(self) -> List[IntentType]:
        return [IntentType.TREND]

    @property
    def priority(self) -> int:
        return 10

    async def _execute(self, context: SkillContext) -> SkillResult:
        return SkillResult(
            summary=f"Trend analysis of {context.row_count} rows",
            insights=["Upward trend detected"],
            confidence=0.85,
        )


class DummySummarySkill(BaseAnalysisSkill):
    @property
    def name(self) -> str:
        return "dummy_summary"

    @property
    def description(self) -> str:
        return "Dummy summary skill for testing"

    @property
    def category(self) -> SkillCategory:
        return SkillCategory.ANALYSIS

    @property
    def supported_intents(self) -> List[IntentType]:
        return [IntentType.UNKNOWN, IntentType.TREND, IntentType.COMPARISON]

    @property
    def priority(self) -> int:
        return 0  # lower priority than trend

    async def _execute(self, context: SkillContext) -> SkillResult:
        return SkillResult(
            summary=f"Summary of {context.row_count} rows",
            insights=["General summary insight"],
            followups=["What are the top 5?"],
            confidence=0.6,
        )


class DummyFailSkill(BaseAnalysisSkill):
    @property
    def name(self) -> str:
        return "dummy_fail"

    @property
    def description(self) -> str:
        return "Always fails"

    @property
    def category(self) -> SkillCategory:
        return SkillCategory.DIAGNOSTIC

    @property
    def supported_intents(self) -> List[IntentType]:
        return [IntentType.UNKNOWN]

    async def _execute(self, context: SkillContext) -> SkillResult:
        raise RuntimeError("Intentional test failure")


# ------------------------------------------------------------------
# Fixtures
# ------------------------------------------------------------------

def _make_registry() -> SkillRegistry:
    reg = SkillRegistry()
    reg.register(DummyTrendSkill())
    reg.register(DummySummarySkill())
    reg.register(DummyFailSkill())
    return reg


def _make_context(intent: IntentType = IntentType.TREND) -> SkillContext:
    return SkillContext(
        tenant_id=1,
        user_id=42,
        question="Show trend of species count",
        columns=["year", "count"],
        rows=[{"year": 2023, "count": 100}, {"year": 2024, "count": 120}],
        row_count=2,
        intent=intent,
        datasource_id="ds-001",
    )


# ------------------------------------------------------------------
# Tests: SkillContext & SkillResult
# ------------------------------------------------------------------

def test_skill_context_defaults():
    ctx = SkillContext()
    assert ctx.tenant_id == 1
    assert ctx.intent == IntentType.UNKNOWN
    assert ctx.columns == []
    assert ctx.rows == []


def test_skill_result_defaults():
    r = SkillResult()
    assert r.skill_name == ""
    assert r.success is True
    assert r.insights == []
    assert r.confidence == 0.0


# ------------------------------------------------------------------
# Tests: BaseAnalysisSkill
# ------------------------------------------------------------------

def test_can_handle_matching_intent():
    skill = DummyTrendSkill()
    ctx = _make_context(IntentType.TREND)
    assert skill.can_handle(ctx) is True


def test_can_handle_non_matching_intent():
    skill = DummyTrendSkill()
    ctx = _make_context(IntentType.DISTRIBUTION)
    assert skill.can_handle(ctx) is False


def test_execute_success():
    skill = DummyTrendSkill()
    ctx = _make_context()
    result = asyncio.get_event_loop().run_until_complete(skill.execute(ctx))
    assert result.success is True
    assert result.skill_name == "dummy_trend"
    assert result.execution_time_ms > 0
    assert "Trend analysis" in result.summary


def test_execute_failure_caught():
    skill = DummyFailSkill()
    ctx = _make_context(IntentType.UNKNOWN)
    result = asyncio.get_event_loop().run_until_complete(skill.execute(ctx))
    assert result.success is False
    assert "Intentional test failure" in result.error
    assert result.skill_name == "dummy_fail"


# ------------------------------------------------------------------
# Tests: SkillRegistry
# ------------------------------------------------------------------

def test_registry_register_and_get():
    reg = _make_registry()
    assert len(reg) == 3
    assert "dummy_trend" in reg
    assert reg.get("dummy_trend") is not None
    assert reg.get("nonexistent") is None


def test_registry_list_skills():
    reg = _make_registry()
    all_skills = reg.list_skills()
    assert len(all_skills) == 3

    analysis_only = reg.list_skills(category=SkillCategory.ANALYSIS)
    assert len(analysis_only) == 2


def test_registry_find_by_intent():
    reg = _make_registry()
    trend_skills = reg.find_by_intent(IntentType.TREND)
    names = [s.name for s in trend_skills]
    assert "dummy_trend" in names
    assert "dummy_summary" in names
    # dummy_trend should be first (higher priority)
    assert names[0] == "dummy_trend"


def test_registry_unregister():
    reg = _make_registry()
    assert reg.unregister("dummy_fail") is True
    assert len(reg) == 2
    assert reg.unregister("dummy_fail") is False


# ------------------------------------------------------------------
# Tests: SkillRouter
# ------------------------------------------------------------------

def test_router_auto_selects_by_intent():
    reg = _make_registry()
    router = SkillRouter(registry=reg)
    ctx = _make_context(IntentType.TREND)
    selected = router.select(ctx, mode="auto")
    assert len(selected) >= 1
    assert selected[0].name == "dummy_trend"  # highest priority


def test_router_auto_fallback_to_unknown():
    reg = _make_registry()
    router = SkillRouter(registry=reg)
    ctx = _make_context(IntentType.KPI)  # no skill supports KPI
    selected = router.select(ctx, mode="auto")
    # Should fall back to UNKNOWN-capable skills
    names = [s.name for s in selected]
    assert "dummy_summary" in names or "dummy_fail" in names


def test_router_manual_selection():
    reg = _make_registry()
    router = SkillRouter(registry=reg)
    ctx = _make_context(IntentType.TREND)
    selected = router.select(ctx, requested_skill="dummy_summary", mode="manual")
    assert len(selected) == 1
    assert selected[0].name == "dummy_summary"


def test_router_manual_missing_falls_back():
    reg = _make_registry()
    router = SkillRouter(registry=reg)
    ctx = _make_context(IntentType.TREND)
    selected = router.select(ctx, requested_skill="nonexistent", mode="manual")
    # Should fall back to auto
    assert len(selected) >= 1


def test_router_hybrid_selection():
    reg = _make_registry()
    router = SkillRouter(registry=reg)
    ctx = _make_context(IntentType.TREND)
    selected = router.select(ctx, requested_skill="dummy_summary", mode="hybrid")
    names = [s.name for s in selected]
    assert names[0] == "dummy_summary"  # requested first
    assert "dummy_trend" in names  # auto-added


# ------------------------------------------------------------------
# Tests: AgentSkillOrchestrator
# ------------------------------------------------------------------

def test_orchestrator_run_auto():
    reg = _make_registry()
    router = SkillRouter(registry=reg)
    orch = AgentSkillOrchestrator(router=router)
    ctx = _make_context(IntentType.TREND)
    result = asyncio.get_event_loop().run_until_complete(orch.run(ctx))
    assert result.success is True
    assert result.execution_time_ms > 0
    assert "dummy_trend" in result.skill_name


def test_orchestrator_run_manual():
    reg = _make_registry()
    router = SkillRouter(registry=reg)
    orch = AgentSkillOrchestrator(router=router)
    ctx = _make_context(IntentType.TREND)
    result = asyncio.get_event_loop().run_until_complete(
        orch.run(ctx, requested_skill="dummy_summary", mode="manual")
    )
    assert result.success is True
    assert "dummy_summary" in result.skill_name


def test_orchestrator_merge_hybrid():
    reg = _make_registry()
    router = SkillRouter(registry=reg)
    orch = AgentSkillOrchestrator(router=router)
    ctx = _make_context(IntentType.TREND)
    result = asyncio.get_event_loop().run_until_complete(
        orch.run(ctx, requested_skill="dummy_summary", mode="hybrid")
    )
    assert result.success is True
    # Should have insights from both skills
    assert len(result.insights) >= 2
    assert result.confidence > 0


def test_orchestrator_no_skills_returns_error():
    reg = SkillRegistry()  # empty
    router = SkillRouter(registry=reg)
    orch = AgentSkillOrchestrator(router=router)
    ctx = _make_context(IntentType.TREND)
    result = asyncio.get_event_loop().run_until_complete(orch.run(ctx))
    assert result.success is False
    assert "No matching skill" in result.error


def test_orchestrator_handles_failing_skill():
    reg = SkillRegistry()
    reg.register(DummyFailSkill())
    router = SkillRouter(registry=reg)
    orch = AgentSkillOrchestrator(router=router)
    ctx = _make_context(IntentType.UNKNOWN)
    result = asyncio.get_event_loop().run_until_complete(orch.run(ctx))
    assert result.success is False
    assert "Intentional test failure" in result.error


if __name__ == "__main__":
    pytest.main([__file__, "-v"])
