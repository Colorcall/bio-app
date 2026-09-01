# GeoServer + Leaflet WebGIS Plan (Dual-Engine, Option A)

This document describes how to extend the existing WebGIS module to support **two map engines in one module**:

- **Old engine**: ArcGIS JS + ArcGIS for Server (already implemented)
- **New engine**: GeoServer + Leaflet

Tenants/maps can choose which engine to use via configuration (e.g. `engineType`).

---

## 1. Goals & Principles

- **Single module, dual engine**: Reuse current WebGIS module, add a new engine instead of creating a separate module.
- **Multi-tenancy first**: All new entities/APIs respect existing tenant isolation (tenant_id, TenantBaseDO).
- **Backward compatible**: Existing ArcGIS-based maps continue working without changes.
- **Gradual migration**: Admin can configure some maps to use GeoServer + Leaflet, others still use ArcGIS.
- **Security**: GeoServer credentials are hidden behind backend proxies, no direct credentials in frontend.

---

## 2. Domain Model Adjustments (Shared)

### 2.1 Map Setting / MapView: Engine Type

Extend the existing map configuration entity (e.g. `webgis_map_setting` or map-view config) to include:

- `engine_type` (or similar field):
  - `arcgis` – use existing ArcGIS JS engine.
  - `geoserver-leaflet` – use new GeoServer + Leaflet engine.

Behavior:

- If `engine_type` is null/empty → default to `arcgis` (for backward compatibility).
- Frontend mapview reads this field and decides which map component to mount.

### 2.2 Layer: Provider / Engine

Extend existing layer entity (e.g. `webgis_layer`) with fields that support GeoServer:

- `provider_type` or `engine_type` for each layer:
  - `arcgis` – FeatureServer/MapServer, etc.
  - `geoserver` – WMS/WFS/WMTS from GeoServer.
- GeoServer-specific fields, for layers tied to GeoServer:
  - `geoserver_datasource_id` – link to a GeoServer datasource config.
  - `workspace` – GeoServer workspace.
  - `store` – datastore name.
  - `layer_name` – layer name (e.g. `workspace:layer` or separate fields).
  - `service_type` – `wms`, `wfs`, `wmts`.
  - Optional: `style_name`, `format`, `srs`.

Layers remain tenant-aware (`tenant_id`) and continue using Yudao’s permission model.

### 2.3 Datasource: Add GeoServer

Extend the existing datasource model to support GeoServer as a new type.

- In `application-module-webgis.yaml` add a new datasource type:
  - Key: `geoserver`
  - Name: `GeoServer`
- In datasource entity/table add fields (or a JSON config) for GeoServer:
  - `base_url` – e.g. `http://10.10.192.18:8080/geoserver`.
  - `workspace` (optional default).
  - `auth_type` – e.g. `basic`.
  - `username`, `password` – stored server-side only; never exposed to frontend.
  - `tenant_id` – to tie GeoServer access to a tenant.

Datasources for DB (PostGIS/MySQL etc.) continue to work as before; GeoServer is an additional type.

---

## 3. Backend – GeoServer Integration & Proxy APIs

### 3.1 Configuration Properties

Extend `application-module-webgis.yaml` with GeoServer properties:

```yaml
webgis:
  geoserver:
    base-url: "" # default GeoServer base URL
    username: "" # default/basic user (override by datasource if needed)
    password: "" # default password
    connect-timeout-ms: 5000
    read-timeout-ms: 15000
```

Implement `WebgisGeoServerProperties` to bind this configuration.

### 3.2 GeoServer Client / Service

Create a small service (e.g. `GeoServerClient` in BIZ module) responsible for:

- Building WMS/WFS/WMTS URLs based on datasource + layer config.
- Attaching authentication (Basic Auth) using datasource credentials.
- Calling GeoServer **from backend**, not from frontend.

This client will be used by proxy controllers and (optionally) by capabilities parsers.

### 3.3 Proxy Controllers

To keep credentials server-side and preserve tenant isolation, add proxy endpoints under
`/admin-api/webgis/geoserver/**`.

Suggested endpoints:

1. **WMS proxy**

   - `GET /admin-api/webgis/geoserver/wms`
   - Query parameters: `layerId`, plus standard WMS query params (`service`, `request`, `layers`, etc.)
   - Logic:
     - Resolve layer by `layerId` and tenant; ensure layer belongs to current tenant.
     - Use `geoserver_datasource_id` to load datasource and credentials.
     - Forward request to GeoServer WMS, map/override `LAYERS`, `FORMAT`, etc. as needed.
     - Stream binary response (images) back to client.

2. **WFS proxy**

   - `GET /admin-api/webgis/geoserver/wfs`
   - Similar pattern; can map to `GetFeature` requests and return JSON/GeoJSON.
   - Optionally convert response to pure GeoJSON for frontend consumption.

3. **Capabilities & layer metadata**
   - `GET /admin-api/webgis/geoserver/wms/capabilities?datasourceId=...`
   - Use `GeoServerClient` to call `GetCapabilities` once, parse and return simplified JSON:
     - Layer name, title, CRS list, bounding boxes.
   - This is used by the admin UI when configuring GeoServer layers.

All these endpoints must:

- Respect current tenant context (only datasources/layers of that tenant).
- Use Yudao-wide error/exception handling.
- Log important operations via system log module, if necessary.

---

## 4. Frontend – Leaflet-based Map Engine

### 4.1 New Leaflet Map Component

Create a new component, e.g.:

- `yudao-ui-admin-vue3/src/components/WebGIS/LeafletMapComponent.vue`

Responsibilities:

- Initialize a Leaflet map instead of ArcGIS MapView.
- Use the same high-level props/events as `MapComponent` where possible:
  - Props: `mapId`, `initialView`, `height`.
  - Emits: `loaded`, `click`, `error`.
- Read tenant default map configuration from existing APIs (`MapSetting`) just like ArcGIS engine.

Features (initial version):

- **Basemap**:

  - Use Leaflet tile layers (e.g. OpenStreetMap) as base.
  - Map existing basemap types to Leaflet tile URLs (`streets`, `satellite`, etc.), configurable via frontend config file.

- **Layer support**:

  - For each WebGIS layer with `provider_type = geoserver`:
    - If `service_type = wms`: create `L.tileLayer.wms` using backend proxy URL,
      e.g. `/admin-api/webgis/geoserver/wms?layerId=xxx` + standard params.
    - If `service_type = wfs`: either
      - use `fetch` from `/admin-api/webgis/geoserver/wfs` and display as `L.geoJSON` (vector layer), or
      - let backend already return GeoJSON.

- **Tools & controls**:

  - Zoom controls (Leaflet default + custom buttons if needed).
  - Reset view to tenant default center/zoom.
  - Layer toggle: maintain a list of Leaflet layer references and show a simple layer control panel (visibility toggle, order).
  - Basic measurement (phase 1): choose a lightweight Leaflet measurement plugin or simple custom draw + lat/lng distance calculations.

- **Events**:
  - Map click → emit `click` with `lat`, `lng`, and `tenantId`.
  - Map ready → emit `loaded` with center/zoom.
  - Errors in initialization or layer loading → emit `error`.

### 4.2 Engine Selection in Mapview

In `src/views/webgis/mapview/index.vue` (or equivalent main mapview):

- Fetch map configuration from backend (already done for ArcGIS engine).
- Check `engine_type` field:
  - `arcgis` or default: render `<MapComponent ... />` (existing ArcGIS implementation).
  - `geoserver-leaflet`: render `<LeafletMapComponent ... />`.

Ensure:

- Non-map UI widgets (toolbar, layout, menus) are shared across engines.
- Only engine-specific parts (map component, legend retrieval) are branched.

### 4.3 Layer & Datasource Management UI Adjustments

In `src/views/webgis/layer/` and `src/views/webgis/datasource/`:

- **Datasource forms**:

  - When `type = geoserver`, show fields: `baseUrl`, `workspace`, `username`, `password`, etc.
  - Provide a button to test connection or load `GetCapabilities` summary.

- **Layer forms**:
  - When `provider_type = geoserver`:
    - Allow selecting datasource (`geoserver_datasource_id`).
    - Allow choosing layer from capabilities list (workspace + layer name).
    - Allow choosing `service_type` (WMS / WFS / WMTS) and default style/format.

Front-end only uses proxy URLs; it never sees raw GeoServer credentials.

---

## 5. Functional Parity Steps

After basic GeoServer + Leaflet mapping works, progressively add parity with ArcGIS engine.

### 5.1 Legend

- Use GeoServer `GetLegendGraphic` for WMS layers.
- Backend or frontend approach:
  - Simple: front-end constructs image URL via proxy (e.g. `/admin-api/webgis/geoserver/wms/legend?layerId=...`).
  - Or backend provides legend URLs in layer metadata.
- Display legend images in a panel similar to current ArcGIS Legend widget.

### 5.2 Vector Filters & Attribute Queries

- For WFS/vector layers:

  - Option A: **Backend-driven filtering**
    - Frontend sends filter requests to `/admin-api/webgis/geoserver/wfs/query` with filter parameters.
    - Backend translates filters into GeoServer/WFS (e.g. CQL) and returns GeoJSON.
  - Option B: **Client-side filtering** (for small datasets)
    - Load full GeoJSON once and apply filters on client via JavaScript.

- Reuse or adapt existing vector filter widget logic to operate on Leaflet/GeoJSON layers.

### 5.3 Measurement, Search & Drawing

- **Measurement**:

  - Integrate a Leaflet measurement plugin or implement custom measurement overlay.
  - Provide distance and area measurement similar to ArcGIS measurement tools.

- **Drawing & editing** (later phase):

  - Use a Leaflet draw plugin (e.g. `leaflet-draw`) for sketching polygons/lines/points.
  - Optionally send drawn geometries to backend for analysis or persistence.

- **Search** (optional):
  - For address/geocode: use a geocoding service (OSM/Nominatim or enterprise service) via backend proxy.
  - For feature search: call backend attribute query endpoints and zoom to matching features.

---

## 6. Multi-tenancy, Permissions, and Logs

- Ensure all new GeoServer-related entities and APIs include `tenant_id` and use Yudao’s tenant filters.
- Permissions:
  - New function permissions for:
    - GeoServer datasource management
    - GeoServer layer management
    - GeoServer-based mapview
  - Align with existing WebGIS menu structure.
- System logs:
  - Log critical operations: datasource creation/update, layer configuration, engine switch per map.

---

## 7. Implementation Phases

Suggested step-by-step implementation plan:

### Phase 1 – Backend Foundations

267:
268: 1. [x] Add GeoServer config section to `application-module-webgis.yaml` and create `WebgisGeoServerProperties`.
269: 2. [x] Extend datasource and layer entities to support GeoServer fields and `engine_type` / `provider_type`.
270: 3. [x] Implement `GeoServerClient` service (Dynamic configuration supported).
271: 4. [x] Implement basic WMS/WFS proxy endpoints under `/admin-api/webgis/geoserver/**` (Tenant isolation and dynamic datasource resolution implemented).

### Phase 2 – Leaflet Map Engine MVP

273:
274: 1. [x] Create `LeafletMapComponent.vue` with:
275: - Basemap (OSM) support.
276: - Loading layers from WebGIS layer API where `provider_type = geoserver`.
277: - Displaying WMS layers via proxy URLs.
278: 2. [x] Add engine selection logic in `mapview/index.vue` to switch between ArcGIS and Leaflet.
279: 3. [x] Add minimal measurement and layer toggle tools.

### Phase 3 – Management UI Enhancements

1. [x] Update datasource UI to support `type = geoserver` and connection tests.
2. [x] Update layer UI to support GeoServer-specific fields and capabilities browsing.
3. [x] Ensure mapview configuration page allows selecting `engine_type`.

### Phase 4 – Parity & Refinements

1.  [x] Implement legend support using `GetLegendGraphic`.
2.  [x] Implement attribute filters and feature queries (WFS/GeoJSON).
3.  [x] Improve measurement, search, and drawing tools.
4.  [x] Optimize performance (tiling, caching, simplified geometries).

### Phase 5 – Testing & Documentation

1.  [x] Add unit/integration tests for GeoServer proxies and engine selection.
2.  [x] Add frontend tests for Leaflet component and engine switching.
3.  [x] Update main WebGIS README and overall system docs to reference the dual-engine architecture.

---

## 8. Summary

With this plan, the WebGIS module evolves to a **dual-engine** architecture:

- Existing tenants and maps continue to use **ArcGIS JS** without modification.
- New or migrated maps can use **GeoServer + Leaflet** by switching `engine_type`.
- All features remain consistent with Yudao’s multi-tenant, permission, and logging standards.

This document will guide the step-by-step implementation to introduce GeoServer + Leaflet while preserving and leveraging the existing ArcGIS-based WebGIS implementation.
