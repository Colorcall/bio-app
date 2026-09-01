<template>
  <el-dialog
    v-model="dialogVisible"
    title="GeoServer 图层浏览器"
    width="800px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div class="layer-browser">
      <!-- Datasource Selection -->
      <div class="browser-header">
        <el-form :inline="true" class="filter-form">
          <el-form-item label="数据源">
            <el-select
              v-model="selectedDatasourceId"
              placeholder="选择数据源"
              style="width: 200px"
              @change="handleDatasourceChange"
            >
              <el-option
                v-for="ds in datasources"
                :key="ds.id"
                :label="ds.name"
                :value="ds.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="服务类型">
            <el-select v-model="serviceType" style="width: 120px" @change="loadCapabilities">
              <el-option label="WMS" value="WMS" />
              <el-option label="WFS" value="WFS" />
              <el-option label="WMTS" value="WMTS" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="loading" @click="loadCapabilities">
              <Icon icon="ep:refresh" class="mr-5px" />
              刷新
            </el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- Capabilities Info -->
      <div v-if="capabilities" class="capabilities-info">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="服务">{{ capabilities.service }}</el-descriptions-item>
          <el-descriptions-item label="标题">{{ capabilities.title || '-' }}</el-descriptions-item>
          <el-descriptions-item label="图层数">{{ capabilities.layers?.length || 0 }}</el-descriptions-item>
          <el-descriptions-item label="坐标系数">{{ capabilities.crsList?.length || 0 }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- Layer List -->
      <div class="layer-list">
        <el-table
          ref="tableRef"
          :data="filteredLayers"
          :loading="loading"
          height="350"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="50" />
          <el-table-column prop="name" label="图层名称" min-width="180">
            <template #default="{ row }">
              <div class="layer-name">
                <span class="name">{{ row.name }}</span>
                <span v-if="row.title && row.title !== row.name" class="title">{{ row.title }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="crs" label="坐标系" width="150">
            <template #default="{ row }">
              {{ row.crs || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="范围" width="120">
            <template #default="{ row }">
              <el-tooltip v-if="row.minx != null" placement="top">
                <template #content>
                  <div>MinX: {{ row.minx?.toFixed(4) }}</div>
                  <div>MinY: {{ row.miny?.toFixed(4) }}</div>
                  <div>MaxX: {{ row.maxx?.toFixed(4) }}</div>
                  <div>MaxY: {{ row.maxy?.toFixed(4) }}</div>
                </template>
                <el-tag size="small" type="info">有范围</el-tag>
              </el-tooltip>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="样式" width="100">
            <template #default="{ row }">
              <el-tag v-if="row.styles?.length" size="small">
                {{ row.styles.length }}个
              </el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- Search Filter -->
      <div class="search-bar">
        <el-input
          v-model="searchText"
          placeholder="搜索图层名称..."
          clearable
          prefix-icon="Search"
        />
        <span class="selection-count">已选择 {{ selectedLayers.length }} 个图层</span>
      </div>
    </div>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :disabled="selectedLayers.length === 0" @click="handleConfirm">
        添加选中图层 ({{ selectedLayers.length }})
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import * as DatasourceApi from '@/api/webgis/datasource'
import request from '@/config/axios'

interface LayerInfo {
  name: string
  title?: string
  abstractText?: string
  crs?: string
  minx?: number
  miny?: number
  maxx?: number
  maxy?: number
  styles?: string[]
  tileMatrixSets?: string[]
}

interface CapabilitiesResult {
  service: string
  title?: string
  abstractText?: string
  layers: LayerInfo[]
  crsList: string[]
  tileMatrixSets?: any[]
}

interface Datasource {
  id: number
  name: string
  type: string
  url: string
}

const props = defineProps<{
  modelValue: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'select', layers: LayerInfo[], datasourceId: number, serviceType: string): void
}>()

const dialogVisible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const loading = ref(false)
const datasources = ref<Datasource[]>([])
const selectedDatasourceId = ref<number | null>(null)
const serviceType = ref('WMS')
const capabilities = ref<CapabilitiesResult | null>(null)
const selectedLayers = ref<LayerInfo[]>([])
const searchText = ref('')
const tableRef = ref()

const filteredLayers = computed(() => {
  if (!capabilities.value?.layers) return []
  if (!searchText.value) return capabilities.value.layers
  const search = searchText.value.toLowerCase()
  return capabilities.value.layers.filter(
    (l) =>
      l.name?.toLowerCase().includes(search) ||
      l.title?.toLowerCase().includes(search)
  )
})

const getTenantId = () => {
  return localStorage.getItem('tenantId') || '1'
}

const isGeoServerDatasourceType = (type: unknown) => {
  const t = String(type || '')
    .trim()
    .toLowerCase()
    .replace(/[-_\s]/g, '')
  return t === 'geoserver'
}

const loadDatasources = async () => {
  try {
    console.log('[LayerBrowser] Calling getDatasourcePage...')
    console.log('[LayerBrowser] Awaiting API response...')
    let res: any
    try {
      res = await DatasourceApi.getDatasourcePage({ pageNo: 1, pageSize: 100 })
    } catch (apiError) {
      console.error('[LayerBrowser] API call failed with error:', apiError)
      throw apiError
    }
    console.log('[LayerBrowser] API call completed!')
    console.log('[LayerBrowser] Raw API response:', res)
    console.log('[LayerBrowser] Response type:', typeof res)
    console.log('[LayerBrowser] Response keys:', res ? Object.keys(res) : 'null/undefined')

    // Filter for GeoServer datasources - handle different response formats
    // The axios wrapper in index.ts already returns res.data, so we get the inner payload directly
    // Backend returns: { code: 0, data: { list: [...], total: n }, msg: '' }
    // After axios wrapper: { list: [...], total: n }
    const raw: any = res as any
    
    // Try multiple possible shapes
    let list: any[] = []
    if (Array.isArray(raw)) {
      list = raw
      console.log('[LayerBrowser] Response is direct array, length:', list.length)
    } else if (raw?.list && Array.isArray(raw.list)) {
      list = raw.list
      console.log('[LayerBrowser] Found list in raw.list, length:', list.length)
    } else if (raw?.data?.list && Array.isArray(raw.data.list)) {
      list = raw.data.list
      console.log('[LayerBrowser] Found list in raw.data.list, length:', list.length)
    } else if (raw?.data && Array.isArray(raw.data)) {
      list = raw.data
      console.log('[LayerBrowser] Found list in raw.data (array), length:', list.length)
    } else {
      console.warn('[LayerBrowser] Could not find list in response. raw:', raw)
    }

    console.log('[LayerBrowser] All datasources before filter:', list.map((ds: any) => ({ id: ds?.id, name: ds?.name, type: ds?.type })))
    
    // Filter for GeoServer type
    const geoserverList = list.filter((ds: any) => {
      const isGeo = isGeoServerDatasourceType(ds?.type)
      console.log('[LayerBrowser] Checking ds:', ds?.name, 'type:', ds?.type, 'isGeoServer:', isGeo)
      return isGeo
    })
    
    console.log('[LayerBrowser] Filtered GeoServer datasources:', geoserverList.length)
    datasources.value = geoserverList
    
    if (datasources.value.length > 0 && !selectedDatasourceId.value) {
      selectedDatasourceId.value = datasources.value[0].id
    }
  } catch (e) {
    console.error('[LayerBrowser] Error loading datasources:', e)
    ElMessage.error('加载数据源失败')
  }
}

const loadCapabilities = async () => {
  if (!selectedDatasourceId.value) {
    ElMessage.warning('请选择数据源')
    return
  }

  loading.value = true
  capabilities.value = null
  selectedLayers.value = []

  try {
    const tenantId = getTenantId()
    const res = await request.get({
      url: '/webgis/geoserver/capabilities/parsed',
      params: {
        datasourceId: selectedDatasourceId.value,
        service: serviceType.value,
        'tenant-id': tenantId
      }
    })

    console.log('[LayerBrowser] Capabilities response:', res)
    // Handle different response formats
    const data = res.data || res
    if ((res.code === 0 || res.code === undefined) && data) {
      // Check for error field in the response (GeoServer error)
      if (data.error) {
        ElMessage.error(data.error)
        capabilities.value = data // Still set capabilities to show the error in UI
        return
      }
      capabilities.value = data
      if (data.layers?.length > 0) {
        ElMessage.success(`加载成功，共 ${data.layers.length} 个图层`)
      } else {
        ElMessage.warning('GeoServer 返回空图层列表，请检查 GeoServer 配置')
      }
    } else {
      ElMessage.error(res.msg || '加载失败')
    }
  } catch (e: any) {
    console.error('[LayerBrowser] Error loading capabilities:', e)
    const errorMsg = e?.response?.data?.msg || e?.message || '获取图层列表失败'
    ElMessage.error(errorMsg)
  } finally {
    loading.value = false
  }
}

const handleDatasourceChange = () => {
  capabilities.value = null
  selectedLayers.value = []
  loadCapabilities()
}

const handleSelectionChange = (selection: LayerInfo[]) => {
  selectedLayers.value = selection
}

const handleConfirm = () => {
  if (selectedLayers.value.length === 0) {
    ElMessage.warning('请选择至少一个图层')
    return
  }
  emit('select', selectedLayers.value, selectedDatasourceId.value!, serviceType.value)
  handleClose()
}

const handleClose = () => {
  dialogVisible.value = false
}

watch(dialogVisible, (visible) => {
  if (visible) {
    loadDatasources()
    if (selectedDatasourceId.value) {
      loadCapabilities()
    }
  }
})
</script>

<style scoped lang="scss">
.layer-browser {
  .browser-header {
    margin-bottom: 16px;
    
    .filter-form {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }
  }

  .capabilities-info {
    margin-bottom: 16px;
  }

  .layer-list {
    margin-bottom: 12px;
    
    .layer-name {
      .name {
        font-weight: 500;
      }
      .title {
        display: block;
        font-size: 12px;
        color: #909399;
        margin-top: 2px;
      }
    }
  }

  .search-bar {
    display: flex;
    align-items: center;
    gap: 16px;
    
    .el-input {
      flex: 1;
    }
    
    .selection-count {
      color: #606266;
      font-size: 14px;
      white-space: nowrap;
    }
  }
}
</style>
