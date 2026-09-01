# yudao-module-plant

Plant monitoring module for the Yudao system. Provides backend APIs to manage plant monitoring sites, quadrats, monitoring records, and monitoring tasks, with multi-tenant support.

## Module Structure

- `yudao-module-plant-api`
  - Public API objects (VO/DTO) shared across modules.
- `yudao-module-plant-biz`
  - Controllers under `cn.iocoder.yudao.module.plant.controller.admin.*`
  - Services under `cn.iocoder.yudao.module.plant.service.*`
  - DAL objects and mappers under `cn.iocoder.yudao.module.plant.dal.*`

## Main Admin APIs (backend)

Base path: all admin endpoints now use `/admin-api/plant/**` (no public fallbacks).

- Monitor sites
  - `POST   /admin-api/plant/monitor-site/create`
  - `PUT    /admin-api/plant/monitor-site/update`
  - `DELETE /admin-api/plant/monitor-site/delete`
  - `GET    /admin-api/plant/monitor-site/get`
  - `GET    /admin-api/plant/monitor-site/page`
  - `GET    /admin-api/plant/monitor-site/export-excel`
- Quadrats
  - `POST   /admin-api/plant/quadrat/create`
  - `PUT    /admin-api/plant/quadrat/update`
  - `DELETE /admin-api/plant/quadrat/delete`
  - `GET    /admin-api/plant/quadrat/get`
  - `GET    /admin-api/plant/quadrat/page`
  - `GET    /admin-api/plant/quadrat/export-excel`
- Monitor records
  - `POST   /admin-api/plant/monitor-record/create`
  - `PUT    /admin-api/plant/monitor-record/update`
  - `DELETE /admin-api/plant/monitor-record/delete`
  - `GET    /admin-api/plant/monitor-record/get`
  - `GET    /admin-api/plant/monitor-record/detail`
  - `GET    /admin-api/plant/monitor-record/page`
  - `GET    /admin-api/plant/monitor-record/export-excel`
  - `GET    /admin-api/plant/monitor-record/download-template`
  - `GET    /admin-api/plant/monitor-record/export-by-type`
- Monitor tasks & task records
  - `.../monitor-task/**`, `.../monitor-task-record/**` (CRUD, page, export)
- Species tools (dictionary & monitor species tables)
  - `/admin-api/plant/species/**` search/find-or-create endpoints
  - `/admin-api/plant/monitor-species-tree|shrub|herb/list` for per-record species.

## Permissions

Admin endpoints are protected by permission keys, for example:

- Monitor sites: `plant:monitor-site:create|update|delete|query|export`
- Quadrats: `plant:quadrat:create|update|delete|query|export`
- Monitor records: `plant:monitor-record:create|update|delete|query|export`
- Monitor tasks: `plant:monitor-task:*`
- Monitor task records: `plant:monitor-task-record:*`

Configure menu and permissions according to the system docs:
- Function permission: https://doc.iocoder.cn/resource-permission/
- Data permission: https://doc.iocoder.cn/data-permission/

## Date/Time Handling

- Request/response fields using `LocalDateTime` follow the format:
  - `yyyy-MM-dd HH:mm:ss`
- Example: `2025-11-28 16:30:00`
- Plant monitor record VOs use:
  - `@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", shape = JsonFormat.Shape.STRING)`
  - `@DateTimeFormat(pattern = FORMAT_YEAR_MONTH_DAY_HOUR_MINUTE_SECOND)`

The frontend should send times in this format; Jackson + JavaTimeModule handle parsing globally.

## Excel Import/Export

- Excel exports use `ExcelUtils.write(response, fileName, sheetName, VO.class, data)`.
- Import templates:
  - `GET /admin-api/plant/monitor-record/download-template?type=1|2|3`
  - Use the same VO definitions as export to ensure header alignment.
- Import endpoints parse dates from Excel cells with a robust helper that supports:
  - `LocalDateTime`, `LocalDate`, `java.util.Date` and common string formats.

## Performance & Indexes

To support efficient querying, the following indexes are provided in:

- `sql/mysql/plant_monitor_indexes_20251128.sql`

Indexes:

- `plant_monitor_record`
  - `idx_plant_monitor_record_site_id` (`site_id`)
  - `idx_plant_monitor_record_quadrat_id` (`quadrat_id`)
  - `idx_plant_monitor_record_type_time` (`type`, `monitor_time`)
- Species subtables
  - `plant_monitor_species_tree`: `idx_plant_species_tree_record_id` (`record_id`)
  - `plant_monitor_species_shrub`: `idx_plant_species_shrub_record_id` (`record_id`)
  - `plant_monitor_species_herb`: `idx_plant_species_herb_record_id` (`record_id`)

## Modify Description (2025-11-28)

- Standardized plant admin routes to `/admin-api/plant/**`; removed public fallbacks.
- Enforced permission checks (`@PreAuthorize`) on plant monitor endpoints.
- Switched monitor record create/update to typed `@Valid` VOs; removed raw `Map` + manual `ObjectMapper` usage.
- Added transactions on monitor record update/delete service methods.
- Moved monitor record paging enrichment (site/quadrat names, species summaries) into service layer.
- Added dedicated index script for plant monitor tables to improve paging and aggregation performance.
