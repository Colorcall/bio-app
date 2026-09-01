"""ORM model for bio_ai_job table."""

from sqlalchemy import Column, BigInteger, String, Integer, Text, DateTime, SmallInteger

from app.models.db.base import Base, TimestampMixin


class BioAiJob(Base, TimestampMixin):
    __tablename__ = "bio_ai_job"

    id = Column(String(36), primary_key=True)
    tenant_id = Column(BigInteger, nullable=False, index=True)
    type = Column(String(64), nullable=False)
    status = Column(String(16), nullable=False, default="pending")
    progress = Column(Integer, nullable=False, default=0)
    payload = Column(Text, nullable=True)
    result = Column(Text, nullable=True)
    error = Column(String(500), nullable=True)
    created_by = Column(BigInteger, nullable=True)
    idempotency_key = Column(String(128), nullable=True, unique=True)
    deleted = Column(SmallInteger, nullable=False, default=0, server_default="0")
