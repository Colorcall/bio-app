"""
Phase 1 Tests: Agent Skill Framework Foundation
Run with: python tests/run_phase1_tests.py
"""

import sys
import os
import asyncio

# Ensure app is importable
sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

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
from typing import List


# ---- Dummy skills ----

class DummyTrendSkill(BaseAnalysisSkill):
    @property
    def name(self):
        return "dummy_trend"

    @property
    def description(self):
        return "test trend"

    @property
    def category(self):
        return SkillCategory.ANALYSIS

    @property
    def supported_intents(self):
        return [IntentType.TREND]

    @property
    def priority(self):
        return 10

    async def _execute(self, ctx):
        return SkillResult(
            summary="Trend: %d rows" % ctx.row_count,
            insights=["Upward trend"],
            confidence=0.85,
        )


class DummySummarySkill(BaseAnalysisSkill):
    @property
    def name(self):
        return "dummy_summary"

    @property
    def description(self):
        return "test summary"

    @property
    def category(self):
        return SkillCategory.ANALYSIS

    @property
    def supported_intents(self):
        return [IntentType.UNKNOWN, IntentType.TREND]

    @property
    def priority(self):
        return 0

    async def _execute(self, ctx):
        return SkillResult(
            summary="Summary: %d rows" % ctx.row_count,
            insights=["General insight"],
            followups=["Follow-up Q?"],
            confidence=0.6,
        )


class DummyFailSkill(BaseAnalysisSkill):
    @property
    def name(self):
        return "dummy_fail"

    @property
    def description(self):
        return "always fails"

    @property
    def category(self):
        return SkillCategory.DIAGNOSTIC

    @property
    def supported_intents(self):
        return [IntentType.UNKNOWN]

    async def _execute(self, ctx):
        raise RuntimeError("Intentional failure")


# ---- Test runner ----

_passed = 0
_failed = 0


def check(name, condition):
    global _passed, _failed
    if condition:
        _passed += 1
        print("  PASS: %s" % name)
    else:
        _failed += 1
        print("  FAIL: %s" % name)


def make_ctx(intent=IntentType.TREND):
    return SkillContext(
        tenant_id=1,
        user_id=42,
        question="Show trend",
        columns=["year", "count"],
        rows=[{"year": 2023, "count": 100}, {"year": 2024, "count": 120}],
        row_count=2,
        intent=intent,
        datasource_id="ds-001",
    )


def run():
    loop = asyncio.new_event_loop()

    print("=== SkillContext & SkillResult ===")
    ctx = SkillContext()
    check("context defaults", ctx.tenant_id == 1 and ctx.intent == IntentType.UNKNOWN)
    r = SkillResult()
    check("result defaults", r.success and r.insights == [] and r.confidence == 0.0)

    print("=== BaseAnalysisSkill ===")
    trend = DummyTrendSkill()
    ctx_t = make_ctx(IntentType.TREND)
    check("can_handle matching", trend.can_handle(ctx_t))
    check("can_handle non-matching", not trend.can_handle(make_ctx(IntentType.DISTRIBUTION)))
    res = loop.run_until_complete(trend.execute(ctx_t))
    check("execute success", res.success and res.skill_name == "dummy_trend" and res.execution_time_ms > 0)
    fail_skill = DummyFailSkill()
    res_f = loop.run_until_complete(fail_skill.execute(make_ctx(IntentType.UNKNOWN)))
    check("execute failure caught", not res_f.success and "Intentional" in (res_f.error or ""))

    print("=== SkillRegistry ===")
    reg = SkillRegistry()
    reg.register(DummyTrendSkill())
    reg.register(DummySummarySkill())
    reg.register(DummyFailSkill())
    check("registry size", len(reg) == 3)
    check("registry get", reg.get("dummy_trend") is not None and reg.get("xxx") is None)
    check("list analysis only", len(reg.list_skills(category=SkillCategory.ANALYSIS)) == 2)
    by_intent = reg.find_by_intent(IntentType.TREND)
    check("find_by_intent priority order", [s.name for s in by_intent][0] == "dummy_trend")
    check("unregister", reg.unregister("dummy_fail") and len(reg) == 2)

    print("=== SkillRouter ===")
    reg2 = SkillRegistry()
    reg2.register(DummyTrendSkill())
    reg2.register(DummySummarySkill())
    reg2.register(DummyFailSkill())
    router = SkillRouter(registry=reg2)
    ctx_tr = make_ctx(IntentType.TREND)
    sel = router.select(ctx_tr, mode="auto")
    check("auto selects trend first", sel[0].name == "dummy_trend")
    sel_m = router.select(ctx_tr, requested_skill="dummy_summary", mode="manual")
    check("manual selects requested", sel_m[0].name == "dummy_summary")
    sel_fb = router.select(ctx_tr, requested_skill="nonexistent", mode="manual")
    check("manual fallback to auto", len(sel_fb) >= 1)
    sel_h = router.select(ctx_tr, requested_skill="dummy_summary", mode="hybrid")
    check("hybrid requested first", sel_h[0].name == "dummy_summary")
    check("hybrid includes auto", any(s.name == "dummy_trend" for s in sel_h))
    ctx_kpi = make_ctx(IntentType.KPI)
    sel_kpi = router.select(ctx_kpi, mode="auto")
    check("auto fallback to UNKNOWN skills", len(sel_kpi) >= 1)

    print("=== AgentSkillOrchestrator ===")
    orch = AgentSkillOrchestrator(router=router)
    ctx_o = make_ctx(IntentType.TREND)
    res_o = loop.run_until_complete(orch.run(ctx_o))
    check("orch auto success", res_o.success and "dummy_trend" in res_o.skill_name)
    res_man = loop.run_until_complete(orch.run(ctx_o, requested_skill="dummy_summary", mode="manual"))
    check("orch manual", res_man.success and "dummy_summary" in res_man.skill_name)
    res_hyb = loop.run_until_complete(orch.run(ctx_o, requested_skill="dummy_summary", mode="hybrid"))
    check("orch hybrid merge insights", res_hyb.success and len(res_hyb.insights) >= 2)
    check("orch hybrid confidence > 0", res_hyb.confidence > 0)
    # Empty registry
    orch_e = AgentSkillOrchestrator(router=SkillRouter(registry=SkillRegistry()))
    res_e = loop.run_until_complete(orch_e.run(ctx_o))
    check("orch empty registry error", not res_e.success)
    # Fail-only registry
    reg_f = SkillRegistry()
    reg_f.register(DummyFailSkill())
    orch_f = AgentSkillOrchestrator(router=SkillRouter(registry=reg_f))
    res_ff = loop.run_until_complete(orch_f.run(make_ctx(IntentType.UNKNOWN)))
    check("orch fail-only skill", not res_ff.success)

    loop.close()

    print("\n=== Results: %d passed, %d failed ===" % (_passed, _failed))
    return _failed == 0


if __name__ == "__main__":
    ok = run()
    sys.exit(0 if ok else 1)
