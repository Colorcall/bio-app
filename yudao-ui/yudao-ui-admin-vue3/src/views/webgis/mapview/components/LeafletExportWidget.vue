<template>
  <div class="leaflet-export-widget">
    <!-- Layer Selection -->
    <el-form :model="exportForm" label-width="80px" size="small">
          <el-form-item label="选择图层">
            <el-select v-model="exportForm.layerId" placeholder="选择要导出的图层" @change="onLayerChange">
              <el-option 
                v-for="layer in availableLayers" 
                :key="layer.id" 
                :label="layer.name" 
                :value="layer.id"
              >
                <span>{{ layer.name }}</span>
                <el-tag size="small" class="ml-10px">{{ layer.serviceType?.toUpperCase() || 'WMS' }}</el-tag>
              </el-option>
            </el-select>
          </el-form-item>
          
          <el-form-item label="导出格式">
            <el-select v-model="exportForm.format" placeholder="选择格式">
              <el-option label="GeoJSON" value="geojson" />
              <el-option label="KML" value="kml" />
              <el-option label="CSV" value="csv" />
            </el-select>
          </el-form-item>
          
          <el-form-item label="文件名">
            <el-input v-model="exportForm.fileName" placeholder="export_data" />
          </el-form-item>
          
          <el-form-item label="导出范围">
            <el-radio-group v-model="exportForm.scope">
              <el-radio label="selected">选中要素</el-radio>
              <el-radio label="visible">可见范围</el-radio>
              <el-radio label="all">全部数据</el-radio>
            </el-radio-group>
          </el-form-item>
          
          <el-form-item label="坐标系">
            <el-select v-model="exportForm.crs" placeholder="选择坐标系">
              <el-option label="WGS84 (EPSG:4326)" value="EPSG:4326" />
              <el-option label="Web Mercator (EPSG:3857)" value="EPSG:3857" />
            </el-select>
          </el-form-item>
          
          <el-form-item label="包含属性">
            <el-switch v-model="exportForm.includeProperties" />
          </el-form-item>
          
          <el-form-item>
            <el-button type="success" @click="toggleSelectMode" :class="{ 'is-active': selectModeActive }">
              <Icon icon="ep:pointer" class="mr-5px" />
              {{ selectModeActive ? '取消选择' : '选择要素' }}
            </el-button>
          </el-form-item>
          
          <el-form-item>
            <el-button type="primary" @click="handleExport" :loading="exporting" :disabled="!canExport">
              <Icon icon="ep:download" class="mr-5px" />
              导出数据
            </el-button>
            <el-button @click="resetForm">重置</el-button>
          </el-form-item>
          
          <el-form-item v-if="selectedFeatures.length > 0">
            <el-alert
              :title="'已选中 ' + selectedFeatures.length + ' 个要素'"
              type="info"
              :closable="false"
            />
          </el-form-item>
          
          <el-form-item v-if="!hasWfsLayers">
            <el-alert
              title="提示：WMS图层需要对应的WFS服务才能导出数据"
              type="warning"
              :closable="false"
            />
          </el-form-item>
        </el-form>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import L from 'leaflet'
import { getTenantId } from '@/utils/auth'

interface LayerInfo {
  id: number
  name: string
  serviceType?: string
  workspace?: string
  layerName?: string
  originalGeoJSON?: any
  leaflet?: L.Layer
}

const props = defineProps<{
  map: L.Map | null
  mapReady: boolean
  wmsLayers: LayerInfo[]
}>()

const emit = defineEmits(['features-selected'])

const visible = ref(true)
const exporting = ref(false)
const selectModeActive = ref(false)
const selectedFeatures = ref<any[]>([])
const selectionLayer = ref<L.GeoJSON | null>(null)

const exportForm = reactive({
  layerId: null as number | null,
  format: 'geojson',
  fileName: 'export_data',
  scope: 'all',
  crs: 'EPSG:4326',
  includeProperties: true
})

const availableLayers = computed(() => {
  // Show all layers - WMS layers can be exported via backend WFS endpoint
  return props.wmsLayers || []
})

const hasWfsLayers = computed(() => {
  // Check if any layer has direct GeoJSON data
  return props.wmsLayers?.some(l => l.serviceType === 'wfs' || l.originalGeoJSON) || false
})

const selectedLayer = computed(() => {
  if (!exportForm.layerId) return null
  return props.wmsLayers?.find(l => l.id === exportForm.layerId) || null
})

const canExport = computed(() => {
  if (!exportForm.layerId) return false
  if (exportForm.scope === 'selected' && selectedFeatures.value.length === 0) return false
  return true
})

const onLayerChange = () => {
  selectedFeatures.value = []
  layerGeoJSON.value = null
  clearSelectionHighlight()
}

const resetForm = () => {
  exportForm.format = 'geojson'
  exportForm.fileName = 'export_data'
  exportForm.scope = 'all'
  exportForm.crs = 'EPSG:4326'
  exportForm.includeProperties = true
  selectedFeatures.value = []
  layerGeoJSON.value = null
  clearSelectionHighlight()
}

const clearSelectionHighlight = () => {
  if (selectionLayer.value && props.map) {
    props.map.removeLayer(selectionLayer.value)
    selectionLayer.value = null
  }
}

const layerGeoJSON = ref<any>(null)
const loadingLayerData = ref(false)

const toggleSelectMode = async () => {
  if (!props.map) {
    ElMessage.warning('地图未初始化')
    return
  }
  
  if (!selectedLayer.value) {
    ElMessage.warning('请先选择一个图层')
    return
  }
  
  // If turning off selection mode
  if (selectModeActive.value) {
    selectModeActive.value = false
    props.map.getContainer().style.cursor = ''
    props.map.off('click', handleMapClick)
    return
  }
  
  // If layer doesn't have local data, fetch it first
  const layer = selectedLayer.value
  if (!layer.originalGeoJSON?.features?.length) {
    loadingLayerData.value = true
    try {
      ElMessage.info('正在加载图层数据...')
      const features = await fetchWfsData(layer)
      layerGeoJSON.value = { type: 'FeatureCollection', features }
      ElMessage.success(`已加载 ${features.length} 个要素`)
    } catch (error: any) {
      ElMessage.error('加载图层数据失败: ' + (error.message || '未知错误'))
      loadingLayerData.value = false
      return
    }
    loadingLayerData.value = false
  } else {
    layerGeoJSON.value = layer.originalGeoJSON
  }
  
  selectModeActive.value = true
  props.map.getContainer().style.cursor = 'crosshair'
  props.map.on('click', handleMapClick)
  ElMessage.info('点击地图选择要素，再次点击按钮退出选择模式')
}

const handleMapClick = (e: L.LeafletMouseEvent) => {
  if (!selectedLayer.value || !layerGeoJSON.value) return
  
  const clickPoint = e.latlng
  const features = layerGeoJSON.value.features || []
  
  // Find features at click location
  for (const feature of features) {
    if (isPointInFeature(clickPoint, feature)) {
      const existingIndex = selectedFeatures.value.findIndex(f => 
        JSON.stringify(f.geometry) === JSON.stringify(feature.geometry)
      )
      
      if (existingIndex >= 0) {
        // Deselect
        selectedFeatures.value.splice(existingIndex, 1)
      } else {
        // Select
        selectedFeatures.value.push(feature)
      }
      
      updateSelectionHighlight()
      break
    }
  }
}

const isPointInFeature = (point: L.LatLng, feature: any): boolean => {
  if (!feature.geometry) return false
  
  const type = feature.geometry.type
  const coords = feature.geometry.coordinates
  
  if (type === 'Point') {
    const dist = point.distanceTo(L.latLng(coords[1], coords[0]))
    return dist < 50 // 50 meter tolerance
  } else if (type === 'Polygon' || type === 'MultiPolygon') {
    // Use simple bounding box check for now
    const geoJsonLayer = L.geoJSON(feature)
    const bounds = geoJsonLayer.getBounds()
    return bounds.contains(point)
  } else if (type === 'LineString' || type === 'MultiLineString') {
    const geoJsonLayer = L.geoJSON(feature)
    const bounds = geoJsonLayer.getBounds()
    return bounds.pad(0.1).contains(point)
  }
  
  return false
}

const updateSelectionHighlight = () => {
  clearSelectionHighlight()
  
  if (!props.map || selectedFeatures.value.length === 0) return
  
  const featureCollection = {
    type: 'FeatureCollection',
    features: selectedFeatures.value
  }
  
  selectionLayer.value = L.geoJSON(featureCollection as any, {
    style: {
      color: '#ff6600',
      weight: 3,
      opacity: 1,
      fillColor: '#ff6600',
      fillOpacity: 0.3
    },
    pointToLayer: (feature, latlng) => {
      return L.circleMarker(latlng, {
        radius: 8,
        color: '#ff6600',
        weight: 3,
        fillColor: '#ff6600',
        fillOpacity: 0.5
      })
    }
  })
  
  selectionLayer.value.addTo(props.map)
}

const fetchWfsData = async (layer: LayerInfo, bbox?: string): Promise<any[]> => {
  // Fetch data from backend WFS endpoint
  const typeName = `${layer.workspace}:${layer.layerName}`
  const tenantId = String(getTenantId() || '1')
  
  const params = new URLSearchParams({
    service: 'WFS',
    version: '1.1.0',
    request: 'GetFeature',
    typeName: typeName,
    outputFormat: 'application/json',
    srsName: 'EPSG:4326'
  })
  
  if (bbox) {
    params.append('bbox', bbox)
  }
  
  const response = await fetch(`/admin-api/webgis/geoserver/wfs?${params.toString()}`, {
    headers: {
      'tenant-id': tenantId,
      'Authorization': `Bearer ${localStorage.getItem('ACCESS_TOKEN') || ''}`
    }
  })
  
  if (!response.ok) {
    throw new Error(`WFS request failed: ${response.status}`)
  }
  
  const geojson = await response.json()
  return geojson.features || []
}

const handleExport = async () => {
  if (!selectedLayer.value) {
    ElMessage.warning('请选择要导出的图层')
    return
  }
  
  exporting.value = true
  
  try {
    let features: any[] = []
    const layer = selectedLayer.value
    
    // Check if we have cached data or layer has local GeoJSON data
    const cachedData = layerGeoJSON.value?.features
    const hasLocalData = cachedData?.length > 0 || layer.originalGeoJSON?.features?.length > 0
    const localFeatures = cachedData || layer.originalGeoJSON?.features || []
    
    if (exportForm.scope === 'selected') {
      features = selectedFeatures.value
    } else if (exportForm.scope === 'visible') {
      if (!props.map) {
        ElMessage.warning('地图未初始化')
        return
      }
      
      const bounds = props.map.getBounds()
      const bbox = `${bounds.getWest()},${bounds.getSouth()},${bounds.getEast()},${bounds.getNorth()}`
      
      if (hasLocalData) {
        // Filter local data by bounds
        features = localFeatures.filter((f: any) => {
          if (!f.geometry) return false
          const geoJsonLayer = L.geoJSON(f)
          const featureBounds = geoJsonLayer.getBounds()
          return bounds.intersects(featureBounds)
        })
      } else {
        // Fetch from WFS with bbox filter
        ElMessage.info('正在从 GeoServer 获取数据...')
        features = await fetchWfsData(layer, bbox)
      }
    } else {
      // All data
      if (hasLocalData) {
        features = localFeatures
      } else {
        // Fetch all data from WFS
        ElMessage.info('正在从 GeoServer 获取数据...')
        features = await fetchWfsData(layer)
      }
    }
    
    if (features.length === 0) {
      ElMessage.warning('没有可导出的要素')
      return
    }
    
    // Process features based on export settings
    const exportFeatures = features.map((f: any) => ({
      type: 'Feature',
      geometry: f.geometry,
      properties: exportForm.includeProperties ? (f.properties || {}) : {}
    }))
    
    const featureCollection = {
      type: 'FeatureCollection',
      features: exportFeatures
    }
    
    // Generate file content based on format
    let content: string
    let mimeType: string
    let fileExt: string
    
    if (exportForm.format === 'geojson') {
      content = JSON.stringify(featureCollection, null, 2)
      mimeType = 'application/json'
      fileExt = 'geojson'
    } else if (exportForm.format === 'kml') {
      content = convertToKML(featureCollection)
      mimeType = 'application/vnd.google-earth.kml+xml'
      fileExt = 'kml'
    } else {
      content = convertToCSV(exportFeatures)
      mimeType = 'text/csv'
      fileExt = 'csv'
    }
    
    // Download file
    const blob = new Blob([content], { type: mimeType })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${exportForm.fileName}.${fileExt}`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    
    ElMessage.success(`成功导出 ${features.length} 个要素`)
  } catch (error: any) {
    console.error('Export failed:', error)
    ElMessage.error('导出失败: ' + (error.message || '未知错误'))
  } finally {
    exporting.value = false
  }
}

const convertToKML = (featureCollection: any): string => {
  let kml = '<?xml version="1.0" encoding="UTF-8"?>\n'
  kml += '<kml xmlns="http://www.opengis.net/kml/2.2">\n'
  kml += '<Document>\n'
  kml += `<name>${exportForm.fileName}</name>\n`
  
  for (const feature of featureCollection.features) {
    kml += '<Placemark>\n'
    
    if (feature.properties?.name) {
      kml += `<name>${feature.properties.name}</name>\n`
    }
    
    if (feature.geometry) {
      const type = feature.geometry.type
      const coords = feature.geometry.coordinates
      
      if (type === 'Point') {
        kml += `<Point><coordinates>${coords[0]},${coords[1]}</coordinates></Point>\n`
      } else if (type === 'LineString') {
        kml += '<LineString><coordinates>'
        kml += coords.map((c: number[]) => `${c[0]},${c[1]}`).join(' ')
        kml += '</coordinates></LineString>\n'
      } else if (type === 'Polygon') {
        kml += '<Polygon><outerBoundaryIs><LinearRing><coordinates>'
        kml += coords[0].map((c: number[]) => `${c[0]},${c[1]}`).join(' ')
        kml += '</coordinates></LinearRing></outerBoundaryIs></Polygon>\n'
      }
    }
    
    kml += '</Placemark>\n'
  }
  
  kml += '</Document>\n</kml>'
  return kml
}

const convertToCSV = (features: any[]): string => {
  if (features.length === 0) return ''
  
  // Get all property keys
  const allKeys = new Set<string>()
  features.forEach(f => {
    Object.keys(f.properties || {}).forEach(k => allKeys.add(k))
  })
  
  const headers = ['geometry_type', 'geometry_wkt', ...Array.from(allKeys)]
  
  let csv = headers.join(',') + '\n'
  
  for (const feature of features) {
    const row: string[] = []
    
    // Geometry type
    row.push(feature.geometry?.type || '')
    
    // Simple WKT representation
    let wkt = ''
    if (feature.geometry) {
      const type = feature.geometry.type
      const coords = feature.geometry.coordinates
      if (type === 'Point') {
        wkt = `POINT(${coords[0]} ${coords[1]})`
      } else if (type === 'LineString') {
        wkt = `LINESTRING(${coords.map((c: number[]) => `${c[0]} ${c[1]}`).join(', ')})`
      } else if (type === 'Polygon') {
        wkt = `POLYGON((${coords[0].map((c: number[]) => `${c[0]} ${c[1]}`).join(', ')}))`
      }
    }
    row.push(`"${wkt}"`)
    
    // Properties
    for (const key of allKeys) {
      const value = feature.properties?.[key] ?? ''
      row.push(`"${String(value).replace(/"/g, '""')}"`)
    }
    
    csv += row.join(',') + '\n'
  }
  
  return csv
}

onUnmounted(() => {
  if (props.map) {
    props.map.off('click', handleMapClick)
    props.map.getContainer().style.cursor = ''
  }
  clearSelectionHighlight()
})
</script>

<style scoped lang="scss">
.leaflet-export-widget {
  margin-bottom: 10px;
}

.widget-card {
  :deep(.el-card__header) {
    padding: 10px 15px;
  }
  
  :deep(.el-card__body) {
    padding: 15px;
  }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
}

.widget-content {
  .el-form-item {
    margin-bottom: 15px;
  }
}

.is-active {
  background-color: #e6a23c !important;
  border-color: #e6a23c !important;
}
</style>
