"""
Wiki Pydantic schemas — request / response contracts for the wiki API layer.
"""

from datetime import datetime
from enum import Enum
from typing import Any, Dict, List, Optional

from pydantic import BaseModel, Field


# ====== Enums ======

class WikiCategory(str, Enum):
    SPECIES = "species"
    HABITAT = "habitat"
    POLICY = "policy"
    RESEARCH = "research"
    CONCEPT = "concept"


class WikiPageStatus(str, Enum):
    ACTIVE = "active"
    STALE = "stale"
    ARCHIVED = "archived"


class WikiSourceType(str, Enum):
    URL = "url"
    FILE = "file"
    DOCUMENT = "document"
    ANALYSIS = "analysis"
    MANUAL = "manual"


class WikiRelationType(str, Enum):
    RELATED = "related"
    PARENT = "parent"
    SEE_ALSO = "see_also"
    CONTRADICTS = "contradicts"


class WikiOperation(str, Enum):
    INGEST = "ingest"
    UPDATE = "update"
    DELETE = "delete"
    LINT = "lint"
    REFRESH = "refresh"
    PROMOTE = "promote"


# ====== Request Models ======

class WikiIngestRequest(BaseModel):
    """Request to ingest a knowledge document into wiki pages."""
    source_id: str = Field(..., description="Knowledge document or analysis result ID")
    source_type: WikiSourceType = Field(WikiSourceType.DOCUMENT, description="Type of source")
    category: Optional[WikiCategory] = Field(None, description="Default category for generated pages")
    max_pages: int = Field(5, ge=1, le=20, description="Max pages to generate from this source")
    title: Optional[str] = Field(None, max_length=512, description="Custom title for generated wiki pages (optional)")
    content: Optional[str] = Field(None, description="Direct content to ingest (for file uploads)")


class WikiIngestUrlRequest(BaseModel):
    """Request to ingest content from a URL."""
    url: str = Field(..., min_length=1, description="URL to fetch and ingest")
    category: Optional[WikiCategory] = Field(None)
    max_pages: int = Field(3, ge=1, le=10)


class WikiBatchIngestRequest(BaseModel):
    """Request to ingest multiple sources at once."""
    items: List[WikiIngestRequest] = Field(..., min_length=1, max_length=50)


class WikiQueryRequest(BaseModel):
    """Request to query the wiki for answers."""
    question: str = Field(..., min_length=1, max_length=2000, description="Natural language question")
    category: Optional[WikiCategory] = Field(None, description="Narrow search to a category")
    max_pages: int = Field(5, ge=1, le=20, description="Max wiki pages to consult")
    include_sources: bool = Field(True, description="Include source references in answer")


class WikiPageUpdateRequest(BaseModel):
    """Request to manually update a wiki page."""
    title: Optional[str] = Field(None, max_length=512)
    content: Optional[str] = None
    summary: Optional[str] = None
    category: Optional[WikiCategory] = None
    tags: Optional[List[str]] = None
    status: Optional[WikiPageStatus] = None
    slug: Optional[str] = Field(None, max_length=512)


class WikiPageListRequest(BaseModel):
    """Query parameters for listing wiki pages."""
    category: Optional[WikiCategory] = None
    status: Optional[WikiPageStatus] = None
    keyword: Optional[str] = Field(None, max_length=200)
    page: int = Field(1, ge=1)
    page_size: int = Field(20, ge=1, le=100)


class WikiLintRequest(BaseModel):
    """Request to run wiki maintenance / lint."""
    fix: bool = Field(False, description="Auto-fix issues found")
    scope: Optional[str] = Field(None, description="all|stale|orphan|quality")


# ====== Response Models ======

class WikiPageSummary(BaseModel):
    """Lightweight page info for lists."""
    id: int
    slug: str
    title: str
    summary: Optional[str] = None
    category: Optional[str] = None
    status: str = "active"
    quality_score: Optional[int] = None
    view_count: int = 0
    version: int = 1
    tags: Optional[List[str]] = None
    created_at: Optional[datetime] = None
    updated_at: Optional[datetime] = None
    # Source info
    source_type: Optional[str] = None
    source_id: Optional[str] = None
    # Link counts
    outgoing_links: int = 0
    incoming_links: int = 0


class WikiPageDetail(WikiPageSummary):
    """Full page info including content."""
    content: Optional[str] = None
    frontmatter: Optional[Dict[str, Any]] = None
    created_by: Optional[int] = None
    last_refreshed_at: Optional[datetime] = None
    related_pages: List[WikiPageSummary] = []


class WikiLinkInfo(BaseModel):
    """Link between two wiki pages."""
    id: int
    from_page_id: int
    to_page_id: int
    relation_type: str = "related"
    confidence: Optional[float] = None
    created_at: Optional[datetime] = None


class WikiGraphNode(BaseModel):
    """Node in the wiki page graph."""
    id: int
    slug: str
    title: str
    category: Optional[str] = None
    status: str = "active"


class WikiGraphEdge(BaseModel):
    """Edge in the wiki page graph."""
    source: int
    target: int
    relation_type: str = "related"
    confidence: Optional[float] = None


class WikiGraphResponse(BaseModel):
    """Graph of wiki pages and their links."""
    nodes: List[WikiGraphNode] = []
    edges: List[WikiGraphEdge] = []


class WikiIngestResponse(BaseModel):
    """Result of a wiki ingest operation."""
    pages_created: int = 0
    pages_updated: int = 0
    page_ids: List[int] = []
    job_id: Optional[str] = None
    message: str = ""


class WikiQueryResponse(BaseModel):
    """Answer generated from wiki knowledge."""
    answer: str
    sources: List[WikiPageSummary] = []
    follow_ups: List[str] = []


class WikiLintIssue(BaseModel):
    """A single lint issue found."""
    page_id: Optional[int] = None
    slug: Optional[str] = None
    issue_type: str  # stale|orphan|low_quality|broken_link|duplicate
    description: str
    severity: str = "warning"  # info|warning|error
    auto_fixable: bool = False
    fixed: bool = False


class WikiLintResponse(BaseModel):
    """Result of a wiki lint / maintenance run."""
    total_issues: int = 0
    fixed_count: int = 0
    issues: List[WikiLintIssue] = []


class WikiStatsResponse(BaseModel):
    """Wiki statistics."""
    total_pages: int = 0
    active_pages: int = 0
    stale_pages: int = 0
    link_count: int = 0
    categories: Dict[str, int] = {}


# ====== Search ======

class WikiSearchRequest(BaseModel):
    """Request for hybrid (vector + keyword) wiki search."""
    query: str = Field(..., min_length=1, max_length=1000)
    top_k: int = Field(5, ge=1, le=50)
    category: Optional[WikiCategory] = None
    status: Optional[WikiPageStatus] = Field(WikiPageStatus.ACTIVE)
    min_score: float = Field(0.0, ge=0.0, le=1.0)


class WikiSearchHitSchema(BaseModel):
    """A single wiki search hit."""
    page_id: int
    title: str
    slug: str
    summary: Optional[str] = None
    category: Optional[str] = None
    score: float
    match_type: str  # vector | keyword | hybrid


class WikiSearchResponse(BaseModel):
    """Wiki search results."""
    query: str
    total: int = 0
    results: List[WikiSearchHitSchema] = []
