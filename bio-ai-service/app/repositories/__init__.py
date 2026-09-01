"""
Repository layer — domain-specific data access.

Phase 1 improvement: Replace monolithic db_service.py with clean repositories.
"""

from app.repositories.base_repo import BaseRepository, get_db_engine, get_session_factory
from app.repositories.api_key_repo import ApiKeyRepository
from app.repositories.model_config_repo import ModelConfigRepository
from app.repositories.conversation_repo import ConversationRepository
from app.repositories.knowledge_repo import KnowledgeRepository
from app.repositories.datasource_repo import DatasourceRepository
from app.repositories.query_history_repo import QueryHistoryRepository
from app.repositories.audit_repo import AuditRepository
from app.repositories.job_repo import JobRepository
from app.repositories.workflow_repo import WorkflowRepository
from app.repositories.report_repo import ReportRepository

__all__ = [
    "BaseRepository",
    "get_db_engine",
    "get_session_factory",
    "ApiKeyRepository",
    "ModelConfigRepository",
    "ConversationRepository",
    "KnowledgeRepository",
    "DatasourceRepository",
    "QueryHistoryRepository",
    "AuditRepository",
    "JobRepository",
    "WorkflowRepository",
    "ReportRepository",
]
