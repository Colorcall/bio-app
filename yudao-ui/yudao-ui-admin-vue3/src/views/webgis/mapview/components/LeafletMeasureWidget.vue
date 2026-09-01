<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { ScaleToOriginal, FullScreen, Delete, Close } from '@element-plus/icons-vue'
import type { Map as LeafletMap, LatLng, Polyline, Polygon, Marker, LayerGroup } from 'leaflet'
import L from 'leaflet'

interface Props {
  map: LeafletMap | null
  mapReady: boolean
}

interface MeasurementSegment {
  from: LatLng
  to: LatLng
  distance: number
}

const props = defineProps<Props>()

const emit = defineEmits<{
  (e: 'measurement-complete', result: { type: string; value: number; unit: string }): void
}>()

// State
const isActive = ref(false)
const measureMode = ref<'distance' | 'area' | null>(null)
const currentUnit = ref<string>('m')
const showPanel = ref(false)

// Measurement state
const points = ref<LatLng[]>([])
const segments = ref<MeasurementSegment[]>([])
const totalDistance = ref(0)
const totalArea = ref(0)

// Leaflet layers
let measureLayer: LayerGroup | null = null
let currentLine: Polyline | null = null
let currentPolygon: Polygon | null = null
let markers: Marker[] = []
let tempLine: Polyline | null = null

// Unit options
const distanceUnits = [
  { value: 'm', label: '米 (m)', factor: 1 },
  { value: 'km', label: '公里 (km)', factor: 0.001 },
  { value: 'ft', label: '英尺 (ft)', factor: 3.28084 },
  { value: 'mi', label: '英里 (mi)', factor: 0.000621371 }
]

const areaUnits = [
  { value: 'm2', label: '平方米 (m²)', factor: 1 },
  { value: 'km2', label: '平方公里 (km²)', factor: 0.000001 },
  { value: 'ha', label: '公顷 (ha)', factor: 0.0001 },
  { value: 'ac', label: '英亩 (ac)', factor: 0.000247105 }
]

// Computed display values
const displayDistance = computed(() => {
  const unit = distanceUnits.find(u => u.value === currentUnit.value) || distanceUnits[0]
  return (totalDistance.value * unit.factor).toFixed(2)
})

const displayArea = computed(() => {
  const unit = areaUnits.find(u => u.value === currentUnit.value) || areaUnits[0]
  return (totalArea.value * unit.factor).toFixed(2)
})

const currentUnitLabel = computed(() => {
  if (measureMode.value === 'distance') {
    return distanceUnits.find(u => u.value === currentUnit.value)?.label || 'm'
  }
  return areaUnits.find(u => u.value === currentUnit.value)?.label || 'm²'
})

// Haversine formula for geodesic distance (in meters)
const calculateGeodesicDistance = (latlng1: LatLng, latlng2: LatLng): number => {
  const R = 6371000 // Earth's radius in meters
  const lat1 = latlng1.lat * Math.PI / 180
  const lat2 = latlng2.lat * Math.PI / 180
  const deltaLat = (latlng2.lat - latlng1.lat) * Math.PI / 180
  const deltaLng = (latlng2.lng - latlng1.lng) * Math.PI / 180

  const a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2) +
            Math.cos(lat1) * Math.cos(lat2) *
            Math.sin(deltaLng / 2) * Math.sin(deltaLng / 2)
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))

  return R * c
}

// Calculate geodesic area using spherical excess formula (in square meters)
const calculateGeodesicArea = (latlngs: LatLng[]): number => {
  if (latlngs.length < 3) return 0

  const R = 6371000 // Earth's radius in meters
  let total = 0

  for (let i = 0; i < latlngs.length; i++) {
    const j = (i + 1) % latlngs.length
    const lat1 = latlngs[i].lat * Math.PI / 180
    const lng1 = latlngs[i].lng * Math.PI / 180
    const lat2 = latlngs[j].lat * Math.PI / 180
    const lng2 = latlngs[j].lng * Math.PI / 180

    total += (lng2 - lng1) * (2 + Math.sin(lat1) + Math.sin(lat2))
  }

  return Math.abs(total * R * R / 2)
}

// Initialize measurement layer
const initMeasurement = () => {
  if (!props.map) return

  if (!measureLayer) {
    measureLayer = L.layerGroup()
    props.map.addLayer(measureLayer)
  }
}

// Start distance measurement
const startDistanceMeasure = () => {
  if (!props.map) return

  clearMeasurement()
  initMeasurement()
  
  measureMode.value = 'distance'
  currentUnit.value = 'm'
  isActive.value = true
  showPanel.value = true

  // Add click handler
  props.map.on('click', handleMapClick)
  props.map.on('mousemove', handleMouseMove)
  props.map.on('dblclick', handleDoubleClick)

  // Disable double-click zoom
  props.map.doubleClickZoom.disable()

  ElMessage.info('点击地图添加测量点，双击完成测量')
}

// Start area measurement
const startAreaMeasure = () => {
  if (!props.map) return

  clearMeasurement()
  initMeasurement()
  
  measureMode.value = 'area'
  currentUnit.value = 'm2'
  isActive.value = true
  showPanel.value = true

  // Add click handler
  props.map.on('click', handleMapClick)
  props.map.on('mousemove', handleMouseMove)
  props.map.on('dblclick', handleDoubleClick)

  // Disable double-click zoom
  props.map.doubleClickZoom.disable()

  ElMessage.info('点击地图绘制多边形，双击完成测量')
}

// Handle map click
const handleMapClick = (e: L.LeafletMouseEvent) => {
  if (!measureLayer) return

  const latlng = e.latlng
  points.value.push(latlng)

  // Add marker
  const marker = L.circleMarker(latlng, {
    radius: 5,
    fillColor: '#3388ff',
    color: '#fff',
    weight: 2,
    opacity: 1,
    fillOpacity: 1
  })
  measureLayer.addLayer(marker)
  markers.push(marker as unknown as Marker)

  // Update measurement
  if (points.value.length > 1) {
    const lastIdx = points.value.length - 1
    const distance = calculateGeodesicDistance(points.value[lastIdx - 1], points.value[lastIdx])
    
    segments.value.push({
      from: points.value[lastIdx - 1],
      to: points.value[lastIdx],
      distance
    })
    
    totalDistance.value += distance

    // Add segment label
    const midPoint = L.latLng(
      (points.value[lastIdx - 1].lat + points.value[lastIdx].lat) / 2,
      (points.value[lastIdx - 1].lng + points.value[lastIdx].lng) / 2
    )
    
    const segmentLabel = L.marker(midPoint, {
      icon: L.divIcon({
        className: 'measure-label',
        html: `<div class="segment-label">${formatDistance(distance)}</div>`,
        iconSize: [80, 20],
        iconAnchor: [40, 10]
      })
    })
    measureLayer.addLayer(segmentLabel)
  }

  // Update line/polygon
  updateShape()
}

// Handle mouse move for preview line
const handleMouseMove = (e: L.LeafletMouseEvent) => {
  if (!measureLayer || points.value.length === 0) return

  // Remove old temp line
  if (tempLine) {
    measureLayer.removeLayer(tempLine)
  }

  // Draw temp line from last point to cursor
  const lastPoint = points.value[points.value.length - 1]
  tempLine = L.polyline([lastPoint, e.latlng], {
    color: '#3388ff',
    weight: 2,
    dashArray: '5, 5',
    opacity: 0.6
  })
  measureLayer.addLayer(tempLine)
}

// Handle double click to finish
const handleDoubleClick = (e: L.LeafletMouseEvent) => {
  L.DomEvent.stopPropagation(e)
  finishMeasurement()
}

// Update line or polygon shape
const updateShape = () => {
  if (!measureLayer || points.value.length < 2) return

  // Remove old shape
  if (currentLine) measureLayer.removeLayer(currentLine)
  if (currentPolygon) measureLayer.removeLayer(currentPolygon)

  if (measureMode.value === 'distance') {
    currentLine = L.polyline(points.value, {
      color: '#3388ff',
      weight: 3
    })
    measureLayer.addLayer(currentLine)
  } else {
    currentPolygon = L.polygon(points.value, {
      color: '#3388ff',
      weight: 2,
      fillOpacity: 0.2
    })
    measureLayer.addLayer(currentPolygon)
    
    // Calculate area
    totalArea.value = calculateGeodesicArea(points.value)
  }
}

// Finish measurement
const finishMeasurement = () => {
  if (!props.map) return

  // Remove event listeners
  props.map.off('click', handleMapClick)
  props.map.off('mousemove', handleMouseMove)
  props.map.off('dblclick', handleDoubleClick)

  // Re-enable double-click zoom
  props.map.doubleClickZoom.enable()

  // Remove temp line
  if (tempLine && measureLayer) {
    measureLayer.removeLayer(tempLine)
    tempLine = null
  }

  isActive.value = false

  if (measureMode.value === 'distance' && totalDistance.value > 0) {
    ElMessage.success(`测量完成：总距离 ${displayDistance.value} ${currentUnitLabel.value}`)
    emit('measurement-complete', { 
      type: 'distance', 
      value: totalDistance.value, 
      unit: 'm' 
    })
  } else if (measureMode.value === 'area' && totalArea.value > 0) {
    ElMessage.success(`测量完成：面积 ${displayArea.value} ${currentUnitLabel.value}`)
    emit('measurement-complete', { 
      type: 'area', 
      value: totalArea.value, 
      unit: 'm2' 
    })
  }
}

// Format distance for display
const formatDistance = (meters: number): string => {
  if (meters >= 1000) {
    return `${(meters / 1000).toFixed(2)} km`
  }
  return `${meters.toFixed(1)} m`
}

// Format segment distance with current unit
const formatSegmentDistance = (meters: number): string => {
  const unit = distanceUnits.find(u => u.value === currentUnit.value) || distanceUnits[0]
  return `${(meters * unit.factor).toFixed(2)} ${unit.value}`
}

// Clear measurement
const clearMeasurement = () => {
  if (props.map) {
    props.map.off('click', handleMapClick)
    props.map.off('mousemove', handleMouseMove)
    props.map.off('dblclick', handleDoubleClick)
    props.map.doubleClickZoom.enable()
  }

  if (measureLayer) {
    measureLayer.clearLayers()
  }

  points.value = []
  segments.value = []
  totalDistance.value = 0
  totalArea.value = 0
  currentLine = null
  currentPolygon = null
  tempLine = null
  markers = []
  isActive.value = false
  measureMode.value = null
}

// Close panel
const closePanel = () => {
  clearMeasurement()
  showPanel.value = false
}

// Watch for map changes
watch(() => props.mapReady, (ready) => {
  if (ready) {
    initMeasurement()
  }
})

onMounted(() => {
  if (props.mapReady) {
    initMeasurement()
  }
})

onUnmounted(() => {
  clearMeasurement()
  if (measureLayer && props.map) {
    props.map.removeLayer(measureLayer)
  }
})
</script>

<template>
  <div class="leaflet-measure-widget">
    <!-- Distance Measurement Button -->
    <div class="button-container">
      <el-tooltip content="距离测量" placement="right">
        <el-button
          class="control-button"
          :type="measureMode === 'distance' ? 'warning' : 'primary'"
          circle
          :disabled="!mapReady"
          @click="startDistanceMeasure"
        >
          <el-icon><ScaleToOriginal /></el-icon>
        </el-button>
      </el-tooltip>
    </div>
    
    <!-- Area Measurement Button -->
    <div class="button-container">
      <el-tooltip content="面积测量" placement="right">
        <el-button
          class="control-button"
          :type="measureMode === 'area' ? 'warning' : 'primary'"
          circle
          :disabled="!mapReady"
          @click="startAreaMeasure"
        >
          <el-icon><FullScreen /></el-icon>
        </el-button>
      </el-tooltip>
    </div>

    <!-- Results Panel -->
    <div v-if="showPanel" class="measure-panel">
      <div class="panel-header">
        <span>{{ measureMode === 'distance' ? '距离测量' : '面积测量' }}</span>
        <el-button text size="small" @click="closePanel">
          <el-icon><Close /></el-icon>
        </el-button>
      </div>

      <div class="panel-content">
        <!-- Unit Selection -->
        <div class="unit-select">
          <label>单位：</label>
          <el-select v-model="currentUnit" size="small" style="width: 120px">
            <template v-if="measureMode === 'distance'">
              <el-option
                v-for="unit in distanceUnits"
                :key="unit.value"
                :label="unit.label"
                :value="unit.value"
              />
            </template>
            <template v-else>
              <el-option
                v-for="unit in areaUnits"
                :key="unit.value"
                :label="unit.label"
                :value="unit.value"
              />
            </template>
          </el-select>
        </div>

        <!-- Total Result -->
        <div class="total-result">
          <template v-if="measureMode === 'distance'">
            <div class="result-value">{{ displayDistance }}</div>
            <div class="result-unit">{{ currentUnitLabel }}</div>
          </template>
          <template v-else>
            <div class="result-value">{{ displayArea }}</div>
            <div class="result-unit">{{ currentUnitLabel }}</div>
          </template>
        </div>

        <!-- Segments List (for distance) -->
        <div v-if="measureMode === 'distance' && segments.length > 0" class="segments-list">
          <div class="segments-header">分段距离：</div>
          <div
            v-for="(seg, index) in segments"
            :key="index"
            class="segment-item"
          >
            <span class="segment-index">{{ index + 1 }}</span>
            <span class="segment-distance">{{ formatSegmentDistance(seg.distance) }}</span>
          </div>
        </div>

        <!-- Instructions -->
        <div v-if="isActive" class="instructions">
          <span v-if="points.length === 0">点击地图开始测量</span>
          <span v-else-if="measureMode === 'distance'">继续点击添加点，双击完成</span>
          <span v-else>继续点击添加顶点，双击完成</span>
        </div>

        <!-- Actions -->
        <div class="actions">
          <el-button size="small" @click="clearMeasurement">
            <el-icon><Delete /></el-icon>
            清除
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.leaflet-measure-widget {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 0;
}

/* Ensure buttons match other toolbar buttons */
.leaflet-measure-widget > .button-container {
  margin-bottom: 10px;
  width: 40px !important;
  height: 40px !important;
  display: flex;
  justify-content: center;
  align-items: center;
}

.leaflet-measure-widget .control-button {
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

.leaflet-measure-widget .control-button :deep(.el-icon) {
  font-size: 16px !important;
  width: 16px !important;
  height: 16px !important;
  line-height: 1 !important;
  margin: 0 !important;
}

.measure-panel {
  position: fixed;
  top: 150px;
  left: 80px;
  width: 220px;
  background: var(--el-bg-color);
  border-radius: 8px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.2);
  z-index: 2500;
  border: 1px solid var(--el-border-color);
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  border-bottom: 1px solid var(--el-border-color);
  font-weight: 600;
  font-size: 14px;
  color: var(--el-text-color-primary);
}

.panel-content {
  padding: 12px;
}

.unit-select {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.unit-select label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.total-result {
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 12px;
  background: var(--el-fill-color-light);
  border-radius: 6px;
  margin-bottom: 12px;
}

.result-value {
  font-size: 24px;
  font-weight: 600;
  color: var(--el-color-primary);
}

.result-unit {
  font-size: 14px;
  color: var(--el-text-color-regular);
}

.segments-list {
  max-height: 150px;
  overflow-y: auto;
  margin-bottom: 12px;
}

.segments-header {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-bottom: 6px;
}

.segment-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 8px;
  font-size: 12px;
}

.segment-index {
  width: 20px;
  height: 20px;
  background: var(--el-color-primary);
  color: var(--el-color-white);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
}

.segment-distance {
  color: var(--el-text-color-primary);
}

.instructions {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  text-align: center;
  padding: 8px;
  background: var(--el-fill-color-light);
  border-radius: 4px;
  margin-bottom: 12px;
}

.actions {
  display: flex;
  justify-content: center;
}
</style>

<style>
/* Global styles for measurement labels */
.measure-label {
  background: transparent;
  border: none;
}

.segment-label {
  background: rgba(255, 255, 255, 0.9);
  padding: 2px 6px;
  border-radius: 3px;
  font-size: 11px;
  color: #333;
  white-space: nowrap;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.2);
}

.dark .segment-label {
  background: rgba(0, 0, 0, 0.55);
  color: rgba(255, 255, 255, 0.92);
}
</style>
