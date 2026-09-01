---
description: Text2SQL Upgrade Plan (Accuracy First, then Security)
owner: bio-ai-service
status: draft
updated: 2026-01-25
---

# Text2SQL Upgrade Plan (Accuracy First, then Security)

## 0. Background

This repo already has a functional Text2SQL pipeline:

- Schema context: `SchemaLinker` + `to_prompt()`
- SQL generation: `SQLGenerator`
- Safety validation: `SQLValidator` (includes sqlglot AST read-only validation)
- Multi-tenancy + row-level permission: `SQLRewriter` (`inject_tenant_filter_safe`, `inject_dept_filter_safe`)
- Execution: `SQLExecutor`
- Entry points:
  - `POST /data-chat/query`
  - `POST /data-chat/analyze`
  - workflow template and tool wrappers

This plan upgrades **accuracy first**, then hardens **security** without adding unnecessary agent “tools”.

### Guiding principles (from Vercel “remove 80% tools”)

- Prefer **better context** over more tools.
- Keep a **small number of high-leverage steps**.
- Consolidate duplicated orchestration so behavior is predictable and testable.

---

## 1. Goals & Non-goals

### 1.1 Goals (Priority A: Accuracy)

- Improve correct table/column selection.
- Improve join correctness.
- Reduce “Unknown table/column” runtime failures.
- Improve robustness on:
  - aliases
  - joins
  - CTE (`WITH`)
  - nested subqueries
  - `UNION` / aggregation queries

### 1.2 Goals (Priority B: Security)

- Stronger guarantees of tenant isolation.
- Safer and more correct permission filter injection across complex SQL.
- Clear, configurable fallback behavior (avoid “silent admin mode” in production).

### 1.3 Non-goals (for this plan)

- Full cost optimization / caching (can be added later after correctness is stable).
- Automatic schema migration or DB introspection beyond current datasource module.

---

## 2. Success metrics

- **Execution success rate** on evaluation set: +20% (relative) vs baseline.
- **Schema errors** (unknown table/column) reduced by 50% on evaluation set.
- **Join correctness**: measurable via “expected tables present” + optional golden SQL checks.
- **Security invariants**:
  - If a table has `tenant_id`, queries must include tenant filter (or be rejected), never omitted silently.
  - If dept permission is enabled and user is not admin, SQL must include dept filter when applicable.

---

## 3. Current pain points (observed from code)

- Orchestration logic is duplicated across:
  - `data_chat.py` (`/query`, `/analyze`)
  - `workflow/tools.py` (`SQLQueryTool`)
  - `workflow/templates/data_chat_bi.py`
- Workflow template injects dept filter using `inject_dept_filter` (unsafe) instead of `inject_dept_filter_safe`.
- SQL retry logic exists, but can be upgraded into a structured “repair” path.
- Prompt quality can be improved by emphasizing joins and high-signal columns.

---

# Phase A (Accuracy first)

## A1. Unify orchestration into a single pipeline module

### Deliverable

Create a single source of truth for Text2SQL execution.

### Implementation tasks

- **Create** `app/text2sql/pipeline.py` (name suggestion) with a primary function/class:
  - `Text2SQLPipeline.run(question, datasource, schema, user_ctx, options) -> PipelineResult`
- Centralize steps:
  - schema linking
  - prompt building
  - sql generation
  - validation/sanitize
  - permission injection (tenant/dept)
  - execute
  - error handling + retry/repair (Phase A3)
- **Refactor call sites** to use pipeline:
  - `app/api/v1/data_chat.py` (`/query` and `/analyze`)
  - `app/workflow/tools.py` (`SQLQueryTool`)
  - `app/workflow/templates/data_chat_bi.py`

### Acceptance criteria

- Behavior is consistent between `/query` and workflow tool.
- No loss of existing features:
  - query history / audit still recorded from API layer
  - result interpretation remains optional
- Unit tests updated/added for pipeline entry.

---

## A2. Upgrade schema context quality (the “semantic layer” equivalent)

### Deliverable

Improve `SchemaLinker.to_prompt()` output so the model gets better join hints and field semantics.

### Implementation tasks

- **Prompt structure** (recommended sections):
  - Database dialect
  - Linked tables list (name + comment)
  - Columns (prioritize “high-signal” columns: PK, FK, `name`, time fields, status fields)
  - **Join graph hints**:
    - list FK edges: `table.col -> ref_table.ref_col`
    - “recommended join paths” between primary tables when available
  - **Biodiversity domain rules** (short and precise):
    - existing rules like `bio_classification.type` usage (already referenced in README)

- **Schema linker scoring improvements**:
  - penalize/avoid obvious system tables unless user explicitly asks (configurable allowlist/denylist)
  - boost tables with `row_count > 0` when `include_stats=True`
  - ensure `primary_tables` feature remains first-class

### Acceptance criteria

- For representative biodiversity questions, `linked_schema.tables` includes expected tables.
- Prompt length is controlled (top_k + candidate_k still effective).

---

## A3. Structured SQL generation + deterministic repair loop

### Deliverable

Reduce flaky parsing and improve “repair from DB error” accuracy.

### Implementation tasks

- Update `SQLGenerator` to request structured output:
  - JSON: `{ "sql": "...", "tables": [...], "confidence": 0-1, "notes": "..." }`
- Add a lightweight parser that extracts JSON safely and falls back to existing `_extract_sql`.
- Implement a **repair path** (only when needed):
  - When execution fails with schema-related errors:
    - unknown table
    - unknown column
    - ambiguous column
    - bad join key
  - Provide the error + schema prompt to the model and ask for corrected SQL JSON.
- Keep `SQLValidator` as the gate.

### Acceptance criteria

- Retry/repair improves success rate on evaluation set.
- No multi-statement SQL is ever executed.

---

## A4. Evaluation harness (offline, deterministic)

### Deliverable

A repeatable benchmark that measures accuracy improvements.

### Implementation tasks

- Add a dataset file, e.g. `tests/fixtures/text2sql_eval_cases.json`:
  - `question`
  - `primary_tables` (optional)
  - `expected_tables` (minimum)
  - `must_include_filters` (e.g., tenant filter expectation)
  - optional `gold_sql`
- Add test runner, e.g. `tests/test_text2sql_eval.py`:
  - runs schema linking and checks expected tables are present
  - (optional) runs generation with mocked LLM for deterministic tests
- Add a benchmark script (optional) `scripts/text2sql_benchmark.py`:
  - run on real DB + real LLM (manual execution)
  - outputs JSON report with success rate, error types, timings

### Acceptance criteria

- CI-friendly tests remain deterministic (mock LLM).
- Local benchmark can be run manually for real-world evaluation.

---

# Phase B (Security hardening)

## B1. Make tenant/dept filter injection fully safe across complex SQL

### Deliverable

Permission injection should not break complex queries and should not miss eligible tables.

### Implementation tasks

- Upgrade `SQLRewriter` injection to apply across:
  - main SELECT
  - subqueries
  - CTEs
  - UNION branches
- Ensure “safe” injection:
  - only inject filter for tables that actually have the column
  - for alias references, inject with alias prefix
- Add tests:
  - CTE with multiple selects
  - UNION with two selects
  - nested subquery join

### Acceptance criteria

- All new tests pass.
- Injection never introduces syntax errors for supported patterns.

---

## B2. Production-safe permission fallback policy

### Deliverable

Avoid implicit “admin mode” fallback when permission service is unavailable (configurable).

### Implementation tasks

- Add config flag (example):
  - `permission_fallback_mode = ["admin", "deny", "skip_dept_only"]`
- Change `data_chat.py` pipeline usage:
  - If dept permission enabled and service fails:
    - in dev: allow fallback
    - in prod: default to deny (or skip dept but keep tenant)
- Ensure audit logs clearly record fallback decisions.

### Acceptance criteria

- Behavior is explicit and configurable.
- No silent privilege escalation in production configuration.

---

## B3. Tighten validator constraints (without harming accuracy)

### Deliverable

Reduce remaining SQL risk surfaces.

### Implementation tasks

- Ensure AST validation rejects:
  - multi statement
  - write operations
  - locking reads (`FOR UPDATE` already)
  - suspicious functions (optionally, config-driven)
- Add “table allowlist” option per datasource (optional, later).

### Acceptance criteria

- Validator blocks dangerous patterns with clear error messages.

---

# Step-by-step implementation order (recommended)

1. **A1** Unify pipeline (lowest risk, highest leverage)
2. **A2** Improve schema prompt + linker scoring
3. **A3** Structured output + repair loop
4. **A4** Evaluation harness + baseline report
5. **B1** Rewriter correctness across complex SQL
6. **B2** Permission fallback hardening
7. **B3** Validator tightening

---

# Rollout strategy

- Introduce feature flags for each phase where behavior changes.
- Keep old path behind a flag until evaluation results prove improvements.

---

# Notes for implementation

- Multi-tenancy is mandatory: tenant isolation must remain on by default.
- Avoid adding many new “agent tools”. Prefer better prompt context and a small repair loop.
