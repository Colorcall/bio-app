# Bio AI Service — Improvement & Refinement Plan

> Date: 2026-02-09
> Scope: Architecture review, modernization roadmap, PandaAI assessment

---

## 1. Current State Summary

### 1.1 Architecture

| Layer | Implementation | Status |
|-------|---------------|--------|
| **Web Framework** | FastAPI + Uvicorn | Stable |
| **LLM Integration** | OpenAI-compatible (DeepSeek, Qwen) + Mock fallback | Working, but pinned to old SDKs |
| **RAG** | Custom retriever → Qdrant vector store → LLM chain | Basic, no rerank/hybrid search |
| **Text2SQL** | Schema Linker → SQL Generator → Validator → Rewriter → Executor → Interpreter | Most mature module |
| **Workflow** | Custom DAG engine, in-memory store + MySQL persistence | Functional, not scalable |
| **Knowledge Base** | PDF/Word/Excel loader → splitter → BGE-small-zh embedder → Qdrant | Working |
| **Model Gateway** | Task-type routing, provider fallback, metrics | Good foundation |
| **Auth & Tenancy** | Redis OAuth2 token reuse from Java backend, tenant middleware | Solid |
| **Observability** | Prometheus metrics, JSON logging, audit logs | Good |

### 1.2 Key Weaknesses Identified

1. **Severely outdated dependencies** — `langchain==0.1.0`, `llama-index==0.9.30`, `openai==1.7.0` (current: LangChain v1.1+, LlamaIndex v0.12+, OpenAI v1.60+)
2. **No structured output / tool calling** — SQL generation relies on free-text prompts; no JSON schema enforcement
3. **No reranking or hybrid search** in RAG pipeline
4. **Workflow engine is custom & in-memory** — no graph-based state machine, no checkpoint/resume
5. **Embedding model is local-only** (BGE-small-zh 512-dim) — no API embedding fallback, no multilingual support
6. **No MCP (Model Context Protocol) support** — the emerging standard for tool/resource integration
7. **No agentic capabilities** — no autonomous multi-step reasoning, no tool-use loops
8. **No evaluation framework** — no automated quality measurement for RAG or Text2SQL beyond 15 manual test cases

---

## 2. Recent AI Developments (2025-2026) Relevant to This Service

### 2.1 Framework Evolution

| Development | Relevance | Impact |
|-------------|-----------|--------|
| **LangChain v1.1 + LangGraph v1** | LangChain v0.1 is EOL. LangGraph provides stateful agent graphs with checkpointing | **Critical** — current `langchain==0.1.0` blocks all modern features |
| **LlamaIndex v0.12+** | Property graph indexes, agentic RAG, workflow engine | **High** — current `llama-index==0.9.30` is 3 major versions behind |
| **OpenAI SDK v1.50+** | Structured outputs, tool calling, Responses API | **High** — enables reliable JSON output for Text2SQL |
| **MCP (Model Context Protocol)** | Standard for LLM ↔ tools/resources integration (adopted by OpenAI, Anthropic) | **Medium** — future-proofs tool integration |

### 2.2 Key Techniques Now Production-Ready

| Technique | What It Enables | Current Gap |
|-----------|----------------|-------------|
| **Structured Output / JSON Mode** | Guaranteed JSON schema compliance from LLMs | Text2SQL uses free-text → regex parsing |
| **Agentic RAG** | LLM decides whether to retrieve, what to retrieve, when to stop | Current RAG is single-shot retrieve → generate |
| **Hybrid Search (BM25 + Vector)** | Better recall for keyword-heavy biodiversity queries | Only vector similarity search |
| **Reranking (Cross-Encoder)** | Better precision after initial retrieval | No reranking at all |
| **Graph RAG / Knowledge Graphs** | Taxonomy/classification naturally forms a graph | Flat vector chunks only |
| **Tool Calling / Function Calling** | LLM orchestrates tools (search, SQL, analysis) | Manual workflow DAG required |
| **Evaluation Frameworks (RAGAS, DeepEval)** | Automated quality measurement | Only 15 manual Text2SQL test cases |

### 2.3 Model Landscape Shifts

| Shift | Impact |
|-------|--------|
| **DeepSeek V3/R1** | Cost-effective reasoning, strong Chinese support — already primary provider |
| **Qwen 2.5/3** | Improved structured output, function calling — good fallback |
| **Local models via Ollama** | For sensitive data, offline scenarios — not yet supported |
| **Embedding API services** | OpenAI/Cohere/Jina embeddings via API — faster, no GPU needed |

---

## 3. PandaAI Assessment

### 3.1 What PandaAI (PandasAI) Offers

PandasAI v3 (by Sinaptik AI) provides:
- **Natural language → DataFrame queries**: `df.chat("What is the average revenue?")` 
- **Semantic Data Layer**: Schema definitions with column descriptions and transformations
- **Data Connectors**: MySQL, PostgreSQL, CSV, Excel, BigQuery, Snowflake
- **Visualization**: Auto-generated charts from natural language
- **Agent mode**: Multi-step reasoning with skills
- **Docker Sandbox**: Secure code execution environment
- **LLM agnostic**: Via `pandasai-litellm` adapter

### 3.2 Overlap Analysis with bio-ai-service

| Capability | bio-ai-service (Current) | PandaAI | Verdict |
|-----------|-------------------------|---------|---------|
| **Text-to-SQL** | Custom pipeline (Schema Linker → SQL Gen → Validate → Execute) with permission injection, tenant filter, repair loop | Basic NL→SQL via DataFrame API, no permission/tenant support | **bio-ai-service is superior** |
| **SQL Security** | Read-only enforcement, AST-level permission injection, SQL injection detection | Code sandbox (Docker), but no SQL-level security | **bio-ai-service is superior** |
| **Multi-tenancy** | Built-in at every layer | None | **bio-ai-service is far ahead** |
| **Schema Linking** | Chinese synonym support, jieba tokenization, domain-specific biodiversity knowledge | Semantic layer with column descriptions | **PandaAI's semantic layer is interesting** |
| **Data Visualization** | VizSpec → ECharts (6 chart types, color schemes) | Built-in matplotlib/chart generation | **Comparable** |
| **RAG / Knowledge Base** | Full pipeline with Qdrant | None | **N/A — different domain** |
| **Workflow** | DAG engine with 9 node types | Agent with skills (simpler) | **Different paradigm** |

### 3.3 Verdict: Should You Add PandaAI?

**Recommendation: No, do not add PandaAI as a dependency.**

**Reasons:**

1. **Massive overlap, inferior security** — PandaAI's core value (NL→SQL/NL→DataFrame) directly overlaps with your Text2SQL pipeline, but lacks your security features (permission injection, tenant isolation, SQL validation).

2. **Dependency weight** — PandaAI pulls in its own LLM management, DataFrame layer, and execution sandbox, conflicting with your existing ModelGateway and pipeline architecture.

3. **Python version constraint** — PandaAI requires Python 3.8-3.11; your service targets 3.10+, but this limits future Python 3.12/3.13 adoption.

4. **Multi-tenancy gap** — PandaAI has zero multi-tenancy support. Retrofitting tenant isolation into its internals would be fragile and unmaintainable.

5. **Not production-grade for your use case** — PandaAI is designed for data scientists in notebooks, not for multi-tenant SaaS APIs with permission models.

### 3.4 What to Borrow from PandaAI Instead

Rather than adding PandaAI as a dependency, **adopt its best ideas** into your existing architecture:

| PandaAI Concept | How to Adopt |
|----------------|-------------|
| **Semantic Data Layer** | Extend `SchemaLinker` with a YAML/JSON schema definition file per datasource that includes column descriptions, business terms, relationships, and sample values |
| **Auto-visualization** | Enhance VizSpec with auto chart-type selection heuristics (detect time-series → line chart, categories → bar chart, proportions → pie chart) |
| **Conversational memory for data queries** | Add conversation context to Text2SQL pipeline so follow-up questions work ("now filter by year 2024") |
| **Sandboxed code execution** | For the `code` workflow node type, consider Docker-based sandboxing for safety |

---

## 4. Improvement & Refinement Plan

### Phase A: Dependency Modernization (Priority: CRITICAL, ~1 week)

**Goal**: Unblock all modern AI capabilities by upgrading core dependencies.

| Task | From | To | Risk |
|------|------|----|------|
| Upgrade `openai` SDK | `1.7.0` | `>=1.50.0` | Low — API compatible |
| Replace `langchain==0.1.0` | `0.1.0` | `langchain-core>=0.3` + `langchain-openai>=0.3` | Medium — import paths changed |
| Remove `llama-index==0.9.30` | `0.9.30` | Remove (unused in codebase) or upgrade to `>=0.12` | Low — verify actual usage |
| Upgrade `qdrant-client` | `>=1.7.0` | `>=1.12.0` | Low |
| Upgrade `httpx` | `0.26.0` | `>=0.28.0` | Low |
| Pin `pydantic>=2.5` | `2.5.3` | `>=2.9.0` | Low |

**Deliverables:**
- Updated `requirements.txt` with version bumps
- All existing tests pass (`pytest -q`)
- No breaking changes to API contracts

### Phase B: Structured Output for Text2SQL (Priority: HIGH, ~1 week)

**Goal**: Use LLM structured output to eliminate regex parsing and improve SQL generation accuracy.

**Changes:**
1. **SQL Generator** — Use OpenAI/DeepSeek `response_format` with JSON schema to get structured output:
   ```json
   {
     "thinking": "...",
     "sql": "SELECT ...",
     "explanation": "...",
     "confidence": 0.85
   }
   ```
2. **Result Interpreter** — Use structured output for BI analysis:
   ```json
   {
     "summary": "...",
     "insights": [...],
     "viz_spec": {"chart_type": "bar", "x_axis": "...", "y_axis": "..."}
   }
   ```
3. **Schema Linker LLM Refine** — Use structured output for table selection
4. **Fallback** — Keep current free-text generation as fallback when structured output unavailable

**Deliverables:**
- `sql_generator.py` uses structured output when provider supports it
- `result_interpreter.py` returns validated JSON
- Text2SQL eval suite accuracy improvement measured

### Phase C: RAG Quality Upgrade (Priority: HIGH, ~2 weeks)

**Goal**: Significantly improve knowledge base retrieval quality.

| Enhancement | Implementation |
|------------|---------------|
| **Hybrid Search** | Add BM25 index alongside Qdrant vector search; merge results with RRF (Reciprocal Rank Fusion) |
| **Reranking** | Add cross-encoder reranker (e.g., `bge-reranker-v2-m3` or API-based) after initial retrieval |
| **Agentic RAG** | LLM decides: retrieve → evaluate relevance → re-query if needed → answer (use LangGraph or custom state machine) |
| **Better Chunking** | Semantic chunking (split by meaning, not fixed size); parent-child chunks for context |
| **Embedding Upgrade** | Support API-based embeddings (OpenAI, Jina) alongside local BGE; upgrade to `bge-m3` (multi-lingual, 1024-dim) |

**Deliverables:**
- `retriever.py` supports hybrid search mode (feature flag)
- New `reranker.py` module
- Embedding provider abstraction (local / API)
- RAG evaluation with RAGAS or similar framework

### Phase D: Agentic Architecture with Tool Calling (Priority: MEDIUM, ~2 weeks)

**Goal**: Enable the LLM to autonomously orchestrate tools instead of requiring manual workflow construction.

**Implementation:**
1. **Tool Registry Upgrade** — Each tool declares an OpenAI function-calling schema:
   ```python
   @tool(
       name="search_knowledge_base",
       description="Search biodiversity knowledge base for relevant documents",
       parameters={
           "query": {"type": "string", "description": "Search query"},
           "kb_id": {"type": "string", "description": "Knowledge base ID"},
           "top_k": {"type": "integer", "default": 5}
       }
   )
   ```
2. **Agent Loop** — LLM receives user query + available tools → decides which tool(s) to call → processes results → answers or calls more tools
3. **Conversation Mode** — Add `/chat/agent` endpoint that supports multi-turn tool-use conversations
4. **Safety** — Tool execution respects tenant isolation, rate limits, and audit logging

**Deliverables:**
- `app/agent/` module with tool-calling agent implementation
- Function-calling schemas for: `search_kb`, `query_database`, `analyze_data`, `generate_report`
- Agent endpoint with streaming support

### Phase E: Semantic Data Layer for Text2SQL (Priority: MEDIUM, ~1 week)

**Goal**: Borrow PandaAI's semantic layer concept to improve SQL generation accuracy.

**Implementation:**
1. **Schema Definition Files** — Per-datasource YAML:
   ```yaml
   datasource: biodiversity_db
   tables:
     bio_plants:
       description: "Plant species records"
       columns:
         chinese_name: {description: "Chinese common name", examples: ["胡桃楸", "红松"]}
         protection_level: {description: "Protection level 1-3, 1=highest", type: "enum", values: ["1","2","3"]}
       relationships:
         - {table: bio_classification, join: "genus_id = bio_classification.id", type: "many-to-one"}
   ```
2. **Enhanced Schema Linker** — Feed semantic definitions into LLM prompt alongside raw schema
3. **Admin API** — CRUD for semantic layer definitions (per tenant)
4. **Auto-generation** — Tool to auto-generate initial schema definition from DB schema + sample data

**Deliverables:**
- `app/text2sql/semantic_layer.py` module
- API endpoints for schema definition management
- Improved Text2SQL accuracy on eval suite

### Phase F: Evaluation & Quality Framework (Priority: MEDIUM, ~1 week)

**Goal**: Automated quality measurement for all AI capabilities.

| Component | Evaluation Method |
|-----------|------------------|
| **Text2SQL** | Expand eval suite from 15 → 50+ cases; automated execution accuracy, valid SQL rate |
| **RAG** | RAGAS metrics: faithfulness, answer relevancy, context precision/recall |
| **Agent** | Task completion rate, tool selection accuracy, average steps to answer |
| **End-to-end** | User satisfaction proxy: answer accepted rate, follow-up question rate |

**Deliverables:**
- `tests/eval/` directory with evaluation frameworks
- CI-integrated eval runs on merge
- Dashboard/report for quality metrics over time

### Phase G: Workflow Engine Modernization (Priority: LOW, ~2-3 weeks)

**Goal**: Replace custom DAG engine with production-grade state machine.

**Options (ranked):**
1. **LangGraph** — Stateful graphs with checkpointing, built for AI agent workflows (recommended if LangChain ecosystem adopted)
2. **Temporal.io** — Heavy but production-proven workflow orchestration
3. **Custom improvement** — Add persistence, checkpointing, and retry to current engine

**Recommended approach**: If Phase D adopts tool calling, the workflow engine becomes less critical (agents replace simple workflows). Focus on:
- Adding persistence for execution state (MySQL-backed, not in-memory)
- Adding checkpoint/resume for long-running workflows
- Keeping the existing API contract

### Phase H: MCP Support (Priority: LOW, ~1 week)

**Goal**: Future-proof tool integration with Model Context Protocol.

**Implementation:**
- Expose bio-ai-service tools as MCP resources/tools
- Allow external MCP servers to be registered and used by agents
- Enables integration with IDEs, other AI assistants, etc.

---

## 5. Priority Matrix

```
                    HIGH IMPACT
                        │
     Phase B            │           Phase C
  (Structured Output)   │        (RAG Quality)
                        │
     Phase A ★          │           Phase D
  (Dependencies)        │      (Agentic Architecture)
                        │
 ───────────────────────┼──────────────────────── EFFORT
                        │
     Phase E            │           Phase F
  (Semantic Layer)      │        (Evaluation)
                        │
     Phase H            │           Phase G
  (MCP Support)         │     (Workflow Modernization)
                        │
                    LOW IMPACT
```

**Recommended execution order:**
1. **Phase A** (Dependencies) — unblocks everything else
2. **Phase B** (Structured Output) — immediate accuracy gains
3. **Phase C** (RAG Quality) — biggest user-facing improvement
4. **Phase E** (Semantic Layer) — quick win for Text2SQL
5. **Phase D** (Agentic Architecture) — major capability jump
6. **Phase F** (Evaluation) — can start in parallel with D
7. **Phase G** (Workflow) — only if agents don't replace it
8. **Phase H** (MCP) — future-proofing

---

## 6. Estimated Timeline

| Phase | Duration | Dependencies |
|-------|----------|-------------|
| A — Dependencies | 1 week | None |
| B — Structured Output | 1 week | Phase A |
| C — RAG Quality | 2 weeks | Phase A |
| E — Semantic Layer | 1 week | Phase A |
| D — Agentic Architecture | 2 weeks | Phase A, B |
| F — Evaluation | 1 week | Phase B, C |
| G — Workflow Modernization | 2-3 weeks | Phase D |
| H — MCP | 1 week | Phase D |

**Total**: ~8-10 weeks for all phases (Phases A+B+C+E can partially overlap)

---

## 7. Risk Mitigation

| Risk | Mitigation |
|------|-----------|
| LangChain v0.1 → v1 migration breaks RAG chain | Feature flag `use_legacy_langchain`; keep old `rag/chain.py` as fallback |
| Structured output not supported by DeepSeek/Qwen | Graceful fallback to free-text + regex parsing (current behavior) |
| Reranker adds latency | Feature flag `enable_rerank`; async reranking; cache frequent queries |
| Agent loop runs too many iterations | Max iteration limit (default: 5); cost budget per query |
| Dependency upgrade causes test failures | Run full eval suite before/after; staged rollout per module |

---

## 8. Summary

The bio-ai-service has a **solid foundation** with good multi-tenancy, security (permission injection), observability, and a comprehensive Text2SQL pipeline. However, it is **held back by severely outdated dependencies** (LangChain 0.1, LlamaIndex 0.9, OpenAI 1.7) that prevent adoption of modern AI capabilities.

**Top 3 highest-ROI improvements:**
1. **Dependency modernization** (Phase A) — prerequisite for everything
2. **Structured output for Text2SQL** (Phase B) — immediate accuracy + reliability gain
3. **RAG hybrid search + reranking** (Phase C) — biggest user-facing quality improvement

**PandaAI verdict**: **Do not add** — it overlaps heavily with existing Text2SQL, lacks multi-tenancy/security, and would increase complexity. Instead, adopt its semantic data layer concept as a lightweight enhancement to the existing Schema Linker.
