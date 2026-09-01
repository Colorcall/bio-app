# 植物监测 - 样地管理子模块（最终实施计划）

> 目标：在 **不影响现有植物监测（乔木/灌木/草本监测记录）功能** 的前提下，补齐“地点 → 样地 → 样方 →（样方物种清单）”主数据管理，并提供完整的导入导出能力。

## 1. 背景与现状

### 1.1 业务模型（已确认）

- **地点**：`place_name`
- **样地编号**：`place_code`
- **层级关系**：一个地点包含多个样地；一个样地包含多个样方；样方涉及物种（名录/基线）

### 1.2 当前表结构（sql/plant_monitor/01_core_schema）

现有植物监测核心表（当前实现均在使用）：

- `plant_monitor_site`：站点/样地载体（包含 `place_name/place_code` 字段）
- `plant_quadrat`：样方
- `plant_monitor_record`：监测记录主表（含冗余字段 + `monitor_data` JSON）
- `plant_monitor_species_tree/shrub/herb`：每次监测记录的物种明细（record_id 维度）

### 1.3 现状差距（必须先修复）

- `plant_monitor_site.place_name/place_code`：VO/DO/查询逻辑已支持，但 **create/update 时未落库**（导致“样地管理”不可靠）
- 缺少“样方物种清单（基线名录）”能力：当前只有“监测记录物种”（record_id 维度），无法在主数据层维护“样方默认物种清单”

---

## 2. 总体原则（确保不影响现有功能）

- **增量改造**：先补齐站点表落库字段，再新增独立“样方物种清单”表与接口。
- **兼容优先**：不删除、不重命名现有字段，不改变现有监测记录的存储结构与接口行为。
- **安全更新策略**：update 时对 `place_name/place_code` 采用“非空才更新”，避免把已有值覆盖为 `NULL`。
- **多租户默认**：新增表与新接口必须完整支持 `tenant_id` 隔离（遵循项目默认多租户实现）。

---

## 3. 里程碑（Milestones）

### M1：站点（样地载体）落库 place 字段（低风险、必须先做）

**目标**：让 `PlantMonitorSite` 的 create/update 真正写入 `place_name/place_code`，使地点/样地筛选与后续样地管理可靠。

**改动点**：

- 后端：`PlantMonitorSiteServiceImpl`
  - `createSite`：补充 `setPlaceName/setPlaceCode`
  - `updateSite`：采用“非空才更新”的安全策略
- 不改表结构、不改现有接口签名

**验收**：

- 新增站点时，数据库 `plant_monitor_site.place_name/place_code` 不再为空
- 更新站点时，未填写 place 字段不会覆盖原值
- 现有监测模块功能保持可用（列表/新增/编辑/导入导出）

---

### M2：新增“样方物种清单（基线名录）”表与后端能力（纯新增，不影响现有记录流程）

**目标**：在“样地管理”中可维护样方的默认物种清单，并支持导入导出。

#### 2.1 新增表：`plant_quadrat_species`

建议字段（最小可用）：

- `id` bigint PK
- `quadrat_id` bigint NOT NULL（关联 `plant_quadrat.id`）
- `type` tinyint NOT NULL（1乔木/2灌木/3草本）
- `plant_id` int NULL（优先使用）
- `plant_name_cn` varchar(100) NULL（冗余展示/导出）
- `plant_name_lat` varchar(100) NULL（冗余展示/导出）
- `remark` varchar(500) NULL
- `creator/create_time/updater/update_time/deleted/tenant_id`

唯一约束（推荐）：

- `(tenant_id, quadrat_id, type, plant_id)`

> 若导入场景允许 plant_id 为空，则需要补充“按中文名+拉丁名”去重策略（后端实现层处理）。

#### 2.2 后端接口（新增 Controller/Service/Mapper/VO）

建议路径：`/admin-api/plant/quadrat-species`

- `GET /page`：分页
- `GET /list-by-quadrat?quadratId=`：简化列表（给“从名录导入到监测记录”使用）
- `POST /create`：新增
- `PUT /update`：更新
- `DELETE /delete?id=`：删除
- `GET /export-excel`：导出
- `GET /download-template`：下载导入模板
- `POST /import-excel`：Excel 导入（返回成功/失败统计与明细）

权限点建议：

- `plant:quadrat-species:query/create/update/delete/export/import`

---

### M3：前端“样地管理”页面（可后置，但建议一起做以形成闭环）

> 现有 `src/views/plant/monitor/*` 为监测记录页面；样地管理属于主数据页面，建议新增独立视图。

#### 3.1 页面结构（无地图）

- 菜单：植物监测 → 样地管理
- 页面能力：地点筛选（place_name） → 样地列表（place_code） → 样方列表 → 样方物种清单（名录）

#### 3.2 交互建议

- 地点筛选：通过后端接口聚合 `place_name`（可新增简化接口，或前端基于站点列表去重）
- 样地列表：复用站点接口（UI 文案统一叫“样地”）
- 样方列表：复用样方接口（按 siteId 过滤）
- 物种名录：新接口 `quadrat-species`，支持导入/导出/模板下载

---

### M4：回归验证 + 文档更新

**回归范围（必须跑通）**：

- 乔木/灌木/草本：列表分页、详情、创建、更新、删除
- 监测记录：`export-excel`、`download-template`、`import-excel`
- 主数据：站点/样方 CRUD + 导出（原有）
- 新增：样方物种清单 CRUD + 导入导出

**文档**：

- 完成实现后，在项目根目录 `README.md` 增加一条 Modify Description（记录本次改动、涉及文件、测试说明）

---

## 4. 导入导出（模板与规则）

### 4.1 样地（站点）导入导出

- 导出：已存在（站点导出）
- 导入：建议新增（可选）
- 幂等键：`(tenant_id, place_name, place_code)` 或 `(tenant_id, code)`（取决于你们最终约束）

### 4.2 样方导入导出

- 导出：已存在
- 导入：建议新增（可选）
- 入口：优先在“某个样地详情页”导入（避免用户填错样地）

### 4.3 样方物种清单导入导出（M2 必做）

- 导出：按 `quadrat_id` 导出物种名录
- 导入：Excel/CSV，要求列头完全匹配模板
- 植物匹配优先级：`plant_id` > `中文名+拉丁名`
- 错误回执：逐行错误，不中断整批（输出行号、原因）

---

## 5. 风险与控制

- **风险：update 覆盖 place 字段为空**
  - 控制：update 时仅在入参非空才写入；为空则保留原值
- **风险：接口前缀不一致（/admin-api vs /plant）**
  - 控制：新增接口沿用现有 `PlantMonitorSiteController/PlantQuadratController` 的 `/admin-api/plant/...` 风格；需要时支持双路径映射，但不作为本计划的强制项
- **风险：新增表影响迁移**
  - 控制：新增表不影响现有逻辑；上线顺序为 M1→M2→M3

---

## 6. 验收标准（Definition of Done）

- `plant_monitor_site` 新增/编辑能正确持久化 `place_name/place_code`
- “样方物种清单”具备：列表、增删改、导入、导出、模板下载
- 现有植物监测（乔/灌/草记录）的主流程与导入导出保持正常
- 根目录 `README.md` 有本次 Modify Description，且包含测试说明
