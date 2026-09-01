"""ORM model for bio_ai_audit_log table."""

from sqlalchemy import Column, BigInteger, String, Integer, Text, DateTime, SmallInteger

from app.models.db.base import Base


class BioAiAuditLog(Base):
    __tablename__ = "bio_ai_audit_log"

    id = Column(String(32), primary_key=True)
    tenant_id = Column(BigInteger, nullable=False, index=True)
    user_id = Column(BigInteger, nullable=False)
    action = Column(String(64), nullable=False)
    status = Column(String(16), nullable=False)
    resource = Column(String(128), nullable=True)
    request_summary = Column(String(200), nullable=True)
    response_time_ms = Column(Integer, nullable=False, default=0)
    row_count = Column(Integer, nullable=True)
    error_message = Column(String(500), nullable=True)
    metadata_json = Column(Text, nullable=True)
    create_time = Column(DateTime, nullable=True)
    deleted = Column(SmallInteger, nullable=False, default=0, server_default="0")
