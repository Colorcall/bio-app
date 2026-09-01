# WebGIS模块SQL文件说明

## 目录结构

```
sql/webgis/
├── 01_core_schema/              # 核心表结构
│   └── 01_webgis_database_schema.sql    # WebGIS模块表结构（地图设置、图层、数据源）
├── 02_menu_config/              # 菜单配置
│   └── 00_webgis_complete_menu_import.sql  # WebGIS完整菜单权限配置
├── 04_force_default_map_setting.sql   # 强制设置默认地图配置
├── 05_webgis_permission_fix.sql       # （临时补丁，已废弃）
├── force_assign_webgis_permissions.sql  # （临时补丁，已废弃）
├── 00_webgis_full_init.sql.backup     # （旧版，已弃用）
└── fix_webgis_permissions.sql.backup  # （旧版，已弃用）
```

## 正确的导入顺序

在`reset_database.sh`中：

```bash
# 1. 导入核心表结构
sql/webgis/01_core_schema/01_webgis_database_schema.sql

# 2. 导入菜单配置
sql/webgis/02_menu_config/00_webgis_complete_menu_import.sql

# 3. 设置默认地图配置
sql/webgis/04_force_default_map_setting.sql
```

## 菜单权限映射（ID: 5054-5073）

### WebGIS主菜单 (5054)
- **ID**: 5054
- **名称**: WebGIS管理
- **Permission**: (空)
- **Type**: 1 (目录)

### 地图浏览 (5063)
- **ID**: 5063
- **Permission**: `webgis:map-view:view`
- **Component**: `webgis/mapview/index`

### 地图设置 (5055-5060)
- **5055**: 地图设置 - `webgis:map-setting:list`
  - **5056**: 地图设置查询 - `webgis:map-setting:query`
  - **5057**: 地图设置创建 - `webgis:map-setting:create`
  - **5058**: 地图设置更新 - `webgis:map-setting:update`
  - **5059**: 地图设置删除 - `webgis:map-setting:delete`
  - **5060**: 默认地图设置 - `webgis:map-setting:default`

### 图层管理 (5061, 5064-5068)
- **5061**: 图层管理 - `webgis:layer:list`
  - **5064**: 图层查询 - `webgis:layer:query`
  - **5065**: 图层新增 - `webgis:layer:create`
  - **5066**: 图层修改 - `webgis:layer:update`
  - **5067**: 图层删除 - `webgis:layer:delete`
  - **5068**: 图层导出 - `webgis:layer:export`

### 数据源管理 (5062, 5069-5073)
- **5062**: 数据源管理 - `webgis:datasource:list`
  - **5069**: 数据源查询 - `webgis:datasource:query`
  - **5070**: 数据源新增 - `webgis:datasource:create`
  - **5071**: 数据源修改 - `webgis:datasource:update`
  - **5072**: 数据源删除 - `webgis:datasource:delete`
  - **5073**: 数据源导出 - `webgis:datasource:export`

## 数据表

### webgis_map_setting
地图设置表，存储地图配置信息（中心点、缩放级别、底图类型等）

### webgis_layer  
图层管理表，存储地图图层信息（图层名称、类型、URL等）

### webgis_datasource
数据源管理表，存储GIS数据源连接信息（GeoServer、ArcGIS等）

## 历史问题修复

**问题**: 早期版本WebGIS菜单的permission字段错位
- 地图设置的permission被误设为`webgis:layer:query`
- 图层管理的permission被误设为`webgis:datasource:*`

**修复**: 2025-12-17重构SQL结构
- 将SQL文件拆分为`01_core_schema`和`02_menu_config`
- 使用`ON DUPLICATE KEY UPDATE`确保正确性
- 移除旧的`fix_webgis_permissions.sql`（该文件导致了权限错位）
