# Bio AI Service — Comprehensive Review & Improvement Plan

> Generated: 2025-02-24 | Scope: Full module deep-dive review
> Files reviewed: 50+ across core/, api/v1/, services/, text2sql/, rag/, knowledge/, workflow/, agent/, datasource/, models/, tests/, deploy/

---

## Part A — Review Findings

### A1. Architecture Overview (Strengths)

| Area | Assessment |
|------|-----------|
| **Multi-tenancy** | `TenantMiddleware` + `ContextVar` pattern is solid; aligns with Java `TenantContextHolder` |
| **Unified response** | `CommonResult` matches Java `CommonResult<T>` exactly (code/msg/data) |
| **Error handling** | `BizException` + global handlers return consistent `CommonResult` format |
| **Auth** | Redis-based OAuth2 token validation shares tokens with Java backend |
| **Observability** | Prometheus metrics, structured JSON logging, audit trail — all present |
| **Circuit breakers** | `CircuitBreaker` class in `http_client.py` protects Java API and LLM calls |
| **Model routing** | SMMF-inspired `ModelRouter` with task-type routing and fallback chains |
| **Text2SQL pipeline** | Well-structured: SchemaLink → SQLGen → Validate → PermissionInject → Execute → Repair |
| **RAG chain** | Multi-knowledge-base retrieval with relaxed-threshold fallback |
| **Workflow engine** | DAG execution with condition branches, parallel execution, human-confirm nodes |
| **Agent loop** | ReAct pattern with max-iteration safety limit |
| **Docker** | Multi-stage build, non-root user, health checks, dev/prod profiles |
| **Tests** | 30+ test files covering phases 0-7, contracts, eval framework |

### A2. Identified Issues & Weaknesses

#### A2.1 — `db_service.py` God Module (1496 lines)

- **File**: `app/api/v1/db_service.py` (53 KB)
- **Problem**: Contains ALL database operations for every domain: API keys, model configs, conversations, messages, knowledge bases, documents, datasources, jobs, audit logs, query history, report templates, semantic layer — mixed into a single file with raw SQL `text()` queries.
- **Impact**: Unmaintainable, no separation of concerns, hard to test, raw SQL prone to bugs.

#### A2.2 — Singleton Anti-Pattern Everywhere

- **Files**: `model_gateway.py`, `model_router.py`, `http_client.py`, `auth.py`, `rag/chain.py`, `services/*.py`, `datasource/__init__.py`
- **Problem**: 15+ global `_singleton: Optional[T] = None` + `get_xxx()` factory functions. Not thread-safe for initialization (race condition), untestable (hard to mock), no lifecycle management.
- **Impact**: Test isolation requires monkey-patching globals; service restart doesn't clean up properly.

#### A2.3 — In-Memory State with No Persistence Fallback

- **Files**: `core/audit.py` (deque maxlen=10000), `workflow/engine.py` (in-memory `_workflows`, `_executions`), `services/analysis_service.py` (in-memory `_reports`)
- **Problem**: Audit logs, workflow definitions, workflow executions, and analysis reports are stored in-memory dicts/deques. Service restart loses all data. The audit module has best-effort DB persistence, but workflow engine and analysis service do not.
- **Impact**: Data loss on restart, not horizontally scalable (each instance has its own state).

#### A2.4 — Rate Limiter Is In-Memory & Not Tenant-Aware

- **File**: `core/middleware.py` lines 92-168
- **Problem**: `RateLimitMiddleware` uses in-memory `defaultdict(list)` for tracking. Not shared across instances. Rate limit key falls back to IP, not tenant-aware for unauthenticated users. Memory grows unbounded for the `_requests` dict (keys are never removed, only entries within keys are cleaned).
- **Impact**: Rate limiting is ineffective in multi-instance deployments.

#### A2.5 — Permission Service Creates New httpx Client Per Request

- **File**: `services/permission_service.py` line 80
- **Problem**: `async with httpx.AsyncClient(timeout=self.timeout) as client:` creates a new TCP connection per `get_dept_permission()` call. Does not use the existing `JavaApiClient` with its circuit breaker.
- **Impact**: TCP connection overhead, no circuit breaker protection, inconsistent error handling.

#### A2.6 — No SQLAlchemy ORM Models (All Raw SQL)

- **File**: `app/api/v1/db_service.py` throughout
- **Problem**: Every query is hand-written `text("""SELECT ... FROM bio_ai_xxx ...""")`. No ORM models, no automatic tenant_id injection, manual dict construction from `row` objects.
- **Impact**: No compile-time schema validation, prone to column-name typos, no relationship navigation, tenant_id injection must be manually added to every query.

#### A2.7 — Embedding Model Loaded In-Process

- **File**: `knowledge/embedder.py`
- **Problem**: `sentence-transformers` + `torch` are loaded in the FastAPI process. This consumes significant memory (~500MB-2GB depending on model).
- **Impact**: Cold-start latency, high memory footprint, blocks the async event loop during embedding computation.

#### A2.8 — Workflow Definitions Stored In-Memory Only

- **File**: `workflow/engine.py` lines 42-69
- **Problem**: `self._workflows: Dict[str, WorkflowDefinition] = {}` — all workflow definitions are lost on restart. `execution_store.py` has DB tables but the engine itself doesn't load from DB on startup.
- **Impact**: Users must re-create workflows after every service restart.

#### A2.9 — No API Versioning Strategy Beyond /v1

- **File**: `app/main.py` — all routes hardcoded to `/ai-api/v1`
- **Problem**: No mechanism for introducing `/v2` routes or deprecating `/v1` endpoints.

#### A2.10 — Docker Image Includes torch (>2GB)

- **File**: `requirements.txt` lines 26-27, `Dockerfile`
- **Problem**: `torch>=2.0.0` and `sentence-transformers>=3.0.0` make the Docker image 3-5GB. Too large for CI/CD pipelines and horizontal scaling.

#### A2.11 — Bare `except:` Clauses

- **Files**: `db_service.py` (lines 77, 112, 219, 484), `core/audit.py`
- **Problem**: `except:` or `except Exception: pass` silently swallows all errors including KeyboardInterrupt.
- **Impact**: Hidden bugs, difficult debugging.

#### A2.12 — No Database Migration System

- **Problem**: Tables are created via `db_ensure_*_table()` functions with `CREATE TABLE IF NOT EXISTS`. No schema versioning, no migration history.
- **Impact**: Cannot safely evolve schema in production, cannot roll back changes.

#### A2.13 — Schema Cache Has No TTL or Invalidation

- **File**: `datasource/connection_manager.py` lines 58-59
- **Problem**: `_schema_cache_full` and `_schema_cache_light` are plain dicts with no expiration. If a user modifies their database schema, the cache is stale until the service restarts.
- **Impact**: Stale schema leads to incorrect Text2SQL generation.

#### A2.14 — Audit Deque Memory Leak Risk

- **File**: `core/audit.py` — `deque(maxlen=10000)`
- **Problem**: The 10,000-entry in-memory audit log is per-instance. With high traffic, each entry contains full request/response payloads. No size-based eviction.
- **Impact**: Memory pressure under sustained high traffic.

---

## Part B — Improvement Plan (4 Phases)

### Phase 1: Foundation & Code Quality (Week 1-2)

> Goal: Fix structural issues, improve testability, eliminate data loss risks.

#### 1.1 Split `db_service.py` into Domain Repositories
- **Priority**: HIGH | **Effort**: 3 days
- **What**: Create `app/repositories/` package with separate files per domain:
  - `api_key_repo.py` — API key CRUD
  - `model_config_repo.py` — model configuration CRUD
  - `conversation_repo.py` — conversation & message CRUD
  - `knowledge_repo.py` — knowledge base & document CRUD
  - `datasource_repo.py` — datasource registration CRUD
  - `job_repo.py` — async job tracking
  - `audit_repo.py` — audit log persistence
  - `query_history_repo.py` — data chat query history
  - `report_template_repo.py` — report template CRUD
  - `semantic_layer_repo.py` — semantic layer CRUD
  - `base_repo.py` — shared connection management, base CRUD helpers
- **How**: Each repository class receives a SQLAlchemy `Engine` via constructor. `base_repo.py` provides `get_connection()` context manager and auto-tenant-filter helper.
- **Migration**: Keep `db_service.py` as a thin re-export facade during migration so existing imports don't break.

#### 1.2 Introduce SQLAlchemy ORM Models
- **Priority**: HIGH | **Effort**: 2 days
- **What**: Create `app/models/db/` package with ORM models for all `bio_ai_*` tables:
  - `BioAiApiKey`, `BioAiModelConfig`, `BioAiConversation`, `BioAiMessage`
  - `BioAiKnowledgeBase`, `BioAiDocument`, `BioAiDatasource`
  - `BioAiJob`, `BioAiAuditLog`, `BioAiQueryHistory`
  - `BioAiReportTemplate`, `BioAiSemanticLayer`
  - `BioAiWorkflowDefinition`, `BioAiWorkflowExecution`
- **How**: Use `declarative_base()`, match Java DO column names. Add `TenantMixin` with `tenant_id` column + soft-delete `deleted` flag.

#### 1.3 Auto-Inject `tenant_id` via SQLAlchemy Event Listener
- **Priority**: HIGH | **Effort**: 1 day
- **What**: Implement a SQLAlchemy `before_execute` event that automatically adds `WHERE tenant_id = :current_tenant` to all SELECT/UPDATE/DELETE on `bio_ai_*` tables.
- **How**: Mimics MyBatis Plus `TenantLineInnerInterceptor` from the Java backend. Use `TenantContext.get_tenant_id()` to read current tenant.
- **Safety**: Exempt tables list (e.g., `bio_ai_system_config`). Bypass when `TenantContext` is not set (background jobs).

#### 1.4 Replace Singleton Globals with FastAPI Dependency Injection
- **Priority**: MEDIUM | **Effort**: 2 days
- **What**: Replace 15+ `_singleton` / `get_xxx()` patterns with proper DI:
  - Store shared services on `app.state` during `lifespan` startup
  - Create `Depends()` providers: `get_model_gateway()`, `get_rag_chain()`, `get_permission_service()`, etc.
- **Why**: Enables proper test isolation via `app.dependency_overrides`, cleaner lifecycle.

#### 1.5 Fix Bare `except:` Clauses
- **Priority**: LOW | **Effort**: 0.5 day
- **What**: Replace all bare `except:` and `except Exception: pass` with `except Exception as e: logger.warning(f"...: {e}")`.
- **Files**: `db_service.py` (4 occurrences), `audit.py` (1), `connection_manager.py` (2).

#### 1.6 Add Alembic for Database Migrations
- **Priority**: HIGH | **Effort**: 1 day
- **What**: Initialize Alembic, create initial migration from current `CREATE TABLE IF NOT EXISTS` statements.
- **How**:
  1. `alembic init alembic`
  2. Configure `alembic/env.py` to use `settings.bio_ai_db_url`
  3. Auto-generate migration from ORM models (task 1.2)
  4. Remove all `db_ensure_*_table()` functions from `main.py` startup
- **Result**: Schema changes are versioned, reviewable, rollback-able.

#### 1.7 Persist Workflow Definitions to DB
- **Priority**: HIGH | **Effort**: 1 day
- **What**: Save workflow definitions to `bio_ai_workflow_definition` table. Load from DB on engine initialization.
- **Files**: `workflow/engine.py`, new `repositories/workflow_repo.py`
- **How**: On `save_workflow()`, persist to DB. On engine `__init__()`, load all definitions for the current context.

#### 1.8 Persist Analysis Reports to DB
- **Priority**: MEDIUM | **Effort**: 0.5 day
- **What**: Replace `_reports: Dict[str, Dict]` in `analysis_service.py` with DB-backed storage.
- **Files**: `services/analysis_service.py`, new `repositories/report_repo.py`

**Phase 1 Deliverables**:
- Repository pattern established with clean separation of concerns
- SQLAlchemy ORM models for all tables
- Automatic tenant_id injection at ORM level
- Alembic migration system
- No data loss on service restart (workflows, reports persisted)

---

### Phase 2: Resilience & Performance (Week 3-4)

> Goal: Production-grade reliability, performance optimization, horizontal scaling.

#### 2.1 Move Rate Limiter to Redis
- **Priority**: HIGH | **Effort**: 1 day
- **What**: Replace in-memory `defaultdict(list)` with Redis sliding window.
- **Key format**: `ratelimit:{tenant_id}:{user_id}` (falls back to `ratelimit:ip:{client_ip}`)
- **How**: Use Redis `ZADD` + `ZRANGEBYSCORE` for sliding window. Clean up expired entries with `ZREMRANGEBYSCORE`.
- **Benefit**: Works across multiple service instances. Memory bounded by Redis config.

#### 2.2 Fix PermissionService to Reuse JavaApiClient
- **Priority**: HIGH | **Effort**: 0.5 day
- **What**: Replace `httpx.AsyncClient(timeout=...)` in `permission_service.py` with the existing `JavaApiClient` from `core/http_client.py`.
- **Benefit**: Reuses connection pool, gets circuit breaker protection, consistent retry/logging.

#### 2.3 Extract Embedding Service
- **Priority**: HIGH | **Effort**: 2 days
- **What**: Move `sentence-transformers` + `torch` out of the main FastAPI process.
- **Options** (pick one):
  - **A) Sidecar**: Separate FastAPI service with `/embed` endpoint, run in same docker-compose
  - **B) Remote API**: Use OpenAI-compatible embedding API (e.g., via Ollama, vLLM, or cloud)
  - **C) Thread pool**: Keep in-process but run in `asyncio.to_thread()` with thread pool
- **Recommended**: Option A (sidecar) for best balance of simplicity and performance.
- **Result**: Main Docker image drops from ~4GB to ~500MB. No event loop blocking.

#### 2.4 Add Redis Caching Layer
- **Priority**: MEDIUM | **Effort**: 1.5 days
- **What**: Create `app/core/cache.py` with tenant-isolated caching.
- **Key patterns**:
  - Schema cache: `cache:{tenant_id}:schema:{datasource_id}` (TTL: 5 min)
  - Model config: `cache:{tenant_id}:model_config:{model_id}` (TTL: 10 min)
  - Permission: `cache:{tenant_id}:perm:{user_id}` (TTL: 30 sec)
- **API**: `async def cache_get(key, tenant_id)`, `async def cache_set(key, value, tenant_id, ttl)`, `async def cache_invalidate(pattern, tenant_id)`

#### 2.5 Connection Pool Health Monitoring
- **Priority**: LOW | **Effort**: 0.5 day
- **What**: Expose SQLAlchemy pool stats (checked_out, checked_in, overflow, size) via Prometheus gauge metrics.
- **Where**: Add to `core/metrics.py`, collect in `/health/ready` endpoint.

#### 2.6 Graceful Degradation for Qdrant
- **Priority**: MEDIUM | **Effort**: 0.5 day
- **What**: Formalize the existing partial fallback in `rag/chain.py`. If Qdrant is unreachable:
  1. Log warning with trace_id
  2. Proceed with `SYSTEM_PROMPT_NO_CONTEXT` (LLM-only mode)
  3. Include `"rag_available": false` in response metadata
  4. Track metric: `qdrant_fallback_total`

#### 2.7 Request Timeout Enforcement
- **Priority**: LOW | **Effort**: 0.5 day
- **What**: Add ASGI middleware that enforces max request duration (configurable, default 60s).
- **How**: Use `asyncio.wait_for()` wrapper or `starlette` timeout middleware.

#### 2.8 Token Usage Tracking & Budget Enforcement
- **Priority**: MEDIUM | **Effort**: 1.5 days
- **What**: Track LLM token usage per tenant. Enforce configurable monthly/daily limits.
- **Components**:
  - DB table: `bio_ai_token_usage` (tenant_id, model, date, prompt_tokens, completion_tokens)
  - Gateway hook: After each LLM call in `model_gateway.py`, record usage
  - Budget check: Before each LLM call, check remaining budget
  - API endpoint: `GET /ai-api/v1/usage/summary` — returns usage stats

**Phase 2 Deliverables**:
- Redis-backed distributed rate limiter
- Docker image size reduced by ~3GB (no torch)
- Tenant-aware caching with TTL
- Token budget enforcement per tenant
- Robust fallback for all external dependencies

---

### Phase 3: Developer Experience & Observability (Week 5-6)

> Goal: Improve DX, strengthen cross-service debugging, API documentation.

#### 3.1 Enhance OpenAPI Schema
- **Priority**: HIGH | **Effort**: 0.5 day
- **What**: Auto-inject `tenant-id` header parameter for all non-exempt endpoints in Swagger UI.
- **How**: Custom `APIRoute` class that adds `tenant-id: int` header to parameter list. Exempt `/health`, `/metrics`.
- **Result**: Developers can test APIs directly from Swagger without manually adding headers.

#### 3.2 End-to-End Trace ID Propagation
- **Priority**: HIGH | **Effort**: 1 day
- **What**: Ensure `X-Trace-ID` flows through the entire request lifecycle:
  1. Java backend → AI Service (via `X-Trace-ID` header)
  2. AI Service → LLM API calls (via custom header)
  3. AI Service → Java API callbacks (via `X-Trace-ID` header in `JavaApiClient`)
  4. AI Service → Qdrant queries (via metadata)
  5. All audit log entries include `trace_id`
  6. All structured log entries include `trace_id` (already done via `ContextVar`)
- **Verify**: Add integration test that asserts `trace_id` appears in logs from every layer.

#### 3.3 Structured Error Context
- **Priority**: MEDIUM | **Effort**: 0.5 day
- **What**: Enhance `CommonResult.error()` to include:
  ```json
  {
    "code": 1040001000,
    "msg": "SQL生成失败",
    "data": null,
    "traceId": "abc123",
    "timestamp": "2025-02-24T10:30:00Z",
    "path": "/ai-api/v1/data-chat/query"
  }
  ```
- **How**: Modify `BizException` handler in `exceptions.py` to inject `trace_id` and request path.

#### 3.4 Grafana Dashboard Definitions
- **Priority**: MEDIUM | **Effort**: 1 day
- **What**: Create JSON dashboard definitions for:
  - **Overview**: Request rate, error rate, P95 latency per endpoint
  - **LLM**: Token usage, model selection distribution, fallback rate, circuit breaker state
  - **Text2SQL**: Query success rate, average SQL generation time, repair rate
  - **RAG**: Retrieval hit rate, average relevance score, fallback-to-no-context rate
- **Where**: `deploy/grafana/dashboards/`

#### 3.5 API Deprecation Headers
- **Priority**: LOW | **Effort**: 0.5 day
- **What**: Add middleware that injects `Sunset` and `Deprecation` headers for endpoints marked for removal.
- **Use case**: When `/v2` is introduced, `/v1` endpoints get `Sunset: Sat, 01 Jan 2026 00:00:00 GMT`.

#### 3.6 Improve Test Infrastructure
- **Priority**: MEDIUM | **Effort**: 1.5 days
- **What**:
  - Expand `tests/conftest.py` with reusable fixtures:
    - `mock_db_session` — in-memory SQLite with ORM models
    - `mock_llm_client` — returns configurable canned responses
    - `mock_qdrant` — in-memory vector store stub
    - `mock_redis` — `fakeredis` instance
    - `test_app` — FastAPI `TestClient` with all mocks injected
  - Add `pytest-asyncio` fixtures for async tests
  - Add `pytest-cov` configuration target: 80% line coverage

#### 3.7 End-to-End Text2SQL Pipeline Test
- **Priority**: MEDIUM | **Effort**: 1 day
- **What**: Integration test covering the full pipeline:
  1. Register a test datasource (SQLite in-memory)
  2. Create test tables with sample data
  3. Send natural language question to `/data-chat/query`
  4. Assert: SQL is generated, validated, permission-injected, executed, results returned
  5. Assert: Audit log entry created with correct trace_id
- **How**: Use `TestClient` + `dependency_overrides` for LLM (return pre-scripted SQL).

#### 3.8 Load Testing Script
- **Priority**: LOW | **Effort**: 1 day
- **What**: Create `tests/load/` with Locust or k6 scripts for:
  - `/data-chat/query` — concurrent Text2SQL queries
  - `/chat/completions` — concurrent RAG chat
  - `/knowledge/upload` — concurrent document uploads
- **Metrics**: P50/P95/P99 latency, throughput, error rate

**Phase 3 Deliverables**:
- Swagger UI with auto-injected tenant headers
- Full trace_id propagation across all layers
- Grafana dashboards ready to import
- Test coverage target 80%+ with proper fixtures
- Load testing baseline established

---

### Phase 4: Architecture Evolution (Week 7-8)

> Goal: Prepare for scale, long-term maintainability, advanced features.

#### 4.1 Migrate to `uv` or Poetry
- **Priority**: MEDIUM | **Effort**: 1 day
- **What**: Replace `requirements.txt` with `pyproject.toml` + lockfile.
- **How**: `uv init`, migrate dependencies, generate lockfile, update Dockerfile and CI.
- **Keep**: `requirements.txt` as auto-generated fallback via `uv export`.

#### 4.2 Multi-Model Embedding Support
- **Priority**: MEDIUM | **Effort**: 1.5 days
- **What**: Allow per-knowledge-base embedding model selection.
- **How**:
  - Add `embedding_model` column to `bio_ai_knowledge_base` table
  - Support remote embedding APIs (OpenAI-compatible `/v1/embeddings`)
  - `EmbedderFactory` selects embedder based on knowledge base config
- **Benefit**: Different knowledge bases can use different models (e.g., Chinese vs English).

#### 4.3 Conversation Memory Management
- **Priority**: MEDIUM | **Effort**: 1.5 days
- **What**: Implement intelligent conversation memory for long sessions.
- **Current**: `rag/chain.py` takes last 6 messages (`history[-6:]`).
- **Improvement**:
  - Sliding window of recent N messages + LLM-generated summary of older messages
  - Store summaries in DB alongside raw messages
  - Token-budget-aware: dynamically adjust window size based on model context length

#### 4.4 Workflow Template Marketplace
- **Priority**: LOW | **Effort**: 1 day
- **What**: Import/export workflow templates as JSON.
- **How**:
  - `POST /workflow/templates/import` — upload JSON, creates new workflow
  - `GET /workflow/templates/export/{id}` — download workflow as JSON
  - Include pre-built templates: "Species Distribution Report", "Biodiversity Index Analysis"

#### 4.5 Async Job Queue with Redis/Celery
- **Priority**: HIGH | **Effort**: 2 days
- **What**: Replace in-memory job tracking with Redis-backed queue.
- **Options**: Redis Queue (RQ), Celery, or arq (async Redis queue).
- **Recommended**: `arq` for lightweight async Python integration.
- **Benefit**: Horizontal scaling, job persistence across restarts, retry logic.

#### 4.6 WebSocket Support
- **Priority**: MEDIUM | **Effort**: 1.5 days
- **What**: Real-time streaming for:
  - Workflow execution progress (step-by-step status updates)
  - Agent loop steps (think → tool_call → result → answer)
  - Long-running analysis progress
- **How**: FastAPI WebSocket endpoint `/ws/{session_id}`, pub/sub via Redis for multi-instance.

#### 4.7 Security Hardening — Encrypt API Keys at Rest
- **Priority**: HIGH | **Effort**: 1 day
- **What**: Encrypt `api_key` column in `bio_ai_api_key` table.
- **How**:
  - New `core/crypto.py` with AES-256-GCM encryption using `cryptography` library
  - Encryption key from environment variable `BIO_AI_ENCRYPTION_KEY`
  - Encrypt on write, decrypt on read
  - Add key rotation support: re-encrypt all keys with new master key
- **Current risk**: API keys stored in plaintext in MySQL.

#### 4.8 OpenTelemetry Integration
- **Priority**: LOW | **Effort**: 1.5 days
- **What**: Replace custom `TraceContext` / `AnalyzeTrace` with OpenTelemetry SDK.
- **Benefit**: Native integration with Jaeger, Zipkin, Grafana Tempo. Auto-instrumentation for FastAPI, httpx, SQLAlchemy.
- **How**: `opentelemetry-instrumentation-fastapi`, `opentelemetry-instrumentation-httpx`, export to OTLP collector.

**Phase 4 Deliverables**:
- Modern dependency management with lockfile
- Encrypted API keys with rotation support
- Distributed async job queue
- WebSocket real-time streaming
- OpenTelemetry-ready observability

---

## Part C — Priority Matrix

```
                    HIGH IMPACT
                        |
    +-------------------+-------------------+
    |  1.1 Split db_svc | 1.3 Auto tenant   |
    |  1.2 ORM models   | 2.1 Redis ratelim |
    |  1.6 Alembic      | 2.3 Extract embed |
    |  1.7 Persist WF   | 4.5 Async jobs    |
    |  4.7 Encrypt keys | 2.2 Fix PermSvc   |
    |                   |                   |
LOW +-------------------+-------------------+ HIGH
EFF |  1.5 Fix except   | 3.1 OpenAPI hdr   | EFFORT
    |  2.7 Req timeout  | 3.2 E2E trace     |
    |  3.5 Deprecation  | 2.8 Token budget  |
    |  2.5 Pool stats   | 4.1 uv/Poetry     |
    |                   | 4.3 Memory mgmt   |
    +-------------------+-------------------+
                        |
                    LOW IMPACT
```

---

## Part D — Recommended Execution Order

**Quick wins first** (can be done in parallel with Phase 1):
1. Task 1.5 — Fix bare except clauses (30 min)
2. Task 2.2 — Fix PermissionService httpx client (2 hours)
3. Task 2.7 — Add request timeout (2 hours)

**Critical path** (sequential):
1. Task 1.2 — ORM models (prerequisite for 1.1, 1.3, 1.6)
2. Task 1.1 — Split db_service.py into repositories
3. Task 1.3 — Auto tenant_id injection
4. Task 1.6 — Alembic migrations
5. Task 1.7 — Persist workflows to DB
6. Task 2.1 — Redis rate limiter
7. Task 2.3 — Extract embedding service
8. Task 4.7 — Encrypt API keys

**Can be parallelized** (independent of critical path):
- Task 2.4 — Redis caching (after 2.1 establishes Redis patterns)
- Task 3.1 — OpenAPI enhancement
- Task 3.4 — Grafana dashboards
- Task 3.6 — Test infrastructure

---

## Part E — Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|-----------|--------|-----------|
| ORM migration breaks existing queries | Medium | High | Run old and new code in parallel during migration; compare results |
| Embedding sidecar adds deployment complexity | Low | Medium | Provide docker-compose with sidecar pre-configured |
| Alembic migration conflicts with Java Flyway | Low | Medium | Use separate `bio_ai_` table prefix, never touch Java tables |
| Redis rate limiter adds Redis dependency for all endpoints | Low | Low | Fallback to in-memory if Redis is unreachable |
| API key encryption breaks existing integrations | Medium | High | Migration script to encrypt existing plaintext keys; support both formats during transition |

---

## Part F — Success Metrics

| Metric | Current | Phase 1 Target | Phase 4 Target |
|--------|---------|---------------|---------------|
| `db_service.py` lines | 1496 | < 50 (facade) | 0 (removed) |
| Test coverage | ~40% (est.) | 60% | 80% |
| Docker image size | ~4 GB | ~4 GB | < 800 MB |
| P95 latency (data-chat) | Unknown | Baselined | < 3s |
| Data loss on restart | Workflows, reports | None | None |
| Rate limit effectiveness | Single-instance only | Multi-instance | Multi-instance + tenant-aware |
| API key security | Plaintext in DB | Plaintext | AES-256-GCM encrypted |
