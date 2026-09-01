# Wiki Knowledge Integration Plan (Refined v2)

> Refined after auditing `bio-ai-service/app/` — substantial backend wiring already exists but has critical bugs and missing frontend surfaces. This plan focuses on **fixing, filling gaps, and productionizing**, not rebuilding.

---

## 1. Reality Check: What Already Exists

| Component | Status | File | Notes |
|-----------|--------|------|-------|
| Wiki module (CRUD, ingest, LLM generation) | ✅ Done | `app/wiki/` | 5 pages in DB, 3 tables |
| `WikiContextProvider` (RAG helper) | ✅ Done | `app/wiki/hybrid.py` | **Has critical bug** (see §2) |
| RAG chain wiki injection | ✅ Done | `app/rag/chain.py:251-267` | Wiki context merged into system prompt |
| Analysis service wiki enrichment | ✅ Done | `app/services/analysis_service.py:241-252` | Gated by `wiki_enrich_analysis` flag |
| Report generator wiki section | ✅ Done | `app/services/analysis_service.py:1360-1393` | Renders HTML block |
| Auto-promote analysis → wiki page | ✅ Done | `analysis_service.py:1486` | `wiki_auto_ingest_analysis_results` |
| Auto-ingest document → wiki | ✅ Done | `knowledge_service.py:582` | `wiki_auto_ingest_on_document_process` |
| Wiki ingest async job | ✅ Done | `app/wiki/jobs.py` | Handles URL/document/analysis sources |
| Feature flags | ✅ Done | `app/core/config.py:77-86` | 4 toggles wired |
| **Semantic search** | ❌ Missing | — | Only keyword `LIKE` search exists |
| **Vector embeddings for wiki** | ❌ Missing | — | Pages not embedded |
| **Frontend wiki RAG toggle** | ❌ Missing | `workbench/index.vue` | UI shows "启用 RAG 检索" only |
| **Frontend wiki source display** | ❌ Missing | — | Sources merged but not rendered separately |
| **Wiki search/suggest endpoints** | ❌ Missing | `app/api/v1/wiki.py` | Only list/get exists |
| **Data chat wiki integration** | ❌ Missing | `data_chat.py` | Not wired |
| **Usage analytics** | ❌ Missing | — | No tracking of wiki hit rate |

---

## 2. Critical Bugs Found (Must Fix First)

### Bug #1: Wiki context is NEVER injected (status mismatch)
**File**: `app/wiki/hybrid.py:94`
```python
return self._repo.list_pages(
    tenant_id=tenant_id,
    keyword=query[:200],
    status="published",   # ← BUG: DB stores "active", not "published"
    limit=max_pages,
)
```
**Impact**: Every wiki RAG call silently returns empty. Analysis enrichment, report enrichment, and chat wiki injection are all **non-functional** today despite flags being on.

**Fix**: Change to `status="active"` (or make it configurable).

### Bug #2: Keyword search is too brittle
`list_pages` uses `title LIKE '%query%' OR summary LIKE '%query%'`. A user asking _"白鹳的栖息地在哪里?"_ will not match a page titled _"东方白鹳"_ because the full query string isn't a substring.

**Fix**: Tokenize the query (jieba or simple split), search per-token, rank by token overlap. Proper fix = vector search (Phase 2).

### Bug #3: Feature flags default to False
`wiki_enabled=False` in `config.py` but `WIKI_ENABLED=true` in `.env`. Works locally, but **any deployment missing env vars silently disables all wiki features**. Document this clearly.

### Bug #4: Global singletons are not tenant-safe for hot config changes
`_wiki_context_provider` is a process-wide singleton reading `settings.wiki_enabled` at call time — OK, but if flags move to per-tenant DB config later, this needs refactor.

---

## 3. Integration Targets (Refined)

### Target A — AI Workbench (`AI工作台`)
Three tabs exist: **智能对话 / 数据问答 / 工作流**. Wiki must be available in the first two.

| Feature | Where it lives | Effort |
|---------|----------------|--------|
| Toggle "启用 Wiki 百科检索" in RAG panel | `workbench/index.vue` right sidebar | S |
| Pass `use_wiki` flag from frontend → `/chat/completions` | `chat.ts` API + `chat_service.py` | S |
| Render "Wiki 引用" section alongside "文档引用" | workbench chat message component | M |
| Click-through: Wiki source chip → opens page in drawer | new `WikiPageDrawer.vue` | M |
| Data-chat (SQL question): suggest wiki terms for ambiguous entity names | `data_chat.py` | M |

### Target B — Data Analysis (`数据分析`)
Backend enrichment already exists but is broken (Bug #1). Frontend surfacing missing.

| Feature | Where it lives | Effort |
|---------|----------------|--------|
| Fix hybrid.py status bug | `wiki/hybrid.py:94` | XS |
| Show "相关百科" panel on analysis result page | `bio-ai/analysis/detail.vue` | M |
| Auto-extract entities (species/sites) from analysis → wiki lookup | new `app/wiki/entity_linker.py` | L |
| "Promote to Wiki" manual button (bypass auto flag) | analysis detail + `wiki.py` endpoint | S |

### Target C — Report Generation (`报告生成`)
Wiki HTML section already exists in `analysis_service.py:1360`. Mostly needs validation + UI.

| Feature | Where it lives | Effort |
|---------|----------------|--------|
| Verify Bug #1 fix unblocks report enrichment | — | — |
| Per-report checkbox "附加 Wiki 背景知识" | report generate dialog | S |
| Inline wiki citations `[Wiki: 东方白鹳]` in body text | `report_generator.py` prompt template | M |
| Append "参考文献 / Wiki" section with deep links | existing code path | S |
| Export reports including wiki references to Word/PDF | export service | M |

---

## 4. Revised Phased Roadmap

### Phase 0 — Hotfix (0.5 day) — **Start immediately**
Goals: Make already-built features actually work.
- [ ] Fix `hybrid.py` status filter (`published` → `active`)
- [ ] Add integration test: analysis with `wiki_enrich_analysis=true` must include Wiki section
- [ ] Add backend log: _"wiki context injected: N pages, M chars"_ for observability
- [ ] Document feature flags in `bio-ai-service/docs/` (what each flag does, default state)
- [ ] Smoke test report generation with wiki enabled

**Deliverable**: Existing analysis/report/chat wiki enrichment verifiably works end-to-end.

### Phase 1 — Semantic Search Foundation (3–5 days)
Goals: Replace brittle `LIKE` search with vector search.

- [ ] Add `bio_ai_wiki_page_embedding` Qdrant collection (or reuse existing collection with `source=wiki` filter)
- [ ] On wiki page create/update: embed `title + summary + first 500 chars` using existing embedding service
- [ ] Backfill job: `python -m app.wiki.embed_backfill` for existing pages
- [ ] Add `/ai-api/v1/wiki/search` endpoint — hybrid (vector + keyword BM25-style) with score fusion
- [ ] Update `WikiContextProvider._search_relevant` to call new semantic search
- [ ] Add tenant isolation test (tenant A's pages must not leak into tenant B's context)

**API contract**:
```
POST /ai-api/v1/wiki/search
{ "query": "白鹳栖息地", "top_k": 5, "category": null, "min_score": 0.3 }
→ { "results": [{ "page_id", "title", "slug", "summary", "score", "match_type": "vector|keyword|hybrid" }] }
```

**Deliverable**: Wiki context relevant to natural-language queries.

### Phase 2 — Frontend Wiki in AI Workbench (3 days)
Goals: Make wiki visible and toggleable from the chat UI.

- [ ] Add `useWiki` boolean to chat request payload (default: follow server flag)
- [ ] RAG panel: new switch "启用 Wiki 百科检索" (stored in pinia + localStorage)
- [ ] Message component: parse `sources` array, render wiki sources as distinct pill/chips with 📖 icon
- [ ] `WikiPageDrawer.vue`: side drawer showing page content when chip clicked
- [ ] Add "仅查 Wiki" quick action button below chat input (skip RAG, query wiki only)
- [ ] Unit test: toggle off → request has `use_wiki:false` → no wiki sources in response

**Deliverable**: User can see and control wiki usage in chat.

### Phase 3 — Analysis Integration Surfacing (3 days)
Goals: Expose existing backend enrichment in the UI.

- [ ] Analysis detail page: new "相关百科" tab showing sources used
- [ ] Show "Wiki 知识已注入" badge on analysis results where `wiki_enrich_analysis` fired
- [ ] Manual "促进为 Wiki 页面" button → calls wiki ingest with `source_type=analysis`
- [ ] Entity linker v1: regex-based scan for known species/site names from a small seed list
- [ ] Add per-analysis toggle `enrich_with_wiki` overriding the global flag

**Deliverable**: Analysts can see and control wiki integration per-analysis.

### Phase 4 — Report Generation Polish (2 days)
Goals: Improve wiki presence in the final deliverable.

- [ ] Prompt change in `report_generator.py`: instruct LLM to cite wiki pages inline as `[Wiki: <title>]`
- [ ] Post-processing: convert `[Wiki: X]` markers into hyperlinks to wiki pages in HTML
- [ ] Add "参考 Wiki" table of contents entry at top of wiki section
- [ ] Export parity: ensure `.docx`/`.pdf` exports preserve wiki references
- [ ] Report template variants: "学术型 (含 Wiki)" vs "快报型 (不含 Wiki)"

**Deliverable**: Reports cite wiki knowledge as first-class references.

### Phase 5 — Observability & Iteration (2 days)
Goals: Measure and improve.

- [ ] New table `bio_ai_wiki_usage_log` (tenant_id, query, page_ids, source_feature, score, used, ts)
- [ ] Log every wiki context injection (chat/analysis/report)
- [ ] Dashboard widget (existing statistics page): "Wiki 引用统计" — top pages, hit rate, empty-context rate
- [ ] Weekly report: pages with zero usage = candidates for `status=stale`
- [ ] A/B flag: chat with vs without wiki → compare thumbs-up rate

**Deliverable**: Data-driven decisions on what wiki pages are useful.

---

## 5. Non-Goals (Explicit)

- **Not** rebuilding RAG — we reuse existing Qdrant/embedding stack
- **Not** changing wiki schema — current 3 tables are sufficient
- **Not** multi-lingual translation — wiki is zh-CN only for now
- **Not** wiki versioning UI — already tracked in DB, not exposed yet
- **Not** cross-tenant wiki sharing — tenant isolation is non-negotiable

---

## 6. Risks & Mitigations

| Risk | Likelihood | Mitigation |
|------|-----------|------------|
| Semantic search adds latency to every chat | Medium | Cache top queries; timeout → skip wiki |
| Wiki pages contain LLM hallucinations | High | Keep `quality_score`, require review before `status=active`; add "待审" status |
| Embedding backfill stresses Qdrant | Low | Run async, rate-limited |
| Tenant leak | Critical | Integration test in Phase 1 (non-negotiable gate) |
| Feature-flag sprawl | Medium | Consolidate 4 flags into a single `wiki_integration_mode: off\|read\|read_write\|full` in Phase 5 |

---

## 7. Immediate Next Step

**Do Phase 0 today** — one-line fix in `hybrid.py` + verification. This unblocks the three features already coded but silently broken. Est. 30 minutes + testing.

Then confirm priority for Phase 1 vs Phase 2:
- **Phase 1 first** = better relevance, invisible to users initially
- **Phase 2 first** = visible UI improvement, but using brittle keyword search

**Recommendation**: Phase 0 → Phase 2 (ship visible value using current search) → Phase 1 (upgrade search under the hood) → Phases 3/4/5.
