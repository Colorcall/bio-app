"""ORM model for bio_ai_wiki_link table."""

from sqlalchemy import Column, BigInteger, String, Float, Index

from app.models.db.base import Base, TenantMixin, TimestampMixin


class BioAiWikiLink(Base, TenantMixin, TimestampMixin):
    __tablename__ = "bio_ai_wiki_link"

    id = Column(BigInteger, primary_key=True, autoincrement=True)
    from_page_id = Column(BigInteger, nullable=False, comment="Source wiki page id")
    to_page_id = Column(BigInteger, nullable=False, comment="Target wiki page id")
    relation_type = Column(String(64), nullable=False, default="related", comment="related|parent|see_also|contradicts")
    confidence = Column(Float, nullable=True, comment="AI confidence score 0.0-1.0")
    source = Column(String(64), nullable=True, comment="manual|llm|graph_builder|auto")
    confidence_label = Column(String(16), nullable=True, comment="EXTRACTED|INFERRED|AMBIGUOUS")
    evidence = Column(String(512), nullable=True, comment="Snippet supporting the relation")

    __table_args__ = (
        Index("idx_wiki_link_tenant_from", "tenant_id", "from_page_id"),
        Index("idx_wiki_link_tenant_to", "tenant_id", "to_page_id"),
        Index("idx_wiki_link_pair", "tenant_id", "from_page_id", "to_page_id", unique=True),
    )
