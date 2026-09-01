"""ORM model for bio_ai_knowledge_base table."""

from sqlalchemy import Column, BigInteger, String, Integer, Text

from app.models.db.base import Base, TenantMixin, TimestampMixin


class BioAiKnowledgeBase(Base, TenantMixin, TimestampMixin):
    __tablename__ = "bio_ai_knowledge_base"

    id = Column(String(36), primary_key=True)
    name = Column(String(256), nullable=False)
    description = Column(Text, nullable=True)
    document_count = Column(Integer, nullable=False, default=0)
    chunk_count = Column(Integer, nullable=False, default=0)
    created_by = Column(BigInteger, nullable=True)
