<template>
  <div class="geocode-widget">
    <el-input
          v-model="searchQuery"
          placeholder="输入地址或地名搜索..."
          clearable
          @keyup.enter="handleSearch"
        >
          <template #append>
            <el-button :icon="Search" @click="handleSearch" :loading="searching" />
          </template>
        </el-input>
        
        <div v-if="searchResults.length > 0" class="results-list">
          <div
            v-for="(result, index) in searchResults"
            :key="index"
            class="result-item"
            @click="handleResultClick(result)"
          >
            <div class="result-name">{{ result.displayName }}</div>
            <div class="result-coords">
              {{ result.longitude.toFixed(6) }}, {{ result.latitude.toFixed(6) }}
            </div>
          </div>
        </div>
        
        <el-empty v-if="searched && searchResults.length === 0" description="未找到结果" />
        
        <el-divider />
        
        <div class="coordinate-input">
          <el-form :model="coordForm" label-width="60px" size="small">
            <el-form-item label="经度">
              <el-input-number
                v-model="coordForm.longitude"
                :precision="6"
                :step="0.1"
                :min="-180"
                :max="180"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="纬度">
              <el-input-number
                v-model="coordForm.latitude"
                :precision="6"
                :step="0.1"
                :min="-90"
                :max="90"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="small" @click="handleCoordinateGo">
                <Icon icon="ep:location" class="mr-5px" />
                定位
              </el-button>
              <el-button size="small" @click="handleReverseGeocode" :loading="reversing">
                反查地址
              </el-button>
            </el-form-item>
          </el-form>
        </div>
        
    <div v-if="reverseResult" class="reverse-result">
      <el-alert :title="reverseResult.displayName" type="success" :closable="false" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as GeocodeApi from '@/api/webgis/geocode'

const props = defineProps({
  mapView: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['locate'])

const visible = ref(true)
const searchQuery = ref('')
const searching = ref(false)
const searched = ref(false)
const searchResults = ref<any[]>([])
const reversing = ref(false)
const reverseResult = ref<any>(null)

const coordForm = reactive({
  longitude: 116.397428,
  latitude: 39.90923
})

const handleSearch = async () => {
  if (!searchQuery.value.trim()) {
    ElMessage.warning('请输入搜索关键词')
    return
  }
  
  searching.value = true
  searched.value = false
  
  try {
    const response = await GeocodeApi.searchAddress(searchQuery.value)
    
    searchResults.value = response || []
    searched.value = true
    
    if (searchResults.value.length === 0) {
      ElMessage.info('未找到匹配结果')
    }
  } catch (error: any) {
    console.error('Search failed:', error)
    ElMessage.error('搜索失败: ' + (error.message || '未知错误'))
    searchResults.value = []
  } finally {
    searching.value = false
  }
}

const handleResultClick = (result: any) => {
  coordForm.longitude = result.longitude
  coordForm.latitude = result.latitude
  
  emit('locate', {
    longitude: result.longitude,
    latitude: result.latitude,
    zoom: 15,
    label: result.displayName
  })
  
  ElMessage.success('已定位到: ' + result.displayName)
}

const handleCoordinateGo = () => {
  if (!coordForm.longitude || !coordForm.latitude) {
    ElMessage.warning('请输入有效的经纬度')
    return
  }
  
  emit('locate', {
    longitude: coordForm.longitude,
    latitude: coordForm.latitude,
    zoom: 15,
    label: `${coordForm.longitude.toFixed(6)}, ${coordForm.latitude.toFixed(6)}`
  })
  
  ElMessage.success('已定位到指定坐标')
}

const handleReverseGeocode = async () => {
  if (!coordForm.longitude || !coordForm.latitude) {
    ElMessage.warning('请输入有效的经纬度')
    return
  }
  
  reversing.value = true
  reverseResult.value = null
  
  try {
    const response = await GeocodeApi.reverseGeocode(coordForm.longitude, coordForm.latitude)
    
    reverseResult.value = response
    ElMessage.success('反查成功')
  } catch (error) {
    console.error('Reverse geocode failed:', error)
    ElMessage.error('反查失败: ' + error.message)
  } finally {
    reversing.value = false
  }
}
</script>

<style scoped lang="scss">
.geocode-widget {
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
  .results-list {
    margin-top: 10px;
    max-height: 300px;
    overflow-y: auto;
  }
  
  .result-item {
    padding: 10px;
    border-bottom: 1px solid #eee;
    cursor: pointer;
    transition: background-color 0.3s;
    
    &:hover {
      background-color: #f5f7fa;
    }
    
    .result-name {
      font-size: 14px;
      color: #303133;
      margin-bottom: 5px;
    }
    
    .result-coords {
      font-size: 12px;
      color: #909399;
    }
  }
  
  .coordinate-input {
    margin-top: 10px;
  }
  
  .reverse-result {
    margin-top: 10px;
  }
}
</style>
