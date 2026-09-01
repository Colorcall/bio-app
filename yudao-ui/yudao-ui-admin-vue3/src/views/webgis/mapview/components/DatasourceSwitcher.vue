<template>
  <div class="datasource-switcher">
    <el-collapse-item title="数据源管理" name="datasources">
      <div class="datasource-list">
        <el-form label-position="top" size="small">
          <!-- Datasource Selector -->
          <el-form-item label="选择数据源">
            <el-select 
              v-model="selectedDatasource" 
              filterable 
              placeholder="选择数据源" 
              @change="handleDatasourceSelect"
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
          
          <!-- Datasource Details -->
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
            
            <!-- Action Buttons -->
            <div class="datasource-actions" style="margin-top: 10px;">
              <el-button 
                type="primary" 
                size="small" 
                @click="activateDatasource" 
                :disabled="!mapReady || (activeDatasourceId === currentDatasource.id)"
              >
                {{ activeDatasourceId === currentDatasource.id ? '当前使用中' : '切换到此数据源' }}
              </el-button>
              <el-button type="info" size="small" @click="testDatasourceConnection" :disabled="!mapReady">
                测试连接
              </el-button>
            </div>
          </div>
          
          <!-- Active Datasource Indicator -->
          <div v-if="currentDatasource && currentDatasource.id === activeDatasourceId" class="active-datasource-info">
            <el-alert
              type="success"
              :closable="false"
              title="当前数据源为活动数据源"
              description="所有图层数据将从此数据源获取"
            />
          </div>
          
          <!-- Empty State -->
          <el-empty v-if="datasourceList.length === 0" description="暂无数据源" />
        </el-form>
      </div>
    </el-collapse-item>
  </div>
</template>

<script setup>
import { ref, defineProps, defineEmits, watch, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getDatasourceList, getDatasource, testConnection } from '@/api/webgis/datasource'

const props = defineProps({
  mapReady: {
    type: Boolean,
    default: false
  },
  activeDatasourceId: {
    type: Number,
    default: null
  }
})

const emit = defineEmits(['datasource-changed', 'datasource-tested'])

// State
const datasourceList = ref([])
const selectedDatasource = ref(null)
const currentDatasource = ref(null)
const loading = ref(false)

// Watch for changes in active datasource from parent
watch(() => props.activeDatasourceId, (newVal) => {
  if (newVal && newVal !== selectedDatasource.value) {
    selectedDatasource.value = newVal
  }
})

// Watch for changes in selected datasource
watch(selectedDatasource, async (newVal) => {
  if (newVal) {
    await fetchDatasourceDetails(newVal)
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

// Fetch all datasources
const fetchDatasources = async () => {
  loading.value = true
  try {
    // Support multi-tenancy
    const tenantId = localStorage.getItem('tenantId') || '1'
    console.log('[DatasourceSwitcher] Loading datasources for tenant:', tenantId)
    
    const res = await getDatasourceList()
    if (res?.data) {
      datasourceList.value = res.data
      console.log('[DatasourceSwitcher] Loaded datasources:', datasourceList.value)
      
      // If there's an active datasource, select it
      if (props.activeDatasourceId) {
        selectedDatasource.value = props.activeDatasourceId
      } else if (datasourceList.value.length > 0) {
        // Otherwise select the first enabled datasource
        const enabledDatasource = datasourceList.value.find(ds => ds.enabled)
        if (enabledDatasource) {
          selectedDatasource.value = enabledDatasource.id
        } else {
          selectedDatasource.value = datasourceList.value[0].id
        }
      }
    }
  } catch (error) {
    console.error('[DatasourceSwitcher] Failed to fetch datasources:', error)
    ElMessage.error('获取数据源列表失败')
    datasourceList.value = []
  } finally {
    loading.value = false
  }
}

// Fetch datasource details
const fetchDatasourceDetails = async (id) => {
  if (!id) return
  
  loading.value = true
  try {
    const res = await getDatasource(id)
    if (res?.data) {
      currentDatasource.value = res.data
    }
  } catch (error) {
    console.error('[DatasourceSwitcher] Failed to fetch datasource details:', error)
    ElMessage.error('获取数据源详情失败')
    currentDatasource.value = null
  } finally {
    loading.value = false
  }
}

// Handle datasource selection
const handleDatasourceSelect = (id) => {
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
  
  // Support multi-tenancy
  const tenantId = localStorage.getItem('tenantId') || '1'
  
  // Confirm before switching datasource
  ElMessageBox.confirm(`确定要将数据源切换为 "${currentDatasource.value.name}" 吗?`, '切换数据源', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    emit('datasource-changed', currentDatasource.value)
    ElMessage.success(`已切换到数据源: ${currentDatasource.value.name}`)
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
    emit('datasource-tested', { id: currentDatasource.value.id, success: true })
  } catch (error) {
    console.error('[DatasourceSwitcher] Connection test failed:', error)
    ElMessage.error('连接测试失败')
    emit('datasource-tested', { id: currentDatasource.value.id, success: false })
  } finally {
    loading.value = false
  }
}

// Initialize
onMounted(() => {
  fetchDatasources()
})
</script>

<style scoped>
.datasource-switcher {
  padding: 0;
}

.datasource-list {
  padding: 0 5px;
}

.datasource-detail {
  margin-top: 15px;
}

.datasource-info {
  margin-bottom: 10px;
}

.datasource-actions {
  margin-top: 10px;
  display: flex;
  justify-content: space-between;
}

.active-datasource-info {
  margin-top: 15px;
}
</style>