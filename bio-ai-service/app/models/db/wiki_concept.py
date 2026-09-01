"""ORM models for wiki knowledge-graph (graphify-inspired)."""

from sqlalchemy import Column, BigInteger, Integer, String, Text, Float, Index

from app.models.db.base import Base, TenantMixin, TimestampMixin


class BioAiWikiConcept(Base, TenantMixin, TimestampMixin):
    """A concept / entity node extracted from one or more wiki pages."""

    __tablename__ = "bio_ai_wiki_concept"

    id = Column(BigInteger, primary_key=True, autoincrement=True)
    name = Column(String(256), nullable=False, comment="Canonical display name")
    normalized_name = Column(String(256), nullable=False, comment="Dedup key (lower/trim)")
    concept_type = Column(String(64), nullable=False, default="concept",
                          comment="species|law|organization|location|concept|person|event")
    aliases_json = Column(Text, nullable=True, comment="JSON array of alias strings")
    description = Column(Text, nullable=True)
    community_id = Column(Integer, nullable=True)
    degree = Column(Integer, nullable=True, default=0)
    pagerank = Column(Float, nullable=True)
    confidence = Column(Float, nullable=True)

    __table_args__ = (
        Index("uk_concept_tenant_norm", "tenant_id", "normalized_name", unique=True),
        Index("idx_concept_tenant_type", "tenant_id", "concept_type"),
        Index("idx_concept_tenant_community", "tenant_id", "community_id"),
    )


class BioAiWikiConceptLink(Base, TenantMixin, TimestampMixin):
    """Association: a page mentions/defines/cites a concept."""

    __tablename__ = "bio_ai_wiki_concept_link"

    id = Column(BigInteger, primary_key=True, autoincrement=True)
    page_id = Column(BigInteger, nullable=False)
    concept_id = Column(BigInteger, nullable=False)
    relation = Column(String(64), nullable=False, default="mentions",
                      comment="mentions|defines|cites|subject_of")
    confidence = Column(String(16), nullable=False, default="EXTRACTED",
                        comment="EXTRACTED|INFERRED|AMBIGUOUS (graphify convention)")
    weight = Column(Float, nullable=True, default=1.0)
    evidence = Column(String(512), nullable=True)

    __table_args__ = (
        Index("uk_pclink_tenant_pair", "tenant_id", "page_id", "concept_id", "relation", unique=True),
        Index("idx_pclink_tenant_page", "tenant_id", "page_id"),
        Index("idx_pclink_tenant_concept", "tenant_id", "concept_id"),
    )
