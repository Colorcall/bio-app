"""ORM model for bio_ai_wiki_page table."""

from sqlalchemy import Column, BigInteger, String, Integer, Text, DateTime, SmallInteger, Float, Index

from app.models.db.base import Base, TenantMixin, TimestampMixin


class BioAiWikiPage(Base, TenantMixin, TimestampMixin):
    __tablename__ = "bio_ai_wiki_page"

    id = Column(BigInteger, primary_key=True, autoincrement=True)
    slug = Column(String(512), nullable=False, comment="URL-friendly unique key within tenant")
    title = Column(String(512), nullable=False)
    content = Column(Text, nullable=True, comment="Markdown body of the wiki page")
    summary = Column(Text, nullable=True, comment="AI-generated short summary")
    category = Column(String(64), nullable=True, comment="species|habitat|policy|research|concept")
    tags_json = Column(Text, nullable=True, comment="JSON array of tag strings")
    frontmatter_json = Column(Text, nullable=True, comment="JSON YAML-like metadata block")
    source_type = Column(String(64), nullable=True, comment="document|analysis|manual|url")
    source_id = Column(String(36), nullable=True, comment="FK to knowledge doc / analysis result id")
    quality_score = Column(Integer, nullable=True, comment="0-100 quality score from lint")
    view_count = Column(Integer, nullable=False, default=0)
    version = Column(Integer, nullable=False, default=1)
    status = Column(String(16), nullable=False, default="active", comment="active|stale|archived")
    created_by = Column(BigInteger, nullable=True)
    last_refreshed_at = Column(DateTime, nullable=True, comment="Last AI refresh timestamp")
    community_id = Column(Integer, nullable=True, comment="Louvain/Leiden cluster id")
    pagerank = Column(Float, nullable=True, comment="Normalized 0..1 PageRank")
    degree = Column(Integer, nullable=True, default=0, comment="Total degree in page graph")

    __table_args__ = (
        Index("idx_wiki_page_tenant_slug", "tenant_id", "slug", unique=True),
        Index("idx_wiki_page_tenant_category", "tenant_id", "category"),
        Index("idx_wiki_page_tenant_status", "tenant_id", "status"),
    )
