"""ORM model for bio_ai_conversation table."""

from sqlalchemy import Column, BigInteger, String, Integer

from app.models.db.base import Base, TenantMixin, TimestampMixin


class BioAiConversation(Base, TenantMixin, TimestampMixin):
    __tablename__ = "bio_ai_conversation"

    id = Column(String(36), primary_key=True)
    user_id = Column(BigInteger, nullable=True)
    title = Column(String(256), nullable=False, default="新对话")
    knowledge_base_id = Column(String(36), nullable=True)
    message_count = Column(Integer, nullable=False, default=0)
