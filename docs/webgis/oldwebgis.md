# Old WebGIS (ArcGIS-based) – Structure & Functions

## 1. Overview

- **Purpose**: Provide GIS map display, layer management, and data visualization as a Yudao module.
- **Engine**: ArcGIS JavaScript API 4.27 + ArcGIS for Server services (FeatureLayer, WMS/WFS, etc.).
- **Architecture**: Follows Yudao API/BIZ split, multi-tenant data model, and permission system.
- **Stacks**:
  - Backend: Spring Boot + MyBatis-Plus + Yudao framework
  - Frontend: Vue3 + Element Plus + ArcGIS JS API
  - Database: MySQL (optionally PostgreSQL + PostGIS)

## 2. Backend Module Structure

Root: `yudao-module-webgis/`

- **`yudao-module-webgis-api/`**
  - API interfaces and VO definitions used by `yudao-server`.
  - Response VO classes (e.g. `MapSettingRespVO`, `LayerRespVO`, `DatasourceRespVO`) implement `Serializable` and define `serialVersionUID`.

- **`yudao-module-webgis-biz/`**
  - Controllers, Services, DAOs, DOs, VOs implementing WebGIS logic.
  - Follows Yudao conventions (controller / service / mapper / domain / vo packages).

- **`sql/webgis/`**
  - DDL/DML scripts for WebGIS tables (including tenant-aware columns and indexes).

- **`README.md`**
  - Describes module purpose, tech stack, entities, multi-tenant support, and testing strategy.

## 3. Key Backend Domain Concepts

### 3.1 Map Setting

- **Table**: `webgis_map_setting` (documented in `docs/webgis/README.md`).
- **Main fields**:
  - `id` – primary key
  - `name` – map setting name
  - `center_longitude`, `center_latitude` – default map center
  - `zoom_level` – initial zoom level
  - `basemap_type` – default basemap (e.g. streets, satellite)
  - `enabled` – whether this setting is active
  - `is_default` – whether this is the default map setting for the tenant
  - `remark` – comments
  - `tenant_id` – tenant isolation
- **Responsibilities**:
  - Provide per-tenant default map configuration.
  - Enforce **single default per tenant** (when one is set to default, others are cleared).

### 3.2 Layer

- **Table**: e.g. `webgis_layer` (inferred from README and code).
- **Responsibilities**:
  - Manage layers that will appear in the ArcGIS mapview.
  - Support multiple layer types:
    - `feature` – ArcGIS FeatureLayer
    - `graphics` – client-side GraphicsLayer
    - `wms` – OGC WMS services
    - `wfs` – OGC WFS services
    - `basemap` – basemap layers
    - `vector-tile` – vector tile layers
  - Store URLs, rendering info, visibility, and ordering.
  - All data is tenant-aware via `tenant_id` / `TenantBaseDO`.

### 3.3 Datasource

- **Table**: e.g. `webgis_datasource` (inferred).
- **Responsibilities**:
  - Describe connections to backend data sources:
    - Spatial DB (PostGIS, MySQL, Oracle, SQL Server)
    - Potentially external services.
  - Stores JDBC URL, driver, username, password (or references) and tenant information.
  - Used for querying business data and serving it to the map as ArcGIS FeatureLayer/graphics.

### 3.4 Multi-tenant & Permissions

- All WebGIS DOs inherit from `TenantBaseDO` to automatically apply tenant filters.
- All tables include `tenant_id`.
- Integrates with Yudao permission system:
  - WebGIS menus and operations are protected by function permissions.
  - Data and configuration visibility follow tenant and role rules.

## 4. Configuration – ArcGIS & Datasources

File: `yudao-server/src/main/resources/application-module-webgis.yaml`

- **ArcGIS config** (`webgis.arcgis`):
  - `api-key` – ArcGIS JavaScript API key (can be empty in dev, must be configured in production).

- **Basemap config** (`webgis.basemap`):
  - `default-type` – default basemap type (e.g. `streets`).

- **Spatial reference** (`webgis.spatial-reference`):
  - `default-wkid` – default WKID (default `4326`, WGS84).

- **Layer types** (`webgis.layer-types`):
  - Static dictionary defining layer type keys and display names:
    - `feature`, `graphics`, `wms`, `wfs`, `basemap`, `vector-tile`.

- **Datasource types** (`webgis.datasource-types`):
  - Built-in datasource definitions:
    - `postgis` – `org.postgresql.Driver`, test query `SELECT postgis_version()`
    - `mysql` – `com.mysql.cj.jdbc.Driver`, test query `SELECT 1`
    - `oracle` – `oracle.jdbc.driver.OracleDriver`, test query `SELECT 1 FROM DUAL`
    - `sqlserver` – `com.microsoft.sqlserver.jdbc.SQLServerDriver`, test query `SELECT 1`

## 5. Frontend – ArcGIS-based Map & Management UIs

### 5.1 Core Map Viewer Component

File: `yudao-ui/yudao-ui-admin-vue3/src/components/WebGIS/MapComponent.vue`

- **Goal**: Encapsulate ArcGIS map logic as a reusable Vue3 component.

- **Key dependencies**:
  - `@/utils/arcgis-config` – helper functions:
    - `getArcGISConfig()` – ArcGIS key/portal configuration.
    - `initArcGIS()` – load ArcGIS JS API via `window.require`.
    - `getTenantMapDefaults(tenantId)` – tenant-specific default center/zoom/UI.
  - `getTenantId()` – read current tenant from auth context.

- **Initialization flow**:
  1. Component `onMounted` calls `initMap()`.
  2. `initMap()`:
     - Sets `loading = true`.
     - Gets current `tenantId` and tenant-specific default map config.
     - Loads ArcGIS API via `initArcGIS()`.
     - Uses `window.require` to load:
       - `esri/config`
       - `esri/Map`
       - `esri/views/MapView`
       - `esri/widgets/LayerList`
       - `esri/widgets/DistanceMeasurement2D`
       - `esri/widgets/AreaMeasurement2D`
     - Configures `esriConfig.apiKey` and optional `portalUrl`.
     - Creates `Map` with `basemap` from tenant defaults or props.
     - Creates `MapView` with container, map, center, zoom, and UI components.
     - Adds `LayerList` widget into `#layerList`.
     - Creates `DistanceMeasurement2D` and `AreaMeasurement2D` widgets bound to the view.
     - Registers click event to emit `click` with map coordinates + tenant.
     - On `view.when`, emits `loaded` and sets `loading = false`.

- **Tools & interactions**:
  - Zoom controls (zoom in / out).
  - Reset view to tenant default center/zoom.
  - Basemap switcher (streets / satellite / hybrid / topo / gray / osm).
  - Measurement tools:
    - Toggle distance or area measurement (adds/removes measurement widget in `bottom-right`).
  - Layer panel:
    - Show/hide ArcGIS `LayerList` in a styled side panel.

- **Multi-tenant behavior**:
  - Reads `tenantId` from auth.
  - Watches `tenantId` changes and re-initializes the map when tenant switches.

### 5.2 WebGIS Views in Admin UI

Directory: `yudao-ui/yudao-ui-admin-vue3/src/views/webgis/`

- **`map/`** – Map settings management pages.
  - CRUD for `webgis_map_setting` (name, center, zoom, basemap, default flag, enabled).
  - Ensures single default per tenant.

- **`layer/`** – Layer management pages.
  - CRUD for WebGIS layers (type, URL, name, visibility, order, style options).
  - Supports multiple types: vector, raster, WMS/WFS, etc.

- **`datasource/`** – Datasource management pages.
  - CRUD for datasource connections (DB or service), type-based forms.
  - Connection test feature using provided `driver` and `test-query`.

- **`mapview/`** – Map viewer and advanced tools.
  - Orchestrates `MapComponent` with UI widgets:
    - Layer control (including layer order and visibility).
    - Map configuration selector.
    - Datasource switcher.
    - Legend, vector filter, measurement tools.
  - Integrates with backend map settings, layers, and datasources using REST APIs.

## 6. Infrastructure & Quality

- **Serialization & JSON**:
  - All main VO classes implement `Serializable` and provide `serialVersionUID`.
  - `JacksonConfig` unifies `LocalDateTime` JSON format (`yyyy-MM-dd HH:mm:ss`) and disables timestamps.

- **Global exception handling**:
  - `WebgisGlobalExceptionHandler` handles WebGIS-specific errors.
  - Improves messages for serialization issues (e.g. `HttpMessageNotWritableException`).

- **Swagger & API docs**:
  - Enhanced API annotations for WebGIS endpoints.
  - Clearly documents multi-tenant support and response structures.

- **Testing strategy**:
  - **Unit tests**:
    - Controller tests (e.g. `MapSettingControllerTest`).
    - Service tests verifying multi-tenant filtering (e.g. `MapSettingServiceImplTest`).
    - JSON serialization tests (`WebGISJsonSerializationTest`).
    - Exception handler tests (`WebgisGlobalExceptionHandlerTest`).
  - **Integration tests**:
    - `api-test.sh` for endpoint responses and multi-tenant behavior.
  - **Manual tests**:
    - `SerializationManualTest` ensuring VO classes serialize/deserialize correctly.

## 7. Summary

The **old WebGIS** implementation is a complete, ArcGIS-based GIS module tightly integrated into the Yudao system. It provides:

- Tenant-aware map settings, layers, and datasources.
- A rich ArcGIS MapView with measurement, basemap switching, and layer control.
- Consistent error handling, serialization, and documentation.

This document serves as a reference for the legacy ArcGIS engine while we introduce a new GeoServer + Leaflet engine in the same module.
