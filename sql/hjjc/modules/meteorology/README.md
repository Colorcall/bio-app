# 气象监测模块 SQL 配置

## 目录结构

```
sql/meteorology/
├── 00_meteorology_complete_import.sql    # 完整导入脚本（推荐使用）
├── 01_core_schema/                       # 数据库表结构
│   └── 01_meteorology_database_schema.sql
├── 02_menu_config/                       # 菜单配置
│   └── 01_meteorology_menu.sql
├── 03_sample_data/                       # 示例数据（预留）
└── README.md                             # 本文档
```

## 快速开始

### 方式一：完整导入（推荐）

```bash
cd sql/meteorology
mysql -u root -p biodiversity < 00_meteorology_complete_import.sql
```

### 方式二：分步导入

```bash
# 1. 创建数据库表
mysql -u root -p biodiversity < 01_core_schema/01_meteorology_database_schema.sql

# 2. 配置菜单
mysql -u root -p biodiversity < 02_menu_config/01_meteorology_menu.sql
```

## 数据库表说明

### meteorology_record（气象监测记录表）

| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | bigint | 主键 |
| station_id | varchar(100) | 站点标识（设备ID） |
| station_name | varchar(100) | 站点名称（抓吉/四合） |
| record_date | datetime | 记录日期 |
| battery_voltage_v | decimal(10,2) | 电池电压（V） |
| wind_direction_deg | decimal(10,2) | 风向（°） |
| atmospheric_pressure_hpa | decimal(10,2) | 大气压力（hpa） |
| air_temperature_c | decimal(10,2) | 空气温度（℃） |
| air_humidity_pct | decimal(10,2) | 空气湿度（%） |
| wind_speed_ms | decimal(10,2) | 风速（m/s） |
| rainfall_mm | decimal(10,2) | 雨量（mm） |

**索引：**
- `idx_station_date`: (station_id, record_date)
- `idx_record_date`: (record_date)
- `idx_tenant_id`: (tenant_id)

## 菜单结构

```
气象监测（目录）
├── 气象监测总览（页面）
│   ├── 记录查询（按钮）
│   ├── 记录导出（按钮）
├── 抓吉站监测（页面）
│   ├── 记录查询（按钮）
│   ├── 记录导出（按钮）
│   └── 数据同步（按钮）
└── 四合站监测（页面）
    ├── 记录查询（按钮）
    ├── 记录导出（按钮）
    └── 数据同步（按钮）
```

## 权限标识

| 功能 | 权限标识 |
|------|----------|
| 气象监测目录 | `meteorology:main` |
| 气象监测总览 | `meteorology:all:list` |
| 抓吉站监测 | `meteorology:zhuaji:list` |
| 四合站监测 | `meteorology:sihe:list` |
| 记录查询 | `meteorology:record:query` |
| 记录导出 | `meteorology:record:export` |
| 数据同步 | `meteorology:record:sync` |

## 数据迁移

脚本会自动检测并迁移旧表 `qx_meteorology_record` 的数据到新表 `meteorology_record`。

迁移条件：
- 旧表存在
- 新表中不存在相同 `station_id` 和 `record_date` 的记录

## 外部API配置

气象监测支持从外部API同步数据，需要配置以下环境变量：

```bash
# 抓吉站
EXTERNAL_API_MET_AUTH_ZHUAJI=<token>

# 四合站
EXTERNAL_API_MET_AUTH_SIHE=<token>
```

## 前端路由

| 页面 | 路由路径 | 组件路径 |
|------|----------|----------|
| 气象监测总览 | `/meteorology/all` | `meteorology/all/index` |
| 抓吉站监测 | `/meteorology/zhuaji` | `meteorology/zhuaji/index` |
| 四合站监测 | `/meteorology/sihe` | `/meteorology/sihe` | `meteorology/sihe/index` |

## 验证安装

执行SQL后，可以通过以下方式验证：

### 1. 检查表是否创建成功
```sql
SHOW TABLES LIKE 'meteorology_record';
DESC meteorology_record;
```

### 2. 检查菜单是否配置成功
```sql
SELECT id, name, type, parent_id, path, permission 
FROM system_menu 
WHERE name LIKE '%气象%' AND deleted = 0
ORDER BY parent_id, sort;
```

### 3. 检查角色权限
```sql
SELECT COUNT(*) AS granted_menus
FROM system_role_menu rm
JOIN system_menu m ON rm.menu_id = m.id
WHERE rm.role_id = 1 
  AND m.name LIKE '%气象%' 
  AND m.deleted = 0;
```

## 故障排除

### 问题1：菜单未显示
- 检查用户角色是否有权限
- 清除浏览器缓存并重新登录
- 检查菜单的 `visible` 和 `status` 字段

### 问题2：数据同步失败
- 检查环境变量 `EXTERNAL_API_MET_AUTH_*` 是否配置
- 检查Token是否过期
- 查看后端日志获取详细错误信息

### 问题3：旧数据未迁移
- 检查旧表 `qx_meteorology_record` 是否存在
- 手动执行迁移SQL
- 检查是否有重复数据导致插入失败

## 相关文档

- 模块代码位置：`yudao-module-env/modules/yudao-module-meteorology/`
- 前端代码位置：`yudao-ui/yudao-ui-admin-vue3/src/views/meteorology/`
- API文档：参考后端 Controller 注释

## 更新日志

- **2026-02-02**: 创建规范的SQL目录结构，整理分散的SQL文件
- **2025-01-22**: 添加外部API同步功能
- **2024-12**: 初始版本，支持抓吉站和四合站监测
