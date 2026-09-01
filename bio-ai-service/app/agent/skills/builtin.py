"""
Built-in Skill Registration

Registers all built-in analysis skills with the global SkillRegistry.
Called once at startup or on first access via get_skill_registry().
"""

from app.core.logging import get_logger
from app.agent.skills.registry import get_skill_registry

logger = get_logger(__name__)

_registered = False


def register_builtin_skills() -> None:
    """Register all built-in analysis skills. Idempotent."""
    global _registered
    if _registered:
        return

    registry = get_skill_registry()

    from app.agent.skills.summary_analysis import SummaryAnalysisSkill
    from app.agent.skills.trend_analysis import TrendAnalysisSkill
    from app.agent.skills.comparison_analysis import ComparisonAnalysisSkill
    from app.agent.skills.distribution_analysis import DistributionAnalysisSkill
    from app.agent.skills.ranking_analysis import RankingAnalysisSkill
    from app.agent.skills.kpi_analysis import KPIAnalysisSkill

    for skill_cls in [
        SummaryAnalysisSkill,
        TrendAnalysisSkill,
        ComparisonAnalysisSkill,
        DistributionAnalysisSkill,
        RankingAnalysisSkill,
        KPIAnalysisSkill,
    ]:
        registry.register(skill_cls())

    _registered = True
    logger.info(f"Registered {len(registry)} built-in analysis skills")
