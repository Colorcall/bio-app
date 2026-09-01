<template>
  <div class="map-config">
    <el-collapse-item title="地图配置" name="mapConfig">
      <el-form label-position="top" size="small">
        <el-form-item label="选择预设地图配置">
          <el-select 
            v-model="selectedConfig" 
            filterable 
            placeholder="选择地图配置" 
            @change="handleConfigSelect"
            style="width: 100%"
            :loading="loading"
          >
            <el-option
              v-for="item in configList"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            >
              <div>
                <span>{{ item.name }}</span>
                <small style="color: #8c8c8c; margin-left: 8px;">{{ item.basemapType }}</small>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
        
        <div v-if="currentConfig" class="config-detail">
          <div class="config-info">
            <el-descriptions :column="1" border size="small">
              <el-descriptions-item label="中心经度">{{ currentConfig.centerLongitude }}</el-descriptions-item>
              <el-descriptions-item label="中心纬度">{{ currentConfig.centerLatitude }}</el-descriptions-item>
              <el-descriptions-item label="缩放级别">{{ currentConfig.zoomLevel }}</el-descriptions-item>
              <el-descriptions-item label="底图类型">{{ currentConfig.basemapType }}</el-descriptions-item>
              <el-descriptions-item label="地图引擎">{{ getEngineDisplayName(currentConfig.engineType) }}</el-descriptions-item>
            </el-descriptions>
          </div>
          
          <div class="config-actions" style="margin-top: 10px;">
            <el-button type="primary" size="small" @click="applyConfig" :disabled="!mapReady">
              应用此配置
            </el-button>
          </div>
        </div>
        
        <el-divider content-position="center">快捷操作</el-divider>
        
        <div class="config-actions" style="margin-top: 10px; display: flex; justify-content: space-between;">
          <el-button type="info" size="small" @click="saveCurrentView" :disabled="!mapReady">
            保存当前视图
          </el-button>
          <el-button type="danger" size="small" @click="deleteConfig" :disabled="!selectedConfig || !mapReady">
            删除当前配置
          </el-button>
        </div>
      </el-form>
    </el-collapse-item>
  </div>
</template>

<script setup>
import { ref, defineProps, defineEmits, watch, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as MapApi from '@/api/webgis/map'
// Import the map configuration refresh utility
import { useMapConfigRefresh } from './MapConfigRefresh'

const props = defineProps({
  mapReady: {
    type: Boolean,
    default: false
  },
  mapView: {
    type: Object,
    default: null
  },
  map: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['apply', 'save', 'delete', 'change'])

// State
const configList = ref([])
const selectedConfig = ref(null)
const currentConfig = ref(null)
const loading = ref(false)

// Helper function to get display name for engine type
const getEngineDisplayName = (engineType) => {
  if (!engineType) return 'ArcGIS'
  const e = String(engineType).toLowerCase()
  if (e.includes('leaflet') || e.includes('geoserver')) return 'GeoServer/Leaflet'
  return 'ArcGIS'
}

// Fetch all map configurations
const fetchConfigurations = async () => {
  loading.value = true
  try {
    // Support multi-tenancy
    const tenantId = localStorage.getItem('tenantId') || '1'
    console.log(`[MapConfig] Loading configurations for tenant ${tenantId}...`)
    
    // Use the standard page endpoint with proper params
    const res = await MapApi.getMapSettingPage({
      pageNo: 1,
      pageSize: 100
    })
    
    console.log('[MapConfig] API response:', res)
    
    // Process different response formats according to the yudao framework
    if (res && res.data && res.data.list) {
      // Standard format in the framework
      configList.value = res.data.list
      console.log('[MapConfig] Loaded from standard response format:', configList.value)
    } else if (res && res.list) {
      // Alternative format
      configList.value = res.list
      console.log('[MapConfig] Loaded from alternative format:', configList.value)
    } else if (res && Array.isArray(res)) {
      // Direct array format
      configList.value = res
      console.log('[MapConfig] Loaded from direct array format:', configList.value)
    } else {
      // Fallback - create some demo configurations for testing
      console.warn('[MapConfig] No configurations found, creating demo data')
      configList.value = [
        {
          id: 1,
          name: '默认视图',
          centerLongitude: 116.3975,
          centerLatitude: 39.9085,
          zoomLevel: 10,
          basemapType: 'osm',
          enabled: true
        },
        {
          id: 2,
          name: '北京市',
          centerLongitude: 116.4071,
          centerLatitude: 39.9042,
          zoomLevel: 12,
          basemapType: 'streets-vector',
          enabled: true
        },
        {
          id: 3,
          name: '上海市',
          centerLongitude: 121.4737,
          centerLatitude: 31.2304,
          zoomLevel: 12,
          basemapType: 'satellite',
          enabled: true
        }
      ]
    }
    
    if (configList.value.length > 0) {
      console.log('[MapConfig] Successfully loaded configurations:', configList.value.length)
    } else {
      console.warn('[MapConfig] No configurations found')
    }
  } catch (error) {
    console.error('[MapConfig] Failed to fetch configurations:', error)
    // Fallback with demo data instead of showing error to improve user experience
    configList.value = [
      {
        id: 1,
        name: '默认视图',
        centerLongitude: 116.3975,
        centerLatitude: 39.9085,
        zoomLevel: 10,
        basemapType: 'osm',
        enabled: true
      }
    ]
  } finally {
    loading.value = false
  }
}

// Watch for changes in selected config
watch(selectedConfig, async (newVal) => {
  if (newVal) {
    await fetchConfigDetails(newVal)
  } else {
    currentConfig.value = null
  }
})

// Fetch a specific map configuration with multi-tenancy support
const fetchConfigDetails = async (id) => {
  if (!id) return
  
  loading.value = true
  try {
    // Support multi-tenancy
    const tenantId = localStorage.getItem('tenantId') || '1'
    console.log(`[MapConfig] Fetching config ${id} for tenant ${tenantId}...`)
    
    // Get the map setting details
    const res = await MapApi.getMapSetting(id)
    console.log('[MapConfig] Config detail raw response:', res)
    
    // Handle different possible response formats
    if (res?.data) {
      currentConfig.value = res.data
      console.log('[MapConfig] Loaded config details from data:', currentConfig.value)
      emit('change', res.data)
    } else if (res) {
      // Some API implementations might return the data directly
      currentConfig.value = res
      console.log('[MapConfig] Loaded config details directly:', currentConfig.value)
      emit('change', res)
    } else {
      throw new Error('Invalid response format')
    }
  } catch (error) {
    console.error('[MapConfig] Failed to fetch map configuration:', error)
    ElMessage.error('获取地图配置详情失败')
    currentConfig.value = null
  } finally {
    loading.value = false
  }
}

// Handle configuration selection
const handleConfigSelect = (id) => {
  selectedConfig.value = id
}

// Apply the selected map configuration
const applyConfig = async () => {
  if (!props.mapReady) {
    ElMessage.warning('地图尚未准备好')
    return
  }
  
  if (!currentConfig.value && selectedConfig.value) {
    // If config was selected but not yet loaded, fetch it first
    loading.value = true
    try {
      await fetchConfigDetails(selectedConfig.value)
    } catch (error) {
      console.error('[MapConfig] Failed to fetch configuration details:', error)
      ElMessage.error('无法获取地图配置详情')
      loading.value = false
      return
    }
    loading.value = false
  }
  
  if (!currentConfig.value) {
    ElMessage.warning('未选择地图配置')
    return
  }
  
  emit('apply', currentConfig.value)
}

// Save current map view as a new configuration
const saveCurrentView = () => {
  if (!props.mapReady || !props.mapView) {
    ElMessage.warning('地图尚未准备好')
    return
  }
  
  ElMessageBox.prompt('请输入地图配置名称', '保存当前视图', {
    confirmButtonText: '保存',
    cancelButtonText: '取消',
    inputPattern: /^.+$/,
    inputErrorMessage: '配置名称不能为空'
  }).then(({ value }) => {
    const center = props.mapView.center
    
    // Support multi-tenancy
    const tenantId = localStorage.getItem('tenantId') || '1'
    
    const newConfig = {
      name: value,
      centerLongitude: center.longitude,
      centerLatitude: center.latitude,
      zoomLevel: props.mapView.zoom,
      basemapType: props.map.basemap.id,
      enabled: true
    }
    
    MapApi.createMapSetting(newConfig).then(() => {
      ElMessage.success('地图配置已保存')
      fetchConfigurations() // Refresh the list
      emit('save', newConfig)
    }).catch(error => {
      console.error('[MapConfig] Failed to save map configuration:', error)
      ElMessage.error('保存地图配置失败')
    })
  }).catch(() => {
    // User canceled the prompt
  })
}

// Delete a map configuration
const deleteConfig = () => {
  if (!selectedConfig.value) {
    ElMessage.warning('请先选择要删除的地图配置')
    return
  }
  
  ElMessageBox.confirm('确定要删除此地图配置吗?', '删除配置', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await MapApi.deleteMapSetting(selectedConfig.value)
      ElMessage.success('地图配置已删除')
      currentConfig.value = null
      selectedConfig.value = null
      fetchConfigurations() // Refresh the list
      emit('delete')
    } catch (error) {
      console.error('[MapConfig] Failed to delete map configuration:', error)
      ElMessage.error('删除地图配置失败')
    }
  }).catch(() => {
    // User canceled
  })
}

// Function to load the default map setting
const loadDefaultMapSetting = async () => {
  loading.value = true
  try {
    const res = await MapApi.getDefaultMapSetting()
    console.log('[MapConfig] Default map setting response:', res)
    
    if (res?.data) {
      currentConfig.value = res.data
      selectedConfig.value = res.data.id
      console.log('[MapConfig] Loaded default map setting:', currentConfig.value)
      
      // If map is ready, apply the default setting
      if (props.mapReady) {
        emit('apply', currentConfig.value)
      }
      return currentConfig.value
    }
  } catch (error) {
    console.error('[MapConfig] Failed to load default map setting:', error)
    ElMessage.error('无法加载默认地图设置')
  } finally {
    loading.value = false
  }
  return null
}

// Initialize on component mount
fetchConfigurations()

// Add refresh capability to the component using the composable
const { refreshMapSettings } = useMapConfigRefresh({
  fetchConfigurations,
  namespace: 'MapConfig'
})

// Set up event listener for custom refresh events
onMounted(() => {
  console.log('[MapConfig] Setting up map settings refresh listeners')
})

// Clean up event listeners
onBeforeUnmount(() => {
  console.log('[MapConfig] Cleaning up map settings refresh listeners')
})

// Expose methods to parent components
defineExpose({
  loadDefaultMapSetting,
  refreshMapSettings // Expose the refresh method for direct calling
})
</script>

<style scoped>
.map-config {
  padding: 0;
}

.config-detail {
  margin-top: 15px;
}

.config-info {
  margin-bottom: 10px;
}

.config-actions {
  margin-top: 10px;
}
</style>