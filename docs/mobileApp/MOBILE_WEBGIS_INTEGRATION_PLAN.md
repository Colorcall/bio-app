# Mobile App WebGIS Integration Plan

## 📋 Overview

This document outlines the integration strategy between the mobile biodiversity app and the existing WebGIS module, ensuring seamless map functionality and data consistency across platforms.

---

## 🎯 Integration Strategy

### **Recommended Approach: Hybrid Integration** ✅

**Why Hybrid?**
1. **Leverage Existing APIs**: Reuse WebGIS backend APIs for layer management, GeoServer proxy, and statistics
2. **Mobile-Optimized UI**: Use native mobile map components (高德/腾讯) for better performance
3. **Offline Support**: Cache map tiles and vector data locally
4. **Consistent Data**: Share the same database and layer configurations

```
┌─────────────────────────────────────────────────────────────┐
│                    Mobile App (uni-app)                      │
├─────────────────────────────────────────────────────────────┤
│                                                               │
│  ┌──────────────────┐         ┌──────────────────┐         │
│  │  Native Map      │         │  WebGIS APIs     │         │
│  │  (高德/腾讯)      │◄────────│  Integration     │         │
│  │  - Base maps     │         │  - Layer data    │         │
│  │  - User location │         │  - GeoServer     │         │
│  │  - Markers       │         │  - Statistics    │         │
│  └──────────────────┘         └──────────────────┘         │
│           │                            │                     │
│           │                            ▼                     │
│           │                   ┌──────────────────┐         │
│           │                   │  Offline Cache   │         │
│           │                   │  - Map tiles     │         │
│           │                   │  - Layer configs │         │
│           │                   │  - Vector data   │         │
│           │                   └──────────────────┘         │
│           │                                                  │
│           ▼                                                  │
│  ┌──────────────────────────────────────────────────────┐ │
│  │           Species Distribution Overlay                │ │
│  │  - Query from bio module APIs                        │ │
│  │  - Display as markers/heatmap                        │ │
│  │  - Cluster for performance                           │ │
│  └──────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│              Backend (yudao-module-webgis)                   │
├─────────────────────────────────────────────────────────────┤
│                                                               │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐     │
│  │ Layer APIs   │  │ GeoServer    │  │ Statistics   │     │
│  │              │  │ Proxy        │  │ APIs         │     │
│  └──────────────┘  └──────────────┘  └──────────────┘     │
│                                                               │
│  ┌──────────────────────────────────────────────────────┐  │
│  │              Mobile-Specific APIs                     │  │
│  │  - Simplified layer configs                          │  │
│  │  - Tile caching metadata                             │  │
│  │  - Spatial query optimization                        │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

---

## 🔌 API Integration Mapping

### 1. Layer Management

#### Existing WebGIS APIs (Reuse)

| API | Method | Description | Mobile Use Case |
|-----|--------|-------------|-----------------|
| `/webgis/layer/list` | GET | 获取图层列表 | Load available layers for map |
| `/webgis/layer/get` | GET | 获取图层详情 | Get layer configuration |
| `/webgis/layer/page` | GET | 分页获取图层 | Browse layers in settings |

#### Mobile-Optimized APIs (New)

```java
// LayerController.java - Add mobile endpoints

@GetMapping("/mobile/layers")
@Operation(summary = "获取移动端图层配置（简化版）")
@PermitAll
public CommonResult<List<MobileLayerVO>> getMobileLayers(
    @RequestParam(required = false) String type // species, boundary, terrain
) {
    // Return simplified layer configs optimized for mobile
    // - Smaller payload
    // - Pre-configured styles
    // - Tile URLs for offline caching
    return success(layerService.getMobileLayers(type));
}

@GetMapping("/mobile/layer/{id}/tiles")
@Operation(summary = "获取图层瓦片元数据")
public CommonResult<TileMetadataVO> getLayerTileMetadata(
    @PathVariable Long id
) {
    // Return tile server URLs, zoom levels, bounds
    // For offline map caching
    return success(layerService.getTileMetadata(id));
}
```

**Mobile Layer VO**:
```typescript
interface MobileLayerVO {
  id: number
  name: string
  type: 'wms' | 'wmts' | 'vector' | 'tile'
  visible: boolean
  opacity: number
  minZoom: number
  maxZoom: number
  bounds: [number, number, number, number] // [west, south, east, north]
  
  // For WMS/WMTS layers
  serviceUrl?: string
  layerName?: string
  
  // For tile layers
  tileUrl?: string // e.g., "https://tile.server/{z}/{x}/{y}.png"
  
  // For vector layers
  geoJsonUrl?: string
  
  // Styling
  style?: {
    color?: string
    fillColor?: string
    weight?: number
    opacity?: number
  }
  
  // Offline support
  cacheable: boolean
  cacheSize?: number // Estimated size in MB
}
```

---

### 2. GeoServer Proxy

#### Existing APIs (Reuse with Mobile Optimization)

| API | Method | Description | Mobile Adaptation |
|-----|--------|-------------|-------------------|
| `/webgis/geoserver/wms` | GET | WMS服务代理 | Add mobile-specific parameters |
| `/webgis/geoserver/wfs` | GET | WFS服务代理 | Limit feature count for mobile |
| `/webgis/geoserver/capabilities` | GET | 获取服务能力 | Cache on mobile |

#### Mobile Enhancements

```java
// GeoserverProxyController.java - Add mobile optimizations

@GetMapping("/mobile/wms")
@Operation(summary = "移动端WMS代理（优化版）")
public ResponseEntity<byte[]> mobileWmsProxy(
    @RequestParam Long layerId,
    @RequestParam String bbox,
    @RequestParam(defaultValue = "512") int width,
    @RequestParam(defaultValue = "512") int height,
    @RequestParam(defaultValue = "EPSG:4326") String srs
) {
    // Optimizations for mobile:
    // 1. Smaller default tile size (512x512 vs 1024x1024)
    // 2. Image compression
    // 3. Format: PNG8 instead of PNG24 for smaller size
    // 4. Cache headers for offline support
    
    LayerRespVO layer = layerService.getLayer(layerId);
    
    Map<String, String> params = new HashMap<>();
    params.put("SERVICE", "WMS");
    params.put("VERSION", "1.1.0");
    params.put("REQUEST", "GetMap");
    params.put("LAYERS", layer.getLayerName());
    params.put("BBOX", bbox);
    params.put("WIDTH", String.valueOf(width));
    params.put("HEIGHT", String.valueOf(height));
    params.put("SRS", srs);
    params.put("FORMAT", "image/png8"); // Smaller size
    params.put("TRANSPARENT", "true");
    
    byte[] imageData = geoServerClient.proxyRequest(
        layer.getDatasourceId(), 
        "/wms", 
        params
    );
    
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.IMAGE_PNG);
    headers.setCacheControl("max-age=3600"); // Cache for 1 hour
    
    return ResponseEntity.ok()
        .headers(headers)
        .body(imageData);
}

@PostMapping("/mobile/spatial-query")
@Operation(summary = "移动端空间查询（简化版）")
public CommonResult<List<FeatureVO>> mobileSpatialQuery(
    @Valid @RequestBody MobileSpatialQueryReqVO reqVO
) {
    // Simplified spatial query for mobile
    // - Limit results to 100 features
    // - Return only essential properties
    // - Simplify geometries for performance
    
    return success(layerService.mobileSpatialQuery(reqVO));
}
```

---

### 3. Species Distribution

#### Integration with Bio Module

```java
// New: MobileMapController.java in yudao-module-bio

@RestController
@RequestMapping("/admin-api/bio/mobile/map")
@Tag(name = "移动端 - 物种地图")
public class MobileMapController {
    
    @Resource
    private BioPlantsService plantsService;
    
    @Resource
    private BioAnimalsService animalsService;
    
    @GetMapping("/species-distribution")
    @Operation(summary = "获取物种分布点")
    public CommonResult<SpeciesDistributionRespVO> getSpeciesDistribution(
        @RequestParam(required = false) Long speciesId,
        @RequestParam(required = false) String speciesType, // plant, animal, fungi
        @RequestParam(required = false) String bounds, // "west,south,east,north"
        @RequestParam(defaultValue = "1000") int limit
    ) {
        // Query species records within bounds
        // Return as GeoJSON for easy map rendering
        
        SpeciesDistributionReqVO reqVO = new SpeciesDistributionReqVO();
        reqVO.setSpeciesId(speciesId);
        reqVO.setSpeciesType(speciesType);
        reqVO.setBounds(parseBounds(bounds));
        reqVO.setLimit(limit);
        
        return success(bioMapService.getSpeciesDistribution(reqVO));
    }
    
    @GetMapping("/species-heatmap")
    @Operation(summary = "获取物种密度热力图数据")
    public CommonResult<HeatmapDataRespVO> getSpeciesHeatmap(
        @RequestParam(required = false) String speciesType,
        @RequestParam String bounds,
        @RequestParam(defaultValue = "50") int gridSize // Grid cell size in km
    ) {
        // Aggregate species counts into grid cells
        // Return density data for heatmap visualization
        
        return success(bioMapService.getSpeciesHeatmap(speciesType, bounds, gridSize));
    }
    
    @GetMapping("/nearby-species")
    @Operation(summary = "获取附近物种")
    public CommonResult<List<NearbySpeciesVO>> getNearbySpecies(
        @RequestParam Double latitude,
        @RequestParam Double longitude,
        @RequestParam(defaultValue = "5") Double radiusKm,
        @RequestParam(defaultValue = "50") int limit
    ) {
        // Find species within radius
        // Useful for "What's around me?" feature
        
        return success(bioMapService.getNearbySpecies(latitude, longitude, radiusKm, limit));
    }
}
```

**Response Format**:
```typescript
interface SpeciesDistributionRespVO {
  type: 'FeatureCollection'
  features: Array<{
    type: 'Feature'
    geometry: {
      type: 'Point'
      coordinates: [number, number] // [lng, lat]
    }
    properties: {
      speciesId: number
      speciesName: string
      scientificName: string
      photoUrl?: string
      recordDate: string
      recordCount: number
    }
  }>
  
  // Clustering info for performance
  clusters?: Array<{
    coordinates: [number, number]
    count: number
    bounds: [number, number, number, number]
  }>
}
```

---

### 4. Statistics

#### Existing APIs (Reuse)

| API | Method | Description | Mobile Use |
|-----|--------|-------------|------------|
| `/webgis/statistics/overview` | GET | WebGIS统计概览 | Dashboard stats |

#### New Mobile Statistics

```java
// WebGISStatisticsController.java - Add mobile endpoints

@GetMapping("/mobile/user-stats")
@Operation(summary = "获取用户地图使用统计")
public CommonResult<UserMapStatsVO> getUserMapStats() {
    Long userId = SecurityFrameworkUtils.getLoginUserId();
    
    return success(UserMapStatsVO.builder()
        .recordsOnMap(bioMapService.countUserRecordsOnMap(userId))
        .speciesDiscovered(bioMapService.countUserSpeciesOnMap(userId))
        .areasExplored(bioMapService.countUserAreasExplored(userId))
        .totalDistance(bioMapService.calculateUserTravelDistance(userId))
        .build());
}
```

---

## 📱 Mobile Implementation

### 1. Map Component

```vue
<!-- components/map-viewer/index.vue -->
<template>
  <view class="map-container">
    <!-- Native Map Component -->
    <map
      id="biodiversity-map"
      :latitude="center.lat"
      :longitude="center.lng"
      :scale="zoom"
      :markers="markers"
      :polyline="polylines"
      :polygons="polygons"
      :show-location="true"
      :enable-3D="false"
      @markertap="onMarkerTap"
      @regionchange="onRegionChange"
      @tap="onMapTap"
    >
      <!-- Control Buttons -->
      <cover-view class="map-controls">
        <cover-view class="control-btn" @tap="centerToUser">
          <uni-icons type="location" color="#fff" />
        </cover-view>
        <cover-view class="control-btn" @tap="toggleLayers">
          <uni-icons type="list" color="#fff" />
        </cover-view>
        <cover-view class="control-btn" @tap="toggleHeatmap">
          <uni-icons type="fire" color="#fff" />
        </cover-view>
      </cover-view>
    </map>
    
    <!-- Layer Switcher Panel -->
    <uni-drawer ref="layerDrawer" mode="right">
      <view class="layer-panel">
        <text class="panel-title">图层控制</text>
        <uni-list>
          <uni-list-item
            v-for="layer in layers"
            :key="layer.id"
            :title="layer.name"
            :show-switch="true"
            :switch-checked="layer.visible"
            @switchChange="toggleLayer(layer.id, $event)"
          >
            <template #footer>
              <uni-slider
                v-if="layer.visible"
                :value="layer.opacity * 100"
                @change="changeLayerOpacity(layer.id, $event)"
                min="0"
                max="100"
                show-value
              />
            </template>
          </uni-list-item>
        </uni-list>
      </view>
    </uni-drawer>
    
    <!-- Species Info Popup -->
    <uni-popup ref="speciesPopup" type="bottom">
      <view class="species-info">
        <image :src="selectedSpecies.photoUrl" mode="aspectFit" />
        <text class="species-name">{{ selectedSpecies.scientificName }}</text>
        <text class="common-name">{{ selectedSpecies.commonName }}</text>
        <button @tap="viewSpeciesDetail" size="small">查看详情</button>
      </view>
    </uni-popup>
  </view>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { getMapLayers, getSpeciesDistribution } from '@/api/map'

const mapContext = ref(null)
const center = ref({ lat: 39.9042, lng: 116.4074 })
const zoom = ref(13)
const layers = ref([])
const markers = ref([])
const selectedSpecies = ref(null)

onMounted(async () => {
  // Get map context
  mapContext.value = uni.createMapContext('biodiversity-map')
  
  // Load layers
  await loadLayers()
  
  // Load species distribution
  await loadSpeciesDistribution()
})

const loadLayers = async () => {
  try {
    const res = await getMapLayers({ type: 'species' })
    layers.value = res.data.map(layer => ({
      ...layer,
      visible: layer.id === 1, // Default: show first layer
      opacity: 0.8
    }))
  } catch (error) {
    console.error('Failed to load layers:', error)
  }
}

const loadSpeciesDistribution = async () => {
  try {
    // Get current map bounds
    const bounds = await getCurrentBounds()
    
    const res = await getSpeciesDistribution({
      bounds: bounds.join(','),
      limit: 500
    })
    
    // Convert GeoJSON to markers
    markers.value = res.data.features.map(feature => ({
      id: feature.properties.speciesId,
      latitude: feature.geometry.coordinates[1],
      longitude: feature.geometry.coordinates[0],
      iconPath: getSpeciesIcon(feature.properties.speciesType),
      width: 30,
      height: 30,
      callout: {
        content: feature.properties.speciesName,
        display: 'BYCLICK',
        padding: 10,
        borderRadius: 5
      }
    }))
  } catch (error) {
    console.error('Failed to load species:', error)
  }
}

const onMarkerTap = (e) => {
  const markerId = e.detail.markerId
  const marker = markers.value.find(m => m.id === markerId)
  
  if (marker) {
    // Show species info popup
    selectedSpecies.value = marker
    uni.showModal({
      title: marker.callout.content,
      content: '查看物种详情？',
      success: (res) => {
        if (res.confirm) {
          uni.navigateTo({
            url: `/pages/species/detail?id=${markerId}`
          })
        }
      }
    })
  }
}

const onRegionChange = async (e) => {
  if (e.type === 'end') {
    // Reload species when map region changes
    await loadSpeciesDistribution()
  }
}

const toggleLayer = async (layerId, event) => {
  const layer = layers.value.find(l => l.id === layerId)
  if (layer) {
    layer.visible = event.detail.value
    
    // Apply layer visibility
    // Note: Native map component doesn't support WMS layers directly
    // Need to use overlay images or custom rendering
    await applyLayerVisibility(layer)
  }
}

const centerToUser = () => {
  uni.getLocation({
    type: 'gcj02',
    success: (res) => {
      mapContext.value.moveToLocation({
        latitude: res.latitude,
        longitude: res.longitude
      })
    }
  })
}
</script>

<style scoped lang="scss">
.map-container {
  width: 100%;
  height: 100vh;
  position: relative;
}

map {
  width: 100%;
  height: 100%;
}

.map-controls {
  position: absolute;
  right: 20rpx;
  top: 200rpx;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.control-btn {
  width: 80rpx;
  height: 80rpx;
  background: rgba(16, 185, 129, 0.9);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.15);
}

.layer-panel {
  padding: 40rpx;
  background: #fff;
  height: 100%;
}

.panel-title {
  font-size: 36rpx;
  font-weight: bold;
  margin-bottom: 40rpx;
}

.species-info {
  padding: 40rpx;
  text-align: center;
  
  image {
    width: 400rpx;
    height: 300rpx;
    border-radius: 16rpx;
    margin-bottom: 20rpx;
  }
  
  .species-name {
    font-size: 32rpx;
    font-weight: bold;
    display: block;
    margin-bottom: 10rpx;
  }
  
  .common-name {
    font-size: 28rpx;
    color: #666;
    display: block;
    margin-bottom: 30rpx;
  }
}
</style>
```

---

### 2. Offline Map Support

```typescript
// utils/offline-map.ts

import { getLayerTileMetadata } from '@/api/map'

class OfflineMapManager {
  private db: any
  private downloadQueue: Array<TileDownloadTask> = []
  
  async initDatabase() {
    // Initialize SQLite database for tile storage
    this.db = plus.sqlite.openDatabase({
      name: 'offline_maps.db',
      path: '_doc/offline_maps.db'
    })
    
    await this.db.executeSql(`
      CREATE TABLE IF NOT EXISTS map_tiles (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        layer_id INTEGER NOT NULL,
        zoom INTEGER NOT NULL,
        x INTEGER NOT NULL,
        y INTEGER NOT NULL,
        tile_data BLOB NOT NULL,
        download_time DATETIME DEFAULT CURRENT_TIMESTAMP,
        UNIQUE(layer_id, zoom, x, y)
      )
    `)
  }
  
  async downloadLayerTiles(
    layerId: number,
    bounds: [number, number, number, number],
    zoomLevels: number[]
  ) {
    // Get tile metadata
    const metadata = await getLayerTileMetadata(layerId)
    
    // Calculate tiles to download
    const tiles = this.calculateTiles(bounds, zoomLevels)
    
    uni.showLoading({ title: `下载中 0/${tiles.length}` })
    
    let downloaded = 0
    for (const tile of tiles) {
      try {
        const tileUrl = metadata.tileUrl
          .replace('{z}', tile.z)
          .replace('{x}', tile.x)
          .replace('{y}', tile.y)
        
        const tileData = await this.downloadTile(tileUrl)
        await this.saveTile(layerId, tile.z, tile.x, tile.y, tileData)
        
        downloaded++
        uni.showLoading({ title: `下载中 ${downloaded}/${tiles.length}` })
      } catch (error) {
        console.error('Failed to download tile:', tile, error)
      }
    }
    
    uni.hideLoading()
    uni.showToast({ title: `已下载 ${downloaded} 个瓦片`, icon: 'success' })
  }
  
  async getTile(layerId: number, z: number, x: number, y: number): Promise<Blob | null> {
    const result = await this.db.executeSql(
      'SELECT tile_data FROM map_tiles WHERE layer_id = ? AND zoom = ? AND x = ? AND y = ?',
      [layerId, z, x, y]
    )
    
    if (result.rows.length > 0) {
      return result.rows.item(0).tile_data
    }
    
    return null
  }
  
  async clearCache(layerId?: number) {
    if (layerId) {
      await this.db.executeSql('DELETE FROM map_tiles WHERE layer_id = ?', [layerId])
    } else {
      await this.db.executeSql('DELETE FROM map_tiles')
    }
  }
  
  async getCacheSize(): Promise<number> {
    const result = await this.db.executeSql(
      'SELECT SUM(LENGTH(tile_data)) as total_size FROM map_tiles'
    )
    
    return result.rows.item(0).total_size || 0
  }
  
  private calculateTiles(
    bounds: [number, number, number, number],
    zoomLevels: number[]
  ): Array<{ z: number; x: number; y: number }> {
    const tiles = []
    
    for (const zoom of zoomLevels) {
      const [west, south, east, north] = bounds
      
      // Convert lat/lng to tile coordinates
      const minTileX = this.lngToTileX(west, zoom)
      const maxTileX = this.lngToTileX(east, zoom)
      const minTileY = this.latToTileY(north, zoom)
      const maxTileY = this.latToTileY(south, zoom)
      
      for (let x = minTileX; x <= maxTileX; x++) {
        for (let y = minTileY; y <= maxTileY; y++) {
          tiles.push({ z: zoom, x, y })
        }
      }
    }
    
    return tiles
  }
  
  private lngToTileX(lng: number, zoom: number): number {
    return Math.floor((lng + 180) / 360 * Math.pow(2, zoom))
  }
  
  private latToTileY(lat: number, zoom: number): number {
    const latRad = lat * Math.PI / 180
    return Math.floor(
      (1 - Math.log(Math.tan(latRad) + 1 / Math.cos(latRad)) / Math.PI) / 2 * Math.pow(2, zoom)
    )
  }
  
  private async downloadTile(url: string): Promise<Blob> {
    return new Promise((resolve, reject) => {
      uni.request({
        url,
        method: 'GET',
        responseType: 'arraybuffer',
        success: (res) => {
          if (res.statusCode === 200) {
            resolve(new Blob([res.data]))
          } else {
            reject(new Error(`HTTP ${res.statusCode}`))
          }
        },
        fail: reject
      })
    })
  }
  
  private async saveTile(
    layerId: number,
    z: number,
    x: number,
    y: number,
    tileData: Blob
  ) {
    await this.db.executeSql(
      `INSERT OR REPLACE INTO map_tiles (layer_id, zoom, x, y, tile_data)
       VALUES (?, ?, ?, ?, ?)`,
      [layerId, z, x, y, tileData]
    )
  }
}

export default new OfflineMapManager()
```

---

## 🎯 Feature Parity Matrix

| Feature | Web (WebGIS Module) | Mobile App | Integration Status |
|---------|---------------------|------------|-------------------|
| **Layer Management** | ✅ Full CRUD | ✅ View & Toggle | ✅ Reuse APIs |
| **Base Maps** | ✅ Multiple sources | ✅ 高德/腾讯 | ⚠️ Different providers |
| **WMS Layers** | ✅ GeoServer WMS | ⚠️ Limited support | 🔄 Use tile proxy |
| **Vector Layers** | ✅ GeoJSON, KML | ✅ GeoJSON | ✅ Compatible |
| **Species Distribution** | ✅ Full features | ✅ Optimized | ✅ Shared APIs |
| **Spatial Query** | ✅ Advanced | ✅ Simplified | ✅ Mobile-optimized API |
| **Measurement Tools** | ✅ Distance, Area | ✅ Distance only | 🆕 Implement |
| **Offline Maps** | ❌ Not supported | ✅ Tile caching | 🆕 Mobile-only |
| **GPS Tracking** | ❌ Not applicable | ✅ Real-time | 🆕 Mobile-only |
| **Statistics** | ✅ Dashboard | ✅ User stats | ✅ Shared + New APIs |

**Legend**:
- ✅ Fully supported
- ⚠️ Partial support
- ❌ Not supported
- 🆕 New feature
- 🔄 Needs adaptation

---

## 🔧 Backend API Requirements

### New APIs Needed

```java
// 1. Mobile Layer Configuration
GET /admin-api/webgis/mobile/layers
GET /admin-api/webgis/mobile/layer/{id}/tiles

// 2. Mobile GeoServer Proxy
GET /admin-api/webgis/mobile/wms
POST /admin-api/webgis/mobile/spatial-query

// 3. Species Distribution (Bio Module)
GET /admin-api/bio/mobile/map/species-distribution
GET /admin-api/bio/mobile/map/species-heatmap
GET /admin-api/bio/mobile/map/nearby-species

// 4. Mobile Statistics
GET /admin-api/webgis/mobile/user-stats
```

### API Optimizations

1. **Response Size Reduction**
   - Remove unnecessary fields
   - Compress geometries
   - Limit result counts

2. **Caching Headers**
   - Add `Cache-Control` for tile requests
   - ETags for layer configurations
   - Conditional requests support

3. **Performance**
   - Spatial indexing for species queries
   - Result pagination
   - Geometry simplification

---

## 📊 Data Synchronization

### Layer Configuration Sync

```typescript
// Sync layer configs from WebGIS to mobile
class LayerSyncService {
  async syncLayers() {
    // 1. Fetch latest layer configs from server
    const serverLayers = await getMapLayers()
    
    // 2. Compare with local cache
    const localLayers = await this.getLocalLayers()
    
    // 3. Update changed layers
    for (const serverLayer of serverLayers) {
      const localLayer = localLayers.find(l => l.id === serverLayer.id)
      
      if (!localLayer || localLayer.updateTime < serverLayer.updateTime) {
        await this.updateLocalLayer(serverLayer)
      }
    }
    
    // 4. Remove deleted layers
    for (const localLayer of localLayers) {
      if (!serverLayers.find(l => l.id === localLayer.id)) {
        await this.deleteLocalLayer(localLayer.id)
      }
    }
  }
}
```

---

## 🎯 Implementation Phases

### Phase 1: Basic Map Integration (Week 12)
- ✅ Native map component setup
- ✅ Layer list API integration
- ✅ Species distribution markers
- ✅ User location tracking

### Phase 2: Layer Control (Week 12)
- ✅ Layer switcher UI
- ✅ Layer visibility toggle
- ✅ Opacity control
- ✅ Base map switching

### Phase 3: Advanced Features (Week 13)
- ✅ Spatial query
- ✅ Species clustering
- ✅ Heatmap visualization
- ✅ Nearby species search

### Phase 4: Offline Support (Week 13)
- ✅ Tile caching system
- ✅ Download manager
- ✅ Cache management UI
- ✅ Offline mode detection

---

## 📝 Summary

### Integration Approach

**✅ Recommended: Hybrid Integration**

1. **Reuse WebGIS APIs**: Layer management, GeoServer proxy, statistics
2. **Add Mobile-Specific APIs**: Optimized endpoints for mobile performance
3. **Native Map Components**: Use 高德/腾讯 for better mobile experience
4. **Offline Support**: Implement tile caching for field work

### Key Benefits

- **Code Reuse**: Leverage existing WebGIS backend
- **Data Consistency**: Share same database and configurations
- **Performance**: Mobile-optimized APIs and native components
- **Offline Capability**: Essential for field surveys
- **Maintainability**: Single source of truth for layer configs

### Development Effort

- **Backend**: 2-3 days (new mobile APIs)
- **Mobile**: 2 weeks (map component + offline support)
- **Testing**: 3 days (integration testing)
- **Total**: ~2.5 weeks

---

**Document Version**: v1.0  
**Created**: 2026-02-04  
**Author**: Cascade AI  
**Status**: Ready for Implementation
