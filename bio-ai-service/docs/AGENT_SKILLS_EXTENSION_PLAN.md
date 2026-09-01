# Agent Skills Extension Plan for Data Chat and Data Analysis 20260315

> **Updated 2026-03-15** after deep code review of `app/agent/`, `app/api/v1/data_chat.py`,
> `app/text2sql/result_interpreter.py`, `app/services/analysis_service.py`,
> `app/workflow/tools.py`, `app/models/bi_output.py`, and `app/core/config.py`.

## 1. Goal

Build a reusable **agent skill framework** in `bio-ai-service` for `data-chat` and `data analysis` so that:

- the current analysis capability becomes more modular
- new agent skills can be added later with low coupling
- multiple skills can be composed in one request
- skill selection can be automatic or explicitly specified
- tenant isolation and data permissions remain enforced

This plan is focused on **backend design first**, while keeping future frontend and workflow integration straightforward.

---

## 2. Clarified Scope

### In scope

- Add a formal skill abstraction for agent-driven data analysis
- Refactor current `/data-chat/analyze` stage-2 analysis into skill-based orchestration
- Allow adding future skills without modifying core endpoint logic every time
- Reuse the same skill framework in:
  - `data-chat/analyze`
  - workflow `analyze_data` tool
  - agent loop `analyze_data` tool
  - future report generation / guided analytics
- Keep the system multi-tenant and permission-safe

### Out of scope for the first phase

- Full autonomous multi-step planning agent with long-horizon memory
- Unrestricted tool execution outside datasource/query permission boundaries
- Frontend visual redesign
- Cross-tenant skill sharing without explicit design

### Key design constraint (from code review)

The existing `app/agent/tools.py` already provides `ToolRegistry`, `ToolDefinition`,
`ToolResult` with OpenAI function-calling schema support. The `AgentLoop` in
`agent_loop.py` uses the `ToolRegistry` to discover and execute tools.

**The new skill framework must align with and extend this existing tool pattern, NOT
duplicate it.** Skills are a specialization of analysis tools — they operate on
permission-filtered query results and produce structured analysis outputs.

---

## 3. Current State Summary

## 3.1 Existing authoritative paths

### Data chat
- `app/api/v1/data_chat.py`
  - `/data-chat/query`
  - `/data-chat/analyze`
  - query history APIs

### BI response model
- `app/models/bi_output.py`

### Generic analysis/report service
- `app/services/analysis_service.py`

### Agent/workflow tools
- `app/agent/tools.py`
- `app/workflow/tools.py`

### Existing reusable components
- datasource manager
- Text2SQL pipeline
- SQL validation / execution
- result interpreter
- permission service
- audit and observability hooks

## 3.2 Current problem

The system already supports analysis, but the logic is spread across multiple places:

- inline stage-2 BI logic in `data_chat.py`
- generic prompt-driven analysis in `analysis_service.py`
- generic `analyze_data` workflow tool
- lightweight tool definitions in `app/agent/tools.py`

This makes future expansion harder because:

- there is no formal “skill” contract
- adding a new analysis mode risks duplicating logic
- analysis behavior is not centrally registered or routed
- workflow and API paths can diverge over time

---

## 4. Target Architecture

Introduce a new **Agent Skill Layer** between query execution and final BI/report assembly.

### Target flow

1. User calls `/data-chat/analyze`
2. System runs existing datasource + schema + permission + Text2SQL pipeline
3. Query result is passed into an **Agent Skill Orchestrator**
4. Orchestrator chooses one or more skills
5. Skills generate structured outputs
6. Outputs are merged into BI response / report / workflow result

### Core design principle

- **SQL/data access remains centralized and protected**
- **skills operate on permission-filtered result data or approved tools only**
- **skills are pluggable and discoverable through a registry**

---

## 5. Proposed Skill Model

## 5.1 Skill categories

Initial categories:

- `analysis`
- `visualization`
- `reporting`
- `followup`
- `diagnostic`
- `domain_biodiversity`

## 5.2 Skill types for first implementation

Recommended initial analysis skills:

- `summary_analysis`
- `trend_analysis`
- `comparison_analysis`
- `distribution_analysis`
- `ranking_analysis`
- `kpi_analysis`

Recommended second-wave skills:

- `correlation_analysis`
- `anomaly_analysis`
- `root_cause_hypothesis`
- `report_drafting`
- `chart_refinement`
- `biodiversity_risk_analysis`
- `conservation_priority_analysis`

## 5.3 Skill contract

Each skill should expose a consistent interface.

Suggested fields:

- `name`
- `description`
- `version`
- `category`
- `supported_intents`
- `input_schema`
- `output_schema`
- `priority`
- `enabled`

Suggested runtime methods:

- `can_handle(context) -> bool`
- `execute(context) -> SkillResult`
- `validate(context) -> None | raises`

---

## 6. Proposed New Backend Modules

## 6.1 Core modules

### `app/agent/skills/base.py`
Defines:

- `BaseAgentSkill`
- `SkillContext`
- `SkillResult`
- shared helper methods

### `app/agent/skills/registry.py`
Defines:

- `SkillRegistry`
- skill lookup by name
- skill lookup by intent/category
- enable/disable behavior

### `app/agent/skills/router.py`
Defines:

- `SkillRouter`
- automatic selection rules
- fallback behavior
- multi-skill composition order

### `app/agent/skills/orchestrator.py`
Defines:

- `AgentSkillOrchestrator`
- executes one or more skills
- merges outputs
- records metadata, timings, failures, fallbacks

## 6.2 Initial skill implementations

Suggested files:

- `app/agent/skills/summary_analysis.py`
- `app/agent/skills/trend_analysis.py`
- `app/agent/skills/comparison_analysis.py`
- `app/agent/skills/distribution_analysis.py`
- `app/agent/skills/ranking_analysis.py`
- `app/agent/skills/kpi_analysis.py`

## 6.3 Prompt assets

Suggested location:

- `app/agent/prompts/analysis_skills.py`

Or split by file:

- `app/agent/prompts/trend.py`
- `app/agent/prompts/comparison.py`
- etc.

Prompt assets should be centralized so API, workflow, and report generation reuse the same logic.

---

## 7. Proposed Data Structures

## 7.1 Skill context

The orchestrator should receive a structured context object containing:

- tenant info
- user info
- datasource info
- original question
- semantic analysis
- generated SQL
- safe SQL
- columns
- rows
- row count
- truncation info
- execution timings
- analysis mode
- optional requested skill
- optional skill options

## 7.2 Skill result

Suggested output fields:

- `skill_name`
- `skill_version`
- `summary`
- `insights`
- `recommendations`
- `warnings`
- `followups`
- `viz_override`
- `report_sections`
- `confidence`
- `debug_info`

The result should be structured enough to merge into BI output and future report APIs.

---

## 8. API Changes

## 8.1 Extend `AnalyzeRequest`

File:
- `app/models/bi_output.py`

Recommended new optional fields:

- `skill`: explicit skill name, e.g. `trend_analysis`
- `skillMode`: `auto` | `manual` | `hybrid`
- `skillOptions`: arbitrary per-skill options
- `enableRecommendations`: bool
- `enableNarrative`: bool
- `enableMultiSkill`: bool

Behavior:

- `auto`: system chooses best skill
- `manual`: use requested skill only
- `hybrid`: requested skill first, then fallback/complementary skills

## 8.2 Extend `BIOutput`

Recommended new optional fields:

- `skillUsed`
- `skillsExecuted`
- `recommendations`
- `warnings`
- `confidence`
- `reportSections`

These should be optional to avoid breaking the current frontend immediately.

---

## 9. Endpoint Refactor Plan

## 9.1 Refactor `/data-chat/analyze`

File:
- `app/api/v1/data_chat.py`

Current stage-2 responsibilities in this endpoint:

- semantic analysis
- viz spec generation
- insights generation
- follow-up generation

Refactor target:

- keep stage-1 query execution in endpoint/service layer
- move stage-2 analysis into `AgentSkillOrchestrator`

### New flow

1. validate datasource under tenant
2. run permission-safe Text2SQL pipeline
3. build `SkillContext`
4. run orchestrator
5. merge orchestrator output into `BIOutput`
6. audit chosen skills and timings

## 9.2 Keep `/data-chat/query` lightweight

Do not overload `/query` in phase 1.

If needed later:
- add `skill_preview` or lightweight post-query enrichment
- but keep current `/query` behavior stable initially

---

## 10. Workflow Integration Plan

## 10.1 Unify workflow `analyze_data`

File:
- `app/workflow/tools.py`

Current issue:
- workflow `analyze_data` uses generic prompting and can drift from `/data-chat/analyze`

Target:
- make `analyze_data` call the shared skill orchestrator

Benefit:
- same analysis logic in API and workflow
- less duplication
- easier maintenance and testing

## 10.2 Template upgrade

Files:
- `app/workflow/examples.py`
- `app/workflow/workflow_templates.py`

Add support for:

- explicit `skill`
- `skillMode`
- `skillOptions`

Example:
- trend workflow template
- KPI report workflow template
- biodiversity risk workflow template

---

## 11. Agent Tool Integration Plan

## 11.1 Align `app/agent/tools.py`

The existing tools already include:

- `query_database`
- `analyze_data`
- datasource listing

Refactor target:

- route `analyze_data` through the shared orchestrator
- optionally add skill-aware tools later:
  - `analyze_trend`
  - `analyze_distribution`
  - `draft_report`

Recommendation for phase 1:
- keep a single `analyze_data` tool with skill parameters
- avoid exploding tool count too early

## 11.2 Long-term agent model

Longer term, the agent can do:

- select datasource
- query data
- choose analysis skill
- refine chart/report
- propose follow-up analysis

But in the first release, keep planning simple and deterministic.

---

## 12. Multi-Tenancy and Security Requirements

This is mandatory.

### Rules

- skills must not bypass datasource tenant isolation
- skills must not query arbitrary data outside approved datasource scope
- skills must not bypass dept permission injection
- skills should analyze only:
  - pipeline output rows
  - or approved tool outputs that still enforce permissions

### Required guardrails

- pass `tenant_id` through `SkillContext`
- never let skills instantiate unrestricted DB access on their own
- if a skill needs more data, it must call approved query tools with the same permission path
- audit skill execution with tenant/user context

---

## 13. Observability and Audit Plan

Extend existing audit/trace coverage.

Record:

- selected skill(s)
- fallback skill usage
- skill execution durations
- skill-level failure reason
- confidence/warning flags
- whether output was auto or manual skill mode

Suggested audit additions:

- `skill_used`
- `skills_executed`
- `skill_mode`
- `skill_error`

---

## 14. Configuration Plan

Add optional config entries in `app/core/config.py`:

- `agent_skill_auto_select_enabled`
- `agent_skill_multi_enable`
- `agent_skill_default_timeout_seconds`
- `agent_skill_debug_enabled`
- `agent_skill_allowed_categories`

Optional later:

- tenant-level skill enablement
- per-skill rollout flags

---

## 15. Recommended Implementation Phases

## Phase 1: Skill framework foundation

Deliverables:

- base skill contract
- registry
- router
- orchestrator
- skill context/result models

Outcome:
- skills can be added without changing endpoint structure

## Phase 2: First 4-6 analysis skills

Deliverables:

- summary
- trend
- comparison
- distribution
- ranking
- KPI

Outcome:
- current BI analysis becomes structured and skill-driven

## Phase 3: `/data-chat/analyze` integration

Deliverables:

- refactor endpoint to use orchestrator
- extend request/response models
- keep backward compatibility

Outcome:
- main analysis API becomes extensible

## Phase 4: Workflow and tool unification

Deliverables:

- workflow `analyze_data` uses same orchestrator
- update workflow templates/examples
- align agent tools with skill params

Outcome:
- one shared analysis engine across code paths

## Phase 5: Report and domain skill expansion

Deliverables:

- report drafting skill
- biodiversity domain skills
- anomaly/correlation skills

Outcome:
- richer assistant-style analytics

---

## 16. Suggested File-Level Change Plan

## New files

- `app/agent/skills/base.py`
- `app/agent/skills/registry.py`
- `app/agent/skills/router.py`
- `app/agent/skills/orchestrator.py`
- `app/agent/skills/summary_analysis.py`
- `app/agent/skills/trend_analysis.py`
- `app/agent/skills/comparison_analysis.py`
- `app/agent/skills/distribution_analysis.py`
- `app/agent/skills/ranking_analysis.py`
- `app/agent/skills/kpi_analysis.py`
- `app/agent/prompts/analysis_skills.py`

## Modified files

- `app/api/v1/data_chat.py`
- `app/models/bi_output.py`
- `app/workflow/tools.py`
- `app/agent/tools.py`
- `app/services/analysis_service.py`
- `app/core/config.py`

Optional later:

- `README.md`
- frontend data analyze page

---

## 17. Testing Strategy

## Unit tests

- skill selection by intent
- skill registry lookup
- skill fallback behavior
- skill output merge behavior

## Integration tests

- `/data-chat/analyze` with auto skill mode
- `/data-chat/analyze` with manual skill mode
- workflow `analyze_data` path
- permission-safe query + skill chain

## Security tests

- tenant A cannot use tenant B datasource
- non-admin users still get dept filtering
- skills cannot bypass SQL validation and permission injection

## Quality tests

- trend questions choose trend skill
- ranking questions choose ranking skill
- outputs contain stable optional fields
- frontend remains compatible if it ignores new fields

---

## 18. Rollout Strategy

## Step 1

Implement framework behind feature flag.

## Step 2

Enable for `/data-chat/analyze` only in `auto` mode.

## Step 3

Validate logs, timings, and response quality.

## Step 4

Enable manual skill selection.

## Step 5

Adopt same orchestrator in workflow tools.

## Step 6

Add domain-specific biodiversity skills.

---

## 19. Recommended First Milestone

For the first coding milestone, implement:

- skill base models
- registry
- router
- orchestrator
- `summary_analysis`
- `trend_analysis`
- `comparison_analysis`
- `distribution_analysis`
- integrate `/data-chat/analyze`

This gives the project a real extensible foundation without too much initial complexity.

---

## 20. Final Recommendation

Do **not** continue adding analysis behavior directly inside `data_chat.py`.

Instead:

- move analysis behavior into a formal agent skill layer
- let `/data-chat/analyze`, workflow analysis, and future report generation all call the same orchestrator
- keep query execution and permission logic centralized and unchanged

This approach is the safest path to grow from “current BI analysis” into a true **assistant with expandable agent skills**.
