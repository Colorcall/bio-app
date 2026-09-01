<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Edit, Close, Location, Share, Grid, FullScreen, Aim } from '@element-plus/icons-vue'
import type { Map as LeafletMap, FeatureGroup, Layer } from 'leaflet'
import L from 'leaflet'
import 'leaflet-draw'
import 'leaflet-draw/dist/leaflet.draw.css'

if ((L as any).GeometryUtil && !(L as any).GeometryUtil.__yudaoReadableAreaPatched) {
  const geometryUtilAny = (L as any).GeometryUtil
  const defaultPrecision = { km: 2, ha: 2, m: 0, mi: 2, ac: 2, yd: 0, ft: 0, nm: 2 }

  geometryUtilAny.readableArea = function (
    area: number,
    metric: boolean | string | string[],
    precision?: Record<string, number>
  ) {
    const p = L.Util.extend({}, defaultPrecision, precision || {})
    if (metric) {
      let units: string[] = ['ha', 'm']
      const metricType = typeof metric
      if (metricType === 'string') {
        units = [metric as string]
      } else if (metricType !== 'boolean') {
        units = metric as string[]
      }

      if (area >= 1e6 && units.indexOf('km') !== -1) {
        return `${geometryUtilAny.formattedNumber(area * 1e-6, p.km)} km²`
      }
      if (area >= 1e4 && units.indexOf('ha') !== -1) {
        return `${geometryUtilAny.formattedNumber(area * 1e-4, p.ha)} ha`
      }
      return `${geometryUtilAny.formattedNumber(area, p.m)} m²`
    }
    const areaYd2 = area / 0.836127
    if (areaYd2 >= 3097600) {
      return `${geometryUtilAny.formattedNumber(areaYd2 / 3097600, p.mi)} mi²`
    }
    if (areaYd2 >= 4840) {
      return `${geometryUtilAny.formattedNumber(areaYd2 / 4840, p.ac)} acres`
    }
    return `${geometryUtilAny.formattedNumber(areaYd2, p.yd)} yd²`
  }

  geometryUtilAny.__yudaoReadableAreaPatched = true
}

if ((L as any).Draw?.Polyline && !(L as any).Draw.__yudaoTooltipPatched) {
  const DrawAny = (L as any).Draw

  const originalPolylineUpdateTooltip = DrawAny.Polyline?.prototype?._updateTooltip
  if (typeof originalPolylineUpdateTooltip === 'function') {
    DrawAny.Polyline.prototype._updateTooltip = function (...args: any[]) {
      if (!this._tooltip) {
        return
      }
      try {
        return originalPolylineUpdateTooltip.apply(this, args)
      } catch (e) {
        return
      }
    }
  }

  const originalPolylineMouseMove = DrawAny.Polyline?.prototype?._onMouseMove
  if (typeof originalPolylineMouseMove === 'function') {
    DrawAny.Polyline.prototype._onMouseMove = function (...args: any[]) {
      if (!this._tooltip) {
        return
      }
      try {
        return originalPolylineMouseMove.apply(this, args)
      } catch (e) {
        return
      }
    }
  }

  const originalPolylineGetTooltipText = DrawAny.Polyline?.prototype?._getTooltipText
  if (typeof originalPolylineGetTooltipText === 'function') {
    DrawAny.Polyline.prototype._getTooltipText = function (...args: any[]) {
      if (!this._markers) {
        return { text: (L as any).drawLocal?.draw?.handlers?.polyline?.tooltip?.start || '' }
      }
      try {
        return originalPolylineGetTooltipText.apply(this, args)
      } catch (e) {
        return { text: (L as any).drawLocal?.draw?.handlers?.polyline?.tooltip?.start || '' }
      }
    }
  }

  const originalPolygonGetTooltipText = DrawAny.Polygon?.prototype?._getTooltipText
  if (typeof originalPolygonGetTooltipText === 'function') {
    DrawAny.Polygon.prototype._getTooltipText = function (...args: any[]) {
      if (!this._markers) {
        return { text: (L as any).drawLocal?.draw?.handlers?.polygon?.tooltip?.start || '' }
      }
      try {
        return originalPolygonGetTooltipText.apply(this, args)
      } catch (e) {
        return { text: (L as any).drawLocal?.draw?.handlers?.polygon?.tooltip?.start || '' }
      }
    }
  }

  const originalSimpleShapeMouseMove = DrawAny.SimpleShape?.prototype?._onMouseMove
  if (typeof originalSimpleShapeMouseMove === 'function') {
    DrawAny.SimpleShape.prototype._onMouseMove = function (...args: any[]) {
      if (!this._tooltip) {
        return
      }
      try {
        return originalSimpleShapeMouseMove.apply(this, args)
      } catch (e) {
        return
      }
    }
  }

  const originalMarkerMouseMove = DrawAny.Marker?.prototype?._onMouseMove
  if (typeof originalMarkerMouseMove === 'function') {
    DrawAny.Marker.prototype._onMouseMove = function (...args: any[]) {
      if (!this._tooltip) {
        return
      }
      try {
        return originalMarkerMouseMove.apply(this, args)
      } catch (e) {
        return
      }
    }
  }

  DrawAny.__yudaoTooltipPatched = true
}

interface Props {
  map: LeafletMap | null
  mapReady: boolean
}

interface DrawnFeature {
  id: string
  type: 'marker' | 'polyline' | 'polygon' | 'rectangle' | 'circle'
  layer: Layer
  name: string
  createdAt: Date
}

const props = defineProps<Props>()

const emit = defineEmits<{
  (e: 'feature-created', feature: any): void
  (e: 'feature-deleted', featureId: string): void
  (e: 'features-cleared'): void
}>()

// State
const isActive = ref(false)
const drawnFeatures = ref<DrawnFeature[]>([])
const selectedTool = ref<string | null>(null)
const showFeatureList = ref(false)
const showDrawPanel = ref(false)
const isDrawing = ref(false)

// Toggle draw panel visibility
const toggleDrawPanel = () => {
  showDrawPanel.value = !showDrawPanel.value
  isDrawing.value = showDrawPanel.value
}

// Leaflet Draw references
let drawnItems: FeatureGroup | null = null
let drawControl: L.Control.Draw | null = null
let activeHandler: any = null

// Drawing tools configuration
const drawTools = [
  { key: 'marker', label: '标记点' },
  { key: 'polyline', label: '绘制线' },
  { key: 'polygon', label: '绘制面' },
  { key: 'rectangle', label: '绘制矩形' },
  { key: 'circle', label: '绘制圆' }
]

// Feature count
const featureCount = computed(() => drawnFeatures.value.length)

// Initialize drawing layer and controls
const initDrawing = () => {
  if (!props.map) {
    console.warn('[LeafletDraw] Map not available')
    return
  }

  // Create feature group for drawn items
  drawnItems = new L.FeatureGroup()
  props.map.addLayer(drawnItems)

  // Configure draw options
  const drawOptions: L.Control.DrawConstructorOptions = {
    position: 'topright',
    draw: {
      polyline: {
        shapeOptions: {
          color: '#3388ff',
          weight: 3
        }
      },
      polygon: {
        allowIntersection: false,
        shapeOptions: {
          color: '#3388ff',
          weight: 2,
          fillOpacity: 0.3
        }
      },
      circle: {
        shapeOptions: {
          color: '#3388ff',
          weight: 2,
          fillOpacity: 0.3
        }
      },
      rectangle: {
        shapeOptions: {
          color: '#3388ff',
          weight: 2,
          fillOpacity: 0.3
        }
      },
      marker: true,
      circlemarker: false
    },
    edit: {
      featureGroup: drawnItems,
      remove: true
    }
  }

  // Create draw control and add to map (we'll hide it with CSS)
  drawControl = new L.Control.Draw(drawOptions)
  props.map.addControl(drawControl)

  // Hide the default leaflet-draw toolbar since we use custom UI
  const drawToolbar = document.querySelector('.leaflet-draw') as HTMLElement
  if (drawToolbar) {
    drawToolbar.style.display = 'none'
  }

  // Listen for draw events
  props.map.on(L.Draw.Event.CREATED, handleDrawCreated)
  props.map.on(L.Draw.Event.EDITED, handleDrawEdited)
  props.map.on(L.Draw.Event.DELETED, handleDrawDeleted)

  console.log('[LeafletDraw] Drawing initialized')
}

// Handle draw created event
const handleDrawCreated = (e: any) => {
  const layer = e.layer
  const type = e.layerType

  if (!drawnItems) return

  // Add to feature group
  drawnItems.addLayer(layer)

  // Generate feature ID
  const featureId = `feature-${Date.now()}-${Math.random().toString(36).substr(2, 9)}`
  
  // Store feature reference
  const feature: DrawnFeature = {
    id: featureId,
    type: type,
    layer: layer,
    name: `${getFeatureTypeName(type)} ${drawnFeatures.value.length + 1}`,
    createdAt: new Date()
  }
  
  drawnFeatures.value.push(feature)

  // Add popup with feature info
  const popupContent = createPopupContent(feature)
  layer.bindPopup(popupContent)

  // Emit event
  emit('feature-created', {
    id: featureId,
    type: type,
    geometry: getGeometry(layer, type)
  })

  // Reset tool selection
  selectedTool.value = null

  ElMessage.success(`已创建${getFeatureTypeName(type)}`)
  console.log('[LeafletDraw] Feature created:', featureId, type)
}

// Handle draw edited event
const handleDrawEdited = (e: any) => {
  const layers = e.layers
  let editCount = 0
  
  layers.eachLayer(() => {
    editCount++
  })

  if (editCount > 0) {
    ElMessage.success(`已编辑 ${editCount} 个要素`)
    console.log('[LeafletDraw] Features edited:', editCount)
  }
}

// Handle draw deleted event
const handleDrawDeleted = (e: any) => {
  const layers = e.layers
  const deletedIds: string[] = []

  layers.eachLayer((layer: Layer) => {
    const idx = drawnFeatures.value.findIndex(f => f.layer === layer)
    if (idx !== -1) {
      deletedIds.push(drawnFeatures.value[idx].id)
      drawnFeatures.value.splice(idx, 1)
    }
  })

  deletedIds.forEach(id => emit('feature-deleted', id))

  if (deletedIds.length > 0) {
    ElMessage.success(`已删除 ${deletedIds.length} 个要素`)
    console.log('[LeafletDraw] Features deleted:', deletedIds)
  }
}

// Get feature type display name
const getFeatureTypeName = (type: string): string => {
  const names: Record<string, string> = {
    marker: '标记点',
    polyline: '线',
    polygon: '多边形',
    rectangle: '矩形',
    circle: '圆'
  }
  return names[type] || type
}

// Create popup content for feature
const createPopupContent = (feature: DrawnFeature): string => {
  return `
    <div style="min-width: 150px;">
      <strong>${feature.name}</strong><br>
      <small>类型: ${getFeatureTypeName(feature.type)}</small><br>
      <small>创建时间: ${feature.createdAt.toLocaleString()}</small>
    </div>
  `
}

// Get geometry from layer
const getGeometry = (layer: any, type: string): any => {
  if (type === 'marker') {
    const latLng = layer.getLatLng()
    return { type: 'Point', coordinates: [latLng.lng, latLng.lat] }
  } else if (type === 'circle') {
    const center = layer.getLatLng()
    const radius = layer.getRadius()
    return { type: 'Circle', center: [center.lng, center.lat], radius }
  } else if (type === 'polyline') {
    const latLngs = layer.getLatLngs()
    return {
      type: 'LineString',
      coordinates: latLngs.map((ll: L.LatLng) => [ll.lng, ll.lat])
    }
  } else if (type === 'polygon' || type === 'rectangle') {
    const latLngs = layer.getLatLngs()[0]
    return {
      type: 'Polygon',
      coordinates: [latLngs.map((ll: L.LatLng) => [ll.lng, ll.lat])]
    }
  }
  return null
}

// Safely disable and cleanup a draw handler
const cleanupHandler = () => {
  if (!activeHandler) return
  
  try {
    activeHandler.disable()
  } catch (e) {
    console.warn('[LeafletDraw] Error cleaning up handler:', e)
  }
  activeHandler = null
}

// Start drawing with specific tool - create fresh handler each time
const startDrawing = (toolKey: string) => {
  if (!props.map || !drawnItems) {
    ElMessage.warning('地图尚未就绪')
    return
  }

  // Clean up any existing handler first
  cleanupHandler()

  selectedTool.value = toolKey
  isActive.value = true

  try {
    const DrawClass = (L.Draw as any)
    const shapeOptions = {
      color: '#3388ff',
      weight: toolKey === 'polyline' ? 3 : 2,
      fillOpacity: 0.3
    }
    
    // Create fresh handler instance each time to avoid stale state
    switch (toolKey) {
      case 'marker':
        activeHandler = new DrawClass.Marker(props.map, { 
          icon: new L.Icon.Default(),
          repeatMode: false
        })
        break
      case 'polyline':
        activeHandler = new DrawClass.Polyline(props.map, { 
          shapeOptions,
          repeatMode: false,
          showLength: true
        })
        break
      case 'polygon':
        activeHandler = new DrawClass.Polygon(props.map, { 
          shapeOptions, 
          allowIntersection: false,
          repeatMode: false,
          showArea: true
        })
        break
      case 'rectangle':
        activeHandler = new DrawClass.Rectangle(props.map, { 
          shapeOptions,
          repeatMode: false
        })
        break
      case 'circle':
        activeHandler = new DrawClass.Circle(props.map, { 
          shapeOptions,
          repeatMode: false,
          showRadius: true
        })
        break
    }

    if (activeHandler) {
      activeHandler.enable()
      console.log('[LeafletDraw] Started drawing:', toolKey)
      
      // Listen for drawing completion to reset state
      props.map.once(L.Draw.Event.CREATED, () => {
        selectedTool.value = null
        isActive.value = false
        activeHandler = null
      })
    }
  } catch (e) {
    console.error('[LeafletDraw] Error starting drawing:', e)
    ElMessage.error('启动绘图工具失败')
    selectedTool.value = null
    isActive.value = false
    activeHandler = null
  }
}

// Cancel current drawing
const cancelDrawing = () => {
  cleanupHandler()
  selectedTool.value = null
  isActive.value = false
}

// Enable edit mode
const enableEditMode = () => {
  if (!props.map || !drawnItems || drawnFeatures.value.length === 0) {
    ElMessage.warning('没有可编辑的要素')
    return
  }

  const editHandler = new (L.EditToolbar as any).Edit(props.map, {
    featureGroup: drawnItems
  })
  editHandler.enable()
  
  ElMessage.info('点击要素进行编辑，完成后按ESC退出')
}

// Enable delete mode
const enableDeleteMode = () => {
  if (!props.map || !drawnItems || drawnFeatures.value.length === 0) {
    ElMessage.warning('没有可删除的要素')
    return
  }

  const deleteHandler = new (L.EditToolbar as any).Delete(props.map, {
    featureGroup: drawnItems
  })
  deleteHandler.enable()
  
  ElMessage.info('点击要素进行删除，完成后按ESC退出')
}

// Clear all features
const clearAllFeatures = async () => {
  if (drawnFeatures.value.length === 0) {
    ElMessage.warning('没有可清除的要素')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确定要清除所有 ${drawnFeatures.value.length} 个绑制要素吗？`,
      '确认清除',
      { type: 'warning' }
    )

    if (drawnItems) {
      drawnItems.clearLayers()
    }
    drawnFeatures.value = []
    
    emit('features-cleared')
    ElMessage.success('已清除所有绘制要素')
    console.log('[LeafletDraw] All features cleared')
  } catch {
    // User cancelled
  }
}

// Zoom to feature
const zoomToFeature = (feature: DrawnFeature) => {
  if (!props.map) return

  const layer = feature.layer as any
  if (layer.getBounds) {
    props.map.fitBounds(layer.getBounds(), { padding: [50, 50] })
  } else if (layer.getLatLng) {
    props.map.setView(layer.getLatLng(), 15)
  }
}

// Delete single feature
const deleteFeature = (feature: DrawnFeature) => {
  if (!drawnItems) return

  drawnItems.removeLayer(feature.layer)
  const idx = drawnFeatures.value.findIndex(f => f.id === feature.id)
  if (idx !== -1) {
    drawnFeatures.value.splice(idx, 1)
  }
  
  emit('feature-deleted', feature.id)
  ElMessage.success(`已删除 ${feature.name}`)
}

// Export features as GeoJSON
const exportGeoJSON = () => {
  if (drawnFeatures.value.length === 0) {
    ElMessage.warning('没有可导出的要素')
    return
  }

  const features = drawnFeatures.value.map(f => ({
    type: 'Feature',
    properties: {
      id: f.id,
      name: f.name,
      featureType: f.type,
      createdAt: f.createdAt.toISOString()
    },
    geometry: getGeometry(f.layer, f.type)
  }))

  const geojson = {
    type: 'FeatureCollection',
    features
  }

  // Download as file
  const blob = new Blob([JSON.stringify(geojson, null, 2)], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `drawn-features-${new Date().toISOString().slice(0, 10)}.geojson`
  link.click()
  URL.revokeObjectURL(url)

  ElMessage.success('已导出 GeoJSON 文件')
}

// Cleanup
const cleanup = () => {
  // Clean up active handler first
  cleanupHandler()

  if (props.map) {
    props.map.off(L.Draw.Event.CREATED, handleDrawCreated)
    props.map.off(L.Draw.Event.EDITED, handleDrawEdited)
    props.map.off(L.Draw.Event.DELETED, handleDrawDeleted)
  }

  if (drawnItems && props.map) {
    props.map.removeLayer(drawnItems)
  }

  if (drawControl && props.map) {
    props.map.removeControl(drawControl)
  }

  drawnItems = null
  drawControl = null
  drawnFeatures.value = []
}

// Watch for map ready
watch(() => props.mapReady, (ready) => {
  if (ready && props.map) {
    initDrawing()
  }
}, { immediate: true })

onMounted(() => {
  if (props.mapReady && props.map) {
    initDrawing()
  }
})

onUnmounted(() => {
  cleanup()
})
</script>

<template>
  <div class="leaflet-draw-widget">
    <!-- Main Draw Button -->
    <div class="button-container">
      <el-tooltip content="绘图工具" placement="right">
        <el-button
          class="control-button"
          type="primary"
          circle
          :disabled="!mapReady"
          :class="{ 'tool-active': isDrawing }"
          @click="toggleDrawPanel"
        >
          <el-icon><Edit /></el-icon>
        </el-button>
      </el-tooltip>
    </div>

    <!-- Draw Tools Popup Panel -->
    <div v-if="showDrawPanel" class="draw-panel">
      <div class="draw-panel-header">
        <span>绘图工具</span>
        <el-button type="danger" size="small" circle @click="showDrawPanel = false">
          <el-icon><Close /></el-icon>
        </el-button>
      </div>
      <div class="draw-panel-tools">
        <el-tooltip v-for="tool in drawTools" :key="tool.key" :content="tool.label" placement="top">
          <el-button
            :type="selectedTool === tool.key ? 'primary' : 'default'"
            circle
            @click="startDrawing(tool.key)"
          >
            <el-icon v-if="tool.key === 'marker'"><Location /></el-icon>
            <el-icon v-else-if="tool.key === 'polyline'"><Share /></el-icon>
            <el-icon v-else-if="tool.key === 'polygon'"><Grid /></el-icon>
            <el-icon v-else-if="tool.key === 'rectangle'"><FullScreen /></el-icon>
            <el-icon v-else-if="tool.key === 'circle'"><Aim /></el-icon>
          </el-button>
        </el-tooltip>
      </div>
      <el-divider />
      <div class="draw-panel-actions">
        <el-button type="warning" size="small" :disabled="featureCount === 0" @click="enableEditMode">
          编辑
        </el-button>
        <el-button type="danger" size="small" :disabled="featureCount === 0" @click="enableDeleteMode">
          删除
        </el-button>
        <el-button type="success" size="small" :disabled="featureCount === 0" @click="exportGeoJSON">
          导出
        </el-button>
      </div>
      <div v-if="featureCount > 0" class="draw-panel-footer">
        <el-tag type="info">已绘制 {{ featureCount }} 个要素</el-tag>
        <el-button type="primary" size="small" link @click="showFeatureList = true">查看列表</el-button>
      </div>
    </div>

    <!-- Feature List Panel -->
    <el-drawer
      v-model="showFeatureList"
      title="绑制要素列表"
      direction="rtl"
      size="300px"
    >
      <div class="feature-list">
        <div v-if="drawnFeatures.length === 0" class="empty-state">
          暂无绘制要素
        </div>
        
        <div
          v-for="feature in drawnFeatures"
          :key="feature.id"
          class="feature-item"
        >
          <div class="feature-info">
            <span class="feature-name">{{ feature.name }}</span>
            <span class="feature-type">{{ getFeatureTypeName(feature.type) }}</span>
          </div>
          <div class="feature-actions">
            <el-button type="primary" size="small" link @click="zoomToFeature(feature)">定位</el-button>
            <el-button type="danger" size="small" link @click="deleteFeature(feature)">删除</el-button>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button type="danger" @click="clearAllFeatures" :disabled="featureCount === 0">
          清除全部
        </el-button>
      </template>
    </el-drawer>
  </div>
</template>

<style scoped>
.leaflet-draw-widget {
  position: relative;
}

.button-container {
  margin-bottom: 8px;
}

/* Match the control button size to other map buttons (40x40px) */
.button-container :deep(.el-button.is-circle) {
  width: 40px !important;
  height: 40px !important;
  min-width: 40px !important;
  min-height: 40px !important;
  padding: 0 !important;
}

.button-container :deep(.el-button.is-circle .el-icon) {
  font-size: 18px !important;
}

.tool-active {
  background-color: var(--el-color-primary);
  color: var(--el-color-white);
  border-color: var(--el-color-primary);
  box-shadow: 0 0 10px rgba(64, 158, 255, 0.35);
}

.draw-panel {
  position: absolute;
  left: 50px;
  top: 0;
  background: var(--el-bg-color);
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  padding: 12px;
  min-width: 200px;
  z-index: 1000;
  border: 1px solid var(--el-border-color);
}

.draw-panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-weight: bold;
  color: var(--el-text-color-primary);
}

.draw-panel-tools {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.draw-panel-actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.draw-panel-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
  padding-top: 8px;
  border-top: 1px solid var(--el-border-color);
}

.feature-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.feature-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 12px;
  background: var(--el-fill-color-light);
  border-radius: 4px;
}

.feature-info {
  display: flex;
  flex-direction: column;
}

.feature-name {
  font-weight: 500;
  color: var(--el-text-color-primary);
}

.feature-type {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.feature-actions {
  display: flex;
  gap: 4px;
}

.empty-state {
  text-align: center;
  color: var(--el-text-color-secondary);
  padding: 20px;
}
</style>
