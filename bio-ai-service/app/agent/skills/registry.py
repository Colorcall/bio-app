"""
Skill Registry

Central registry for all analysis skills.
Supports lookup by name, intent, and category.
Thread-safe singleton pattern consistent with app/agent/tools.py ToolRegistry.
"""

from typing import Dict, List, Optional

from app.core.logging import get_logger
from app.agent.skills.base import (
    BaseAnalysisSkill,
    IntentType,
    SkillCategory,
)

logger = get_logger(__name__)


class SkillRegistry:
    """
    Registry of all available agent analysis skills.

    Mirrors the ToolRegistry pattern in app/agent/tools.py but specialised
    for analysis skills that operate on query results.
    """

    def __init__(self):
        self._skills: Dict[str, BaseAnalysisSkill] = {}

    # ------------------------------------------------------------------
    # Registration
    # ------------------------------------------------------------------

    def register(self, skill: BaseAnalysisSkill) -> None:
        """Register a skill instance."""
        if skill.name in self._skills:
            logger.warning(f"Overwriting existing skill: {skill.name}")
        self._skills[skill.name] = skill
        logger.info(
            f"Registered skill: {skill.name} "
            f"(category={skill.category.value}, "
            f"intents={[i.value for i in skill.supported_intents]})"
        )

    def unregister(self, name: str) -> bool:
        """Remove a skill by name. Returns True if found."""
        removed = self._skills.pop(name, None)
        if removed:
            logger.info(f"Unregistered skill: {name}")
        return removed is not None

    # ------------------------------------------------------------------
    # Lookup
    # ------------------------------------------------------------------

    def get(self, name: str) -> Optional[BaseAnalysisSkill]:
        """Get a skill by exact name."""
        return self._skills.get(name)

    def list_skills(
        self,
        category: Optional[SkillCategory] = None,
        enabled_only: bool = True,
    ) -> List[BaseAnalysisSkill]:
        """List skills, optionally filtered by category and enabled flag."""
        skills = list(self._skills.values())
        if category:
            skills = [s for s in skills if s.category == category]
        if enabled_only:
            skills = [s for s in skills if s.enabled]
        return skills

    def find_by_intent(
        self,
        intent: IntentType,
        enabled_only: bool = True,
    ) -> List[BaseAnalysisSkill]:
        """
        Find skills that support a given intent.
        Results are sorted by priority (descending).
        """
        candidates = []
        for skill in self._skills.values():
            if enabled_only and not skill.enabled:
                continue
            if intent in skill.supported_intents:
                candidates.append(skill)
        candidates.sort(key=lambda s: s.priority, reverse=True)
        return candidates

    def get_skill_names(self) -> List[str]:
        """Return all registered skill names."""
        return list(self._skills.keys())

    def __len__(self) -> int:
        return len(self._skills)

    def __contains__(self, name: str) -> bool:
        return name in self._skills


# ------------------------------------------------------------------
# Singleton
# ------------------------------------------------------------------

_registry: Optional[SkillRegistry] = None


def get_skill_registry() -> SkillRegistry:
    """Get or create the global skill registry (empty until skills register)."""
    global _registry
    if _registry is None:
        _registry = SkillRegistry()
    return _registry
