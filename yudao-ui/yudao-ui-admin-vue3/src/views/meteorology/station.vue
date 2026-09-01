<template>
  <div class="meteorology-page">
    <ContentWrap>
      <!-- Page Header -->
      <div class="page-header">
        <h2>气象监测记录</h2>
        <p>环境监测气象数据管理与分析</p>
      </div>

      <!-- Search Panel -->
    <SearchPanel>
      <el-form ref="queryFormRef" :model="queryParams" label-width="80px" :inline="true">
        <el-form-item label="日期范围" prop="recordDate">
          <el-date-picker
            v-model="queryParams.recordDate"
            type="daterange"
            range-separator="-"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
            :shortcuts="dateShortcuts"
            clearable
            style="width: 240px"
            unlink-panels
          />
        </el-form-item>
        <el-form-item label="站点名称" prop="stationName">
          <el-input v-model="queryParams.stationName" placeholder="请输入站点名称" clearable style="width: 180px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">
            <Icon icon="ep:search" class="mr-5px" />
            搜索
          </el-button>
          <el-button @click="resetQuery">
            <Icon icon="ep:refresh" class="mr-5px" />
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </SearchPanel>

    <!-- Table Toolbar -->
    <ListTableToolbar
      :title="pageTitle"
      :total="total"
      @refresh="getList"
      v-model="tableSize"
      :columns="columnSettings"
      @update:columns="onColumnSettingsChange"
    >
      <template #actions>
        <div class="action-toolbar">
          <el-button
            class="btn-batch-delete"
            :disabled="!canBatchDelete"
            @click="handleBatchDelete"
          >
            <Icon icon="ep:delete" class="mr-5px" />
            批量删除
          </el-button>
          <el-button class="btn-add" @click="openCreate">
            <Icon icon="ep:plus" class="mr-5px" />
            新增
          </el-button>
          <el-button class="btn-import" @click="openImport">
            <Icon icon="ep:upload" class="mr-5px" />
            批量导入
          </el-button>
          <el-button class="btn-export" @click="handleExport" :loading="exporting">
            <Icon icon="ep:download" class="mr-5px" />
            导出
          </el-button>
        </div>
      </template>
    </ListTableToolbar>

    <!-- Table -->
    <el-table
      v-loading="loading"
      :data="list"
      :size="tableSize"
      row-key="id"
      ref="tableRef"
      @selection-change="handleSelectionChange"
      border
    >
      <el-table-column type="selection" width="46" align="center" v-if="tableColumns.selection" />
      <el-table-column
        type="index"
        :index="(i: number) => (queryParams.pageNo - 1) * queryParams.pageSize + i + 1"
        label="#"
        width="50"
        align="center"
        v-if="tableColumns.index"
      />
      <el-table-column label="站点名称" align="left" prop="stationName" width="120" v-if="tableColumns.stationName">
        <template #default="scope">
          <el-link type="primary" @click="goStation(scope.row)">{{ scope.row.stationName }}</el-link>
        </template>
      </el-table-column>
      <el-table-column label="日期" align="center" prop="recordDate" :formatter="fmtDate" width="180" v-if="tableColumns.recordDate" />
      <el-table-column label="电池电压(V)" align="right" prop="batteryVoltageV" :formatter="fmt2" width="120" v-if="tableColumns.batteryVoltageV" />
      <el-table-column label="风向(°)" align="right" prop="windDirectionDeg" :formatter="fmt2" width="110" v-if="tableColumns.windDirectionDeg" />
      <el-table-column label="大气压力(hpa)" align="right" prop="atmosphericPressureHpa" :formatter="fmt2" width="140" v-if="tableColumns.atmosphericPressureHpa" />
      <el-table-column label="空气温度(℃)" align="right" prop="airTemperatureC" :formatter="fmt2" width="130" v-if="tableColumns.airTemperatureC" />
      <el-table-column label="空气湿度(%)" align="right" prop="airHumidityPct" :formatter="fmt2" width="130" v-if="tableColumns.airHumidityPct" />
      <el-table-column label="风速(m/s)" align="right" prop="windSpeedMs" :formatter="fmt3" width="120" v-if="tableColumns.windSpeedMs" />
      <el-table-column label="雨量(mm)" align="right" prop="rainfallMm" :formatter="fmt3" width="120" v-if="tableColumns.rainfallMm" />
      <el-table-column label="操作" align="center" width="120" fixed="right" v-if="tableColumns.actions">
        <template #default="scope">
          <el-button link type="primary" @click="openEdit(scope.row)">编辑</el-button>
          <el-button link type="danger" @click="handleDelete(scope.row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- Pagination -->
    <Pagination
      :total="total"
      v-model:page="queryParams.pageNo"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- Create/Edit Dialog -->
    <el-dialog v-model="formVisible" :title="formType === 'create' ? '新增气象监测记录' : '编辑气象监测记录'" width="760px" destroy-on-close>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="130px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="站点名称">
              <el-select
                v-if="!stationLocked"
                v-model="form.stationPkId"
                placeholder="请选择或输入新站点"
                filterable
                allow-create
                default-first-option
                clearable
                style="width: 100%"
                @change="onStationSelect"
              >
                <el-option v-for="opt in stationOptions" :key="opt.id" :label="opt.name" :value="opt.id" />
              </el-select>
              <el-input v-else :model-value="form.stationName" disabled style="width: 100%">
                <template #suffix>
                  <el-tag type="warning" size="small" style="cursor:pointer" @click="stationLocked = false">已锁定</el-tag>
                </template>
              </el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="监测日期" prop="recordDate">
              <el-date-picker v-model="form.recordDate" type="date" format="YYYY-MM-DD" value-format="YYYY-MM-DD" placeholder="请选择日期" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <div class="form-section-title">气象参数</div>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="电池电压(V)">
              <el-input-number v-model="form.batteryVoltageV" :precision="2" :step="0.1" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="风向(°)">
              <el-input-number v-model="form.windDirectionDeg" :precision="2" :step="1" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="大气压力(hpa)">
              <el-input-number v-model="form.atmosphericPressureHpa" :precision="2" :step="0.1" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="空气温度(℃)">
              <el-input-number v-model="form.airTemperatureC" :precision="2" :step="0.1" :min="-100" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="空气湿度(%)">
              <el-input-number v-model="form.airHumidityPct" :precision="2" :step="0.1" :min="0" :max="100" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="风速(m/s)">
              <el-input-number v-model="form.windSpeedMs" :precision="3" :step="0.1" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="雨量(mm)">
              <el-input-number v-model="form.rainfallMm" :precision="3" :step="0.1" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- Import Dialog -->
    <el-dialog v-model="importVisible" title="批量导入气象监测记录" width="520px" destroy-on-close>
      <div class="mb-4">
        <el-button type="primary" @click="handleImportTemplate">
          <Icon icon="ep:download" class="mr-5px" />
          下载导入模板
        </el-button>
      </div>
      <div class="mb-4">
        <el-switch v-model="updateSupport" active-text="允许更新已存在记录" />
      </div>
      <el-upload v-model:file-list="importFileList" :auto-upload="false" :limit="1" accept=".xlsx,.xls" drag class="upload-demo">
        <Icon icon="ep:upload-filled" :size="40" class="el-icon--upload" />
        <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
        <template #tip>
          <div class="el-upload__tip">只能上传 xlsx/xls 文件</div>
          <div class="el-upload__tip">请删除示例数据后导入</div>
        </template>
      </el-upload>
      <template #footer>
        <el-button @click="handleImportCancel">取消</el-button>
        <el-button type="primary" @click="handleImportSubmit" :loading="importLoading">确定导入</el-button>
      </template>
    </el-dialog>
    </ContentWrap>
  </div>
</template>

<script lang="ts" setup>
import { reactive, ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import download from '@/utils/download'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'
import {
  getMeteorologyRecordPage,
  createMeteorologyRecord,
  updateMeteorologyRecord,
  deleteMeteorologyRecord,
  deleteMeteorologyRecordBatch,
  exportMeteorologyRecord,
  getMeteorologyRecordImportTemplate,
  importMeteorologyRecord
} from '@/api/meteorology'
import { getEnvironmentalMonitoringStationPage } from '@/api/env/station'

const message = useMessage()

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const exporting = ref(false)

const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  recordDate: undefined as any,
  stationPkId: undefined as any,
  stationName: undefined as any
})
const queryFormRef = ref()

// Table settings
const tableSize = ref<'large' | 'default' | 'small'>('default')
const tableColumns = ref({
  selection: true,
  index: true,
  stationName: true,
  recordDate: true,
  batteryVoltageV: true,
  windDirectionDeg: true,
  atmosphericPressureHpa: true,
  airTemperatureC: true,
  airHumidityPct: true,
  windSpeedMs: true,
  rainfallMm: true,
  actions: true
})

const buildColumnSettings = () => ([
  { key: 'selection', label: '选择', visible: tableColumns.value.selection },
  { key: 'index', label: '#', visible: tableColumns.value.index },
  { key: 'stationName', label: '站点名称', visible: tableColumns.value.stationName },
  { key: 'recordDate', label: '日期', visible: tableColumns.value.recordDate },
  { key: 'batteryVoltageV', label: '电池电压(V)', visible: tableColumns.value.batteryVoltageV },
  { key: 'windDirectionDeg', label: '风向(°)', visible: tableColumns.value.windDirectionDeg },
  { key: 'atmosphericPressureHpa', label: '大气压力(hpa)', visible: tableColumns.value.atmosphericPressureHpa },
  { key: 'airTemperatureC', label: '空气温度(℃)', visible: tableColumns.value.airTemperatureC },
  { key: 'airHumidityPct', label: '空气湿度(%)', visible: tableColumns.value.airHumidityPct },
  { key: 'windSpeedMs', label: '风速(m/s)', visible: tableColumns.value.windSpeedMs },
  { key: 'rainfallMm', label: '雨量(mm)', visible: tableColumns.value.rainfallMm },
  { key: 'actions', label: '操作', visible: tableColumns.value.actions }
])
const columnSettings = ref<any[]>(buildColumnSettings())
const onColumnSettingsChange = (cols: any[]) => {
  columnSettings.value = Array.isArray(cols) ? cols : []
  cols.forEach((c: any) => {
    if (c && typeof c.key === 'string') {
      ;(tableColumns.value as any)[c.key] = !!c.visible
    }
  })
}

// Date shortcuts
const dateShortcuts = [
  {
    text: '最近7天',
    value: () => {
      const end = dayjs().endOf('day')
      const start = dayjs().subtract(6, 'day').startOf('day')
      return [start.toDate(), end.toDate()]
    }
  },
  {
    text: '最近30天',
    value: () => {
      const end = dayjs().endOf('day')
      const start = dayjs().subtract(29, 'day').startOf('day')
      return [start.toDate(), end.toDate()]
    }
  },
  {
    text: '本月',
    value: () => {
      const start = dayjs().startOf('month')
      const end = dayjs().endOf('month')
      return [start.toDate(), end.toDate()]
    }
  }
]

// Selection
const tableRef = ref()
const selection = ref<any[]>([])
const handleSelectionChange = (rows: any[]) => {
  selection.value = rows || []
}
const canBatchDelete = computed(() => (selection.value?.length ?? 0) > 0)

// Station meta
const route = useRoute()
const router = useRouter()
const metaQuery: any = (route.meta as any)?.query || {}
const pageTitle = computed(() => '气象监测记录')
const isFixedStation = computed(() => {
  const q: any = (route.query as any) || {}
  return !!q?.stationId
})
// Get list
const getList = async () => {
  loading.value = true
  try {
    const params = buildPageParams(queryParams)
    const res = await getMeteorologyRecordPage(params)
    list.value = (res as any)?.list || []
    total.value = (res as any)?.total || 0
  } catch (error) {
    console.error('Failed to fetch meteorology data:', error)
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.pageNo = 1
  getList()
}

const resetQuery = () => {
  queryFormRef.value?.resetFields?.()
  queryParams.pageNo = 1
  queryParams.pageSize = 10
  queryParams.recordDate = undefined
  ;(queryParams as any).stationPkId = undefined
  queryParams.stationName = undefined
  getList()
}

// Form
const formVisible = ref(false)
const formType = ref<'create' | 'update'>('create')
const submitting = ref(false)
const formRef = ref()

const stationOptions = ref<{ id: number; name: string }[]>([])
const stationLocked = ref(false)

const loadStationOptions = async () => {
  try {
    const res: any = await getEnvironmentalMonitoringStationPage({ pageNo: 1, pageSize: 100, status: 1, stationType: '气象监测' })
    stationOptions.value = (res?.list || []).map((s: any) => ({ id: s.id, name: s.name }))
  } catch {
    stationOptions.value = []
  }
}

const onStationSelect = (val: number | string | undefined) => {
  const st = stationOptions.value.find((s) => s.id === val)
  if (st) {
    form.stationPkId = st.id
    form.stationName = st.name
  } else if (typeof val === 'string' && val.trim()) {
    form.stationPkId = val.trim()  // keep string so el-select still shows the typed text
    form.stationName = val.trim()
  } else {
    form.stationPkId = undefined as any
    form.stationName = ''
  }
}

const defaultForm = () => ({
  id: undefined,
  stationPkId: undefined,
  stationName: undefined,
  recordDate: undefined,
  batteryVoltageV: undefined,
  windDirectionDeg: undefined,
  atmosphericPressureHpa: undefined,
  airTemperatureC: undefined,
  airHumidityPct: undefined,
  windSpeedMs: undefined,
  rainfallMm: undefined
})
const form = reactive<any>(defaultForm())

const rules = {
  recordDate: [{ required: true, message: '请选择监测日期', trigger: 'change' }]
}

const openCreate = () => {
  formType.value = 'create'
  Object.assign(form, defaultForm())
  const q: any = route.query || {}
  if (q.stationId) {
    form.stationPkId = Number(q.stationId)
    form.stationName = q.stationName ? String(q.stationName) : ''
    stationLocked.value = true
  } else {
    stationLocked.value = false
  }
  loadStationOptions()
  formVisible.value = true
}

const openEdit = (row: any) => {
  formType.value = 'update'
  const recordDate = row.recordDate ? dayjs(row.recordDate).format('YYYY-MM-DD') : undefined
  Object.assign(form, { ...defaultForm(), ...row, recordDate })
  stationLocked.value = !!row.stationPkId
  loadStationOptions()
  formVisible.value = true
}

const submitForm = async () => {
  await formRef.value?.validate?.()
  submitting.value = true
  try {
    const payload: any = { ...form }
    if (payload.recordDate) {
      const d = payload.recordDate
      payload.recordDate = dayjs(typeof d === 'number' ? d : String(d).slice(0, 10)).valueOf()
    }
    // stationPkId must be a number; if still a string the user typed a new station name
    if (typeof payload.stationPkId === 'string') {
      payload.stationPkId = undefined
    }
    const isNewStation = !payload.stationPkId && payload.stationName
    if (formType.value === 'create') {
      await createMeteorologyRecord(payload)
      message.success('新增成功')
    } else {
      await updateMeteorologyRecord(payload)
      message.success('更新成功')
    }
    if (isNewStation) {
      message.warning(`站点"${payload.stationName}"不存在，已自动在监测站点中新建`)
    }
    formVisible.value = false
    getList()
  } finally {
    submitting.value = false
  }
}

// Delete
const handleDelete = async (id: number) => {
  try {
    await message.delConfirm()
    await deleteMeteorologyRecord(id)
    message.success('删除成功')
    await getList()
  } catch {}
}

const handleBatchDelete = async () => {
  if (!canBatchDelete.value) return
  try {
    await message.delConfirm()
    const ids = selection.value.map((row) => row.id)
    await deleteMeteorologyRecordBatch(ids)
    message.success('批量删除成功')
    await getList()
    tableRef.value?.clearSelection?.()
  } catch {}
}

// Export
const handleExport = async () => {
  try {
    await message.exportConfirm()
    exporting.value = true
    const params = buildPageParams(queryParams)
    const blob: any = await exportMeteorologyRecord(params)
    if (blob && blob instanceof Blob) {
      download.excel(blob, '气象监测记录.xlsx')
    }
  } finally {
    exporting.value = false
  }
}

// Import
const importVisible = ref(false)
const importLoading = ref(false)
const importFileList = ref<any[]>([])
const updateSupport = ref(false)

const openImport = () => {
  importVisible.value = true
  importFileList.value = []
}

const handleImportTemplate = async () => {
  try {
    const blob: any = await getMeteorologyRecordImportTemplate()
    if (blob && blob instanceof Blob) {
      const prefix = queryParams.stationName && String(queryParams.stationName).trim().length > 0 ? queryParams.stationName + '-' : ''
      download.excel(blob, prefix + '气象监测记录导入模板.xls')
    }
  } catch (error) {
    console.error('模板下载失败:', error)
    message.error('模板下载失败')
  }
}

const handleImportSubmit = async () => {
  if (importFileList.value.length === 0) {
    message.warning('请选择要导入的文件')
    return
  }
  importLoading.value = true
  try {
    const formData = new FormData()
    formData.append('file', importFileList.value[0].raw)
    formData.append('updateSupport', String(updateSupport.value))
    const result = await importMeteorologyRecord(formData)
    let msg = `导入完成！创建 ${result.createCount} 条记录`
    if (result.updateCount > 0) msg += `，更新 ${result.updateCount} 条记录`
    message.success(msg)
    if (result.autoCreatedStations && result.autoCreatedStations.length > 0) {
      message.warning(`以下站点不存在，已自动在监测站点中新建：${result.autoCreatedStations.join('、')}`)
    }
    importVisible.value = false
    getList()
  } catch (error) {
    console.error('导入失败:', error)
    message.error('导入失败')
  } finally {
    importLoading.value = false
  }
}

const handleImportCancel = () => {
  importVisible.value = false
  importFileList.value = []
}

// Helpers
const buildPageParams = (p: any) => {
  const cp: any = { ...p }
  if (Array.isArray(p.recordDate) && p.recordDate.length === 2) {
    const start = dayjs(p.recordDate[0]).format('YYYY-MM-DD')
    const end = dayjs(p.recordDate[1]).format('YYYY-MM-DD')
    cp.recordDate = [`${start} 00:00:00`, `${end} 23:59:59`]
  } else {
    delete cp.recordDate
  }
  return cp
}

const fmt2 = (_row: any, _col: any, val: any) => {
  if (val === null || val === undefined || val === '') return ''
  const n = Number(val)
  return Number.isNaN(n) ? val : n.toFixed(2)
}

const fmt3 = (_row: any, _col: any, val: any) => {
  if (val === null || val === undefined || val === '') return ''
  const n = Number(val)
  return Number.isNaN(n) ? val : n.toFixed(3)
}

const fmtDate = (_row: any, _col: any, val: any) => {
  if (val == null || val === '') return ''
  const d = dayjs(val)
  return d.isValid() ? d.format('YYYY-MM-DD') : String(val)
}

onMounted(() => {
  const q: any = (route.query as any) || {}
  if (q.stationId) {
    ;(queryParams as any).stationPkId = Number(q.stationId)
  }
  const sName = q.stationName ?? metaQuery.stationName
  if (sName) queryParams.stationName = String(sName)
  getList()
})

// 记录 → 站点
const goStation = (row: any) => {
  const stationId = row?.stationPkId
  const stationName = row?.stationName
  const query: any = {}
  if (stationId) query.stationId = stationId
  if (stationName) query.stationName = stationName
  router.push({ path: '/env-monitor/station', query })
}
</script>

<style scoped lang="scss">
@import './station.scss';
</style>
