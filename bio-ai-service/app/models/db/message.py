"""ORM model for bio_ai_message table."""

from datetime import datetime

from sqlalchemy import Column, BigInteger, Integer, String, Text, DateTime, SmallInteger

from app.models.db.base import Base


class BioAiMessage(Base):
    __tablename__ = "bio_ai_message"

    id = Column(Integer, primary_key=True, autoincrement=True)
    tenant_id = Column(BigInteger, nullable=False, index=True)
    conversation_id = Column(String(36), nullable=False, index=True)
    role = Column(String(16), nullable=False)
    content = Column(Text, nullable=False)
    metadata_json = Column("metadata", Text, nullable=True)
    create_time = Column(DateTime, nullable=True, default=datetime.now)
    deleted = Column(SmallInteger, nullable=False, default=0, server_default="0")
