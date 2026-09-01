<template>
  <div class="app-container">
    <doc-alert title="图层管理" type="info" url="https://doc.iocoder.cn" />

    <!-- 搜索面板 -->
    <SearchPanel>
      <el-form ref="queryFormRef" :model="queryParams" :inline="true" label-width="84px">
        <el-form-item label="图层名称" prop="name">
          <el-input
            v-model="queryParams.name"
            placeholder="请输入图层名称"
            clearable
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item label="图层类型" prop="type">
          <el-select v-model="queryParams.type" placeholder="请选择图层类型" clearable>
            <el-option label="要素图层" value="feature" />
            <el-option label="图形图层" value="graphics" />
            <el-option label="WMS服务" value="wms" />
            <el-option label="WFS服务" value="wfs" />
            <el-option label="底图图层" value="basemap" />
            <el-option label="矢量切片" value="vector-tile" />
          </el-select>
        </el-form-item>
        <el-form-item label="提供方" prop="providerType">
          <el-select v-model="queryParams.providerType" placeholder="请选择提供方" clearable>
            <el-option label="ArcGIS" value="arcgis" />
            <el-option label="GeoServer" value="geoserver" />
          </el-select>
        </el-form-item>
        <el-form-item label="可见性" prop="visible">
          <el-select v-model="queryParams.visible" placeholder="是否可见" clearable>
            <el-option label="可见" :value="true" />
            <el-option label="隐藏" :value="false" />
          </el-select>
        </el-form-item>
        <el-form-item label="数据源" prop="datasourceId">
          <el-select v-model="queryParams.datasourceId" placeholder="请选择数据源" clearable>
            <el-option
              v-for="item in datasourceOptions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="创建时间" prop="createTime">
          <el-date-picker
            v-model="queryParams.createTime"
            value-format="YYYY-MM-DD HH:mm:ss"
            type="daterange"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            :default-time="[new Date('1 00:00:00'), new Date('1 23:59:59')]"
          />
        </el-form-item>
        <el-form-item>
          <el-button @click="handleQuery"><Icon icon="ep:search" /> 搜索</el-button>
          <el-button @click="resetQuery"><Icon icon="ep:refresh" /> 重置</el-button>
        </el-form-item>
      </el-form>
    </SearchPanel>

    <!-- 列表 -->
    <ContentWrap>
      <ListTableToolbar
        title="图层列表"
        :total="total"
        v-model:density="tableDensity"
        v-model:columns="tableColumns"
        @refresh="getList"
      >
        <template #actions>
          <el-button
            type="primary"
            @click="openForm('create')"
            v-hasPermi="['webgis:layer:create']"
          >
            <Icon icon="ep:plus" class="mr-5px" /> 新增
          </el-button>
          <el-button
            type="warning"
            plain
            @click="handleImport"
          >
            <Icon icon="ep:upload" class="mr-5px" /> 导入
          </el-button>
          <el-button
            type="success"
            plain
            @click="handleExport"
            :loading="exportLoading"
            v-hasPermi="['webgis:layer:export']"
          >
            <Icon icon="ep:download" class="mr-5px" /> 导出
          </el-button>
        </template>
      </ListTableToolbar>
      <el-table
        v-loading="loading"
        :data="list"
        row-key="id"
        :default-sort="{ prop: 'order', order: 'ascending' }"
        :size="tableDensity"
      >
        <el-table-column label="编号" align="center" prop="id" width="80" v-if="tableColumns.id" />
        <el-table-column label="显示顺序" align="center" prop="order" width="80" sortable v-if="tableColumns.order" />
        <el-table-column label="图层名称" align="center" prop="name" min-width="120" v-if="tableColumns.name" />
        <el-table-column label="图层类型" align="center" prop="type" width="100" v-if="tableColumns.type">
          <template #default="scope">
            <el-tag :type="getLayerTypeTagType(scope.row.type)">
              {{ getLayerTypeLabel(scope.row.type) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="提供方" align="center" prop="providerType" width="100" v-if="tableColumns.providerType">
          <template #default="scope">
            <el-tag>
              {{ scope.row.providerType === 'geoserver' ? 'GeoServer' : 'ArcGIS' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="服务类型" align="center" prop="serviceType" width="100" v-if="tableColumns.serviceType">
          <template #default="scope">
            <span>{{ scope.row.serviceType || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column
          label="图层URL"
          align="center"
          prop="url"
          min-width="250"
          :show-overflow-tooltip="true"
          v-if="tableColumns.url"
        >
          <template #default="scope">
            <el-link
              v-if="scope.row.url"
              type="primary"
              :href="scope.row.url"
              target="_blank"
              :underline="false"
            >
              {{ scope.row.url }}
            </el-link>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="关联数据源" align="center" prop="datasourceId" width="120" v-if="tableColumns.datasourceId">
          <template #default="scope">
            <el-tag v-if="scope.row.datasourceId" type="info">
              {{ getDatasourceName(scope.row.datasourceId) }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="可见性" align="center" prop="visible" width="80" v-if="tableColumns.visible">
          <template #default="scope">
            <el-tag :type="scope.row.visible ? 'success' : 'info'">
              {{ scope.row.visible ? '可见' : '隐藏' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" align="center" prop="createTime" width="180" v-if="tableColumns.createTime">
          <template #default="scope">
            <span>{{ formatDate(scope.row.createTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="200" fixed="right">
          <template #default="scope">
            <el-button
              link
              type="primary"
              @click="openForm('update', scope.row.id)"
              v-hasPermi="['webgis:layer:update']"
            >
              编辑
            </el-button>
            <el-button
              link
              type="primary"
              @click="handlePreview(scope.row)"
              v-hasPermi="['webgis:layer:query']"
            >
              预览
            </el-button>
            <el-button
              link
              type="danger"
              @click="handleDelete(scope.row)"
              v-hasPermi="['webgis:layer:delete']"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <!-- 分页 -->
      <pagination
        v-if="total > 0"
        :total="total"
        v-model:page="queryParams.pageNo"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
      />
    </ContentWrap>

    <!-- 表单弹窗：添加/修改 -->
    <el-dialog
      :title="formTitle"
      v-model="dialogVisible"
      width="700px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item label="图层名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入图层名称" />
        </el-form-item>
        <el-form-item label="提供方" prop="providerType">
          <el-select v-model="form.providerType" placeholder="请选择提供方" style="width: 100%">
            <el-option label="ArcGIS" value="arcgis" />
            <el-option label="GeoServer" value="geoserver" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.providerType !== 'geoserver'" label="图层类型" prop="type">
          <el-select v-model="form.type" placeholder="请选择图层类型" style="width: 100%">
            <el-option-group label="常用图层类型">
              <el-option label="要素图层" value="feature" />
              <el-option label="图形图层" value="graphics" />
              <el-option label="底图图层" value="basemap" />
            </el-option-group>
            <el-option-group label="ESRI图层类型">
              <el-option label="矢量图层 (FeatureLayer)" value="feature" />
              <el-option label="图形图层 (GraphicsLayer)" value="graphics" />
              <el-option label="地图图像图层 (MapImageLayer)" value="map-image" />
              <el-option label="瓦片图层 (TileLayer)" value="tile" />
              <el-option label="矢量切片图层 (VectorTileLayer)" value="vector-tile" />
              <el-option label="门户图层 (PortalLayer)" value="portal" />
              <el-option label="CSV图层 (CSVLayer)" value="csv" />
              <el-option label="GeoJSON图层 (GeoJSONLayer)" value="geojson" />
              <el-option label="KML图层 (KMLLayer)" value="kml" />
              <el-option label="场景图层 (SceneLayer)" value="scene" />
              <el-option label="高程图层 (ElevationLayer)" value="elevation" />
              <el-option label="影像图层 (ImageryLayer)" value="imagery" />
              <el-option label="集成网格层 (IntegratedMeshLayer)" value="integrated-mesh" />
              <el-option label="点云图层 (PointCloudLayer)" value="point-cloud" />
            </el-option-group>
            <el-option-group label="OGC服务图层">
              <el-option label="WMS服务" value="wms" />
              <el-option label="WFS服务" value="wfs" />
              <el-option label="WMTS服务" value="wmts" />
              <el-option label="WCS服务" value="wcs" />
            </el-option-group>
          </el-select>
        </el-form-item>
        <el-form-item
          label="图层URL"
          prop="url"
          v-if="form.type !== 'graphics' && form.providerType !== 'geoserver'"
        >
          <el-input v-model="form.url" placeholder="请输入图层URL地址" />
          <div class="form-help-text">
            <template v-if="form.type === 'feature'">
              格式: https://services.arcgis.com/....../FeatureServer/0
            </template>
            <template v-else-if="form.type === 'wms'">
              格式: https://server.com/geoserver/wms
            </template>
            <template v-else-if="form.type === 'wfs'">
              格式: https://server.com/geoserver/wfs
            </template>
          </div>
        </el-form-item>
        <el-form-item label="关联数据源" prop="datasourceId">
          <el-select
            v-model="form.datasourceId"
            placeholder="请选择数据源"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="item in datasourceOptions"
              :key="item.id"
              :label="item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.providerType === 'geoserver'" label="服务类型" prop="serviceType">
          <el-select v-model="form.serviceType" placeholder="请选择服务类型" style="width: 100%">
            <el-option label="WMS (Web Map Service)" value="wms" />
            <el-option label="WFS (Web Feature Service)" value="wfs" />
            <el-option label="WMTS (Web Map Tile Service)" value="wmts" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.providerType === 'geoserver'" label="工作空间" prop="workspace">
          <el-select
            v-model="form.workspace"
            placeholder="请选择工作空间"
            clearable
            style="width: 100%"
          >
            <el-option v-for="ws in workspaceOptions" :key="ws" :label="ws" :value="ws" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.providerType === 'geoserver'" label="图层名称" prop="layerName">
          <el-select
            v-model="form.layerName"
            placeholder="请选择图层"
            clearable
            filterable
            :loading="geoLayerLoading"
            style="width: 100%"
            @change="handleGeoLayerChange"
          >
            <el-option
              v-for="item in filteredGeoLayerOptions"
              :key="item.name"
              :label="item.title || item.name"
              :value="item.name"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="显示顺序" prop="order">
          <el-input-number v-model="form.order" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="图层配置" prop="config">
          <el-input
            v-model="form.config"
            type="textarea"
            placeholder="请输入JSON格式的图层配置"
            :rows="6"
          />
          <div class="form-help-text"> 可以设置图层的样式、标签、弹出窗口等配置，使用JSON格式 </div>
        </el-form-item>
        <el-form-item label="可见性" prop="visible">
          <el-radio-group v-model="form.visible">
            <el-radio :label="true">可见</el-radio>
            <el-radio :label="false">隐藏</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="formLoading">确定</el-button>
      </template>
    </el-dialog>

    <!-- 预览弹窗 -->
    <el-dialog
      title="图层预览"
      v-model="previewVisible"
      width="80%"
      append-to-body
      destroy-on-close
      :before-close="handlePreviewClose"
      @opened="onPreviewDialogOpened"
    >
      <div v-if="previewLoading" class="preview-loading">
        <el-skeleton :rows="8" animated />
        <div style="text-align: center; margin-top: 20px">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span style="margin-left: 10px">加载预览中...</span>
        </div>
      </div>

      <div v-if="previewError" class="preview-error">
        <el-icon size="48" color="#f56c6c"><CircleClose /></el-icon>
        <div class="error-message">{{ previewErrorMessage }}</div>
        <el-button type="primary" @click="retryInitMap" style="margin-top: 20px">
          <el-icon><Refresh /></el-icon> 重试
        </el-button>
      </div>

      <template v-else>
        <div class="preview-header">
          <h3>{{ currentLayer?.name || '未命名图层' }}</h3>
          <div class="layer-meta">
            <el-tag size="small" :type="getLayerTypeTagType(currentLayer?.type || '')">
              {{ getLayerTypeLabel(currentLayer?.type || '') }}
            </el-tag>
            <span v-if="currentLayer?.url">URL: {{ currentLayer.url }}</span>
          </div>
        </div>

        <div class="preview-map-container">
          <div class="preview-map" ref="previewMapRef" style="width: 100%; height: 400px"></div>
        </div>

        <div class="preview-controls" v-if="previewMapLoaded">
          <el-switch
            v-model="layerVisible"
            active-text="图层可见"
            inactive-text="图层隐藏"
            @change="toggleLayerVisibility"
          />
        </div>
      </template>
    </el-dialog>
    <!-- 导入弹窗 -->
    <LayerImportForm ref="importFormRef" @success="getList" />
  </div>
</template>

<script setup lang="ts">
// Declare window.require type at the top level
declare global {
  interface Window {
    require: any
  }
}

import { ref, reactive, toRefs, nextTick, onBeforeUnmount, computed, onMounted, watch } from 'vue'
import { formatDate } from '@/utils/formatTime'
import * as LayerApi from '@/api/webgis/layer'
import * as DatasourceApi from '@/api/webgis/datasource'
import * as GeoserverApi from '@/api/webgis/geoserver'
import { loadArcGISApi } from '@/utils/arcgis-loader'
import download from '@/utils/download'
import LayerImportForm from './LayerImportForm.vue'
import { useMessage } from '@/hooks/web/useMessage'
import { useI18n } from '@/hooks/web/useI18n'
import { ElMessage, ElMessageBox, FormInstance, FormRules } from 'element-plus'
import { ElMessageBox as TypedElMessageBox, ElMessageBoxOptions } from 'element-plus'
import { Loading, CircleClose, Refresh } from '@element-plus/icons-vue'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'

const { t } = useI18n() // 国际化

// 列表相关变量
const loading = ref(true)
const list = ref<LayerApi.LayerVO[]>([])
const total = ref(0)
const queryFormRef = ref<FormInstance>()
const queryParams = reactive<LayerApi.LayerPageReqVO>({
  pageNo: 1,
  pageSize: 10,
  name: undefined,
  type: undefined,
  providerType: undefined,
  serviceType: undefined,
  visible: undefined,
  datasourceId: undefined,
  createTime: []
})

// 表单相关变量
const dialogVisible = ref(false)
const formLoading = ref(false)
const formType = ref('')
const formRef = ref<FormInstance>()
const form = reactive<LayerApi.LayerCreateReqVO | LayerApi.LayerUpdateReqVO>({
  name: '',
  type: 'feature',
  providerType: 'arcgis',
  serviceType: undefined,
  workspace: '',
  layerName: '',
  url: '',
  order: 0,
  visible: true,
  config: '',
  datasourceId: undefined
})
const formRules = reactive<FormRules>({
  name: [{ required: true, message: '图层名称不能为空', trigger: 'blur' }],
  type: [{ required: true, message: '图层类型不能为空', trigger: 'change' }]
})
const formTitle = computed(() => {
  return formType.value === 'create' ? '创建图层' : '编辑图层'
})

// 预览相关变量
const previewVisible = ref(false)
const previewMapRef = ref<HTMLElement | null>(null)
const currentLayer = ref<LayerApi.LayerVO | null>(null)
const previewLoading = ref(false)
const previewError = ref(false)
const previewErrorMessage = ref('')
const previewMapLoaded = ref(false)
const layerVisible = ref(true)

// Map 和 Layer 实例引用
let previewMap: any = null
let previewMapView: any = null
let previewLayerInstance: any = null
let containerObserver: MutationObserver | null = null
let initializationAttempts = 0

// 数据源选项
const datasourceOptions = ref<DatasourceApi.DatasourceVO[]>([])

// GeoServer 图层选项（通过 capabilities 自动加载）
const geoLayerOptions = ref<GeoserverApi.GeoServerLayer[]>([])
const geoLayerLoading = ref(false)

// GeoServer 工作空间选项（通过 REST API 独立获取）
const workspaceOptions = ref<string[]>([])
const workspaceLoading = ref(false)

// 根据选定的工作空间过滤图层
const filteredGeoLayerOptions = computed(() => {
  if (!form.workspace) {
    // 如果没有选择工作空间，显示所有图层
    return geoLayerOptions.value
  }
  // 过滤出属于选定工作空间的图层
  return geoLayerOptions.value.filter((item) => item.workspace === form.workspace)
})

// 导出相关变量
const exportLoading = ref(false)

// 导入相关变量
const importFormRef = ref()
const message = useMessage()

// 表格密度和列设置
const tableDensity = ref<'large' | 'default' | 'small'>('default')
const tableColumns = ref({
  id: true,
  order: true,
  name: true,
  type: true,
  providerType: true,
  serviceType: true,
  url: true,
  datasourceId: true,
  visible: true,
  createTime: true
})

// 初始化
onMounted(() => {
  getList()
  getDatasourceOptions()
})

// 获取列表数据
const getList = async () => {
  loading.value = true
  try {
    console.log('Fetching layer list with params:', queryParams)
    const res = await LayerApi.getLayerPage(queryParams)
    console.log('Layer list response:', res)

    // Handle different response structures
    if (res && res.data && res.data.list) {
      // Standard structure: { data: { list: [...], total: ... } }
      list.value = res.data.list
      total.value = res.data.total
      console.log(`Loaded ${res.data.list.length} layers successfully`)
    } else if (res && Array.isArray(res.list)) {
      // Alternative structure: { list: [...], total: ... }
      list.value = res.list
      total.value = res.total || 0
      console.log(`Loaded ${res.list.length} layers successfully (alternative format)`)
    } else if (res && Array.isArray(res)) {
      // Third possible structure: direct array
      list.value = res
      total.value = res.length
      console.log(`Loaded ${res.length} layers successfully (array format)`)
    } else {
      // Fallback to empty list if the structure is not as expected
      list.value = []
      total.value = 0
      console.warn('Layer list response structure unexpected:', res)
    }
  } catch (error) {
    console.error('Error fetching layer list:', error)
    ElMessage.error('获取图层列表失败')
  } finally {
    loading.value = false
  }
}

// 获取数据源选项
const getDatasourceOptions = async () => {
  try {
    console.log('Fetching datasource options')
    const res = await DatasourceApi.getDatasourceList()
    console.log('Datasource list response:', res)

    // Handle different response structures
    if (res && res.data && Array.isArray(res.data)) {
      // Standard structure: { data: [...] }
      datasourceOptions.value = res.data
      console.log(`Loaded ${res.data.length} datasource options successfully`)
    } else if (res && Array.isArray(res)) {
      // Alternative structure: directly an array
      datasourceOptions.value = res
      console.log(`Loaded ${res.length} datasource options successfully (array format)`)
    } else if (res && res.data && Array.isArray(res.data.list)) {
      // Third possible structure: { data: { list: [...] }}
      datasourceOptions.value = res.data.list
      console.log(`Loaded ${res.data.list.length} datasource options successfully (list format)`)
    } else {
      // Fallback to empty array if the structure is unexpected
      datasourceOptions.value = []
      console.warn('Datasource list response structure unexpected:', res)
    }
  } catch (error) {
    console.error('Error fetching datasource list:', error)
    ElMessage.error('获取数据源列表失败')
  }
}

// 根据数据源ID获取数据源名称
const getDatasourceName = (id: number) => {
  const datasource = datasourceOptions.value.find((item) => item.id === id)
  return datasource ? datasource.name : id
}

// 搜索操作
const handleQuery = () => {
  queryParams.pageNo = 1
  getList()
}

// 重置操作
const resetQuery = () => {
  queryFormRef.value?.resetFields()
  handleQuery()
}

// 打开表单
const openForm = (type: string, id?: number) => {
  formType.value = type
  dialogVisible.value = true
  resetForm()

  // 修改时，设置数据
  if (id) {
    getLayer(id)
  }
}

// 获取图层详情
const getLayer = async (id: number) => {
  try {
    const res = await LayerApi.getLayer(id)
    console.log('Layer detail response:', res)

    // Handle different response structures
    if (res && res.data) {
      // Standard structure: { data: {...} }
      Object.assign(form, res.data)
    } else if (res && res.id) {
      // Alternative structure: direct object
      Object.assign(form, res)
    } else {
      console.warn('Layer detail response structure unexpected:', res)
      ElMessage.warning('图层详情数据结构异常')
    }
  } catch (error) {
    console.error('Error fetching layer details:', error)
    ElMessage.error('获取图层详情失败')
  }
}

// 重置表单
const resetForm = () => {
  form.name = ''
  form.type = 'feature'
  form.providerType = 'arcgis'
  form.url = ''
  form.order = 0
  form.visible = true
  form.config = ''
  form.datasourceId = undefined

  formRef.value?.resetFields()
  // 重置 GeoServer 相关缓存
  geoLayerOptions.value = []
}

// 当选择 GeoServer 图层时，自动根据 name 设置 workspace 和纯图层名（去除workspace前缀）
const handleGeoLayerChange = (val: string) => {
  const found = geoLayerOptions.value.find((item) => item.name === val)
  if (found) {
    // 设置 workspace
    if (found.workspace) {
      form.workspace = found.workspace
    } else if (val.includes(':')) {
      form.workspace = val.split(':')[0]
    }

    // 设置纯图层名（移除 workspace 前缀）
    // 如果 layerName 包含冒号，提取冒号后的部分作为纯图层名
    if (val.includes(':')) {
      const parts = val.split(':')
      form.layerName = parts.slice(1).join(':') // 支持图层名本身也包含冒号的情况
    }
    // 如果 layerName 不包含冒号，保持原值
    // 注意：form.layerName 已经通过 v-model 自动设置为 val
  }
}

// 当 providerType / datasourceId 变化且为 GeoServer 时，获取工作空间列表
watch(
  () => ({
    providerType: form.providerType,
    datasourceId: form.datasourceId
  }),
  async ({ providerType, datasourceId }) => {
    if (providerType !== 'geoserver' || !datasourceId) {
      workspaceOptions.value = []
      return
    }
    try {
      workspaceLoading.value = true
      console.log('[GeoServer] Fetching workspaces for datasourceId:', datasourceId)
      const res = await GeoserverApi.getGeoServerWorkspaces(datasourceId as number)
      // Check for error response (code !== 0)
      if ((res as any).code !== undefined && (res as any).code !== 0) {
        const errorMsg = (res as any).msg || '获取工作空间失败'
        console.error('[GeoServer] API returned error:', errorMsg)
        ElMessage.warning(errorMsg)
        workspaceOptions.value = []
        return
      }
      const data = (res as any).data ?? res
      if (data && Array.isArray(data)) {
        workspaceOptions.value = data
        console.log('[GeoServer] Loaded workspaces:', data)
        if (data.length === 0) {
          ElMessage.info('未找到工作空间，请检查 GeoServer 配置或直接输入图层名称')
        }
      } else {
        workspaceOptions.value = []
      }
    } catch (error: any) {
      console.error('Error fetching GeoServer workspaces:', error)
      const errorMsg = error?.response?.data?.msg || error?.message || '获取工作空间失败'
      ElMessage.error(errorMsg)
      workspaceOptions.value = []
    } finally {
      workspaceLoading.value = false
    }
  },
  { immediate: true }
)

// 当 workspace / serviceType 变化且为 GeoServer 时，自动加载图层列表
watch(
  () => ({
    providerType: form.providerType,
    serviceType: form.serviceType,
    datasourceId: form.datasourceId,
    workspace: form.workspace
  }),
  async ({ providerType, serviceType, datasourceId, workspace }) => {
    // 必须选择workspace才能获取图层列表
    if (providerType !== 'geoserver' || !serviceType || !datasourceId || !workspace) {
      geoLayerOptions.value = []
      return
    }
    try {
      geoLayerLoading.value = true
      console.log('[GeoServer] Fetching layers for workspace:', workspace)
      const res = await GeoserverApi.getGeoServerLayers(
        datasourceId as number,
        serviceType as string,
        workspace as string
      )
      // Check for error response
      if ((res as any).code !== undefined && (res as any).code !== 0) {
        const errorMsg = (res as any).msg || '获取图层列表失败'
        console.error('[GeoServer] API returned error:', errorMsg)
        ElMessage.warning(errorMsg)
        geoLayerOptions.value = []
        return
      }
      const data = (res as any).data ?? res
      if (data && Array.isArray(data)) {
        geoLayerOptions.value = data
        console.log('[GeoServer] Loaded layers:', data)
        if (data.length === 0) {
          ElMessage.info('未找到图层，请检查工作空间或 GeoServer 配置')
        }
      } else if (data && Array.isArray((data as any).data)) {
        geoLayerOptions.value = (data as any).data
      } else {
        geoLayerOptions.value = []
      }
    } catch (error: any) {
      console.error('Error fetching GeoServer layers:', error)
      const errorMsg = error?.response?.data?.msg || error?.message || '获取图层列表失败'
      ElMessage.error(errorMsg)
      geoLayerOptions.value = []
    } finally {
      geoLayerLoading.value = false
    }
  },
  { immediate: true }
)

// 当使用 GeoServer 作为提供方时，自动根据服务类型同步内部图层类型，避免用户手动选择
watch(
  () => ({ providerType: form.providerType, serviceType: form.serviceType }),
  ({ providerType, serviceType }) => {
    if (providerType !== 'geoserver') {
      return
    }
    if (!serviceType) {
      return
    }
    // 对于 GeoServer，直接复用服务类型作为内部图层类型（wms/wfs 等）
    form.type = serviceType as any
  }
)

// 当工作空间改变时，清除已选择的图层名称（因为图层列表会被过滤）
watch(
  () => form.workspace,
  (newWorkspace, oldWorkspace) => {
    // 只有在工作空间实际改变时才清除
    if (newWorkspace !== oldWorkspace && form.layerName) {
      // 检查当前选中的图层是否属于新工作空间
      const currentLayer = geoLayerOptions.value.find((item) => item.name === form.layerName)
      if (currentLayer && currentLayer.workspace !== newWorkspace) {
        form.layerName = ''
      }
    }
  }
)

// 提交表单
const submitForm = async () => {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    // 处理表单数据
    const data = { ...form }
    formLoading.value = true
    try {
      console.log('Submitting layer form:', data)
      // 更新
      if (formType.value === 'update') {
        await LayerApi.updateLayer(data)
        ElMessage.success('更新成功')
        console.log('Layer updated successfully')
      } else {
        // 新增
        await LayerApi.createLayer(data)
        ElMessage.success('创建成功')
        console.log('Layer created successfully')
      }
      // 关闭弹窗
      dialogVisible.value = false
      // 重置表单
      resetForm()

      // Always reset to page 1 when refreshing after create/update
      queryParams.pageNo = 1

      // Add a small delay before refreshing to ensure backend processing is complete
      console.log('Waiting 100ms before refreshing layer list...')
      setTimeout(async () => {
        // 刷新列表数据
        await getList()
        console.log('Layer list refreshed successfully')
      }, 100)
    } catch (error) {
      console.error('Error submitting layer form:', error)
      ElMessage.error(formType.value === 'update' ? '更新失败' : '创建失败')
    } finally {
      formLoading.value = false
    }
  })
}

// 删除操作
const handleDelete = (row: LayerApi.LayerVO) => {
  ElMessageBox.confirm(`是否确认删除图层"${row.name}"?`, '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(async () => {
      await LayerApi.deleteLayer(row.id)
      ElMessage.success('删除成功')
      await getList()
    })
    .catch(() => {})
}

// 预览图层
const handlePreview = (row: LayerApi.LayerVO) => {
  const url = row.url || ''
  let fixedType = row.type
  // 仅 /ImageServer 结尾才强制 imagery，其它一律保持原类型
  if (/\/ImageServer(\/?|\?.*)$/i.test(url)) {
    console.log(`[Layer Preview] 检测到 ImageServer URL: ${url}，强制设置类型为 imagery`)
    fixedType = 'imagery'
  }
  currentLayer.value = { ...row, type: fixedType }
  previewVisible.value = true
  previewLoading.value = true
  previewError.value = false
  previewErrorMessage.value = ''
  previewMapLoaded.value = false
  layerVisible.value = true
  // 等待dialog的opened事件处理器来初始化地图
}

// 在预览对话框完全打开后初始化地图
const onPreviewDialogOpened = () => {
  console.log('Preview dialog fully opened, initializing map...')
  initializationAttempts = 0
  clearObserver() // 清除之前的观察器

  // 设置观察器监听容器的出现
  setupContainerObserver()

  // 也尝试直接初始化
  setTimeout(() => {
    if (!previewMapLoaded.value && !previewMap) {
      tryInitMap()
    }
  }, 300)
}

// 清除观察器
const clearObserver = () => {
  if (containerObserver) {
    containerObserver.disconnect()
    containerObserver = null
  }
}

// 设置容器观察器
const setupContainerObserver = () => {
  // 在整个dialog中监听容器的出现
  const dialogEl = document.querySelector('.el-dialog')
  if (!dialogEl) {
    console.error('[Layer Preview] Dialog element not found for observer')
    return
  }

  containerObserver = new MutationObserver((mutations) => {
    if (previewMapRef.value && !previewMapLoaded.value && !previewMap) {
      console.log('[Layer Preview] Container detected by observer, initializing map')
      tryInitMap()
    }
  })

  containerObserver.observe(dialogEl, {
    childList: true,
    subtree: true
  })
}

// 尝试初始化地图
const tryInitMap = () => {
  initializationAttempts++
  console.log(`[Layer Preview] Initialization attempt ${initializationAttempts}`)

  if (previewMapRef.value) {
    // 容器存在，初始化地图
    initPreviewMap()
  } else if (initializationAttempts < 3) {
    // 再尝试几次
    setTimeout(() => tryInitMap(), 500)
  } else {
    // 多次尝试后放弃
    previewError.value = true
    previewLoading.value = false
    previewErrorMessage.value = '无法找到地图容器，请尝试刷新页面'
  }
}

// 重试初始化地图
const retryInitMap = () => {
  previewError.value = false
  previewLoading.value = true
  previewErrorMessage.value = ''
  initializationAttempts = 0
  tryInitMap()
}

// 关闭预览对话框前清理资源
const handlePreviewClose = (done: () => void) => {
  clearObserver()
  cleanup()
  done() // 正确调用done函数关闭对话框
}

// 清理资源
const cleanup = () => {
  if (previewMapView) {
    previewMapView.destroy()
    previewMapView = null
  }
  if (previewLayerInstance) {
    previewLayerInstance = null
  }
  previewMap = null
}

// 获取图层类型标签类型
const getLayerTypeTagType = (type: string) => {
  switch (type) {
    case 'feature':
      return 'success'
    case 'graphics':
      return 'primary'
    case 'wms':
      return 'warning'
    case 'wfs':
      return 'danger'
    case 'basemap':
      return 'info'
    case 'vector-tile':
      return 'info' // 或根据实际需求选用其它支持的类型
    default:
      return 'info' // 兜底返回合法类型，避免 el-tag 警告
  }
}

// 获取图层类型标签文本
const getLayerTypeLabel = (type: string) => {
  switch (type) {
    case 'feature':
      return '要素图层'
    case 'graphics':
      return '图形图层'
    case 'wms':
      return 'WMS服务'
    case 'wfs':
      return 'WFS服务'
    case 'basemap':
      return '底图图层'
    case 'vector-tile':
      return '矢量切片'
    default:
      return type
  }
}

// 导出操作
const handleExport = async () => {
  try {
    // 导出的二次确认
    await message.exportConfirm()
    // 发起导出
    exportLoading.value = true
    const data = await LayerApi.exportLayer(queryParams)
    download.excel(data, '图层列表.xls')
  } catch {
  } finally {
    exportLoading.value = false
  }
}

// 导入操作
const handleImport = () => {
  importFormRef.value.open()
}

// 初始化预览地图
const initPreviewMap = async () => {
  try {
    // 确保容器存在
    console.log('[Layer Preview] 检查地图容器:', previewMapRef.value)

    if (!previewMapRef.value) {
      console.error('[Layer Preview] 地图容器未找到')
      previewError.value = true
      previewErrorMessage.value = '地图容器初始化失败，请尝试刷新页面'
      previewLoading.value = false
      return
    }

    // 确保容器大小适合
    const containerStyle = window.getComputedStyle(previewMapRef.value)
    console.log('[Layer Preview] 容器大小:', containerStyle.width, containerStyle.height)

    previewLoading.value = true

    // 清理任何已存在的地图
    if (previewMapView) {
      previewMapView.destroy()
      previewMapView = null
    }
    if (previewMap) {
      previewMap = null
    }
    if (previewLayerInstance) {
      previewLayerInstance = null
    }

    // 确保ArcGIS API已加载
    await loadArcGISApi()

    if (!window.require) {
      throw new Error('ArcGIS API 未正确加载')
    }

    // 安装请求拦截器：将外部 GeoServer 绝对地址改写为相对路径以命中 Vite 代理（仅开发）
    if (import.meta.env.DEV) {
      await new Promise<void>((resolve) => {
        try {
          window.require(['esri/config'], (esriConfig: any) => {
            try {
              const tag = '__geoserver_proxy_interceptor_installed_preview__'
              if (esriConfig?.request?.interceptors && !(esriConfig as any)[tag]) {
                esriConfig.request.interceptors.push({
                  before(params: any) {
                    try {
                      const base = window.location?.origin || 'http://localhost'
                      const u = new URL(params.url, base)
                      if (
                        u.hostname === '39.106.149.110' &&
                        u.port === '8080' &&
                        u.pathname.startsWith('/geoserver')
                      ) {
                        params.url = `${u.pathname}${u.search || ''}`
                      }
                    } catch {}
                  }
                })
                ;(esriConfig as any)[tag] = true
                console.log('[Layer Preview] 已安装 GeoServer 请求拦截器（dev 代理）')
              }
            } catch (e) {
              console.warn('[Layer Preview] 安装请求拦截器失败:', e)
            } finally {
              resolve()
            }
          })
        } catch {
          resolve()
        }
      })
    }

    // 加载所需模块
    window.require(
      [
        'esri/Map',
        'esri/views/MapView',
        'esri/layers/FeatureLayer',
        'esri/layers/GraphicsLayer',
        'esri/layers/MapImageLayer',
        'esri/layers/WMSLayer',
        'esri/layers/WFSLayer',
        'esri/layers/VectorTileLayer',
        'esri/layers/WebTileLayer',
        'esri/layers/ImageryLayer',
        'esri/layers/TileLayer',
        'esri/Basemap'
      ],
      (
        Map,
        MapView,
        FeatureLayer,
        GraphicsLayer,
        MapImageLayer,
        WMSLayer,
        WFSLayer,
        VectorTileLayer,
        WebTileLayer,
        ImageryLayer,
        TileLayer,
        Basemap
      ) => {
        // 记录加载的模块类型，用于调试
        console.log('[ArcGIS] 加载的模块类型:', {
          ImageryLayer: typeof ImageryLayer,
          MapImageLayer: typeof MapImageLayer
        })
        // 创建预览地图
        previewMap = new Map({
          basemap: 'osm'
        })

        // 创建地图视图
        previewMapView = new MapView({
          container: previewMapRef.value,
          map: previewMap,
          center: [104.195, 35.675], // 中国中心
          zoom: 4,
          ui: {
            components: [] // 清空默认UI组件，我们将自定义缩放控件
          }
        })

        // 创建自定义缩放控件
        const zoomContainer = document.createElement('div')
        zoomContainer.className =
          'esri-widget esri-widget--button-container esri-interactive custom-zoom-btns'
        zoomContainer.style.cssText =
          'display:flex; flex-direction:column; background:white; border-radius:4px; box-shadow:0 1px 4px rgba(0,0,0,0.2);'

        // 创建放大按钮 (+)
        const zoomInBtn = document.createElement('div')
        zoomInBtn.className = 'esri-widget--button esri-interactive'
        zoomInBtn.title = '放大'
        zoomInBtn.style.cssText =
          'width:32px; height:32px; display:flex; align-items:center; justify-content:center; cursor:pointer; font-size:18px; font-weight:bold;'
        zoomInBtn.innerHTML = '+'
        zoomInBtn.addEventListener('click', () => {
          previewMapView.zoom += 1
        })

        // 创建缩小按钮 (-)
        const zoomOutBtn = document.createElement('div')
        zoomOutBtn.className = 'esri-widget--button esri-interactive'
        zoomOutBtn.title = '缩小'
        zoomOutBtn.style.cssText =
          'width:32px; height:32px; display:flex; align-items:center; justify-content:center; cursor:pointer; font-size:18px; font-weight:bold;'
        zoomOutBtn.innerHTML = '&#8722;' // 使用减号的HTML实体编码
        zoomOutBtn.addEventListener('click', () => {
          previewMapView.zoom -= 1
        })

        // 添加按钮到容器
        zoomContainer.appendChild(zoomInBtn)
        zoomContainer.appendChild(zoomOutBtn)

        // 将自定义缩放控件添加到地图UI
        previewMapView.ui.add(zoomContainer, 'top-left')

        // 添加当前图层到地图
        if (currentLayer.value && currentLayer.value.url) {
          addLayerToPreviewMap({
            FeatureLayer,
            GraphicsLayer,
            MapImageLayer,
            WMSLayer,
            WFSLayer,
            VectorTileLayer,
            WebTileLayer,
            ImageryLayer,
            TileLayer
          })
        }

        // 设置地图为已加载状态
        previewMapView.when(() => {
          previewMapLoaded.value = true
          previewLoading.value = false
        })
      },
      (error) => {
        console.error('[Layer Preview] 加载ArcGIS模块失败:', error)
        previewError.value = true
        previewErrorMessage.value = `加载地图模块失败: ${error.message || '未知错误'}`
        previewLoading.value = false
      }
    )
  } catch (error) {
    console.error('[Layer Preview] 初始化预览地图错误:', error)
    previewError.value = true
    previewErrorMessage.value = `初始化预览地图失败: ${error.message || '未知错误'}`
    previewLoading.value = false
  }
}

// 添加图层到预览地图
const addLayerToPreviewMap = (modules) => {
  if (!previewMap || !currentLayer.value || !currentLayer.value.url) return

  const layer = currentLayer.value
  const {
    FeatureLayer,
    GraphicsLayer,
    MapImageLayer,
    WMSLayer,
    WFSLayer,
    VectorTileLayer,
    WebTileLayer,
    ImageryLayer,
    TileLayer
  } = modules

  console.log(`[Layer Preview] 正在创建图层，类型: ${layer.type}, URL: ${layer.url}`)

  try {
    // Normalize GeoServer URLs to go through Vite proxy in development
    const normalizeUrlForDevProxy = (u: string | undefined) => {
      if (!u) return u as any
      if (import.meta.env.DEV) {
        try {
          const base = window.location?.origin || 'http://localhost'
          const urlObj = new URL(String(u), base)
          if (
            (urlObj.hostname === '39.106.149.110' && urlObj.port === '8080') ||
            urlObj.pathname.startsWith('/geoserver')
          ) {
            const path = urlObj.pathname.replace(/^\/geoserver/, '/geoserver')
            return `${'/geoserver'}${path.substring('/geoserver'.length)}${urlObj.search || ''}`
          }
        } catch (e) {
          console.warn('[Layer Preview] Failed to normalize URL for proxy', e)
        }
      }
      return u
    }
    const normalizedUrl = normalizeUrlForDevProxy(layer.url)
    // 根据图层类型创建图层
    switch (layer.type.toLowerCase()) {
      case 'feature':
        previewLayerInstance = new FeatureLayer({
          url: normalizedUrl,
          visible: layerVisible.value,
          title: layer.name
        })
        break
      case 'graphics':
        previewLayerInstance = new GraphicsLayer({
          visible: layerVisible.value,
          title: layer.name
        })
        break
      case 'wms':
        // Use base service URL for WMS; force relative path for dev proxy
        const wmsBaseUrl = (() => {
          try {
            const base = window.location?.origin || 'http://localhost'
            const u = new URL(String(normalizedUrl || ''), base)
            if (u.hostname === '39.106.149.110' && u.port === '8080') {
              return `${u.pathname}`
            }
            return `${u.origin}${u.pathname}`
          } catch {
            return String(normalizedUrl || '')
              .split('?')[0]
              .split('#')[0]
          }
        })()
        previewLayerInstance = new WMSLayer({
          url: wmsBaseUrl,
          visible: layerVisible.value,
          title: layer.name,
          imageFormat: 'image/png',
          customLayerParameters: {
            TRANSPARENT: 'TRUE',
            FORMAT_OPTIONS: 'backgroundColor:0x00000000'
          }
        })
        break
      case 'wfs':
        if (WFSLayer) {
          previewLayerInstance = new WFSLayer({
            url: normalizedUrl,
            visible: layerVisible.value,
            title: layer.name
          })
        } else {
          // 如果WFSLayer不可用，降级到FeatureLayer
          previewLayerInstance = new FeatureLayer({
            url: normalizedUrl,
            visible: layerVisible.value,
            title: layer.name
          })
        }
        break
      case 'imagery':
      case 'raster':
        // 采用ImageryLayer来处理ImageServer服务
        console.log('[Layer Preview] 创建ImageryLayer实例，函数类型:', typeof ImageryLayer)

        if (typeof ImageryLayer === 'function') {
          previewLayerInstance = new ImageryLayer({
            url: layer.url,
            visible: layerVisible.value,
            title: layer.name,
            pixelFilter: null,
            renderingRule: null,
            mosaicRule: null
          })

          // 添加调试监听器
          previewLayerInstance.when(
            () => {
              console.log('[Layer Preview] ImageryLayer 加载成功:', layer.url)
              // 自动缩放到影像服务范围
              if (previewLayerInstance.fullExtent) {
                previewMapView
                  .goTo(previewLayerInstance.fullExtent)
                  .then(() => {
                    console.log('[Layer Preview] 地图已缩放到 ImageryLayer 范围')
                  })
                  .catch((e) => {
                    console.warn('[Layer Preview] 缩放到 ImageryLayer 范围失败:', e)
                  })
              } else {
                // 如果没有fullExtent，尝试等到加载完毕后再获取
                previewLayerInstance.when(() => {
                  if (previewLayerInstance.fullExtent) {
                    previewMapView.goTo(previewLayerInstance.fullExtent)
                  } else {
                    console.warn('[Layer Preview] ImageryLayer 没有 fullExtent 属性，无法自动缩放')
                  }
                })
              }
            },
            (err) => {
              console.error('[Layer Preview] ImageryLayer 加载失败:', err)
              ElMessage.warning('该服务无法作为影像图层预览，已自动切换为地图服务')
              previewError.value = true
              previewErrorMessage.value = '影像图层加载失败，尝试使用地图服务...'
            }
          )
        } else {
          // 如果ImageryLayer不可用，则回退到MapImageLayer
          console.warn('[Layer Preview] ImageryLayer不可用，使用MapImageLayer作为替代')
          previewLayerInstance = new MapImageLayer({
            url: layer.url,
            visible: layerVisible.value,
            title: layer.name
          })
          // MapImageLayer加载后自动缩放和日志
          previewLayerInstance.when(
            () => {
              console.log(
                '[Layer Preview] MapImageLayer 加载成功(ImageryLayer fallback):',
                layer.url
              )
              if (previewLayerInstance.fullExtent) {
                previewMapView
                  .goTo(previewLayerInstance.fullExtent)
                  .then(() => {
                    console.log(
                      '[Layer Preview] 地图已缩放到 MapImageLayer 范围 (ImageryLayer fallback)'
                    )
                  })
                  .catch((e) => {
                    console.warn(
                      '[Layer Preview] 缩放到 MapImageLayer 范围失败 (ImageryLayer fallback):',
                      e
                    )
                  })
              } else {
                previewLayerInstance.when(() => {
                  if (previewLayerInstance.fullExtent) {
                    previewMapView.goTo(previewLayerInstance.fullExtent)
                  } else {
                    console.warn(
                      '[Layer Preview] MapImageLayer 没有 fullExtent 属性 (ImageryLayer fallback)，无法自动缩放'
                    )
                  }
                })
              }
            },
            (err) => {
              console.error('[Layer Preview] MapImageLayer 加载失败 (ImageryLayer fallback):', err)
              previewError.value = true
              previewErrorMessage.value =
                '地图服务也无法加载，请检查服务URL或网络连接。错误详情: ' + err.message
              ElMessage.error('地图服务加载失败: ' + err.message)
            }
          )
        }
        break
      case 'map-image':
        // MapImageLayer 处理 MapServer 服务
        let mapServerUrl = layer.url
        // 如果URL没有以数字结尾（即没有指定子图层），默认加/0
        if (/\/MapServer(\/?(\?.*)?)$/i.test(mapServerUrl)) {
          mapServerUrl = mapServerUrl.replace(/\/?(\?.*)?$/, '/0$1')
          console.warn(
            `[Layer Preview] MapServer URL未指定子图层，自动预览第一个子图层: ${mapServerUrl}`
          )
        }
        previewLayerInstance = new MapImageLayer({
          url: mapServerUrl,
          visible: layerVisible.value,
          title: layer.name
        })
        previewLayerInstance.when(
          () => {
            console.log('[Layer Preview] MapImageLayer 加载成功:', layer.url)
            if (previewLayerInstance.fullExtent) {
              previewMapView
                .goTo(previewLayerInstance.fullExtent)
                .then(() => {
                  console.log('[Layer Preview] 地图已缩放到 MapImageLayer 范围')
                })
                .catch((e) => {
                  console.warn('[Layer Preview] 缩放到 MapImageLayer 范围失败:', e)
                })
            } else {
              previewLayerInstance.when(() => {
                if (previewLayerInstance.fullExtent) {
                  previewMapView.goTo(previewLayerInstance.fullExtent)
                } else {
                  console.warn('[Layer Preview] MapImageLayer 没有 fullExtent 属性，无法自动缩放')
                }
              })
            }
          },
          (err) => {
            console.error('[Layer Preview] MapImageLayer 加载失败:', err)
            previewError.value = true
            previewErrorMessage.value =
              '地图服务加载失败，请检查服务URL或网络连接。错误详情: ' + err.message
            ElMessage.error('地图服务加载失败: ' + err.message)
          }
        )
        break
      case 'vector-tile':
        previewLayerInstance = new VectorTileLayer({
          url: layer.url,
          visible: layerVisible.value,
          title: layer.name
        })
        break
      case 'tile':
        previewLayerInstance = new TileLayer({
          url: layer.url,
          visible: layerVisible.value,
          title: layer.name
        })
        break
      case 'basemap':
        // 为basemap类型创建TileLayer
        previewLayerInstance = new WebTileLayer({
          urlTemplate: layer.url,
          visible: layerVisible.value,
          title: layer.name
        })
        break
      default:
        // 默认使用FeatureLayer
        previewLayerInstance = new FeatureLayer({
          url: layer.url,
          visible: layerVisible.value,
          title: layer.name
        })
    }

    // 添加图层到地图
    previewMap.add(previewLayerInstance)

    // 如果是特性图层，缩放到图层范围
    if (layer.type.toLowerCase() === 'feature' && previewLayerInstance.queryExtent) {
      previewLayerInstance.when(() => {
        previewLayerInstance
          .queryExtent()
          .then((response) => {
            if (response && response.extent) {
              previewMapView.goTo(response.extent)
            }
          })
          .catch((err) => {
            console.warn('[Layer Preview] 无法查询图层范围:', err)
          })
      })
    }
  } catch (error) {
    console.error(`[Layer Preview] 添加图层 ${layer.name} 到预览地图错误:`, error)
    previewError.value = true
    previewErrorMessage.value = `添加图层失败: ${error.message || '未知错误'}`
    previewLoading.value = false
  }
}

// 切换图层可见性
const toggleLayerVisibility = () => {
  if (previewLayerInstance) {
    previewLayerInstance.visible = layerVisible.value
  }
}

// 组件卸载前清理资源
onBeforeUnmount(() => {
  clearObserver()
  cleanup()
})
</script>

<style lang="scss" scoped>
.nowrap-form-labels :deep(.el-form-item__label) {
  white-space: nowrap;
}

.form-help-text {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: #909399;
}

.preview-map {
  width: 100%;
  height: 400px;
  background-color: #f5f7fa;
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

.layer-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 5px;
  color: #606266;
  font-size: 14px;
}

.preview-map-container {
  position: relative;
}

.preview-controls {
  margin-top: 15px;
  display: flex;
  justify-content: flex-end;
}
</style>
