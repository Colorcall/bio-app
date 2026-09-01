<template>
  <div class="map-config-widget">
    <el-collapse-item title="地图配置" name="mapConfig">
      <div class="map-config-list">
        <el-form label-position="top" size="small">
          <el-form-item label="选择预设地图配置">
            <el-select 
              v-model="selectedMapConfig" 
              filterable 
              placeholder="选择地图配置" 
              @change="handleConfigSelect"
              style="width: 100%"
              :loading="loading"
            >
              <el-option
                v-for="item in mapConfigList"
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
          
          <div v-if="currentMapConfig" class="map-config-detail">
            <div class="config-info">
              <el-descriptions :column="1" border size="small">
                <el-descriptions-item label="中心经度">{{ currentMapConfig.centerLongitude }}</el-descriptions-item>
                <el-descriptions-item label="中心纬度">{{ currentMapConfig.centerLatitude }}</el-descriptions-item>
                <el-descriptions-item label="缩放级别">{{ currentMapConfig.zoomLevel }}</el-descriptions-item>
                <el-descriptions-item label="底图类型">{{ currentMapConfig.basemapType }}</el-descriptions-item>
              </el-descriptions>
            </div>
            
            <div class="config-actions" style="margin-top: 10px;">
              <el-button type="primary" size="small" @click="applyConfig" :disabled="!mapReady">
                应用此配置
              </el-button>
              <el-button type="success" size="small" @click="updateCurrentConfig" :disabled="!mapReady">
                更新此配置
              </el-button>
            </div>
          </div>
          
          <el-divider content-position="center">快捷操作</el-divider>
          
          <div class="config-actions" style="margin-top: 10px; display: flex; justify-content: space-between;">
            <el-button type="info" size="small" @click="saveCurrentView" :disabled="!mapReady">
              保存当前视图
            </el-button>
            <el-button type="danger" size="small" @click="deleteConfig" :disabled="!selectedMapConfig || !mapReady">
              删除当前配置
            </el-button>
          </div>
        </el-form>
      </div>
    </el-collapse-item>
  </div>
</template>

<script setup lang="ts">
import { ref, defineProps, defineEmits, watch, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMapSetting, getMapSettingPage, createMapSetting, updateMapSetting, deleteMapSetting } from '@/api/webgis/map'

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

const emit = defineEmits(['apply-config', 'config-updated', 'config-saved', 'config-deleted'])

// State
const mapConfigList = ref<any[]>([])
const selectedMapConfig = ref<number | null>(null)
const currentMapConfig = ref<any>(null)
const loading = ref<boolean>(false)

// Watch for changes in selected config
watch(selectedMapConfig, async (newVal) => {
  if (newVal) {
    await fetchMapConfig(newVal)
  } else {
    currentMapConfig.value = null
  }
})

// Fetch all map configurations
const fetchMapConfigurations = async () => {
  loading.value = true
  try {
    const res = await getMapSettingPage({})
    if (res?.data?.list) {
      mapConfigList.value = res.data.list
      console.log('[MapConfigWidget] Loaded configurations:', mapConfigList.value)
    } else {
      console.warn('[MapConfigWidget] No map configurations found')
      mapConfigList.value = []
    }
  } catch (error) {
    console.error('[MapConfigWidget] Failed to fetch map configurations:', error)
    ElMessage.error('获取地图配置失败')
    mapConfigList.value = []
  } finally {
    loading.value = false
  }
}

// Fetch a specific map configuration
const fetchMapConfig = async (id: number) => {
  if (!id) return
  
  loading.value = true
  try {
    const res = await getMapSetting(id)
    if (res?.data) {
      currentMapConfig.value = res.data
    }
  } catch (error) {
    console.error('[MapConfigWidget] Failed to fetch map configuration:', error)
    ElMessage.error('获取地图配置详情失败')
    currentMapConfig.value = null
  } finally {
    loading.value = false
  }
}

// Handle selection of a map configuration
const handleConfigSelect = (id: number) => {
  selectedMapConfig.value = id
}

// Apply the selected map configuration
const applyConfig = () => {
  if (!props.mapReady || !currentMapConfig.value) {
    ElMessage.warning('地图尚未准备好或未选择地图配置')
    return
  }
  
  emit('apply-config', currentMapConfig.value)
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
    const newConfig = {
      name: value,
      centerLongitude: center.longitude,
      centerLatitude: center.latitude,
      zoomLevel: props.mapView.zoom,
      basemapType: props.map.basemap.id,
      enabled: true
    }
    
    createMapSetting(newConfig).then(() => {
      ElMessage.success('地图配置已保存')
      fetchMapConfigurations() // Refresh the list
      emit('config-saved')
    }).catch(error => {
      console.error('[MapConfigWidget] Failed to save map configuration:', error)
      ElMessage.error('保存地图配置失败')
    })
  }).catch(() => {
    // User canceled the prompt
  })
}

// Update an existing map configuration with current view
const updateCurrentConfig = () => {
  if (!props.mapReady || !props.mapView || !currentMapConfig.value) {
    ElMessage.warning('地图尚未准备好或未选择地图配置')
    return
  }
  
  ElMessageBox.confirm('确定要用当前视图更新此地图配置吗?', '更新配置', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    const center = props.mapView.center
    const updatedConfig = {
      id: currentMapConfig.value.id,
      name: currentMapConfig.value.name,
      centerLongitude: center.longitude,
      centerLatitude: center.latitude,
      zoomLevel: props.mapView.zoom,
      basemapType: props.map.basemap.id,
      enabled: currentMapConfig.value.enabled,
      remark: currentMapConfig.value.remark
    }
    
    try {
      await updateMapSetting(updatedConfig)
      ElMessage.success('地图配置已更新')
      await fetchMapConfig(currentMapConfig.value.id)
      emit('config-updated')
    } catch (error) {
      console.error('[MapConfigWidget] Failed to update map configuration:', error)
      ElMessage.error('更新地图配置失败')
    }
  }).catch(() => {
    // User canceled
  })
}

// Delete a map configuration
const deleteConfig = () => {
  if (!selectedMapConfig.value) {
    ElMessage.warning('请先选择要删除的地图配置')
    return
  }
  
  ElMessageBox.confirm('确定要删除此地图配置吗?', '删除配置', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await deleteMapSetting(selectedMapConfig.value)
      ElMessage.success('地图配置已删除')
      currentMapConfig.value = null
      selectedMapConfig.value = null
      fetchMapConfigurations() // Refresh the list
      emit('config-deleted')
    } catch (error) {
      console.error('[MapConfigWidget] Failed to delete map configuration:', error)
      ElMessage.error('删除地图配置失败')
    }
  }).catch(() => {
    // User canceled
  })
}

// Initialize
onMounted(() => {
  fetchMapConfigurations()
})
</script>

<style scoped>
.map-config-widget {
  padding: 0;
}

.map-config-list {
  padding: 0 5px;
}

.map-config-detail {
  margin-top: 15px;
}

.config-info {
  margin-bottom: 10px;
}

.config-actions {
  margin-top: 10px;
}
</style>