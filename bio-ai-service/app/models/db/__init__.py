"""
SQLAlchemy ORM Models for bio_ai_* tables.

Phase 1 improvement: Replace raw SQL with ORM models.
"""

from app.models.db.base import Base, TenantMixin, TimestampMixin
from app.models.db.api_key import BioAiApiKey
from app.models.db.model_config import BioAiModelConfig
from app.models.db.conversation import BioAiConversation
from app.models.db.message import BioAiMessage
from app.models.db.knowledge_base import BioAiKnowledgeBase
from app.models.db.document import BioAiDocument
from app.models.db.datasource import BioAiDatasource
from app.models.db.query_history import BioAiQueryHistory
from app.models.db.audit_log import BioAiAuditLog
from app.models.db.job import BioAiJob
from app.models.db.workflow_definition import BioAiWorkflowDefinition
from app.models.db.report import BioAiReport
from app.models.db.analysis_result import BioAiAnalysisResult
from app.models.db.wiki_page import BioAiWikiPage
from app.models.db.wiki_link import BioAiWikiLink
from app.models.db.wiki_operation_log import BioAiWikiOperationLog
from app.models.db.wiki_usage_log import BioAiWikiUsageLog
from app.models.db.wiki_concept import BioAiWikiConcept, BioAiWikiConceptLink

__all__ = [
    "Base",
    "TenantMixin",
    "TimestampMixin",
    "BioAiApiKey",
    "BioAiModelConfig",
    "BioAiConversation",
    "BioAiMessage",
    "BioAiKnowledgeBase",
    "BioAiDocument",
    "BioAiDatasource",
    "BioAiQueryHistory",
    "BioAiAuditLog",
    "BioAiJob",
    "BioAiWorkflowDefinition",
    "BioAiReport",
    "BioAiAnalysisResult",
    "BioAiWikiPage",
    "BioAiWikiLink",
    "BioAiWikiOperationLog",
    "BioAiWikiUsageLog",
    "BioAiWikiConcept",
    "BioAiWikiConceptLink",
]
