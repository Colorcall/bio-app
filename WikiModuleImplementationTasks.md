# Bio-AI Wiki Module Implementation Task List

## Objective

Implement the wiki module as a **tenant-aware submodule inside `bio-ai-service`**, reusing the existing knowledge upload flow, `ModelGateway`, `JobQueue`, MySQL persistence, Qdrant retrieval, and report/analysis pipelines.

---

## Phase 0. Preparation and Design Lock

### Outcome
Lock architecture decisions before coding so implementation follows the existing `bio-ai-service` structure.

### Tasks
- [ ] Confirm wiki relational storage stays in **MySQL**, not PostgreSQL.
- [ ] Confirm wiki embeddings/chunk retrieval continue to reuse **Qdrant**.
- [ ] Confirm wiki is an **augmentation layer** for analysis and report generation, not a replacement for RAG.
- [ ] Confirm all wiki tables are **tenant-aware** and follow the current multi-tenant conventions.
- [ ] Confirm all LLM calls must go through `app/core/model_gateway.py`.
- [ ] Confirm all async wiki tasks must go through the existing `app/core/job_queue.py`.
- [ ] Review `app/main.py` router registration and startup lifecycle to identify the correct integration points.
- [ ] Define rollout feature flags in `app/core/config.py`.

### Deliverables
- [ ] Finalized architecture decisions
- [ ] Feature-flag list approved
- [ ] Entity list approved

---

## Phase 1. Persistence Layer

### Outcome
Create the database structures and repository layer required for tenant-safe wiki persistence.

### Tasks

#### 1.1 Database entities
- [ ] Create `app/models/db/wiki_page.py`
- [ ] Create `app/models/db/wiki_link.py`
- [ ] Create `app/models/db/wiki_operation_log.py`
- [ ] If needed, create `app/models/db/wiki_source_mapping.py` to map wiki pages back to knowledge documents / analysis outputs
- [ ] Ensure each table includes `tenant_id`
- [ ] Ensure each table follows existing timestamp / soft-delete conventions where appropriate

#### 1.2 Migration / schema work
- [ ] Add MySQL migration scripts for wiki tables
- [ ] Add indexes for:
  - [ ] `tenant_id`
  - [ ] `slug`
  - [ ] `category`
  - [ ] status / freshness fields
- [ ] Add unique constraints scoped appropriately for tenant-safe slug uniqueness

#### 1.3 Repository layer
- [ ] Create `app/repositories/wiki_repo.py` extending the existing repository style
- [ ] Add methods for:
  - [ ] create page
  - [ ] update page
  - [ ] soft delete page
  - [ ] list/search pages by tenant
  - [ ] get page by id / slug
  - [ ] create/update links
  - [ ] get related pages
  - [ ] get stats
  - [ ] write operation logs
- [ ] Reuse `BaseRepository` patterns instead of ad-hoc session handling

### Deliverables
- [ ] MySQL schema ready
- [ ] Repository methods ready
- [ ] Tenant-safe CRUD verified by code review

---

## Phase 2. Wiki Domain Package

### Outcome
Create the internal wiki package that encapsulates wiki ingest, query, maintenance, and schema contracts.

### Tasks

#### 2.1 Schema contracts
- [ ] Create `app/wiki/schemas.py`
- [ ] Add request/response models for:
  - [ ] wiki ingest request/response
  - [ ] wiki query request/response
  - [ ] wiki page summary/detail
  - [ ] wiki graph response
  - [ ] wiki update request
  - [ ] wiki maintenance / lint result

#### 2.2 Constants and prompt templates
- [ ] Create `app/wiki/constants.py`
- [ ] Define prompts for:
  - [ ] page generation
  - [ ] page summarization
  - [ ] answer generation
  - [ ] follow-up suggestions
  - [ ] wiki lint / maintenance

#### 2.3 LLM processor
- [ ] Create `app/wiki/llm_processor.py`
- [ ] Implement:
  - [ ] `generate_pages_from_source(...)`
  - [ ] `generate_answer(...)`
  - [ ] `suggest_queries(...)`
  - [ ] `lint_wiki(...)`
- [ ] Ensure all methods use `ModelGateway.chat_completion(...)`
- [ ] Add structured parsing and safe JSON fallback handling

#### 2.4 Query engine
- [ ] Create `app/wiki/query.py`
- [ ] Implement tenant-aware page search
- [ ] Implement page retrieval by slug / id
- [ ] Implement related page traversal
- [ ] Implement graph assembly for page-link visualization
- [ ] Keep this layer repository-driven

#### 2.5 Maintenance module
- [ ] Create `app/wiki/maintenance.py`
- [ ] Implement orphan page detection
- [ ] Implement broken link detection
- [ ] Implement stale page identification
- [ ] Implement duplicate / low-quality page checks
- [ ] Implement refresh / relint operations

### Deliverables
- [ ] Wiki internal package complete
- [ ] LLM processor complete
- [ ] Query and maintenance logic complete

---

## Phase 3. Wiki Service and API Layer

### Outcome
Expose wiki functionality through the same FastAPI conventions already used in `bio-ai-service`.

### Tasks

#### 3.1 Service façade
- [ ] Create `app/services/wiki_service.py`
- [ ] Implement methods for:
  - [ ] ingest source into wiki
  - [ ] batch ingest
  - [ ] reingest
  - [ ] query wiki
  - [ ] search/list pages
  - [ ] get page detail and relations
  - [ ] get page graph
  - [ ] update page
  - [ ] delete page
  - [ ] run lint
  - [ ] get stats
- [ ] Keep orchestration in service layer, reusable logic in `app/wiki/*`

#### 3.2 FastAPI router
- [ ] Create `app/api/v1/wiki.py`
- [ ] Add routes using:
  - [ ] `CommonResult`
  - [ ] `get_current_user`
  - [ ] `TokenPayload`
- [ ] Add endpoints for:
  - [ ] `/wiki/ingest`
  - [ ] `/wiki/ingest-url`
  - [ ] `/wiki/batch-ingest`
  - [ ] `/wiki/reingest/{source_id}`
  - [ ] `/wiki/query`
  - [ ] `/wiki/pages`
  - [ ] `/wiki/pages/{page_id}`
  - [ ] `/wiki/pages/by-slug/{slug}`
  - [ ] `/wiki/pages/{page_id}/graph`
  - [ ] `/wiki/lint`
  - [ ] `/wiki/stats`
- [ ] Register router in `app/main.py`

#### 3.3 Config integration
- [ ] Add wiki feature flags to `app/core/config.py`
- [ ] Add runtime guards so wiki endpoints can be disabled cleanly

### Deliverables
- [ ] Wiki service ready
- [ ] Wiki API ready
- [ ] Router registered and gated by config

---

## Phase 4. Knowledge Ingest Integration

### Outcome
Reuse the existing knowledge-base document flow so wiki pages can be derived from the same uploaded sources.

### Tasks

#### 4.1 Source mapping strategy
- [ ] Decide how wiki pages map to:
  - [ ] knowledge base id
  - [ ] document id
  - [ ] analysis result id
  - [ ] report id if needed
- [ ] Define traceability fields for citations and page provenance

#### 4.2 Knowledge service integration
- [ ] Review `app/services/knowledge_service.py` entry points
- [ ] Hook optional wiki ingest into document processing flow behind feature flags
- [ ] Ensure wiki ingest is triggered only after document validation / processing succeeds
- [ ] Avoid duplicating file upload logic

#### 4.3 Background job execution
- [ ] Register wiki ingest handlers in `JobQueue`
- [ ] Add jobs for:
  - [ ] page generation from processed document
  - [ ] reingest / refresh
  - [ ] periodic lint / stale check
- [ ] Add failure logging and retry policy consistent with existing queue behavior

### Deliverables
- [ ] Existing knowledge uploads can optionally feed wiki
- [ ] JobQueue handlers registered
- [ ] Source-to-page traceability designed

---

## Phase 5. Hybrid Query and RAG Coordination

### Outcome
Make wiki and RAG work together instead of competing for the same responsibility.

### Tasks
- [ ] Reuse `RAGRetriever` for factual source evidence
- [ ] Define hybrid query contract:
  - [ ] wiki returns structured context
  - [ ] RAG returns grounded facts / citations
  - [ ] LLM synthesizes final answer
- [ ] Add fallback behavior when wiki has no relevant page
- [ ] Add fallback behavior when RAG has no relevant chunk
- [ ] Tune ranking logic for wiki page selection
- [ ] Add citation schema that distinguishes:
  - [ ] wiki citations
  - [ ] raw source citations
  - [ ] knowledge-base document references

### Deliverables
- [ ] Hybrid query behavior defined
- [ ] Answer synthesis behavior defined
- [ ] Citation model defined

---

## Phase 6. Analysis Service Integration

### Outcome
Use wiki context to enhance AI analysis without destabilizing existing analysis behavior.

### Tasks
- [ ] Review `app/services/analysis_service.py` and identify exact insertion points
- [ ] Add optional wiki enrichment step before final answer/report drafting
- [ ] Extract relevant entities/topics from analysis context
- [ ] Query wiki for related pages
- [ ] Query RAG for supporting evidence
- [ ] Inject both into the final LLM prompt through `ModelGateway`
- [ ] Add feature flag for analysis enrichment
- [ ] Add clear prompt rules so wiki provides context while RAG provides facts
- [ ] Preserve existing analysis response shape unless an intentional contract change is approved

### Deliverables
- [ ] Analysis can consume wiki context
- [ ] Existing analysis remains backward compatible
- [ ] Prompt behavior documented

---

## Phase 7. Report Generation Integration

### Outcome
Inject wiki-backed narratives into report generation while keeping current report persistence and rendering flow.

### Tasks
- [ ] Review current report generation path in `analysis_service.py` and report-related repositories
- [ ] Add optional report enrichment using wiki summaries/pages
- [ ] Define which sections may be wiki-backed, for example:
  - [ ] species overview
  - [ ] habitat background
  - [ ] conservation policy context
  - [ ] methodology / knowledge context
- [ ] Preserve current HTML report generation flow
- [ ] Preserve current report persistence flow
- [ ] Add citations showing which content came from wiki vs raw source evidence
- [ ] Add feature flag for report enrichment

### Deliverables
- [ ] Wiki-backed report sections supported
- [ ] Report persistence unchanged
- [ ] Report citations improved

---

## Phase 8. Auto-Promotion from Analysis to Wiki

### Outcome
Allow high-value analysis outputs to become wiki content, but only after core wiki quality is proven.

### Tasks
- [ ] Define promotion criteria for analysis outputs
- [ ] Define human-review vs auto-publish rules
- [ ] Define deduplication logic against existing wiki pages
- [ ] Define freshness / update strategy for promoted pages
- [ ] Implement feature flag for auto-ingest from analysis results
- [ ] Log every promotion action in wiki operation logs

### Deliverables
- [ ] Promotion policy defined
- [ ] Promotion pipeline designed
- [ ] Safe rollout path established

---

## Phase 9. Frontend and Admin UX

### Outcome
Expose wiki management and query capabilities in the admin frontend.

### Tasks
- [ ] Add wiki menu and permissions in the admin system
- [ ] Add Vue3 pages for:
  - [ ] wiki page list
  - [ ] wiki page detail / editor
  - [ ] wiki query playground
  - [ ] wiki ingest status / jobs
  - [ ] wiki lint / health dashboard
- [ ] Add graph visualization page if scope allows
- [ ] Add tenant-aware filtering where applicable
- [ ] Add page/source traceability display for operators

### Deliverables
- [ ] Admin wiki UI ready
- [ ] Permission model aligned
- [ ] Operational visibility ready

---

## Phase 10. Testing, Validation, and Rollout

### Outcome
Validate correctness, tenant isolation, and safe rollout before broad enablement.

### Tasks

#### 10.1 Backend tests
- [ ] Add repository tests for tenant isolation
- [ ] Add service tests for wiki CRUD
- [ ] Add ingest tests for page generation and mapping behavior
- [ ] Add hybrid query tests
- [ ] Add analysis integration tests
- [ ] Add report integration tests

#### 10.2 API tests
- [ ] Test all wiki routes
- [ ] Test auth + tenant behavior
- [ ] Test disabled-feature behavior

#### 10.3 Rollout validation
- [ ] Enable wiki in a dev tenant first
- [ ] Validate ingest quality on real biodiversity documents
- [ ] Validate analysis enrichment quality
- [ ] Validate report citation clarity
- [ ] Only then enable auto-promotion from analysis

### Deliverables
- [ ] Test coverage in place
- [ ] Dev-tenant rollout complete
- [ ] Production rollout checklist ready

---

## Recommended Execution Order

1. **Phase 0-3**: Build wiki core
2. **Phase 4-5**: Connect knowledge ingest and hybrid query
3. **Phase 6-7**: Integrate analysis and report generation
4. **Phase 8**: Add analysis-to-wiki promotion
5. **Phase 9-10**: Finish UI, testing, and staged rollout

---

## Risk Checklist

- [ ] Tenant isolation is enforced on every wiki entity and query
- [ ] Wiki does not create a second source-upload pipeline
- [ ] Wiki does not bypass `ModelGateway`
- [ ] Wiki does not bypass repository patterns with scattered direct DB session usage
- [ ] Wiki does not replace RAG where factual grounding is required
- [ ] Wiki enhancement is feature-flagged for analysis and reports
- [ ] Auto-promotion from analysis is not enabled before wiki quality is verified

---

## Definition of Done

The wiki initiative is complete when:

- [ ] Wiki pages can be created from existing knowledge sources
- [ ] Wiki pages are tenant-safe and queryable through API and UI
- [ ] Hybrid query combines wiki context with RAG evidence
- [ ] Analysis results can optionally use wiki context
- [ ] Reports can optionally use wiki-backed narrative sections with citations
- [ ] Background maintenance and reingest flows run through `JobQueue`
- [ ] The module is documented, tested, and safely rolled out behind feature flags
