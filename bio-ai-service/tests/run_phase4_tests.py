"""
Phase 4 Tests: Workflow and Agent Tool Integration with Skill Orchestrator

Tests:
  1. Agent _handle_analyze_data uses skill orchestrator
  2. Workflow DataAnalysisTool uses skill orchestrator
  3. Fallback paths work when orchestrator is unavailable

Run with: python tests/run_phase4_tests.py
"""

import sys
import os
import asyncio

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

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
# Test: Agent _handle_analyze_data with skill orchestrator
# ============================================================

def test_agent_analyze_data():
    print("=== Agent _handle_analyze_data ===")

    # Reset skill registry for clean test
    import app.agent.skills.registry as reg_mod
    import app.agent.skills.builtin as builtin_mod
    old_reg = reg_mod._registry
    old_flag = builtin_mod._registered
    reg_mod._registry = None
    builtin_mod._registered = False

    from app.agent.tools import _handle_analyze_data

    data = {
        "columns": ["region", "species_count"],
        "rows": [
            {"region": "South", "species_count": 500},
            {"region": "North", "species_count": 300},
            {"region": "West", "species_count": 800},
        ],
        "sql": "SELECT region, COUNT(*) as species_count FROM species GROUP BY region",
    }

    result = loop.run_until_complete(
        _handle_analyze_data(
            question="各地区物种数量",
            data=data,
            _context={"tenant_id": 1, "user_id": 42},
        )
    )

    check("agent result has summary", "summary" in result and len(result["summary"]) > 0)
    check("agent result has insights", "insights" in result and len(result["insights"]) >= 1)
    check("agent result has viz_suggestion", "viz_suggestion" in result)
    check("agent result has skill_used", "skill_used" in result)
    check("agent skill is summary_analysis", "summary" in result.get("skill_used", ""))

    # Restore
    reg_mod._registry = old_reg
    builtin_mod._registered = old_flag


# ============================================================
# Test: Agent _handle_analyze_data with empty data
# ============================================================

def test_agent_analyze_empty():
    print("=== Agent _handle_analyze_data (empty data) ===")

    import app.agent.skills.registry as reg_mod
    import app.agent.skills.builtin as builtin_mod
    old_reg = reg_mod._registry
    old_flag = builtin_mod._registered
    reg_mod._registry = None
    builtin_mod._registered = False

    from app.agent.tools import _handle_analyze_data

    data = {
        "columns": ["a"],
        "rows": [],
        "sql": "SELECT a FROM t WHERE 1=0",
    }

    result = loop.run_until_complete(
        _handle_analyze_data(
            question="test",
            data=data,
            _context={"tenant_id": 1, "user_id": 1},
        )
    )

    check("empty data has summary", "summary" in result)
    check("empty data summary mentions empty", "空" in result.get("summary", ""))

    reg_mod._registry = old_reg
    builtin_mod._registered = old_flag


# ============================================================
# Test: Workflow DataAnalysisTool with skill orchestrator
# ============================================================

def test_workflow_analyze_tool():
    print("=== Workflow DataAnalysisTool ===")

    import app.agent.skills.registry as reg_mod
    import app.agent.skills.builtin as builtin_mod
    old_reg = reg_mod._registry
    old_flag = builtin_mod._registered
    reg_mod._registry = None
    builtin_mod._registered = False

    from app.workflow.tools import DataAnalysisTool

    tool = DataAnalysisTool()

    # Check definition
    defn = tool.definition
    check("tool name is analyze_data", defn.name == "analyze_data")

    # Structured data (dict with columns/rows)
    params = {
        "data": {
            "columns": ["year", "count"],
            "rows": [
                {"year": "2020", "count": 100},
                {"year": "2021", "count": 120},
                {"year": "2022", "count": 150},
            ],
        },
        "question": "数据趋势如何",
        "analysis_type": "general",
    }
    context = {"tenant_id": 1, "user_id": 42}

    result = loop.run_until_complete(tool.execute(params, context))
    check("workflow result success", result.get("success") is True)
    check("workflow has analysis", len(result.get("analysis", "")) > 0)
    check("workflow has insights", len(result.get("insights", [])) >= 1)
    check("workflow has skill_used", "skill_used" in result)

    # List data (rows as list of dicts)
    params2 = {
        "data": [
            {"province": "Yunnan", "total": 1200},
            {"province": "Sichuan", "total": 900},
            {"province": "Guangxi", "total": 800},
        ],
        "question": "哪个省物种最多",
        "analysis_type": "general",
    }
    result2 = loop.run_until_complete(tool.execute(params2, context))
    check("workflow list data success", result2.get("success") is True)
    check("workflow list data has analysis", len(result2.get("analysis", "")) > 0)

    # Missing params
    result3 = loop.run_until_complete(tool.execute({"data": None, "question": None}, context))
    check("workflow missing params error", result3.get("success") is False)

    reg_mod._registry = old_reg
    builtin_mod._registered = old_flag


# ============================================================
# Test: Workflow DataAnalysisTool with explicit analysis_type
# ============================================================

def test_workflow_explicit_skill():
    print("=== Workflow DataAnalysisTool (explicit skill) ===")

    import app.agent.skills.registry as reg_mod
    import app.agent.skills.builtin as builtin_mod
    old_reg = reg_mod._registry
    old_flag = builtin_mod._registered
    reg_mod._registry = None
    builtin_mod._registered = False

    from app.workflow.tools import DataAnalysisTool

    tool = DataAnalysisTool()

    params = {
        "data": {
            "columns": ["category", "count"],
            "rows": [
                {"category": "Birds", "count": 350},
                {"category": "Mammals", "count": 120},
                {"category": "Reptiles", "count": 80},
            ],
        },
        "question": "物种分布",
        "analysis_type": "distribution_analysis",
    }
    context = {"tenant_id": 1, "user_id": 1}

    result = loop.run_until_complete(tool.execute(params, context))
    check("explicit skill success", result.get("success") is True)
    check("explicit skill used distribution", "distribution" in result.get("skill_used", ""))

    reg_mod._registry = old_reg
    builtin_mod._registered = old_flag


# ============================================================
# Main
# ============================================================

if __name__ == "__main__":
    test_agent_analyze_data()
    test_agent_analyze_empty()
    test_workflow_analyze_tool()
    test_workflow_explicit_skill()

    loop.close()

    print("\n=== Results: %d passed, %d failed ===" % (_passed, _failed))
    sys.exit(0 if _failed == 0 else 1)
