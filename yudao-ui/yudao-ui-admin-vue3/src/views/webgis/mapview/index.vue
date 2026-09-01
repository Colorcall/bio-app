<template>
  <div class="app-container">
    <div
      id="mapViewDiv"
      class="map-view"
      :class="{ 'engine-leaflet-hidden': currentEngineType === 'geoserver-leaflet' }"
    >
      <!-- Loading indicator that will be removed when map loads -->
      <div id="map-loading-indicator" class="map-loading"> 地图加载中... </div>
    </div>

    <!-- Leaflet engine container -->
    <LeafletMapComponent
      ref="leafletMapRef"
      v-if="currentEngineType === 'geoserver-leaflet'"
      height="600px"
      :center-longitude="leafletCenterLongitude ?? undefined"
      :center-latitude="leafletCenterLatitude ?? undefined"
      :zoom-level="leafletZoomLevel ?? undefined"
      :is-measuring-distance="isMeasuringDistance"
      @map-ready="onLeafletMapReady"
    />

    <!-- Bottom-Left Control Panel (Measure & Print) -->
    <div class="map-controls bottom-left-controls" :class="{ 'leaflet-mode': currentEngineType === 'geoserver-leaflet' }">
      <div class="control-group measure-controls">
        <!-- MeasureWidget: Only for ArcGIS mode -->
        <MeasureWidget
          v-if="currentEngineType !== 'geoserver-leaflet'"
          :map="map"
          :mapView="mapView"
          :mapReady="mapReady"
          :clearMeasurementWidgets="clearMeasurementWidgets"
          :loadModulePromise="loadModulePromise"
          :translateAllWidgets="translateAllWidgets"
          :startUiTranslationTimer="startUiTranslationTimer"
          :elMessage="ElMessage"
          :setActiveWidget="(val) => (activeWidget = val)"
          :set-is-measuring-distance="onSetIsMeasuringDistance"
          :set-is-measuring-area="onSetIsMeasuringArea"
        />

        <!-- Print: Only for ArcGIS for now -->
        <div class="button-container" v-if="currentEngineType !== 'geoserver-leaflet'">
          <el-tooltip content="打印地图" placement="right">
            <el-button
              class="control-button"
              :icon="Printer"
              @click="printMap"
              type="primary"
              circle
              :disabled="!mapReady"
            />
          </el-tooltip>
        </div>

        <div class="button-container">
          <el-tooltip content="快速保存地图配置" placement="right">
            <el-button
              class="control-button"
              @click="handleQuickSaveMapConfig"
              type="primary"
              circle
              :disabled="!mapReady && !leafletMapReady"
            >
              <el-icon><Download /></el-icon>
            </el-button>
          </el-tooltip>
        </div>

        <!-- Drawing: Only for ArcGIS for now -->
        <DrawingWidget
          v-if="currentEngineType !== 'geoserver-leaflet'"
          :map="map"
          :mapView="mapView"
          :mapReady="mapReady"
          :clearMeasurementWidgets="clearMeasurementWidgets"
          :loadModulePromise="loadModulePromise"
          :setActiveWidget="(val) => (activeWidget = val)"
        />

        <!-- Drawing: Leaflet engine -->
        <LeafletDrawWidget
          v-if="currentEngineType === 'geoserver-leaflet'"
          :map="leafletMapRef?.getMap?.()"
          :mapReady="leafletMapReady"
          @feature-created="handleLeafletFeatureCreated"
          @feature-deleted="handleLeafletFeatureDeleted"
          @features-cleared="handleLeafletFeaturesCleared"
        />

        <!-- Spatial Query: Leaflet engine -->
        <LeafletSpatialQueryWidget
          v-if="currentEngineType === 'geoserver-leaflet'"
          :map="leafletMapRef?.getMap?.()"
          :mapReady="leafletMapReady"
          :layers="layers"
          :datasources="datasources"
          @query-complete="handleSpatialQueryComplete"
          @result-selected="handleSpatialQueryResultSelected"
        />

        <!-- Enhanced Measurement: Leaflet engine -->
        <LeafletMeasureWidget
          v-if="currentEngineType === 'geoserver-leaflet'"
          :map="leafletMapRef?.getMap?.()"
          :mapReady="leafletMapReady"
          @measurement-complete="handleMeasurementComplete"
        />

        <!-- Identify: Only for ArcGIS for now -->
        <div class="button-container" v-if="currentEngineType !== 'geoserver-leaflet'">
          <el-tooltip content="点击查询" placement="right">
            <el-button
              class="control-button"
              @click="toggleFeatureIdentify"
              type="primary"
              :class="{ 'tool-active': featureIdentifyActive }"
              circle
              :disabled="!mapReady"
            >
              <el-icon><Pointer /></el-icon>
            </el-button>
          </el-tooltip>
        </div>

        <!-- Legend: Only for ArcGIS for now (Leaflet has its own simple panel) -->
        <LegendWidget
          v-if="currentEngineType !== 'geoserver-leaflet'"
          :map="map"
          :mapView="mapView"
          :mapReady="mapReady"
          :layers="layers"
          :loadModulePromise="loadModulePromise"
          :toggleLayerVisibility="toggleLayerVisibility"
        />

        <ClickIdentifyWidget
          v-if="currentEngineType !== 'geoserver-leaflet'"
          :map="map"
          :mapView="mapView"
          :mapReady="mapReady"
          :loadModulePromise="loadModulePromise"
        />

        <InputCoordinatesWidget
          v-if="currentEngineType !== 'geoserver-leaflet'"
          :map="map"
          :mapView="mapView"
          :mapReady="mapReady"
          :loadModulePromise="loadModulePromise"
        />
      </div>
    </div>

    <PrintDialog
      :visible="printDialogVisible"
      :printOptions="printOptions"
      :exportFormats="exportFormats"
      :paperSizes="paperSizes"
      @update:visible="(val) => (printDialogVisible = val)"
      @update:print-options="(val) => Object.assign(printOptions, val)"
      @print="onPrintDialogPrint"
      @cancel="printDialogVisible = false"
    />

    <!-- Feature Identify Component - Moved out of side panel so it's always active -->
    <FeatureIdentifyWidget :mapView="mapView" :map="map" :mapReady="mapReady" :layers="layers" />
    <!-- Side Panel Toggle -->
    <!-- Side Panel Toggle -->
    <div class="map-controls mid-right">
      <el-tooltip content="地图设置" placement="left">
        <el-button @click="openSidePanel" type="primary" circle>
          <el-icon><MapLocation /></el-icon>
        </el-button>
      </el-tooltip>
    </div>

    <!-- Map Config Quick Access Button has been moved to align with print tool -->

    <!-- Side Drawer for Layers & Basemaps -->
    <el-drawer
      v-model="sidePanelOpen"
      title="地图设置"
      size="360px"
      direction="rtl"
      :with-header="true"
      class="webgis-side-drawer"
    >
      <el-collapse v-model="activeCollapses">
        <!-- Map Configuration Component -->
        <MapConfig
          :map-ready="mapReady"
          :map-view="mapView"
          :map="map"
          @apply="handleApplyMapConfig"
          @save="handleMapConfigSaved"
          @delete="handleMapConfigDeleted"
        />

        <!-- Vector Data Filter Component -->
        <el-collapse-item title="数据筛选" name="dataFilter">
          <VectorDataFilterWidget
            :mapView="mapView"
            :map="map"
            :mapReady="mapReady"
            :layers="layers"
            :engineType="currentEngineType"
            @filter-applied="handleFilterApplied"
            @filter-cleared="handleFilterCleared"
          />
        </el-collapse-item>

        <!-- Phase 5: Export Widget -->
        <el-collapse-item title="数据导出" name="export">
          <!-- Leaflet Export Widget for GeoServer/Leaflet mode -->
          <LeafletExportWidget
            v-if="currentEngineType === 'geoserver-leaflet'"
            :map="leafletMapRef?.getMap?.()"
            :mapReady="leafletMapReady"
            :wmsLayers="leafletMapRef?.wmsLayers || []"
          />
          <!-- ArcGIS Export Widget -->
          <ExportWidget
            v-else
            :mapView="mapView"
            :selectedFeatures="selectedFeatures"
          />
        </el-collapse-item>

        <!-- Phase 5: Geocoding Widget -->
        <el-collapse-item title="地址搜索" name="geocode">
          <GeocodeWidget
            :mapView="mapView"
            @locate="handleGeocodeLocate"
          />
        </el-collapse-item>

        <!-- Phase 6: Layer Style Editor (for GeoServer-Leaflet mode) -->
        <el-collapse-item 
          v-if="currentEngineType === 'geoserver-leaflet'" 
          title="图层样式" 
          name="styleEditor"
        >
          <LayerStyleEditor
            :layers="leafletMapRef?.wmsLayers || []"
            :map="leafletMapRef?.getMap?.()"
            @style-changed="handleStyleChanged"
          />
        </el-collapse-item>

        <!-- Phase 6: Time Slider Widget (for temporal data) -->
        <el-collapse-item 
          v-if="currentEngineType === 'geoserver-leaflet'" 
          title="时序控制" 
          name="timeSlider"
        >
          <TimeSliderWidget
            :layers="leafletMapRef?.wmsLayers || []"
            :map="leafletMapRef?.getMap?.()"
            @time-changed="handleTimeChanged"
          />
        </el-collapse-item>

        <!-- Feature Identify component moved to root level -->

        <el-collapse-item title="图层控制" name="layers">
          <div class="layer-controls">
            <el-button
              type="primary"
              size="small"
              @click="manualLoadLayers"
              style="margin-bottom: 10px; width: 100%"
            >
              刷新图层列表
            </el-button>
            <el-button
              type="success"
              size="small"
              @click="showLayerBrowser = true"
              style="margin-bottom: 10px; width: 100%"
            >
              <Icon icon="ep:search" class="mr-5px" />
              浏览 GeoServer 图层
            </el-button>
          </div>
          <div class="layer-list">
            <div v-if="layers.length > 0">
              <div v-for="layer in layers" :key="layer.id" class="layer-item-enhanced">
                <div class="layer-item-header">
                  <el-checkbox
                    v-model="layer.visible"
                    @update:model-value="(val) => toggleLayerVisibility(layer.id, Boolean(val))"
                    size="large"
                  >
                    {{ layer.name }}
                  </el-checkbox>
                  <el-tag
                    size="small"
                    v-if="layer.datasourceId === activeDatasourceId"
                    type="success"
                    class="layer-tag"
                  >当前数据源</el-tag>
                  <el-button
                    @click="() => showLayerSettings(layer.id)"
                    type="primary"
                    size="small"
                    :icon="Setting"
                    circle
                    class="layer-settings-btn"
                  />
                </div>
                <!-- Legend graphic for GeoServer layers -->
                <div v-if="layer.providerType === 'geoserver' && layer.visible" class="layer-legend">
                  <img
                    :src="getLayerLegendUrl(layer)"
                    :alt="`${layer.name} legend`"
                    class="legend-image"
                    @error="(e) => handleLegendError(e, layer)"
                  />
                </div>
                <!-- Inline opacity control -->
                <div v-if="layer.visible" class="layer-opacity-control">
                  <span class="opacity-label">透明度:</span>
                  <el-slider
                    v-model="layer.opacity"
                    :min="0"
                    :max="1"
                    :step="0.05"
                    :show-tooltip="false"
                    size="small"
                    @change="(val) => updateLayerOpacity(layer.id, val)"
                    class="opacity-slider"
                  />
                  <span class="opacity-value">{{ Math.round((layer.opacity || 1) * 100) }}%</span>
                </div>
              </div>
            </div>
            <div v-else class="no-layers-message"> 暂无图层，请点击"刷新图层列表"按钮加载 </div>
          </div>
        </el-collapse-item>

        <el-collapse-item title="底图选择" name="basemaps">
          <div class="basemap-list">
            <div
              v-for="basemap in basemapOptions"
              :key="basemap.type"
              class="basemap-item"
              :class="{ active: currentBasemap === basemap.type, 'basemap-disabled': !mapReady }"
              :style="!mapReady ? 'pointer-events: none; opacity: 0.5; cursor: not-allowed;' : ''"
              @click="mapReady && switchBasemap(basemap.type)"
            >
              <img :src="basemap.thumbnail" :alt="basemap.label" />
              <div class="basemap-label">{{ basemap.label }}</div>
            </div>
          </div>
        </el-collapse-item>
      </el-collapse>
    </el-drawer>

    <!-- Layer Settings Dialog -->
    <el-dialog v-model="layerSettingsVisible" title="图层设置" width="460px">
      <el-form :model="layerSettingsForm" label-position="top">
        <el-form-item label="图层名称">
          <el-input v-model="layerSettingsForm.name" />
        </el-form-item>
        <el-form-item label="图层类型">
          <el-input v-model="layerSettingsForm.type" disabled />
        </el-form-item>
        <el-form-item label="可见性">
          <el-switch v-model="layerSettingsForm.visible" />
        </el-form-item>
        <el-form-item label="透明度">
          <el-slider v-model="layerSettingsForm.opacity" :min="0" :max="1" :step="0.05" />
        </el-form-item>
        <el-form-item label="最小比例尺">
          <el-input-number v-model="layerSettingsForm.minScale" :min="0" :step="1000" />
        </el-form-item>
        <el-form-item label="最大比例尺">
          <el-input-number v-model="layerSettingsForm.maxScale" :min="0" :step="1000" />
        </el-form-item>

        <!-- Sublayer visibility for MapImageLayer/MapServer -->
        <template v-if="layerSettingsForm.sublayers && layerSettingsForm.sublayers.length">
          <el-divider>子图层可见性</el-divider>
          <div>
            <div
              v-for="sub in layerSettingsForm.sublayers"
              :key="sub.id"
              style="
                display: flex;
                align-items: center;
                justify-content: space-between;
                padding: 4px 0;
              "
            >
              <span>{{ sub.title || sub.name || '图层 ' + sub.id }} ({{ sub.id }})</span>
              <el-switch v-model="sub.visible" />
            </div>
          </div>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="layerSettingsVisible = false">取消</el-button>
        <el-button type="primary" @click="applyLayerSettings">应用</el-button>
      </template>
    </el-dialog>

    <!-- GeoServer Layer Browser Dialog -->
    <GeoServerLayerBrowser
      v-model="showLayerBrowser"
      @select="handleLayerBrowserSelect"
    />
  </div>
</template>

<script setup lang="ts">
console.log('[MapView] Component script loaded')

// --- Type Definitions ---
interface BasemapOption {
  type: string
  label: string
  thumbnail: string
}

interface MapLayer {
  id: number
  name: string
  type: string
  config?: string
  createTime?: Date
  updateTime?: Date
  visible?: boolean
  opacity?: number
  url?: string
  [key: string]: any
}

interface LayerSettings {
  id: number
  name: string
  visible: boolean
  opacity: number
  minScale?: number
  maxScale?: number
  type?: string
  // MapImageLayer sublayers visibility control
  sublayers?: Array<{ id: number; title?: string; name?: string; visible: boolean }>
}

// --- Minimal Test Imports ---
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { loadArcGISApi, loadArcGISCss } from '@/utils/arcgis-loader'
// Removed all @arcgis/core imports to avoid AMD/ESM conflict

import { getLayerList } from '@/api/webgis/layer'
import { getDatasourceList } from '@/api/webgis/datasource'
import * as MapApi from '@/api/webgis/map'
import { Printer, Setting, Pointer, Download, MapLocation } from '@element-plus/icons-vue'
import PrintDialog from './components/PrintDialog.vue'
import MapConfig from './components/MapConfig.vue'
import DatasourceSwitcher from './components/DatasourceSwitcher.vue'
import DrawingWidget from './components/DrawingWidget.vue'
import VectorDataFilterWidget from './components/VectorDataFilterWidget.vue'
import FeatureIdentifyWidget from './components/FeatureIdentifyWidget.vue'
import MeasureWidget from './components/MeasureWidget.vue'
import LegendWidget from './components/LegendWidget.vue'
import ClickIdentifyWidget from './components/ClickIdentifyWidget.vue'
import InputCoordinatesWidget from './components/InputCoordinatesWidget.vue'
import ExportWidget from './components/ExportWidget.vue'
import GeocodeWidget from './components/GeocodeWidget.vue'
import { usePrint } from './composables/usePrint'
import LeafletMapComponent from '@/components/WebGIS/LeafletMapComponent.vue'
import GeoServerLayerBrowser from '@/components/WebGIS/GeoServerLayerBrowser.vue'
import LeafletDrawWidget from './components/LeafletDrawWidget.vue'
import LeafletSpatialQueryWidget from './components/LeafletSpatialQueryWidget.vue'
import LeafletMeasureWidget from './components/LeafletMeasureWidget.vue'
import LeafletExportWidget from './components/LeafletExportWidget.vue'
import LayerStyleEditor from './components/LayerStyleEditor.vue'
import TimeSliderWidget from './components/TimeSliderWidget.vue'

declare global {
  interface Window {
    // ArcGIS related globals
    dojoConfig?: any
    [key: string]: any // Allow for dynamic properties (for callbacks)
  }
}

// Define component props with defaults
const props = withDefaults(
  defineProps<{
    initialZoom?: number
    initialCenter?: [number, number]
    initialExtent?: [number, number, number, number]
    initialBasemap?: string // Make it optional
    someBoolProp?: boolean
  }>(),
  {
    initialZoom: 5,
    initialCenter: () => [116.3975, 39.9085],
    initialBasemap: 'osm'
  }
)

const namespace = 'webgis'

// Track current layer settings dialog state
const layerSettingsVisible = ref<boolean>(false) // Always boolean

// Core reactive state used across template and logic
const mapReady = ref<boolean>(false)
const mapInitialized = ref<boolean>(false)
const featureIdentifyActive = ref<boolean>(false)
const isDrawing = ref<boolean>(false)
const isMeasuringDistance = ref<boolean>(false)
const isMeasuringArea = ref<boolean>(false)

// Current map engine: arcgis (default) or geoserver-leaflet
const currentEngineType = ref<'arcgis' | 'geoserver-leaflet'>('arcgis')

// Leaflet engine center/zoom from map setting
const leafletCenterLongitude = ref<number | null>(null)
const leafletCenterLatitude = ref<number | null>(null)
const leafletZoomLevel = ref<number | null>(null)
const leafletMapReady = ref<boolean>(false)
const leafletMapRef = ref<any>(null)
const showLayerBrowser = ref<boolean>(false)
const selectedFeatures = ref<any[]>([])

// Cache pending Leaflet view config if user applies config before Leaflet map is ready
const pendingLeafletViewConfig = ref<any | null>(null)

const applyLeafletViewFromConfig = (config: any) => {
  try {
    if (!config) return
    const lat = config.centerLatitude
    const lon = config.centerLongitude
    const zoom = config.zoomLevel

    // 1) extent/bbox first (more reliable for locating)
    const extent =
      config.extent ||
      config.bbox ||
      (config.minX != null && config.minY != null && config.maxX != null && config.maxY != null
        ? {
            minX: config.minX,
            minY: config.minY,
            maxX: config.maxX,
            maxY: config.maxY
          }
        : null)

    const leafletMap = leafletMapRef.value?.getMap?.() || (window as any).__webgisLeafletMap
    if (leafletMap && extent) {
      const minX = Number(extent.minX ?? extent[0])
      const minY = Number(extent.minY ?? extent[1])
      const maxX = Number(extent.maxX ?? extent[2])
      const maxY = Number(extent.maxY ?? extent[3])
      if ([minX, minY, maxX, maxY].every((v) => Number.isFinite(v))) {
        try {
          // L is not imported here; Leaflet map provides fitBounds API
          leafletMap.fitBounds(
            [
              [minY, minX],
              [maxY, maxX]
            ],
            { padding: [20, 20] }
          )
          return
        } catch (e) {
          console.warn('[webgis] Leaflet fitBounds failed, fallback to center+zoom', e)
        }
      }
    }

    // 2) center+zoom fallback
    if (lat != null && lon != null) {
      const nLat = Number(lat)
      const nLon = Number(lon)
      const nZoom = zoom != null ? Number(zoom) : undefined
      if (Number.isFinite(nLat) && Number.isFinite(nLon)) {
        if (typeof window !== 'undefined' && (window as any).__webgisLeafletSetView) {
          ;(window as any).__webgisLeafletSetView(nLat, nLon, Number.isFinite(nZoom as any) ? nZoom : undefined)
        } else if (leafletMap) {
          leafletMap.setView([nLat, nLon], Number.isFinite(nZoom as any) ? nZoom : leafletMap.getZoom())
        }
      }
    }
  } catch (e) {
    console.warn('[webgis] applyLeafletViewFromConfig failed', e)
  }
}

const onLeafletMapReady = async () => {
  leafletMapReady.value = true
  console.log('[MapView] Leaflet map ready')

  // If user applied a config before Leaflet was ready, force apply view now
  if (pendingLeafletViewConfig.value) {
    applyLeafletViewFromConfig(pendingLeafletViewConfig.value)
    pendingLeafletViewConfig.value = null
  } else if (leafletCenterLatitude.value != null && leafletCenterLongitude.value != null) {
    // Also enforce one setView once ready (in case the props watcher didn't run)
    applyLeafletViewFromConfig({
      centerLatitude: leafletCenterLatitude.value,
      centerLongitude: leafletCenterLongitude.value,
      zoomLevel: leafletZoomLevel.value
    })
  }
  
  // Load datasources and layers for Leaflet engine
  try {
    await loadDatasources()
    console.log('[MapView] Datasources loaded for Leaflet')
    
    // Load layers from layer management and add them to Leaflet map
    await loadLayersForLeaflet()
    console.log('[MapView] Layers loaded for Leaflet')
  } catch (error) {
    console.error('[MapView] Error loading data for Leaflet:', error)
  }
}

// Load layers from layer management and add to Leaflet map
const loadLayersForLeaflet = async () => {
  try {
    const tenantId = localStorage.getItem('tenantId') || '1'
    console.log(`[${namespace}] Loading layers for Leaflet, tenant: ${tenantId}`)
    
    const res = await getLayerList({})
    console.log(`[${namespace}] Layer API response:`, res)
    
    // Handle different response structures
    let layerData: any[] = []
    const raw = res as any
    if (raw) {
      if (raw.data) {
        if (Array.isArray(raw.data)) {
          layerData = raw.data
        } else if (raw.data.list && Array.isArray(raw.data.list)) {
          layerData = raw.data.list
        }
      } else if (raw.list && Array.isArray(raw.list)) {
        layerData = raw.list
      } else if (Array.isArray(raw)) {
        layerData = raw
      }
    }
    
    console.log(`[${namespace}] Found ${layerData.length} layers`)
    
    // Add each layer to Leaflet map
    for (const layer of layerData) {
      if (!layer.datasourceId) continue
      
      // Properly check visibility - handle boolean, number (0/1), and string values
      const isVisible = layer.visible === true || layer.visible === 1 || layer.visible === '1' || layer.visible === 'true'
      console.log(`[${namespace}] Layer ${layer.name} visibility from DB: ${layer.visible} (type: ${typeof layer.visible}), resolved to: ${isVisible}`)
      
      // Check if layer already exists to prevent duplicates
      const existingLayer = layers.value.find(l => Number(l.id) === Number(layer.id))
      if (existingLayer) {
        console.log(`[${namespace}] Layer ${layer.name} (ID: ${layer.id}) already exists in layers array, skipping`)
        continue
      }
      
      const layerConfig = {
        id: layer.id,
        name: layer.name || layer.layerName || 'Unnamed Layer',
        workspace: layer.workspace || '',
        layerName: layer.layerName || layer.name || '',
        datasourceId: layer.datasourceId,
        visible: isVisible,
        opacity: layer.opacity ?? 1
      }
      
      // Update layers ref
      layers.value.push({
        ...layer,
        visible: layerConfig.visible,
        opacity: layerConfig.opacity,
        providerType: 'geoserver'
      })
      
      // Add to Leaflet map
      if (leafletMapRef.value?.addWmsLayer) {
        const success = leafletMapRef.value.addWmsLayer(layerConfig)
        if (success) {
          console.log(`[${namespace}] Layer ${layerConfig.name} added to Leaflet`)
        } else {
          console.warn(`[${namespace}] Failed to add layer ${layerConfig.name}`)
        }
      }
    }
  } catch (error) {
    console.error(`[${namespace}] Error loading layers for Leaflet:`, error)
  }
}

// Leaflet Draw event handlers
const handleLeafletFeatureCreated = (feature: any) => {
  console.log(`[${namespace}] Leaflet feature created:`, feature)
}

const handleLeafletFeatureDeleted = (featureId: string) => {
  console.log(`[${namespace}] Leaflet feature deleted:`, featureId)
}

const handleLeafletFeaturesCleared = () => {
  console.log(`[${namespace}] All Leaflet features cleared`)
}

// Spatial Query event handlers
const handleSpatialQueryComplete = (results: any[]) => {
  console.log(`[${namespace}] Spatial query complete, ${results.length} results`)
}

const handleSpatialQueryResultSelected = (result: any) => {
  console.log(`[${namespace}] Spatial query result selected:`, result)
}

// Measurement event handler
const handleMeasurementComplete = (result: { type: string; value: number; unit: string }) => {
  console.log(`[${namespace}] Measurement complete:`, result)
}

// Exposed setters for MeasureWidget (kebab-case props in template)
const onSetIsMeasuringDistance = (v: boolean) => {
  isMeasuringDistance.value = !!v
}

// Simple debounce utility for stabilizing frequent layer collection events
const debounce = (fn: (...args: any[]) => void, wait = 50) => {
  let t: number | undefined
  return (...args: any[]) => {
    if (t) window.clearTimeout(t)
    t = window.setTimeout(() => fn(...args), wait)
  }
}
const onSetIsMeasuringArea = (v: boolean) => {
  isMeasuringArea.value = !!v
}

// Layer settings form state (dialog model)
const layerSettingsForm = ref<LayerSettings>({
  id: 0,
  name: '',
  visible: true,
  opacity: 1,
  minScale: undefined,
  maxScale: undefined,
  type: '',
  sublayers: []
})

// Loader flags referenced later
const cssLoaded = ref<boolean>(false)
const apiLoaded = ref<boolean>(false)

// Function to zoom to a specific location or extent
const zoomTo = (params: {
  center?: [number, number]
  zoom?: number
  extent?: [number, number, number, number]
}) => {
  if (!mapView) {
    console.warn(`[${namespace}] Cannot zoom: Map view not initialized`)
    return
  }

  try {
    if (params.extent) {
      // Zoom to extent
      mapView.extent = {
        xmin: params.extent[0],
        ymin: params.extent[1],
        xmax: params.extent[2],
        ymax: params.extent[3],
        spatialReference: mapView.spatialReference
      }
    } else {
      // Zoom to center and zoom level
      if (params.center) {
        mapView.center = params.center
      }
      if (params.zoom) {
        mapView.zoom = params.zoom
      }
    }
    console.log(`[${namespace}] Zoomed to:`, params)
  } catch (error: any) {
    console.error(`[${namespace}] Error during zoom:`, error)
    ElMessage.error('地图缩放失败')
  }
}

// -------------------
// Add ArcGIS Search Widget to mapView (top-right)
// -------------------
function addSearchWidgetToMapView() {
  if (!mapReady.value || !mapView || !window.esriModules || !window.esriModules.Search) {
    console.warn('[webgis] Search widget or mapView not ready', {
      mapReady: mapReady.value,
      mapView: !!mapView,
      Search: !!window.esriModules?.Search
    })
    return
  }

  try {
    console.log('[webgis] Using forced widget reconfiguration approach...')

    // Cleanup existing widgets to ensure a clean slate
    const cleanupWidgets = () => {
      // Remove any existing search widgets from all positions
      ;['top-right', 'top-left', 'bottom-left', 'bottom-right'].forEach((position) => {
        try {
          const components = mapView.ui.find(position)
          if (!components) return

          // Go through each component in this position
          const items = components.components || []
          for (let i = items.length - 1; i >= 0; i--) {
            const widget = items[i]
            // Check if it's a search widget and remove it
            if (widget && (widget.type === 'search' || widget.constructor.name === 'Search')) {
              console.log(`[webgis] Removing search widget from ${position}`)
              mapView.ui.remove(widget)
              if (widget.destroy) widget.destroy()
            }
          }
        } catch (e) {
          console.warn(`[webgis] Error cleaning up widgets in ${position}`, e)
        }
      })

      // Also remove any existing custom containers
      const customContainer = document.getElementById('forced-search-container')
      if (customContainer) customContainer.remove()
    }

    // Run cleanup first
    cleanupWidgets()

    // Create wrapper container to ensure proper relative positioning at top-right
    const wrapper = document.createElement('div')
    wrapper.id = 'forced-search-container'
    wrapper.style.position = 'absolute'
    wrapper.style.right = '10px' // Changed from left to right
    wrapper.style.top = '10px'
    wrapper.style.zIndex = '9999'
    wrapper.style.width = '240px'
    wrapper.style.height = '32px' // Fixed height to only show input
    wrapper.style.overflow = 'hidden' // Hide suggestion panel
    wrapper.style.backgroundColor = 'white'
    wrapper.style.boxShadow = '0 1px 2px rgba(0, 0, 0, 0.3)'
    wrapper.style.borderRadius = '4px'

    // Add wrapper to map container
    const mapContainer = document.getElementById('mapViewDiv')
    if (!mapContainer) {
      console.error('[webgis] Map container not found!')
      return
    }
    mapContainer.appendChild(wrapper)

    // First, detach the add method of UI so we can prevent unwanted additions
    const originalAdd = mapView.ui.add
    mapView.ui.add = function (widget, position) {
      // If it's a search widget being added to top-right, ignore this call
      if (widget && (widget.type === 'search' || widget.constructor.name === 'Search')) {
        if (position === 'top-right' || (position && position.position === 'top-right')) {
          console.log(
            '[webgis] Intercepted attempt to add Search widget to top-right, redirecting to custom container'
          )
          return
        }
      }
      // Otherwise, call the original add method
      return originalAdd.apply(this, arguments)
    }

    // Create a new search widget in our custom container with performance optimizations
    const Search = window.esriModules.Search

    // Configure search to use BOTH ArcGIS Online geocoding AND local layers
    const searchSources: any[] = []
    if (map && map.layers && map.layers.length > 0) {
      // Add searchable vector layers from the map as additional sources
      map.layers.forEach((layer: any) => {
        if (layer.type === 'feature' || layer.type === 'geojson') {
          // Only add layers that have fields to search
          if (layer.fields && layer.fields.length > 0) {
            const searchFields = layer.fields
              .filter((f: any) => f.type === 'string')
              .slice(0, 3) // Limit to first 3 string fields
              .map((f: any) => f.name)

            if (searchFields.length > 0) {
              searchSources.push({
                layer: layer,
                searchFields: searchFields,
                displayField: searchFields[0],
                exactMatch: false,
                outFields: ['*'],
                name: layer.title || layer.name || '图层',
                placeholder: `在 ${layer.title || layer.name || '图层'} 中搜索`,
                maxResults: 6,
                maxSuggestions: 6,
                minSuggestCharacters: 2
              })
              console.log(
                `[webgis] Added local search source: ${layer.title || layer.name}, fields: ${searchFields.join(', ')}`
              )
            }
          }
        }
      })
    }

    // Configure with ArcGIS Online geocoding + local layers
    const searchConfig: any = {
      view: mapView,
      container: wrapper,
      popupEnabled: true,
      includeDefaultSources: true, // Enable ArcGIS Online World Geocoding Service
      // Performance optimizations with timeout handling
      maxResults: 6,
      maxSuggestions: 6,
      minSuggestCharacters: 3, // Require more characters to reduce unnecessary requests
      suggestionsEnabled: true,
      searchAllEnabled: false,
      autoSelect: true,
      resultGraphicEnabled: true,
      placeholder: '搜索地址或地点',
      // Customize messages
      messageConfig: {
        textEnabled: false,
        noResultsMessage: '没有找到结果'
      },
      // Additional customization
      visibleElements: {
        sourceMenu: searchSources.length > 0, // Show menu if we have local sources too
        clearButton: true
      }
    }

    // Add local sources if available
    if (searchSources.length > 0) {
      searchConfig.sources = searchSources
      console.log(
        `[webgis] Search widget configured with ArcGIS Online geocoding + ${searchSources.length} local sources`
      )
    } else {
      console.log(`[webgis] Search widget configured with ArcGIS Online geocoding only`)
    }

    const searchWidget = new Search(searchConfig)

    // Add error handling for timeout issues
    searchWidget.on('search-complete', (event: any) => {
      if (event.errors && event.errors.length > 0) {
        event.errors.forEach((error: any) => {
          if (error.name === 'request:server' && error.message.includes('Timeout')) {
            console.warn(
              '[webgis] Search timeout - service may be slow. Results from available sources:',
              event.results
            )
            // Don't show error to user if we got some results
            if (!event.results || event.results.length === 0) {
              ElMessage.warning('搜索服务响应较慢，请稍后重试或使用本地图层搜索')
            }
          }
        })
      }
    })

    // Store reference for future operations
    mapView.__searchWidget = searchWidget
    mapView.__searchWidgetAdded = true

    // Use MutationObserver to monitor and handle search widget behavior
    const observer = new MutationObserver(() => {
      // 1. Handle any search widgets that appear in top-right (reposition them)
      const topRightContainer = document.querySelector('.esri-ui-top-right')
      if (topRightContainer) {
        const topRightSearch = topRightContainer.querySelector('.esri-search')
        if (topRightSearch) {
          console.log('[webgis] Detected Search widget in top-right, removing it')
          topRightSearch.remove()
        }
      }

      // 2. Handle any "no items to display" messages that appear
      const noItemsMessages = document.querySelectorAll('.esri-menu__list-item')
      noItemsMessages.forEach((element) => {
        if (element.textContent?.includes('There are currently no items to display')) {
          console.log('[webgis] Removing "no items" message')
          ;(element as HTMLElement).style.display = 'none'
          // Also try to hide parent container if this is the only child
          const parent = element.parentElement
          if (parent && parent.children.length === 1) {
            ;(parent as HTMLElement).style.display = 'none'
          }
        }
      })

      // 3. Also try to hide any popovers or containers that might contain the message
      const emptyMenus = document.querySelectorAll('.esri-search__suggestions-menu')
      emptyMenus.forEach((menu) => {
        const items = menu.querySelectorAll('.esri-menu__list-item')
        if (
          items.length === 1 &&
          items[0].textContent?.includes('There are currently no items to display')
        ) {
          ;(menu as HTMLElement).style.display = 'none'
        }
      })
    })

    // Observe the entire map container for changes with all needed options
    observer.observe(mapContainer, {
      childList: true,
      subtree: true,
      characterData: true,
      attributes: true
    })

    // Store the observer for potential cleanup
    mapView.__searchObserver = observer

    // Also add event handler to the search widget to handle the message
    searchWidget.on('search-complete', () => {
      // Use a more aggressive approach with multiple timeouts
      for (let delay of [0, 50, 100, 200, 500]) {
        setTimeout(() => {
          // After search completes, find and remove any "no items" messages
          const noItemsMessages = document.querySelectorAll(
            '.esri-menu__list-item, .esri-menu__list, .esri-search__suggestions-menu, .esri-search__no-results'
          )
          noItemsMessages.forEach((element) => {
            // Check for the message text or empty results
            if (
              element.textContent?.includes('There are currently no items to display') ||
              (element.classList.contains('esri-menu__list') && element.children.length === 1) ||
              element.classList.contains('esri-search__no-results')
            ) {
              ;(element as HTMLElement).style.display = 'none'
              // Also try to hide parent containers
              let parent = element.parentElement
              for (let i = 0; i < 3 && parent; i++) {
                // Check up to 3 levels up
                if (parent.children.length === 1) {
                  ;(parent as HTMLElement).style.visibility = 'hidden'
                }
                parent = parent.parentElement
              }
            }
          })

          // Also directly hide any popup or menu that might contain the message
          const menus = document.querySelectorAll('.esri-search__suggestions-menu')
          menus.forEach((menu) => ((menu as HTMLElement).style.display = 'none'))
        }, delay)
      }
    })

    // Add a direct interceptor to the search input
    setTimeout(() => {
      const searchInput = document.querySelector('.esri-search__input')
      if (searchInput) {
        searchInput.addEventListener('keyup', () => {
          // After any key press, intercept and hide any message that might appear
          setTimeout(() => {
            document.querySelectorAll('.esri-menu__list-item').forEach((item) => {
              if (item.textContent?.includes('There are currently no items to display')) {
                ;(item as HTMLElement).style.display = 'none'
                // Also hide parent containers
                if (item.parentElement) {
                  ;(item.parentElement as HTMLElement).style.display = 'none'
                }
              }
            })
          }, 50)
        })
      }
    }, 1000)

    console.log('[webgis] Search widget forcibly positioned in top-left corner')
  } catch (error) {
    console.error('[webgis] Error in widget positioning:', error)
  }
}

// [REMOVED] Duplicate toggleLayerVisibility. See robust version below.

// Function to show layer settings dialog
const showLayerSettings = async (layerId: number) => {
  try {
    // Find the layer
    const layer = layers.value.find((l) => l.id === layerId)
    if (!layer) {
      console.warn(`[${namespace}] Layer with ID ${layerId} not found`)
      ElMessage.warning(`未找到ID为 ${layerId} 的图层`)
      return
    }

    // Prepare settings form with current values
    Object.assign(layerSettingsForm.value, {
      id: layer.id,
      name: layer.name || '未命名图层',
      type: layer.type || 'FeatureLayer',
      visible: !!layer.visible,
      opacity: layer.opacity || 1.0,
      minScale: layer.minScale,
      maxScale: layer.maxScale,
      sublayers: [] as any[]
    })

    // Populate sublayers if MapServer/MapImageLayer
    try {
      const instKey = String(layer.id)
      const inst = layerInstanceMap.get(instKey)
      if (inst && inst.sublayers && inst.sublayers.items) {
        const items = inst.sublayers.items as any[]
        layerSettingsForm.value.sublayers = items.map((s: any) => ({
          id: Number(s.id),
          title: s.title || s.name,
          name: s.name,
          visible: !!s.visible
        }))
      } else if (layer.url && /\/MapServer(\/?(\?.*)?)$/i.test(layer.url)) {
        // Fallback to REST metadata
        try {
          const metaUrl = layer.url.replace(/\/?(\?.*)?$/, '') + '?f=pjson'
          const resp = await fetch(metaUrl, { mode: 'cors' as RequestMode }).catch(() => null)
          if (resp && resp.ok) {
            const data = await resp.json()
            if (data && Array.isArray(data.layers)) {
              layerSettingsForm.value.sublayers = data.layers.map((s: any) => ({
                id: Number(s.id),
                title: s.name,
                name: s.name,
                visible: !!s.defaultVisibility
              }))
            }
          }
        } catch (e) {
          console.warn(`[${namespace}] Failed to fetch MapServer metadata for sublayers`, e)
        }
      }
    } catch (e) {
      console.warn(`[${namespace}] Could not populate sublayers:`, e)
    }

    // Show settings dialog
    layerSettingsVisible.value = true
    console.log(`[${namespace}] Showing settings for layer ${layerId}`, layerSettingsForm.value)
  } catch (error) {
    console.error(`[${namespace}] Error showing layer settings:`, error)
    ElMessage.error('打开图层设置失败')
  }
}

// Function to apply layer settings
const applyLayerSettings = () => {
  try {
    // Use layerSettingsForm directly
    if (!layerSettingsForm.value || !layerSettingsForm.value.id) {
      console.warn(`[${namespace}] Cannot apply settings: Invalid layer settings form`)
      return
    }

    const layerId = layerSettingsForm.value.id
    const layerIndex = layers.value.findIndex((l) => l.id === layerId)

    if (layerIndex === -1) {
      console.warn(`[${namespace}] Cannot apply settings: Layer with ID ${layerId} not found`)
      return
    }

    console.log(`[${namespace}] Applying settings to layer ${layerId}:`, layerSettingsForm.value)

    // Apply settings to the layer in the array
    const layer = layers.value[layerIndex]
    layer.opacity = layerSettingsForm.value.opacity
    layer.visible = layerSettingsForm.value.visible
    layer.name = layerSettingsForm.value.name
    layer.type = layerSettingsForm.value.type || layer.type
    layer.minScale = layerSettingsForm.value.minScale
    layer.maxScale = layerSettingsForm.value.maxScale

    // Update the layer in the map if it exists
    const key = String(layerId)
    if (map && layerInstanceMap.has(key)) {
      const layerInstance = layerInstanceMap.get(key)
      if (layerInstance) {
        console.log(`[${namespace}] Updating layer instance with new settings:`, layer)

        // Update layer properties in the map
        layerInstance.visible = layer.visible
        if ('opacity' in layerInstance) {
          layerInstance.opacity = layer.opacity
        }
        if ('title' in layerInstance) {
          layerInstance.title = layer.name
        }
        // Apply sublayer visibility if applicable
        if (
          Array.isArray(layerSettingsForm.value.sublayers) &&
          layerInstance &&
          layerInstance.sublayers
        ) {
          try {
            const subMap = new Map<number, boolean>()
            layerSettingsForm.value.sublayers.forEach((s) => subMap.set(Number(s.id), !!s.visible))
            if (layerInstance.sublayers && layerInstance.sublayers.forEach) {
              layerInstance.sublayers.forEach((s: any) => {
                const newVis = subMap.get(Number(s.id))
                if (typeof newVis === 'boolean') s.visible = newVis
              })
            }
          } catch (e) {
            console.warn(`[${namespace}] Failed to apply sublayer visibility:`, e)
          }
        }

        // If visibility changed, toggle the layer visibility
        toggleLayerVisibility(layerId, layer.visible)
      }
    }

    // Close the dialog
    layerSettingsVisible.value = false
    ElMessage.success(`图层 ${layer.name} 设置已更新`)
  } catch (error) {
    console.error(`[${namespace}] Error applying layer settings:`, error)
    ElMessage.error('应用图层设置失败')
  }
}

// Function to switch basemap
// [REMOVED] Duplicate switchBasemap. See robust version below.

// Function to add a demo layer to the map for testing
const addDemoLayer = () => {
  console.log(`[${namespace}] Adding demo layer to map...`)

  // Create multiple demo layers to demonstrate different types
  const demoLayers: MapLayer[] = [
    {
      id: 9001,
      name: '城市图层 (Demo)',
      type: 'FeatureLayer',
      url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/World_Cities/FeatureServer/0',
      visible: true,
      opacity: 0.8,
      order: 3
    },
    {
      id: 9002,
      name: '道路图层 (Demo)',
      type: 'FeatureLayer',
      url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_Freeway_System/FeatureServer/0',
      visible: true,
      opacity: 0.7,
      order: 2
    },
    {
      id: 9003,
      name: '区域图层 (Demo)',
      type: 'FeatureLayer',
      url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_States_Generalized/FeatureServer/0',
      visible: true,
      opacity: 0.6,
      order: 1
    }
  ]

  // Add all demo layers to the layers array
  layers.value = demoLayers

  // Add each demo layer to the map if available
  if (map && mapView) {
    // Reverse add so the smallest order ends on top, then enforce
    ;[...demoLayers].reverse().forEach((layer) => addLayerToMap(layer))
    enforceLayerOrder()
  }
}

// Function to add a layer to the map
const addLayerToMap = async (layer: MapLayer) => {
  if (!map || !mapView) {
    console.warn(`[${namespace}] Cannot add layer: Map not initialized`)
    return
  }

  // In GeoServer + Leaflet engine mode, all GeoServer WMS layers are handled
  // exclusively by LeafletMapComponent, so we should not attempt to add them
  // to the ArcGIS Map or enforce URL requirements here.
  if (currentEngineType.value === 'geoserver-leaflet') {
    console.log(
      `[${namespace}] Skipping addLayerToMap for layer "${layer.name}" because current engine is geoserver-leaflet`
    )
    return
  }

  try {
    console.log(`[${namespace}] Adding layer to map:`, layer)
    console.log(`[${namespace}] Layer properties:`, {
      id: layer.id,
      name: layer.name,
      type: layer.type,
      providerType: (layer as any).providerType,
      url: layer.url,
      workspace: (layer as any).workspace,
      layerName: (layer as any).layerName
    })

    // Skip GeoServer layers - they are only supported in Leaflet engine
    // Check both providerType field and absence of URL with presence of workspace
    const isGeoServerLayer =
      (layer as any).providerType === 'geoserver' ||
      (!layer.url && (layer as any).workspace && (layer as any).layerName)

    if (isGeoServerLayer) {
      console.log(
        `[${namespace}] ⏭️ Skipping GeoServer layer "${layer.name}" - only supported in Leaflet engine`
      )
      return
    }

    // Check if layer already exists, if so, update visibility and return
    const key = String(layer.id)
    if (layerInstanceMap.has(key)) {
      const existingLayer = layerInstanceMap.get(key)
      if (existingLayer) {
        console.log(`[${namespace}] Layer already exists, updating visibility to ${layer.visible}`)
        existingLayer.visible = layer.visible
        return
      }
    }

    // If we don't have a URL for non-graphics layers, show warning and return
    if (
      !layer.url &&
      layer.type.toLowerCase() !== 'graphics' &&
      layer.type.toLowerCase() !== 'graphicslayer'
    ) {
      console.warn(`[${namespace}] Layer URL is required for non-graphics layers: ${layer.name}`)
      ElMessage.warning(`图层 ${layer.name} 缺少URL，无法添加`)
      return
    }

    // Make sure required ESRI modules are loaded
    const modules = await loadModulePromise([
      'esri/layers/FeatureLayer',
      'esri/layers/GraphicsLayer',
      'esri/layers/MapImageLayer',
      'esri/layers/VectorTileLayer',
      'esri/layers/WMSLayer',
      'esri/layers/WMTSLayer',
      'esri/layers/WebTileLayer',
      'esri/layers/ImageryLayer',
      'esri/layers/TileLayer',
      'esri/layers/GeoJSONLayer',
      'esri/layers/CSVLayer',
      'esri/layers/KMLLayer'
    ])

    // Extract modules for easier use
    const [
      FeatureLayer,
      GraphicsLayer,
      MapImageLayer,
      VectorTileLayer,
      WMSLayer,
      WMTSLayer,
      WebTileLayer,
      ImageryLayer,
      TileLayer,
      GeoJSONLayer,
      CSVLayer,
      KMLLayer
    ] = modules

    // Create the layer based on its type
    let layerInstance

    // Normalize layer type for consistent handling
    const layerType = (layer.type || 'feature').toLowerCase()

    console.log(`[${namespace}] Creating layer of type: ${layerType} with url: ${layer.url}`)

    // GeoServer proxy mode: 'backend' uses Java backend proxy, 'direct' connects directly, 'auto' decides based on URL
    const geoserverProxyMode = import.meta.env.VITE_GEOSERVER_PROXY_MODE || 'direct'
    
    // Helper to check if URL is a local/internal network address
    const isLocalNetworkUrl = (url: string): boolean => {
      try {
        const urlObj = new URL(url, window.location?.origin || 'http://localhost')
        const hostname = urlObj.hostname
        // Check for localhost, private IP ranges, or internal hostnames
        return hostname === 'localhost' ||
               hostname === '127.0.0.1' ||
               hostname.startsWith('10.') ||
               hostname.startsWith('192.168.') ||
               hostname.startsWith('172.16.') ||
               hostname.startsWith('172.17.') ||
               hostname.startsWith('172.18.') ||
               hostname.startsWith('172.19.') ||
               hostname.startsWith('172.2') ||
               hostname.startsWith('172.30.') ||
               hostname.startsWith('172.31.') ||
               !hostname.includes('.') // No dot means internal hostname
      } catch {
        return false
      }
    }
    
    // Normalize GeoServer URLs based on proxy mode configuration
    // - 'backend' mode: always route through /admin-api/webgis/geoserver/wms (recommended for cloud)
    // - 'direct' mode: use Vite proxy in dev, direct connection in prod
    // - 'auto' mode: use backend proxy for local network URLs, direct for public URLs
    const normalizeUrlForProxy = (u: string | undefined, serviceType: 'wms' | 'wfs' = 'wms') => {
      if (!u) return u as any
      
      // Check if this is a GeoServer URL
      const isGeoServerUrl = (url: string): boolean => {
        try {
          const urlObj = new URL(url, window.location?.origin || 'http://localhost')
          return urlObj.pathname.includes('/geoserver') || 
                 urlObj.pathname.includes('/wms') || 
                 urlObj.pathname.includes('/wfs')
        } catch {
          return url.includes('/geoserver') || url.includes('/wms') || url.includes('/wfs')
        }
      }
      
      if (!isGeoServerUrl(u)) {
        return u // Not a GeoServer URL, return as-is
      }
      
      // Determine effective proxy mode
      let effectiveMode = geoserverProxyMode
      if (geoserverProxyMode === 'auto') {
        // Auto mode: use backend for local network, direct for public URLs
        effectiveMode = isLocalNetworkUrl(u) ? 'backend' : 'direct'
        console.log(`[${namespace}] Auto proxy mode: ${u} -> ${effectiveMode}`)
      }
      
      // Backend proxy mode: route all GeoServer requests through Java backend
      if (effectiveMode === 'backend') {
        // Use backend proxy endpoint
        const proxyBase = `/admin-api/webgis/geoserver/${serviceType}`
        console.log(`[${namespace}] Using backend proxy for GeoServer: ${proxyBase}`)
        return proxyBase
      }
      
      // Direct mode: use Vite proxy in development, or return URL as-is for production
      if (import.meta.env.DEV) {
        try {
          const base = window.location?.origin || 'http://localhost'
          const urlObj = new URL(String(u), base)
          // If pointing to GeoServer host, rewrite to Vite proxy path
          if (
            (urlObj.hostname === '39.106.149.110' && urlObj.port === '8080') ||
            urlObj.pathname.startsWith('/geoserver')
          ) {
            // Return pathname (which already includes /geoserver prefix) to hit Vite proxy
            return `${urlObj.pathname}${urlObj.search || ''}`
          }
        } catch (e) {
          console.warn(`[${namespace}] Failed to normalize URL for proxy`, e)
        }
      }
      return u
    }
    
    // Backward compatibility alias
    const normalizeUrlForDevProxy = (u: string | undefined) => normalizeUrlForProxy(u, 'wms')

    // Create layer options with appropriate properties
    const layerOptions = {
      url: normalizeUrlForDevProxy(layer.url),
      visible: layer.visible,
      opacity: layer.opacity || 1.0,
      title: layer.name || 'Unnamed Layer',
      databaseId: layer.id, // Add database ID to layer options
      // Add any additional properties from layer.config if it exists
      ...(layer.config && typeof layer.config === 'string' ? JSON.parse(layer.config) : {})
    }

    // Create appropriate layer based on type
    try {
      switch (layerType) {
        case 'feature':
        case 'featurelayer':
          layerInstance = new FeatureLayer(layerOptions)
          break
        case 'graphics':
        case 'graphicslayer':
          // Graphics layers don't need a URL
          layerInstance = new GraphicsLayer({
            visible: layer.visible,
            opacity: layer.opacity || 1.0,
            title: layer.name
          })
          break
        case 'mapimage':
        case 'mapimagelayer':
          layerInstance = new MapImageLayer(layerOptions)
          break
        case 'vectortile':
        case 'vector-tile':
        case 'vectortilelayer':
          layerInstance = new VectorTileLayer(layerOptions)
          break
        case 'wms':
        case 'wmslayer':
          // Ensure WMS sublayers are specified; otherwise nothing renders
          try {
            // Start with provided options
            const wmsOptions: any = { ...layerOptions }
            
            // Extract layer name from URL or config for backend proxy routing
            let wmsLayerName: string | null = null
            try {
              const base = window.location?.origin || 'http://localhost'
              const urlStr = String(layer.url || '')
              const urlObj = new URL(urlStr, base)
              wmsLayerName = urlObj.searchParams.get('LAYERS') || urlObj.searchParams.get('layers') || layer.name
            } catch {
              wmsLayerName = layer.name
            }
            
            // Handle WMS URL based on proxy mode
            if (geoserverProxyMode === 'backend') {
              // Backend proxy mode: use the backend proxy endpoint
              wmsOptions.url = `/admin-api/webgis/geoserver/wms`
              // Add tenant-id, layerId, datasourceId, and LAYERS to custom parameters for backend routing
              const tenantId = localStorage.getItem('tenantId') || '1'
              wmsOptions.customParameters = {
                ...(wmsOptions.customParameters || {}),
                'tenant-id': tenantId,
                // Pass layerId so backend can find the layer and its associated datasource
                ...(layer.id ? { layerId: String(layer.id) } : {}),
                // Pass datasourceId directly if available (for layers from Layer Management)
                ...((layer as any).datasourceId ? { datasourceId: String((layer as any).datasourceId) } : {}),
                // Pass LAYERS parameter so backend can validate and route correctly
                ...(wmsLayerName ? { LAYERS: wmsLayerName } : {})
              }
              console.log(`[${namespace}] WMS using backend proxy with tenant-id: ${tenantId}, layerId: ${layer.id}, datasourceId: ${(layer as any).datasourceId}, LAYERS: ${wmsLayerName}`)
            } else {
              // Direct mode: use Vite proxy in development or direct URL
              try {
                const base = window.location?.origin || 'http://localhost'
                const u = new URL(String(wmsOptions.url || ''), base)
                // If pointing to external GeoServer host, force relative path to hit Vite proxy
                if (u.hostname === '39.106.149.110' && u.port === '8080') {
                  wmsOptions.url = `${u.pathname}`
                } else {
                  // Keep same-origin absolute for relative inputs
                  wmsOptions.url = `${u.origin}${u.pathname}`
                }
              } catch {
                wmsOptions.url = String(wmsOptions.url || '')
                  .split('?')[0]
                  .split('#')[0]
              }
            }

            // Default common WMS params for raster display with transparency
            // IMPORTANT: Merge with existing customParameters to preserve tenant-id and LAYERS
            ;(wmsOptions as any).version = (wmsOptions as any).version || '1.1.1'
            ;(wmsOptions as any).customParameters = {
              ...((wmsOptions as any).customParameters || {}),
              FORMAT: 'image/png',
              TRANSPARENT: 'TRUE',
              transparent: 'true',
              FORMAT_OPTIONS: 'backgroundColor:0x00000000'
            }

            // Try to derive sublayers from URL query (LAYERS or layers)
            let urlLayers: string[] | null = null
            try {
              // Support absolute and relative URLs
              const base = window.location?.origin || 'http://localhost'
              const urlStr = String(layer.url || '')
              const urlObj = new URL(urlStr, base)
              let rawLayers = urlObj.searchParams.get('LAYERS') || urlObj.searchParams.get('layers')
              if (rawLayers) {
                try {
                  rawLayers = decodeURIComponent(rawLayers)
                } catch {}
                urlLayers = rawLayers
                  .split(',')
                  .map((s) => s.trim())
                  .filter(Boolean)
              }
            } catch (e) {
              console.warn(`[${namespace}] Failed to parse WMS URL for LAYERS:`, e)
            }

            // Also allow config-driven sublayers
            // Accept either 'sublayers' (array of objects or names) or 'layers' (comma string or array)
            let configLayers: string[] | null = null
            const cfg: any =
              layer.config && typeof layer.config === 'string'
                ? (() => {
                    try {
                      return JSON.parse(layer.config)
                    } catch {
                      return {}
                    }
                  })()
                : layer.config || {}
            if (cfg) {
              if (Array.isArray(cfg.sublayers)) {
                // If already full objects, pass through; if strings, map to { name }
                wmsOptions.sublayers = cfg.sublayers.map((it: any) =>
                  typeof it === 'string' ? { name: it } : it
                )
              } else if (Array.isArray(cfg.layers)) {
                configLayers = cfg.layers
              } else if (typeof cfg.layers === 'string') {
                configLayers = cfg.layers
                  .split(',')
                  .map((s: string) => s.trim())
                  .filter(Boolean)
              }
            }

            const finalLayerNames =
              (wmsOptions.sublayers?.length ? null : urlLayers || configLayers) || null
            if (finalLayerNames && !wmsOptions.sublayers) {
              const namesArr: string[] = finalLayerNames as string[]
              wmsOptions.sublayers = namesArr.map((name: string) => ({ name }) as any)
            }

            // If sublayers are absent or look invalid (e.g., workspace:0), try to fetch GetCapabilities to resolve proper names
            const looksInvalid = (names: any[]) => {
              try {
                return names.some((n: any) => {
                  const v = typeof n === 'string' ? n : n?.name
                  return !v || /:\d+$/.test(v) || /^\d+$/.test(v)
                })
              } catch {
                return true
              }
            }

            if (
              !wmsOptions.sublayers ||
              !wmsOptions.sublayers.length ||
              looksInvalid(wmsOptions.sublayers)
            ) {
              try {
                const capUrl = `${wmsOptions.url}?service=WMS&request=GetCapabilities`
                const resp = await fetch(capUrl, { mode: 'cors' as RequestMode }).catch(() => null)
                if (resp && resp.ok) {
                  const text = await resp.text()
                  const parser = new DOMParser()
                  const xml = parser.parseFromString(text, 'application/xml')
                  const nameEls = Array.from(
                    xml.querySelectorAll('Layer > Layer > Name')
                  ) as Element[]
                  const names = nameEls.map((el) => el.textContent || '').filter(Boolean)
                  if (names.length) {
                    // If we have previous candidates, try to map them to real names
                    const prev = (finalLayerNames || [])
                      .map((n) => (typeof n === 'string' ? n : n?.name))
                      .filter(Boolean)
                    const resolved: string[] = []
                    if (prev.length) {
                      prev.forEach((p) => {
                        // keep exact match or workspace match
                        const exact = names.find((n) => n === p)
                        if (exact) resolved.push(exact)
                      })
                    }
                    if (!resolved.length) {
                      resolved.push(names[0])
                    }
                    wmsOptions.sublayers = resolved.map((n) => ({ name: n }))
                    console.log(
                      `[${namespace}] Resolved WMS sublayers from capabilities:`,
                      resolved
                    )
                  } else {
                    console.warn(
                      `[${namespace}] Capabilities returned no named sublayers for`,
                      wmsOptions.url
                    )
                  }
                } else {
                  console.warn(
                    `[${namespace}] Failed to fetch WMS GetCapabilities for`,
                    wmsOptions.url
                  )
                }
              } catch (capErr) {
                console.warn(
                  `[${namespace}] Error resolving WMS sublayers from capabilities:`,
                  capErr
                )
              }
            }

            if (!wmsOptions.sublayers || !wmsOptions.sublayers.length) {
              console.warn(
                `[${namespace}] WMS layer has no valid sublayers. The layer may render nothing.`
              )
            }

            // Try multiple WMS versions for compatibility
            const tryVersions = [(wmsOptions as any).version || '1.3.0', '1.1.1', '1.1.0']
            let created: any = null
            for (const v of tryVersions) {
              ;(wmsOptions as any).version = v
              try {
                const candidate = new WMSLayer(wmsOptions)
                await candidate.load()
                created = candidate
                console.log(`[${namespace}] WMS loaded with version ${v}`, wmsOptions.url)
                break
              } catch (e) {
                console.warn(`[${namespace}] WMS load failed with version ${v}, will try next`, e)
              }
            }
            if (!created) {
              throw new Error('All WMS version attempts failed')
            }
            layerInstance = created
          } catch (wmsErr) {
            console.error(
              `[${namespace}] Failed to create WMSLayer with sublayers. Falling back to basic options:`,
              wmsErr
            )
            // Fallback: still ensure base service URL
            const fallbackUrl = (() => {
              try {
                const base = window.location?.origin || 'http://localhost'
                const u = new URL(String(layerOptions.url || ''), base)
                return `${u.origin}${u.pathname}`
              } catch {
                return String(layerOptions.url || '')
                  .split('?')[0]
                  .split('#')[0]
              }
            })()
            layerInstance = new WMSLayer({ ...layerOptions, url: fallbackUrl })
          }
          break
        case 'wmts':
        case 'wmtslayer':
          layerInstance = new WMTSLayer(layerOptions)
          break
        case 'webtile':
        case 'webtilelayer':
        case 'basemap':
          // For WebTileLayer, use urlTemplate instead of url
          layerInstance = new WebTileLayer({
            ...layerOptions,
            urlTemplate: layer.url
          })
          break
        case 'imagery':
        case 'imagerylayer':
          // Handle ImageryLayer for ImageServer services
          try {
            layerInstance = new ImageryLayer(layerOptions)
            console.log(`[${namespace}] Created ImageryLayer for URL: ${layer.url}`)
          } catch (imageErr) {
            console.error(
              `[${namespace}] Failed to create ImageryLayer, falling back to MapImageLayer:`,
              imageErr
            )
            layerInstance = new MapImageLayer(layerOptions)
            ElMessage.warning(`图层 ${layer.name} 无法作为影像图层加载，已切换为地图服务`)
          }
          break
        case 'map-image':
        case 'mapserver':
          // Smart handling for ArcGIS MapServer: detect tiled vs dynamic service
          try {
            const originalUrl = String(layer.url || '')
            // Do NOT auto-append '/0' – MapImageLayer works with root; tiles need TileLayer

            // Try to read service metadata to decide
            const pjsonUrl = originalUrl.includes('?')
              ? `${originalUrl}&f=pjson`
              : `${originalUrl}?f=pjson`
            let isTiled = false
            let supportsDynamicLayers = false
            let info: any = null
            try {
              const resp = await fetch(pjsonUrl, { credentials: 'include' }).catch(
                () => null as any
              )
              if (resp && resp.ok) {
                info = await resp.json()
                isTiled = !!(info && (info.tileInfo || info.singleFusedMapCache === true))
                supportsDynamicLayers = !!info?.capabilities?.toLowerCase?.().includes('map')
                console.log(`[${namespace}] MapServer service metadata`, {
                  isTiled,
                  supportsDynamicLayers,
                  url: originalUrl
                })
              } else {
                console.warn(
                  `[${namespace}] Unable to fetch MapServer metadata, status: ${resp?.status}`
                )
              }
            } catch (metaErr) {
              console.warn(
                `[${namespace}] Failed to load MapServer metadata, using heuristic fallback:`,
                metaErr
              )
            }

            if (isTiled) {
              // Cached tiled MapServer -> use TileLayer
              layerInstance = new TileLayer({ ...layerOptions, url: originalUrl })
              console.log(`[${namespace}] Created TileLayer for cached MapServer: ${originalUrl}`)
            } else {
              // Dynamic MapServer -> use MapImageLayer
              const mapImageOptions: any = { ...layerOptions, url: originalUrl }
              // Only apply sublayers when using MapImageLayer
              const cfg: any =
                layer.config && typeof layer.config === 'string'
                  ? (() => {
                      try {
                        return JSON.parse(layer.config)
                      } catch {
                        return {}
                      }
                    })()
                  : layer.config || {}
              if (cfg && Array.isArray(cfg.sublayers)) {
                mapImageOptions.sublayers = cfg.sublayers
              }
              layerInstance = new MapImageLayer(mapImageOptions)
              console.log(
                `[${namespace}] Created MapImageLayer for dynamic MapServer: ${originalUrl}`
              )
            }
          } catch (mapSrvErr) {
            console.error(
              `[${namespace}] Smart MapServer handling failed, falling back to MapImageLayer:`,
              mapSrvErr
            )
            layerInstance = new MapImageLayer({ ...layerOptions, url: layer.url })
          }
          break
        case 'tile':
        case 'tilelayer':
          // Handle TileLayer for cached map services
          layerInstance = new TileLayer(layerOptions)
          break
        case 'geojson':
        case 'geojsonlayer':
          layerInstance = new GeoJSONLayer(layerOptions)
          break
        case 'csv':
        case 'csvlayer':
          layerInstance = new CSVLayer(layerOptions)
          break
        case 'kml':
        case 'kmllayer':
          layerInstance = new KMLLayer(layerOptions)
          break
        default:
          // Default to FeatureLayer as fallback
          console.warn(
            `[${namespace}] Unknown layer type: ${layerType}, defaulting to FeatureLayer`
          )
          layerInstance = new FeatureLayer(layerOptions)
      }
    } catch (layerError: any) {
      console.error(`[${namespace}] Error creating layer instance for ${layer.name}:`, layerError)
      // Try fallback to FeatureLayer if it's not already a FeatureLayer
      if (layerType !== 'feature' && layerType !== 'featurelayer') {
        console.log(`[${namespace}] Trying fallback to FeatureLayer for ${layer.name}`)
        try {
          layerInstance = new FeatureLayer(layerOptions)
        } catch (fallbackError: any) {
          console.error(`[${namespace}] Fallback failed:`, fallbackError)
          ElMessage.error(`添加图层失败: ${layer.name} - 类型不支持`)
          return
        }
      } else {
        ElMessage.error(`添加图层失败: ${layer.name} - ${layerError.message}`)
        return
      }
    }

    // Add to map
    map.add(layerInstance)

    // Store reference to layer instance using string key
    layerInstanceMap.set(key, layerInstance)

    console.log(`[${namespace}] Layer ${layer.name} added successfully`)
    // Enforce draw order after any addition
    try {
      enforceLayerOrder()
    } catch (e) {
      console.warn(`[${namespace}] enforceLayerOrder after add failed`, e)
    }
  } catch (error: any) {
    console.error(`[${namespace}] Error adding layer to map:`, error)
    ElMessage.error(`添加图层失败: ${layer.name} - ${error.message || '未知错误'}`)
  }
}

// Enforce visual draw order after layers have been added
// Rule: raster-type layers at the bottom, vector-type layers on top;
// within each group respect backend 'order' (ascending) when available.
const enforceLayerOrder = () => {
  try {
    if (!map || !map.layers) return

    const typeOf = (inst: any): string =>
      (inst?.type || inst?.declaredClass || '').toString().toLowerCase()

    const isRasterType = (t: string) => {
      const lt = (t || '').toLowerCase()
      // Normalize common hyphenated names by also checking hyphen variants
      return (
        lt.includes('imagery') ||
        lt.includes('imagery-tile') ||
        lt.includes('tilelayer') ||
        lt === 'tile' ||
        lt.includes('tile-layer') ||
        lt.includes('mapimagelayer') ||
        lt === 'mapimage' ||
        lt.includes('map-image') ||
        lt.includes('wms') ||
        lt.includes('wmts') ||
        lt.includes('webtile') ||
        lt.includes('web-tile') ||
        lt.includes('vector-tile') ||
        lt.includes('vectortile') ||
        lt.includes('raster')
      )
    }

    // Build a lookup from backend layer id -> order for quick scoring
    const idToOrder = new Map<string, number>()
    layers.value.forEach((l) => idToOrder.set(String(l.id), l?.order ?? Number.POSITIVE_INFINITY))

    // Collect all operational layers currently in the map
    const ops = map.layers.toArray()

    // Decorate each with group and order score
    const decorated = ops.map((inst) => {
      // try to map to backend by key saved in layerInstanceMap
      // reverse lookup: find id whose instance matches
      let backendOrder = Number.POSITIVE_INFINITY
      for (const [k, v] of layerInstanceMap.entries()) {
        if (v === inst) {
          const ov = idToOrder.get(k)
          if (ov !== undefined) backendOrder = ov
          break
        }
      }
      const t = typeOf(inst)
      const group = isRasterType(t) ? 0 : 1 // 0=raster(bottom), 1=vector(top)
      return { inst, t, group, backendOrder }
    })

    // Sort by group first (raster -> vector), then backend order asc, then keep stable order for unmanaged
    decorated.sort((a, b) => {
      if (a.group !== b.group) return a.group - b.group
      return a.backendOrder - b.backendOrder
    })

    // Compute desired from bottom -> top
    const desired = decorated.map((d) => d.inst)

    // Apply reordering bottom -> top. Per ArcGIS docs, index 0 is bottom-most.
    // So desired[0] (bottom) -> index 0, desired[last] (top) -> highest index.
    desired.forEach((inst, i) => {
      try {
        map.reorder(inst, i)
      } catch (e) {
        console.warn(`[${namespace}] reorder failed`, e)
      }
    })

    console.table(
      decorated.map((d, i) => ({
        i,
        type: d.t,
        group: d.group === 0 ? 'raster' : 'vector',
        backendOrder: d.backendOrder
      }))
    )
    console.log(
      `[${namespace}] Layer order enforced using actual map.layers. Raster below vector; respected backend order where available.`
    )
  } catch (e) {
    console.warn(`[${namespace}] Failed to enforce layer order:`, e)
  }
}

// Function to add a demo datasource
const addDemoDatasource = () => {
  console.log(`[${namespace}] Adding demo datasource...`)

  // Create demo datasource
  const demoDatasource = {
    id: 9999,
    name: '演示数据源 (Demo)',
    type: 'ArcGIS',
    url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services',
    visible: true,
    username: '',
    password: ''
  }
  datasources.value = [demoDatasource]

  // Add to map if initialized
  if (map && mapView) {
    addDatasourceToMap(demoDatasource)
  }
}

// Function to add a datasource to the map
const addDatasourceToMap = (datasource: any) => {
  if (!map || !mapView) {
    console.warn(`[${namespace}] Cannot add datasource: Map not initialized`)
    return
  }

  console.log(`[${namespace}] Adding datasource to map (reference only):`, datasource.name)

  // In a real implementation, you would typically:
  // 1. Connect to the datasource
  // 2. Query available layers
  // 3. Allow user to add those layers to the map

  // For demo purposes, we'll just show a message
  ElMessage.success(`数据源 ${datasource.name} 已准备好使用`)
}

// Create a promise-based loader for ESRI modules
const loadModulePromise = (moduleNames: string[]): Promise<any[]> => {
  console.log('[loadModulePromise] Requesting modules:', moduleNames)
  return new Promise<any[]>((resolve, reject) => {
    if (!window.require) {
      console.error('ArcGIS require not available')
      reject('ArcGIS require not available')
      return
    }
    let finished = false
    let retried = false
    // Timeout after 30s if neither callback fires; retry once
    const startTimer = () =>
      setTimeout(() => {
        if (!finished) {
          if (!retried) {
            console.warn('[loadModulePromise] Timeout after 30s, retrying once...')
            retried = true
            try {
              window.require(
                moduleNames,
                (...modules: any[]) => {
                  finished = true
                  console.log('[loadModulePromise] Modules loaded on retry:', modules)
                  resolve(modules as any[])
                },
                (err: any) => {
                  finished = true
                  console.error('[loadModulePromise] Error loading modules on retry:', err)
                  reject(err)
                }
              )
            } catch (e) {
              finished = true
              console.error('[loadModulePromise] Exception on retry:', e)
              reject(e)
            }
          } else {
            console.error('[loadModulePromise] Timeout: require callback not fired after 30s.')
            reject('ArcGIS require callback timeout')
          }
        }
      }, 30000)
    const timeoutId = startTimer()
    try {
      window.require(
        moduleNames,
        (...modules: any[]) => {
          finished = true
          clearTimeout(timeoutId)
          console.log('[loadModulePromise] Modules loaded:', modules)
          resolve(modules as any[])
        },
        (err: any) => {
          finished = true
          clearTimeout(timeoutId)
          console.error('[loadModulePromise] Error loading modules:', err)
          reject(err)
        }
      )
    } catch (e) {
      finished = true
      clearTimeout(timeoutId)
      console.error('[loadModulePromise] Exception in require:', e)
      reject(e)
    }
  })
}

// Map initialization is handled in the unified onMounted below where
// CSS, JS API and modules are loaded in sequence.

// Define emits for component events
const emit = defineEmits(['map-ready'])
// Map and view references
let map: any = null
let mapView: any = null
// Store references to layer instances by their ID
// Use string keys for layerInstanceMap to avoid type and redeclaration issues
const layerInstanceMap = new Map<string, any>()

// Storage for layers and datasources
const layers = ref<MapLayer[]>([])
const datasources = ref<any[]>([])

// Map configuration state is now handled by the MapConfig component

// Datasource state variables
const activeDatasourceId = ref<number | null>(null)
const activeDataSource = ref<any>(null)

const normalizeEngineType = (engine: any): 'arcgis' | 'geoserver-leaflet' => {
  if (!engine) return 'arcgis'
  const e = String(engine).toLowerCase()
  if (e.includes('leaflet')) return 'geoserver-leaflet'
  return 'arcgis'
}

// Helper to map basemap labels to ArcGIS/Leaflet internal IDs
const normalizeBasemapId = (basemap: string): string => {
  if (!basemap) return 'osm'
  const mapping: Record<string, string> = {
    '卫星影像': 'satellite',
    'satellite': 'satellite',
    'OpenStreetMap': 'osm',
    'openstreetmap': 'osm',
    'osm': 'osm',
    '地形图': 'topo-vector',
    'topo': 'topo-vector',
    'topo-vector': 'topo-vector',
    '街道地图': 'streets-vector',
    'streets': 'streets-vector',
    'streets-vector': 'streets-vector',
    '深灰地图': 'dark-gray-vector',
    'dark-gray': 'dark-gray-vector',
    'dark-gray-vector': 'dark-gray-vector',
    '浅灰地图': 'gray-vector',
    'gray': 'gray-vector',
    'gray-vector': 'gray-vector'
  }
  return mapping[basemap] || mapping[basemap.toLowerCase()] || basemap
}

// Helper function to apply ArcGIS map configuration
const applyArcGISConfig = (lon: number, lat: number, zoom: number, basemapId: string, config: any) => {
  if (!mapReady.value || !mapView) {
    console.warn(`[${namespace}] ArcGIS view not ready for config application`)
    return
  }

  try {
    if (!isNaN(lon) && !isNaN(lat)) {
      mapView.when(() => {
        mapView.goTo({
          center: [lon, lat],
          zoom: !isNaN(zoom) ? zoom : mapView.zoom
        }, { animate: true, duration: 1000 }).catch((err: any) => {
          console.warn('[webgis] ArcGIS goTo failed:', err)
        })
      })
    }

    // Change basemap if specified
    if (map && basemapId) {
      const currentId = map?.basemap?.id ?? 'unknown'
      if (currentId !== basemapId) {
        console.log(`[${namespace}] Changing ArcGIS basemap from ${currentId} to ${basemapId}`)
        try {
          switchBasemap(basemapId)
        } catch (e) {
          console.log(`[${namespace}] Fallback to direct basemap assignment: ${basemapId}`)
          map.basemap = basemapId
          currentBasemap.value = basemapId
        }
      }
    }

    console.log(`[${namespace}] Applied ArcGIS map configuration:`, config)
  } catch (error) {
    console.error(`[${namespace}] Failed to apply ArcGIS map configuration:`, error)
    ElMessage.error('应用地图配置失败')
  }
}

// Map configuration handler functions
const handleApplyMapConfig = (config) => {
  if (!config) {
    ElMessage.warning('地图配置无效')
    return
  }

  // Normalize inputs
  const lon = Number(config.centerLongitude)
  const lat = Number(config.centerLatitude)
  const zoom = Number(config.zoomLevel)
  const basemapId = normalizeBasemapId(config.basemapType)

  // Check if engine type needs to be switched
  const targetEngine = normalizeEngineType(config.engineType)
  const needsEngineSwitch = targetEngine !== currentEngineType.value

  if (needsEngineSwitch) {
    console.log(`[${namespace}] Switching engine from ${currentEngineType.value} to ${targetEngine}`)
    currentEngineType.value = targetEngine

    // If switching to Leaflet, set up the initial view config
    if (targetEngine === 'geoserver-leaflet') {
      leafletCenterLongitude.value = !isNaN(lon) ? lon : null
      leafletCenterLatitude.value = !isNaN(lat) ? lat : null
      leafletZoomLevel.value = !isNaN(zoom) ? zoom : null
      pendingLeafletViewConfig.value = { ...config, centerLongitude: lon, centerLatitude: lat, zoomLevel: zoom, basemapType: basemapId }
      
      // Clear layers for fresh load in new engine
      layers.value = []
      
      ElMessage.success(`已切换到 ${targetEngine === 'geoserver-leaflet' ? 'GeoServer/Leaflet' : 'ArcGIS'} 引擎`)
      return
    } else {
      // Switching to ArcGIS - need to wait for ArcGIS map to be ready
      // The view will be applied after the map initializes
      ElMessage.success(`已切换到 ArcGIS 引擎`)
      
      // Store config to apply after map init
      setTimeout(() => {
        if (mapReady.value && mapView) {
          applyArcGISConfig(lon, lat, zoom, basemapId, config)
        }
      }, 1000)
      return
    }
  }

  // GeoServer + Leaflet 引擎：通过 Leaflet 的中心点和缩放级别来应用配置
  if (currentEngineType.value === 'geoserver-leaflet') {
    try {
      leafletCenterLongitude.value = !isNaN(lon) ? lon : null
      leafletCenterLatitude.value = !isNaN(lat) ? lat : null
      leafletZoomLevel.value = !isNaN(zoom) ? zoom : null

      // If Leaflet isn't ready yet, cache config and apply on map-ready.
      if (!leafletMapReady.value) {
        pendingLeafletViewConfig.value = { ...config, centerLongitude: lon, centerLatitude: lat, zoomLevel: zoom, basemapType: basemapId }
      }
      // Try apply immediately (works when Leaflet map is ready)
      applyLeafletViewFromConfig({ ...config, centerLongitude: lon, centerLatitude: lat, zoomLevel: zoom, basemapType: basemapId })
      
      // Update basemap if Leaflet component supports it
      if (leafletMapRef.value?.switchBasemap) {
        leafletMapRef.value.switchBasemap(basemapId)
      }

      console.log(`[${namespace}] Applied Leaflet map configuration:`, config)
      // ElMessage.success('已应用 Leaflet 地图配置') // Remove noise on load
    } catch (error) {
      console.error(`[${namespace}] Failed to apply Leaflet map configuration:`, error)
      ElMessage.error('应用 Leaflet 地图配置失败')
    }
    return
  }

  // ArcGIS 引擎 - use helper function
  applyArcGISConfig(lon, lat, zoom, basemapId, config)
}

const handleMapConfigSaved = (config) => {
  console.log(`[${namespace}] Map configuration saved:`, config)
  // Could refresh layer list or other components if needed
}

const handleMapConfigDeleted = () => {
  console.log(`[${namespace}] Map configuration deleted`)
  // Could refresh related components if needed
}

// Quick save map configuration handler
const handleQuickSaveMapConfig = () => {
  const isLeaflet = currentEngineType.value === 'geoserver-leaflet'
  const isReady = isLeaflet ? leafletMapReady.value : (mapReady.value && mapView)

  if (!isReady) {
    ElMessage.warning('地图尚未准备好')
    return
  }

  // Support multi-tenancy by getting tenant ID
  const tenantId = localStorage.getItem('tenantId') || '1'
  console.log(`[${namespace}] Quick saving map configuration for tenant ${tenantId}, engine: ${currentEngineType.value}`)

  ElMessageBox.prompt('请输入地图配置名称', '保存当前视图', {
    confirmButtonText: '保存',
    cancelButtonText: '取消',
    inputPattern: /^.+$/,
    inputErrorMessage: '配置名称不能为空'
  })
    .then(({ value }) => {
      let centerLon, centerLat, zoom

      if (isLeaflet) {
        // Get current state from Leaflet map instance
        const lMap = leafletMapRef.value?.getMap?.()
        if (lMap) {
          const center = lMap.getCenter()
          centerLon = center.lng
          centerLat = center.lat
          zoom = lMap.getZoom()
          console.log('[QuickSave] Leaflet current view:', { centerLon, centerLat, zoom })
        } else {
          // Fallback to refs if map instance not accessible
          centerLon = leafletCenterLongitude.value
          centerLat = leafletCenterLatitude.value
          zoom = leafletZoomLevel.value
          console.warn('[QuickSave] Leaflet map instance not found, using cached refs')
        }
      } else {
        // Get current state from ArcGIS MapView
        centerLon = mapView.center.longitude
        centerLat = mapView.center.latitude
        zoom = Math.round(mapView.zoom)
        console.log('[QuickSave] ArcGIS current view:', { centerLon, centerLat, zoom })
      }

      const newConfig = {
        name: value,
        centerLongitude: centerLon,
        centerLatitude: centerLat,
        zoomLevel: zoom,
        basemapType: currentBasemap.value,
        engineType: currentEngineType.value,
        enabled: true,
        defaultFlag: false
      }

      console.log('[QuickSave] Saving new map configuration:', newConfig)

      // Use the imported API directly
      MapApi.createMapSetting(newConfig)
        .then((response) => {
          console.log(`[${namespace}] Map setting saved successfully:`, response)
          ElMessage.success('地图配置已保存')
          // Refresh the MapConfig component by triggering sidebar toggle
          sidePanelOpen.value = true
        })
        .catch((error) => {
          console.error(`[${namespace}] Failed to save map configuration:`, error)
          ElMessage.error('保存地图配置失败')
        })
    })
    .catch(() => {
      // User canceled the prompt
    })
}

// (removed) handleDatasourceChange was unused

// Function to open side panel and ensure layers are loaded
const openSidePanel = () => {
  sidePanelOpen.value = true

  // Ensure the layers tab is opened and layers are loaded
  setTimeout(() => {
    // Add the layers tab to active collapses if not already there
    if (!activeCollapses.value.includes('layers')) {
      activeCollapses.value = [...activeCollapses.value, 'layers']
    }

    // Load layers if none are loaded yet
    if (layers.value.length === 0) {
      manualLoadLayers()
    }
  }, 300)
}

// Manual function to load layers from the Layer Management
const manualLoadLayers = async () => {
  try {
    // Support multi-tenancy as required by system
    const tenantId = localStorage.getItem('tenantId') || '1'
    console.log(`[${namespace}] Manually loading layers for tenant ${tenantId}...`)

    ElMessage.info('正在加载图层列表...')

    // Force the layers panel to be open
    if (!activeCollapses.value.includes('layers')) {
      activeCollapses.value = [...activeCollapses.value, 'layers']
    }

    // First clear existing layers from map (ArcGIS mode)
    if (map && layerInstanceMap.size > 0) {
      console.log(`[${namespace}] Clearing existing layers from map...`)
      layerInstanceMap.forEach((layer, key) => {
        try {
          map.remove(layer)
        } catch (e) {
          console.warn(`[${namespace}] Error removing layer ${key}:`, e)
        }
      })
      layerInstanceMap.clear()
    }

    // Call API to get all layers from Layer Management
    const res = await getLayerList()
    console.log(`[${namespace}] Manual layer load response:`, res)

    let layerData: any[] = []
    const anyRes: any = res
    if (anyRes && anyRes.data) {
      if (Array.isArray(anyRes.data)) {
        layerData = anyRes.data
      } else if (anyRes.data && Array.isArray(anyRes.data.list)) {
        layerData = anyRes.data.list
      }
    } else if (anyRes && Array.isArray(anyRes.list)) {
      layerData = anyRes.list
    } else if (Array.isArray(anyRes)) {
      layerData = anyRes
    }

    if (layerData.length > 0) {
      // Ensure proper property formatting for each layer - include ALL layer properties
      layers.value = layerData.map((layer) => ({
        id: Number(layer.id || 0),
        name: typeof layer.name === 'string' && layer.name ? layer.name : '未命名图层',
        type: String(layer.type || 'FeatureLayer'), // Default to FeatureLayer if not specified
        visible: typeof layer.visible === 'boolean' ? layer.visible : true,
        opacity: Number(layer.opacity || 1),
        url: layer.url || '',
        datasourceId: layer.datasourceId || null,
        order: typeof (layer as any).order === 'number' ? (layer as any).order : undefined,
        // Additional properties for GeoServer layers
        providerType: layer.providerType || 'arcgis',
        serviceType: layer.serviceType || '',
        workspace: layer.workspace || '',
        layerName: layer.layerName || ''
      }))
      
      console.log(`[${namespace}] Loaded ${layers.value.length} layers from API:`, layers.value.map(l => ({
        id: l.id, name: l.name, type: l.type, providerType: (l as any).providerType
      })))
      // Sort ascending by display order (undefined last)
      layers.value.sort(
        (a: any, b: any) =>
          (a.order ?? Number.POSITIVE_INFINITY) - (b.order ?? Number.POSITIVE_INFINITY)
      )

      // Add all layers to the map with proper visibility
      if (currentEngineType.value === 'geoserver-leaflet') {
        // In Leaflet mode, sync visibility with LeafletMapComponent
        console.log(`[${namespace}] In Leaflet mode, syncing ${layers.value.length} layers with LeafletMapComponent`)
        if (leafletMapRef.value) {
          // Sync the visibility states with LeafletMapComponent's wmsLayers
          layers.value.forEach((layer) => {
            const providerType = (layer as any).providerType || 'arcgis'
            if (providerType === 'geoserver') {
              // Try to toggle the layer in LeafletMapComponent
              leafletMapRef.value.toggleLayerById(layer.id, layer.visible)
            }
          })
        }
      } else if (map && mapView) {
        // In ArcGIS mode, add layers to the ArcGIS map
        console.log(`[${namespace}] Adding loaded layers to ArcGIS map...`)
        // Add in reverse so the smallest order (first in ascending) is added last and appears on top
        ;[...layers.value].reverse().forEach((layer) => {
          addLayerToMap(layer)
        })
        // Ensure imagery and map image layers honor final order
        enforceLayerOrder()
      }

      ElMessage.success(`已加载 ${layers.value.length} 个图层`)
    } else {
      ElMessage.warning('未找到任何图层，请点击"刷新图层列表"按钮加载')

      // Create demo layers with proper properties for ArcGIS
      layers.value = [
        {
          id: 1,
          name: '示例点图层',
          type: 'FeatureLayer',
          url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/World_Cities/FeatureServer/0',
          visible: true
        },
        {
          id: 2,
          name: '示例线图层',
          type: 'FeatureLayer',
          url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_Freeway_System/FeatureServer/0',
          visible: true
        },
        {
          id: 3,
          name: '示例面图层',
          type: 'FeatureLayer',
          url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_States_Generalized/FeatureServer/0',
          visible: true
        }
      ]

      // Add demo layers to map
      if (map && mapView) {
        // Add in reverse so the smallest order ends up on top
        ;[...layers.value].reverse().forEach((layer) => addLayerToMap(layer))
        enforceLayerOrder()
      }
    }
  } catch (error) {
    console.error(`[${namespace}] Error loading layers:`, error)
    ElMessage.error('加载图层失败，使用示例数据')

    // Create demo layers with proper properties for ArcGIS
    layers.value = [
      {
        id: 1,
        name: '示例点图层',
        type: 'FeatureLayer',
        url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/World_Cities/FeatureServer/0',
        visible: true
      },
      {
        id: 2,
        name: '示例线图层',
        type: 'FeatureLayer',
        url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_Freeway_System/FeatureServer/0',
        visible: true
      },
      {
        id: 3,
        name: '示例面图层',
        type: 'FeatureLayer',
        url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_States_Generalized/FeatureServer/0',
        visible: true
      }
    ]

    // Sort demo layers if they have 'order' to simulate display order
    layers.value.sort((a: any, b: any) => {
      const ao = typeof a.order === 'number' ? a.order : Number.POSITIVE_INFINITY
      const bo = typeof b.order === 'number' ? b.order : Number.POSITIVE_INFINITY
      return ao - bo
    })
    // Add demo layers to map in sorted order
    if (map && mapView) {
      try {
        map.removeAll()
      } catch (e) {
        /* ignore */
      }
      // Add in reverse so demo with smallest order is on top
      ;[...layers.value].reverse().forEach((layer) => addLayerToMap(layer))
      enforceLayerOrder()
    }
  }
}

const handleActivateDatasource = async (datasource) => {
  if (!datasource || !datasource.id) {
    ElMessage.warning('无效的数据源')
    return
  }

  try {
    console.log(`[${namespace}] Switching to datasource:`, datasource.name)
    activeDatasourceId.value = datasource.id
    activeDataSource.value = datasource

    // Support multi-tenancy
    const tenantId = localStorage.getItem('tenantId') || '1'
    console.log(`[${namespace}] Using tenant ID:`, tenantId)

    // Refresh layers based on the new datasource
    await refreshLayersForDatasource(datasource.id)

    ElMessage.success(`已切换到数据源: ${datasource.name}`)
  } catch (error) {
    console.error(`[${namespace}] Failed to switch datasource:`, error)
    ElMessage.error('切换数据源失败')
  }
}

const handleDatasourceTest = (result) => {
  const { id, success } = result
  console.log(
    `[${namespace}] Datasource connection test for ID ${id}:`,
    success ? 'Success' : 'Failed'
  )
}

// Refresh layers from the Layer Management (图层管理) with enhanced multi-tenancy support
const refreshLayersForDatasource = async (datasourceId) => {
  if (!datasourceId) return

  try {
    // Support multi-tenancy with proper tenant ID handling
    const tenantId = localStorage.getItem('tenantId') || '1'
    console.log(`[${namespace}] Refreshing layers from Layer Management for tenant ${tenantId}`)

    // Get all layers from Layer Management (图层管理) instead of filtering by datasource
    // This follows the system design where Layer Control (图层控制) should get layers from
    // Layer Management (图层管理) instead of directly from the datasource
    const res = await getLayerList()

    // Process the response based on different possible response formats
    let layerData: any[] = []
    const anyRes2: any = res
    if (anyRes2) {
      if (anyRes2.data) {
        if (Array.isArray(anyRes2.data)) {
          layerData = anyRes2.data
        } else if (anyRes2.data && Array.isArray(anyRes2.data.list)) {
          layerData = anyRes2.data.list
        }
      } else if (Array.isArray(anyRes2.list)) {
        layerData = anyRes2.list
      } else if (Array.isArray(anyRes2)) {
        layerData = anyRes2
      }
    }

    console.log(`[${namespace}] Loaded ${layerData.length} layers from Layer Management`)

    // Update our layer list with all layers from Layer Management
    if (layerData.length > 0) {
      // Process all layers from Layer Management
      const newLayers = layerData.map((layer) => ({
        ...layer,
        // Set initial visibility based on whether the layer belongs to the active datasource
        visible: !layer.datasourceId || layer.datasourceId === datasourceId,
        // Keep the original datasourceId from Layer Management
        datasourceId: layer.datasourceId
      }))

      // Update the layers list with all layers from Layer Management
      layers.value = newLayers

      // Force refresh of layer UI by ensuring the layers tab is visible
      if (!activeCollapses.value.includes('layers')) {
        activeCollapses.value = [...activeCollapses.value, 'layers']
      }

      console.log(`[${namespace}] Updated layer list with ${layers.value.length} layers`)
      ElMessage.success(`已加载 ${layers.value.length} 个图层`)
    } else {
      console.warn(
        `[${namespace}] No layers found for datasource ID ${datasourceId}, adding demo layers`
      )
      // Add demo layers as a fallback (valid MapLayer objects)
      layers.value = [
        {
          id: 9001,
          name: '示例点图层',
          type: 'FeatureLayer',
          url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/World_Cities/FeatureServer/0',
          visible: true,
          datasourceId: datasourceId,
          order: 3
        },
        {
          id: 9002,
          name: '示例线图层',
          type: 'FeatureLayer',
          url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_Freeway_System/FeatureServer/0',
          visible: true,
          datasourceId: datasourceId,
          order: 2
        },
        {
          id: 9003,
          name: '示例面图层',
          type: 'FeatureLayer',
          url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_States_Generalized/FeatureServer/0',
          visible: true,
          datasourceId: datasourceId,
          order: 1
        }
      ]
      ElMessage.info('使用示例图层数据')
    }
  } catch (error) {
    console.error(`[${namespace}] Failed to refresh layers for datasource:`, error)
    ElMessage.error('刷新图层失败，使用示例数据')

    // Fallback to demo layers on error
    layers.value = [
      {
        id: 1,
        name: '示例点图层',
        type: 'point',
        visible: true,
        opacity: 1,
        datasourceId: datasourceId
      },
      {
        id: 2,
        name: '示例线图层',
        type: 'line',
        visible: true,
        opacity: 1,
        datasourceId: datasourceId
      }
    ]
  }
}
// UI state variables
const mapViewRef = ref<any>(null) // Store the ArcGIS MapView instance, not HTMLElement
const activeCollapses = ref<string[]>([]) // Start with all panels collapsed for a cleaner UI
const errorOccurred = ref<boolean>(false) // Always boolean
const loading = ref<boolean>(true)

// Map configuration state is now handled by MapConfig component
const loadingProgress = ref<number>(0)

// Panel and measurement widget state
const sidePanelOpen = ref<boolean>(false) // Always boolean
let activeWidget: any = null
let _distanceMeasurement: any = null
let _areaMeasurement: any = null
let sketchWidget: any = null
let graphicsLayer: any = null

// Initialize map function
const initMap = async (initialSetting?: any) => {
  console.log(`[${namespace}] [initMap] Called with initialSetting:`, initialSetting)
  try {
    // Check if container exists and has size
    const container = document.getElementById('mapViewDiv')
    if (!container || !(container instanceof HTMLElement)) {
      console.error(
        `[${namespace}] [initMap] mapViewDiv container not found or not a valid HTMLElement!`,
        container
      )
      ElMessage.error('地图容器未找到或不是有效的HTML元素 (mapViewDiv)')
      return
    }
    console.log(`[${namespace}] [initMap] mapViewDiv container found:`, container)
    
    // Wait for next frame to ensure styles are applied
    await new Promise(resolve => requestAnimationFrame(resolve))
    
    const rect = container.getBoundingClientRect()
    console.log(`[${namespace}] [initMap] Container dimensions:`, rect.width, 'x', rect.height)
    
    // Determine initial view parameters
    let startCenter = props.initialCenter || defaultMapCenter.value
    let startZoom = props.initialZoom || 5
    let startBasemap = props.initialBasemap || 'osm'

    if (initialSetting) {
      if (initialSetting.centerLongitude != null && initialSetting.centerLatitude != null) {
        const lon = Number(initialSetting.centerLongitude)
        const lat = Number(initialSetting.centerLatitude)
        const zoom = Number(initialSetting.zoomLevel)
        if (!isNaN(lon) && !isNaN(lat)) {
          startCenter = [lon, lat]
          if (!isNaN(zoom)) startZoom = zoom
          console.log(`[${namespace}] initMap: Overriding start view:`, startCenter, startZoom)
        }
      }
      if (initialSetting.basemapType) {
        startBasemap = normalizeBasemapId(initialSetting.basemapType)
        console.log(`[${namespace}] initMap: Overriding start basemap:`, startBasemap)
      }
    }

    // Apply tenant context for multi-tenancy
    const tenantId = localStorage.getItem('tenantId') || '1'

    // Cache basemap selection in localStorage for faster loading on subsequent visits
    const cachedBasemapKey = `basemap_preference_${tenantId}`
    let basemapToUse = startBasemap || localStorage.getItem(cachedBasemapKey) || props.initialBasemap

    // Migrate deprecated basemaps to their modern vector equivalents
    const basemapMigration: Record<string, string> = {
      streets: 'streets-vector',
      topo: 'topo-vector',
      openstreetmap: 'osm',
      terrain: 'topo-vector',
      'dark-gray': 'dark-gray-vector'
    }
    if (basemapToUse && basemapMigration[basemapToUse]) {
      console.log(
        `[${namespace}] Migrating deprecated basemap '${basemapToUse}' to '${basemapMigration[basemapToUse]}'`
      )
      basemapToUse = basemapMigration[basemapToUse]
      // Update cached value with migrated basemap
      localStorage.setItem(cachedBasemapKey, basemapToUse)
    }

    const validBasemaps = [
      'osm',
      'streets-vector',
      'satellite',
      'hybrid',
      'topo-vector',
      'dark-gray-vector',
      'gray-vector'
    ]
    
    // Default to OSM if basemap is invalid or not specified
    if (!basemapToUse || !validBasemaps.includes(basemapToUse)) {
      console.warn(
        `[${namespace}] [initMap] Invalid or missing basemap: ${basemapToUse}, using 'osm'`
      )
      basemapToUse = 'osm'
      // Clear invalid cached value
      localStorage.setItem(cachedBasemapKey, 'osm')
    }
    
    console.log(`[${namespace}] [initMap] Using basemap: ${basemapToUse}`)

    // Save the selected basemap for faster loading next time
    localStorage.setItem(cachedBasemapKey, basemapToUse)

    console.log(`[${namespace}] Initializing map...`)
    // Load required modules
    // Type assertion to fix 'unknown' is not iterable error
    const [Map, MapView, _Basemap, _LayerList, Search, ScaleBar] = (await loadModulePromise([
      'esri/Map',
      'esri/views/MapView',
      'esri/Basemap',
      'esri/widgets/LayerList',
      'esri/widgets/Search',
      'esri/widgets/ScaleBar'
    ])) as [any, any, any, any, any, any]

    // Store modules in window.esriModules for global access
    if (!window.esriModules) {
      window.esriModules = {} as any
    }
    Object.assign(window.esriModules, {
      Map,
      MapView,
      Basemap: _Basemap,
      LayerList: _LayerList,
      Search,
      ScaleBar
    })
    console.log('[webgis] Modules stored in window.esriModules:', Object.keys(window.esriModules))

    // Create map with initial basemap and optimization for faster loading
    map = new Map({
      basemap: basemapToUse,
      ground: 'world-elevation' // Pre-load elevation data for better performance
    })

    // Create map view with performance optimizations
    if (!container) {
      console.error(`[${namespace}] [initMap] mapViewDiv container is missing!`)
      ElMessage.error('地图容器未找到 (mapViewDiv)')
      return
    }

    // Support multi-tenancy with tenant-specific map configuration
    // Note: we're already using the tenantId from above

    mapView = new MapView({
      container: 'mapViewDiv',
      map: map,
      zoom: startZoom,
      center: startCenter,
      constraints: {
        snapToZoom: false
      },
      // Performance optimizations
      popup: {
        dockEnabled: false,
        dockOptions: {
          buttonEnabled: false,
          breakpoint: false
        }
      },
      // Improve performance by disabling unnecessary features initially
      highlightOptions: {
        fillOpacity: 0.2,
        color: [0, 255, 255, 1]
      },
      // Reduce quality during navigation for better performance
      qualityProfile: 'low',
      // Set loader timing to optimize perceived performance
      loadingIndicatorEnabled: false
    })

    // Add loading progress indicator
    mapView.when(() => {
      // Remove the map loading indicator when view is ready
      const loadingElement = document.getElementById('map-loading-indicator')
      if (loadingElement) {
        loadingElement.remove()
      }
      console.log(`[${namespace}] MapView initialized for tenant ${tenantId}`)
    })
    mapViewRef.value = mapView // Ensure the composable receives the MapView instance
    // Expose for debugging
    window.map = map
    window.mapView = mapView
    console.log('[initMap] Map and MapView created:', map, mapView)
    // setTimeout(() => {
    //   if (mapView) {
    //     mapView.resize();
    //     mapView.container && console.log('MapView container:', mapView.container, mapView.container.clientWidth, mapView.container.clientHeight);
    //   }
    // }, 1500); // Manual resize not needed; ArcGIS handles this automatically.
    // Add widgets
    mapView.ui.add(
      new ScaleBar({
        view: mapView,
        unit: 'metric'
      }),
      'bottom-left'
    )
    // Search widget is added via addSearchWidgetToMapView() for better control

    // Debounced enforcement: keep raster below vector whenever collection changes
    try {
      const enforceDebounced = debounce(() => {
        try {
          enforceLayerOrder()
        } catch (e) {
          console.warn(`[${namespace}] debounced enforceLayerOrder failed`, e)
        }
      }, 60)
      if (map && map.layers && typeof map.layers.on === 'function') {
        map.layers.on('change', enforceDebounced)
        map.layers.on('after-add', enforceDebounced as any)
        map.layers.on('after-remove', enforceDebounced as any)
        map.layers.on('move', enforceDebounced as any)
        console.log(
          `[${namespace}] Attached debounced listeners to map.layers to enforce order dynamically`
        )
      }
    } catch (e) {
      console.warn(`[${namespace}] Failed to attach map.layers listeners`, e)
    }
    // Removed duplicate LayerList widget that was conflicting with our custom layer control in 地图设置
    // Set initial map state
    currentBasemap.value = basemapToUse
    mapReady.value = true

    // Load default map setting when map is ready
    // loadDefaultMapSetting() // Removed - now handled by initialSetting passed to initMap or explicitly after initMap in onMounted
    mapInitialized.value = true
    loading.value = false
    console.log(`[${namespace}] Map initialized successfully`)
    ElMessage.success('地图初始化成功')

    // Map configurations are now handled by the MapConfig component
    // Add Search widget ONLY when all modules and mapView are ready
    if (window.esriModules) {
      console.log('[webgis] esriModules keys:', Object.keys(window.esriModules))
    } else {
      console.warn('[webgis] esriModules is undefined')
    }
    addSearchWidgetToMapView()
    // Once map is loaded, emit map-ready event
    emit('map-ready', { map, mapView })
    return { map, mapView }
  } catch (error) {
    console.error(`[${namespace}] Error initializing map:`, error)
    ElMessage.error('地图初始化失败')
    loading.value = false
    errorOccurred.value = true
    throw error
  }
}

const loadingMessage = ref<string>('加载中...') // Always string

// Default coordinates for map center (fallback)
const defaultMapCenter = ref<[number, number]>([104.072, 30.663])

// For ArcGIS basemap options
const currentBasemap = ref(props.initialBasemap || 'osm')
const basemapOptions = ref<BasemapOption[]>([
  {
    type: 'osm',
    label: 'OpenStreetMap',
    thumbnail: 'https://js.arcgis.com/4.28/esri/images/basemap/osm.jpg'
  },
  {
    type: 'satellite',
    label: '卫星影像',
    thumbnail: 'https://js.arcgis.com/4.28/esri/images/basemap/satellite.jpg'
  },
  {
    type: 'topo-vector',
    label: '地形图',
    thumbnail: 'https://js.arcgis.com/4.28/esri/images/basemap/topo-vector.jpg'
  },
  {
    type: 'dark-gray-vector',
    label: '深灰地图',
    thumbnail: 'https://js.arcgis.com/4.28/esri/images/basemap/dark-gray-vector.jpg'
  },
  {
    type: 'gray-vector',
    label: '浅灰地图',
    thumbnail: 'https://js.arcgis.com/4.28/esri/images/basemap/gray-vector.jpg'
  },
  {
    type: 'streets-vector',
    label: '街道地图',
    thumbnail: 'https://js.arcgis.com/4.28/esri/images/basemap/streets-vector.jpg'
  }
])

// Lifecycle status tracking

const zoomIn = () => {
  if (mapView) {
    const currentZoom = mapView.zoom || 1
    mapView.zoom = currentZoom + 1
  }
}

const zoomOut = () => {
  if (mapView) {
    const currentZoom = mapView.zoom || 4
    mapView.zoom = currentZoom - 1
  }
}

const homeExtent = () => {
  if (mapView) {
    mapView.goTo({
      center: defaultMapCenter.value, // Use the default center from ref
      zoom: 4
    })
  }
}

// Utility to clear measurement widgets and ensure only one is active
const clearMeasurementWidgets = () => {
  console.log(`[${namespace}] Clearing all measurement and drawing widgets`)

  // First check if we have an active sketch widget to clean up
  if (isDrawing.value && sketchWidget) {
    try {
      // Use dedicated function for drawing tool cleanup
      closeDrawingTool()
    } catch (error) {
      console.error(`[${namespace}] Error cleaning up sketch widget:`, error)
    }
  }

  // Then handle other active widgets
  if (activeWidget && mapView) {
    try {
      mapView.ui.remove(activeWidget)
      console.log(`[${namespace}] Removed active widget from UI`)
      activeWidget = null
    } catch (error) {
      console.error(`[${namespace}] Error removing active widget:`, error)
    }
  }

  // Also clean up any observers
  if (mapView?.__distanceObserver) {
    try {
      mapView.__distanceObserver.disconnect()
      console.log(`[${namespace}] Disconnected distance observer`)
    } catch (error) {
      console.error(`[${namespace}] Error disconnecting distance observer:`, error)
    }
  }

  if (mapView?.__areaObserver) {
    try {
      mapView.__areaObserver.disconnect()
      console.log(`[${namespace}] Disconnected area observer`)
    } catch (error) {
      console.error(`[${namespace}] Error disconnecting area observer:`, error)
    }
  }

  // Stop the translation timer
  stopUiTranslationTimer()

  // Reset all tool states
  isMeasuringDistance.value = false
  isMeasuringArea.value = false
  isDrawing.value = false

  console.log(`[${namespace}] Successfully cleared all measurement and drawing widgets`)
}

// Start drawing tool with sketch widget
const _startDrawing = async () => {
  try {
    // Check if map and view are ready
    if (!map || !mapView || !mapReady.value) {
      ElMessage.info('地图正在加载，请稍候再试')
      return
    }

    console.log(`[${namespace}] Starting draw tool...`)

    // Make sure we clean up any existing measurement widgets
    clearMeasurementWidgets()

    // Get tenant ID for multi-tenancy support
    const tenantId = localStorage.getItem('tenantId') || '1'
    console.log(`[${namespace}] Initializing draw tool for tenant ${tenantId}`)

    // Use the existing loadModulePromise function to load modules
    console.log(`[${namespace}] Loading Sketch and GraphicsLayer modules...`)

    try {
      // Use the loadModulePromise function that's already defined in this file
      const [SketchClass, GraphicsLayerClass] = await loadModulePromise([
        'esri/widgets/Sketch',
        'esri/layers/GraphicsLayer'
      ])

      // Verify modules loaded successfully
      if (!SketchClass || !GraphicsLayerClass) {
        throw new Error('Failed to load one or more required modules')
      }

      console.log(`[${namespace}] Successfully loaded modules`)

      // Create a graphics layer specifically for this tenant
      const layerId = `drawing-layer-tenant-${tenantId}`
      console.log(`[${namespace}] Setting up graphics layer with ID: ${layerId}`)

      // First try to find an existing layer
      graphicsLayer = map.findLayerById(layerId)

      if (graphicsLayer) {
        // Use existing layer
        console.log(`[${namespace}] Using existing graphics layer with ID: ${layerId}`)
      } else {
        // Create new graphics layer
        try {
          graphicsLayer = new GraphicsLayerClass({
            id: layerId,
            title: '绘图图层 (' + tenantId + ')',
            listMode: 'show'
          })

          // Add to map
          map.add(graphicsLayer)
          console.log(`[${namespace}] Created and added new graphics layer to map`)
        } catch (layerError) {
          console.error(`[${namespace}] Error creating graphics layer:`, layerError)
          ElMessage.error('创建绘图图层失败')
          return // Exit if layer creation fails
        }
      }

      // Create sketch widget with enhanced error handling
      console.log(`[${namespace}] Creating sketch widget...`)

      try {
        // Create the sketch widget with appropriate settings
        sketchWidget = new SketchClass({
          view: mapView,
          layer: graphicsLayer,
          creationMode: 'single',
          defaultCreateOptions: { hasZ: false },
          defaultUpdateOptions: {
            tool: 'reshape',
            enableRotation: true,
            enableScaling: true
          },
          visibleElements: {
            createTools: {
              point: true,
              polyline: true,
              polygon: true,
              rectangle: true,
              circle: true
            },
            selectionTools: {
              'lasso-selection': true,
              'rectangle-selection': true
            },
            settingsMenu: true,
            undoRedoMenu: true
          }
        })

        // Verify widget was created
        if (!sketchWidget) {
          throw new Error('Failed to create sketch widget instance')
        }

        console.log(`[${namespace}] Sketch widget created successfully`)
      } catch (widgetError) {
        console.error(`[${namespace}] Error creating sketch widget:`, widgetError)
        ElMessage.error('创建绘图控件失败')
        return // Exit if widget creation fails
      }

      // Add the widget to the view
      console.log(`[${namespace}] Adding sketch widget to view UI...`)
      mapView.ui.add(sketchWidget, 'top-left')
      activeWidget = sketchWidget
      isDrawing.value = true

      // Apply visibility fix to ensure widget is visible
      setTimeout(applySketchWidgetVisibilityFix, 100)

      // Add event listeners for sketch actions
      sketchWidget.on('create', (event) => {
        if (event.state === 'complete') {
          // Add tenant ID to the graphic attributes for multi-tenancy support
          if (event.graphic && !event.graphic.attributes) {
            event.graphic.attributes = {}
          }
          if (event.graphic && event.graphic.attributes) {
            event.graphic.attributes.tenantId = tenantId
            event.graphic.attributes.createdAt = new Date().toISOString()
          }
          console.log(`[${namespace}] Created new graphic for tenant ${tenantId}`)
          ElMessage.success('绘图完成')
        }
      })

      sketchWidget.on('update', (event) => {
        if (event.state === 'complete') {
          console.log(`[${namespace}] Updated graphic`)
        }
      })

      sketchWidget.on('delete', (event) => {
        console.log(`[${namespace}] Deleted graphics:`, event.graphics?.length || 0)
      })

      console.log(`[${namespace}] Drawing tool successfully activated for tenant ${tenantId}`)
      ElMessage.success('绘图工具已激活，请在地图上绘制')
    } catch (moduleError) {
      console.error(`[${namespace}] Failed to load modules:`, moduleError)
      ElMessage.error('加载绘图模块失败，请刷新页面重试')
      return // Exit early if modules failed to load
    }
  } catch (error) {
    console.error(`[${namespace}] Error starting sketch widget:`, error)
    ElMessage.error('启动绘图工具时出错，请稍后再试')
  }
}

// Helper function to ensure sketch widget is visible
const applySketchWidgetVisibilityFix = () => {
  try {
    // Find sketch widget containers
    const sketchElements = document.querySelectorAll('.esri-sketch.esri-widget')
    console.log(`[${namespace}] Found ${sketchElements.length} sketch elements to fix visibility`)

    sketchElements.forEach((element, index) => {
      if (element instanceof HTMLElement) {
        // Apply visibility fixes
        element.style.display = 'flex'
        element.style.visibility = 'visible'
        element.style.opacity = '1'
        element.style.zIndex = '1000'
        element.style.position = 'relative'
        element.style.pointerEvents = 'auto'

        // Add close button if it doesn't already exist
        if (!element.querySelector('.sketch-close-button')) {
          const closeButton = document.createElement('button')
          closeButton.className = 'sketch-close-button'
          closeButton.innerHTML = 'X'
          closeButton.title = '关闭绘图工具'
          closeButton.setAttribute('aria-label', '关闭绘图工具')

          closeButton.onclick = (e) => {
            e.preventDefault()
            e.stopPropagation()
            closeDrawingTool()
          }

          // Create a container for better positioning
          const container = document.createElement('div')
          container.className = 'sketch-close-button-container'
          container.appendChild(closeButton)

          element.appendChild(container)
          console.log(`[${namespace}] Added close button to sketch element ${index}`)
        }

        console.log(`[${namespace}] Applied visibility fix to sketch element ${index}`)
      }
    })
  } catch (err) {
    console.error(`[${namespace}] Error fixing sketch widget visibility:`, err)
  }
}

// Function to close the drawing tool
const closeDrawingTool = () => {
  try {
    console.log(`[${namespace}] Closing drawing tool...`)

    // Remove the sketch widget from UI if it exists
    if (sketchWidget && mapView) {
      mapView.ui.remove(sketchWidget)

      // Reset active widget tracking
      if (activeWidget === sketchWidget) {
        activeWidget = null
      }

      // Clear the reference
      sketchWidget = null

      // Update drawing state
      isDrawing.value = false

      console.log(`[${namespace}] Drawing tool closed successfully`)
      ElMessage.success('绘图工具已关闭')
    } else {
      console.warn(`[${namespace}] Attempted to close drawing tool but widget not found`)
      isDrawing.value = false
    }
  } catch (error) {
    console.error(`[${namespace}] Error closing drawing tool:`, error)
    ElMessage.error('关闭绘图工具时出错')
    isDrawing.value = false
  }
}

// Helper function to translate all UI elements to Chinese
const translateAllWidgets = () => {
  try {
    // 记录每次执行，以便调试
    console.log(`[${namespace}] Applying UI translations...`)

    // Comprehensive translations dictionary
    const translations = [
      // Search widget
      { en: 'Find address or place', zh: '搜索地址或地点' },
      { en: 'Use current location', zh: '使用当前位置' },
      { en: 'There are currently no items to display', zh: '当前没有要显示的内容' },

      // Measurement widgets - general
      {
        en: 'Start to measure by clicking in the map to place your first point',
        zh: '点击地图放置第一个点开始测量'
      },
      { en: 'Double-click to complete measurement', zh: '双击完成测量' },
      { en: 'Click to continue measurement', zh: '点击继续测量' },
      { en: 'New measurement', zh: '新测量' },

      // Distance measurement
      { en: 'Distance', zh: '距离' },
      { en: 'Unit', zh: '单位' },

      // Area measurement
      { en: 'Area', zh: '面积' },
      { en: 'Perimeter', zh: '周长' },

      // Units
      { en: 'Square kilometers', zh: '平方公里' },
      { en: 'Square meters', zh: '平方米' },
      { en: 'Square miles', zh: '平方英里' },
      { en: 'Acres', zh: '英亩' },
      { en: 'Hectares', zh: '公顷' },
      { en: 'Kilometers', zh: '公里' },
      { en: 'Meters', zh: '米' },
      { en: 'Miles', zh: '英里' },
      { en: 'Feet', zh: '英尺' },
      { en: 'Yards', zh: '码' }
    ]

    // 1. Handle input placeholders specifically
    const searchInputs = document.querySelectorAll('.esri-search__input')
    searchInputs.forEach((input) => {
      if (
        input instanceof HTMLInputElement &&
        input.placeholder.includes('Find address or place')
      ) {
        input.placeholder = '搜索地址或地点'
      }
    })

    // 处理位置按钮文本
    const locationButtons = document.querySelectorAll('.esri-search__sources-button')
    locationButtons.forEach((button) => {
      if (button instanceof HTMLElement) {
        // 检查并翻译所有位置相关按钮
        for (const child of Array.from(button.querySelectorAll('*'))) {
          if (
            child instanceof HTMLElement &&
            child.textContent &&
            child.textContent.includes('Use current location')
          ) {
            child.textContent = '使用当前位置'
          }
        }
      }
    })

    // 直接处理包含位置文本的任何元素
    const allTextElements = document.querySelectorAll(
      '.esri-search__source-name, .esri-widget__anchor, .esri-button, .esri-menu__item, ' +
        '.esri-menu__list-item, .esri-search__sources-button, .esri-search__source, ' +
        '.esri-search__sources-menu, .esri-search__source-name, .esri-widget__heading, ' +
        '.esri-menu__header-title, .esri-icon-font-fallback-text, .esri-menu__list, ' +
        '.esri-icon-locate, .esri-widget__table'
    )
    allTextElements.forEach((element) => {
      if (element instanceof HTMLElement && element.textContent) {
        for (const translation of translations) {
          if (element.textContent.includes(translation.en)) {
            element.textContent = element.textContent.replace(
              new RegExp(translation.en, 'gi'),
              translation.zh
            )
          }
        }
      }
    })

    // 特别处理定位按钮
    const locateButtons = document.querySelectorAll('.esri-icon-locate')
    locateButtons.forEach((buttonEl) => {
      const button = buttonEl as HTMLElement
      if (button instanceof HTMLElement) {
        // 查找父元素或附近元素中的文本
        const parent = button.parentElement
        if (parent) {
          const textElements = parent.querySelectorAll('.esri-icon-font-fallback-text, span, div')
          textElements.forEach((textEl) => {
            if (
              textEl instanceof HTMLElement &&
              textEl.textContent &&
              textEl.textContent.includes('Use current location')
            ) {
              textEl.textContent = '使用当前位置'
            }
          })

          // 如果按钮本身有title属性
          if (button.title && button.title.includes('Use current location')) {
            button.title = '使用当前位置'
          }

          // 如果父元素有title属性
          if (parent.title && parent.title.includes('Use current location')) {
            parent.title = '使用当前位置'
          }

          // 如果有aria-label属性
          const aria = parent.getAttribute('aria-label') || ''
          if (aria && aria.includes('Use current location')) {
            parent.setAttribute('aria-label', '使用当前位置')
          }
        }
      }
    })

    // 2. Handle dropdown options
    const options = document.querySelectorAll('option')
    options.forEach((option) => {
      if (option.textContent) {
        for (const translation of translations) {
          if (option.textContent.includes(translation.en)) {
            option.textContent = option.textContent.replace(
              new RegExp(translation.en, 'gi'),
              translation.zh
            )
          }
        }
      }
    })

    // 3. Aggressively look for all text content that might be in English
    // This uses a more direct approach to find and translate text in the DOM
    const textElements = [
      // Specific widget selectors
      ...Array.from(document.querySelectorAll('.esri-distance-measurement-2d__measurement-label')),
      ...Array.from(document.querySelectorAll('.esri-area-measurement-2d__measurement-label')),
      ...Array.from(document.querySelectorAll('.esri-distance-measurement-2d__hint-text')),
      ...Array.from(document.querySelectorAll('.esri-area-measurement-2d__hint-text')),
      ...Array.from(document.querySelectorAll('.esri-widget__heading')),
      ...Array.from(document.querySelectorAll('.esri-view-root .esri-widget')),
      ...Array.from(document.querySelectorAll('.esri-menu__list-item')),
      ...Array.from(document.querySelectorAll('.esri-ui-inner-container *')),
      ...Array.from(document.querySelectorAll('.esri-popup__content')),
      ...Array.from(document.querySelectorAll('.esri-ui-top-right *'))
    ]

    // Process all found elements
    textElements.forEach((element) => {
      if (element && element.childNodes && element.childNodes.length > 0) {
        // Look through child nodes for text nodes (nodeType 3)
        for (const node of Array.from(element.childNodes)) {
          if (node.nodeType === Node.TEXT_NODE && node.textContent) {
            let newText = node.textContent
            for (const translation of translations) {
              if (newText.includes(translation.en)) {
                newText = newText.replace(new RegExp(translation.en, 'gi'), translation.zh)
              }
            }
            if (newText !== node.textContent) {
              node.textContent = newText
            }
          }
        }
      }

      // Also check the element's own text content
      if (element.textContent) {
        for (const translation of translations) {
          if (element.textContent.includes(translation.en)) {
            console.log(`[webgis] Found text to translate: ${element.textContent}`)
            try {
              element.textContent = element.textContent.replace(
                new RegExp(translation.en, 'gi'),
                translation.zh
              )
            } catch (e) {
              console.warn('[webgis] Error replacing text:', e)
            }
          }
        }
      }
    })

    console.log('[webgis] Widget translation completed')
  } catch (error) {
    console.warn('[webgis] Error in widget translation:', error)
  }
}

// Initialize a timer to periodically translate UI elements
let uiTranslationTimer: number | null = null

// Function to start automatic UI translation
const startUiTranslationTimer = () => {
  if (uiTranslationTimer) {
    clearInterval(uiTranslationTimer)
  }

  // 立即翻译一次
  translateAllWidgets()

  // 延迟一段时间后再次翻译，确保捕获延迟加载的元素
  setTimeout(translateAllWidgets, 300)
  setTimeout(translateAllWidgets, 600)
  setTimeout(translateAllWidgets, 1000)

  // 设置一个定时器定期翻译
  uiTranslationTimer = window.setInterval(() => {
    translateAllWidgets()
  }, 800) as unknown as number // 每800毫秒运行一次，确保捕获任何新的UI元素

  console.log('[webgis] Started automatic UI translation')
}

// Function to stop automatic UI translation
const stopUiTranslationTimer = () => {
  if (uiTranslationTimer) {
    clearInterval(uiTranslationTimer)
    uiTranslationTimer = null
    console.log('[webgis] Stopped automatic UI translation')
  }
}

// --- Print Dialog State and Logic ---
const {
  printDialogVisible,
  printOptions,
  exportFormats,
  paperSizes,
  openPrintDialog,
  executePrint
} = usePrint(mapViewRef)

// Replace printMap with openPrintDialog
const printMap = openPrintDialog

// Handler to ensure executePrint uses latest printOptions
const onPrintDialogPrint = () => {
  executePrint()
}

// Toggle layer visibility by string key, with error handling
const toggleLayerVisibility = (layerId: number, visible?: boolean) => {
  try {
    console.log(
      `[${namespace}] Toggling layer visibility for layer ID ${layerId}, visible:`,
      visible
    )
    const key = String(layerId)
    const layerIndex = layers.value.findIndex((l) => l.id === layerId)
    if (layerIndex === -1) {
      console.warn(`[${namespace}] Layer with ID ${layerId} not found`)
      return
    }

    const layer = layers.value[layerIndex]
    // If visible is undefined, toggle the current visibility. Otherwise use the provided value
    const newVisible = visible !== undefined ? visible : !layer.visible

    // Update the model
    layer.visible = newVisible

    console.log(
      `[${namespace}] Setting layer ${layer.name} (ID:${layerId}) visibility to ${newVisible}. Type: ${layer.type}, URL: ${layer.url || 'none'}`
    )

    // Handle Leaflet mode - delegate to LeafletMapComponent for GeoServer layers
    if (currentEngineType.value === 'geoserver-leaflet') {
      const providerType = (layer as any).providerType || 'arcgis'
      
      if (providerType === 'geoserver' && leafletMapRef.value) {
        // GeoServer layer - delegate to LeafletMapComponent
        const success = leafletMapRef.value.toggleLayerById(layerId, newVisible)
        if (success) {
          ElMessage.success(`图层 ${layer.name} 可见性已切换为${newVisible ? '显示' : '隐藏'}`)
        } else {
          console.warn(`[${namespace}] Layer ${layerId} not found in Leaflet map, might need to be added first`)
          ElMessage.warning(`GeoServer图层 ${layer.name} 未在地图中找到`)
        }
      } else if (providerType !== 'geoserver') {
        // Non-GeoServer layer in Leaflet mode - show info message
        console.log(`[${namespace}] Non-GeoServer layer ${layer.name} cannot be toggled in Leaflet mode`)
        ElMessage.info(`图层 ${layer.name} 为ArcGIS图层，请切换到ArcGIS引擎查看`)
      } else {
        console.warn(`[${namespace}] LeafletMapRef not available`)
      }
      return
    }

    // Only continue if map exists (ArcGIS mode)
    if (!map) {
      console.warn(
        `[${namespace}] Map not initialized, visibility change will be applied when map is ready`
      )
      return
    }

    // Handle the layer on the map
    if (layerInstanceMap.has(key)) {
      const layerInstance = layerInstanceMap.get(key)
      if (layerInstance) {
        console.log(`[${namespace}] Layer instance found, updating visibility to ${newVisible}`)

        // Force update visibility
        try {
          // First ensure the layer is in the map
          if (!map.layers.includes(layerInstance)) {
            console.log(`[${namespace}] Layer not in map, adding it back`)
            map.add(layerInstance)
          }

          // Set visibility directly on the layer instance
          layerInstance.visible = newVisible
          console.log(`[${namespace}] Layer visibility updated successfully`)
        } catch (updateError) {
          console.error(`[${namespace}] Error updating layer visibility:`, updateError)
          // If we can't update visibility, try removing and re-adding the layer
          if (newVisible) {
            console.log(`[${namespace}] Trying to recreate layer`)
            map.remove(layerInstance)
            layerInstanceMap.delete(key)
            addLayerToMap(layer)
          }
        }
      } else {
        console.warn(`[${namespace}] Layer instance is null despite being in map`)
        if (newVisible) {
          layerInstanceMap.delete(key) // Remove the null reference
          addLayerToMap(layer)
        }
      }
    } else if (newVisible) {
      // If layer instance doesn't exist but should be visible, add it to the map
      console.log(`[${namespace}] Layer instance not found, creating new layer for ${layer.name}`)
      addLayerToMap(layer)
    }

    // Re-apply strict ordering to keep raster below vector
    try {
      enforceLayerOrder()
    } catch (e) {
      console.warn(`[${namespace}] enforceLayerOrder after visibility toggle failed`, e)
    }

    // Notify user of success
    ElMessage.success(`图层 ${layer.name} 可见性已切换为${newVisible ? '显示' : '隐藏'}`)
  } catch (error) {
    console.error(`[${namespace}] Error toggling layer visibility:`, error)
    ElMessage.error('切换图层可见性失败')
  }
}

// Get legend URL for GeoServer layer via backend proxy
const getLayerLegendUrl = (layer: any): string => {
  if (!layer || layer.providerType !== 'geoserver') return ''
  
  const workspace = layer.workspace || ''
  const layerName = layer.layerName || layer.name || ''
  const fullLayerName = workspace ? `${workspace}:${layerName}` : layerName
  const tenantId = localStorage.getItem('tenantId') || '1'
  
  // Use backend proxy endpoint for GetLegendGraphic
  // Include datasourceId for dynamically added layers from Layer Browser
  const datasourceParam = layer.datasourceId ? `&datasourceId=${layer.datasourceId}` : ''
  return `/admin-api/webgis/geoserver/legend?layerId=${layer.id}${datasourceParam}&layer=${encodeURIComponent(fullLayerName)}&format=image/png&width=20&height=20&tenant-id=${tenantId}`
}

// Handle legend image load error
const handleLegendError = (event: Event, layer: any) => {
  const img = event.target as HTMLImageElement
  // Hide broken image or show placeholder
  img.style.display = 'none'
  console.warn(`[${namespace}] Failed to load legend for layer: ${layer.name}`)
}

// Update layer opacity
const updateLayerOpacity = (layerId: number, opacity: number) => {
  try {
    const layer = layers.value.find((l) => l.id === layerId)
    if (!layer) return
    
    layer.opacity = opacity
    console.log(`[${namespace}] Updating opacity for layer ${layer.name} to ${opacity}`)
    
    // Handle Leaflet mode
    if (currentEngineType.value === 'geoserver-leaflet' && leafletMapRef.value) {
      const success = leafletMapRef.value.setLayerOpacity?.(layerId, opacity)
      if (!success) {
        console.warn(`[${namespace}] setLayerOpacity not available on LeafletMapComponent`)
      }
      return
    }
    
    // Handle ArcGIS mode
    const key = String(layerId)
    if (layerInstanceMap.has(key)) {
      const mapLayer = layerInstanceMap.get(key)
      if (mapLayer && typeof mapLayer.opacity !== 'undefined') {
        mapLayer.opacity = opacity
      }
    }
  } catch (error) {
    console.error(`[${namespace}] Error updating layer opacity:`, error)
  }
}

// Handle layer selection from GeoServer Layer Browser
const handleLayerBrowserSelect = async (selectedLayers: any[], datasourceId: number, serviceType: string) => {
  try {
    console.log(`[${namespace}] Selected ${selectedLayers.length} layers from datasource ${datasourceId} (${serviceType})`)
    
    for (const layer of selectedLayers) {
      // Parse workspace and layer name from the full name (e.g., "workspace:layerName")
      let workspace = ''
      let layerName = layer.name
      if (layer.name.includes(':')) {
        const parts = layer.name.split(':')
        workspace = parts[0]
        layerName = parts[1]
      }
      
      // Generate a unique ID for the new layer
      const newLayerId = Math.floor(Date.now() + Math.random() * 1000)
      
      // Add to local layers list for UI display
      const newLayer = {
        id: newLayerId,
        name: layer.title || layer.name,
        workspace: workspace,
        layerName: layerName,
        datasourceId: datasourceId,
        providerType: 'geoserver',
        serviceType: serviceType.toLowerCase(),
        visible: true,
        opacity: 1,
        extent: layer.minx != null ? {
          minx: layer.minx,
          miny: layer.miny,
          maxx: layer.maxx,
          maxy: layer.maxy
        } : null
      }
      
      layers.value.push(newLayer as any)
      
      // Add the layer to the Leaflet map if using Leaflet engine
      if (currentEngineType.value === 'geoserver-leaflet' && leafletMapRef.value) {
        const success = leafletMapRef.value.addWmsLayer?.({
          id: newLayerId,
          name: layer.title || layer.name,
          workspace: workspace,
          layerName: layerName,
          datasourceId: datasourceId,
          visible: true,
          opacity: 1
        })
        
        if (success) {
          console.log(`[${namespace}] Layer ${layer.name} added to Leaflet map`)
        } else {
          console.warn(`[${namespace}] Failed to add layer ${layer.name} to Leaflet map`)
        }
      }
      
      ElMessage.success(`已添加图层: ${newLayer.name}`)
    }
  } catch (error) {
    console.error(`[${namespace}] Error adding layers from browser:`, error)
    ElMessage.error('添加图层失败')
  }
}

// Switch basemap with feedback and automatic fallback to OSM on failure
const switchBasemap = async (basemapId: string) => {
  try {
    console.log(`[${namespace}] Switching basemap to: ${basemapId}, engine: ${currentEngineType.value}`)
    
    // Handle Leaflet engine mode
    if (currentEngineType.value === 'geoserver-leaflet') {
      if (!leafletMapRef.value) {
        ElMessage.error('Leaflet地图未初始化')
        return
      }
      
      // Map ArcGIS basemap IDs to Leaflet basemap IDs
      const arcgisToLeafletMapping: Record<string, string> = {
        'osm': 'osm',
        'satellite': 'satellite',
        'topo-vector': 'terrain',
        'dark-gray-vector': 'dark',
        'gray-vector': 'light',
        'streets-vector': 'osm'
      }
      
      const leafletBasemapId = arcgisToLeafletMapping[basemapId] || 'osm'
      console.log(`[${namespace}] Mapped to Leaflet basemap: ${leafletBasemapId}`)
      
      leafletMapRef.value.switchBasemap(leafletBasemapId)
      currentBasemap.value = basemapId
      
      // Save preference
      const tenantId = localStorage.getItem('tenantId') || '1'
      const cachedBasemapKey = `basemap_preference_${tenantId}`
      localStorage.setItem(cachedBasemapKey, basemapId)
      return
    }
    
    // Handle ArcGIS engine mode
    if (!map) {
      ElMessage.error('地图未初始化，无法切换底图')
      return
    }

    // Valid ArcGIS basemap IDs - no mapping needed, use directly
    const validBasemaps = ['osm', 'satellite', 'topo-vector', 'dark-gray-vector', 'gray-vector', 'streets-vector', 'hybrid']
    
    if (!validBasemaps.includes(basemapId)) {
      console.warn(`[${namespace}] Unknown basemap ID: ${basemapId}, falling back to osm`)
      basemapId = 'osm'
    }

    console.log(`[${namespace}] Setting ArcGIS basemap: ${basemapId}`)

    // Set the basemap
    map.basemap = basemapId
    currentBasemap.value = basemapId

    // Verify basemap loaded successfully
    if (mapView) {
      await new Promise((resolve) => setTimeout(resolve, 1500))

      const basemapLayers = map.basemap?.baseLayers
      if (basemapLayers && basemapLayers.length > 0) {
        const failedLayer = basemapLayers.find((layer: any) => {
          return layer.loadStatus === 'failed' || layer.loadError
        })

        if (failedLayer) {
          console.warn(`[${namespace}] Basemap ${basemapId} failed to load, falling back to OSM`)
          ElMessage.warning('底图加载失败，自动切换为 OpenStreetMap')
          map.basemap = 'osm'
          currentBasemap.value = 'osm'
          return
        }
      }
    }

    // Find label for success message
    const basemapOption = basemapOptions.value.find(b => b.type === basemapId)
    const label = basemapOption?.label || basemapId
    ElMessage.success(`底图已切换为 ${label}`)

    // Save preference
    const tenantId = localStorage.getItem('tenantId') || '1'
    const cachedBasemapKey = `basemap_preference_${tenantId}`
    localStorage.setItem(cachedBasemapKey, basemapId)
  } catch (error: any) {
    console.error(`[${namespace}] Error switching basemap:`, error)
    ElMessage.error('切换底图失败，尝试使用 OpenStreetMap')
    // Fallback to OSM on any error
    if (map) {
      map.basemap = 'osm'
      currentBasemap.value = 'osm'
    }
  }
}

// Load all layers from Layer Management (图层管理)
const _loadAllLayersFromLayerManagement = async () => {
  try {
    // Support multi-tenancy per system requirements
    const tenantId = localStorage.getItem('tenantId') || '1'
    console.log(`[${namespace}] Loading all layers from Layer Management for tenant ${tenantId}...`)

    // Get all layers without filtering by datasource - this is the key change
    // to ensure 图层控制 gets layers from 图层管理 instead of datasource
    let res
    try {
      res = await getLayerList()
      console.log(`[${namespace}] Layer management API response:`, res)
    } catch (apiError) {
      console.error(`[${namespace}] API error when loading layers from Layer Management:`, apiError)
      ElMessage.warning('加载图层列表遇到问题，将使用演示数据')

      // Create demo layers as fallback
      layers.value = [
        {
          id: 1,
          name: '示例点图层',
          type: 'FeatureLayer',
          url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/World_Cities/FeatureServer/0',
          visible: true
        },
        {
          id: 2,
          name: '示例线图层',
          type: 'FeatureLayer',
          url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_Freeway_System/FeatureServer/0',
          visible: true
        },
        {
          id: 3,
          name: '示例面图层',
          type: 'FeatureLayer',
          url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_States_Generalized/FeatureServer/0',
          visible: true
        }
      ]

      // Add demo layers to map
      if (map && mapView) {
        // Add in reverse so the smallest order ends up on top
        ;[...layers.value].reverse().forEach((layer) => addLayerToMap(layer))
        // Ensure correct stacking after bulk add
        enforceLayerOrder()
      }
      return
    }

    // Process the response according to various possible response formats
    let layerData: any[] = []
    if (res) {
      if ('data' in res) {
        if (Array.isArray(res.data)) {
          layerData = res.data
        } else if (
          res.data &&
          typeof res.data === 'object' &&
          'list' in res.data &&
          Array.isArray(res.data.list)
        ) {
          layerData = res.data.list
        }
      } else if ('list' in res && Array.isArray(res.list)) {
        layerData = res.list
      } else if (Array.isArray(res)) {
        layerData = res
      }
    }

    console.log(
      `[${namespace}] Loaded ${layerData.length} layers from Layer Management for tenant ${tenantId}`
    )

    // Update the layers array with all available layers
    if (layerData.length > 0) {
      // Format layers correctly ensuring they have the right properties
      layers.value = layerData.map((layer) => ({
        id: Number(layer.id || 0),
        name: typeof layer.name === 'string' && layer.name ? layer.name : 'Unnamed Layer',
        type: String(layer.type || 'FeatureLayer'), // Default to FeatureLayer if not specified
        visible: typeof layer.visible === 'boolean' ? layer.visible : true,
        opacity: Number(layer.opacity || 1),
        url: layer.url || ''
      }))

      // Make the layers tab visible to show the newly loaded layers
      if (!activeCollapses.value.includes('layers')) {
        activeCollapses.value = [...activeCollapses.value, 'layers']
      }

      console.log(
        `[${namespace}] Successfully loaded ${layers.value.length} layers from Layer Management`
      )

      // First add all layers to the map regardless of visibility
      if (map && mapView) {
        console.log(`[${namespace}] Adding all layers to map...`)
        // Create all layer instances first (but potentially hidden)
        layers.value.forEach((layer) => {
          // First remove any existing layer with same ID
          const key = String(layer.id)
          if (layerInstanceMap.has(key)) {
            const existingLayer = layerInstanceMap.get(key)
            if (existingLayer) {
              try {
                map.remove(existingLayer)
              } catch (e) {
                console.warn(`[${namespace}] Error removing existing layer:`, e)
              }
            }
          }
          // Then add the layer to the map
          addLayerToMap(layer)
        })
      }
    } else {
      console.warn(`[${namespace}] No layers found in Layer Management, creating demo layers`)
      // Create demo layers when none are found
      layers.value = [
        {
          id: 1,
          name: '示例点图层',
          type: 'FeatureLayer',
          url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/World_Cities/FeatureServer/0',
          visible: true
        },
        {
          id: 2,
          name: '示例线图层',
          type: 'FeatureLayer',
          url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_Freeway_System/FeatureServer/0',
          visible: true
        },
        {
          id: 3,
          name: '示例面图层',
          type: 'FeatureLayer',
          url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_States_Generalized/FeatureServer/0',
          visible: true
        }
      ]

      // Add demo layers to map
      if (map && mapView) {
        layers.value.forEach((layer) => addLayerToMap(layer))
        enforceLayerOrder()
      }
    }
  } catch (error) {
    console.error(`[${namespace}] Failed to load layers from Layer Management:`, error)
    // Create demo layers on error
    layers.value = [
      {
        id: 1,
        name: '示例点图层',
        type: 'FeatureLayer',
        url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/World_Cities/FeatureServer/0',
        visible: true
      },
      {
        id: 2,
        name: '示例线图层',
        type: 'FeatureLayer',
        url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_Freeway_System/FeatureServer/0',
        visible: true
      },
      {
        id: 3,
        name: '示例面图层',
        type: 'FeatureLayer',
        url: 'https://services.arcgis.com/P3ePLMYs2RVChkJx/arcgis/rest/services/USA_States_Generalized/FeatureServer/0',
        visible: true
      }
    ]

    // Add demo layers to map
    if (map && mapView) {
      // Add in reverse so the smallest order ends up on top
      ;[...layers.value].reverse().forEach((layer) => addLayerToMap(layer))
    }
  }
}

const loadLayers = async () => {
  try {
    if (!mapView) {
      console.warn(`[${namespace}] Map view not ready, loading layers delayed`)
      return
    }
    console.log(`[${namespace}] Loading layers from API...`)
    let res
    try {
      // Add tenant header for multi-tenancy support
      const tenantId = localStorage.getItem('tenantId') || '1'
      console.log(`[${namespace}] Loading layers for tenant ${tenantId}...`)

      // Add query parameters to filter by active datasource if available
      let params = {}
      if (activeDatasourceId.value) {
        params = { datasourceId: activeDatasourceId.value }
        console.log(`[${namespace}] Filtering layers by datasource ID: ${activeDatasourceId.value}`)
      }

      res = await getLayerList(params)
      console.log(`[${namespace}] Layer API response for tenant ${tenantId}:`, res)
    } catch (apiError) {
      console.error(`[${namespace}] API error when loading layers:`, apiError)
      ElMessage.warning(`加载图层列表遇到问题，将使用演示数据`)
      addDemoLayer()
      return
    }
    // Handle different response structures with improved multi-tenancy support
    let layerData: any[] = []
    if (res) {
      // Get the current tenant ID for multi-tenancy support
      const tenantId = localStorage.getItem('tenantId') || '1'
      console.log(`[${namespace}] Processing layer data for tenant ${tenantId}`)

      if ('data' in res) {
        if (Array.isArray(res.data)) {
          layerData = res.data
        } else if (
          res.data &&
          typeof res.data === 'object' &&
          'list' in res.data &&
          Array.isArray(res.data.list)
        ) {
          layerData = res.data.list
        }
      } else if ('list' in res && Array.isArray(res.list)) {
        layerData = res.list
      } else if (Array.isArray(res)) {
        layerData = res
      }

      // Log the number of layers found
      console.log(`[${namespace}] Found ${layerData.length} layers for tenant ${tenantId}`)

      // If no layers found, add demo layers for better user experience
      if (layerData.length === 0) {
        console.warn(`[${namespace}] No layers found, adding demo layers`)
        addDemoLayer()
        return
      }
    }
    if (layerData.length > 0) {
      layers.value = layerData.map((layer: any) => ({
        ...layer,
        id: Number(layer.id || 0),
        name: typeof layer.name === 'string' && layer.name ? layer.name : 'Unnamed Layer',
        type: String(layer.type || 'FeatureLayer'),
        visible: typeof layer.visible === 'boolean' ? layer.visible : true,
        opacity: Number(layer.opacity || 1),
        url: layer.url || '',
        order: typeof (layer as any).order === 'number' ? (layer as any).order : undefined
      }))

      // Sort by display order ascending; undefined orders go last
      layers.value.sort((a: any, b: any) => {
        const ao = typeof a.order === 'number' ? a.order : Number.POSITIVE_INFINITY
        const bo = typeof b.order === 'number' ? b.order : Number.POSITIVE_INFINITY
        return ao - bo
      })

      // Clear existing map layers and re-add in sorted order to respect display order
      if (map && map.layers) {
        try {
          map.removeAll()
        } catch (e) {
          /* ignore */
        }
      }

      // Add in reverse so the smallest order (first in ascending) is added last and appears on top
      ;[...layers.value].reverse().forEach((layer) => {
        if (layer.visible) {
          addLayerToMap(layer)
        }
      })
      // Enforce final stacking after a batch add
      enforceLayerOrder()
    } else {
      addDemoLayer()
    }
  } catch (error) {
    console.error(`[${namespace}] Error loading layers:`, error)
    ElMessage.error(`加载图层失败`)
    addDemoLayer()
  }
}

const loadDatasources = async () => {
  try {
    const tenantId = localStorage.getItem('tenantId') || '1'
    console.log(`[${namespace}] Loading datasources from API for tenant ${tenantId}...`)
    let res
    try {
      res = await getDatasourceList()
      console.log(`[${namespace}] Datasource API response:`, res)
    } catch (apiError) {
      console.error(`[${namespace}] API error when loading datasources:`, apiError)
      ElMessage.warning(`加载数据源列表遇到问题，将使用演示数据`)
      addDemoDatasource()
      return
    }

    // Handle different response structures
    let datasourceData: any[] = []
    if (res && typeof res === 'object') {
      if ('data' in res) {
        if (Array.isArray(res.data)) {
          // Structure: { data: [...datasources] }
          datasourceData = res.data
        } else if (
          res.data &&
          typeof res.data === 'object' &&
          'list' in res.data &&
          Array.isArray(res.data.list)
        ) {
          // Structure: { data: { list: [...datasources] } }
          datasourceData = res.data.list
        }
      } else if ('list' in res && Array.isArray(res.list)) {
        // Structure: { list: [...datasources] }
        datasourceData = res.list
      } else if (Array.isArray(res)) {
        // Structure: [...datasources]
        datasourceData = res
      }
    }

    if (datasourceData.length > 0) {
      console.log(`[${namespace}] Found ${datasourceData.length} datasources in response`)

      // Transform datasource data to ensure consistent structure
      datasources.value = datasourceData.map((datasource: any) => ({
        ...datasource,
        id: Number(datasource.id || 0),
        name: String(datasource.name || 'Unnamed Datasource'),
        type: String(datasource.type || 'FeatureDatasource'),
        visible: datasource.visible ?? true,
        opacity: Number(datasource.opacity || 1),
        url: datasource.url || ''
      }))

      console.log(`[${namespace}] Datasources processed:`, datasources.value)

      // Add visible datasources to map
      datasources.value.forEach((datasource) => {
        if (datasource.visible) {
          console.log(`[${namespace}] Adding visible datasource to map:`, datasource.name)
          addDatasourceToMap(datasource)
        }
      })
    } else {
      console.warn(`[${namespace}] No datasources found in API response, adding demo datasource`)
      addDemoDatasource()
    }
  } catch (error) {
    console.error(`[${namespace}] Error loading datasources:`, error)
    ElMessage.error(`加载数据源失败`)
    addDemoDatasource()
  }
}

// Define the loadingTimeoutId variable
let loadingTimeoutId: number | null = null

onMounted(async () => {
  console.log('[onMounted] Starting WebGIS map initialization...')
  try {
    // 1. First, load default map setting to determine initial state
    let defaultSetting: any = null
    try {
      const resp = await MapApi.getDefaultMapSetting()
      // Robustly unwrap data from response
      defaultSetting = (resp as any)?.data?.data || (resp as any)?.data || resp
      
      if (defaultSetting && (defaultSetting.id || defaultSetting.centerLongitude != null)) {
        console.group('[onMounted] Default Map Setting Application')
        console.log('Raw default setting:', defaultSetting)
        
        // Normalize engine type immediately
        const normalizedEngine = normalizeEngineType(defaultSetting.engineType)
        console.log(`Normalizing engine: "${defaultSetting.engineType}" -> "${normalizedEngine}"`)
        currentEngineType.value = normalizedEngine
        
        // Pre-fill coordinates for the active engine
        if (normalizedEngine === 'geoserver-leaflet') {
          leafletCenterLongitude.value = Number(defaultSetting.centerLongitude)
          leafletCenterLatitude.value = Number(defaultSetting.centerLatitude)
          leafletZoomLevel.value = Number(defaultSetting.zoomLevel)
          mapReady.value = true
          loading.value = false
          console.log('Leaflet refs pre-filled:', { lon: leafletCenterLongitude.value, lat: leafletCenterLatitude.value, zoom: leafletZoomLevel.value })
        }
        console.groupEnd()
      }
    } catch (e) {
      console.warn('[onMounted] Failed to pre-fetch default map setting', e)
    }

    // 2. Load ArcGIS CSS & JS - SKIP if using Leaflet engine to avoid conflicts
    // ArcGIS JS API can interfere with Leaflet's internal GridLayer tile system
    if (currentEngineType.value === 'geoserver-leaflet') {
      console.log('[onMounted] Skipping ArcGIS initialization - using Leaflet engine')
      // For Leaflet mode, just load datasources and layers
      try {
        await loadDatasources()
        console.log('[MapView] Datasources loaded for Leaflet')
        await loadLayers()
        console.log('[MapView] Layers loaded for Leaflet')
        // Apply default setting to Leaflet if available
        if (defaultSetting) {
          await loadDefaultMapSetting(defaultSetting)
        }
      } catch (e) {
        console.error('[onMounted] Leaflet mode initialization error:', e)
      }
      return // Skip ArcGIS initialization entirely
    }

    console.log('[onMounted] 2. Loading ArcGIS resources...')
    loadingTimeoutId = window.setTimeout(() => {
      if (loading.value) {
        loadingProgress.value = 30
        loadingMessage.value = '加载时间较长，请耐心等待...'
      }
    }, 5000)

    try {
      // 1. Load ArcGIS CSS (singleton)
      await loadArcGISCss()
      cssLoaded.value = true
      console.log('[onMounted] 1. ArcGIS CSS loaded successfully')
      loadingProgress.value = 20

      // 2. Load ArcGIS JS API (singleton)
      console.log('[onMounted] 2. Loading ArcGIS JS API...')
      loadingMessage.value = '加载ArcGIS JS API...'
      await loadArcGISApi()
      apiLoaded.value = true
      console.log('[onMounted] 2. ArcGIS JS API loaded successfully')

      // 3. Install request interceptor to proxy GeoServer requests in dev
      try {
        const [esriConfig] = await loadModulePromise(['esri/config'])
        if (import.meta.env.DEV && esriConfig?.request?.interceptors) {
          // prevent duplicate installations
          const tag = '__geoserver_proxy_interceptor_installed__'
          if (!(esriConfig as any)[tag]) {
            esriConfig.request.interceptors.push({
              before(params: any) {
                try {
                  const base = window.location?.origin || 'http://localhost'
                  const u = new URL(params.url, base)
                  if (
                    u.hostname === '39.106.149.110' &&
                    u.port === '8080' &&
                    u.pathname.startsWith('/geoserver')
                  ) {
                    params.url = `${u.pathname}${u.search || ''}`
                  }
                } catch {}
              }
            })
            ;(esriConfig as any)[tag] = true
            console.log('[webgis] Installed GeoServer request interceptor for dev proxy')
          }
        }
      } catch (e) {
        console.warn('[webgis] Failed to install esri request interceptor:', e)
      }

      // 4. Initialize the map
      console.log('[onMounted] 4. Initializing map...')
      await initMap(defaultSetting)

      // 5. Finalize by applying default settings (using pre-fetched data)
      // This will handle engine-specific logic, basemap switching, and final view positioning
      if (defaultSetting) {
        await loadDefaultMapSetting(defaultSetting)
      } else {
        // Fallback to fetch if not pre-fetched (unlikely but safe)
        await loadDefaultMapSetting()
      }
    } catch (error) {
      console.error(`[${namespace}] Initialization error:`, error)
      ElMessage.error('加载地图组件失败，请刷新页面重试')
      loading.value = false
      errorOccurred.value = true
    }
  } catch (error) {
    console.error(`[${namespace}] Initialization error:`, error)
    ElMessage.error('加载地图组件失败，请刷新页面重试')
    loading.value = false
    errorOccurred.value = true
  }
})

// Clean up resources when component is unmounted
onBeforeUnmount(() => {
  console.log(`[${namespace}] Component unmounting, cleaning up resources...`)

  if (loadingTimeoutId) {
    clearTimeout(loadingTimeoutId)
  }

  if (mapView) {
    try {
      mapView.destroy()
    } catch (e) {
      console.error(`[${namespace}] Error destroying mapView:`, e)
    }
  }

  if (map) {
    try {
      map.destroy()
    } catch (e) {
      console.error(`[${namespace}] Error destroying map:`, e)
    }
  }

  map = null
  mapView = null
})

// Removed deprecated loadModules; initialization handled by initMap()

// Remove the duplicate local loadArcGISCss function
// const loadArcGISCss = (): Promise<void> => {
//   // ...
// };

// Define function to refresh map layers
const refreshLayers = async () => {
  try {
    console.log(`[${namespace}] Refreshing map layers...`)
    // Clear any existing layers if the map view exists
    if (mapView && mapView.map) {
      // Use existing loadLayers function to reload all layers
      await loadLayers()
      console.log(`[${namespace}] Map layers refreshed successfully`)
    } else {
      console.warn(`[${namespace}] Cannot refresh layers: Map or MapView not initialized`)
    }
  } catch (error) {
    console.error(`[${namespace}] Error refreshing layers:`, error)
    ElMessage.error(`刷新图层失败：${error instanceof Error ? error.message : String(error)}`)
  }
}

// Define function to refresh data sources
const refreshDatasources = async () => {
  try {
    console.log(`[${namespace}] Refreshing data sources...`)
    // Use existing loadDatasources function to reload all data sources
    await loadDatasources()
    console.log(`[${namespace}] Data sources refreshed successfully`)
  } catch (error) {
    console.error(`[${namespace}] Error refreshing data sources:`, error)
    ElMessage.error(`刷新数据源失败：${error instanceof Error ? error.message : String(error)}`)
  }
}

// Define refresh function that updates both layers and datasources
const refresh = () => {
  try {
    console.log('Refreshing WebGIS map components')
    refreshLayers()
    refreshDatasources()
  } catch (error) {
    console.error('Error during map refresh:', error)
  }
}

// Toggle feature identify tool
const toggleFeatureIdentify = () => {
  console.log(`[${namespace}] Toggling feature identify tool`)
  featureIdentifyActive.value = !featureIdentifyActive.value

  // Find and interact with the FeatureIdentifyWidget component
  // to keep UI state consistent
  const featureIdentifyWidget = document.querySelector('.feature-identify-widget')
  if (featureIdentifyWidget) {
    // Find the el-switch inside the component and toggle it
    const identifySwitch = featureIdentifyWidget.querySelector(
      'input[type="checkbox"]'
    ) as HTMLInputElement | null
    if (identifySwitch && identifySwitch.checked !== featureIdentifyActive.value) {
      // Simulate a click on the switch
      identifySwitch.click()
    }
  } else {
    console.warn(`[${namespace}] Could not find feature identify widget element`)
    // Toggle the side panel if it's not open
    if (!sidePanelOpen.value) {
      sidePanelOpen.value = true
      // Ensure the collapse panel for feature identify is open
      if (!activeCollapses.value.includes('featureIdentify')) {
        activeCollapses.value.push('featureIdentify')
      }
    }
  }
}

// Handle vector data filter events
const handleFilterApplied = (filterData) => {
  try {
    console.log(`[${namespace}] Filter applied:`, filterData)
    const layerName = layers.value.find((l) => l.id === filterData.layerId)?.name || '未知图层'
    ElMessage.success(`已筛选图层 "${layerName}", 共找到 ${filterData.filteredCount} 个要素`)

    // Support multi-tenancy by preserving tenant context
    const tenantId = localStorage.getItem('tenantId') || '1'
    console.log(`[${namespace}] Filter applied for tenant ${tenantId}`)
  } catch (error) {
    console.error(`[${namespace}] Error handling filter application:`, error)
  }
}

const handleFilterCleared = (filterData) => {
  try {
    console.log(`[${namespace}] Filter cleared:`, filterData)
    const layerName = layers.value.find((l) => l.id === filterData.layerId)?.name || '未知图层'
    ElMessage.success(`已清除图层 "${layerName}" 的筛选条件`)

    // Support multi-tenancy by preserving tenant context
    const tenantId = localStorage.getItem('tenantId') || '1'
    console.log(`[${namespace}] Filter cleared for tenant ${tenantId}`)
  } catch (error) {
    console.error(`[${namespace}] Error handling filter clearing:`, error)
  }
}

// Phase 5: Geocoding locate handler
const handleGeocodeLocate = async (location: any) => {
  try {
    console.log('[Phase5] Geocode locate:', location)
    const lon = Number(location?.longitude)
    const lat = Number(location?.latitude)
    const zoom = Number(location?.zoom || 15)

    if (!Number.isFinite(lon) || !Number.isFinite(lat)) {
      console.warn('[Phase5] Invalid geocode location:', location)
      return
    }

    // Leaflet engine: mapView is null, so we must drive Leaflet directly
    if (currentEngineType.value === 'geoserver-leaflet') {
      leafletCenterLongitude.value = lon
      leafletCenterLatitude.value = lat
      leafletZoomLevel.value = Number.isFinite(zoom) ? zoom : 15

      const cfg = { centerLongitude: lon, centerLatitude: lat, zoomLevel: leafletZoomLevel.value }
      if (!leafletMapReady.value) {
        pendingLeafletViewConfig.value = cfg
        return
      }
      applyLeafletViewFromConfig(cfg)
      return
    }

    // ArcGIS engine
    if (!mapView) return

    const [Point] = await loadModulePromise(['esri/geometry/Point'])
    const point = new Point({
      longitude: lon,
      latitude: lat
    })

    await mapView.goTo({
      target: point,
      zoom: Number.isFinite(zoom) ? zoom : 15
    })
  } catch (error) {
    console.error('[Phase5] Geocode locate error:', error)
  }
}

// Phase 6: Layer style change handler
const handleStyleChanged = (layerId: number, style: any) => {
  console.log(`[Phase6] Style changed for layer ${layerId}:`, style)
  // Style is already applied to the Leaflet layer by the component
  // Optionally save to backend or localStorage
}

// Phase 6: Time slider change handler
const handleTimeChanged = (layerId: number, time: Date) => {
  console.log(`[Phase6] Time changed for layer ${layerId}:`, time.toISOString())
  // Time parameter is already applied to WMS layer by the component
}

// Load default map setting when map is ready
const loadDefaultMapSetting = async (preFetchedSetting?: any) => {
  // Check readiness based on engine type
  const isLeaflet = currentEngineType.value === 'geoserver-leaflet'
  const isReady = isLeaflet ? leafletMapReady.value : (mapReady.value && map && mapView)

  if (!isReady) {
    console.log(`[${namespace}] Map engine "${currentEngineType.value}" not ready yet, waiting...`)
    // Wait and retry
    setTimeout(() => loadDefaultMapSetting(preFetchedSetting), 1000)
    return
  }

  try {
    let mapSetting = preFetchedSetting
    if (!mapSetting) {
      const response = await MapApi.getDefaultMapSetting()
      mapSetting = (response as any)?.data?.data || (response as any)?.data || response
    }

    if (mapSetting && (mapSetting.centerLongitude != null || mapSetting.name)) {
      console.log(`[${namespace}] Finalizing default map setting application:`, mapSetting.name)
      
      // Sync engine if it changed mid-load
      const targetEngine = normalizeEngineType(mapSetting.engineType)
      if (targetEngine !== currentEngineType.value) {
        currentEngineType.value = targetEngine
      }

      // Normalized numeric values
      const lon = Number(mapSetting.centerLongitude)
      const lat = Number(mapSetting.centerLatitude)
      const zoom = Number(mapSetting.zoomLevel)

      if (!isNaN(lon) && !isNaN(lat)) {
        const normalized = { ...mapSetting, centerLongitude: lon, centerLatitude: lat, zoomLevel: !isNaN(zoom) ? zoom : undefined }
        
        // Execute positioning with a definitive delay to ensure all layers/components are stable
        setTimeout(() => {
          handleApplyMapConfig(normalized)
          console.log(`[${namespace}] Default view applied to ${currentEngineType.value}`)
        }, 800)
      }
    }
  } catch (error) {
    console.error(`[${namespace}] Error in loadDefaultMapSetting:`, error)
  }
}

// --- Test-only hook for Playwright: expose current layer stack ---
try {
  const isProd =
    (import.meta as any)?.env?.MODE === 'prod' || (import.meta as any)?.env?.PROD === true
  if (!isProd && typeof window !== 'undefined') {
    const ensureNs = () => {
      ;(window as any).__webgis = (window as any).__webgis || {}
      return (window as any).__webgis
    }
    const ns = ensureNs()
    ns.getLayerStack = () => {
      try {
        if (!map || !map.layers) return []
        const isRasterType = (t: string) => {
          const lt = (t || '').toLowerCase()
          return (
            lt.includes('imagery') ||
            lt.includes('imagery-tile') ||
            lt.includes('tilelayer') ||
            lt === 'tile' ||
            lt.includes('tile-layer') ||
            lt.includes('mapimagelayer') ||
            lt === 'mapimage' ||
            lt.includes('map-image') ||
            lt.includes('wms') ||
            lt.includes('wmts') ||
            lt.includes('webtile') ||
            lt.includes('web-tile') ||
            lt.includes('raster')
          )
        }
        const arr = map.layers.toArray().map((inst: any, i: number) => {
          const t = (inst?.type || inst?.declaredClass || '').toString().toLowerCase()
          const group = isRasterType(t) ? 0 : 1
          const backendOrder =
            layers.value.find((l) => String(l.id) === String(inst?.databaseId))?.order ??
            Number.POSITIVE_INFINITY
          return { index: i, id: inst?.databaseId ?? inst?.id ?? i, type: t, group, backendOrder }
        })
        return arr
      } catch (e) {
        console.warn('[webgis] getLayerStack failed', e)
        return []
      }
    }
  }
} catch {}

// Expose methods for external use - consolidated to avoid duplicates
defineExpose({
  refresh,
  refreshLayers,
  refreshDatasources,
  getMap: () => map,
  getMapView: () => mapView,
  zoomTo,
  zoomIn,
  zoomOut,
  toggleLayerVisibility,
  showLayerSettings,
  applyLayerSettings,
  switchBasemap,
  homeExtent,
  printMap,
  toggleFeatureIdentify,
  handleFilterApplied,
  handleFilterCleared,
  mapView,
  map,
  loading,
  cssLoaded,
  apiLoaded
})
</script>

<style scoped>
@import './style.scss';

.engine-leaflet-hidden {
  visibility: hidden;
  position: absolute;
  z-index: -1;
  pointer-events: none;
}
</style>
