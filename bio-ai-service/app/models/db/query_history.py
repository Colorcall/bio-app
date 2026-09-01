"""ORM model for bio_ai_query_history table."""

from sqlalchemy import Column, BigInteger, String, Integer, Text, DateTime, SmallInteger

from app.models.db.base import Base, TenantMixin


class BioAiQueryHistory(Base, TenantMixin):
    __tablename__ = "bio_ai_query_history"

    id = Column(Integer, primary_key=True, autoincrement=True)
    user_id = Column(BigInteger, nullable=True)
    datasource_id = Column(String(36), nullable=True)
    natural_query = Column(Text, nullable=False)
    generated_sql = Column(Text, nullable=True)
    execution_result = Column(Text, nullable=True)
    row_count = Column(Integer, nullable=True)
    execution_time_ms = Column(Integer, nullable=True)
    status = Column(String(16), nullable=False, default="success")
    error_message = Column(Text, nullable=True)
    feedback = Column(SmallInteger, nullable=True)
    create_time = Column(DateTime, nullable=True)
