"""ORM model for bio_ai_wiki_usage_log table (Phase 5)."""

from datetime import datetime

from sqlalchemy import Column, BigInteger, String, Integer, DateTime, Numeric, Index

from app.models.db.base import Base


class BioAiWikiUsageLog(Base):
    __tablename__ = "bio_ai_wiki_usage_log"

    id = Column(BigInteger, primary_key=True, autoincrement=True)
    tenant_id = Column(BigInteger, nullable=False)
    feature = Column(String(32), nullable=False, comment="chat|analysis|report|search")
    query = Column(String(1024), nullable=False, default="")
    page_ids = Column(String(512), nullable=True, comment="Comma-separated page_ids")
    page_count = Column(Integer, nullable=False, default=0)
    top_score = Column(Numeric(6, 4), nullable=True)
    match_type = Column(String(16), nullable=True)
    user_id = Column(BigInteger, nullable=True)
    create_time = Column(DateTime, nullable=False, default=datetime.now)

    __table_args__ = (
        Index("idx_wul_tenant_time", "tenant_id", "create_time"),
        Index("idx_wul_tenant_feature", "tenant_id", "feature"),
    )
