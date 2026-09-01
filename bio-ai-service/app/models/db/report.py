"""ORM model for bio_ai_report table (Phase 1.8)."""

from sqlalchemy import Column, BigInteger, String, Text, DateTime, SmallInteger

from app.models.db.base import Base, TenantMixin


class BioAiReport(Base, TenantMixin):
    __tablename__ = "bio_ai_report"

    id = Column(String(36), primary_key=True)
    user_id = Column(BigInteger, nullable=True)
    title = Column(String(256), nullable=False)
    analysis_type = Column(String(64), nullable=True)
    status = Column(String(16), nullable=False, default="pending")
    output_format = Column(String(16), nullable=True)
    request_json = Column(Text, nullable=True)
    result_json = Column(Text, nullable=True)
    html_content = Column(Text, nullable=True)
    file_path = Column(String(1024), nullable=True)
    error_message = Column(Text, nullable=True)
    create_time = Column(DateTime, nullable=True)
    completed_at = Column(DateTime, nullable=True)
    deleted = Column(SmallInteger, nullable=False, default=0, server_default="0")
