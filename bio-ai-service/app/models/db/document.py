"""ORM model for bio_ai_document table."""

from sqlalchemy import Column, BigInteger, String, Integer, Text, DateTime

from app.models.db.base import Base, TenantMixin


class BioAiDocument(Base, TenantMixin):
    __tablename__ = "bio_ai_document"

    id = Column(String(36), primary_key=True)
    knowledge_base_id = Column(String(36), nullable=False, index=True)
    filename = Column(String(512), nullable=False)
    file_type = Column(String(32), nullable=False)
    file_size = Column(BigInteger, nullable=False, default=0)
    file_path = Column(String(1024), nullable=True)
    status = Column(String(16), nullable=False, default="pending")
    chunk_count = Column(Integer, nullable=False, default=0)
    error_message = Column(Text, nullable=True)
    created_by = Column(BigInteger, nullable=True)
    create_time = Column(DateTime, nullable=True)
    processed_at = Column(DateTime, nullable=True)
