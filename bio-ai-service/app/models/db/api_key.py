"""ORM model for bio_ai_api_key table."""

from sqlalchemy import Column, Integer, String, DateTime, Text

from app.models.db.base import Base, TenantMixin, TimestampMixin


class BioAiApiKey(Base, TenantMixin, TimestampMixin):
    __tablename__ = "bio_ai_api_key"

    id = Column(Integer, primary_key=True, autoincrement=True)
    provider = Column(String(64), nullable=False)
    name = Column(String(128), nullable=False)
    api_key = Column(String(512), nullable=False)
    base_url = Column(String(256), nullable=True)
    status = Column(String(16), nullable=False, default="active", server_default="active")
    available_models = Column(Text, nullable=True)
    last_verified_at = Column(DateTime, nullable=True)
