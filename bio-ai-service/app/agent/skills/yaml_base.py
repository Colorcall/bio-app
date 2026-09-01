"""
YAML-based Skill Base Class

Provides a base class for skills that load their configuration from YAML definitions.
Handles hot-reload, prompt templating, and few-shot example injection.
"""

import time
from typing import Any, Dict, List, Optional

from app.agent.skills.base import BaseAnalysisSkill, SkillContext, SkillResult
from app.agent.prompts.loader import SkillDefinition, load_skill_definition


class YamlBasedSkill(BaseAnalysisSkill):
    """
    抽象基类：从 YAML 定义加载配置的技能。

     subclasses should:
    1. Set YAML_NAME class variable
    2. Implement _execute_analysis() method
    3. Optionally override format_insights(), format_recommendations()
    """

    YAML_NAME: str = ""  # Subclasses must override

    def __init__(self):
        self._definition: Optional[SkillDefinition] = None
        self._last_reload: float = 0
        self._reload_interval: float = 60  # seconds

    def _load_definition(self) -> Optional[SkillDefinition]:
        """Load or reload the YAML definition."""
        if not self.YAML_NAME:
            return None
        self._definition = load_skill_definition(self.YAML_NAME)
        self._last_reload = time.time()
        return self._definition

    @property
    def definition(self) -> Optional[SkillDefinition]:
        """Get the skill definition (with auto-reload)."""
        if self._definition is None:
            self._load_definition()
        elif time.time() - self._last_reload > self._reload_interval:
            # Periodic reload to pick up YAML changes
            self._load_definition()
        return self._definition

    @property
    def name(self) -> str:
        if self.definition:
            return self.definition.name
        return self.YAML_NAME

    @property
    def description(self) -> str:
        if self.definition:
            return self.definition.description
        return f"Skill: {self.YAML_NAME}"

    @property
    def version(self) -> str:
        if self.definition:
            return self.definition.version
        return "1.0"

    @property
    def priority(self) -> int:
        if self.definition:
            return self.definition.priority
        return 0

    def get_prompt(self, key: str, default: str = "") -> str:
        """Get a prompt template by key."""
        if self.definition:
            return self.definition.get_prompt(key, default)
        return default

    def get_few_shot_examples(self, limit: int = 3) -> List[Dict[str, Any]]:
        """Get few-shot examples."""
        if self.definition:
            examples = self.definition.few_shot_examples
            return examples[:limit] if examples else []
        return []

    def get_followup_questions(self) -> List[str]:
        """Get follow-up questions from YAML definition."""
        if self.definition and self.definition.followup_questions:
            return self.definition.followup_questions
        return []

    def get_viz_hints(self) -> Dict[str, Any]:
        """Get visualization hints from YAML definition."""
        if self.definition:
            return self.definition.visualization_hints
        return {}

    def format_insights(
        self,
        insights: List[str],
        context: SkillContext
    ) -> List[str]:
        """Format insights with biodiversity knowledge if available."""
        if not self.definition:
            return insights

        # Could add biodiversity knowledge injection here
        return insights

    def format_recommendations(
        self,
        recommendations: List[str],
        context: SkillContext
    ) -> List[str]:
        """Format recommendations with biodiversity knowledge if available."""
        if not self.definition:
            return recommendations

        return recommendations

    def create_result(
        self,
        summary: str,
        insights: List[str],
        context: SkillContext,
        recommendations: Optional[List[str]] = None,
        followups: Optional[List[str]] = None,
        viz_override: Optional[Dict[str, Any]] = None,
        confidence: float = 0.7,
    ) -> SkillResult:
        """Create a SkillResult with YAML-based formatting."""
        # Use YAML followups if not provided
        if followups is None:
            followups = self.get_followup_questions()

        # Use YAML viz hints if not provided
        if viz_override is None and self.get_viz_hints():
            viz_override = self.get_viz_hints()

        # Format insights
        insights = self.format_insights(insights, context)

        return SkillResult(
            summary=summary,
            insights=insights,
            recommendations=recommendations or [],
            followups=followups,
            viz_override=viz_override,
            confidence=confidence,
        )
