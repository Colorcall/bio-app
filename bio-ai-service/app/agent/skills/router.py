"""
Skill Router

Decides which skill(s) to run for a given SkillContext.
Supports three modes:
  - auto:   choose best skill based on intent + data shape
  - manual: use explicitly requested skill
  - hybrid: requested skill first, then complementary skills
"""

from typing import List, Optional

from app.core.logging import get_logger
from app.agent.skills.base import (
    BaseAnalysisSkill,
    IntentType,
    SkillContext,
)
from app.agent.skills.registry import SkillRegistry, get_skill_registry

logger = get_logger(__name__)


class SkillRouter:
    """
    Routes a SkillContext to one or more skills.

    The router never executes skills — it only selects them.
    Execution is the orchestrator's responsibility.
    """

    def __init__(self, registry: Optional[SkillRegistry] = None):
        self.registry = registry or get_skill_registry()

    # ------------------------------------------------------------------
    # Public API
    # ------------------------------------------------------------------

    def select(
        self,
        context: SkillContext,
        requested_skill: Optional[str] = None,
        mode: str = "auto",
    ) -> List[BaseAnalysisSkill]:
        """
        Select skills for the given context.

        Args:
            context: Analysis context with intent, data, etc.
            requested_skill: Explicit skill name (for manual/hybrid mode).
            mode: "auto" | "manual" | "hybrid"

        Returns:
            Ordered list of skills to execute.
        """
        if mode == "manual" and requested_skill:
            return self._select_manual(requested_skill, context)
        elif mode == "hybrid" and requested_skill:
            return self._select_hybrid(requested_skill, context)
        else:
            return self._select_auto(context)

    # ------------------------------------------------------------------
    # Selection strategies
    # ------------------------------------------------------------------

    def _select_auto(self, context: SkillContext) -> List[BaseAnalysisSkill]:
        """
        Automatic selection based on intent.

        Falls back to UNKNOWN-capable skills (e.g. summary_analysis)
        if no intent-specific skill is found.
        """
        candidates = self.registry.find_by_intent(context.intent)

        if not candidates:
            # Fallback: try UNKNOWN (generic) skills
            candidates = self.registry.find_by_intent(IntentType.UNKNOWN)

        # Further filter by can_handle (data-shape checks)
        selected = [s for s in candidates if s.can_handle(context)]

        if not selected and candidates:
            # If can_handle filtered everything out, use first candidate anyway
            selected = [candidates[0]]

        if selected:
            logger.info(
                f"Auto-selected skill(s): {[s.name for s in selected]} "
                f"for intent={context.intent.value}"
            )
        else:
            logger.warning(
                f"No skill found for intent={context.intent.value}, "
                f"registry has {len(self.registry)} skills"
            )

        return selected

    def _select_manual(
        self,
        requested_skill: str,
        context: SkillContext,
    ) -> List[BaseAnalysisSkill]:
        """Use explicitly requested skill only."""
        skill = self.registry.get(requested_skill)
        if skill and skill.enabled:
            logger.info(f"Manual skill: {skill.name}")
            return [skill]

        logger.warning(
            f"Requested skill '{requested_skill}' not found or disabled, "
            f"falling back to auto"
        )
        return self._select_auto(context)

    def _select_hybrid(
        self,
        requested_skill: str,
        context: SkillContext,
    ) -> List[BaseAnalysisSkill]:
        """
        Requested skill first, then auto-selected complementary skills.

        Avoids duplicating the requested skill.
        """
        result: List[BaseAnalysisSkill] = []

        # Primary: requested skill
        primary = self.registry.get(requested_skill)
        if primary and primary.enabled:
            result.append(primary)

        # Complementary: auto-selected, excluding primary
        auto = self._select_auto(context)
        for s in auto:
            if s.name not in {r.name for r in result}:
                result.append(s)

        logger.info(f"Hybrid selection: {[s.name for s in result]}")
        return result


# ------------------------------------------------------------------
# Singleton
# ------------------------------------------------------------------

_router: Optional[SkillRouter] = None


def get_skill_router() -> SkillRouter:
    """Get or create the global skill router."""
    global _router
    if _router is None:
        _router = SkillRouter()
    return _router
