<template>
  <div class="app-container">
    <doc-alert title="模块说明" type="info" url="https://doc.iocoder.cn" />
    
    <!-- 搜索面板 -->
    <SearchPanel>
      <el-form
        ref="queryFormRef"
        :model="queryParams"
        :inline="true"
        label-width="84px"
      >
        <el-form-item label="地图名称" prop="name">
          <el-input
            v-model="queryParams.name"
            placeholder="请输入地图名称"
            clearable
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item label="底图类型" prop="basemapType">
          <el-select v-model="queryParams.basemapType" placeholder="请选择底图类型" clearable>
            <el-option label="OpenStreetMap(新)" value="openstreetmap" />
            <el-option label="街道地图" value="streets" />
            <el-option label="卫星影像" value="satellite" />
            <el-option label="地形图" value="topo" />
            <el-option label="混合地图" value="hybrid" />
            <el-option label="灰色地图" value="gray" />
            <el-option label="暗色地图" value="dark-gray" />
            <el-option label="海洋地图" value="oceans" />
            <el-option label="国家地理" value="national-geographic" />
          </el-select>
        </el-form-item>
        <el-form-item label="地图引擎" prop="engineType">
          <el-select v-model="queryParams.engineType" placeholder="请选择地图引擎" clearable>
            <el-option label="ArcGIS JS" value="arcgis" />
            <el-option label="GeoServer + Leaflet" value="geoserver-leaflet" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="enabled">
          <el-select v-model="queryParams.enabled" placeholder="是否启用" clearable>
            <el-option label="启用" :value="true" />
            <el-option label="停用" :value="false" />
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
        title="地图列表"
        :total="total"
        v-model:density="tableDensity"
        v-model:columns="tableColumns"
        @refresh="getList"
      >
        <template #actions>
          <el-button
            type="primary"
            @click="openForm('create')"
            v-hasPermi="['webgis:map-setting:create']"
          >
            <Icon icon="ep:plus" class="mr-5px" /> 新增
          </el-button>
          <el-button
            type="info"
            plain
            @click="handleViewDefault"
            v-hasPermi="['webgis:map-setting:query']"
          >
            <Icon icon="ep:map" class="mr-5px" /> 默认地图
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
            v-hasPermi="['webgis:map-setting:export']"
          >
            <Icon icon="ep:download" class="mr-5px" /> 导出
          </el-button>
        </template>
      </ListTableToolbar>
      <el-table v-loading="loading" :data="list" :size="tableDensity">
        <el-table-column label="编号" align="center" prop="id" v-if="tableColumns.id" />
        <el-table-column label="地图名称" align="center" prop="name" v-if="tableColumns.name" />
        <el-table-column label="初始中心点" align="center" v-if="tableColumns.center">
          <template #default="scope">
            {{ scope.row.centerLongitude }}, {{ scope.row.centerLatitude }}
          </template>
        </el-table-column>
        <el-table-column label="初始缩放级别" align="center" prop="zoomLevel" v-if="tableColumns.zoomLevel" />
        <el-table-column label="默认底图类型" align="center" prop="basemapType" v-if="tableColumns.basemapType">
          <template #default="scope">
            <dict-tag :type="DICT_TYPE.WEBGIS_BASEMAP_TYPE" :value="scope.row.basemapType" />
          </template>
        </el-table-column>
        <el-table-column label="地图引擎" align="center" prop="engineType" v-if="tableColumns.engineType">
          <template #default="scope">
            <span v-if="scope.row.engineType === 'geoserver-leaflet'">GeoServer + Leaflet</span>
            <span v-else>ArcGIS JS</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="enabled" v-if="tableColumns.enabled">
          <template #default="scope">
            <el-tag :type="scope.row.enabled ? 'success' : 'danger'">
              {{ scope.row.enabled ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="是否默认" align="center" v-if="tableColumns.isDefault">
          <template #default="scope">
              <el-tag v-if="scope.row.isDefault || scope.row.defaultFlag" type="success">是</el-tag>
              <el-tag v-else type="info">否</el-tag>
          </template>
        </el-table-column>
        <el-table-column
          label="创建时间"
          align="center"
          prop="createTime"
          width="180"
          v-if="tableColumns.createTime"
        >
          <template #default="scope">
            <span>{{ formatDate(scope.row.createTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="200">
          <template #default="scope">
            <el-button
              link
              type="primary"
              @click="openForm('update', scope.row.id)"
              v-hasPermi="['webgis:map-setting:update']"
            >
              编辑
            </el-button>
            <el-button
              link
              type="primary"
              @click="handleView(scope.row.id)"
              v-hasPermi="['webgis:map-setting:query']"
            >
              预览
            </el-button>
            <el-button
              link
              type="danger"
              @click="handleDelete(scope.row)"
              v-hasPermi="['webgis:map-setting:delete']"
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
      width="600px"
      append-to-body
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="formRules"
        label-width="120px"
      >
        <el-form-item label="地图名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入地图名称" />
        </el-form-item>
        <el-form-item label="中心点经度" prop="centerLongitude">
          <el-input-number
            v-model="form.centerLongitude"
            :precision="6"
            :step="0.000001"
            :max="180"
            :min="-180"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="中心点纬度" prop="centerLatitude">
          <el-input-number
            v-model="form.centerLatitude"
            :precision="6"
            :step="0.000001"
            :max="90"
            :min="-90"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="初始缩放级别" prop="zoomLevel">
          <el-input-number v-model="form.zoomLevel" :min="1" :max="20" style="width: 100%" />
        </el-form-item>
        <el-form-item label="默认底图类型" prop="basemapType">
          <el-select v-model="form.basemapType" placeholder="请选择底图类型" style="width: 100%">
            <el-option label="OpenStreetMap(新)" value="openstreetmap" />
            <el-option label="街道地图" value="streets" />
            <el-option label="卫星影像" value="satellite" />
            <el-option label="地形图" value="topo" />
            <el-option label="混合地图" value="hybrid" />
            <el-option label="灰色地图" value="gray" />
            <el-option label="暗色地图" value="dark-gray" />
            <el-option label="海洋地图" value="oceans" />
            <el-option label="国家地理" value="national-geographic" />
          </el-select>
        </el-form-item>
        <el-form-item label="地图引擎" prop="engineType">
          <el-select v-model="form.engineType" placeholder="请选择地图引擎" style="width: 100%">
            <el-option label="ArcGIS JS" value="arcgis" />
            <el-option label="GeoServer + Leaflet" value="geoserver-leaflet" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="enabled">
          <el-radio-group v-model="form.enabled">
            <el-radio :value="true" label="启用" />
            <el-radio :value="false" label="停用" />
          </el-radio-group>
        </el-form-item>
        <el-form-item label="是否默认" prop="isDefault">
          <el-radio-group v-model="form.isDefault" @change="(val) => { form.defaultFlag = val; console.log('Default status changed to:', val) }">
            <el-radio :value="true">是</el-radio>
            <el-radio :value="false">否</el-radio>
          </el-radio-group>
        </el-form-item>
        <div class="text-sm text-gray-500">加载地图时自动使用默认设置</div>
        <div v-if="form.isDefault" class="text-sm text-orange-500 mt-1">注意：设置为默认后，其他地图设置将不再是默认</div>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="formLoading">确定</el-button>
      </template>
    </el-dialog>

    <!-- 预览弹窗 -->
    <el-dialog
      title="地图预览"
      v-model="previewVisible"
      width="80%"
      append-to-body
      destroy-on-close
    >
      <div class="preview-map" ref="previewMapRef"></div>
    </el-dialog>
    
    <!-- 导入弹窗 -->
    <MapSettingImportForm ref="importFormRef" @success="getList" />
  </div>
</template>

<script setup lang="ts">
import { DICT_TYPE } from '@/utils/dict'
import { formatDate } from '@/utils/formatTime'
import * as MapSettingApi from '@/api/webgis/map'
import download from '@/utils/download'
import { useI18n } from '@/hooks/web/useI18n'
import { useMessage } from '@/hooks/web/useMessage'
import { ElMessage, ElMessageBox, FormInstance, FormRules } from 'element-plus'
import { reactive, ref, computed, onMounted, nextTick } from 'vue'
import MapSettingImportForm from '../map-setting/MapSettingImportForm.vue'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'

const { t } = useI18n() // 国际化

// 列表相关变量
const loading = ref(true)
const list = ref<MapSettingApi.MapSettingVO[]>([])
const total = ref(0)
const queryFormRef = ref<FormInstance>()
const queryParams = reactive<MapSettingApi.MapSettingPageReqVO>({
  pageNo: 1,
  pageSize: 10,
  name: undefined,
  basemapType: undefined,
  engineType: undefined,
  enabled: undefined,
  createTime: []
})

// 表单相关变量
const dialogVisible = ref(false)
const formLoading = ref(false)
const formType = ref('')
const formRef = ref<FormInstance>()
const form = reactive<MapSettingApi.MapSettingCreateReqVO | MapSettingApi.MapSettingUpdateReqVO>({
  name: '',
  centerLongitude: 116.3,
  centerLatitude: 39.9,
  zoomLevel: 10,
  basemapType: 'streets',
  engineType: 'arcgis',
  enabled: true,
  remark: ''
})
const formRules = reactive<FormRules>({
  name: [{ required: true, message: '地图名称不能为空', trigger: 'blur' }],
  centerLongitude: [{ required: true, message: '中心点经度不能为空', trigger: 'blur' }],
  centerLatitude: [{ required: true, message: '中心点纬度不能为空', trigger: 'blur' }],
  zoomLevel: [{ required: true, message: '初始缩放级别不能为空', trigger: 'blur' }],
  basemapType: [{ required: true, message: '默认底图类型不能为空', trigger: 'change' }]
})
const formTitle = computed(() => {
  return formType.value === 'create' ? '创建地图设置' : '编辑地图设置'
})

// 预览相关变量
const previewVisible = ref(false)
const previewMapRef = ref<HTMLElement>()
const currentMapSetting = ref<MapSettingApi.MapSettingVO>()

// 导出相关变量
const exportLoading = ref(false)

// 导入相关变量
const importFormRef = ref()
const message = useMessage()

// 表格密度和列设置
const tableDensity = ref<'large' | 'default' | 'small'>('default')
const tableColumns = ref({
  id: true,
  name: true,
  center: true,
  zoomLevel: true,
  basemapType: true,
  engineType: true,
  enabled: true,
  isDefault: true,
  createTime: true
})

// 初始化
onMounted(() => {
  getList()
})

// 将后端 defaultFlag 转换为前端 isDefault
const mapBackendToFrontendFields = (backendItem) => {
  const frontendItem = { ...backendItem }
  
  // Detailed logging to understand what we're receiving
  console.log('Raw backend item:', JSON.stringify(backendItem))
  
  // Handle all possible property name variations
  if (backendItem.defaultFlag !== undefined) {
    console.log(`Setting isDefault from defaultFlag: ${backendItem.defaultFlag}`)
    frontendItem.isDefault = backendItem.defaultFlag
  } else if (backendItem.is_default !== undefined) {
    console.log(`Setting isDefault from is_default: ${backendItem.is_default}`)
    frontendItem.isDefault = backendItem.is_default
  } else {
    // If neither field exists, default to false
    console.log('No default field found, setting isDefault to false')
    frontendItem.isDefault = false
  }
  
  // Convert to proper boolean
  frontendItem.isDefault = Boolean(frontendItem.isDefault) ||
                          frontendItem.isDefault === 1 || 
                          frontendItem.isDefault === '1' || 
                          frontendItem.isDefault === 'true'
  
  // Keep both field names for compatibility
  frontendItem.defaultFlag = frontendItem.isDefault
  
  console.log(`Converted isDefault value: ${frontendItem.isDefault}`)
  
  return frontendItem
}

// 将前端 isDefault 转换为后端 defaultFlag
const mapFrontendToBackendFields = (frontendItem) => {
  const backendItem = { ...frontendItem }
  
  // Log the input data
  console.log('Frontend item before conversion:', JSON.stringify(frontendItem))
  
  // Handle isDefault conversion to defaultFlag
  if (backendItem.isDefault !== undefined) {
    // Convert to proper boolean
    backendItem.defaultFlag = Boolean(backendItem.isDefault)
    console.log(`Converting isDefault ${backendItem.isDefault} to defaultFlag ${backendItem.defaultFlag}`)
    // Remove the frontend property to avoid duplicate submission
    delete backendItem.isDefault
  }
  
  // Log the output data
  console.log('Backend item after conversion:', JSON.stringify(backendItem))
  return backendItem
}

// 获取列表数据
const getList = async () => {
  loading.value = true
  try {
    console.log('Fetching map setting list with params:', queryParams)
    const res = await MapSettingApi.getMapSettingPage(queryParams)
    console.log('Map setting list response:', res)
    
    // Handle different response structures
    if (res && res.data && res.data.list) {
      // Standard structure: { data: { list: [...], total: ... } }
      // Map backend fields to frontend
      list.value = res.data.list.map(mapBackendToFrontendFields)
      
      // Detailed logging for debugging
      console.log('Map settings with processed values:', list.value.map(item => ({
        id: item.id,
        name: item.name,
        isDefault: item.isDefault,
        rawData: res.data.list.find(i => i.id === item.id)
      })))
      total.value = res.data.total
      console.log(`Loaded ${res.data.list.length} map settings successfully`)
    } else if (res && Array.isArray(res.list)) {
      // Alternative structure: { list: [...], total: ... }
      list.value = res.list
      total.value = res.total || 0
      console.log(`Loaded ${res.list.length} map settings successfully (alternative format)`)
    } else if (res && Array.isArray(res)) {
      // Third possible structure: direct array
      list.value = res
      total.value = res.length
      console.log(`Loaded ${res.length} map settings successfully (array format)`)
    } else {
      // Fallback to empty list if the structure is not as expected
      list.value = []
      total.value = 0
      console.warn('Map setting list response structure unexpected:', res)
    }
  } catch (error) {
    console.error('Error fetching map setting list:', error)
    ElMessage.error('获取地图设置列表失败')
  } finally {
    loading.value = false
  }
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
    // 这里需要用类型断言，因为TypeScript无法确定id在此处一定存在
    getMapSetting(id)
  }
}

// 获取地图设置详情
const getMapSetting = async (id: number) => {
  try {
    console.log('Fetching map setting details for ID:', id)
    const res = await MapSettingApi.getMapSetting(id)
    console.log('Map setting detail response:', res)
    
    // Handle different response structures
    if (res && res.data) {
      // Standard structure: { data: {...} }
      const mappedData = mapBackendToFrontendFields(res.data)
      Object.assign(form, mappedData)
    } else if (res && res.id) {
      // Alternative structure: direct object
      const mappedData = mapBackendToFrontendFields(res)
      Object.assign(form, mappedData)
    } else {
      console.warn('Map setting detail response structure unexpected:', res)
      ElMessage.warning('地图设置详情数据结构异常')
    }
    
    console.log('Form after mapping:', form)
  } catch (error) {
    console.error('Error fetching map setting details:', error)
    ElMessage.error('获取地图设置详情失败')
  }
}

// 重置表单
const resetForm = () => {
  form.id = undefined
  form.name = ''
  form.centerLongitude = 116.3
  form.centerLatitude = 39.9
  form.zoomLevel = 10
  form.basemapType = 'streets'
  form.enabled = true
  form.isDefault = false
  form.defaultFlag = false // Ensure defaultFlag is also reset
  form.remark = ''
  
  formRef.value?.resetFields()
}

// 提交表单
const submitForm = async () => {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    
    // 处理表单数据 - 将前端字段转换为后端字段
    const data = mapFrontendToBackendFields({ ...form })
    
    formLoading.value = true
    try {
      console.log('Submitting map setting form with converted fields:', data)
      // 更新
      if (formType.value === 'update') {
        const response = await MapSettingApi.updateMapSetting(data)
        console.log('Update response:', response)
        ElMessage.success('更新成功')
        console.log('Map setting updated successfully')
      } else {
        // 新增
        const response = await MapSettingApi.createMapSetting(data)
        console.log('Create response:', response)
        ElMessage.success('创建成功')
        console.log('Map setting created successfully')
      }
      // 关闭弹窗
      dialogVisible.value = false
      
      // Always reset to page 1 when refreshing after create/update
      queryParams.pageNo = 1
      
      // Add a small delay before refreshing to ensure backend processing is complete
      console.log('Waiting 100ms before refreshing map setting list...')
      setTimeout(async () => {
        // 刷新列表数据
        await getList()
        console.log('Map setting list refreshed successfully')
      }, 100)
    } catch (error) {
      console.error('Error submitting map setting form:', error)
      ElMessage.error(formType.value === 'update' ? '更新失败' : '创建失败')
    } finally {
      formLoading.value = false
    }
  })
}

// 删除操作
const handleDelete = (row: MapSettingApi.MapSettingVO) => {
  ElMessageBox.confirm(`是否确认删除地图设置"${row.name}"?`, '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    await MapSettingApi.deleteMapSetting(row.id)
    ElMessage.success('删除成功')
    await getList()
  }).catch(() => {})
}

// 预览地图
const handleView = async (id: number) => {
  try {
    const res = await MapSettingApi.getMapSetting(id)
    currentMapSetting.value = res.data
    previewVisible.value = true
    
    // 在Dialog打开后初始化地图
    nextTick(() => {
      // 这里实际上需要集成ArcGIS API，为了简化示例，这里只做一个占位符
      if (previewMapRef.value) {
        previewMapRef.value.innerHTML = `
          <div style="padding: 20px; text-align: center;">
            <h3>地图预览: ${currentMapSetting.value?.name}</h3>
            <p>中心点: ${currentMapSetting.value?.centerLongitude}, ${currentMapSetting.value?.centerLatitude}</p>
            <p>缩放级别: ${currentMapSetting.value?.zoomLevel}</p>
            <p>底图类型: ${currentMapSetting.value?.basemapType}</p>
            <div style="color: #999; margin-top: 30px;">
              实际应用中，这里会初始化ArcGIS JavaScript API地图组件
            </div>
          </div>
        `
      }
    })
  } catch (error) {
    console.error('Error loading map settings:', error)
    ElMessage.error('加载地图设置失败')
  }
}

// 使用默认设置预览地图
const handleViewDefault = async () => {
  try {
    ElMessage.info('正在加载默认地图设置...')
    const res = await MapSettingApi.getDefaultMapSetting()
    
    if (!res.data) {
      ElMessage.warning('未找到默认地图设置，请先创建并启用默认地图设置')
      return
    }
    
    currentMapSetting.value = res.data
    previewVisible.value = true
    
    // 在Dialog打开后初始化地图
    nextTick(() => {
      // 这里实际上需要集成ArcGIS API，为了简化示例，这里只做一个占位符
      if (previewMapRef.value) {
        previewMapRef.value.innerHTML = `
          <div style="padding: 20px; text-align: center;">
            <h3>默认地图: ${currentMapSetting.value?.name}</h3>
            <p>中心点: ${currentMapSetting.value?.centerLongitude}, ${currentMapSetting.value?.centerLatitude}</p>
            <p>缩放级别: ${currentMapSetting.value?.zoomLevel}</p>
            <p>底图类型: ${currentMapSetting.value?.basemapType}</p>
            <div style="color: #999; margin-top: 30px;">
              实际应用中，这里会初始化ArcGIS JavaScript API地图组件
            </div>
          </div>
        `
      }
    })
  } catch (error) {
    console.error('Error loading default map settings:', error)
    ElMessage.error('加载默认地图设置失败')
  }
}

// 导出操作
const handleExport = async () => {
  try {
    // 导出的二次确认
    await message.exportConfirm()
    // 发起导出
    exportLoading.value = true
    const data = await MapSettingApi.exportMapSetting(queryParams)
    download.excel(data, '地图设置列表.xls')
  } catch {
  } finally {
    exportLoading.value = false
  }
}

// 导入操作
const handleImport = () => {
  importFormRef.value.open()
}
</script>

<style lang="scss" scoped>
:deep(.el-form-item__label) {
  white-space: nowrap;
}

.preview-map {
  width: 100%;
  height: 600px;
  border: 1px solid #ddd;
  border-radius: 4px;
}
</style>
