# WebGIS Module - GeoServer + Leaflet Upgrade Plan

**Created:** 2025-12-27  
**Module Version:** 2.4.1-jdk8-SNAPSHOT  
**Current State:** Dual-engine (ArcGIS + Leaflet) with basic GeoServer integration

---

## Executive Summary

The WebGIS module currently supports dual map engines (ArcGIS JS and Leaflet) with basic GeoServer WMS/WFS proxy. This upgrade plan focuses on **enhancing the GeoServer + Leaflet integration** to achieve feature parity with the ArcGIS engine and add essential GIS capabilities.

**Key Focus Areas:**
1. Complete Leaflet engine feature parity
2. Enhanced GeoServer integration
3. Advanced spatial analysis tools
4. Performance optimization
5. Better UI/UX consistency

---

## 🔍 Current State Analysis

### ✅ What's Working Well

| Component | Status | Notes |
|-----------|--------|-------|
| GeoServer WMS/WFS Proxy | ✅ Good | Tenant isolation, metrics, connection pooling |
| LeafletMapComponent | ✅ Basic | Basemaps, WMS layers, print, search, measurement |
| Multi-tenancy | ✅ Good | All entities support tenant isolation |
| Engine Selection | ✅ Working | `engine_type` field switches between ArcGIS/Leaflet |
| Monitoring | ✅ Good | Prometheus metrics, health endpoints |

### 🔴 Critical Issues

| Issue | Severity | Location |
|-------|----------|----------|
| Leaflet Legend not using GetLegendGraphic | HIGH | LeafletMapComponent.vue |
| WFS GetFeatureInfo incomplete | HIGH | LeafletMapComponent.vue |
| No WMTS support | HIGH | GeoServerClientImpl.java |
| Layer styling from GeoServer ignored | HIGH | Frontend layer loading |
| Missing spatial query tools | MEDIUM | Leaflet widgets |

### 🟡 Missing Features (Compared to ArcGIS Engine)

| Feature | ArcGIS Engine | Leaflet Engine |
|---------|---------------|----------------|
| Legend with symbols | ✅ Full | ⚠️ Basic (no GetLegendGraphic) |
| Drawing/Sketching | ✅ Full | ❌ Not implemented |
| Feature Identify (click) | ✅ Full | ⚠️ Basic WMS only |
| Coordinate Input | ✅ Full | ✅ Implemented |
| Vector Data Filter | ✅ Full | ⚠️ Limited for WFS |
| Spatial Analysis | ✅ Buffer/Clip | ❌ None |
| Layer Opacity | ✅ Full | ⚠️ Basic |
| Layer Reorder | ✅ Full | ❌ Not implemented |
| Bookmark/Saved Views | ✅ Full | ❌ Not implemented |
| Export to Image/PDF | ✅ Full | ⚠️ Basic print only |
| GetCapabilities Browser | ⚠️ Basic | ❌ None |

---

## 📋 Upgrade Plan - Phased Approach

### Phase 1: Core Leaflet Enhancements (Week 1-2)
**Priority:** HIGH  
**Goal:** Complete essential Leaflet features for production use

#### 1.1 GeoServer GetLegendGraphic Integration
**Backend:**
- Add `/admin-api/webgis/geoserver/legend` endpoint
- Support parameters: `layer`, `style`, `width`, `height`, `format`
- Cache legend images with TTL

**Frontend (LeafletMapComponent.vue):**
- Create LegendPanel component for Leaflet
- Fetch legend from backend proxy
- Display layer symbols with visibility toggle

**Files to modify:**
- `GeoserverProxyController.java` - Add legend endpoint
- `GeoServerClient.java/Impl` - Add getLegend method
- `LeafletMapComponent.vue` - Add legend panel
- New: `LeafletLegendWidget.vue`

#### 1.2 WFS Feature Query Enhancement
**Backend:**
- Add `/admin-api/webgis/geoserver/wfs/query` endpoint
- Support CQL filters
- Return GeoJSON with pagination

**Frontend:**
- Enhance click-to-identify for WFS layers
- Add attribute popup display
- Support filtering by attributes

**Files to modify:**
- `GeoserverProxyController.java` - Add WFS query endpoint
- `GeoServerClientImpl.java` - Add queryFeatures method
- `LeafletMapComponent.vue` - Enhanced WFS click handler

#### 1.3 Layer Management Panel for Leaflet
**Features:**
- Layer visibility toggle
- Layer opacity slider
- Layer reorder (drag-and-drop)
- Zoom to layer extent

**New file:** `LeafletLayerControlWidget.vue`

---

### Phase 2: Advanced GeoServer Features (Week 3-4)
**Priority:** HIGH  
**Goal:** Full GeoServer OGC services support

#### 2.1 WMTS Support
**Backend:**
- Add `/admin-api/webgis/geoserver/wmts` proxy endpoint
- Support GetTile, GetCapabilities

**Frontend:**
- Add `L.tileLayer.wmts()` support
- Cache tile URLs

**Files:**
- `GeoserverProxyController.java` - Add WMTS endpoints
- `GeoServerClientImpl.java` - Add WMTS methods
- `LeafletMapComponent.vue` - WMTS layer support

#### 2.2 GetCapabilities Browser
**Backend:**
- Parse WMS/WFS/WMTS GetCapabilities XML
- Return simplified JSON with layer list, CRS, bounding boxes

**Frontend:**
- Layer selection dialog when configuring GeoServer layers
- Auto-populate workspace, layer name, SRS

**New endpoint:** `GET /admin-api/webgis/geoserver/capabilities?datasourceId=xxx&service=wms`

#### 2.3 GeoServer Style Support
- Fetch and apply SLD styles
- Support multiple styles per layer
- Style switching in layer panel

---

### Phase 3: Spatial Analysis Tools (Week 5-6)
**Priority:** MEDIUM  
**Goal:** Add essential GIS analysis capabilities

#### 3.1 Drawing & Sketching
**Implementation:** Use `leaflet-draw` plugin

**Features:**
- Draw point, line, polygon
- Edit existing geometries
- Delete geometries
- Save drawings to backend (optional)

**New file:** `LeafletDrawWidget.vue`

#### 3.2 Spatial Queries
**Backend:**
- WFS spatial filters (BBOX, Intersects, Within)
- Buffer analysis using JTS

**Frontend:**
- Draw geometry → Query features within
- Buffer tool with configurable distance

**New endpoint:** `POST /admin-api/webgis/geoserver/spatial-query`

#### 3.3 Enhanced Measurement
- Measure along path (geodesic)
- Multi-segment measurement display
- Unit conversion (m/km/ft/mi)

---

### Phase 4: UI/UX Consistency (Week 7)
**Priority:** MEDIUM  
**Goal:** Unified experience across engines

#### 4.1 Toolbar Unification
- Consistent button styles (match ArcGIS toolbar)
- Same icon set
- Same button positions

#### 4.2 Widget Panel Consistency
- Match side panel layout
- Same collapse behavior
- Consistent loading states

#### 4.3 Print/Export Enhancement
- PDF export with layout options
- Include legend in export
- Multi-page support

---

### Phase 5: Performance & Polish (Week 8)
**Priority:** LOW  
**Goal:** Production-ready optimization

#### 5.1 Tile Caching
- Browser-side tile cache
- GeoWebCache integration (backend)

#### 5.2 Large Dataset Handling
- Vector tile support (MVT)
- Progressive loading
- Cluster visualization

#### 5.3 Error Handling
- Graceful layer load failures
- Retry mechanisms
- User-friendly error messages

---

## 🗂️ Detailed Technical Specifications

### New Backend Endpoints

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/webgis/geoserver/legend` | GET | Get legend graphic for layer |
| `/webgis/geoserver/wmts` | GET | Proxy WMTS requests |
| `/webgis/geoserver/capabilities` | GET | Parse GetCapabilities |
| `/webgis/geoserver/wfs/query` | POST | Query features with filters |
| `/webgis/geoserver/spatial-query` | POST | Spatial analysis queries |
| `/webgis/geoserver/styles` | GET | List available styles |

### New Frontend Components

| Component | Purpose |
|-----------|---------|
| `LeafletLegendWidget.vue` | Legend panel with GetLegendGraphic |
| `LeafletLayerControlWidget.vue` | Layer management (visibility, opacity, order) |
| `LeafletDrawWidget.vue` | Drawing/sketching tools |
| `LeafletSpatialQueryWidget.vue` | Spatial query interface |
| `GeoServerCapabilitiesBrowser.vue` | Layer selection from GetCapabilities |

### Database Changes

```sql
-- Add style support to layer table
ALTER TABLE webgis_layer ADD COLUMN style_name VARCHAR(100) COMMENT 'GeoServer style name';
ALTER TABLE webgis_layer ADD COLUMN available_styles VARCHAR(500) COMMENT 'Available styles JSON array';

-- Add WMTS support
ALTER TABLE webgis_layer ADD COLUMN tile_matrix_set VARCHAR(100) COMMENT 'WMTS TileMatrixSet';
```

---

## 📊 Success Metrics

| Metric | Current | Target |
|--------|---------|--------|
| Leaflet feature parity | ~40% | 90%+ |
| GeoServer OGC support | WMS/WFS only | WMS/WFS/WMTS |
| Legend functionality | Basic text | Full symbols |
| Spatial query tools | None | Buffer, Intersect, Within |
| Drawing tools | None | Full sketch capabilities |

---

## 🔧 Implementation Priority Matrix

| Task | Effort | Impact | Priority |
|------|--------|--------|----------|
| GetLegendGraphic | 2 days | HIGH | 🔴 P1 |
| WFS Query Enhancement | 2 days | HIGH | 🔴 P1 |
| Layer Control Widget | 2 days | HIGH | 🔴 P1 |
| WMTS Support | 3 days | MEDIUM | 🟡 P2 |
| GetCapabilities Browser | 2 days | MEDIUM | 🟡 P2 |
| Drawing Tools | 3 days | MEDIUM | 🟡 P2 |
| Spatial Queries | 4 days | MEDIUM | 🟡 P2 |
| UI Consistency | 2 days | LOW | 🟢 P3 |
| Performance Optimization | 3 days | LOW | 🟢 P3 |

---

## 📦 Dependencies to Add

### Backend (pom.xml)
```xml
<!-- Already present: Apache HttpClient for connection pooling -->
<!-- Optional: GeoTools for spatial operations -->
<dependency>
    <groupId>org.geotools</groupId>
    <artifactId>gt-main</artifactId>
    <version>29.2</version>
</dependency>
```

### Frontend (package.json)
```json
{
  "leaflet-draw": "^1.0.4",
  "leaflet.markercluster": "^1.5.3",
  "leaflet-fullscreen": "^1.0.2",
  "@turf/turf": "^6.5.0"
}
```

---

## 🚀 Quick Start - Phase 1 Implementation Order

1. **Day 1-2:** GetLegendGraphic endpoint + Leaflet legend widget
2. **Day 3-4:** WFS query enhancement + click-to-identify improvement
3. **Day 5-6:** Layer control widget (opacity, visibility, order)
4. **Day 7:** Integration testing + bug fixes

---

## 📝 Notes

- All features must maintain **multi-tenancy** support
- Backend proxy must hide GeoServer credentials
- Follow existing code patterns (Yudao framework conventions)
- Add unit tests for new backend endpoints
- Update README.md modify description after each phase

---

**End of Upgrade Plan**

*Ready for implementation upon approval.*
