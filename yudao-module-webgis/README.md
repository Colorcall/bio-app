# WebGIS 模块

## 模块介绍

WebGIS 模块是 Yudao 系统的地理信息系统扩展，基于 ArcGIS JavaScript API 4.27 和 Vue 构建，支持多租户架构。
本模块实现了地图可视化、空间数据管理、图层控制等功能，允许用户在 Web 环境中进行地理信息的展示和分析。

## 主要功能

### 基础功能
- **地图设置**: 配置地图的基本参数，如初始中心点、缩放级别、默认底图等
- **图层管理**: 添加、编辑、删除和排序各种类型的图层（要素图层、图形图层、WMS、WFS等）
- **数据源管理**: 连接各种空间数据源（如 PostGIS、MySQL、Oracle等）

### 交互功能
- **地图浏览**: 平移、缩放、测量、查询等基本地图操作
- **空间分析**: 支持叠加分析、缓冲区分析等基本空间分析功能
- **数据可视化**: 支持多种数据可视化方式，如热力图、聚合图等

## 架构设计

本模块遵循 Yudao 系统的架构设计原则，包括：

1. **多租户支持**: 所有地图配置、图层和数据源都支持多租户隔离
2. **权限控制**: 使用 Yudao 的权限体系控制地图和图层的访问权限
3. **前后端分离**: 前端使用 Vue.js + ArcGIS JavaScript API，后端使用 Spring Boot
4. **数据持久化**: 支持将地图配置、图层信息存储到关系型数据库

## 技术栈

- **前端**: Vue.js + ArcGIS JavaScript API 4.27
- **后端**: Spring Boot + MyBatis Plus
- **数据库**: MySQL (支持 PostgreSQL + PostGIS 扩展)

## 应用场景

- **业务数据空间展示**: 可视化企业数据的地理分布
- **资产管理**: 展示和管理具有地理位置的资产
- **空间决策支持**: 提供空间分析和决策支持工具
- **地理信息分析**: 执行地理信息分析，如热点分析、路径优化等

## 使用说明

### 后端配置
1. 确保已安装相关依赖
2. 执行 `sql/webgis/01_webgis_schema.sql` 创建数据库表
3. 在 Yudao 系统中启用 WebGIS 模块

### 前端配置
1. 引入 ArcGIS JavaScript API
2. 配置地图组件
3. 设置权限和菜单

## 开发计划

1. [x] 基础架构搭建
2. [x] 地图设置管理
3. [x] 图层管理功能
4. [x] 数据源管理
5. [ ] 空间分析功能
6. [ ] 高级可视化效果

## 实现总结

### 后端组件

1. **模块结构**：遵循 Yudao 框架的规范，采用 API/BIZ 分离的设计
2. **核心实体**：
   - 地图设置 (Map Settings) - 配置地图的基本属性，如中心点、缩放层级、底图类型等
   - 图层 (Layers) - 管理各类空间数据图层，支持多种图层类型
   - 数据源 (Data Sources) - 连接到空间数据库，如 PostGIS、MySQL 等

3. **多租户支持**：
   - 所有实体都继承自 `TenantBaseDO`，确保租户数据隔离
   - SQL 脚本包含租户感知的索引和权限设置
   - 完全支持 Yudao 的 SaaS 多租户架构

4. **数据库设计**：
   - 创建了完整的 SQL 脚本，包含租户 ID 列
   - 定义了表之间的关系，确保数据完整性
   - 支持基于租户的查询优化

### 前端组件

1. **地图查看器**：
   - 使用 ArcGIS JavaScript API 的交互式地图组件
   - 图层控制、底图切换、测量工具等功能
   - 支持多种空间操作和可视化效果

2. **管理界面**：
   - 地图设置管理面板
   - 图层管理，支持筛选和预览
   - 数据源配置，支持连接测试
   - 完全集成 Yudao Admin UI 风格

3. **API 集成**：
   - 为所有实体类型提供 TypeScript 接口
   - 与后端的 RESTful 通信
   - 统一的错误处理和状态管理

## API 改进与测试

### 序列化优化

为了确保 WebGIS 模块 API 的稳定性和可靠性，我们实施了以下改进：

1. **Serializable 接口实现**:
   - 所有响应 VO 类(`MapSettingRespVO`、`LayerRespVO`、`DatasourceRespVO`等)现在都实现了 `java.io.Serializable` 接口
   - 添加了 `serialVersionUID` 以确保序列化兼容性
   - 改进了缓存和分布式系统中的对象传输效率

2. **日期时间格式化**:
   - 添加了 `JacksonConfig` 配置类，统一处理 `LocalDateTime` 的序列化格式
   - 日期时间现在以 `yyyy-MM-dd HH:mm:ss` 格式呈现，提高了可读性
   - 禁用了时间戳格式，避免前端解析困难

3. **全局异常处理**:
   - 实现了 `WebgisGlobalExceptionHandler` 统一处理 WebGIS 模块的异常
   - 针对常见序列化问题(如 `HttpMessageNotWritableException`)提供了详细错误信息
   - 改进了错误响应格式，便于前端调试

4. **Swagger 文档增强**:
   - 更新了 API 端点的文档说明，强调多租户支持
   - 完善了参数描述和响应示例
   - 提高了 API 的可发现性和易用性

### 测试策略

我们开发了全面的测试策略以验证 WebGIS 模块的功能：

1. **单元测试**:
   - `MapSettingControllerTest`: 验证控制器级别的功能
   - `MapSettingServiceImplTest`: 测试服务层的多租户数据隔离
   - `WebGISJsonSerializationTest`: 确保正确的 JSON 序列化
   - `WebgisGlobalExceptionHandlerTest`: 验证异常处理机制

2. **集成测试**:
   - 创建了 `api-test.sh` 测试脚本以验证端点响应
   - 测试了多租户数据隔离
   - 验证了错误处理和边界情况
   - 确认了序列化和反序列化功能正常工作

3. **手动测试**:
   - 实现了 `SerializationManualTest` 用于验证序列化功能
   - 测试了与 Jackson 配置的兼容性
   - 确认了所有 VO 类可以正确序列化和反序列化

### 多租户架构 (SaaS 支持)

本模块默认采用 Yudao 框架的多租户架构，实现了完整的 SaaS 支持：

1. **数据隔离**：
   - 所有 WebGIS 相关表（例如 webgis_layer、webgis_map_settings）都包含 tenant_id 字段
   - 通过 TenantBaseDO 继承确保所有数据操作都自动应用租户过滤
   - 每个租户的地图配置、图层和数据源都完全隔离，不会互相影响

2. **权限控制**：
   - 实现了基于 Yudao 权限体系的细粒度权限控制
   - WebGIS 资源与租户内其他资源权限体系一致
   - 管理员可以为不同角色分配不同的 WebGIS 功能权限

3. **配置隔离**：
   - 每个租户拥有独立的地图设置和基础配置
   - 租户可以定义自己的图层集合、底图样式和地图默认视图
   - 图层样式和可视化规则可以根据租户需求单独配置

4. **动态租户支持**：
   - 支持运行时动态切换租户上下文
   - 当用户在不同租户间切换时，地图和图层会自动加载对应租户的配置
   - 前端组件实现了租户上下文感知，自动适配当前用户的租户设置

5. **适配 SaaS 套餐方案**：
   - 可针对不同租户套餐级别提供不同的 WebGIS 功能
   - 基础套餐可使用有限图层和基础功能
   - 高级套餐可使用更多图层和高级空间分析功能

### 技术栈集成

- 后端：Spring Boot + MyBatis Plus，与 Yudao 核心框架完美结合
- 前端：Vue.js + ArcGIS JavaScript API，遵循 Yudao Admin UI 的设计规范
- 数据库：支持 MySQL（默认）和 PostgreSQL + PostGIS

### 下一步计划

1. **功能扩展**：
   - 添加空间分析工具
   - 支持 CSV/GeoJSON 导入
   - 创建高级可视化选项
   
2. **性能优化**：
   - 大数据量图层的渲染优化
   - 空间查询的性能调优

---

## Modify Description

### 2025-12-27: GeoServer + Leaflet Phase 1 Enhancement

**Backend Enhancements:**
- Added `getLegendGraphic` endpoint (`/webgis/geoserver/legend`) for fetching layer legend images from GeoServer
- Added `getCapabilities` endpoint (`/webgis/geoserver/capabilities`) for parsing WMS/WFS/WMTS capabilities
- Added `queryFeatures` endpoint (`/webgis/geoserver/wfs/query`) for WFS feature queries with CQL filter support
- Enhanced `GeoServerClient` with new methods: `getLegendGraphic()`, `getCapabilities()`, `getFeature()`
- Added `tenantId` field to `DatasourceRespVO` for tenant isolation validation

**Frontend Enhancements:**
- Enhanced existing layer control in Map Settings panel (地图设置 > 图层控制) with:
  - Legend graphics from GeoServer GetLegendGraphic endpoint
  - Inline opacity slider for each visible layer
  - Real-time opacity percentage display
- Added helper functions: `getLayerLegendUrl()`, `handleLegendError()`, `updateLayerOpacity()`
- Added CSS styles for enhanced layer control in `style.scss`

**Files Modified:**
- `GeoServerClient.java` - Added 3 new interface methods
- `GeoServerClientImpl.java` - Implemented new methods with connection pooling
- `GeoserverProxyController.java` - Added 3 new REST endpoints
- `DatasourceRespVO.java` - Added tenantId field
- `mapview/index.vue` - Enhanced layer control with legend and opacity
- `mapview/style.scss` - Added CSS for enhanced layer control

### Phase 2: Advanced GeoServer Features

**Backend Enhancements:**
- Added WMTS proxy endpoint (`/webgis/geoserver/wmts`) for WMTS tile requests
- Added parsed capabilities endpoint (`/webgis/geoserver/capabilities/parsed`) returning JSON instead of XML
- Added layer styles endpoint (`/webgis/geoserver/styles`) for fetching available styles per layer
- Added SLD style endpoint (`/webgis/geoserver/style`) for fetching raw SLD XML
- Created `GeoServerCapabilitiesService.java` for parsing WMS/WFS/WMTS GetCapabilities XML to JSON
- Enhanced `GeoServerClient` with new methods: `invokeWmts()`, `getLayerStyles()`, `getStyle()`

**Frontend Enhancements:**
- Added WMTS layer support in `LeafletMapComponent.vue`
- Added `loadWmtsLayers()` function for loading WMTS layers from GeoServer GWC
- Added `GeoServerLayerBrowser.vue` - Dialog component to browse GetCapabilities and select layers
- Integrated layer browser button in map view layer control panel

**New Files:**
- `GeoServerCapabilitiesService.java` - Parses GetCapabilities XML and returns simplified JSON with layer list, CRS, bounding boxes
- `GeoServerLayerBrowser.vue` - GeoServer layer selection dialog with datasource/service type selectors and layer table

**Files Modified:**
- `GeoServerClient.java` - Added 3 new interface methods for WMTS and styles
- `GeoServerClientImpl.java` - Implemented WMTS, getLayerStyles, getStyle methods
- `GeoserverProxyController.java` - Added WMTS, styles, and parsed capabilities endpoints
- `LeafletMapComponent.vue` - Added WMTS layer loading support
- `mapview/index.vue` - Integrated GeoServerLayerBrowser component and handler

### Modify Description (2025-12-27)
- Completed Phase 2 of GeoServer Leaflet upgrade plan
- Backend: WMTS proxy, GetCapabilities JSON parsing, layer styles endpoints
- Frontend: WMTS layer support, GeoServer Layer Browser dialog
- All Phase 2 features tested and working

### Modify Description (2026-01-19)
- Completed Phase 5 backend implementation: Export and Geocoding features
- **Export APIs**: Created GeoJSON, KML, and CSV export endpoints with proper MIME types and formatting
- **Geocoding APIs**: Integrated Nominatim for address search and reverse geocoding
- **Note**: Bookmark feature was removed as Map Setting already provides similar functionality
- All Phase 5 backend APIs tested and verified working correctly
- Test script: `tools/test-phase5-apis.sh`

### Modify Description (2025-01-19)
- Comprehensive module review completed
- Created `WEBGIS_UPDATE_PLAN_2025.md` with detailed enhancement roadmap
- Identified 15 enhancement areas across 4 new phases (Phase 5-8)
- Key recommendations: Feature export, CRS support, Geocoding, Spatial analysis tools, 3D visualization
- Quick wins identified: GeoJSON export, coordinate search, feature count display
