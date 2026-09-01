"""ORM model for bio_ai_model_config table."""

from sqlalchemy import Column, String, SmallInteger, Float, Integer, Text

from app.models.db.base import Base, TenantMixin, TimestampMixin


class BioAiModelConfig(Base, TenantMixin, TimestampMixin):
    __tablename__ = "bio_ai_model_config"

    id = Column(Integer, primary_key=True, autoincrement=True)
    model_id = Column(String(128), nullable=False)
    enabled = Column(SmallInteger, nullable=False, default=1)
    priority = Column(Integer, nullable=False, default=0)
    temperature = Column(Float, nullable=True, default=0.7)
    max_tokens = Column(Integer, nullable=True, default=4096)
    config_json = Column(Text, nullable=True)
