# yudao-module-env · 环境监测模块

## 模块概述

`yudao-module-env` 是生物多样性系统中负责**环境监测数据管理**的顶层模块。  
涵盖监测站点的统一管理，以及水质、水文、气象三类监测记录的增删改查、Excel 导入导出和自动建站功能。

---

## 模块结构

```
yudao-module-env/
├── yudao-module-env-api/          # 对外 API 接口定义（当前暂无跨模块调用）
├── yudao-module-env-biz/          # 核心业务实现（环境监测站点 + 三类记录的集中表实现）
└── modules/
    ├── yudao-module-sw/           # 遗留水文监测子模块（sw 模块，独立运行）
    ├── yudao-module-shuizhi/      # 遗留水质监测子模块（含外部 API 同步）
    └── yudao-module-meteorology/  # 遗留气象监测子模块（含外部 API 同步）
```

> **说明**：`yudao-module-env-biz` 是重构后的集中实现，三个 `modules/` 下的子模块为原有遗留实现，
> 目前前端页面同时使用两套（见下方 API 端点说明）。

---

## 业务功能

### 1. 环境监测站点（`/env/station`）

统一管理三种类型的监测站点（水质监测 / 水文监测 / 气象监测）。

| 功能 | 说明 |
|------|------|
| 新增 / 编辑 / 删除 | 单条或批量操作 |
| 分页查询 | 支持按名称、类型、状态筛选 |
| Excel 导出 | 导出当前筛选结果 |
| Excel 导入 | 支持覆盖更新；自动同义纠正（如「水质检测」→「水质监测」） |

**数据库表**：`webgis_environmental_monitoring_station`  
**站点类型值**：`水质监测` / `水文监测` / `气象监测`

---

### 2. 水质监测记录（`/env/water-quality`）

对应集中表 `env_water_quality_record`，字段与原 `shuizhi_water_quality` 表一致。

| 功能 | 说明 |
|------|------|
| 新增 / 编辑 / 删除 | 含自动建站逻辑 |
| 分页查询 | 支持按站点 ID / 站点名称 / 日期筛选 |
| 站点名称去重查询 | 用于前端下拉联想 |
| Excel 导出 | 全字段导出 |
| Excel 导入 | 支持覆盖更新；自动解析多种日期格式；返回 `autoCreatedStations` 列表 |
| 导入模板下载 | 含示例行 |

**监测指标**：电池电压、TDS、COD、水温、溶解氧、浊度、电导率、叶绿素、蓝绿藻、pH、铵离子、氨氮、盐度、悬浮物、透明度

---

### 3. 水文监测记录（`/sw/hydrology`）

对应遗留子模块 `yudao-module-sw`，数据表为 `sw_hydrology_record`，同时 `yudao-module-env-biz` 中也维护集中表 `env_hydrology_record`。

| 功能 | 说明 |
|------|------|
| 新增 / 编辑 / 删除 | 含自动建站逻辑 |
| 分页查询 | 支持按站点 / 日期筛选 |
| Excel 导出 / 导入 | 支持覆盖更新；返回 `autoCreatedStations` |
| 导入模板下载 | 含示例行 |

**监测指标**：电池电压、累计流量、平均流速、平均流量、水深

---

### 4. 气象监测记录（`/meteorology/record`）

对应遗留子模块 `yudao-module-meteorology`，数据表为 `meteorology_record`，同时 `yudao-module-env-biz` 中也维护集中表 `env_meteorology_record`。

| 功能 | 说明 |
|------|------|
| 新增 / 编辑 / 删除 | 含自动建站逻辑 |
| 分页查询 | 支持按站点 / 日期筛选 |
| Excel 导出 / 导入 | 支持覆盖更新；返回 `autoCreatedStations` |
| 外部 API 自动同步 | `MeteorologyExternalApiSyncService` 定时拉取外部设备数据 |

**监测指标**：电池电压、风向、大气压力、气温、空气湿度、风速、雨量

---

## 自动建站机制

三类监测记录在**新增**或**导入**时，若站点不存在则自动创建，规则如下：

1. 按 `name + station_type + tenant_id + deleted=0` 查找已有站点 → 直接绑定
2. 按 `name + station_type + tenant_id + deleted≠0` 查找软删除站点 → 恢复后绑定
3. 以上均未命中 → 在 `webgis_environmental_monitoring_station` 中新建当前租户的同类型站点

导入接口在响应体中通过 `autoCreatedStations` 字段返回本次自动创建的站点名称列表，前端据此弹出提示。

**站点名称规范化**：去除各种异体空格（`\u00A0`、`\u3000` 等）、首尾空格，并将「国家自然保护区」统一替换为「国家保护区」。

---

## 多租户支持

- 监测记录 DO 均继承 `TenantBaseDO`，自动注入 `tenant_id`
- 站点查询和创建均携带 `AND tenant_id = ?` 过滤，确保租户间数据隔离
- `webgis_environmental_monitoring_station` 中同名站点在不同租户下彼此独立

---

## 数据库表

| 表名 | 用途 |
|------|------|
| `webgis_environmental_monitoring_station` | 统一的环境监测站点表 |
| `env_water_quality_record` | 水质监测记录集中表（env 模块） |
| `env_hydrology_record` | 水文监测记录集中表（env 模块） |
| `env_meteorology_record` | 气象监测记录集中表（env 模块） |
| `sw_hydrology_record` | 水文监测记录（遗留 sw 子模块） |
| `shuizhi_water_quality` | 水质监测记录（遗留 shuizhi 子模块） |
| `meteorology_record` | 气象监测记录（遗留 meteorology 子模块） |

---

## API 端点汇总

| 路径前缀 | 模块 | 说明 |
|----------|------|------|
| `/admin-api/env/station` | env-biz | 环境监测站点 CRUD |
| `/admin-api/env/water-quality` | env-biz | 水质监测记录（集中表） |
| `/admin-api/env/hydrology` | env-biz | 水文监测记录（集中表） |
| `/admin-api/env/meteorology` | env-biz | 气象监测记录（集中表） |
| `/admin-api/sw/hydrology` | yudao-module-sw | 水文监测记录（遗留，前端当前使用） |
| `/admin-api/shuizhi/water-quality` | yudao-module-shuizhi | 水质监测记录（遗留） |
| `/admin-api/meteorology/record` | yudao-module-meteorology | 气象监测记录（遗留，前端当前使用） |

---

## 技术栈

- **后端框架**：Spring Boot + MyBatis Plus
- **Excel 处理**：EasyExcel（`ExcelUtils`，Windows 下需 `autoCloseStream(true)`）
- **对象转换**：MapStruct（`EnvXxxRecordConvert`）
- **多租户**：`TenantContextHolder` + `TenantBaseDO`
- **权限**：Spring Security `@PreAuthorize` + `@ss.hasPermission`
- **接口文档**：Swagger 3（`@Tag` / `@Operation`）
