"""
Phase 2 Tests: Built-in Analysis Skills
Run with: python tests/run_phase2_tests.py
"""

import sys
import os
import asyncio

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from app.agent.skills.base import IntentType, SkillContext, SkillResult
from app.agent.skills.summary_analysis import SummaryAnalysisSkill
from app.agent.skills.trend_analysis import TrendAnalysisSkill
from app.agent.skills.comparison_analysis import ComparisonAnalysisSkill
from app.agent.skills.distribution_analysis import DistributionAnalysisSkill
from app.agent.skills.ranking_analysis import RankingAnalysisSkill
from app.agent.skills.kpi_analysis import KPIAnalysisSkill
from app.agent.skills.registry import SkillRegistry
from app.agent.skills.builtin import register_builtin_skills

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


loop = asyncio.new_event_loop()


# ============================================================
# Test data fixtures
# ============================================================

def trend_ctx():
    return SkillContext(
        tenant_id=1, user_id=1,
        question="物种数量变化趋势",
        intent=IntentType.TREND,
        columns=["year", "species_count"],
        rows=[
            {"year": "2020", "species_count": 100},
            {"year": "2021", "species_count": 120},
            {"year": "2022", "species_count": 115},
            {"year": "2023", "species_count": 140},
            {"year": "2024", "species_count": 160},
        ],
        row_count=5,
    )


def comparison_ctx():
    return SkillContext(
        tenant_id=1, user_id=1,
        question="各地区物种数量对比",
        intent=IntentType.COMPARISON,
        columns=["region", "species_count"],
        rows=[
            {"region": "华南", "species_count": 500},
            {"region": "华北", "species_count": 300},
            {"region": "西南", "species_count": 800},
            {"region": "东北", "species_count": 200},
        ],
        row_count=4,
    )


def distribution_ctx():
    return SkillContext(
        tenant_id=1, user_id=1,
        question="物种类别分布",
        intent=IntentType.DISTRIBUTION,
        columns=["category", "count"],
        rows=[
            {"category": "哺乳动物", "count": 120},
            {"category": "鸟类", "count": 350},
            {"category": "爬行动物", "count": 80},
            {"category": "两栖动物", "count": 60},
            {"category": "鱼类", "count": 200},
        ],
        row_count=5,
    )


def ranking_ctx():
    return SkillContext(
        tenant_id=1, user_id=1,
        question="物种数量排名",
        intent=IntentType.RANKING,
        columns=["province_name", "total"],
        rows=[
            {"province_name": "云南", "total": 1200},
            {"province_name": "四川", "total": 900},
            {"province_name": "广西", "total": 800},
            {"province_name": "贵州", "total": 600},
            {"province_name": "西藏", "total": 500},
            {"province_name": "海南", "total": 400},
        ],
        row_count=6,
    )


def kpi_single_ctx():
    return SkillContext(
        tenant_id=1, user_id=1,
        question="总物种数",
        intent=IntentType.KPI,
        columns=["total_species"],
        rows=[{"total_species": 15832}],
        row_count=1,
    )


def kpi_multi_ctx():
    return SkillContext(
        tenant_id=1, user_id=1,
        question="各类别总数",
        intent=IntentType.KPI,
        columns=["category", "total"],
        rows=[
            {"category": "动物", "total": 8000},
            {"category": "植物", "total": 5000},
            {"category": "微生物", "total": 2832},
        ],
        row_count=3,
    )


def empty_ctx():
    return SkillContext(
        tenant_id=1, user_id=1,
        question="test",
        intent=IntentType.UNKNOWN,
        columns=["a"],
        rows=[],
        row_count=0,
    )


# ============================================================
# Tests
# ============================================================

def test_summary():
    print("=== SummaryAnalysisSkill ===")
    skill = SummaryAnalysisSkill()
    check("name", skill.name == "summary_analysis")
    check("handles UNKNOWN", skill.can_handle(SkillContext(intent=IntentType.UNKNOWN)))
    check("not handles TREND", not skill.can_handle(SkillContext(intent=IntentType.TREND)))

    # With data
    ctx = comparison_ctx()
    ctx.intent = IntentType.UNKNOWN
    res = loop.run_until_complete(skill.execute(ctx))
    check("summary success", res.success)
    check("summary has insights", len(res.insights) >= 1)
    check("summary has followups", len(res.followups) >= 1)

    # Empty
    res_e = loop.run_until_complete(skill.execute(empty_ctx()))
    check("summary empty data", res_e.success and "空" in res_e.summary)


def test_trend():
    print("=== TrendAnalysisSkill ===")
    skill = TrendAnalysisSkill()
    check("name", skill.name == "trend_analysis")
    check("handles TREND", skill.can_handle(trend_ctx()))
    check("not handles KPI", not skill.can_handle(kpi_single_ctx()))

    res = loop.run_until_complete(skill.execute(trend_ctx()))
    check("trend success", res.success)
    check("trend detects direction", "上升" in res.summary or "下降" in res.summary or "持平" in res.summary)
    check("trend has insights", len(res.insights) >= 2)
    check("trend viz is line", res.viz_override and res.viz_override.get("chart_type") == "line")
    check("trend confidence", res.confidence >= 0.5)

    # Single row = can_handle False
    single_ctx = SkillContext(
        intent=IntentType.TREND,
        columns=["year", "val"],
        rows=[{"year": "2020", "val": 10}],
        row_count=1,
    )
    check("trend rejects 1 row", not skill.can_handle(single_ctx))


def test_comparison():
    print("=== ComparisonAnalysisSkill ===")
    skill = ComparisonAnalysisSkill()
    check("name", skill.name == "comparison_analysis")

    res = loop.run_until_complete(skill.execute(comparison_ctx()))
    check("comparison success", res.success)
    check("comparison identifies top", "西南" in res.summary or "800" in res.summary)
    check("comparison has ratio insight", any("倍" in i for i in res.insights))
    check("comparison viz is bar", res.viz_override and res.viz_override.get("chart_type") == "bar")


def test_distribution():
    print("=== DistributionAnalysisSkill ===")
    skill = DistributionAnalysisSkill()
    check("name", skill.name == "distribution_analysis")

    res = loop.run_until_complete(skill.execute(distribution_ctx()))
    check("distribution success", res.success)
    check("distribution has percentages", any("%" in i for i in res.insights))
    check("distribution viz is pie", res.viz_override and res.viz_override.get("chart_type") == "pie")
    check("distribution confidence", res.confidence >= 0.5)


def test_ranking():
    print("=== RankingAnalysisSkill ===")
    skill = RankingAnalysisSkill()
    check("name", skill.name == "ranking_analysis")

    res = loop.run_until_complete(skill.execute(ranking_ctx()))
    check("ranking success", res.success)
    check("ranking top is yunnan", "云南" in res.summary)
    check("ranking has top5 insights", len(res.insights) >= 5)
    check("ranking has cumulative", any("前3名" in i for i in res.insights))
    check("ranking viz sort desc", res.viz_override and res.viz_override.get("sort_order") == "desc")


def test_kpi():
    print("=== KPIAnalysisSkill ===")
    skill = KPIAnalysisSkill()
    check("name", skill.name == "kpi_analysis")

    # Single KPI
    res = loop.run_until_complete(skill.execute(kpi_single_ctx()))
    check("kpi single success", res.success)
    check("kpi single value in summary", "15" in res.summary)  # 15,832
    check("kpi single viz type", res.viz_override and res.viz_override.get("chart_type") == "kpi")

    # Multi KPI
    res_m = loop.run_until_complete(skill.execute(kpi_multi_ctx()))
    check("kpi multi success", res_m.success)
    check("kpi multi has insights", len(res_m.insights) >= 2)


def test_builtin_registration():
    print("=== Builtin Registration ===")
    # Use a fresh registry by resetting module state
    import app.agent.skills.registry as reg_mod
    import app.agent.skills.builtin as builtin_mod
    old_reg = reg_mod._registry
    old_flag = builtin_mod._registered

    reg_mod._registry = None
    builtin_mod._registered = False

    register_builtin_skills()
    from app.agent.skills.registry import get_skill_registry
    reg = get_skill_registry()
    check("6 skills registered", len(reg) == 6)
    check("has summary", "summary_analysis" in reg)
    check("has trend", "trend_analysis" in reg)
    check("has comparison", "comparison_analysis" in reg)
    check("has distribution", "distribution_analysis" in reg)
    check("has ranking", "ranking_analysis" in reg)
    check("has kpi", "kpi_analysis" in reg)

    # Idempotent
    register_builtin_skills()
    check("idempotent", len(reg) == 6)

    # Restore
    reg_mod._registry = old_reg
    builtin_mod._registered = old_flag


def test_orchestrator_with_builtins():
    print("=== Orchestrator with Built-in Skills ===")
    from app.agent.skills.orchestrator import AgentSkillOrchestrator
    from app.agent.skills.router import SkillRouter

    reg = SkillRegistry()
    reg.register(SummaryAnalysisSkill())
    reg.register(TrendAnalysisSkill())
    reg.register(ComparisonAnalysisSkill())
    reg.register(DistributionAnalysisSkill())
    reg.register(RankingAnalysisSkill())
    reg.register(KPIAnalysisSkill())

    router = SkillRouter(registry=reg)
    orch = AgentSkillOrchestrator(router=router)

    # Trend auto
    res = loop.run_until_complete(orch.run(trend_ctx()))
    check("orch trend auto", res.success and "trend" in res.skill_name)

    # Comparison auto
    res = loop.run_until_complete(orch.run(comparison_ctx()))
    check("orch comparison auto", res.success and "comparison" in res.skill_name)

    # Distribution auto
    res = loop.run_until_complete(orch.run(distribution_ctx()))
    check("orch distribution auto", res.success and "distribution" in res.skill_name)

    # Ranking auto
    res = loop.run_until_complete(orch.run(ranking_ctx()))
    check("orch ranking auto", res.success and "ranking" in res.skill_name)

    # KPI auto
    res = loop.run_until_complete(orch.run(kpi_single_ctx()))
    check("orch kpi auto", res.success and "kpi" in res.skill_name)

    # Unknown auto -> summary fallback
    ctx = comparison_ctx()
    ctx.intent = IntentType.UNKNOWN
    res = loop.run_until_complete(orch.run(ctx))
    check("orch unknown -> summary", res.success and "summary" in res.skill_name)


# ============================================================
# Main
# ============================================================

if __name__ == "__main__":
    test_summary()
    test_trend()
    test_comparison()
    test_distribution()
    test_ranking()
    test_kpi()
    test_builtin_registration()
    test_orchestrator_with_builtins()

    loop.close()

    print("\n=== Results: %d passed, %d failed ===" % (_passed, _failed))
    sys.exit(0 if _failed == 0 else 1)
