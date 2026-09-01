# Bio-AI Wiki Module Development Plan (Python/FastAPI)

## 1. Executive Summary

### Architecture Decision
Wiki Module will be implemented as a **Python sub-module within bio-ai-service** (FastAPI), NOT as a separate Java module. This provides:

- **Seamless RAG Integration**: Direct access to existing Qdrant vector store
- **LLM Proximity**: Close integration with Model Gateway and analysis services
- **Simpler Data Flow**: Analysis results and reports can directly use wiki knowledge
- **Unified Tech Stack**: Single Python codebase for all AI services

### Codebase Alignment Review

After reviewing `bio-ai-service`, the wiki design should follow the **existing service patterns** instead of introducing a parallel architecture:

- **API layer** should follow `app/api/v1/*.py` with `CommonResult`, `get_current_user`, and router registration in `app.main`
- **Business logic** should live under `app/services/` and optionally `app/wiki/` as an internal domain package
- **Persistence** should use the current `app.models.db.*` + `app.repositories.*` pattern built on `BaseRepository`
- **Tenant isolation** must follow `TenantContext` and `tenant_id` columns on all persisted records
- **Background processing** should reuse the existing `JobQueue` instead of introducing a separate async processing mechanism
- **Source ingestion** should reuse the current knowledge-base document pipeline wherever possible, rather than creating a second unrelated upload channel

### Key Value Propositions
- **Compounding Knowledge**: Pre-synthesized wiki pages vs. raw chunks
- **Rich Cross-References**: Linked knowledge graph between species, habitats, policies
- **Enhanced Analysis**: AI uses wiki context for deeper data interpretation
- **Better Reports**: Pre-written narratives with citations
- **AI-Maintained**: Auto-ingest, auto-link, auto-lint

---

## 2. Architecture Overview

### Module Location
```
bio-ai-service/
├── app/
│   ├── api/                    # Existing
│   ├── services/               # Existing service layer
│   ├── rag/                    # Existing RAG
│   │   ├── retriever.py
│   │   ├── chain.py
│   │   └── reranker.py
│   ├── wiki/                   # NEW internal wiki domain package
│   │   ├── __init__.py
│   │   ├── schemas.py          # Pydantic request/response models
│   │   ├── ingest.py           # Ingest pipeline
│   │   ├── query.py            # Query engine
│   │   ├── maintenance.py      # Lint/update
│   │   ├── llm_processor.py    # LLM integration
│   │   └── constants.py        # prompts/config constants
│   ├── services/
│   │   ├── analysis_service.py
│   │   ├── knowledge_service.py
│   │   ├── report_service.py   # Optional future extraction if report logic is later split out
│   │   └── wiki_service.py     # NEW façade service matching existing style
│   ├── repositories/
│   │   └── wiki_repo.py        # NEW repository following BaseRepository
│   ├── models/db/
│   │   ├── knowledge_base.py   # Existing
│   │   ├── report.py           # Existing
│   │   ├── wiki_page.py        # NEW
│   │   ├── wiki_link.py        # NEW
│   │   └── wiki_operation_log.py # NEW
│   └── api/v1/
│       └── wiki.py             # NEW FastAPI router
└── ...
```

### Recommended Placement Strategy

To reduce coupling and keep the codebase consistent:

- Put **HTTP contracts** in `app/api/v1/wiki.py`
- Put the orchestration façade in `app/services/wiki_service.py`
- Put reusable wiki logic in `app/wiki/*`
- Put persistence in `app/models/db/wiki_*.py` and `app/repositories/wiki_repo.py`

This mirrors how `knowledge_service`, `analysis_service`, and `report_repo` are currently organized.

### System Integration

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                        BIO-AI SERVICE (Python/FastAPI)                        │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐    │
│  │                     API LAYER (FastAPI)                             │    │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │    │
│  │  │  /analysis/* │  │  /rag/*      │  │  /wiki/*     │  NEW         │    │
│  │  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘              │    │
│  └─────────┼────────────────┼────────────────┼──────────────────────┘    │
│            ↓                ↓                ↓                          │
│  ┌─────────────────────────────────────────────────────────────────────┐  │
│  │                    SERVICE LAYER                                     │  │
│  │                                                                      │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │  │
│  │  │  Analysis    │  │  RAG         │  │  Wiki        │  NEW         │  │
│  │  │  Service     │◄─┤  Retriever   │◄─┤  Service     │              │  │
│  │  │              │  │              │  │              │              │  │
│  │  │ • Uses wiki  │  │ • Vector     │  │ • Ingest     │              │  │
│  │  │   context    │  │   search     │  │ • Query      │              │  │
│  │  │ • Cites wiki │  │ • Embeddings │  │ • Maintain   │              │  │
│  │  │   pages      │  │              │  │              │              │  │
│  │  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘              │  │
│  │         │                 │                 │                       │  │
│  │         └─────────────────┴─────────────────┘                       │  │
│  │                           ↓                                         │  │
│  │                  ┌────────────────┐                                  │  │
│  │                  │  LLM Gateway   │                                  │  │
│  │                  │  (Shared)      │                                  │  │
│  │                  └────────────────┘                                  │  │
│  └─────────────────────────────────────────────────────────────────────┘  │
│                                                                           │
│  ┌─────────────────────────────────────────────────────────────────────┐  │
│  │                    DATA LAYER                                      │  │
│  │                                                                      │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │  │
│  │  │  MySQL       │  │  Qdrant      │  │  File Store  │              │  │
│  │  │              │  │  (Vectors)   │  │  (Raw docs)  │              │  │
│  │  │ • wiki_pages │  │  • Chunks    │  │              │              │  │
│  │  │ • wiki_links │  │  • Embeddings│  │              │              │  │
│  │  │ • sources    │  │              │  │              │              │  │
│  │  └──────────────┘  └──────────────┘  └──────────────┘              │  │
│  └─────────────────────────────────────────────────────────────────────┘  │
│                                                                           │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Data Flow

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         UNIFIED DATA FLOW                                │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  1. DOCUMENT UPLOAD                                                      │
│  ┌──────────────┐      Existing Knowledge Upload API                     │
│  │   Document   │ ────────────────────────────────────────────────────► │
│  └──────────────┘                                                       │
│                              ↓                                          │
│  ┌─────────────────────────────────────────────────────────────────┐    │
│  │         EXISTING KNOWLEDGE INGEST + OPTIONAL WIKI PIPELINE       │    │
│  │                                                                  │    │
│  │  │  /knowledge-bases/{kb_id}/documents                         │    │
│  │  │         + process_document / async job                      │    │
│  │  └─────────────────────┬─────────────────────┬────────────────┘    │
│  │                        │                     │                     │
│  │  ┌─────────────────────┘    ┌────────────────▼──────┐            │    │
│  │  │    RAG Ingest            │    Wiki Ingest        │            │    │
│  │  │                     │    │                     │            │    │
│  │  │ • Chunk document    │    │ • AI reads full doc │            │    │
│  │  │ • Generate vectors  │    │ • Extract entities  │            │    │
│  │  │ • Store in Qdrant   │    │ • Create pages      │            │    │
│  │  │                     │    │ • Link pages        │            │    │
│  │  └──────────┬──────────┘    └──────────┬──────────┘            │    │
│  │             ↓                            ↓                     │    │
│  │     ┌──────────────┐            ┌──────────────┐                │    │
│  │     │   Qdrant     │            │    MySQL     │                │    │
│  │     │  (vectors)   │            │  (pages)     │                │    │
│  │     └──────────────┘            └──────────────┘                │    │
│  └─────────────────────────────────────────────────────────────────┘    │
│                                                                         │
│  2. ANALYSIS WITH WIKI                                                  │
│  ┌──────────────┐                                                       │
│  │   Analysis   │                                                       │
│  │   Query      │ ──► AnalysisService.enrich_with_wiki()               │
│  │              │                                                       │
│  └──────┬───────┘                                                       │
│         ↓                                                               │
│  ┌─────────────────────────────────────────────────────────────────┐    │
│  │              HYBRID KNOWLEDGE RETRIEVAL                          │    │
│  │                                                                  │    │
│  │  ┌──────────────────┐         ┌──────────────────┐                │    │
│  │  │   RAG Query      │         │   Wiki Query     │                │    │
│  │  │                  │         │                  │                │    │
│  │  │ "Giant Panda     │         │ "Giant Panda     │                │    │
│  │  │  population"     │         │  conservation"   │                │    │
│  │  │                  │         │                  │                │    │
│  │  │ Returns:         │         │ Returns:         │                │    │
│  │  │ • "1,864 (2024)" │         │ • Species page   │                │    │
│  │  │ • "+17%"         │         │ • History        │                │    │
│  │  │ • Source refs    │         │ • Related pages  │                │    │
│  │  └────────┬─────────┘         └────────┬─────────┘                │    │
│  │           │                            │                          │    │
│  │           └────────────┬───────────────┘                          │    │
│  │                        ↓                                           │    │
│  │              ┌─────────────────┐                                   │    │
│  │              │  LLM Synthesis  │                                   │    │
│  │              │                 │                                   │    │
│  │              │ Facts + Context │                                   │    │
│  │              │ → Rich Analysis │                                   │    │
│  │              └─────────────────┘                                   │    │
│  └─────────────────────────────────────────────────────────────────┘    │
│                                                                         │
│  3. REPORT GENERATION                                                   │
│  ┌──────────────┐                                                       │
│  │    Report    │                                                       │
│  │    Request   │ ──► Existing report generation + wiki augmentation   │
│  └──────┬───────┘                                                       │
│         ↓                                                               │
│  ┌─────────────────────────────────────────────────────────────────┐    │
│  │              WIKI-ENRICHED REPORT                               │    │
│  │                                                                  │    │
│  │  Section: "Species Overview"                                     │    │
│  │  ├── Source: Wiki page "Giant Panda"                             │    │
│  │  ├── Narrative: Pre-written species profile                     │    │
│  │  ├── Facts: RAG statistics (population, trends)                │    │
│  │  └── Citations: Both wiki pages and raw sources                │    │
│  │                                                                  │    │
│  │  Section: "Conservation Status"                                  │    │
│  │  ├── Source: Wiki page "CITES Policy"                            │    │
│  │  ├── Cross-ref: Links to "Giant Panda" page                     │    │
│  │  └── Historical context from wiki                               │    │
│  │                                                                  │    │
│  └─────────────────────────────────────────────────────────────────┘    │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 3. Module Structure

### File Layout
```
bio-ai-service/app/
├── api/v1/wiki.py               # New router, included in app.main
├── services/wiki_service.py     # Service façade matching existing style
├── wiki/
│   ├── __init__.py
│   ├── schemas.py               # Pydantic DTOs
│   ├── ingest.py                # Source -> wiki page pipeline
│   ├── query.py                 # Wiki retrieval / ranking / graph traversal
│   ├── maintenance.py           # lint / stale-page / refresh logic
│   ├── llm_processor.py         # ModelGateway-based prompts
│   ├── mapper.py                # row-to-schema conversions (optional)
│   └── constants.py
├── repositories/wiki_repo.py    # BaseRepository subclass
└── models/db/
    ├── wiki_page.py
    ├── wiki_link.py
    └── wiki_operation_log.py
```

### Design Principles

- **Do not duplicate** the existing `KnowledgeService` responsibilities for file storage, document upload, and chunk/vector indexing
- **Reuse** the existing `ModelGateway` instead of introducing a separate LLM abstraction
- **Prefer repository methods** over direct long-lived SQLAlchemy session management in service code
- **Keep the wiki additive**: it should enrich `analysis_service` and report generation, not replace the current RAG and report persistence flow

---

## 4. Data Models

### Persistence Strategy

The wiki module should **follow the existing ORM + repository pattern** used by:

- `app.models.db.knowledge_base.BioAiKnowledgeBase`
- `app.models.db.report.BioAiReport`
- `app.repositories.knowledge_repo.KnowledgeRepository`
- `app.repositories.report_repo.ReportRepository`

That means:

- New DB models should live in `app/models/db/`
- New CRUD/query methods should live in `app/repositories/wiki_repo.py`
- Tables should use the existing conventions: `tenant_id`, timestamps, and soft-delete where needed

### SQLAlchemy Models
```python
# app/models/db/wiki_page.py
from sqlalchemy import Column, BigInteger, String, Text, DateTime, JSON, Boolean, ForeignKey, Index, SmallInteger
from app.models.db.base import Base, TenantMixin

class BioAiWikiPage(Base, TenantMixin):
    """Compiled knowledge pages"""
    __tablename__ = "bio_ai_wiki_page"

    id = Column(String(36), primary_key=True)
    knowledge_base_id = Column(String(36), nullable=True, index=True)
    primary_document_id = Column(String(36), nullable=True, index=True)

    slug = Column(String(200), nullable=False, index=True)
    title = Column(String(200), nullable=False)
    category = Column(String(50), nullable=False, index=True)

    content_md = Column(Text, nullable=False)
    summary = Column(Text, nullable=True)
    outline_json = Column(Text, nullable=True)
    metadata_json = Column(Text, nullable=True)

    source_refs_json = Column(Text, nullable=True)
    tags_json = Column(Text, nullable=True)
    language = Column(String(10), default="zh-CN")

    view_count = Column(BigInteger, default=0)
    last_query_time = Column(DateTime)

    needs_update = Column(Boolean, default=False)
    last_lint_time = Column(DateTime)
    lint_issues_json = Column(Text, nullable=True)

    create_time = Column(DateTime, nullable=True)
    update_time = Column(DateTime, nullable=True)
    deleted = Column(SmallInteger, nullable=False, default=0, server_default="0")

    __table_args__ = (
        Index('ix_bio_ai_wiki_page_tenant_slug', 'tenant_id', 'slug', unique=True),
        Index('ix_bio_ai_wiki_page_tenant_category', 'tenant_id', 'category'),
    )


class BioAiWikiLink(Base, TenantMixin):
    """Cross-references between pages"""
    __tablename__ = "bio_ai_wiki_link"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    from_page_id = Column(String(36), nullable=False, index=True)
    to_page_id = Column(String(36), nullable=False, index=True)
    link_type = Column(String(20), default="reference")
    link_text = Column(String(200))
    create_time = Column(DateTime, nullable=True)
    deleted = Column(SmallInteger, nullable=False, default=0, server_default="0")

    __table_args__ = (
        Index('ix_bio_ai_wiki_link_unique', 'tenant_id', 'from_page_id', 'to_page_id', unique=True),
    )


class BioAiWikiOperationLog(Base, TenantMixin):
    """Audit trail for wiki operations"""
    __tablename__ = "bio_ai_wiki_operation_log"

    id = Column(BigInteger, primary_key=True, index=True, autoincrement=True)
    operation_type = Column(String(50), nullable=False)
    source_document_id = Column(String(36), nullable=True)
    page_id = Column(String(36), nullable=True)
    operation_params_json = Column(Text, nullable=True)
    operation_result_json = Column(Text, nullable=True)
    pages_affected_json = Column(Text, nullable=True)
    duration_ms = Column(BigInteger)
    tokens_used = Column(BigInteger)
    operator = Column(String(64))
    create_time = Column(DateTime, nullable=True)
```

### Source Reuse Strategy

The reviewed codebase already has a canonical source path:

- `KnowledgeService.upload_document(...)`
- `KnowledgeService.process_document(...)`
- persisted `bio_ai_document` metadata
- Qdrant chunk/vector indexing via existing knowledge flow

So the wiki should **reuse existing uploaded documents as its primary source layer** instead of creating a duplicate raw-source table. If extra wiki-specific source metadata is needed, store it as:

- a lightweight `bio_ai_wiki_source_ref` table, or
- JSON refs on wiki pages / operation logs

### Pydantic Schemas
```python
# app/wiki/schemas.py
from pydantic import BaseModel, Field
from typing import List, Optional, Dict, Any
from datetime import datetime

class WikiPageBase(BaseModel):
    slug: str = Field(..., description="URL-friendly identifier")
    title: str
    category: str = Field(..., description="species, habitat, policy, research, concept")
    content: Optional[str] = None
    summary: Optional[str] = None
    metadata: Optional[Dict[str, Any]] = None
    tags: List[str] = []
    language: str = "zh-CN"

class WikiPageCreate(WikiPageBase):
    source_ids: List[int] = []
    related_page_ids: List[int] = []

class WikiPageUpdate(BaseModel):
    title: Optional[str] = None
    content: Optional[str] = None
    summary: Optional[str] = None
    tags: Optional[List[str]] = None
    metadata: Optional[Dict[str, Any]] = None

class WikiPageInDB(WikiPageBase):
    id: int
    tenant_id: int
    source_id: Optional[int] = None
    source_ids: List[int] = []
    related_page_ids: List[int] = []
    view_count: int = 0
    last_query_time: Optional[datetime] = None
    created_time: datetime
    update_time: datetime

    class Config:
        from_attributes = True

class WikiPageSummary(BaseModel):
    """Lightweight page info for search results"""
    id: int
    slug: str
    title: str
    category: str
    summary: Optional[str] = None
    tags: List[str] = []

class WikiPageWithRelations(WikiPageInDB):
    """Full page with related pages"""
    related_pages: List[WikiPageSummary] = []
    incoming_links: List[WikiPageSummary] = []

# Ingest schemas
class WikiIngestRequest(BaseModel):
    knowledge_base_id: Optional[str] = None
    document_id: Optional[str] = None
    title: Optional[str] = Field(None, description="Optional override title")
    content: Optional[str] = None
    content_type: str = Field(default="text", description="pdf, docx, txt, md, html, analysis_result")
    category_hint: Optional[str] = Field(None, description="Suggested category")
    tags: List[str] = []
    file_url: Optional[str] = None  # For pre-uploaded files
    related_analysis_id: Optional[str] = None

class WikiIngestResponse(BaseModel):
    source_id: int
    created_page_ids: List[int]
    created_page_titles: List[str]
    process_status: str
    message: str

# Query schemas
class WikiQueryRequest(BaseModel):
    query: str = Field(..., description="Natural language query")
    categories: Optional[List[str]] = None
    tags: Optional[List[str]] = None
    include_rag: bool = True
    max_pages: int = 5
    generate_answer: bool = True

class WikiQueryResponse(BaseModel):
    query: str
    generated_answer: Optional[str] = None
    relevant_pages: List[WikiPageSummary]
    rag_facts: Optional[List[Dict[str, Any]]] = None  # From existing RAG
    suggested_queries: List[str] = []

# Graph schema
class WikiGraphNode(BaseModel):
    id: int
    slug: str
    title: str
    category: str

class WikiGraphEdge(BaseModel):
    from_id: int
    to_id: int
    type: str

class WikiGraph(BaseModel):
    nodes: List[WikiGraphNode]
    edges: List[WikiGraphEdge]
    center_node_id: int
```

---

## 5. API Endpoints

### FastAPI Router
```python
# app/api/v1/wiki.py
from fastapi import APIRouter, Depends, Query
from typing import List, Optional
from app.core.auth import get_current_user, TokenPayload
from app.core.response import CommonResult
from app.wiki.schemas import *
from app.services.wiki_service import get_wiki_service

router = APIRouter()

# ========== INGEST ENDPOINTS ==========

@router.post("/wiki/ingest", response_model=CommonResult[WikiIngestResponse])
async def ingest_document(
    request: WikiIngestRequest,
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    result = await service.ingest(request, tenant_id=user.tenant_id, user_id=user.user_id)
    return CommonResult.success(data=result)

@router.post("/wiki/ingest-url")
async def ingest_url(
    url: str,
    title: Optional[str] = None,
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    result = await service.ingest_url(url, title=title, tenant_id=user.tenant_id, user_id=user.user_id)
    return CommonResult.success(data=result)

@router.post("/wiki/batch-ingest")
async def batch_ingest(
    requests: List[WikiIngestRequest],
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    result = await service.batch_ingest(requests, tenant_id=user.tenant_id, user_id=user.user_id)
    return CommonResult.success(data=result)

@router.post("/wiki/reingest/{source_id}")
async def reingest(
    source_id: int,
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    result = await service.reingest(source_id, tenant_id=user.tenant_id, user_id=user.user_id)
    return CommonResult.success(data=result)

# ========== QUERY ENDPOINTS ==========

@router.post("/wiki/query", response_model=CommonResult[WikiQueryResponse])
async def query_wiki(
    request: WikiQueryRequest,
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    result = await service.query(request, tenant_id=user.tenant_id)
    return CommonResult.success(data=result)

@router.get("/wiki/pages", response_model=CommonResult[List[WikiPageSummary]])
async def search_pages(
    q: Optional[str] = Query(None, description="Search keyword"),
    category: Optional[str] = None,
    tags: Optional[List[str]] = Query(None),
    limit: int = Query(20, ge=1, le=100),
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    result = await service.search(q, category, tags, limit, tenant_id=user.tenant_id)
    return CommonResult.success(data=result)

@router.get("/wiki/pages/{page_id}", response_model=CommonResult[WikiPageWithRelations])
async def get_page(
    page_id: int,
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    result = await service.get_page_with_relations(page_id, tenant_id=user.tenant_id)
    return CommonResult.success(data=result)

@router.get("/wiki/pages/{page_id}/graph", response_model=CommonResult[WikiGraph])
async def get_page_graph(
    page_id: int,
    depth: int = Query(2, ge=1, le=3),
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    result = await service.get_graph(page_id, depth, tenant_id=user.tenant_id)
    return CommonResult.success(data=result)

@router.get("/wiki/pages/by-slug/{slug}", response_model=CommonResult[WikiPageWithRelations])
async def get_page_by_slug(
    slug: str,
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    result = await service.get_page_by_slug(slug, tenant_id=user.tenant_id)
    return CommonResult.success(data=result)

# ========== MAINTENANCE ENDPOINTS ==========

@router.post("/wiki/lint")
async def lint_wiki(
    fix: bool = Query(False, description="Auto-fix issues"),
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    result = await service.lint(fix, tenant_id=user.tenant_id)
    return CommonResult.success(data=result)

@router.put("/wiki/pages/{page_id}", response_model=CommonResult[bool])
async def update_page(
    page_id: int,
    update: WikiPageUpdate,
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    await service.update_page(page_id, update, tenant_id=user.tenant_id)
    return CommonResult.success(data=True)

@router.delete("/wiki/pages/{page_id}", response_model=CommonResult[bool])
async def delete_page(
    page_id: int,
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    await service.delete_page(page_id, tenant_id=user.tenant_id)
    return CommonResult.success(data=True)

@router.get("/wiki/stats")
async def get_stats(
    user: TokenPayload = Depends(get_current_user),
):
    service = get_wiki_service()
    result = await service.get_stats(tenant_id=user.tenant_id)
    return CommonResult.success(data=result)
```

---

## 6. Core Service Implementation

### Wiki Service
```python
# app/services/wiki_service.py
from typing import List, Optional
from app.wiki.schemas import *
from app.wiki.ingest import WikiIngestPipeline
from app.wiki.query import WikiQueryEngine
from app.wiki.maintenance import WikiMaintenance
from app.wiki.llm_processor import WikiLLMProcessor
from app.repositories.wiki_repo import WikiRepository
from app.repositories.knowledge_repo import KnowledgeRepository
from app.rag.retriever import get_retriever

class WikiService:
    """Core wiki orchestration service following existing service style"""

    def __init__(self):
        self.repo = WikiRepository()
        self.knowledge_repo = KnowledgeRepository()
        self.llm = WikiLLMProcessor()
        self.ingest_pipeline = WikiIngestPipeline(self.repo, self.knowledge_repo, self.llm)
        self.query_engine = WikiQueryEngine(self.repo)
        self.maintenance = WikiMaintenance(self.repo, self.llm)

    # ========== INGEST ==========

    async def ingest(
        self,
        request: WikiIngestRequest,
        tenant_id: int,
        user_id: Optional[int] = None,
    ) -> WikiIngestResponse:
        """Ingest wiki content from an existing document, ad-hoc text, or analysis result."""
        return await self.ingest_pipeline.process(request, tenant_id=tenant_id, user_id=user_id)

    async def ingest_url(self, url: str, title: Optional[str] = None, tenant_id: int = 1, user_id: Optional[int] = None):
        """Fetch and ingest content from URL"""
        # Use existing web loader or implement new one
        pass

    async def batch_ingest(self, requests: List[WikiIngestRequest], tenant_id: int, user_id: Optional[int] = None):
        """Process multiple documents"""
        results = []
        for request in requests:
            result = await self.ingest(request, tenant_id=tenant_id, user_id=user_id)
            results.append(result)
        return results

    # ========== QUERY ==========

    async def query(
        self,
        request: WikiQueryRequest,
        tenant_id: int,
    ) -> WikiQueryResponse:
        wiki_pages = self.query_engine.search_pages(
            tenant_id=tenant_id,
            query=request.query,
            categories=request.categories,
            tags=request.tags,
            limit=request.max_pages,
        )

        rag_facts = None
        if request.include_rag:
            rag_results = get_retriever().retrieve(
                query=request.query,
                knowledge_base_id=None,
                top_k=5,
                tenant_id=tenant_id,
            )
            rag_facts = [
                {"content": r.content, "source": r.source, "score": r.score, "method": r.retrieval_method}
                for r in rag_results
            ]

        answer = None
        if request.generate_answer:
            answer = await self.llm.generate_answer(
                tenant_id=tenant_id,
                query=request.query,
                wiki_pages=wiki_pages,
                rag_facts=rag_facts,
            )

        suggestions = await self.llm.suggest_queries(
            tenant_id=tenant_id,
            original_query=request.query,
            wiki_pages=wiki_pages,
        )

        return WikiQueryResponse(
            query=request.query,
            generated_answer=answer,
            relevant_pages=wiki_pages,
            rag_facts=rag_facts,
            suggested_queries=suggestions,
        )

    async def search(
        self,
        keyword: Optional[str],
        category: Optional[str],
        tags: Optional[List[str]],
        limit: int,
        tenant_id: int,
    ) -> List[WikiPageSummary]:
        """Full-text search pages"""
        return self.query_engine.search(
            tenant_id=tenant_id,
            keyword=keyword,
            category=category,
            tags=tags,
            limit=limit,
        )

    async def get_page_with_relations(self, page_id: int, tenant_id: int) -> WikiPageWithRelations:
        return self.query_engine.get_page_with_relations(page_id=page_id, tenant_id=tenant_id)

    async def get_graph(self, page_id: int, depth: int, tenant_id: int) -> WikiGraph:
        return self.query_engine.build_graph(page_id=page_id, depth=depth, tenant_id=tenant_id)

    async def get_page_by_slug(self, slug: str, tenant_id: int) -> WikiPageWithRelations:
        return self.query_engine.get_page_by_slug(slug=slug, tenant_id=tenant_id)

    # ========== MAINTENANCE ==========

    async def lint(self, fix: bool = False, tenant_id: int = 1):
        return await self.maintenance.lint(tenant_id=tenant_id, fix=fix)

    async def update_page(self, page_id: int, update: WikiPageUpdate, tenant_id: int):
        return self.repo.update_page(page_id=page_id, tenant_id=tenant_id, update=update.model_dump(exclude_none=True))

    async def delete_page(self, page_id: int, tenant_id: int):
        return self.repo.delete_page(page_id=page_id, tenant_id=tenant_id)

    async def get_stats(self, tenant_id: int):
        return self.repo.get_stats(tenant_id=tenant_id)
```

---

## 7. Integration with Existing Analysis and Report Flows

### Real Integration Points Identified in the Codebase

From the review, the most practical integration points are:

- `app/services/analysis_service.py`
- `app/api/v1/analysis.py`
- `app/repositories/report_repo.py`
- existing HTML report generation in `AnalysisService`
- existing RAG retrieval in `app/rag/retriever.py` and `app/rag/chain.py`

The wiki plan should enhance those flows instead of creating a separate parallel reporting stack.

### Enhanced Analysis Service
```python
# app/services/analysis_service.py (enhanced)

from app.services.wiki_service import get_wiki_service

class AnalysisService:
    def __init__(self):
        self.data_service = get_data_service()
        self.llm_manager = get_llm_manager()
        self.wiki_service = get_wiki_service()
        self.rag = get_retriever()

    async def execute_analysis(
        self,
        query: str,
        datasource_id: str,
        tenant_id: int,
    ) -> AnalysisResult:
        """Execute analysis with wiki enrichment"""

        # 1. Execute SQL and get raw data
        sql = await self.generate_sql(query, datasource_id)
        raw_data = await self.execute_sql(sql)

        # 2. Extract entities from data
        entities = self.extract_entities(raw_data)

        # 3. Query wiki for context using existing tenant-aware flow
        wiki_context = []
        for entity in entities[:5]:
            pages = await self.wiki_service.search(
                keyword=entity,
                category=None,
                tags=None,
                limit=3,
                tenant_id=tenant_id,
            )
            wiki_context.extend(pages)

        # 4. Query RAG for specific facts
        rag_facts = self.rag.retrieve(query, top_k=5)

        # 5. Generate enriched analysis
        analysis = await self.generate_analysis(
            query=query,
            data=raw_data,
            wiki_context=wiki_context,
            rag_facts=rag_facts,
        )

        # 6. Auto-create wiki page from analysis (optional)
        if analysis.is_significant:
            await self.create_analysis_wiki_page(analysis)

        return analysis

    async def generate_analysis(
        self,
        query: str,
        data: dict,
        wiki_context: List[WikiPageSummary],
        rag_facts: List[RetrievedContext],
    ) -> AnalysisResult:
        """Generate analysis with hybrid knowledge"""

        prompt = f"""
        Analyze the following biodiversity data query.

        QUERY: {query}

        DATA RESULTS:
        {json.dumps(data, ensure_ascii=False, indent=2)}

        BACKGROUND KNOWLEDGE (from Wiki):
        {self.format_wiki_context(wiki_context)}

        SPECIFIC FACTS (from RAG):
        {self.format_rag_facts(rag_facts)}

        Provide a comprehensive analysis that:
        1. Interprets the data in context of known species/habitats
        2. Identifies trends and patterns
        3. References relevant policies or research
        4. Suggests conservation implications
        5. Cites specific wiki pages and sources
        """

        response = await self.model_gateway.chat_completion(
            tenant_id=tenant_id,
            messages=[
                {"role": "system", "content": "You are a biodiversity data analyst."},
                {"role": "user", "content": prompt}
            ],
            task_type=TaskType.KNOWLEDGE_RETRIEVAL,
            temperature=0.3,
            max_tokens=2500,
        )

        return AnalysisResult(
            content=response.content,
            citations=[
                {"type": "wiki", "page_id": p.id, "title": p.title}
                for p in wiki_context
            ] + [
                {"type": "rag", "source": f.source}
                for f in rag_facts
            ]
        )
```

---

## 8. Integration with Report Service

### Enhanced Report Generation
```python
# app/services/analysis_service.py

from app.services.wiki_service import get_wiki_service
from app.core.model_gateway import ModelGateway
from app.core.model_router import TaskType

class ReportAugmentation:
    def __init__(self):
        self.wiki_service = get_wiki_service()
        self.model_gateway = ModelGateway()

    async def generate_report(
        self,
        title: str,
        topics: List[str],
        tenant_id: int,
    ):
        """Augment existing report generation with wiki sections and citations"""

        sections = []

        for topic in topics:
            # Query wiki for each topic
            wiki_result = await self.wiki_service.query(
                WikiQueryRequest(
                    query=topic,
                    max_pages=3,
                    generate_answer=True,
                ),
                tenant_id=tenant_id,
            )

            # Create section
            section = ReportSection(
                title=topic,
                content=wiki_result.generated_answer,
                citations=[
                    {"type": "wiki", "id": p.id, "title": p.title}
                    for p in wiki_result.relevant_pages
                ],
                related_topics=wiki_result.suggested_queries,
            )
            sections.append(section)

        # Generate executive summary using all wiki context
        summary = await self.generate_executive_summary(sections)

        # Compile final report
        report = Report(
            title=title,
            executive_summary=summary,
            sections=sections,
            generated_at=datetime.utcnow(),
        )

        return report

    async def generate_executive_summary(
        self,
        sections: List[ReportSection],
    ) -> str:
        """Synthesize executive summary from all sections"""

        context = "\n\n".join([
            f"## {s.title}\n{s.content}"
            for s in sections
        ])

        prompt = f"""
        Generate an executive summary for a biodiversity report.

        SECTION CONTENTS:
        {context}

        Provide:
        1. Key findings across all sections
        2. Critical conservation priorities
        3. Recommended actions
        4. Keep to 300-400 words
        """

        result = await self.model_gateway.chat_completion(
            tenant_id=tenant_id,
            messages=[
                {"role": "system", "content": "You write concise biodiversity report summaries."},
                {"role": "user", "content": prompt}
            ],
            task_type=TaskType.KNOWLEDGE_RETRIEVAL,
            temperature=0.3,
            max_tokens=1200,
        )
        return result.content
```

---

## 9. LLM Processor

```python
# app/wiki/llm_processor.py

from typing import List, Optional
import json
from app.core.model_gateway import ModelGateway
from app.core.model_router import TaskType
from app.wiki.schemas import WikiPageSummary

class WikiLLMProcessor:
    """LLM-powered wiki operations"""

    def __init__(self):
        self.gateway = ModelGateway()

    async def generate_pages_from_source(
        self,
        tenant_id: int,
        content: str,
        source_type: str,
        category_hint: Optional[str] = None,
    ) -> List[dict]:
        """Generate wiki pages from source content"""

        system_prompt = """You are a biodiversity knowledge curator.
        Analyze the provided content and create structured wiki pages.

        Rules:
        1. Extract all species names, locations, conservation statuses
        2. Identify relationships between entities
        3. Create concise, factual summaries
        4. Use YAML frontmatter for metadata
        5. Cross-reference related concepts
        6. Maintain scientific accuracy

        Output format (JSON):
        {
            "pages": [
                {
                    "slug": "page-url-name",
                    "title": "Page Title",
                    "category": "species|habitat|policy|research|concept",
                    "tags": ["tag1", "tag2"],
                    "related_slugs": ["related-page-1"],
                    "content": "# Page Title\\n\\n## Overview\\n...",
                    "summary": "Brief description"
                }
            ]
        }
        """

        user_prompt = f"""
        Source Type: {source_type}
        Category Hint: {category_hint or "auto-detect"}

        Content:
        {content[:15000]}  # Limit context

        Generate wiki pages as JSON.
        """

        result = await self.gateway.chat_completion(
            tenant_id=tenant_id,
            messages=[
                {"role": "system", "content": system_prompt},
                {"role": "user", "content": user_prompt}
            ],
            task_type=TaskType.KNOWLEDGE_RETRIEVAL,
            temperature=0.3,
            max_tokens=4000,
            response_format={"type": "json_object"},
        )

        payload = json.loads(result.content)
        return payload.get("pages", [])

    async def generate_answer(
        self,
        tenant_id: int,
        query: str,
        wiki_pages: List[WikiPageSummary],
        rag_facts: Optional[List[dict]] = None,
    ) -> str:
        """Generate answer using wiki context"""

        wiki_context = "\n\n".join([
            f"## {p.title}\\n{p.summary or 'No summary'}"
            for p in wiki_pages
        ])

        rag_context = ""
        if rag_facts:
            rag_context = "\\n\\nSPECIFIC FACTS:\\n" + "\\n".join([
                f"- {f['content']} (from {f['source']})"
                for f in rag_facts[:5]
            ])

        prompt = f"""
        Answer the following question using the provided wiki knowledge.

        QUESTION: {query}

        WIKI PAGES:
        {wiki_context}
        {rag_context}

        Provide:
        1. A comprehensive answer
        2. Citations to specific wiki pages
        3. Mention any gaps in the knowledge
        """

        result = await self.gateway.chat_completion(
            tenant_id=tenant_id,
            messages=[
                {"role": "system", "content": "You are a biodiversity expert answering questions from a knowledge base."},
                {"role": "user", "content": prompt}
            ],
            task_type=TaskType.KNOWLEDGE_RETRIEVAL,
            temperature=0.3,
            max_tokens=2500,
        )
        return result.content

    async def suggest_queries(
        self,
        tenant_id: int,
        original_query: str,
        wiki_pages: List[WikiPageSummary],
    ) -> List[str]:
        """Suggest follow-up queries"""

        context = ", ".join([p.title for p in wiki_pages])

        prompt = f"""
        Based on the query "{original_query}" and related topics: {context}

        Suggest 3-5 follow-up questions the user might want to ask.
        Return as a JSON array of strings.
        """

        response = await self.gateway.chat_completion(
            tenant_id=tenant_id,
            messages=[{"role": "user", "content": prompt}],
            task_type=TaskType.KNOWLEDGE_RETRIEVAL,
            temperature=0.2,
            max_tokens=800,
            response_format={"type": "json_object"},
        )

        result = json.loads(response.content)
        return result.get("suggestions", [])

    async def lint_wiki(
        self,
        pages: List[dict],
        links: List[dict],
    ) -> dict:
        """Check wiki health and report issues"""

        prompt = f"""
        Analyze the following wiki structure and report issues:

        PAGES ({len(pages)}):
        {json.dumps(pages, indent=2)}

        LINKS ({len(links)}):
        {json.dumps(links, indent=2)}

        Report issues such as:
        - Orphan pages (no incoming links)
        - Broken links (reference non-existent pages)
        - Duplicate titles
        - Missing categories
        - Pages needing updates

        Return JSON:
        {
            "issues": [
                {"type": "orphan|broken_link|duplicate|missing_category",
                 "page_id": "id",
                 "description": "...",
                 "suggested_fix": "..."}
            ],
            "summary": "X issues found"
        }
        """

        response = await self.gateway.chat_completion(
            tenant_id=1,
            messages=[{"role": "user", "content": prompt}],
            task_type=TaskType.KNOWLEDGE_RETRIEVAL,
            temperature=0.2,
            max_tokens=1200,
            response_format={"type": "json_object"},
        )
        return json.loads(response.content)
```

---

## 10. Implementation Phases

### Phase 1: Core Infrastructure (Week 1)
- [ ] Create `app/wiki/` module structure
- [ ] MySQL database migrations (4 tenant-aware tables)
- [ ] Pydantic models and SQLAlchemy entities
- [ ] Basic FastAPI endpoints (CRUD)

### Phase 2: AI Ingest Pipeline (Week 2)
- [ ] LLM processor for page generation
- [ ] Ingest service implementation
- [ ] Entity extraction
- [ ] Auto-link generation
- [ ] Async task execution via existing `JobQueue`

### Phase 3: Query & Integration (Week 3)
- [ ] Query engine with full-text search
- [ ] Integration with existing RAG retriever
- [ ] Hybrid query (Wiki + RAG)
- [ ] Answer generation
- [ ] Graph visualization API

### Phase 4: Analysis & Report Integration (Week 4)
- [ ] Add optional wiki enrichment to `AnalysisService` using feature flags
- [ ] Reuse existing report generation flow to inject wiki-backed narrative sections
- [ ] Add report citations that distinguish wiki pages from source/RAG evidence
- [ ] Define rules for promoting high-value analysis outputs into wiki pages

### Phase 5: Maintenance & UI (Week 5)
- [ ] Lint service
- [ ] Scheduled maintenance jobs
- [ ] Frontend Vue3 components
- [ ] Knowledge graph visualization

### Recommended Rollout Order for Integration

1. **Enable wiki ingest and query first**
2. **Integrate wiki context into analysis as optional enrichment**
3. **Integrate wiki-backed narratives into report generation**
4. **Only then enable auto-creation of wiki pages from analysis outputs**

This reduces rollout risk and keeps the existing analysis and report flows stable while the wiki quality is still being tuned.

---

## 11. Configuration

```yaml
# app/core/config.py additions
wiki_enabled: bool = False
wiki_auto_ingest_on_document_process: bool = False
wiki_auto_ingest_analysis_results: bool = False
wiki_default_max_pages: int = 5
wiki_lint_cron: str = "0 2 * * *"
wiki_stale_page_days: int = 90
wiki_max_pages_per_source: int = 10
wiki_model_task_type: str = "knowledge_retrieval"
```

```yaml
# optional runtime env view
wiki:
  enabled: true
  ingest:
    max_pages_per_source: 10
    auto_link_threshold: 0.7
  query:
    default_max_pages: 5
    full_text_search: true
    cache_ttl: 3600
  integration:
    auto_enrich_analysis: true
    auto_enrich_reports: true
    create_wiki_from_analysis: false
  maintenance:
    lint_schedule: "0 2 * * *"  # Daily at 2 AM
    stale_page_days: 90
    archive_after_days: 365
```

### Recommended Feature Flags

Because this codebase already uses feature flags in `Settings`, wiki rollout should be guarded by flags so it can be enabled tenant-by-tenant or environment-by-environment.

---

## 12. Revised Recommendations

### What to Reuse from the Existing Codebase

- `KnowledgeService` for document upload / processing entry points
- `RAGRetriever` and `RAGChain` for factual retrieval
- `ModelGateway` for all LLM calls
- `ReportRepository` for report persistence
- `BaseRepository` for DB access
- `TenantContext` for multi-tenant isolation
- `JobQueue` for background wiki ingest / re-lint / refresh

### What Not to Introduce

- A second standalone source-upload system unrelated to knowledge bases
- A second report persistence layer
- A separate task queue framework
- Direct ad-hoc SQLAlchemy session use throughout business code when repositories already exist

### Final Architecture Recommendation

Implement the wiki as an **augmentation layer over the existing knowledge + analysis + report stack**, not as a fully separate subsystem.

Concretely:

1. **Documents enter through existing knowledge-base upload flow**
2. **RAG remains the factual retrieval engine**
3. **Wiki compiles durable, navigable knowledge pages from high-value sources**
4. **Analysis uses wiki for context and RAG for evidence**
5. **Reports use wiki for narratives and RAG/raw sources for citations and factual precision**

### Database Recommendation

Use the existing **MySQL** database for wiki relational data instead of introducing PostgreSQL.

- **MySQL**: wiki pages, links, source mappings, operation logs, citations, tenant-scoped metadata
- **Qdrant**: embeddings and chunk vectors
- **File storage**: raw uploaded source documents

This avoids cross-database complexity and matches the current platform conventions.

This is the best fit for the current `bio-ai-service` codebase.

---

**Version**: 2.1 - Refined for Actual `bio-ai-service` Architecture
**Updated**: 2026-04-16
**Status**: Ready for implementation
