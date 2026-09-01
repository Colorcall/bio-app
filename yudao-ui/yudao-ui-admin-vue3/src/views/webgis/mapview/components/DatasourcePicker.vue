<template>
  <div class="datasource-picker">
    <el-form label-position="top" size="small">
      <el-form-item label="选择数据源">
        <el-select 
          v-model="selectedDatasource" 
          filterable 
          placeholder="选择数据源" 
          @change="handleChange"
          style="width: 100%"
          :loading="loading"
        >
          <el-option
            v-for="item in datasourceList"
            :key="item.id"
            :label="item.name"
            :value="item.id"
          >
            <div style="display: flex; justify-content: space-between; align-items: center">
              <span>{{ item.name }}</span>
              <el-tag size="small" :type="getTypeColor(item.type)">{{ item.type }}</el-tag>
            </div>
          </el-option>
        </el-select>
      </el-form-item>
      
      <div v-if="currentDatasource" class="datasource-detail">
        <div class="datasource-info">
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="类型">{{ currentDatasource.type }}</el-descriptions-item>
            <el-descriptions-item label="URL">{{ currentDatasource.url }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="currentDatasource.enabled ? 'success' : 'danger'">
                {{ currentDatasource.enabled ? '启用' : '禁用' }}
              </el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </div>
        
        <div class="datasource-actions" style="margin-top: 10px;">
          <el-button type="primary" size="small" @click="activateDatasource" :disabled="!mapReady || isActive">
            {{ isActive ? '当前使用中' : '切换到此数据源' }}
          </el-button>
          <el-button type="info" size="small" @click="testDatasourceConnection" :disabled="!mapReady">
            测试连接
          </el-button>
          <el-button type="success" size="small" @click="showPreview" :disabled="!currentDatasource">
            预览
          </el-button>
        </div>
      </div>
    </el-form>
  </div>
  
  <!-- 数据源预览对话框 -->
  <el-dialog v-model="previewDialogVisible" title="图层预览" width="750px" destroy-on-close>
    <div v-if="loading" class="preview-loading">
      <el-skeleton :rows="6" animated />
    </div>
    <div v-else-if="previewError" class="preview-error">
      <el-empty description="无法加载预览数据" />
      <div class="error-message">{{ previewErrorMessage }}</div>
    </div>
    <div v-else>
      <div class="preview-header">
        <h3>{{ currentDatasource?.name || '数据源' }}</h3>
        <div class="datasource-meta">
          <el-tag size="small">{{ currentDatasource?.type || '未知类型' }}</el-tag>
          <span>{{ currentDatasource?.url || '' }}</span>
        </div>
      </div>
      <div class="preview-content">
        <div class="preview-map" ref="previewMapContainer">
          <!-- Map will be rendered here -->
          <div v-if="!previewMapLoaded" class="map-loading">
            <el-icon class="is-loading"><Loading /></el-icon>
            <span>加载地图预览中...</span>
          </div>
        </div>
        <div class="preview-layers" v-if="previewLayers.length > 0">
          <h4>包含图层:</h4>
          <ul class="layer-list">
            <li v-for="layer in previewLayers" :key="layer.id" class="layer-item">
              <el-checkbox v-model="layer.visible" @change="togglePreviewLayer(layer.id)">
                {{ layer.name }}
              </el-checkbox>
            </li>
          </ul>
        </div>
        <div v-else class="no-layers">
          <el-empty description="未找到图层" />
        </div>
      </div>
    </div>
    <template #footer>
      <span class="dialog-footer">
        <el-button @click="previewDialogVisible = false">关闭</el-button>
        <el-button type="primary" @click="activateDatasource" :disabled="isActive">
          应用此数据源
        </el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, defineProps, defineEmits, watch, computed, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getDatasource, testConnection } from '@/api/webgis/datasource'
import { getLayerList } from '@/api/webgis/layer'
import { Loading } from '@element-plus/icons-vue'
import { loadArcGISApi } from '@/utils/arcgis-loader'

const props = defineProps({
  datasourceList: {
    type: Array,
    default: () => []
  },
  activeDatasourceId: {
    type: Number,
    default: null
  },
  mapReady: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['change', 'activate', 'test'])

// State
const selectedDatasource = ref(null)
const currentDatasource = ref(null)
const loading = ref(false)
const previewDialogVisible = ref(false)
const previewError = ref(false)
const previewErrorMessage = ref('')
const previewLayers = ref([])
const previewMapLoaded = ref(false)
const previewMapContainer = ref(null)

// Preview map reference
let previewMap = null
let previewMapView = null
let previewLayerInstances = new Map() // Store layer instances by ID

// Set initial selected datasource based on active datasource
watch(() => props.activeDatasourceId, (newVal) => {
  if (newVal && newVal !== selectedDatasource.value) {
    selectedDatasource.value = newVal
    fetchDatasourceDetails(newVal)
  }
}, { immediate: true })

// Computed property to check if the current datasource is active
const isActive = computed(() => {
  return currentDatasource.value && 
         props.activeDatasourceId && 
         currentDatasource.value.id === props.activeDatasourceId
})

// Watch for changes in selected datasource
watch(selectedDatasource, (newVal) => {
  if (newVal) {
    fetchDatasourceDetails(newVal)
  } else {
    currentDatasource.value = null
  }
})

// Get color for datasource type tag
const getTypeColor = (type) => {
  const typeMap = {
    'postgis': 'success',
    'mysql': 'primary',
    'oracle': 'warning',
    'mssql': 'info',
    'arcgis': 'danger',
    'wfs': 'success',
    'wms': 'primary'
  }
  return typeMap[type?.toLowerCase()] || ''
}

// Fetch datasource details
const fetchDatasourceDetails = async (id) => {
  if (!id) return
  
  loading.value = true
  try {
    const res = await getDatasource(id)
    if (res?.data) {
      currentDatasource.value = res.data
      emit('change', res.data)
    }
  } catch (error) {
    console.error('[DatasourcePicker] Failed to fetch datasource details:', error)
    ElMessage.error('获取数据源详情失败')
    currentDatasource.value = null
  } finally {
    loading.value = false
  }
}

// Handle datasource selection
const handleChange = (id) => {
  selectedDatasource.value = id
}

// Activate selected datasource
const activateDatasource = () => {
  if (!props.mapReady || !currentDatasource.value) {
    ElMessage.warning('地图尚未准备好或未选择数据源')
    return
  }
  
  if (!currentDatasource.value.enabled) {
    ElMessage.warning('不能切换到已禁用的数据源')
    return
  }
  
  // Confirm before switching datasource
  ElMessageBox.confirm(`确定要将数据源切换为 "${currentDatasource.value.name}" 吗?`, '切换数据源', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    emit('activate', currentDatasource.value)
  }).catch(() => {
    // User canceled
  })
}

// Test datasource connection
const testDatasourceConnection = async () => {
  if (!currentDatasource.value) {
    ElMessage.warning('请先选择数据源')
    return
  }
  
  try {
    loading.value = true
    await testConnection(currentDatasource.value.id)
    ElMessage.success('连接测试成功')
    emit('test', { id: currentDatasource.value.id, success: true })
  } catch (error) {
    console.error('[DatasourcePicker] Connection test failed:', error)
    ElMessage.error('连接测试失败')
    emit('test', { id: currentDatasource.value.id, success: false })
  } finally {
    loading.value = false
  }
}

// Show preview dialog
const showPreview = async () => {
  if (!currentDatasource.value) {
    ElMessage.warning('请先选择数据源')
    return
  }
  
  // Reset preview state
  previewDialogVisible.value = true
  previewError.value = false
  previewErrorMessage.value = ''
  previewLayers.value = []
  previewMapLoaded.value = false
  
  // Load preview data
  try {
    loading.value = true
    
    // Fetch layers for this datasource
    const res = await getLayerList({ datasourceId: currentDatasource.value.id })
    if (res?.data) {
      let layerData = Array.isArray(res.data) ? res.data : []
      if (!layerData.length && res.data?.list && Array.isArray(res.data.list)) {
        layerData = res.data.list
      }
      
      // Format layers for display
      previewLayers.value = layerData.map(layer => ({
        id: Number(layer.id || 0),
        name: layer.name || '未命名图层',
        type: layer.type || 'FeatureLayer',
        url: layer.url || '',
        visible: true // Default to visible in preview
      }))
      
      // Initialize preview map after dialog is shown
      setTimeout(() => {
        initPreviewMap()
      }, 300)
    }
  } catch (error) {
    console.error('[DatasourcePicker] Failed to load preview data:', error)
    previewError.value = true
    previewErrorMessage.value = `加载预览数据失败: ${error.message || '未知错误'}`
  } finally {
    loading.value = false
  }
}

// Initialize preview map
const initPreviewMap = async () => {
  try {
    // Ensure container exists
    if (!previewMapContainer.value) {
      console.error('[DatasourcePicker] Preview map container not found')
      return
    }
    
    // Clean up any existing map
    if (previewMapView) {
      previewMapView.destroy()
      previewMapView = null
    }
    if (previewMap) {
      previewMap = null
    }
    previewLayerInstances.clear()
    
    // Make sure ArcGIS API is loaded
    await loadArcGISApi()
    
    if (!window.require) {
      throw new Error('ArcGIS API not loaded properly')
    }
    
    // Load required modules
    window.require([
      'esri/Map',
      'esri/views/MapView',
      'esri/layers/FeatureLayer',
      'esri/layers/TileLayer',
      'esri/layers/MapImageLayer',
      'esri/layers/WMSLayer',
      'esri/Basemap'
    ], (Map, MapView, FeatureLayer, TileLayer, MapImageLayer, WMSLayer, Basemap) => {
      // Create preview map
      previewMap = new Map({
        basemap: 'osm'
      })
      
      // Create map view
      previewMapView = new MapView({
        container: previewMapContainer.value,
        map: previewMap,
        center: [104.195, 35.675], // Center of China
        zoom: 4,
        ui: {
          components: ['zoom'] // Minimal UI
        }
      })
      
      // Add layers to map
      previewLayers.value.forEach(layer => {
        addLayerToPreviewMap(layer, { FeatureLayer, TileLayer, MapImageLayer, WMSLayer })
      })
      
      // Set map as loaded
      previewMapView.when(() => {
        previewMapLoaded.value = true
      })
    }, (error) => {
      console.error('[DatasourcePicker] Failed to load ArcGIS modules:', error)
      previewError.value = true
      previewErrorMessage.value = `加载地图模块失败: ${error.message || '未知错误'}`
    })
  } catch (error) {
    console.error('[DatasourcePicker] Error initializing preview map:', error)
    previewError.value = true
    previewErrorMessage.value = `初始化预览地图失败: ${error.message || '未知错误'}`
  }
}

// Add layer to preview map
const addLayerToPreviewMap = (layer, modules) => {
  if (!previewMap || !layer.url) return
  
  try {
    const { FeatureLayer, TileLayer, MapImageLayer, WMSLayer } = modules
    let layerInstance = null
    
    // Create layer based on type
    switch (layer.type.toLowerCase()) {
      case 'featurelayer':
        layerInstance = new FeatureLayer({
          url: layer.url,
          visible: layer.visible,
          title: layer.name
        })
        break
      case 'tilelayer':
        layerInstance = new TileLayer({
          url: layer.url,
          visible: layer.visible,
          title: layer.name
        })
        break
      case 'mapimagelayer':
        layerInstance = new MapImageLayer({
          url: layer.url,
          visible: layer.visible,
          title: layer.name
        })
        break
      case 'wmslayer':
        layerInstance = new WMSLayer({
          url: layer.url,
          visible: layer.visible,
          title: layer.name
        })
        break
      default:
        // Default to FeatureLayer for unknown types
        layerInstance = new FeatureLayer({
          url: layer.url,
          visible: layer.visible,
          title: layer.name
        })
    }
    
    // Add layer to map
    previewMap.add(layerInstance)
    
    // Store reference
    previewLayerInstances.set(layer.id, layerInstance)
  } catch (error) {
    console.error(`[DatasourcePicker] Error adding layer ${layer.name} to preview map:`, error)
  }
}

// Toggle layer visibility in preview
const togglePreviewLayer = (layerId) => {
  const layer = previewLayers.value.find(l => l.id === layerId)
  if (!layer) return
  
  const layerInstance = previewLayerInstances.get(layerId)
  if (layerInstance) {
    layerInstance.visible = layer.visible
  }
}

// Clean up resources when component is unmounted
onBeforeUnmount(() => {
  if (previewMapView) {
    previewMapView.destroy()
    previewMapView = null
  }
  previewMap = null
  previewLayerInstances.clear()
})
</script>

<style scoped>
.datasource-picker {
  padding: 10px;
}

.datasource-detail {
  margin-top: 15px;
}

.datasource-info {
  margin-bottom: 10px;
}

.datasource-actions {
  display: flex;
  justify-content: space-between;
}

.preview-loading {
  padding: 20px;
}

.preview-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20px;
}

.error-message {
  color: #f56c6c;
  margin-top: 10px;
}

.preview-header {
  margin-bottom: 15px;
}

.datasource-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 5px;
  color: #606266;
  font-size: 14px;
}

.preview-content {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.preview-map {
  height: 300px;
  background-color: #f5f7fa;
  border-radius: 4px;
  position: relative;
  overflow: hidden;
}

.map-loading {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background-color: rgba(255, 255, 255, 0.7);
  z-index: 10;
}

.map-loading span {
  margin-top: 10px;
  color: #606266;
}

.preview-layers {
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 10px;
}

.layer-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.layer-item {
  padding: 5px 0;
  border-bottom: 1px solid #f0f0f0;
}

.layer-item:last-child {
  border-bottom: none;
}

.no-layers {
  padding: 20px;
  text-align: center;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>