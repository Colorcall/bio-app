"""ORM model for bio_ai_analysis_result table."""

from datetime import datetime

from sqlalchemy import Column, BigInteger, Integer, String, Text, DateTime

from app.models.db.base import Base, TenantMixin


class BioAiAnalysisResult(Base, TenantMixin):
    __tablename__ = "bio_ai_analysis_result"

    id = Column(String(36), primary_key=True)
    user_id = Column(BigInteger, nullable=True)
    datasource_id = Column(String(64), nullable=True)
    question = Column(Text, nullable=False)
    title = Column(String(256), nullable=True)
    sql_text = Column(Text, nullable=True)
    data_json = Column(Text, nullable=True)
    viz_json = Column(Text, nullable=True)
    semantic_json = Column(Text, nullable=True)
    sql_plan_json = Column(Text, nullable=True)
    insights_json = Column(Text, nullable=True)
    followups_json = Column(Text, nullable=True)
    report_draft = Column(Text, nullable=True)
    skill_name = Column(String(128), nullable=True)
    row_count = Column(Integer, nullable=True)
    latency_ms = Column(Integer, nullable=True)
    model_name = Column(String(64), nullable=True)
    status = Column(String(16), nullable=False, default="completed")
    create_time = Column(DateTime, nullable=False, default=datetime.now)
    # Phase 1: Iterative analysis versioning
    parent_id = Column(String(36), nullable=True)
    version = Column(Integer, nullable=False, default=1)
    refinement_notes = Column(Text, nullable=True)
    analysis_thread_id = Column(String(36), nullable=True)
    # Phase 1: Natural language enhancement
    custom_context = Column(Text, nullable=True)
    output_style = Column(String(16), nullable=True, default="detailed")
    # Phase 1: User-defined concepts
    custom_concepts_json = Column(Text, nullable=True)
    # Soft delete flag
    deleted = Column(Integer, nullable=False, default=0)
