"""ORM model for bio_ai_workflow_definition table (Phase 1.7)."""

from sqlalchemy import Column, BigInteger, String, Integer, Text, DateTime, SmallInteger

from app.models.db.base import Base, TenantMixin, TimestampMixin


class BioAiWorkflowDefinition(Base, TenantMixin, TimestampMixin):
    __tablename__ = "bio_ai_workflow_definition"

    id = Column(String(36), primary_key=True)
    name = Column(String(100), nullable=False)
    description = Column(String(500), nullable=True)
    nodes_json = Column(Text, nullable=True)
    edges_json = Column(Text, nullable=True)
    input_schema_json = Column(Text, nullable=True)
    output_schema_json = Column(Text, nullable=True)
    status = Column(String(16), nullable=False, default="draft")
    version = Column(Integer, nullable=False, default=1)
    execution_count = Column(Integer, nullable=False, default=0)
    success_count = Column(Integer, nullable=False, default=0)
