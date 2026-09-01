"""ORM model for bio_ai_wiki_operation_log table."""

from sqlalchemy import Column, BigInteger, String, Text, Index

from app.models.db.base import Base, TenantMixin, TimestampMixin


class BioAiWikiOperationLog(Base, TenantMixin, TimestampMixin):
    __tablename__ = "bio_ai_wiki_operation_log"

    id = Column(BigInteger, primary_key=True, autoincrement=True)
    page_id = Column(BigInteger, nullable=True, comment="Related wiki page id, nullable for batch ops")
    operation = Column(String(64), nullable=False, comment="ingest|update|delete|lint|refresh|promote")
    detail = Column(Text, nullable=True, comment="JSON detail of what changed")
    operator_id = Column(BigInteger, nullable=True, comment="User who triggered the operation")
    source = Column(String(64), nullable=True, comment="api|system|job")

    __table_args__ = (
        Index("idx_wiki_oplog_tenant_page", "tenant_id", "page_id"),
        Index("idx_wiki_oplog_tenant_op", "tenant_id", "operation"),
    )
