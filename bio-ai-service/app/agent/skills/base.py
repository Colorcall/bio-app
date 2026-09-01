"""
Base classes and data models for Agent Skills.

Every analysis skill inherits from BaseAnalysisSkill and implements:
  - can_handle(context) -> bool
  - execute(context) -> SkillResult

Skills operate ONLY on permission-filtered query results passed in via SkillContext.
They must never bypass the Text2SQL + permission pipeline.
"""

import time
from abc import ABC, abstractmethod
from dataclasses import dataclass, field
from enum import Enum
from typing import Any, Dict, List, Optional


class SkillCategory(str, Enum):
    """Skill category for grouping and filtering."""
    ANALYSIS = "analysis"
    VISUALIZATION = "visualization"
    REPORTING = "reporting"
    FOLLOWUP = "followup"
    DIAGNOSTIC = "diagnostic"
    DOMAIN_BIODIVERSITY = "domain_biodiversity"


class IntentType(str, Enum):
    """Analysis intent types — mirrors bi_output.IntentType for routing."""
    TREND = "trend"
    COMPARISON = "comparison"
    DISTRIBUTION = "distribution"
    RANKING = "ranking"
    KPI = "kpi"
    CORRELATION = "correlation"
    UNKNOWN = "unknown"


@dataclass
class SkillContext:
    """
    Immutable context passed to every skill execution.

    Contains everything needed for analysis — the skill must NOT
    make additional DB queries outside this context.
    """
    # Tenant / user
    tenant_id: int = 1
    user_id: int = 0

    # Query info
    question: str = ""
    generated_sql: str = ""
    safe_sql: str = ""

    # Result data (already permission-filtered)
    columns: List[str] = field(default_factory=list)
    rows: List[Dict[str, Any]] = field(default_factory=list)
    row_count: int = 0
    truncated: bool = False

    # Semantic info (pre-computed by stage-2 or router)
    intent: IntentType = IntentType.UNKNOWN
    dimensions: List[str] = field(default_factory=list)
    metrics: List[str] = field(default_factory=list)

    # Datasource metadata
    datasource_id: str = ""
    datasource_type: str = "mysql"

    # Execution timings from stage-1
    sql_gen_ms: int = 0
    exec_ms: int = 0

    # Optional caller-specified skill options
    skill_options: Dict[str, Any] = field(default_factory=dict)


@dataclass
class SkillResult:
    """
    Structured output from a skill execution.

    All fields are optional so skills can produce partial results.
    The orchestrator merges results from one or more skills into
    the final BIOutput response.
    """
    skill_name: str = ""
    skill_version: str = "1.0"

    # Core outputs
    summary: str = ""
    insights: List[str] = field(default_factory=list)
    recommendations: List[str] = field(default_factory=list)
    warnings: List[str] = field(default_factory=list)
    followups: List[str] = field(default_factory=list)

    # Visualization override
    viz_override: Optional[Dict[str, Any]] = None

    # Report sections (markdown)
    report_sections: List[Dict[str, str]] = field(default_factory=list)

    # Confidence 0.0 ~ 1.0
    confidence: float = 0.0

    # Execution metadata
    execution_time_ms: float = 0.0
    success: bool = True
    error: Optional[str] = None

    # Debug / trace
    debug_info: Dict[str, Any] = field(default_factory=dict)


class BaseAnalysisSkill(ABC):
    """
    Abstract base class for all agent analysis skills.

    Subclasses must implement:
      - name (property)
      - description (property)
      - category (property)
      - supported_intents (property)
      - can_handle(context) -> bool
      - _execute(context) -> SkillResult

    The public execute() method wraps _execute() with timing and error handling.
    """

    @property
    @abstractmethod
    def name(self) -> str:
        """Unique skill identifier, e.g. 'trend_analysis'."""
        ...

    @property
    @abstractmethod
    def description(self) -> str:
        """Human-readable description shown in registry / UI."""
        ...

    @property
    @abstractmethod
    def category(self) -> SkillCategory:
        """Skill category."""
        ...

    @property
    @abstractmethod
    def supported_intents(self) -> List[IntentType]:
        """List of intents this skill can handle."""
        ...

    @property
    def version(self) -> str:
        return "1.0"

    @property
    def enabled(self) -> bool:
        return True

    @property
    def priority(self) -> int:
        """Higher priority skills are preferred when multiple match."""
        return 0

    # ------------------------------------------------------------------
    # Public API
    # ------------------------------------------------------------------

    def can_handle(self, context: SkillContext) -> bool:
        """
        Return True if this skill can meaningfully handle the given context.

        Default implementation checks intent membership; subclasses can add
        data-shape checks (e.g. require numeric columns, time columns, etc.).
        """
        if not self.enabled:
            return False
        return context.intent in self.supported_intents

    async def execute(self, context: SkillContext) -> SkillResult:
        """
        Execute the skill with timing and error handling.

        Subclasses should override _execute(), not this method.
        """
        start = time.perf_counter()
        try:
            result = await self._execute(context)
            result.skill_name = self.name
            result.skill_version = self.version
            result.execution_time_ms = (time.perf_counter() - start) * 1000
            result.success = True
            return result
        except Exception as exc:
            elapsed = (time.perf_counter() - start) * 1000
            return SkillResult(
                skill_name=self.name,
                skill_version=self.version,
                success=False,
                error=str(exc),
                execution_time_ms=elapsed,
            )

    @abstractmethod
    async def _execute(self, context: SkillContext) -> SkillResult:
        """Implement skill logic here. Raise on unrecoverable errors."""
        ...
