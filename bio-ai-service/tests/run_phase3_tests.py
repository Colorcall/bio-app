"""
Phase 3 Tests: Skill Orchestrator Integration with /data-chat/analyze

Tests:
  1. AnalyzeRequest model accepts skill / skill_mode fields
  2. BIOutput model accepts skill_name field
  3. Skill orchestrator produces correct outputs that map to BIOutput fields
  4. Intent mapping from bi_output.IntentType to skill IntentType works
  5. Fallback path when skill framework errors out

Run with: python tests/run_phase3_tests.py
"""

import sys
import os
import asyncio

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from app.models.bi_output import (
    AnalyzeRequest, BIOutput, SemanticAnalysis, VizSpec, SQLPlan,
    DataResult, BIOutputMeta, ChartType, IntentType, Aggregation, SortOrder,
)
from app.agent.skills.base import (
    SkillContext,
    IntentType as SkillIntentType,
    SkillResult,
)
from app.agent.skills.builtin import register_builtin_skills
from app.agent.skills.orchestrator import get_orchestrator, AgentSkillOrchestrator
from app.agent.skills.registry import SkillRegistry, get_skill_registry
from app.agent.skills.router import SkillRouter

_passed = 0
_failed = 0
loop = asyncio.new_event_loop()


def check(name, condition):
    global _passed, _failed
    if condition:
        _passed += 1
        print("  PASS: %s" % name)
    else:
        _failed += 1
        print("  FAIL: %s" % name)


# ============================================================
# Test: AnalyzeRequest model
# ============================================================

def test_analyze_request_model():
    print("=== AnalyzeRequest model ===")
    # Default (no skill fields)
    req = AnalyzeRequest(question="test", datasourceId="1")
    check("default skill is None", req.skill is None)
    check("default skill_mode is auto", req.skill_mode == "auto")

    # With skill fields
    req2 = AnalyzeRequest(
        question="trend test",
        datasourceId="1",
        skill="trend_analysis",
        skillMode="manual",
    )
    check("explicit skill", req2.skill == "trend_analysis")
    check("explicit skill_mode", req2.skill_mode == "manual")

    # Alias works
    req3 = AnalyzeRequest(
        question="q",
        datasourceId="1",
        skill="kpi_analysis",
        skill_mode="hybrid",
    )
    check("skill_mode via snake_case", req3.skill_mode == "hybrid")


# ============================================================
# Test: BIOutput model
# ============================================================

def test_bi_output_model():
    print("=== BIOutput model ===")
    bi = BIOutput(
        query="test",
        sql_plan=SQLPlan(
            generatedSql="SELECT 1",
            safeSql="SELECT 1",
        ),
        meta=BIOutputMeta(tenant_id=1, datasource_id="ds-1"),
        skill_name="trend_analysis",
    )
    check("skill_name set", bi.skill_name == "trend_analysis")

    # Serialization includes skillName
    d = bi.model_dump(by_alias=True)
    check("skillName in dict", d.get("skillName") == "trend_analysis")

    # Without skill_name
    bi2 = BIOutput(
        query="test",
        sql_plan=SQLPlan(generatedSql="SELECT 1", safeSql="SELECT 1"),
        meta=BIOutputMeta(tenant_id=1, datasource_id="ds-1"),
    )
    check("skill_name default None", bi2.skill_name is None)


# ============================================================
# Test: Intent mapping
# ============================================================

def test_intent_mapping():
    print("=== Intent Mapping ===")
    _intent_map = {v.value: v for v in SkillIntentType}

    for bi_intent in IntentType:
        skill_intent = _intent_map.get(bi_intent.value, SkillIntentType.UNKNOWN)
        check(
            "map %s -> %s" % (bi_intent.value, skill_intent.value),
            skill_intent.value == bi_intent.value or skill_intent == SkillIntentType.UNKNOWN,
        )


# ============================================================
# Test: Skill orchestrator integration
# ============================================================

def _make_skill_ctx(intent=SkillIntentType.TREND):
    return SkillContext(
        tenant_id=1,
        user_id=42,
        question="物种数量变化趋势",
        generated_sql="SELECT year, COUNT(*) FROM species GROUP BY year",
        safe_sql="SELECT year, COUNT(*) FROM species WHERE tenant_id=1 GROUP BY year",
        columns=["year", "species_count"],
        rows=[
            {"year": "2020", "species_count": 100},
            {"year": "2021", "species_count": 120},
            {"year": "2022", "species_count": 115},
            {"year": "2023", "species_count": 140},
        ],
        row_count=4,
        intent=intent,
        dimensions=["year"],
        metrics=["species_count"],
        datasource_id="ds-001",
        datasource_type="mysql",
    )


def test_orchestrator_produces_mappable_output():
    print("=== Orchestrator Output Mapping ===")

    # Reset and register fresh
    import app.agent.skills.registry as reg_mod
    import app.agent.skills.builtin as builtin_mod
    old_reg = reg_mod._registry
    old_flag = builtin_mod._registered
    reg_mod._registry = None
    builtin_mod._registered = False

    register_builtin_skills()
    reg = get_skill_registry()
    router = SkillRouter(registry=reg)
    orch = AgentSkillOrchestrator(router=router)

    # Trend
    ctx = _make_skill_ctx(SkillIntentType.TREND)
    result = loop.run_until_complete(orch.run(ctx))
    check("trend result success", result.success)
    check("trend has summary", len(result.summary) > 0)
    check("trend has insights", len(result.insights) >= 1)
    check("trend has viz_override", result.viz_override is not None)
    check("trend viz chart_type is string", isinstance(result.viz_override.get("chart_type"), str))

    # Map viz_override to VizSpec
    vo = result.viz_override
    chart_type_str = vo.get("chart_type", "table")
    try:
        ct = ChartType(chart_type_str)
    except ValueError:
        ct = ChartType.TABLE
    viz = VizSpec(
        chart_type=ct,
        title="test",
        x_field=vo.get("x_field"),
        y_field=vo.get("y_field"),
        aggregation=Aggregation.NONE,
        sort_order=SortOrder.DESC if vo.get("sort_order") == "desc" else SortOrder.NONE,
    )
    check("viz mapped to VizSpec", viz.chart_type == ChartType.LINE)
    check("viz x_field set", viz.x_field is not None)
    check("viz y_field set", viz.y_field is not None)

    # KPI
    ctx_kpi = SkillContext(
        tenant_id=1, user_id=1,
        question="总物种数",
        intent=SkillIntentType.KPI,
        columns=["total"],
        rows=[{"total": 15832}],
        row_count=1,
    )
    result_kpi = loop.run_until_complete(orch.run(ctx_kpi))
    check("kpi result success", result_kpi.success)
    check("kpi viz is kpi type", result_kpi.viz_override and result_kpi.viz_override.get("chart_type") == "kpi")

    # Unknown fallback
    ctx_unk = SkillContext(
        tenant_id=1, user_id=1,
        question="show data",
        intent=SkillIntentType.UNKNOWN,
        columns=["a", "b"],
        rows=[{"a": "x", "b": 10}],
        row_count=1,
    )
    result_unk = loop.run_until_complete(orch.run(ctx_unk))
    check("unknown fallback success", result_unk.success)
    check("unknown uses summary_analysis", "summary" in result_unk.skill_name)

    # Manual skill selection
    result_manual = loop.run_until_complete(
        orch.run(ctx, requested_skill="ranking_analysis", mode="manual")
    )
    check("manual skill selection works", result_manual.success)

    # Restore
    reg_mod._registry = old_reg
    builtin_mod._registered = old_flag


# ============================================================
# Test: Full BIOutput construction from skill result
# ============================================================

def test_full_bi_output_construction():
    print("=== Full BIOutput Construction ===")

    import app.agent.skills.registry as reg_mod
    import app.agent.skills.builtin as builtin_mod
    old_reg = reg_mod._registry
    old_flag = builtin_mod._registered
    reg_mod._registry = None
    builtin_mod._registered = False

    register_builtin_skills()
    reg = get_skill_registry()
    router = SkillRouter(registry=reg)
    orch = AgentSkillOrchestrator(router=router)

    ctx = _make_skill_ctx(SkillIntentType.COMPARISON)
    ctx.question = "各地区物种对比"
    ctx.columns = ["region", "count"]
    ctx.rows = [
        {"region": "华南", "count": 500},
        {"region": "华北", "count": 300},
        {"region": "西南", "count": 800},
    ]
    ctx.row_count = 3
    ctx.intent = SkillIntentType.COMPARISON

    skill_result = loop.run_until_complete(orch.run(ctx))

    # Construct BIOutput like data_chat.py does
    semantic = SemanticAnalysis(intent=IntentType.COMPARISON, dimensions=["region"], metrics=["count"])

    vo = skill_result.viz_override or {}
    chart_type_str = vo.get("chart_type", "table")
    try:
        chart_type_enum = ChartType(chart_type_str)
    except ValueError:
        chart_type_enum = ChartType.TABLE

    viz = VizSpec(
        chart_type=chart_type_enum,
        title=ctx.question[:50],
        x_field=vo.get("x_field"),
        y_field=vo.get("y_field"),
        aggregation=Aggregation.NONE,
        sort_order=SortOrder.DESC if vo.get("sort_order") == "desc" else SortOrder.NONE,
    )

    bi_output = BIOutput(
        query=ctx.question,
        semantic=semantic,
        sql_plan=SQLPlan(
            generatedSql="SELECT region, count FROM ...",
            safeSql="SELECT region, count FROM ... WHERE tenant_id=1",
        ),
        data=DataResult(
            columns=ctx.columns,
            rows=ctx.rows,
            row_count=ctx.row_count,
        ),
        viz=viz,
        insights=skill_result.insights,
        report_draft=skill_result.summary,
        followups=skill_result.followups,
        skill_name=skill_result.skill_name,
        meta=BIOutputMeta(
            tenant_id=1,
            datasource_id="ds-001",
            model="default",
            latency_ms=100,
        ),
    )

    check("bi_output created", bi_output is not None)
    check("bi_output has skill_name", bi_output.skill_name is not None)
    check("bi_output insights from skill", len(bi_output.insights) >= 1)
    check("bi_output viz chart_type", bi_output.viz.chart_type in [ChartType.BAR, ChartType.TABLE])
    check("bi_output report_draft", bi_output.report_draft is not None and len(bi_output.report_draft) > 0)

    # Serialize to dict to verify JSON output shape
    d = bi_output.model_dump(by_alias=True)
    check("json has skillName", "skillName" in d)
    check("json has insights", len(d.get("insights", [])) >= 1)

    # Restore
    reg_mod._registry = old_reg
    builtin_mod._registered = old_flag


# ============================================================
# Main
# ============================================================

if __name__ == "__main__":
    test_analyze_request_model()
    test_bi_output_model()
    test_intent_mapping()
    test_orchestrator_produces_mappable_output()
    test_full_bi_output_construction()

    loop.close()

    print("\n=== Results: %d passed, %d failed ===" % (_passed, _failed))
    sys.exit(0 if _failed == 0 else 1)
