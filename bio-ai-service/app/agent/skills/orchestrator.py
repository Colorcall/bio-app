"""
Agent Skill Orchestrator

Coordinates skill selection and execution for a given SkillContext.
Merges results from one or more skills into a single unified SkillResult.

This is the main entry point used by:
  - /data-chat/analyze  (Phase 3)
  - workflow analyze_data tool  (Phase 4)
  - agent loop analyze_data tool  (Phase 4)
"""

import time
from typing import Dict, List, Optional, Any

from app.core.logging import get_logger
from app.agent.skills.base import SkillContext, SkillResult
from app.agent.skills.registry import get_skill_registry
from app.agent.skills.router import SkillRouter, get_skill_router

logger = get_logger(__name__)


class AgentSkillOrchestrator:
    """
    Orchestrates skill selection → execution → result merging.

    Usage::

        orchestrator = get_orchestrator()
        ctx = SkillContext(question=..., columns=..., rows=..., intent=...)
        result = await orchestrator.run(ctx)
    """

    def __init__(
        self,
        router: Optional[SkillRouter] = None,
    ):
        self.router = router or get_skill_router()

    async def run(
        self,
        context: SkillContext,
        requested_skill: Optional[str] = None,
        mode: str = "auto",
    ) -> SkillResult:
        """
        Run the orchestration pipeline.

        Args:
            context: Skill execution context with query results.
            requested_skill: Explicit skill name (for manual/hybrid).
            mode: "auto" | "manual" | "hybrid"

        Returns:
            Merged SkillResult from all executed skills.
        """
        start = time.perf_counter()

        # 1. Select skills
        skills = self.router.select(
            context=context,
            requested_skill=requested_skill,
            mode=mode,
        )

        if not skills:
            logger.warning("No skills selected — returning empty result")
            return SkillResult(
                skill_name="none",
                summary="无可用的分析技能",
                success=False,
                error="No matching skill found for this query",
                execution_time_ms=(time.perf_counter() - start) * 1000,
            )

        # 2. Execute skills sequentially
        #    (parallel execution can be added later if needed)
        results: List[SkillResult] = []
        for skill in skills:
            logger.info(f"Executing skill: {skill.name}")
            result = await skill.execute(context)
            results.append(result)
            if not result.success:
                logger.warning(
                    f"Skill {skill.name} failed: {result.error}"
                )

        # 3. Merge results
        merged = self._merge_results(results)
        merged.execution_time_ms = (time.perf_counter() - start) * 1000

        logger.info(
            f"Orchestrator done: skills={[r.skill_name for r in results]}, "
            f"time={merged.execution_time_ms:.0f}ms"
        )
        return merged

    def _merge_results(self, results: List[SkillResult]) -> SkillResult:
        """
        Merge multiple skill results into one.

        Strategy:
          - Use the first successful skill's summary
          - Concatenate insights, recommendations, warnings, followups (deduplicated)
          - Use the first non-None viz_override
          - Concatenate report_sections
          - Average confidence across successful skills
          - Record all skill names in debug_info
        """
        if not results:
            return SkillResult(success=False, error="No results to merge")

        # If only one result, return it directly
        if len(results) == 1:
            return results[0]

        merged = SkillResult()

        successful = [r for r in results if r.success]
        if not successful:
            # All failed — return first error
            first = results[0]
            return SkillResult(
                skill_name=first.skill_name,
                success=False,
                error=first.error,
                debug_info={"all_errors": [r.error for r in results]},
            )

        # Summary: use first successful
        merged.summary = successful[0].summary
        merged.skill_name = "+".join(r.skill_name for r in successful)
        merged.skill_version = successful[0].skill_version
        merged.success = True

        # Deduplicated aggregation helpers
        seen_insights: set = set()
        seen_recs: set = set()
        seen_followups: set = set()

        for r in successful:
            for item in r.insights:
                if item not in seen_insights:
                    seen_insights.add(item)
                    merged.insights.append(item)
            for item in r.recommendations:
                if item not in seen_recs:
                    seen_recs.add(item)
                    merged.recommendations.append(item)
            for item in r.followups:
                if item not in seen_followups:
                    seen_followups.add(item)
                    merged.followups.append(item)
            merged.warnings.extend(r.warnings)
            merged.report_sections.extend(r.report_sections)

            if merged.viz_override is None and r.viz_override is not None:
                merged.viz_override = r.viz_override

        # Average confidence
        confidences = [r.confidence for r in successful if r.confidence > 0]
        if confidences:
            merged.confidence = sum(confidences) / len(confidences)

        # Debug info
        merged.debug_info = {
            "skills_executed": [r.skill_name for r in results],
            "skills_succeeded": [r.skill_name for r in successful],
            "skills_failed": [r.skill_name for r in results if not r.success],
        }

        return merged


# ------------------------------------------------------------------
# Singleton
# ------------------------------------------------------------------

_orchestrator: Optional[AgentSkillOrchestrator] = None


def get_orchestrator() -> AgentSkillOrchestrator:
    """Get or create the global orchestrator."""
    global _orchestrator
    if _orchestrator is None:
        _orchestrator = AgentSkillOrchestrator()
    return _orchestrator
