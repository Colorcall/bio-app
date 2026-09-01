<template>
  <div class="export-widget">
    <el-card class="widget-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span>数据导出</span>
          <el-button text @click="visible = !visible">
            <Icon :icon="visible ? 'ep:arrow-up' : 'ep:arrow-down'" />
          </el-button>
        </div>
      </template>
      
      <div v-show="visible" class="widget-content">
        <el-form :model="exportForm" label-width="80px" size="small">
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
              <el-option label="GCJ-02 (火星坐标)" value="GCJ-02" />
            </el-select>
          </el-form-item>
          
          <el-form-item label="包含属性">
            <el-switch v-model="exportForm.includeProperties" />
          </el-form-item>
          
          <el-form-item>
            <el-button type="primary" @click="handleExport" :loading="exporting">
              <Icon icon="ep:download" class="mr-5px" />
              导出数据
            </el-button>
            <el-button @click="resetForm">重置</el-button>
          </el-form-item>
        </el-form>
        
        <el-alert
          v-if="selectedCount > 0"
          :title="`已选中 ${selectedCount} 个要素`"
          type="info"
          :closable="false"
          class="mb-10px"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import * as ExportApi from '@/api/webgis/export'

const props = defineProps({
  mapView: {
    type: Object,
    default: null
  },
  selectedFeatures: {
    type: Array,
    default: () => []
  }
})

const visible = ref(true)
const exporting = ref(false)

const exportForm = reactive({
  format: 'geojson',
  fileName: 'export_data',
  scope: 'selected',
  crs: 'EPSG:4326',
  includeProperties: true
})

const selectedCount = computed(() => props.selectedFeatures?.length || 0)

const resetForm = () => {
  exportForm.format = 'geojson'
  exportForm.fileName = 'export_data'
  exportForm.scope = 'selected'
  exportForm.crs = 'EPSG:4326'
  exportForm.includeProperties = true
}

const collectFeatures = async () => {
  const features: any[] = []
  
  if (exportForm.scope === 'selected') {
    if (!props.selectedFeatures || props.selectedFeatures.length === 0) {
      ElMessage.warning('没有选中的要素，请先选择要素')
      return null
    }
    
    props.selectedFeatures.forEach((feature: any) => {
      features.push({
        type: 'Feature',
        geometry: feature.geometry?.toJSON ? feature.geometry.toJSON() : feature.geometry,
        properties: exportForm.includeProperties ? (feature.attributes || {}) : {}
      })
    })
  } else if (exportForm.scope === 'visible') {
    if (!props.mapView) {
      ElMessage.warning('地图未初始化')
      return null
    }
    
    // Query all visible layers for features in current extent
    const extent = props.mapView.extent
    
    // Check for WMS layers (GeoServer)
    const wmsLayers = props.mapView.map.allLayers.filter((layer: any) => 
      layer.visible && (layer.type === 'wms' || layer.type === 'tile')
    )
    
    // Check for feature layers
    const featureLayers = props.mapView.map.allLayers.filter((layer: any) => 
      layer.visible && layer.type === 'feature' && typeof layer.queryFeatures === 'function'
    )
    
    if (wmsLayers.length === 0 && featureLayers.length === 0) {
      ElMessage.warning('当前没有可见的图层')
      return null
    }
    
    // Return special marker for WMS layers to trigger WFS export
    if (wmsLayers.length > 0) {
      return { useWfs: true, extent, layers: wmsLayers }
    }
    
    // Query feature layers normally
    for (const layer of featureLayers) {
      try {
        const query = layer.createQuery()
        query.geometry = extent
        query.spatialRelationship = 'intersects'
        query.returnGeometry = true
        query.outFields = ['*']
        
        const result = await layer.queryFeatures(query)
        result.features.forEach((feature: any) => {
          features.push({
            type: 'Feature',
            geometry: feature.geometry?.toJSON ? feature.geometry.toJSON() : feature.geometry,
            properties: exportForm.includeProperties ? (feature.attributes || {}) : {}
          })
        })
      } catch (error) {
        console.warn(`Failed to query layer ${layer.title}:`, error)
      }
    }
    
    if (features.length === 0) {
      ElMessage.warning('当前可见范围内没有要素')
      return null
    }
  } else if (exportForm.scope === 'all') {
    ElMessage.warning('全部数据导出功能需要在图层管理中使用')
    return null
  }
  
  return features
}

const handleExport = async () => {
  const result = await collectFeatures()
  if (!result) return
  
  exporting.value = true
  
  try {
    let response: any
    
    // Check if we need to use WFS export for WMS layers
    if (result.useWfs) {
      // Export WMS layers via WFS
      const wmsLayer = result.layers[0] // Use first WMS layer
      
      // Extract layer info from WMS layer
      const layerName = wmsLayer.sublayers?.items?.[0]?.name || wmsLayer.title
      
      // Build BBOX from extent
      const bbox = `${result.extent.xmin},${result.extent.ymin},${result.extent.xmax},${result.extent.ymax}`
      
      // Get datasource ID from layer properties (assuming it's stored)
      const datasourceId = wmsLayer.datasourceId || 1 // Default to 1 if not set
      
      const wfsExportData: ExportApi.WfsExportRequest = {
        datasourceId: datasourceId,
        typeName: layerName,
        format: exportForm.format as 'geojson' | 'kml' | 'csv',
        filename: exportForm.fileName,
        bbox: bbox,
        crs: exportForm.crs,
        includeProperties: exportForm.includeProperties,
        maxFeatures: 1000
      }
      
      response = await ExportApi.exportFromWfs(wfsExportData)
      
      ElMessage.success(`成功从 WFS 导出数据`)
    } else {
      // Normal feature export
      const features = result
      const exportData: ExportApi.ExportRequest = {
        format: exportForm.format as 'geojson' | 'kml' | 'csv',
        features: features,
        filename: exportForm.fileName,
        crs: exportForm.crs,
        includeProperties: exportForm.includeProperties
      }
      
      if (exportForm.format === 'geojson') {
        response = await ExportApi.exportGeoJSON(exportData)
      } else if (exportForm.format === 'kml') {
        response = await ExportApi.exportKML(exportData)
      } else if (exportForm.format === 'csv') {
        response = await ExportApi.exportCSV(exportData)
      }
      
      ElMessage.success(`成功导出 ${features.length} 个要素`)
    }
    
    // Create download link
    const contentType = 
      exportForm.format === 'geojson' ? 'application/json' : 
      exportForm.format === 'kml' ? 'application/vnd.google-earth.kml+xml' : 
      'text/csv'
    
    const blob = new Blob([typeof response === 'string' ? response : JSON.stringify(response)], { 
      type: contentType
    })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${exportForm.fileName}.${exportForm.format}`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
  } catch (error: any) {
    console.error('Export failed:', error)
    ElMessage.error('导出失败: ' + (error.message || '未知错误'))
  } finally {
    exporting.value = false
  }
}
</script>

<style scoped lang="scss">
.export-widget {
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
</style>
