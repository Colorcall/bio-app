<template>
  <div class="leaflet-map-container">
    <div ref="mapRef" class="leaflet-map"></div>
    <div
      v-if="splitViewEnabled"
      class="split-view-divider"
      :style="{ left: `${splitViewPosition}%` }"
      role="separator"
      aria-label="分屏对比分隔线"
      aria-orientation="vertical"
      :aria-valuenow="splitViewPosition"
      tabindex="0"
      @mousedown="startSplitViewDrag"
      @keydown.left.prevent="updateSplitViewPosition(splitViewPosition - 2)"
      @keydown.right.prevent="updateSplitViewPosition(splitViewPosition + 2)"
    >
      <span class="split-view-divider-handle">↔</span>
    </div>
    <div v-if="loading" class="leaflet-loading">
      <span>地图加载中...</span>
    </div>
    <!-- GeoServer Tools - Round Blue Buttons like ArcGIS style -->
    <div v-if="!loading" class="geoserver-toolbar">
      <button 
        v-if="measurePoints.length > 0" 
        class="geoserver-tool-btn" 
        @click="saveDrawing" 
        title="保存绘图"
      >
        <svg viewBox="0 0 24 24" width="20" height="20" fill="white">
          <path d="M17 3H5c-1.11 0-2 .9-2 2v14c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V7l-4-4zm-5 16c-1.66 0-3-1.34-3-3s1.34-3 3-3 3 1.34 3 3-1.34 3-3 3zm3-10H5V5h10v4z"/>
        </svg>
      </button>
      <button class="geoserver-tool-btn" @click="printMap" title="打印地图">
        <svg viewBox="0 0 24 24" width="20" height="20" fill="white">
          <path d="M19 8H5c-1.66 0-3 1.34-3 3v6h4v4h12v-4h4v-6c0-1.66-1.34-3-3-3zm-3 11H8v-5h8v5zm3-7c-.55 0-1-.45-1-1s.45-1 1-1 1 .45 1 1-.45 1-1 1zm-1-9H6v4h12V3z"/>
        </svg>
      </button>
      <button 
        class="geoserver-tool-btn" 
        :class="{ active: showSearchPanel }"
        @click="toggleSearchPanel" 
        title="搜索"
      >
        <svg viewBox="0 0 24 24" width="20" height="20" fill="white">
          <path d="M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09 3 9.5 3S3 5.91 3 9.5 5.91 16 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z"/>
        </svg>
      </button>
      <button class="geoserver-tool-btn" @click="openLocationDialog" title="定位坐标">
        <svg viewBox="0 0 24 24" width="20" height="20" fill="white">
          <path d="M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5c-1.38 0-2.5-1.12-2.5-2.5s1.12-2.5 2.5-2.5 2.5 1.12 2.5 2.5-1.12 2.5-2.5 2.5z"/>
        </svg>
      </button>
      <!-- Fullscreen Toggle Button -->
      <button class="geoserver-tool-btn" @click="toggleFullscreen" title="全屏模式">
        <svg v-if="!isFullscreen" viewBox="0 0 24 24" width="20" height="20" fill="white">
          <path d="M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z"/>
        </svg>
        <svg v-else viewBox="0 0 24 24" width="20" height="20" fill="white">
          <path d="M5 16h3v3h2v-5H5v2zm3-8H5v2h5V5H8v3zm6 11h2v-3h3v-2h-5v5zm2-11V5h-2v5h5V8h-3z"/>
        </svg>
      </button>
      <!-- Home/Reset View Button -->
      <button class="geoserver-tool-btn" @click="resetMapView" title="重置视图">
        <svg viewBox="0 0 24 24" width="20" height="20" fill="white">
          <path d="M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z"/>
        </svg>
      </button>
    </div>

    <!-- Search Panel - Floating overlay -->
    <div v-if="showSearchPanel" class="geoserver-search-panel">
      <div class="search-header">
        <span>搜索地点或要素</span>
        <button class="close-btn" @click="showSearchPanel = false">×</button>
      </div>
      <div class="search-input-box">
        <input v-model="searchQuery" @keyup.enter="performSearch" placeholder="输入关键词..." />
        <button @click="performSearch" class="search-go-btn">搜索</button>
      </div>
      <div class="search-results">
        <div v-for="(res, idx) in searchResults" :key="idx" class="search-result-item" @click="selectSearchResult(res)">
          <div class="res-icon">{{ res.type === 'feature' ? '🔹' : '📍' }}</div>
          <div class="res-label">{{ res.label }}</div>
        </div>
        <div v-if="searchResults.length === 0 && searchQuery" class="no-results">
          无搜索结果
        </div>
      </div>
    </div>

    <!-- Mouse Coordinates (DMS format) -->
    <div v-if="currentMouseCoords" class="leaflet-mouse-coords">
      {{ formatDms(currentMouseCoords.lng, 'lng') }}, {{ formatDms(currentMouseCoords.lat, 'lat') }}
    </div>

    <!-- Location Dialog -->
    <div v-if="showLocationDialog" class="leaflet-dialog-overlay">
      <div class="leaflet-dialog coordinate-dialog">
        <h3>📍 坐标定位</h3>
        
        <!-- Format Selector -->
        <div class="form-item">
          <label>坐标格式:</label>
          <select v-model="coordFormat" class="coord-select">
            <option value="dd">十进制度 (DD)</option>
            <option value="dms">度分秒 (DMS)</option>
          </select>
        </div>
        
        <!-- Projection Selector -->
        <div class="form-item">
          <label>坐标系统:</label>
          <select v-model="coordProjection" class="coord-select">
            <option value="wgs84">WGS84 (EPSG:4326)</option>
            <option value="gcj02">GCJ-02 (中国火星坐标)</option>
            <option value="bd09">BD-09 (百度坐标)</option>
            <option value="cgcs2000">CGCS2000 (EPSG:4490)</option>
          </select>
        </div>
        
        <!-- DD Format Input -->
        <template v-if="coordFormat === 'dd'">
          <div class="form-item">
            <label>经度 (Lng):</label>
            <input v-model="inputLocation.lng" type="number" step="0.000001" placeholder="如: 116.397428" />
          </div>
          <div class="form-item">
            <label>纬度 (Lat):</label>
            <input v-model="inputLocation.lat" type="number" step="0.000001" placeholder="如: 39.909230" />
          </div>
        </template>
        
        <!-- DMS Format Input -->
        <template v-if="coordFormat === 'dms'">
          <div class="form-item">
            <label>经度 (Lng):</label>
            <input v-model="dmsInputStr.lng" type="text" placeholder="如: 116°23'50.74&quot; E 或 116 23 50.74 E" @input="parseDmsInput" />
            <small class="input-hint">支持格式: 116°23'50" E 或 116 23 50 E</small>
          </div>
          <div class="form-item">
            <label>纬度 (Lat):</label>
            <input v-model="dmsInputStr.lat" type="text" placeholder="如: 39°54'33.23&quot; N 或 39 54 33.23 N" @input="parseDmsInput" />
            <small class="input-hint">支持格式: 39°54'33" N 或 39 54 33 N</small>
          </div>
        </template>
        
        <!-- Coordinate Preview -->
        <div class="coord-preview" v-if="previewCoords">
          <label>WGS84 预览:</label>
          <span>{{ previewCoords.lat.toFixed(6) }}, {{ previewCoords.lng.toFixed(6) }}</span>
        </div>
        
        <div class="dialog-actions">
          <button @click="showLocationDialog = false">取消</button>
          <button @click="goToLocation" class="primary">定位</button>
        </div>
      </div>
    </div>

    <!-- Print Configuration Dialog -->
    <div v-if="showPrintDialog" class="leaflet-dialog-overlay">
      <div class="leaflet-dialog print-dialog">
        <h3>🖨️ 地图打印设置</h3>
        
        <div class="form-section">
          <div class="section-title">标题设置</div>
          <div class="form-item">
            <label>地图标题:</label>
            <input v-model="printConfig.title" placeholder="输入地图标题" />
          </div>
          <div class="form-item">
            <label>副标题:</label>
            <input v-model="printConfig.subtitle" placeholder="输入副标题（可选）" />
          </div>
        </div>

        <div class="form-section">
          <div class="section-title">页脚信息</div>
          <div class="form-item checkbox-item">
            <label>
              <input type="checkbox" v-model="printConfig.showDate" />
              显示打印时间
            </label>
          </div>
          <div class="form-item checkbox-item">
            <label>
              <input type="checkbox" v-model="printConfig.showCoordinates" />
              显示中心坐标
            </label>
          </div>
          <div class="form-item checkbox-item">
            <label>
              <input type="checkbox" v-model="printConfig.showZoom" />
              显示缩放级别
            </label>
          </div>
          <div class="form-item">
            <label>自定义备注:</label>
            <input v-model="printConfig.customNote" placeholder="添加备注信息（可选）" />
          </div>
        </div>

        <div class="form-section">
          <div class="section-title">地图元素</div>
          <div class="form-item checkbox-item">
            <label>
              <input type="checkbox" v-model="printConfig.showNorthArrow" />
              显示指北针
            </label>
          </div>
          <div class="form-item checkbox-item">
            <label>
              <input type="checkbox" v-model="printConfig.showScaleBar" />
              显示比例尺
            </label>
          </div>
          <div class="form-item checkbox-item">
            <label>
              <input type="checkbox" v-model="printConfig.showBorder" />
              显示边框
            </label>
          </div>
        </div>

        <div class="form-section">
          <div class="section-title">纸张设置</div>
          <div class="form-item">
            <label>纸张方向:</label>
            <select v-model="printConfig.orientation">
              <option value="portrait">纵向 (Portrait)</option>
              <option value="landscape">横向 (Landscape)</option>
            </select>
          </div>
        </div>

        <div class="dialog-actions">
          <button @click="showPrintDialog = false">取消</button>
          <button @click="executePrint" class="primary">打印预览</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref, shallowRef, markRaw, watch } from 'vue'
import * as L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import type { LayerVO } from '@/api/webgis/layer'
import { getLayerList } from '@/api/webgis/layer'
import { createGeoServerTileTicket } from '@/api/webgis/geoserver'
import { requireTenantId } from '@/utils/auth'

interface WmsLayerState extends LayerVO {
  leaflet?: L.TileLayer.WMS | L.GeoJSON
  visible: boolean
  opacity?: number
  legendUrl?: string
  originalGeoJSON?: any
}

const props = defineProps<{
  height?: string
  centerLongitude?: number
  centerLatitude?: number
  zoomLevel?: number
  isMeasuringDistance?: boolean
  isMeasuringArea?: boolean
}>()

const emit = defineEmits(['map-click', 'map-ready'])

const mapRef = ref<HTMLDivElement | null>(null)
const loading = ref(true)
// Use shallowRef for ALL Leaflet objects to prevent Vue proxy interference
// Vue's deep reactivity breaks Leaflet's internal _map references causing "Cannot read properties of null" errors
const map = shallowRef<L.Map | null>(null)
const wmsLayers = shallowRef<WmsLayerState[]>([])
const tileErrorLayers = new Set<string | number>()
const splitViewEnabled = ref(false)
const splitViewPosition = ref(50)
const splitViewLeftLayerId = ref<number | null>(null)
const splitViewRightLayerId = ref<number | null>(null)
const splitViewOriginalStates = new Map<number, { pane?: string; visible: boolean; opacity?: number }>()
const splitViewLeftPaneName = 'split-view-left-pane'
const splitViewRightPaneName = 'split-view-right-pane'
const splitViewOverlayOpacity = 0.35

const getTileTicket = async (layerId: number, datasourceId?: number) => {
  const response: any = await createGeoServerTileTicket(layerId, datasourceId)
  const ticket = response?.ticket ?? response?.data?.ticket
  if (!ticket) {
    throw new Error('未能获取 GeoServer 图层访问票据')
  }
  return ticket as string
}

// Measurement state - use shallowRef for Leaflet objects
const measurePoints = shallowRef<L.LatLng[]>([])
const measureMarkers = shallowRef<L.Marker[]>([])
const measureLines = shallowRef<L.Polyline | null>(null)
const measureTooltip = shallowRef<L.Tooltip | null>(null)

// Print configuration state
const showPrintDialog = ref(false)
const printConfig = ref({
  title: 'GeoServer 地图',
  subtitle: '',
  showDate: true,
  showCoordinates: true,
  showZoom: true,
  customNote: '',
  showNorthArrow: true,
  showScaleBar: true,
  showBorder: true,
  orientation: 'landscape' as 'portrait' | 'landscape'
})

// Enhanced widget states
const showBasemapPanel = ref(false)
const isFullscreen = ref(false)
const measureDistanceActive = ref(false)
const currentBasemap = ref('osm')
// Use shallowRef for Leaflet TileLayer to prevent Vue proxy
const currentBasemapLayer = shallowRef<L.TileLayer | null>(null)
const splitViewBasemapLayers = shallowRef<{ left: L.TileLayer | null; right: L.TileLayer | null }>({
  left: null,
  right: null
})
const defaultCenter: [number, number] = [39.9085, 116.3975]
const defaultZoom = 5

// Basemap options
const basemapOptions = ref([
  {
    id: 'osm',
    name: 'OpenStreetMap',
    url: 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',
    thumbnail: 'https://tile.openstreetmap.org/5/15/10.png',
    attribution: '&copy; OpenStreetMap contributors'
  },
  {
    id: 'satellite',
    name: '卫星影像',
    url: 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',
    thumbnail: 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/5/10/15',
    attribution: '&copy; Esri'
  },
  {
    id: 'terrain',
    name: '地形图',
    url: 'https://{s}.tile.opentopomap.org/{z}/{x}/{y}.png',
    thumbnail: 'https://a.tile.opentopomap.org/5/15/10.png',
    attribution: '&copy; OpenTopoMap'
  },
  {
    id: 'dark',
    name: '暗色主题',
    url: 'https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png',
    thumbnail: 'https://a.basemaps.cartocdn.com/dark_all/5/15/10.png',
    attribution: '&copy; CARTO'
  },
  {
    id: 'light',
    name: '浅色主题',
    url: 'https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png',
    thumbnail: 'https://a.basemaps.cartocdn.com/light_all/5/15/10.png',
    attribution: '&copy; CARTO'
  }
])

const createBasemapLayer = (basemapId: string, pane?: string) => {
  const basemap = basemapOptions.value.find(b => b.id === basemapId)
  if (!basemap) return null

  return markRaw(L.tileLayer(basemap.url, {
    maxZoom: 19,
    attribution: basemap.attribution,
    ...(pane ? { pane } : {})
  }))
}

const initMap = () => {
  if (!mapRef.value) return

  const center: [number, number] = [
    props.centerLatitude ?? 39.9085,
    props.centerLongitude ?? 116.3975
  ]
  const zoom = props.zoomLevel ?? 5

  const m = L.map(mapRef.value).setView(center, zoom)

  // Create initial basemap layer and store it for later switching
  // Mark as raw to prevent Vue proxy interference
  const initialBasemap = createBasemapLayer('osm')
  if (!initialBasemap) return
  initialBasemap.addTo(m)
  currentBasemapLayer.value = initialBasemap
  currentBasemap.value = 'osm'

  // Scale Control (metric only, no miles)
  L.control.scale({ imperial: false }).addTo(m)

  // Mouse Coordinates
  m.on('mousemove', (e) => {
    currentMouseCoords.value = {
      lat: Number(e.latlng.lat.toFixed(6)),
      lng: Number(e.latlng.lng.toFixed(6))
    }
  })

  // Use markRaw to completely prevent Vue from creating a proxy around the Leaflet map
  // This is critical because Leaflet's internal methods rely on 'this' context
  map.value = markRaw(m)

  // Map events
  m.on('click', onMapClick)

  // 将 Leaflet 地图实例暴露到全局
  if (typeof window !== 'undefined') {
    ;(window as any).__webgisLeafletMap = m
    // Use a getter function that always fetches current map to avoid stale closure issues
    ;(window as any).__webgisLeafletSetView = (lat: number, lon: number, z?: number) => {
      const currentMap = (window as any).__webgisLeafletMap
      if (currentMap && currentMap._container && document.body.contains(currentMap._container)) {
        const zoomLevel = typeof z === 'number' ? z : currentMap.getZoom()
        currentMap.setView([lat, lon], zoomLevel)
      } else {
        console.warn('[LeafletMap] Map not available in global setView')
      }
    }
  }

  emit('map-ready', m)
}

const searchQuery = ref('')
const searchResults = ref<any[]>([])
const showSearchPanel = ref(false)

const toggleSearchPanel = () => {
  showSearchPanel.value = !showSearchPanel.value
  if (!showSearchPanel.value) {
    searchResults.value = []
    searchQuery.value = ''
  }
}

const performSearch = async () => {
  if (!searchQuery.value) return
  searchResults.value = []
  
  // 1. Search in WFS layers (Client-side for now as we have originalGeoJSON)
  const query = searchQuery.value.toLowerCase()
  
  wmsLayers.value.forEach(layer => {
    if (layer.serviceType === 'wfs' && layer.originalGeoJSON) {
      layer.originalGeoJSON.features.forEach((f: any) => {
        const props = f.properties || {}
        // Simple match: check if any property value contains the query
        const match = Object.values(props).some((val: any) => 
          String(val).toLowerCase().includes(query)
        )
        
        if (match) {
          searchResults.value.push({
            type: 'feature',
            layerName: layer.name,
            properties: props,
            geometry: f.geometry,
            label: props.name || props.TITLE || props.id || 'Feature'
          })
        }
      })
    }
  })
  
  // 2. Optional: Search OSM Nominatim (External)
  // Only if no local results or user explicitly wants it? 
  // Let's add it as a fallback or mixed result
  try {
    const resp = await fetch(`https://nominatim.openstreetmap.org/search?format=json&q=${encodeURIComponent(query)}`)
    if (resp.ok) {
      const data = await resp.json()
      data.forEach((item: any) => {
        searchResults.value.push({
          type: 'location',
          label: item.display_name,
          lat: parseFloat(item.lat),
          lng: parseFloat(item.lon),
          bbox: item.boundingbox // [minLat, maxLat, minLon, maxLon]
        })
      })
    }
  } catch (e) {
    console.warn('Nominatim search failed', e)
  }
}

const selectSearchResult = (result: any) => {
  // Get the map instance - prefer the global reference which is more stable
  const leafletMap = (window as any).__webgisLeafletMap || map.value
  
  if (!leafletMap) {
    console.warn('[LeafletMap] Map not available for search result selection')
    return
  }
  
  try {
    // Validate map container is still in DOM
    const container = leafletMap.getContainer?.()
    if (!container || !document.body.contains(container)) {
      console.warn('[LeafletMap] Map container not in DOM, reinitializing may be needed')
      return
    }

    if (result.type === 'feature') {
      const geoJsonLayer = L.geoJSON(result.geometry)
      const bounds = geoJsonLayer.getBounds()
      if (bounds && bounds.isValid()) {
        leafletMap.fitBounds(bounds)
        L.popup()
          .setLatLng(bounds.getCenter())
          .setContent(`<b>${result.layerName}</b><br/>${result.label}`)
          .openOn(leafletMap)
      }
    } else if (result.type === 'location') {
      const lat = Number(result.lat)
      const lng = Number(result.lng)
      if (Number.isFinite(lat) && Number.isFinite(lng)) {
        console.log('[LeafletMap] Navigating to location:', lat, lng)
        // Close search panel first
        showSearchPanel.value = false
        
        // Use the global setView function which has direct access to the original map instance
        const globalSetView = (window as any).__webgisLeafletSetView
        const globalMap = (window as any).__webgisLeafletMap
        
        // Use the local map.value reference which is more reliable with shallowRef
        const targetMap = map.value
        if (targetMap) {
          // Ensure map size is valid and force a refresh
          targetMap.invalidateSize()
          
          // Use a small delay after invalidateSize
          setTimeout(() => {
            try {
              // Direct setView call on the local map reference
              if (map.value) {
                map.value.setView([lat, lng], 14, { animate: false })
                L.marker([lat, lng]).addTo(map.value)
                  .bindPopup(result.label)
                  .openPopup()
              }
            } catch (e) {
              console.error('[LeafletMap] Error in delayed setView:', e)
            }
          }, 100)
        } else {
          console.warn('[LeafletMap] No valid map reference available')
        }
      }
    }
  } catch (error) {
    console.error('[LeafletMap] Error selecting search result:', error)
  }
}

const currentMouseCoords = ref<{ lat: number; lng: number } | null>(null)

// Format decimal degrees to DMS (degrees, minutes, seconds)
const formatDms = (dd: number, axis: 'lat' | 'lng'): string => {
  const dir = axis === 'lat' ? (dd >= 0 ? 'N' : 'S') : (dd >= 0 ? 'E' : 'W')
  const abs = Math.abs(dd)
  const d = Math.floor(abs)
  const mFloat = (abs - d) * 60
  const m = Math.floor(mFloat)
  const s = ((mFloat - m) * 60).toFixed(1)
  return `${d}°${m}′${s}″${dir}`
}

const showLocationDialog = ref(false)
const inputLocation = ref({ lat: '', lng: '' })
const coordFormat = ref<'dd' | 'dms'>('dd')
const coordProjection = ref<'wgs84' | 'gcj02' | 'bd09' | 'cgcs2000'>('wgs84')
const dmsInput = ref({
  latDeg: 0, latMin: 0, latSec: 0, latDir: 'N' as 'N' | 'S',
  lngDeg: 0, lngMin: 0, lngSec: 0, lngDir: 'E' as 'E' | 'W'
})
const dmsInputStr = ref({ lng: '', lat: '' })

// Coordinate conversion constants
const X_PI = Math.PI * 3000.0 / 180.0
const A = 6378245.0
const EE = 0.006693421622965943 // WGS84 eccentricity squared

// Transform latitude helper
const transformLat = (x: number, y: number): number => {
  let ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x))
  ret += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0
  ret += (20.0 * Math.sin(y * Math.PI) + 40.0 * Math.sin(y / 3.0 * Math.PI)) * 2.0 / 3.0
  ret += (160.0 * Math.sin(y / 12.0 * Math.PI) + 320 * Math.sin(y * Math.PI / 30.0)) * 2.0 / 3.0
  return ret
}

// Transform longitude helper
const transformLng = (x: number, y: number): number => {
  let ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x))
  ret += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0
  ret += (20.0 * Math.sin(x * Math.PI) + 40.0 * Math.sin(x / 3.0 * Math.PI)) * 2.0 / 3.0
  ret += (150.0 * Math.sin(x / 12.0 * Math.PI) + 300.0 * Math.sin(x / 30.0 * Math.PI)) * 2.0 / 3.0
  return ret
}

// Check if coordinate is out of China
const outOfChina = (lng: number, lat: number): boolean => {
  return lng < 72.004 || lng > 137.8347 || lat < 0.8293 || lat > 55.8271
}

// GCJ-02 to WGS84
const gcj02ToWgs84 = (lng: number, lat: number): { lng: number; lat: number } => {
  if (outOfChina(lng, lat)) return { lng, lat }
  let dLat = transformLat(lng - 105.0, lat - 35.0)
  let dLng = transformLng(lng - 105.0, lat - 35.0)
  const radLat = lat / 180.0 * Math.PI
  let magic = Math.sin(radLat)
  magic = 1 - EE * magic * magic
  const sqrtMagic = Math.sqrt(magic)
  dLat = (dLat * 180.0) / ((A * (1 - EE)) / (magic * sqrtMagic) * Math.PI)
  dLng = (dLng * 180.0) / (A / sqrtMagic * Math.cos(radLat) * Math.PI)
  return { lng: lng - dLng, lat: lat - dLat }
}

// BD-09 to GCJ-02
const bd09ToGcj02 = (lng: number, lat: number): { lng: number; lat: number } => {
  const x = lng - 0.0065
  const y = lat - 0.006
  const z = Math.sqrt(x * x + y * y) - 0.00002 * Math.sin(y * X_PI)
  const theta = Math.atan2(y, x) - 0.000003 * Math.cos(x * X_PI)
  return { lng: z * Math.cos(theta), lat: z * Math.sin(theta) }
}

// BD-09 to WGS84
const bd09ToWgs84 = (lng: number, lat: number): { lng: number; lat: number } => {
  const gcj = bd09ToGcj02(lng, lat)
  return gcj02ToWgs84(gcj.lng, gcj.lat)
}

// Parse DMS string to components
const parseDmsString = (dmsStr: string): { deg: number; min: number; sec: number; dir: string } | null => {
  if (!dmsStr || !dmsStr.trim()) return null
  
  // Remove extra spaces and normalize
  const normalized = dmsStr.trim().toUpperCase()
  
  // Match patterns like: 116°23'50.74" E, 116 23 50.74 E, 116°23'50" E, etc.
  const patterns = [
    /(\d+)[°\s]+(\d+)['\s]+(\d+\.?\d*)["\s]*([NSEW])/i,  // 116°23'50.74" E or 116 23 50.74 E
    /(\d+)[°\s]+(\d+)['\s]*([NSEW])/i,                    // 116°23' E (no seconds)
    /(\d+)[°\s]*([NSEW])/i                                 // 116° E (no minutes/seconds)
  ]
  
  for (const pattern of patterns) {
    const match = normalized.match(pattern)
    if (match) {
      const deg = parseFloat(match[1])
      const min = match[2] ? parseFloat(match[2]) : 0
      const sec = match[3] ? parseFloat(match[3]) : 0
      const dir = match[match.length - 1]
      
      if (!isNaN(deg) && !isNaN(min) && !isNaN(sec)) {
        return { deg, min, sec, dir }
      }
    }
  }
  
  return null
}

// Parse DMS input and update internal state
const parseDmsInput = () => {
  // Parse longitude
  const lngParsed = parseDmsString(dmsInputStr.value.lng)
  if (lngParsed) {
    dmsInput.value.lngDeg = lngParsed.deg
    dmsInput.value.lngMin = lngParsed.min
    dmsInput.value.lngSec = lngParsed.sec
    dmsInput.value.lngDir = lngParsed.dir as 'E' | 'W'
  }
  
  // Parse latitude
  const latParsed = parseDmsString(dmsInputStr.value.lat)
  if (latParsed) {
    dmsInput.value.latDeg = latParsed.deg
    dmsInput.value.latMin = latParsed.min
    dmsInput.value.latSec = latParsed.sec
    dmsInput.value.latDir = latParsed.dir as 'N' | 'S'
  }
}

// DMS to DD conversion
const dmsToDD = (deg: number, min: number, sec: number, dir: string): number => {
  let dd = deg + min / 60 + sec / 3600
  if (dir === 'S' || dir === 'W') dd = -dd
  return dd
}

// Convert input coordinates to WGS84
const convertToWgs84 = (): { lat: number; lng: number } | null => {
  let lat: number, lng: number
  
  if (coordFormat.value === 'dms') {
    lat = dmsToDD(dmsInput.value.latDeg, dmsInput.value.latMin, dmsInput.value.latSec, dmsInput.value.latDir)
    lng = dmsToDD(dmsInput.value.lngDeg, dmsInput.value.lngMin, dmsInput.value.lngSec, dmsInput.value.lngDir)
  } else {
    lat = parseFloat(inputLocation.value.lat)
    lng = parseFloat(inputLocation.value.lng)
  }
  
  if (isNaN(lat) || isNaN(lng)) return null
  
  // Convert to WGS84 based on source projection
  switch (coordProjection.value) {
    case 'gcj02':
      return gcj02ToWgs84(lng, lat)
    case 'bd09':
      return bd09ToWgs84(lng, lat)
    case 'cgcs2000':
    case 'wgs84':
    default:
      return { lat, lng }
  }
}

// Preview coordinates computed property
const previewCoords = computed(() => convertToWgs84())

const openLocationDialog = () => {
  // Reset inputs
  inputLocation.value = { lat: '', lng: '' }
  dmsInput.value = { latDeg: 0, latMin: 0, latSec: 0, latDir: 'N', lngDeg: 0, lngMin: 0, lngSec: 0, lngDir: 'E' }
  dmsInputStr.value = { lng: '', lat: '' }
  showLocationDialog.value = true
}

const goToLocation = () => {
  const coords = convertToWgs84()
  
  if (!coords) {
    ElMessage.warning('请输入有效的坐标')
    return
  }
  
  const { lat, lng } = coords
  
  // Validate coordinate ranges
  if (lat < -90 || lat > 90 || lng < -180 || lng > 180) {
    ElMessage.warning('坐标超出有效范围 (纬度: -90~90, 经度: -180~180)')
    return
  }

  if (map.value) {
    map.value.setView([lat, lng], 15)
    const marker = markRaw(L.marker([lat, lng]))
    marker.addTo(map.value)
      .bindPopup(`📍 位置: ${lat.toFixed(6)}, ${lng.toFixed(6)}<br><small>坐标系: WGS84</small>`)
      .openPopup()
    showLocationDialog.value = false
    ElMessage.success(`已定位到 ${lat.toFixed(6)}, ${lng.toFixed(6)}`)
  }
}

const onMapClick = async (e: L.LeafletMouseEvent) => {
  if (props.isMeasuringDistance || props.isMeasuringArea) {
    addMeasurePoint(e.latlng)
  } else {
    emit('map-click', {
      lat: e.latlng.lat,
      lng: e.latlng.lng,
      originalEvent: e.originalEvent
    })

    // Trigger WMS GetFeatureInfo
    await identifyWmsLayers(e.latlng)
  }
}

// Helper: detect if a value looks like an image URL
const isImageUrl = (value: any): boolean => {
  if (typeof value !== 'string') return false
  const v = value.trim().toLowerCase()
  // Check common image extensions
  if (/\.(jpg|jpeg|png|gif|bmp|webp|svg|tiff|ico)(\?.*)?$/i.test(v)) return true
  // Check data URI images
  if (v.startsWith('data:image/')) return true
  // Check common image hosting patterns
  if (/^https?:\/\/.*\/(.*\.(jpg|jpeg|png|gif|webp))/i.test(v)) return true
  return false
}

// Helper: format property value for display
const formatPropertyValue = (_key: string, value: any): string => {
  if (value === null || value === undefined || value === '') return '<span class="fi-empty">--</span>'
  if (typeof value === 'number') {
    return `<span class="fi-number">${Number.isInteger(value) ? value : value.toFixed(4)}</span>`
  }
  if (typeof value === 'boolean') {
    return `<span class="fi-bool">${value ? '✓' : '✗'}</span>`
  }
  return `<span class="fi-text">${String(value)}</span>`
}

// Helper: build rich card HTML for a single feature
const buildFeatureCardHtml = (layerName: string, properties: Record<string, any>): string => {
  const entries = Object.entries(properties || {})
  if (entries.length === 0) return ''

  // Separate image properties from regular properties
  const imageEntries: [string, string][] = []
  const regularEntries: [string, any][] = []

  for (const [key, value] of entries) {
    // Skip internal/geometry fields
    if (key.startsWith('_') || key === 'geometry' || key === 'bbox') continue
    if (isImageUrl(value)) {
      imageEntries.push([key, String(value)])
    } else {
      regularEntries.push([key, value])
    }
  }

  let html = `<div class="fi-card">`
  html += `<div class="fi-card-header"><span class="fi-layer-icon">📍</span><span class="fi-layer-name">${layerName}</span></div>`

  // Regular attributes table
  if (regularEntries.length > 0) {
    html += `<div class="fi-card-body"><table class="fi-table">`
    for (const [key, value] of regularEntries) {
      html += `<tr><td class="fi-key">${key}</td><td class="fi-value">${formatPropertyValue(key, value)}</td></tr>`
    }
    html += `</table></div>`
  }

  // Image gallery
  if (imageEntries.length > 0) {
    html += `<div class="fi-card-images">`
    for (const [key, url] of imageEntries) {
      html += `<div class="fi-img-item">`
      html += `<div class="fi-img-label">${key}</div>`
      html += `<a href="${url}" target="_blank" rel="noopener" title="点击查看大图">`
      html += `<img src="${url}" alt="${key}" class="fi-img" onerror="this.style.display='none';this.nextElementSibling.style.display='block'" />`
      html += `<span class="fi-img-error" style="display:none">图片加载失败</span>`
      html += `</a></div>`
    }
    html += `</div>`
  }

  html += `</div>`
  return html
}

const identifyWmsLayers = async (latlng: L.LatLng) => {
  if (!map.value) return

  const popupContent: string[] = []

  for (const layer of wmsLayers.value) {
    if (!layer.visible || !layer.leaflet || !(layer.leaflet instanceof L.TileLayer.WMS)) continue

    // Cast to any to access internal Leaflet WMS properties safely
    const wmsLayer = layer.leaflet as any
    const url = wmsLayer._url
    const wmsParams = wmsLayer.wmsParams
    
    const point = map.value.latLngToContainerPoint(latlng, map.value.getZoom())
    const size = map.value.getSize()
    
    // Calculate BBOX based on current view
    const bounds = map.value.getBounds()
    const crs = map.value.options.crs || L.CRS.EPSG3857
    const sw = crs.project(bounds.getSouthWest())
    const ne = crs.project(bounds.getNorthEast())
    const bbox = `${sw.x},${sw.y},${ne.x},${ne.y}`

    const params = new URLSearchParams({
      service: 'WMS',
      version: wmsParams.version,
      request: 'GetFeatureInfo',
      layers: wmsParams.layers,
      query_layers: wmsParams.layers,
      bbox: bbox,
      width: size.x.toString(),
      height: size.y.toString(),
      srs: crs.code,
      x: Math.round(point.x).toString(),
      y: Math.round(point.y).toString(),
      info_format: 'application/json',
      feature_count: '5'
    })
    
    // Append layerId for backend proxy resolution
    if (wmsParams.layerId) {
        params.append('layerId', wmsParams.layerId)
    }

    try {
      const resp = await fetch(`${url}?${params.toString()}`, {
          headers: {
             'Authorization': 'Bearer ' + (localStorage.getItem('accessToken') || '')
          }
      })
      if (resp.ok) {
        const data = await resp.json()
        if (data.features && data.features.length > 0) {
          for (const feature of data.features) {
            const cardHtml = buildFeatureCardHtml(layer.name, feature.properties)
            if (cardHtml) popupContent.push(cardHtml)
          }
        }
      }
    } catch (err) {
      console.error(`GetFeatureInfo failed for layer ${layer.name}`, err)
    }
  }

  if (popupContent.length > 0) {
    L.popup({
      maxWidth: 380,
      maxHeight: 450,
      className: 'fi-popup'
    })
      .setLatLng(latlng)
      .setContent(`<div class="fi-popup-container">${popupContent.join('')}</div>`)
      .openOn(map.value)
  }
}

// Measurement Logic
const addMeasurePoint = (latlng: L.LatLng) => {
  if (!map.value) return

  measurePoints.value.push(latlng)

  // Add marker
  const marker = L.marker(latlng, {
    icon: L.divIcon({
      className: 'measure-marker',
      html: '<div style="width: 10px; height: 10px; background: #fff; border: 2px solid #409eff; border-radius: 50%;"></div>',
      iconSize: [14, 14],
      iconAnchor: [7, 7]
    })
  }).addTo(map.value)
  measureMarkers.value.push(marker)

  // Update line or polygon
  if (measurePoints.value.length > 1) {
    if (props.isMeasuringArea) {
       // Area Measurement (Polygon)
       if (measureLines.value) {
         measureLines.value.setLatLngs([measurePoints.value]) // Polygon takes array of arrays
       } else {
         measureLines.value = L.polygon(measurePoints.value, { color: '#409eff', weight: 3, fillOpacity: 0.2 }).addTo(map.value)
       }
       
       // Calculate Area (Simple approximation)
       // For accurate geodesic area, we would need a library, but here's a basic implementation
       const area = calculateArea(measurePoints.value)
       const areaStr = area > 1000000 
         ? `${(area / 1000000).toFixed(2)} km²` 
         : `${Math.round(area)} m²`
         
       marker
        .bindTooltip(`面积: ${areaStr}`, { permanent: true, direction: 'right' })
        .openTooltip()
        
    } else {
       // Distance Measurement (Polyline)
       if (measureLines.value) {
         measureLines.value.setLatLngs(measurePoints.value)
       } else {
         measureLines.value = L.polyline(measurePoints.value, { color: '#409eff', weight: 3 }).addTo(map.value)
       }

       // Calculate total distance
       let totalDistance = 0
       for (let i = 0; i < measurePoints.value.length - 1; i++) {
         totalDistance += measurePoints.value[i].distanceTo(measurePoints.value[i + 1])
       }

       // Show tooltip at the last point
       const distanceStr =
         totalDistance > 1000
           ? `${(totalDistance / 1000).toFixed(2)} km`
           : `${Math.round(totalDistance)} m`

       marker
         .bindTooltip(`总长: ${distanceStr}`, { permanent: true, direction: 'right' })
         .openTooltip()
    }
  } else {
    marker.bindTooltip('起点', { permanent: true, direction: 'right' }).openTooltip()
  }
}

// Simple area calculation (Spherical)
const calculateArea = (latLngs: L.LatLng[]) => {
  const pointsCount = latLngs.length
  if (pointsCount < 3) return 0.0
  
  const earthRadius = 6378137 // meters
  let area = 0.0
  
  for (let i = 0; i < pointsCount; i++) {
    const p1 = latLngs[i]
    const p2 = latLngs[(i + 1) % pointsCount]
    
    area += ((p2.lng - p1.lng) * Math.PI / 180) * 
            (2 + Math.sin(p1.lat * Math.PI / 180) + Math.sin(p2.lat * Math.PI / 180))
  }
  
  area = area * earthRadius * earthRadius / 2.0
  return Math.abs(area)
}

const clearMeasurement = () => {
  if (!map.value) return

  measureMarkers.value.forEach((m) => m.remove())
  measureMarkers.value = []

  if (measureLines.value) {
    measureLines.value.remove()
    measureLines.value = null
  }

  measurePoints.value = []
}

// Print Logic - Open print configuration dialog
const printMap = () => {
  if (!mapRef.value || !map.value) {
    ElMessage.warning('地图尚未准备好')
    return
  }
  showPrintDialog.value = true
}

// Execute print with configuration
const executePrint = async () => {
  if (!mapRef.value || !map.value) {
    ElMessage.warning('地图尚未准备好')
    return
  }

  showPrintDialog.value = false

  try {
    // Center on GeoServer layer bounds before printing
    const visibleWmsLayers = wmsLayers.value.filter(l => l.visible && l.leaflet)
    if (visibleWmsLayers.length > 0) {
      // Find a layer with known bounds (use the first visible WMS layer's extent)
      const firstLayer = visibleWmsLayers[0] as any
      if (firstLayer.extent) {
        // If layer has extent info, center on it
        const bounds = L.latLngBounds(
          [firstLayer.extent.minY, firstLayer.extent.minX],
          [firstLayer.extent.maxY, firstLayer.extent.maxX]
        )
        map.value.fitBounds(bounds, { padding: [50, 50] })
        // Wait for map to update
        await new Promise(resolve => setTimeout(resolve, 500))
      }
    }

    const mapContainer = mapRef.value
    // Get actual visible map size from the container
    const containerRect = mapContainer.getBoundingClientRect()
    const mapSize = { x: Math.floor(containerRect.width), y: Math.floor(containerRect.height) }
    const config = printConfig.value
    const center = map.value.getCenter()
    const zoom = map.value.getZoom()

    // Build footer info based on config
    const footerParts: string[] = []
    if (config.showDate) footerParts.push(`打印时间: ${new Date().toLocaleString()}`)
    if (config.showCoordinates) footerParts.push(`中心坐标: ${center.lat.toFixed(4)}, ${center.lng.toFixed(4)}`)
    if (config.showZoom) footerParts.push(`缩放级别: ${zoom}`)
    if (config.customNote) footerParts.push(config.customNote)

    const printWindow = window.open('', '_blank', `width=${mapSize.x + 100},height=${mapSize.y + 200}`)
    if (!printWindow) {
      ElMessage.error('无法打开打印窗口，请检查浏览器是否阻止了弹窗')
      return
    }

    const tiles = mapContainer.querySelectorAll('.leaflet-tile-container img')
    const overlays = mapContainer.querySelectorAll('.leaflet-overlay-pane canvas, .leaflet-overlay-pane svg')

    // Create enhanced print document
    printWindow.document.write(`
      <!DOCTYPE html>
      <html>
      <head>
        <title>${config.title} - 打印预览</title>
        <style>
          * { margin: 0; padding: 0; box-sizing: border-box; }
          @page { 
            size: ${config.orientation === 'landscape' ? 'landscape' : 'portrait'}; 
            margin: 10mm;
          }
          body { 
            font-family: 'Microsoft YaHei', Arial, sans-serif;
            display: flex; 
            flex-direction: column;
            align-items: center;
            padding: 20px;
            background: white;
            min-height: auto;
          }
          .print-wrapper {
            max-width: 100%;
            display: inline-block;
          }
          html, body {
            height: auto !important;
            min-height: auto !important;
          }
          .print-header {
            text-align: center;
            margin-bottom: 15px;
          }
          .print-title {
            font-size: 24px;
            font-weight: bold;
            color: #333;
            margin-bottom: 5px;
          }
          .print-subtitle {
            font-size: 14px;
            color: #666;
          }
          .map-print-container {
            position: relative;
            width: ${mapSize.x}px;
            height: ${mapSize.y}px;
            overflow: hidden;
            ${config.showBorder ? 'border: 2px solid #333;' : ''}
            background: #f0f0f0;
          }
          .map-print-container canvas {
            position: absolute;
            top: 0;
            left: 0;
          }
          .map-print-container img {
            position: absolute;
            /* Fix tile grid lines/gaps in print */
            image-rendering: -webkit-optimize-contrast;
            image-rendering: crisp-edges;
            -webkit-backface-visibility: hidden;
            backface-visibility: hidden;
            /* Scale up tiles slightly to overlap and cover gaps */
            transform: scale(1.005);
            transform-origin: center center;
            padding: 0;
            border: none;
            outline: none;
          }
          /* North Arrow */
          .north-arrow {
            position: absolute;
            top: 15px;
            right: 15px;
            width: 40px;
            height: 50px;
            z-index: 100;
            text-align: center;
          }
          .north-arrow svg {
            width: 30px;
            height: 40px;
          }
          .north-arrow span {
            display: block;
            font-size: 12px;
            font-weight: bold;
            color: #333;
          }
          /* Scale Bar */
          .scale-bar {
            position: absolute;
            bottom: 15px;
            left: 15px;
            background: rgba(255,255,255,0.9);
            padding: 5px 10px;
            border: 1px solid #333;
            font-size: 11px;
            z-index: 100;
          }
          .scale-bar-line {
            height: 8px;
            border: 1px solid #333;
            border-top: none;
            margin-top: 3px;
          }
          .print-footer {
            margin-top: 15px;
            padding: 10px;
            text-align: center;
            font-size: 12px;
            color: #666;
            border-top: 1px solid #ddd;
            width: 100%;
          }
          .print-footer-item {
            display: inline-block;
            margin: 0 10px;
          }
          .print-actions {
            margin-top: 20px;
            text-align: center;
          }
          .print-btn {
            padding: 12px 35px;
            font-size: 16px;
            cursor: pointer;
            border: none;
            border-radius: 6px;
            margin: 0 8px;
            transition: all 0.2s;
          }
          .print-btn.primary {
            background: #409eff;
            color: white;
          }
          .print-btn.primary:hover {
            background: #66b1ff;
          }
          .print-btn.secondary {
            background: #909399;
            color: white;
          }
          .print-btn.secondary:hover {
            background: #a6a9ad;
          }
          @media print {
            .no-print { display: none !important; }
            body { padding: 0; }
          }
        </style>
      </head>
      <body>
        <div class="print-wrapper">
          <div class="print-header">
            <div class="print-title">${config.title}</div>
            ${config.subtitle ? `<div class="print-subtitle">${config.subtitle}</div>` : ''}
          </div>
          <div class="map-print-container" id="mapPrint">
            ${config.showNorthArrow ? `
              <div class="north-arrow">
                <svg viewBox="0 0 24 32" fill="#333">
                  <polygon points="12,0 20,28 12,22 4,28" fill="#333"/>
                  <polygon points="12,0 12,22 4,28" fill="#666"/>
                </svg>
                <span>N</span>
              </div>
            ` : ''}
            ${config.showScaleBar ? `
              <div class="scale-bar">
                <div>比例尺 (缩放级别: ${zoom})</div>
                <div class="scale-bar-line" style="width: 80px;"></div>
              </div>
            ` : ''}
          </div>
          ${footerParts.length > 0 ? `
            <div class="print-footer">
              ${footerParts.map(p => `<span class="print-footer-item">${p}</span>`).join(' | ')}
            </div>
          ` : ''}
          <div class="print-actions no-print">
            <button class="print-btn primary" onclick="window.print()">🖨️ 打印地图</button>
            <button class="print-btn secondary" onclick="window.close()">✕ 关闭窗口</button>
          </div>
        </div>
      </body>
      </html>
    `)

    const printContainer = printWindow.document.getElementById('mapPrint')

    // Use canvas to render all tiles seamlessly (eliminates grid lines)
    const canvas = printWindow.document.createElement('canvas')
    canvas.width = mapSize.x
    canvas.height = mapSize.y
    const ctx = canvas.getContext('2d')
    
    if (ctx) {
      ctx.fillStyle = '#f0f0f0'
      ctx.fillRect(0, 0, canvas.width, canvas.height)
      
      // Get the map container's position for calculating offsets
      const mapContainerRect = mapContainer.getBoundingClientRect()
      
      // Draw all tiles to canvas
      const tilePromises: Promise<void>[] = []
      tiles.forEach((tile: Element) => {
        const img = tile as HTMLImageElement
        if (img.complete && img.src && img.naturalWidth > 0) {
          const promise = new Promise<void>((resolve) => {
            const tempImg = new Image()
            tempImg.crossOrigin = 'anonymous'
            tempImg.onload = () => {
              try {
                // Get tile's actual position relative to the map container
                const tileRect = img.getBoundingClientRect()
                const x = tileRect.left - mapContainerRect.left
                const y = tileRect.top - mapContainerRect.top
                
                const width = tileRect.width || img.naturalWidth || 256
                const height = tileRect.height || img.naturalHeight || 256
                
                // Only draw tiles that are within the visible area
                if (x + width > 0 && y + height > 0 && x < mapSize.x && y < mapSize.y) {
                  ctx.drawImage(tempImg, x, y, width, height)
                }
              } catch (e) {
                console.warn('[Print] Error drawing tile:', e)
              }
              resolve()
            }
            tempImg.onerror = () => resolve()
            tempImg.src = img.src
          })
          tilePromises.push(promise)
        }
      })
      
      // Wait for all tiles to load and draw
      await Promise.all(tilePromises)
      printContainer?.appendChild(canvas)
    } else {
      // Fallback: copy individual tiles using bounding rect
      tiles.forEach((tile: Element) => {
        const img = tile as HTMLImageElement
        if (img.complete && img.src) {
          const tileRect = img.getBoundingClientRect()
          const mapContainerRect = mapContainer.getBoundingClientRect()
          const newImg = printWindow.document.createElement('img')
          newImg.src = img.src
          newImg.style.position = 'absolute'
          newImg.style.left = `${tileRect.left - mapContainerRect.left}px`
          newImg.style.top = `${tileRect.top - mapContainerRect.top}px`
          newImg.style.width = `${tileRect.width}px`
          newImg.style.height = `${tileRect.height}px`
          newImg.crossOrigin = 'anonymous'
          printContainer?.appendChild(newImg)
        }
      })
    }

    // Copy vector overlays
    overlays.forEach((overlay: Element) => {
      const clone = overlay.cloneNode(true) as HTMLElement
      clone.style.position = 'absolute'
      clone.style.left = '0'
      clone.style.top = '0'
      printContainer?.appendChild(clone)
    })

    printWindow.document.close()

    setTimeout(() => {
      printWindow.focus()
    }, 500)

    ElMessage.success('打印预览窗口已打开')
  } catch (error) {
    console.error('[LeafletMap] Print error:', error)
    ElMessage.error('打印失败: ' + (error as Error).message)
  }
}

// Draw Logic (Simple "Keep" feature)
// We can expose a method to "save" the current measurement as a permanent graphic
const saveDrawing = () => {
  if (!map.value || !measureLines.value) return
  
  // Clone the current shape
  const latlngs = measurePoints.value
  let layer: L.Layer
  
  if (props.isMeasuringArea) {
     layer = L.polygon(latlngs, { color: '#ff0000', weight: 2, fillOpacity: 0.3 })
  } else {
     layer = L.polyline(latlngs, { color: '#ff0000', weight: 2 })
  }
  
  layer.addTo(map.value)
  layer.bindPopup('已保存的绘图').openPopup()
  
  ElMessage.success('绘图已保存')
  // Don't clear measurement, user might want to continue or clear manually
}

// ===== Enhanced Widget Functions =====

// Export map as image
const exportMapImage = () => {
  if (!mapRef.value || !map.value) {
    ElMessage.warning('地图尚未准备好')
    return
  }

  try {
    const mapContainer = mapRef.value
    const mapSize = map.value.getSize()
    
    // Create canvas
    const canvas = document.createElement('canvas')
    canvas.width = mapSize.x
    canvas.height = mapSize.y
    const ctx = canvas.getContext('2d')
    if (!ctx) {
      ElMessage.error('无法创建画布')
      return
    }

    // Fill background
    ctx.fillStyle = '#f5f5f5'
    ctx.fillRect(0, 0, canvas.width, canvas.height)

    // Get tiles and draw them
    const tiles = mapContainer.querySelectorAll('.leaflet-tile-container img')
    let loadedCount = 0
    const totalTiles = tiles.length

    if (totalTiles === 0) {
      ElMessage.warning('未找到地图瓦片')
      return
    }

    tiles.forEach((tile: Element) => {
      const img = tile as HTMLImageElement
      if (img.complete && img.src) {
        const style = window.getComputedStyle(img)
        const transform = style.transform
        let x = 0, y = 0
        
        if (transform && transform !== 'none') {
          const matrix = transform.match(/matrix\(([^)]+)\)/)
          if (matrix) {
            const values = matrix[1].split(',').map(v => parseFloat(v.trim()))
            x = values[4] || 0
            y = values[5] || 0
          }
        }
        
        try {
          ctx.drawImage(img, x, y)
        } catch (e) {
          console.warn('Cannot draw tile:', e)
        }
      }
      loadedCount++
    })

    // Download
    const link = document.createElement('a')
    link.download = `map-export-${new Date().toISOString().slice(0,10)}.png`
    link.href = canvas.toDataURL('image/png')
    link.click()

    ElMessage.success('地图图片已导出')
  } catch (error) {
    console.error('[LeafletMap] Export error:', error)
    ElMessage.error('导出失败')
  }
}

// Toggle fullscreen mode
const toggleFullscreen = () => {
  const container = mapRef.value?.parentElement
  if (!container) return
  const fullscreenTarget = container.closest<HTMLElement>('.app-container') || container

  if (!isFullscreen.value) {
    if (fullscreenTarget.requestFullscreen) {
      fullscreenTarget.requestFullscreen()
    }
    isFullscreen.value = true
  } else {
    if (document.exitFullscreen) {
      document.exitFullscreen()
    }
    isFullscreen.value = false
  }
}

// Listen for fullscreen change
if (typeof document !== 'undefined') {
  document.addEventListener('fullscreenchange', () => {
    isFullscreen.value = !!document.fullscreenElement
  })
}

// Toggle measure distance mode
const toggleMeasureDistance = () => {
  measureDistanceActive.value = !measureDistanceActive.value
  if (measureDistanceActive.value) {
    ElMessage.info('点击地图添加测量点，双击结束测量')
  } else {
    clearMeasurement()
  }
}

// Reset map to initial view
const resetMapView = () => {
  if (!map.value) return
  
  const center: [number, number] = [
    props.centerLatitude ?? defaultCenter[0],
    props.centerLongitude ?? defaultCenter[1]
  ]
  const zoom = props.zoomLevel ?? defaultZoom
  
  map.value.setView(center, zoom)
  ElMessage.success('视图已重置')
}

// Switch basemap
const switchBasemap = (basemapId: string) => {
  console.log(`[LeafletMap] switchBasemap called with: ${basemapId}`)
  
  if (!map.value) {
    console.error('[LeafletMap] Map not initialized')
    return
  }
  
  const basemap = basemapOptions.value.find(b => b.id === basemapId)
  if (!basemap) {
    console.error(`[LeafletMap] Basemap not found: ${basemapId}`)
    console.log('[LeafletMap] Available basemaps:', basemapOptions.value.map(b => b.id))
    return
  }

  console.log(`[LeafletMap] Found basemap: ${basemap.name}, URL: ${basemap.url}`)

  // Remove current basemap
  if (currentBasemapLayer.value) {
    console.log('[LeafletMap] Removing current basemap layer')
    currentBasemapLayer.value.remove()
  }

  // Add new basemap - mark as raw to prevent Vue proxy interference
  console.log('[LeafletMap] Adding new basemap layer')
  const newLayer = createBasemapLayer(basemapId)
  if (!newLayer) return

  if (splitViewEnabled.value) {
    newLayer.remove()
  } else {
    newLayer.addTo(map.value)
    newLayer.bringToBack()
  }
  
  currentBasemapLayer.value = newLayer
  currentBasemap.value = basemapId
  if (splitViewEnabled.value) createSplitViewBasemapLayers()
  showBasemapPanel.value = false
  
  console.log('[LeafletMap] Basemap switch complete')
  ElMessage.success(`已切换到 ${basemap.name}`)
}

const loadWmsLayers = async () => {
  try {
    const resp = await getLayerList({
      providerType: 'geoserver',
      serviceType: 'wms'
    })

    let raw: any = resp as any
    let list: LayerVO[] = []

    if (Array.isArray(raw)) {
      list = raw
    } else if (Array.isArray(raw?.data)) {
      list = raw.data
    } else if (Array.isArray(raw?.data?.list)) {
      list = raw.data.list
    }

    if (!Array.isArray(list)) {
      loading.value = false
      return
    }

    // Filter for GeoServer WMS layers
    list = list.filter(
      (l) =>
        (l.providerType ?? 'arcgis') === 'geoserver' &&
        ['wms', 'layergroup'].includes((l.serviceType ?? '').toLowerCase()) &&
        !!l.workspace &&
        !!l.layerName
    )

    // Align display order with ArcGIS: sort by `order` ascending (undefined last),
    // and rely on addTo + bringToFront so smaller `order` appears on top.
    list.sort((a: any, b: any) => {
      const ao = typeof (a as any).order === 'number' ? (a as any).order : Number.POSITIVE_INFINITY
      const bo = typeof (b as any).order === 'number' ? (b as any).order : Number.POSITIVE_INFINITY
      return ao - bo
    })

    const m = map.value
    if (!m) {
      loading.value = false
      return
    }

    wmsLayers.value = await Promise.all(list.map(async (l: LayerVO) => {
      const layerState: WmsLayerState = {
        ...l,
        visible: l.visible !== false,
        legendUrl: ''
      }

      if (l.workspace && l.layerName) {
        const url = '/admin-api/webgis/geoserver/wms'
        const legendUrl = '/admin-api/webgis/geoserver/legend'
        const layersParam = `${l.workspace}:${l.layerName}`
        const ticket = await getTileTicket(l.id, l.datasourceId)

        // Construct Legend URL with datasourceId for fallback.
        const datasourceIdValue = l.datasourceId ? l.datasourceId.toString() : ''
        const legendParams = new URLSearchParams({
          layerId: l.id.toString(),
          ...(datasourceIdValue && { datasourceId: datasourceIdValue }),
          layer: layersParam,
          ticket,
          format: 'image/png',
          width: '20',
          height: '20'
        })
        layerState.legendUrl = `${legendUrl}?${legendParams.toString()}`

        // Use a short-lived, tenant and layer-bound ticket. Never put a tenant
        // identifier or long-lived access token into a browser image URL.
        const tileLayer = L.tileLayer.wms(url, {
          layers: layersParam,
          format: 'image/png',
          transparent: true,
          uppercase: true,
          version: '1.1.0',
          crs: L.CRS.EPSG3857,
          // Pass layerId to backend so it can find the correct datasource
          layerId: l.id,
          // Pass datasourceId as fallback for dynamic layer resolution
          ...(l.datasourceId && { datasourceId: l.datasourceId }),
          ticket
        } as any) // Cast to any to allow custom params

        // Mark Leaflet layer as raw to prevent Vue proxy interference
        layerState.leaflet = markRaw(tileLayer)
        
        // Add error handling for WMS layer
        tileLayer.on('tileerror', (error: any) => {
          const key = l.id ?? `${l.workspace}:${l.layerName}`
          if (!tileErrorLayers.has(key)) {
            tileErrorLayers.add(key)
            console.warn(`[LeafletMap] WMS tile failed for ${l.name}; suppressing repeated tile errors for this layer.`, {
              url: error.tile?.src
            })
          }
        })
        tileLayer.on('tileload', () => {
          console.log(`[LeafletMap] WMS tile loaded for ${l.name}`)
        })
        
        if (layerState.visible) {
          console.log(`[LeafletMap] Adding WMS layer: ${l.name} (${layersParam})`)
          tileLayer.addTo(m)
          // Bring WMS layers to front (above basemap)
          tileLayer.bringToFront()
        }
      }

      return layerState
    }))
    
    console.log(`[LeafletMap] Loaded ${wmsLayers.value.length} WMS layers`)
  } catch (e) {
    console.error('[LeafletMap] Error loading layers:', e)
    ElMessage.error('加载 GeoServer 图层失败')
  } finally {
    loading.value = false
  }
}

const loadWfsLayers = async () => {
  try {
    console.log('[LeafletMap] 🔍 Fetching GeoServer WFS layers...')
    const resp = await getLayerList({
      providerType: 'geoserver',
      serviceType: 'wfs'
    })

    let raw: any = resp as any
    let list: LayerVO[] = []

    if (Array.isArray(raw)) {
      list = raw
    } else if (Array.isArray(raw?.data)) {
      list = raw.data
    } else if (Array.isArray(raw?.data?.list)) {
      list = raw.data.list
    }

    if (!Array.isArray(list)) return

    // Filter for GeoServer WFS layers
    list = list.filter(
      (l) =>
        (l.providerType ?? 'arcgis') === 'geoserver' &&
        (l.serviceType ?? '').toLowerCase() === 'wfs' &&
        !!l.workspace &&
        !!l.layerName
    )

    const m = map.value
    if (!m) return

    // Process each WFS layer
    for (const l of list) {
      if (!l.workspace || !l.layerName) continue

      const layerState: WmsLayerState = {
        ...l,
        visible: l.visible !== false,
        legendUrl: '' // WFS doesn't have a standard GetLegendGraphic, maybe use a static icon
      }
      
      // Fetch GeoJSON data
      const url = '/admin-api/webgis/geoserver/wfs'
      const typeName = `${l.workspace}:${l.layerName}`
      const tenantIdValue = requireTenantId()
      const params = new URLSearchParams({
        layerId: l.id.toString(),
        service: 'WFS',
        version: '1.0.0',
        request: 'GetFeature',
        typeName: typeName,
        outputFormat: 'application/json',
        'tenant-id': tenantIdValue
      })

      try {
        const response = await fetch(`${url}?${params.toString()}`, {
            headers: {
                'tenant-id': tenantIdValue
            }
        })
        if (response.ok) {
            const geojson = await response.json()
            const geoJsonLayer = L.geoJSON(geojson, {
                onEachFeature: (feature, featureLayer) => {
                    if (feature.properties) {
                        const cardHtml = buildFeatureCardHtml(l.name, feature.properties)
                        if (cardHtml) {
                            featureLayer.bindPopup(cardHtml, {
                                maxWidth: 380,
                                maxHeight: 450,
                                className: 'fi-popup'
                            })
                        }
                    }
                }
            })
            
            // Store as WMS layer state for simplicity in the list (or create separate wfsLayers list)
            // For now, let's add to wmsLayers so it shows up in the panel
            // But we need to handle the type difference. 
            // Let's actually use a separate list or unify them.
            // Reusing WmsLayerState but 'leaflet' property is generic Layer
            // Mark GeoJSON layer as raw to prevent Vue proxy interference
            layerState.leaflet = markRaw(geoJsonLayer) as any
            layerState.originalGeoJSON = geojson
            
            if (layerState.visible) {
                geoJsonLayer.addTo(m)
            }
            wmsLayers.value = [...wmsLayers.value, layerState]
        }
      } catch (err) {
        console.error(`Error loading WFS layer ${l.name}:`, err)
      }
    }
  } catch (e) {
    console.error('[LeafletMap] Error loading WFS layers:', e)
  }
}

const toggleLayer = (layer: WmsLayerState) => {
  const m = map.value
  if (!m || !layer.leaflet) return

  if (layer.visible) {
    layer.leaflet.addTo(m)
  } else {
    layer.leaflet.removeFrom(m)
  }
}

const filterLayer = (layer: WmsLayerState, text: string) => {
  if (!layer.leaflet || !(layer.leaflet instanceof L.GeoJSON)) return

  const searchText = text.toLowerCase()
  layer.leaflet.clearLayers()
  
  // We need to access the original data to re-filter. 
  // L.GeoJSON doesn't store original data by default in a way that's easy to reset without keeping a copy.
  // But we can store it in the layer state.
  if (!layer.originalGeoJSON) return

  const filteredData = {
    type: 'FeatureCollection',
    features: layer.originalGeoJSON.features.filter((f: any) => {
      if (!searchText) return true
      // Search in all properties
      return Object.values(f.properties || {}).some((val: any) => 
        String(val).toLowerCase().includes(searchText)
      )
    })
  }
  
  layer.leaflet.addData(filteredData as any)
}

// Load WMTS layers from GeoServer
const loadWmtsLayers = async () => {
  try {
    console.log('[LeafletMap] 🔍 Fetching GeoServer WMTS layers...')
    const resp = await getLayerList({
      providerType: 'geoserver',
      serviceType: 'wmts'
    })

    let raw: any = resp as any
    let list: LayerVO[] = []

    if (Array.isArray(raw)) {
      list = raw
    } else if (Array.isArray(raw?.data)) {
      list = raw.data
    } else if (Array.isArray(raw?.data?.list)) {
      list = raw.data.list
    }

    if (!Array.isArray(list) || list.length === 0) {
      console.log('[LeafletMap] No WMTS layers found')
      return
    }

    // Filter for GeoServer WMTS layers
    list = list.filter(
      (l) =>
        (l.providerType ?? 'arcgis') === 'geoserver' &&
        (l.serviceType ?? '').toLowerCase() === 'wmts' &&
        !!l.workspace &&
        !!l.layerName
    )

    const m = map.value
    if (!m) return

    const tenantIdValue = requireTenantId()
    
    for (const l of list) {
      const layerState: WmsLayerState = {
        ...l,
        visible: l.visible !== false,
        legendUrl: '',
        serviceType: 'wmts'
      }

      // WMTS URL through proxy
      const wmtsUrl = '/admin-api/webgis/geoserver/wmts'
      const layerName = `${l.workspace}:${l.layerName}`
      
      // Create WMTS tile layer using standard tile layer with WMTS URL pattern
      // GeoServer GWC WMTS URL pattern: {z}/{x}/{y}
      const tileMatrixSet = 'EPSG:900913' // WebMercator
      const style = ''
      
      const wmtsParams = new URLSearchParams({
        SERVICE: 'WMTS',
        REQUEST: 'GetTile',
        VERSION: '1.0.0',
        LAYER: layerName,
        STYLE: style,
        TILEMATRIXSET: tileMatrixSet,
        FORMAT: 'image/png',
        layerId: l.id.toString(),
        'tenant-id': String(tenantIdValue)
      })
      
      // Use tile URL pattern with placeholders
      const tileUrl = `${wmtsUrl}?${wmtsParams.toString()}&TILEMATRIX={z}&TILEROW={y}&TILECOL={x}`
      
      const tileLayer = L.tileLayer(tileUrl, {
        maxZoom: 19,
        tms: false
      })

      // Mark WMTS layer as raw to prevent Vue proxy interference
      layerState.leaflet = markRaw(tileLayer)
      
      // Add error handling
      tileLayer.on('tileerror', (error: any) => {
        console.error(`[LeafletMap] WMTS tile error for ${l.name}:`, error)
      })
      
      if (layerState.visible) {
        console.log(`[LeafletMap] Adding WMTS layer: ${l.name} (${layerName})`)
        tileLayer.addTo(m)
        tileLayer.bringToFront()
      }

      wmsLayers.value = [...wmsLayers.value, layerState]
    }

    console.log(`[LeafletMap] Loaded ${list.length} WMTS layers`)
  } catch (e) {
    console.error('[LeafletMap] Error loading WMTS layers:', e)
  }
}

onMounted(async () => {
  initMap()
  await loadWmsLayers()
  await loadWfsLayers()
  await loadWmtsLayers()
})

// Watchers
watch(
  () => [props.centerLatitude, props.centerLongitude, props.zoomLevel],
  ([lat, lon, zoom]) => {
    if (!map.value || lat == null || lon == null) return
    const targetZoom = zoom ?? map.value.getZoom()
    map.value.setView([lat, lon], targetZoom)
  }
)

watch(
  () => [props.isMeasuringDistance, props.isMeasuringArea],
  ([dist, area]) => {
    if (!dist && !area) {
      clearMeasurement()
    } else {
      const type = dist ? '距离' : '面积'
      ElMessage.info(`点击地图开始测量${type}，再次点击添加节点`)
    }
  }
)

onUnmounted(() => {
  disableSplitView()
  stopSplitViewDrag()
  if (map.value) {
    map.value.remove()
    map.value = null
  }
})

// Add a WMS layer dynamically
const addWmsLayer = async (layerConfig: {
  id: number
  name: string
  workspace: string
  layerName: string
  datasourceId: number
  visible?: boolean
  opacity?: number
  serviceType?: string
}) => {
  const m = map.value
  if (!m) {
    console.warn('[LeafletMap] Map not initialized, cannot add layer')
    return false
  }

  // Check if layer already exists to prevent duplicates
  const existingLayer = wmsLayers.value.find(l => Number(l.id) === Number(layerConfig.id))
  if (existingLayer) {
    console.log(`[LeafletMap] Layer ${layerConfig.name} (ID: ${layerConfig.id}) already exists, skipping duplicate add`)
    return true
  }

  const url = '/admin-api/webgis/geoserver/wms'
  const legendUrlBase = '/admin-api/webgis/geoserver/legend'
  const layersParam = `${layerConfig.workspace}:${layerConfig.layerName}`
  const ticket = await getTileTicket(layerConfig.id, layerConfig.datasourceId)

  // Construct Legend URL
  const legendParams = new URLSearchParams({
    layerId: layerConfig.id.toString(),
    datasourceId: layerConfig.datasourceId.toString(),
    layer: layersParam,
    ticket,
    format: 'image/png',
    width: '20',
    height: '20'
  })
  const legendUrl = `${legendUrlBase}?${legendParams.toString()}`

  console.log(`[LeafletMap] Creating WMS layer with datasourceId: ${layerConfig.datasourceId}`)
  
  // Mark WMS layer as raw to prevent Vue proxy interference
  const tileLayer = markRaw(L.tileLayer.wms(url, {
    layers: layersParam,
    format: 'image/png',
    transparent: true,
    uppercase: true,
    version: '1.1.0',
    crs: L.CRS.EPSG3857,
    layerId: layerConfig.id,
    datasourceId: layerConfig.datasourceId,
    ticket
  } as any))
  
  console.log(`[LeafletMap] WMS layer options:`, tileLayer.wmsParams)

  const layerState = {
    id: layerConfig.id,
    name: layerConfig.name,
    workspace: layerConfig.workspace,
    layerName: layerConfig.layerName,
    datasourceId: layerConfig.datasourceId,
    visible: layerConfig.visible !== false,
    opacity: layerConfig.opacity ?? 1,
    legendUrl: legendUrl,
    leaflet: tileLayer,
    providerType: 'geoserver',
    serviceType: layerConfig.serviceType || 'wms'
  } as WmsLayerState

  // Add error handling
  tileLayer.on('tileerror', (error: any) => {
    const key = layerConfig.id ?? `${layerConfig.workspace}:${layerConfig.layerName}`
    if (!tileErrorLayers.has(key)) {
      tileErrorLayers.add(key)
      console.warn(`[LeafletMap] WMS tile failed for ${layerConfig.name}; suppressing repeated tile errors for this layer.`, {
        url: error.tile?.src
      })
    }
  })
  tileLayer.on('tileload', () => {
    console.log(`[LeafletMap] WMS tile loaded for ${layerConfig.name}`)
  })

  if (layerState.visible) {
    console.log(`[LeafletMap] Adding dynamic WMS layer: ${layerConfig.name} (${layersParam})`)
    tileLayer.addTo(m)
    tileLayer.bringToFront()
  }

  wmsLayers.value = [...wmsLayers.value, layerState]
  console.log(`[LeafletMap] Layer ${layerConfig.name} added successfully`)
  return true
}

// Toggle layer visibility by layer ID
const toggleLayerById = (layerId: number, visible: boolean) => {
  console.log(`[LeafletMap] toggleLayerById called with layerId: ${layerId} (type: ${typeof layerId}), visible: ${visible}`)
  console.log(`[LeafletMap] Current wmsLayers:`, wmsLayers.value.map(l => ({ id: l.id, idType: typeof l.id, name: l.name })))
  
  // Use Number() for robust comparison to handle string/number type mismatches
  const layer = wmsLayers.value.find(l => Number(l.id) === Number(layerId))
  if (!layer) {
    console.warn(`[LeafletMap] Layer with ID ${layerId} not found in wmsLayers`)
    return false
  }
  
  layer.visible = visible
  // Trigger reactivity by creating new array reference
  wmsLayers.value = [...wmsLayers.value]

  const m = map.value
  if (!m) {
    console.warn(`[LeafletMap] Map not available`)
    return false
  }
  if (!layer.leaflet) {
    console.warn(`[LeafletMap] Layer ${layer.name} has no leaflet instance`)
    return false
  }
  
  console.log(`[LeafletMap] Toggle layer ${layer.name} (ID: ${layerId}) visibility to ${visible}`)
  
  try {
    if (visible) {
      // Check if layer is already on map before adding
      if (!m.hasLayer(layer.leaflet)) {
        layer.leaflet.addTo(m)
        layer.leaflet.bringToFront()
        console.log(`[LeafletMap] Layer ${layer.name} added to map`)
      } else {
        console.log(`[LeafletMap] Layer ${layer.name} already on map`)
      }
    } else {
      // Use map.removeLayer for more reliable removal
      if (m.hasLayer(layer.leaflet)) {
        m.removeLayer(layer.leaflet)
        console.log(`[LeafletMap] Layer ${layer.name} removed from map`)
      } else {
        console.log(`[LeafletMap] Layer ${layer.name} was not on map`)
      }
    }
  } catch (error) {
    console.error(`[LeafletMap] Error toggling layer ${layer.name}:`, error)
    return false
  }
  return true
}

// Set layer opacity
const setLayerOpacity = (layerId: number, opacity: number): boolean => {
  const layer = wmsLayers.value.find(l => l.id === layerId)
  if (!layer) {
    console.warn(`[LeafletMap] Layer with ID ${layerId} not found`)
    return false
  }
  
  if (!layer.leaflet) {
    console.warn(`[LeafletMap] Layer ${layer.name} has no leaflet instance`)
    return false
  }
  
  console.log(`[LeafletMap] Setting opacity for layer ${layer.name} (ID: ${layerId}) to ${opacity}`)
  
  try {
    // Update the layer's opacity property
    layer.opacity = opacity
    // Trigger reactivity by creating new array reference
    wmsLayers.value = [...wmsLayers.value]

    // Apply opacity to the Leaflet layer instance
    if ('setOpacity' in layer.leaflet && typeof layer.leaflet.setOpacity === 'function') {
      layer.leaflet.setOpacity(opacity)
    } else if ('setStyle' in layer.leaflet && typeof layer.leaflet.setStyle === 'function') {
      // For GeoJSON layers
      layer.leaflet.setStyle({ opacity: opacity, fillOpacity: opacity * 0.7 })
    } else {
      console.warn(`[LeafletMap] Layer ${layer.name} does not support opacity changes`)
      return false
    }
    
    console.log(`[LeafletMap] Successfully set opacity for layer ${layer.name}`)
    return true
  } catch (error) {
    console.error(`[LeafletMap] Error setting opacity for layer ${layer.name}:`, error)
    return false
  }
}

const ensureSplitViewPane = (name: string) => {
  const m = map.value
  if (!m) return null
  const pane = m.getPane(name) ?? m.createPane(name)
  pane.style.left = '0'
  pane.style.top = '0'
  pane.style.overflow = 'hidden'
  pane.style.zIndex = '650'
  pane.style.pointerEvents = 'none'
  return pane
}

const updateSplitViewPaneBounds = () => {
  const size = map.value?.getSize()
  if (!size) return
  for (const paneName of [splitViewLeftPaneName, splitViewRightPaneName]) {
    const pane = map.value?.getPane(paneName)
    if (!pane) continue
    pane.style.width = `${size.x}px`
    pane.style.height = `${size.y}px`
  }
}

const applySplitViewClip = () => {
  const leftPane = map.value?.getPane(splitViewLeftPaneName)
  const rightPane = map.value?.getPane(splitViewRightPaneName)
  if (!leftPane || !rightPane) return
  updateSplitViewPaneBounds()
  leftPane.style.clipPath = `inset(0 ${100 - splitViewPosition.value}% 0 0)`
  rightPane.style.clipPath = `inset(0 0 0 ${splitViewPosition.value}%)`
}

const updateSplitViewPosition = (position: number) => {
  splitViewPosition.value = Math.min(100, Math.max(0, position))
  applySplitViewClip()
}

const moveSplitViewLayer = (layer: WmsLayerState, pane?: string, visible = true) => {
  const m = map.value
  if (!m || !layer.leaflet) return
  if (m.hasLayer(layer.leaflet)) m.removeLayer(layer.leaflet)
  if (pane) layer.leaflet.options.pane = pane
  else delete layer.leaflet.options.pane
  layer.visible = visible
  if (visible) {
    layer.leaflet.addTo(m)
    layer.leaflet.bringToFront?.()
  }
}

const applyLeafletLayerOpacity = (layer: WmsLayerState, opacity: number) => {
  layer.opacity = opacity
  if (!layer.leaflet) return
  if ('setOpacity' in layer.leaflet && typeof layer.leaflet.setOpacity === 'function') {
    layer.leaflet.setOpacity(opacity)
  } else if ('setStyle' in layer.leaflet && typeof layer.leaflet.setStyle === 'function') {
    layer.leaflet.setStyle({ opacity, fillOpacity: opacity * 0.7 })
  }
}

const removeSplitViewBasemapLayers = () => {
  splitViewBasemapLayers.value.left?.remove()
  splitViewBasemapLayers.value.right?.remove()
  splitViewBasemapLayers.value = { left: null, right: null }
}

const createSplitViewBasemapLayers = () => {
  const m = map.value
  if (!m) return

  removeSplitViewBasemapLayers()
  const leftBasemap = createBasemapLayer(currentBasemap.value, splitViewLeftPaneName)
  const rightBasemap = createBasemapLayer(currentBasemap.value, splitViewRightPaneName)
  if (!leftBasemap || !rightBasemap) return

  leftBasemap.addTo(m)
  rightBasemap.addTo(m)
  leftBasemap.bringToBack?.()
  rightBasemap.bringToBack?.()
  splitViewBasemapLayers.value = {
    left: leftBasemap,
    right: rightBasemap
  }
}

const disableSplitView = () => {
  const m = map.value
  for (const [layerId, original] of splitViewOriginalStates) {
    const layer = wmsLayers.value.find(item => Number(item.id) === layerId)
    if (layer) {
      applyLeafletLayerOpacity(layer, original.opacity ?? 1)
      moveSplitViewLayer(layer, original.pane, original.visible)
    }
  }
  splitViewOriginalStates.clear()
  removeSplitViewBasemapLayers()
  if (m && currentBasemapLayer.value && !m.hasLayer(currentBasemapLayer.value)) {
    currentBasemapLayer.value.addTo(m)
    currentBasemapLayer.value.bringToBack?.()
  }
  const leftPane = m?.getPane(splitViewLeftPaneName)
  const rightPane = m?.getPane(splitViewRightPaneName)
  if (leftPane) leftPane.style.clipPath = ''
  if (rightPane) rightPane.style.clipPath = ''
  splitViewEnabled.value = false
  splitViewLeftLayerId.value = null
  splitViewRightLayerId.value = null
  wmsLayers.value = [...wmsLayers.value]
}

const enableSplitView = (leftLayerId: number, rightLayerId: number) => {
  if (Number(leftLayerId) === Number(rightLayerId)) return false
  const leftLayer = wmsLayers.value.find(layer => Number(layer.id) === Number(leftLayerId))
  const rightLayer = wmsLayers.value.find(layer => Number(layer.id) === Number(rightLayerId))
  if (!leftLayer?.leaflet || !rightLayer?.leaflet || !map.value) return false

  disableSplitView()
  ensureSplitViewPane(splitViewLeftPaneName)
  ensureSplitViewPane(splitViewRightPaneName)
  if (currentBasemapLayer.value) currentBasemapLayer.value.remove()
  createSplitViewBasemapLayers()
  for (const layer of wmsLayers.value) {
    splitViewOriginalStates.set(Number(layer.id), {
      pane: layer.leaflet?.options?.pane,
      visible: layer.visible,
      opacity: layer.opacity
    })
  }
  for (const layer of wmsLayers.value) {
    const isComparedLayer =
      Number(layer.id) === Number(leftLayer.id) || Number(layer.id) === Number(rightLayer.id)
    if (!isComparedLayer && layer.leaflet && map.value.hasLayer(layer.leaflet)) {
      map.value.removeLayer(layer.leaflet)
      layer.visible = false
    }
  }
  moveSplitViewLayer(leftLayer, splitViewLeftPaneName)
  moveSplitViewLayer(rightLayer, splitViewRightPaneName)
  for (const layer of [leftLayer, rightLayer]) {
    applyLeafletLayerOpacity(layer, Math.min(layer.opacity ?? 1, splitViewOverlayOpacity))
  }
  splitViewLeftLayerId.value = Number(leftLayer.id)
  splitViewRightLayerId.value = Number(rightLayer.id)
  splitViewEnabled.value = true
  wmsLayers.value = [...wmsLayers.value]
  applySplitViewClip()
  return true
}

const moveSplitViewDivider = (event: MouseEvent) => {
  const rect = mapRef.value?.getBoundingClientRect()
  if (!rect?.width) return
  updateSplitViewPosition((event.clientX - rect.left) / rect.width * 100)
}

const stopSplitViewDrag = () => {
  document.removeEventListener('mousemove', moveSplitViewDivider)
  document.removeEventListener('mouseup', stopSplitViewDrag)
}

const startSplitViewDrag = (event: MouseEvent) => {
  event.preventDefault()
  moveSplitViewDivider(event)
  document.addEventListener('mousemove', moveSplitViewDivider)
  document.addEventListener('mouseup', stopSplitViewDrag)
}

// Expose methods for parent component
defineExpose({
  switchBasemap,
  getMap: () => map.value,
  resetView: resetMapView,
  currentBasemap,
  toggleLayerById,
  addWmsLayer,
  setLayerOpacity,
  wmsLayers,
  enableSplitView,
  updateSplitViewPosition,
  disableSplitView,
  splitViewEnabled,
  splitViewPosition
})
</script>

<style scoped>
.leaflet-map-container {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  width: 100%;
  height: 100%;
  z-index: 1; /* Map layer - widgets should have higher z-index */
}

.split-view-divider {
  position: absolute;
  top: 0;
  bottom: 0;
  width: 3px;
  z-index: 900;
  cursor: ew-resize;
  background: rgba(255, 255, 255, 0.95);
  box-shadow: 0 0 0 1px rgba(31, 41, 55, 0.25), 0 0 12px rgba(31, 41, 55, 0.35);
  transform: translateX(-50%);
}

.split-view-divider-handle {
  position: absolute;
  top: 50%;
  left: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  color: white;
  font-size: 20px;
  font-weight: 700;
  border-radius: 50%;
  background: #1677ff;
  box-shadow: 0 4px 12px rgba(22, 119, 255, 0.35);
  transform: translate(-50%, -50%);
}

.leaflet-map {
  width: 100%;
  height: 100%;
}

.leaflet-loading {
  position: absolute;
  top: 0;
  left: 0;
  z-index: 1002;
  display: flex;
  width: 100%;
  height: 100%;
  align-items: center;
  justify-content: center;
  background-color: rgba(255, 255, 255, 0.7);
}

/* GeoServer Toolbar - Round Blue Buttons like ArcGIS */
.geoserver-toolbar {
  position: absolute;
  top: 100px;
  left: 15px;
  z-index: 1000;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.geoserver-tool-btn {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background-color: var(--el-color-primary);
  border: 1px solid var(--el-color-primary);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
  transition: all 0.2s ease;
}

.geoserver-tool-btn:hover {
  background-color: var(--el-color-primary-light-3);
  border-color: var(--el-color-primary-light-3);
  transform: scale(1.05);
}

.geoserver-tool-btn:active {
  background-color: var(--el-color-primary-dark-2);
  border-color: var(--el-color-primary-dark-2);
  transform: scale(0.95);
}

.geoserver-tool-btn.active {
  background-color: var(--el-color-primary-dark-2);
  border-color: var(--el-color-primary-dark-2);
  box-shadow: 0 0 0 3px rgba(64, 158, 255, 0.25);
}

.geoserver-tool-btn svg {
  pointer-events: none;
}

/* GeoServer Search Panel */
.geoserver-search-panel {
  position: absolute;
  top: 100px;
  left: 75px;
  z-index: 1001;
  width: 280px;
  background: var(--el-bg-color);
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  overflow: hidden;
  border: 1px solid var(--el-border-color);
}

.search-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  background: var(--el-color-primary);
  color: var(--el-color-white);
  font-weight: 500;
}

.close-btn {
  background: none;
  border: none;
  color: white;
  font-size: 18px;
  cursor: pointer;
  padding: 0 4px;
}

.close-btn:hover {
  opacity: 0.8;
}

/* ===== Feature Info Card Popup Styles ===== */
:deep(.fi-popup .leaflet-popup-content-wrapper) {
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.18);
  padding: 0;
  overflow: hidden;
}

:deep(.fi-popup .leaflet-popup-content) {
  margin: 0;
  min-width: 280px;
  max-width: 380px;
}

:deep(.fi-popup .leaflet-popup-tip) {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.12);
}

:deep(.fi-popup-container) {
  max-height: 420px;
  overflow-y: auto;
  font-size: 13px;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
}

:deep(.fi-card) {
  border-bottom: 1px solid #f0f0f0;
}

:deep(.fi-card:last-child) {
  border-bottom: none;
}

:deep(.fi-card-header) {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  background: linear-gradient(135deg, #409eff 0%, #337ecc 100%);
  color: white;
  font-weight: 600;
  font-size: 14px;
}

:deep(.fi-layer-icon) {
  font-size: 16px;
}

:deep(.fi-layer-name) {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

:deep(.fi-card-body) {
  padding: 0;
}

:deep(.fi-table) {
  width: 100%;
  border-collapse: collapse;
}

:deep(.fi-table tr) {
  transition: background 0.15s;
}

:deep(.fi-table tr:hover) {
  background: #f5f7fa;
}

:deep(.fi-table tr:nth-child(even)) {
  background: #fafbfc;
}

:deep(.fi-table tr:nth-child(even):hover) {
  background: #f0f2f5;
}

:deep(.fi-key) {
  padding: 8px 12px;
  font-weight: 500;
  color: #606266;
  white-space: nowrap;
  width: 40%;
  border-bottom: 1px solid #f5f5f5;
  font-size: 12px;
  text-transform: capitalize;
}

:deep(.fi-value) {
  padding: 8px 12px;
  color: #303133;
  word-break: break-word;
  border-bottom: 1px solid #f5f5f5;
}

:deep(.fi-number) {
  font-family: 'SF Mono', Monaco, 'Cascadia Code', monospace;
  color: #e6a23c;
  font-weight: 500;
}

:deep(.fi-bool) {
  font-weight: 600;
}

:deep(.fi-empty) {
  color: #c0c4cc;
  font-style: italic;
}

:deep(.fi-text) {
  color: #303133;
}

:deep(.fi-card-images) {
  padding: 12px;
  background: #fafbfc;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

:deep(.fi-img-item) {
  flex: 1 1 calc(50% - 5px);
  min-width: 120px;
}

:deep(.fi-img-label) {
  font-size: 11px;
  color: #909399;
  margin-bottom: 4px;
  font-weight: 500;
  text-transform: capitalize;
}

:deep(.fi-img) {
  width: 100%;
  max-height: 160px;
  object-fit: cover;
  border-radius: 8px;
  border: 1px solid #ebeef5;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

:deep(.fi-img:hover) {
  transform: scale(1.03);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

:deep(.fi-img-error) {
  display: block;
  padding: 12px;
  background: #fef0f0;
  color: #f56c6c;
  border-radius: 6px;
  text-align: center;
  font-size: 12px;
}

/* Legacy popup styles (backward compat) */
:deep(.wms-popup) {
  max-height: 300px;
  overflow-y: auto;
  font-size: 12px;
}

:deep(.popup-section h5) {
  margin: 0 0 5px 0;
  border-bottom: 1px solid #eee;
  padding-bottom: 3px;
  color: #409eff;
}

:deep(.popup-section table) {
  width: 100%;
  border-collapse: collapse;
}

:deep(.popup-section td) {
  padding: 2px 4px;
  border-bottom: 1px solid #f5f5f5;
}

.leaflet-mouse-coords {
  position: absolute;
  bottom: 5px;
  left: 110px;
  z-index: 999;
  background: rgba(255, 255, 255, 0.85);
  padding: 2px 6px;
  font-size: 11px;
  border-radius: 3px;
  pointer-events: none;
  color: #409eff;
  font-family: 'SF Mono', Monaco, 'Cascadia Code', monospace;
}

/* Leaflet Widgets Panel (Right Side) */
.leaflet-widgets-panel {
  position: absolute;
  top: 100px;
  right: 15px;
  z-index: 1000;
  width: 280px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  max-height: calc(100% - 120px);
  overflow-y: auto;
}

/* Search Panel Styles */
.search-input-box {
  display: flex;
  gap: 8px;
  padding: 10px 12px;
  border-bottom: 1px solid var(--el-border-color);
}

.search-input-box input {
  flex: 1;
  padding: 8px 10px;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  font-size: 13px;
  background: var(--el-bg-color);
  color: var(--el-text-color-primary);
}

.search-input-box input:focus {
  border-color: var(--el-color-primary);
  outline: none;
}

.search-go-btn {
  padding: 8px 16px;
  background: var(--el-color-primary);
  color: var(--el-color-white);
  border: 1px solid var(--el-color-primary);
  border-radius: 4px;
  cursor: pointer;
  font-size: 13px;
}

.search-go-btn:hover {
  background: var(--el-color-primary-light-3);
  border-color: var(--el-color-primary-light-3);
}

.search-results {
  max-height: 200px;
  overflow-y: auto;
}

.search-result-item {
  display: flex;
  align-items: center;
  padding: 10px 12px;
  cursor: pointer;
  border-bottom: 1px solid var(--el-border-color-lighter);
  font-size: 13px;
  transition: background 0.2s;
}

.search-result-item:hover {
  background: var(--el-fill-color-light);
}

.res-icon {
  margin-right: 8px;
  font-size: 14px;
}

.res-label {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.no-results {
  text-align: center;
  padding: 20px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.leaflet-dialog-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.35);
  z-index: 2000;
  display: flex;
  align-items: center;
  justify-content: center;
}

.leaflet-dialog {
  background: var(--el-bg-color) !important;
  padding: 20px;
  border-radius: 8px;
  width: 280px;
  box-shadow: 0 4px 20px rgba(0,0,0,0.25);
  color: var(--el-text-color-primary) !important;
  border: 1px solid var(--el-border-color);
}

.leaflet-dialog.coordinate-dialog {
  width: 380px;
}

.coord-select {
  width: 100%;
  padding: 8px 10px;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  font-size: 13px;
  background: var(--el-bg-color);
  color: var(--el-text-color-primary);
  cursor: pointer;
}

.dms-group {
  margin-bottom: 12px;
}

.dms-group > label {
  display: block;
  font-size: 12px;
  margin-bottom: 6px;
  color: var(--el-text-color-secondary);
  font-weight: 500;
}

.dms-inputs {
  display: flex;
  align-items: center;
  gap: 4px;
}

.dms-inputs input {
  width: 55px;
  padding: 6px 8px;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  font-size: 13px;
  text-align: center;
  background: var(--el-bg-color);
  color: var(--el-text-color-primary);
}

.dms-inputs input:focus {
  border-color: var(--el-color-primary);
  outline: none;
}

.dms-inputs span {
  font-size: 14px;
  color: var(--el-text-color-secondary);
  font-weight: 600;
}

.dir-select {
  width: 65px;
  padding: 6px 4px;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  font-size: 12px;
  background: var(--el-bg-color);
  color: var(--el-text-color-primary);
  cursor: pointer;
}

.coord-preview {
  margin-top: 12px;
  padding: 10px;
  background: var(--el-fill-color-light);
  border-radius: 6px;
  font-size: 12px;
}

.coord-preview label {
  color: var(--el-text-color-secondary);
  margin-right: 8px;
}

.coord-preview span {
  font-family: monospace;
  color: var(--el-color-primary);
  font-weight: 600;
}

.input-hint {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  color: var(--el-text-color-secondary);
  font-style: italic;
}

.leaflet-dialog.print-dialog {
  width: 360px;
  max-height: 80vh;
  overflow-y: auto;
  background: var(--el-bg-color) !important;
}

.leaflet-dialog h3 {
  margin: 0 0 15px 0;
  font-size: 16px;
  color: var(--el-text-color-primary) !important;
  border-bottom: 1px solid var(--el-border-color);
  padding-bottom: 10px;
}

.form-section {
  margin-bottom: 15px;
  padding: 10px;
  background: var(--el-fill-color-light) !important;
  border-radius: 6px;
}

.section-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--el-color-primary) !important;
  margin-bottom: 10px;
}

.checkbox-item label {
  display: flex !important;
  align-items: center;
  cursor: pointer;
  font-size: 13px !important;
  color: var(--el-text-color-primary) !important;
}

.checkbox-item input[type="checkbox"] {
  margin-right: 8px;
  width: 16px;
  height: 16px;
  cursor: pointer;
}

.form-item {
  margin-bottom: 10px;
}

.form-item label {
  display: block;
  font-size: 12px;
  margin-bottom: 4px;
  color: var(--el-text-color-secondary) !important;
  font-weight: 500;
}

.form-item input,
.form-item select {
  width: 100%;
  padding: 8px 10px;
  border: 1px solid var(--el-border-color);
  border-radius: 4px;
  font-size: 13px;
  transition: border-color 0.2s;
  background: var(--el-bg-color);
  color: var(--el-text-color-primary);
}

.form-item input:focus,
.form-item select:focus {
  border-color: var(--el-color-primary);
  outline: none;
}

.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 15px;
  padding-top: 15px;
  border-top: 1px solid var(--el-border-color);
}

.dialog-actions button {
  padding: 8px 20px;
  border: 1px solid var(--el-border-color);
  background: var(--el-bg-color) !important;
  color: var(--el-text-color-regular) !important;
  border-radius: 4px;
  cursor: pointer;
  font-size: 13px;
  transition: all 0.2s;
}

.dialog-actions button:hover {
  background: var(--el-fill-color-light) !important;
  color: var(--el-color-primary) !important;
}

.dialog-actions button.primary {
  background: var(--el-color-primary);
  color: var(--el-color-white);
  border-color: var(--el-color-primary);
}

.dialog-actions button.primary:hover {
  background: var(--el-color-primary-light-3);
  border-color: var(--el-color-primary-light-3);
}

:global(.dark) .leaflet-dialog-overlay {
  background: rgba(0, 0, 0, 0.55);
}

/* Leaflet native controls: align with 40px tool style */
:deep(.leaflet-control-zoom.leaflet-bar) {
  border: 1px solid var(--el-border-color);
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.16);
}

:deep(.leaflet-control-zoom.leaflet-bar a) {
  width: 40px;
  height: 40px;
  line-height: 40px;
  color: var(--el-text-color-primary);
  background: var(--el-bg-color);
  border-bottom: 1px solid var(--el-border-color);
}

:deep(.leaflet-control-zoom.leaflet-bar a:last-child) {
  border-bottom: 0;
}

:deep(.leaflet-control-zoom.leaflet-bar a:hover) {
  background: var(--el-fill-color-light);
}

:deep(.leaflet-control-scale) {
  color: var(--el-text-color-regular);
}

:deep(.leaflet-control-scale-line) {
  background: var(--el-bg-color);
  color: var(--el-text-color-primary);
  border: 1px solid var(--el-border-color);
}

@media print {
  .geoserver-toolbar, 
  .geoserver-search-panel,
  .leaflet-control-container .leaflet-top,
  .leaflet-control-container .leaflet-bottom,
  .leaflet-mouse-coords,
  .leaflet-dialog-overlay {
    display: none !important;
  }
  
  .leaflet-map-container {
    position: static;
    width: 100%;
    height: 100%;
  }
}
</style>
