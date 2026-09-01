# Plant Module Improvement Plan

Date: 2025-11-28
Module: yudao-module-plant (api, biz)

## Objectives
- Improve security (route scoping, permissions) and multi-tenancy adherence.
- Reduce controller complexity; move business assembly to service/convert.
- Fix N+1 queries and improve pagination performance.
- Standardize validation, date handling, and logging.
- Harden Excel export/template; add DB indexes; add tests and docs.

## Scope
- Controllers under `cn.iocoder.yudao.module.plant.controller.admin.*`.
- Services in `service/*` and related mappers in `dal/mysql/*`.
- No functional changes to public website APIs (if any) unless specified.

## Architectural Principles
- Controllers thin; services own orchestration; mappers simple.
- All write ops transactional; read ops batched where needed.
- Honor tenant line by default; explicitly opt-out only for global dictionaries.

## Decision 1: Public vs Admin Routes
- Rationale: Admin CRUD must stay behind `/admin-api/*` + permission checks. Public fallbacks risk bypassing auth and tenant controls.
- Decision: Remove public fallbacks from admin controllers. Keep only `/admin-api/plant/*` mappings.
- Actions:
  1) Replace `@RequestMapping({"/admin-api/...", "/plant/..."})` with `/admin-api/...` only.
  2) Remove `@PermitAll` from admin controllers.
  3) Ensure `@PreAuthorize` expressions are enabled for create/update/delete/query.

## Decision 2: When to allow unauthenticated endpoints
- Rationale: Unauthenticated should be rare and read-only (e.g., downloading import templates) and still tenant-aware.
- Guidance:
  - Only allow unauth for non-sensitive, read-only assets (e.g., template download) and public dictionaries.
  - Prefer authenticated access for all admin data even if read-only.
- Actions:
  1) Review each `@PermitAll` usage; remove from data endpoints.
  2) For true public assets, add explicit caching and rate limits (future task).
## Roadmap & Milestones

### Phase 1: Security, Validation, Transactions, Logging (Day 1–2)
- Re-scope routes to `/admin-api/plant/*`; remove public fallbacks.
- Remove `@PermitAll` from admin controllers; re-enable `@PreAuthorize` on CRUD/query/export.
- Controllers accept typed `@Valid` VO; remove `Map<String,Object>` + manual ObjectMapper.
- Add `@Transactional(rollbackFor=Exception.class)` to update/delete paths touching subtables.
- Replace `System.out` with `Slf4j` logger; standardize error handling.
- Ensure Jackson `LocalDateTime` format is configured globally.

### Phase 2: Performance & Controller Thinness (Day 2–3)
- Move record enrichment (site/quadrat names, monitorData shaping) into service/convert.
- Implement batched species aggregation for pagination:
  - `SELECT * FROM species_* WHERE record_id IN (...)` per type.
  - Group by `record_id`; compute counts and top 3 names; map to VO.
- Keep controller orchestration-only; no DB calls.

### Phase 3: Excel & Indexes (Day 3)
- Add `Content-Disposition` for downloads; stream large exports.
- Reuse VO annotations as single source of headers for export/template.
- Introduce import validation skeleton (bean validation + row error report).
- Apply DB indexes (see below) via SQL migration.

### Phase 4: Tests & Docs (Day 4)
- Unit tests for service create/update/delete (with species subtables).
- MockMvc tests for controllers including pagination filters.
- Multi-tenant tests (different `tenant-id` in header/context).
- Update module docs & project README Modify Description.

### Phase 2 Progress (2025-11-28)
- Extracted monitor record paging enrichment (monitorData parsing, site/quadrat name backfill, speciesCount/speciesSummary) from controller into `PlantMonitorRecordServiceImpl.getMonitorRecordPageWithStats`.
- Simplified `PlantMonitorRecordController.getMonitorRecordPage` to delegate to the service, keeping controller thin.
- Behavior of the `/admin-api/plant/monitor-record/page` API is preserved while improving layering and testability.

### Phase 3 Progress (2025-11-28)
- Reviewed plant Excel export/template endpoints (`Site`, `Quadrat`, `MonitorRecord`, `Task` controllers): all use `ExcelUtils.write(...)` with proper `@PreAuthorize` export permissions and no public fallbacks.
- Added DB index script `sql/mysql/plant_monitor_indexes_20251128.sql` to optimize common filters:
  - `plant_monitor_record`: indexes on `(site_id)`, `(quadrat_id)`, `(type, monitor_time)`.
  - Species subtables `plant_monitor_species_tree|shrub|herb`: indexes on `(record_id)`.
- These indexes support faster paging and species aggregation without changing any Java code or APIs.
