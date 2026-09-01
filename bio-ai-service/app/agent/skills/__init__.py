"""
Agent Skills Package

Extensible skill framework for data analysis.
Skills are specialized analysis modules that operate on query results
and produce structured insights, visualizations, and recommendations.
"""

from app.agent.skills.base import (
    SkillCategory,
    SkillContext,
    SkillResult,
    BaseAnalysisSkill,
)
from app.agent.skills.registry import SkillRegistry, get_skill_registry
from app.agent.skills.router import SkillRouter, get_skill_router
from app.agent.skills.orchestrator import AgentSkillOrchestrator, get_orchestrator

__all__ = [
    "SkillCategory",
    "SkillContext",
    "SkillResult",
    "BaseAnalysisSkill",
    "SkillRegistry",
    "get_skill_registry",
    "SkillRouter",
    "get_skill_router",
    "AgentSkillOrchestrator",
    "get_orchestrator",
]
