<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Delete, Location, Select as SelectIcon } from '@element-plus/icons-vue'
import type { Map as LeafletMap, FeatureGroup, LatLng } from 'leaflet'
import L from 'leaflet'
import 'leaflet-draw'
import request from '@/config/axios'

interface Props {
  map: LeafletMap | null
  mapReady: boolean
  layers: any[]
  datasources: any[]
}

interface QueryResult {
  id: string | number
  properties: Record<string, any>
  geometry: any
}

const props = defineProps<Props>()

const emit = defineEmits<{
  (e: 'query-complete', results: QueryResult[]): void
  (e: 'result-selected', result: QueryResult): void
}>()

// State
const isActive = ref(false)
const isDrawing = ref(false)
const loading = ref(false)
const showPanel = ref(false)

// Query parameters
const selectedDatasourceId = ref<number | null>(null)
const selectedLayerName = ref<string>('')
const spatialOperator = ref<string>('INTERSECTS')
const bufferDistance = ref<number>(100)
const drawnGeometry = ref<any>(null)
const maxFeatures = ref<number>(1000)

// Results
const queryResults = ref<QueryResult[]>([])
const resultLayer = ref<L.GeoJSON | null>(null)

// Drawing state
let drawnItems: FeatureGroup | null = null
let activeHandler: any = null

// Spatial operators
const spatialOperators = [
  { value: 'INTERSECTS', label: '相交 (Intersects)' },
  { value: 'WITHIN', label: '包含于 (Within)' },
  { value: 'CONTAINS', label: '包含 (Contains)' },
  { value: 'DWITHIN', label: '缓冲区 (Buffer)' }
]

// Drawing tools
const drawTools = [
  { key: 'polygon', label: '绘制多边形', icon: 'polygon' },
  { key: 'rectangle', label: '绘制矩形', icon: 'rectangle' },
  { key: 'circle', label: '绘制圆', icon: 'circle' }
]

// Get available layers from selected datasource - accept all layer types for GeoServer
const availableLayers = computed(() => {
  if (!selectedDatasourceId.value) return []
  console.log('[SpatialQuery] Looking for layers with datasourceId:', selectedDatasourceId.value)
  console.log('[SpatialQuery] All layers:', props.layers)
  // Filter layers that belong to the selected datasource
  const filtered = props.layers.filter(layer => layer.datasourceId === selectedDatasourceId.value)
  console.log('[SpatialQuery] Filtered layers:', filtered)
  return filtered
})

// GeoServer datasources only - accept various type formats
const geoserverDatasources = computed(() => {
  console.log('[SpatialQuery] All datasources:', props.datasources)
  const filtered = props.datasources.filter(ds => {
    const dsType = (ds.type || '').toLowerCase()
    return dsType === 'geoserver' || dsType.includes('geoserver') || dsType === 'wms' || dsType === 'wfs'
  })
  console.log('[SpatialQuery] GeoServer datasources:', filtered)
  return filtered
})

// Toggle panel visibility
const togglePanel = () => {
  showPanel.value = !showPanel.value
  if (showPanel.value) {
    initDrawing()
  } else {
    cleanup()
  }
}

// Initialize drawing layer
const initDrawing = () => {
  if (!props.map) {
    console.warn('[SpatialQuery] Map not available')
    return
  }

  // Create feature group for drawn items
  if (!drawnItems) {
    drawnItems = new L.FeatureGroup()
    props.map.addLayer(drawnItems)
  }

  // Create result layer if not exists
  if (!resultLayer.value) {
    resultLayer.value = L.geoJSON(undefined, {
      style: {
        color: '#ff7800',
        weight: 2,
        fillOpacity: 0.3
      },
      pointToLayer: (feature, latlng) => {
        return L.circleMarker(latlng, {
          radius: 6,
          fillColor: '#ff7800',
          color: '#fff',
          weight: 1,
          opacity: 1,
          fillOpacity: 0.8
        })
      },
      onEachFeature: (feature, layer) => {
        if (feature.properties) {
          const popupContent = Object.entries(feature.properties)
            .map(([key, value]) => `<strong>${key}:</strong> ${value}`)
            .join('<br>')
          layer.bindPopup(popupContent)
        }
      }
    })
    props.map.addLayer(resultLayer.value)
  }

  // Listen for draw events
  props.map.on(L.Draw.Event.CREATED, handleDrawCreated)

  isActive.value = true
}

// Handle draw created event
const handleDrawCreated = (e: any) => {
  const layer = e.layer
  const type = e.layerType

  // Clear previous drawing
  if (drawnItems) {
    drawnItems.clearLayers()
  }
  drawnItems?.addLayer(layer)

  // Convert to GeoJSON
  let geometry: any = null
  if (type === 'circle') {
    // Circle needs special handling - convert to polygon
    const center = layer.getLatLng()
    const radius = layer.getRadius()
    geometry = circleToPolygon(center, radius, 64)
  } else {
    geometry = layer.toGeoJSON().geometry
  }

  drawnGeometry.value = geometry
  isDrawing.value = false
  
  ElMessage.success('几何体已绘制，点击"执行查询"开始空间查询')
}

// Convert circle to polygon (approximation)
const circleToPolygon = (center: LatLng, radius: number, numPoints: number = 64) => {
  const coordinates: number[][] = []
  for (let i = 0; i <= numPoints; i++) {
    const angle = (i / numPoints) * 2 * Math.PI
    const dx = radius * Math.cos(angle)
    const dy = radius * Math.sin(angle)
    // Approximate conversion from meters to degrees
    const lat = center.lat + (dy / 111320)
    const lng = center.lng + (dx / (111320 * Math.cos(center.lat * Math.PI / 180)))
    coordinates.push([lng, lat])
  }
  return {
    type: 'Polygon',
    coordinates: [coordinates]
  }
}

// Start drawing
const startDrawing = (toolType: string) => {
  if (!props.map) return

  // Cancel any active drawing
  cancelDrawing()

  isDrawing.value = true

  // Start the appropriate draw handler
  const drawOptions: any = {
    shapeOptions: {
      color: '#3388ff',
      weight: 2,
      fillOpacity: 0.2
    }
  }

  switch (toolType) {
    case 'polygon':
      activeHandler = new (L.Draw as any).Polygon(props.map, drawOptions)
      break
    case 'rectangle':
      activeHandler = new (L.Draw as any).Rectangle(props.map, drawOptions)
      break
    case 'circle':
      activeHandler = new (L.Draw as any).Circle(props.map, drawOptions)
      break
  }

  if (activeHandler) {
    activeHandler.enable()
  }
}

// Cancel drawing
const cancelDrawing = () => {
  if (activeHandler) {
    activeHandler.disable()
    activeHandler = null
  }
  isDrawing.value = false
}

// Clear drawing
const clearDrawing = () => {
  cancelDrawing()
  if (drawnItems) {
    drawnItems.clearLayers()
  }
  drawnGeometry.value = null
}

// Clear results
const clearResults = () => {
  queryResults.value = []
  if (resultLayer.value) {
    resultLayer.value.clearLayers()
  }
}

// Get tenant ID from localStorage
const getTenantId = () => {
  return localStorage.getItem('tenantId') || '1'
}

// Execute spatial query
const executeQuery = async () => {
  if (!selectedDatasourceId.value) {
    ElMessage.warning('请选择数据源')
    return
  }
  if (!selectedLayerName.value) {
    ElMessage.warning('请选择图层')
    return
  }
  if (!drawnGeometry.value) {
    ElMessage.warning('请先绘制查询几何体')
    return
  }

  loading.value = true
  clearResults()

  try {
    const tenantId = getTenantId()
    const requestBody = {
      datasourceId: selectedDatasourceId.value,
      typeName: selectedLayerName.value,
      spatialOperator: spatialOperator.value,
      geometry: JSON.stringify(drawnGeometry.value),
      geometryFormat: 'geojson',
      bufferDistance: spatialOperator.value === 'DWITHIN' ? bufferDistance.value : null,
      maxFeatures: maxFeatures.value
    }

    console.log('[SpatialQuery] Executing query:', requestBody)

    const response = await request.post({
      url: `/webgis/geoserver/spatial-query?tenant-id=${tenantId}`,
      data: requestBody
    })

    console.log('[SpatialQuery] Response:', response)

    // Response is now wrapped in CommonResult, the actual data is a JSON string
    let geojson: any = null
    if (typeof response === 'string') {
      // Response is a JSON string (GeoJSON), parse it
      try {
        geojson = JSON.parse(response)
      } catch (e) {
        console.error('[SpatialQuery] Failed to parse response as JSON:', e)
        ElMessage.error('解析查询结果失败')
        return
      }
    } else if (response && typeof response === 'object') {
      // Response might already be parsed object
      geojson = response
    }

    if (geojson && geojson.features) {
      // Store original geometry for data display, but we'll convert for map display
      queryResults.value = geojson.features.map((f: any, index: number) => ({
        id: f.id || f.properties?.id || index,
        properties: f.properties || {},
        geometry: f.geometry
      }))

      // Add to result layer - GeoServer JSON output is already in lon/lat format (correct for Leaflet)
      if (resultLayer.value) {
        resultLayer.value.clearLayers()
        resultLayer.value.addData(geojson)
      }

      ElMessage.success(`查询完成，共找到 ${queryResults.value.length} 个要素`)
      emit('query-complete', queryResults.value)
    } else {
      ElMessage.info('未找到符合条件的要素')
    }
  } catch (error: any) {
    console.error('[SpatialQuery] Error:', error)
    ElMessage.error(`查询失败: ${error.message || '未知错误'}`)
  } finally {
    loading.value = false
  }
}

// Zoom to result
const zoomToResult = (result: QueryResult) => {
  if (!props.map || !result.geometry) return

  // Check if map is still valid and has a container
  const mapInstance = props.map as any
  if (!mapInstance._container || !mapInstance._loaded) {
    console.warn('[SpatialQuery] Map is not ready or has been destroyed')
    emit('result-selected', result)
    return
  }

  try {
    // GeoServer JSON output is already in lon/lat format (correct for Leaflet)
    const tempLayer = L.geoJSON(result.geometry as any)
    const bounds = tempLayer.getBounds()
    
    if (bounds && bounds.isValid()) {
      // Use setView with center and zoom instead of fitBounds to avoid internal Leaflet issues
      const center = bounds.getCenter()
      if (center && center.lat && center.lng) {
        // Calculate appropriate zoom level based on bounds size
        const ne = bounds.getNorthEast()
        const sw = bounds.getSouthWest()
        const latDiff = Math.abs(ne.lat - sw.lat)
        const lngDiff = Math.abs(ne.lng - sw.lng)
        const maxDiff = Math.max(latDiff, lngDiff)
        
        // Estimate zoom level (rough approximation)
        let zoom = 15
        if (maxDiff > 1) zoom = 8
        else if (maxDiff > 0.5) zoom = 10
        else if (maxDiff > 0.1) zoom = 12
        else if (maxDiff > 0.01) zoom = 14
        else if (maxDiff > 0.001) zoom = 16
        else zoom = 17
        
        props.map.setView(center, zoom, { animate: true })
      } else {
        console.warn('[SpatialQuery] Invalid center for geometry')
        ElMessage.warning('无法定位到该要素')
      }
    } else {
      console.warn('[SpatialQuery] Invalid bounds for geometry:', result.geometry)
      ElMessage.warning('无法定位到该要素')
    }
  } catch (error) {
    console.error('[SpatialQuery] Error zooming to result:', error)
    ElMessage.warning('定位要素失败')
  }
  
  emit('result-selected', result)
}

// Cleanup
const cleanup = () => {
  cancelDrawing()
  
  if (props.map) {
    props.map.off(L.Draw.Event.CREATED, handleDrawCreated)
  }

  if (drawnItems && props.map) {
    props.map.removeLayer(drawnItems)
    drawnItems = null
  }

  if (resultLayer.value && props.map) {
    props.map.removeLayer(resultLayer.value)
    resultLayer.value = null
  }

  isActive.value = false
}

// Watch for map changes
watch(() => props.mapReady, (ready) => {
  if (ready && showPanel.value) {
    initDrawing()
  }
})

onMounted(() => {
  if (props.mapReady && showPanel.value) {
    initDrawing()
  }
})

onUnmounted(() => {
  cleanup()
})
</script>

<template>
  <div class="spatial-query-widget">
    <!-- Toggle Button -->
    <div class="button-container">
      <el-tooltip content="空间查询" placement="right">
        <el-button
          class="control-button"
          :type="showPanel ? 'warning' : 'primary'"
          circle
          :disabled="!mapReady"
          @click="togglePanel"
        >
          <el-icon><Search /></el-icon>
        </el-button>
      </el-tooltip>
    </div>

    <!-- Query Panel -->
    <div v-if="showPanel" class="query-panel">
      <div class="panel-header">
        <span>空间查询</span>
        <el-button text @click="togglePanel">
          <el-icon><Delete /></el-icon>
        </el-button>
      </div>

      <div class="panel-content">
        <!-- Datasource Selection -->
        <div class="form-item">
          <label>数据源:</label>
          <el-select
            v-model="selectedDatasourceId"
            placeholder="选择GeoServer数据源"
            style="width: 100%"
          >
            <el-option
              v-for="ds in geoserverDatasources"
              :key="ds.id"
              :label="ds.name"
              :value="ds.id"
            />
          </el-select>
        </div>

        <!-- Layer Selection -->
        <div class="form-item">
          <label>图层:</label>
          <el-select
            v-model="selectedLayerName"
            placeholder="选择要查询的图层"
            style="width: 100%"
            :disabled="!selectedDatasourceId"
          >
            <el-option
              v-for="layer in availableLayers"
              :key="layer.id"
              :label="layer.name"
              :value="layer.workspace ? `${layer.workspace}:${layer.layerName}` : layer.layerName"
            />
          </el-select>
        </div>

        <!-- Spatial Operator -->
        <div class="form-item">
          <label>空间关系:</label>
          <el-select v-model="spatialOperator" style="width: 100%">
            <el-option
              v-for="op in spatialOperators"
              :key="op.value"
              :label="op.label"
              :value="op.value"
            />
          </el-select>
        </div>

        <!-- Buffer Distance (for DWITHIN) -->
        <div v-if="spatialOperator === 'DWITHIN'" class="form-item">
          <label>缓冲距离 (米):</label>
          <el-input-number
            v-model="bufferDistance"
            :min="0"
            :step="10"
            style="width: 100%"
          />
        </div>

        <!-- Drawing Tools -->
        <div class="form-item">
          <label>绘制查询区域:</label>
          <div class="draw-tools">
            <el-button
              v-for="tool in drawTools"
              :key="tool.key"
              size="small"
              :type="isDrawing ? 'warning' : 'default'"
              @click="startDrawing(tool.key)"
            >
              {{ tool.label }}
            </el-button>
          </div>
        </div>

        <!-- Drawing Status -->
        <div v-if="drawnGeometry" class="form-item status-item">
          <el-icon><SelectIcon /></el-icon>
          <span>已绘制查询几何体</span>
          <el-button text size="small" @click="clearDrawing">清除</el-button>
        </div>

        <!-- Action Buttons -->
        <div class="form-item actions">
          <el-button
            type="primary"
            :loading="loading"
            :disabled="!drawnGeometry || !selectedLayerName"
            @click="executeQuery"
          >
            <el-icon><Search /></el-icon>
            执行查询
          </el-button>
          <el-button @click="clearResults">
            清除结果
          </el-button>
        </div>

        <!-- Results -->
        <div v-if="queryResults.length > 0" class="results-section">
          <div class="results-header">
            查询结果 ({{ queryResults.length }} 条)
          </div>
          <div class="results-list">
            <div
              v-for="result in queryResults.slice(0, 50)"
              :key="result.id"
              class="result-item"
              @click="zoomToResult(result)"
            >
              <el-icon><Location /></el-icon>
              <span class="result-id">ID: {{ result.id }}</span>
              <span class="result-props">
                {{ Object.keys(result.properties).slice(0, 2).map(k => `${k}: ${result.properties[k]}`).join(', ') }}
              </span>
            </div>
          </div>
          <div v-if="queryResults.length > 50" class="results-footer">
            显示前 50 条结果...
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.spatial-query-widget {
  position: relative;
}

/* Ensure button matches other toolbar buttons */
.spatial-query-widget .button-container {
  margin-bottom: 10px;
  width: 40px !important;
  height: 40px !important;
  display: flex;
  justify-content: center;
  align-items: center;
}

.spatial-query-widget .control-button {
  font-size: 16px !important;
  width: 40px !important;
  height: 40px !important;
  min-width: 40px !important;
  min-height: 40px !important;
  max-width: 40px !important;
  max-height: 40px !important;
  padding: 0 !important;
  margin: 0 !important;
  border-radius: 50% !important;
  display: flex !important;
  justify-content: center !important;
  align-items: center !important;
  box-sizing: border-box !important;
}

.spatial-query-widget .control-button :deep(.el-icon) {
  font-size: 16px !important;
  width: 16px !important;
  height: 16px !important;
  line-height: 1 !important;
  margin: 0 !important;
}

.query-panel {
  position: fixed;
  top: 150px;
  left: 80px;
  width: 320px;
  background: var(--el-bg-color);
  border-radius: 8px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.2);
  z-index: 2500;
  max-height: 70vh;
  overflow-y: auto;
  border: 1px solid var(--el-border-color);
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  border-bottom: 1px solid var(--el-border-color);
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.panel-content {
  padding: 16px;
}

.form-item {
  margin-bottom: 16px;
}

.form-item label {
  display: block;
  margin-bottom: 6px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.draw-tools {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.status-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: var(--el-fill-color-light);
  border-radius: 4px;
  color: var(--el-color-success);
}

.actions {
  display: flex;
  gap: 8px;
}

.results-section {
  margin-top: 16px;
  border-top: 1px solid var(--el-border-color);
  padding-top: 12px;
}

.results-header {
  font-weight: 600;
  margin-bottom: 8px;
  color: var(--el-text-color-primary);
}

.results-list {
  max-height: 200px;
  overflow-y: auto;
}

.result-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px;
  cursor: pointer;
  border-radius: 4px;
  transition: background 0.2s;
}

.result-item:hover {
  background: var(--el-fill-color-light);
}

.result-id {
  font-weight: 500;
  color: var(--el-color-primary);
}

.result-props {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.results-footer {
  text-align: center;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  padding: 8px;
}
</style>
