"""ORM model for bio_ai_datasource table."""

from sqlalchemy import Column, BigInteger, String, Integer, Text, DateTime

from app.models.db.base import Base, TenantMixin, TimestampMixin


class BioAiDatasource(Base, TenantMixin, TimestampMixin):
    __tablename__ = "bio_ai_datasource"

    id = Column(String(36), primary_key=True)
    name = Column(String(256), nullable=False)
    type = Column(String(32), nullable=False)
    host = Column(String(256), nullable=False)
    port = Column(Integer, nullable=False)
    database_name = Column(String(256), nullable=False)
    username = Column(String(128), nullable=False)
    password = Column(String(512), nullable=True)
    description = Column(Text, nullable=True)
    status = Column(String(16), nullable=False, default="disconnected")
    table_count = Column(Integer, nullable=False, default=0)
    last_connected_at = Column(DateTime, nullable=True)
