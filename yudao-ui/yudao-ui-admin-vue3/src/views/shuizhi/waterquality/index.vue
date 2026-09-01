<template>
  <div class="waterquality-page">
    <div class="page-header">
      <h2>水质监测记录</h2>
      <p>环境监测管理 - 水质监测数据管理，包括站点记录与关键水质指标</p>
    </div>
    <ContentWrap>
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
            :disabled-date="disableFutureDate"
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
      title="水质监测记录"
      :total="total"
      @refresh="getList"
      v-model:size="tableSize"
    >
      <template #actions>
        <div class="action-toolbar">
          <el-button
            class="btn-batch-delete"
            type="danger"
            plain
            :disabled="!canBatchDelete"
            @click="handleBatchDelete"
            v-hasPermi="['shuizhi:water-quality:delete']"
          >
            <Icon icon="ep:delete" class="mr-5px" />
            批量删除
          </el-button>
          <el-button
            class="btn-add"
            type="primary"
            @click="openCreate"
            v-hasPermi="['shuizhi:water-quality:create']"
          >
            <Icon icon="ep:plus" class="mr-5px" />
            新增
          </el-button>
          <el-button
            class="btn-import"
            type="warning"
            plain
            @click="openImport"
            v-hasPermi="['shuizhi:water-quality:import']"
          >
            <Icon icon="ep:upload" class="mr-5px" />
            批量导入
          </el-button>
          <el-button
            class="btn-export"
            type="success"
            plain
            @click="handleExport"
            :loading="exporting"
            v-hasPermi="['shuizhi:water-quality:export']"
          >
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
      @sort-change="handleSortChange"
      :default-sort="{ prop: 'recordDate', order: 'descending' }"
      border
    >
      <el-table-column type="selection" width="46" align="center" v-if="tableColumns.selection" />
      <el-table-column type="index" :index="indexMethod" label="#" width="50" align="center" v-if="tableColumns.index" />
      <el-table-column label="站点名称" align="center" prop="stationName" width="160" sortable="custom" v-if="tableColumns.stationName">
        <template #default="scope">
          <el-link type="primary" @click="goStation(scope.row)">{{ scope.row.stationName }}</el-link>
        </template>
      </el-table-column>
      <el-table-column label="日期" align="center" prop="recordDate" :formatter="fmtDate" width="120" sortable="custom" v-if="tableColumns.recordDate" />
      <el-table-column label="电池电压(V)" align="right" prop="batteryVoltageV" :formatter="fmt2" width="110" v-if="tableColumns.batteryVoltageV" />
      <el-table-column label="总溶解固体(g/L)" align="right" prop="totalDissolvedSolidsGL" :formatter="fmt3" width="140" v-if="tableColumns.totalDissolvedSolidsGL" />
      <el-table-column label="COD(mg/L)" align="right" prop="codMgL" :formatter="fmt2" width="110" v-if="tableColumns.codMgL" />
      <el-table-column label="水温(℃)" align="right" prop="waterTemperatureC" :formatter="fmt2" width="100" v-if="tableColumns.waterTemperatureC" />
      <el-table-column label="溶解氧(mg/L)" align="right" prop="dissolvedOxygenMgL" :formatter="fmt2" width="120" v-if="tableColumns.dissolvedOxygenMgL" />
      <el-table-column label="浊度(NTU)" align="right" prop="turbidityNtu" :formatter="fmt2" width="110" v-if="tableColumns.turbidityNtu" />
      <el-table-column label="电导率(mS/cm)" align="right" prop="conductivityMsCm" :formatter="fmt3" width="130" v-if="tableColumns.conductivityMsCm" />
      <el-table-column label="叶绿素(μg/L)" align="right" prop="chlorophyllUgL" :formatter="fmt3" width="120" v-if="tableColumns.chlorophyllUgL" />
      <el-table-column label="蓝绿藻(μg/L)" align="right" prop="cyanobacteriaUgL" :formatter="fmt3" width="120" v-if="tableColumns.cyanobacteriaUgL" />
      <el-table-column label="PH" align="right" prop="ph" :formatter="fmt2" width="80" v-if="tableColumns.ph" />
      <el-table-column label="铵离子(mg/L)" align="right" prop="ammoniumIonMgL" :formatter="fmt3" width="120" v-if="tableColumns.ammoniumIonMgL" />
      <el-table-column label="氨氮(mg/L)" align="right" prop="ammoniaNitrogenMgL" :formatter="fmt3" width="110" v-if="tableColumns.ammoniaNitrogenMgL" />
      <el-table-column label="盐度(ppt)" align="right" prop="salinityPpt" :formatter="fmt3" width="100" v-if="tableColumns.salinityPpt" />
      <el-table-column label="悬浮物(mg/L)" align="right" prop="suspendedSolidsMgL" :formatter="fmt2" width="120" v-if="tableColumns.suspendedSolidsMgL" />
      <el-table-column label="透明度(cm)" align="right" prop="transparencyCm" :formatter="fmt1" width="110" v-if="tableColumns.transparencyCm" />
      <el-table-column label="操作" align="center" width="120" fixed="right" v-if="tableColumns.actions">
        <template #default="scope">
          <el-button
            link
            type="primary"
            @click="openEdit(scope.row)"
            v-hasPermi="['shuizhi:water-quality:update']"
          >
            编辑
          </el-button>
          <el-button
            link
            type="danger"
            @click="handleDelete(scope.row.id)"
            v-hasPermi="['shuizhi:water-quality:delete']"
          >
            删除
          </el-button>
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
    <el-dialog
      v-model="formVisible"
      :title="formType === 'create' ? '新增水质监测记录' : '编辑水质监测记录'"
      width="900px"
      destroy-on-close
    >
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
                <el-option
                  v-for="opt in stationOptions"
                  :key="opt.id"
                  :label="opt.name"
                  :value="opt.id"
                />
              </el-select>
              <el-input
                v-else
                :model-value="form.stationName"
                disabled
                style="width: 100%"
              >
                <template #suffix>
                  <el-tag type="warning" size="small" style="cursor:pointer" @click="stationLocked = false">已锁定</el-tag>
                </template>
              </el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="监测日期" prop="recordDate">
              <el-date-picker
                v-model="form.recordDate"
                type="date"
                format="YYYY-MM-DD"
                value-format="YYYY-MM-DD"
                placeholder="请选择日期"
                :disabled-date="disableFutureDate"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 水质参数分组 -->
        <div class="form-section-title">水质参数</div>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="电池电压(V)">
              <el-input-number v-model="form.batteryVoltageV" :precision="2" :step="0.1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="总溶解固体(g/L)">
              <el-input-number v-model="form.totalDissolvedSolidsGL" :precision="3" :step="0.01" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="COD(mg/L)">
              <el-input-number v-model="form.codMgL" :precision="2" :step="0.1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="水温(℃)">
              <el-input-number v-model="form.waterTemperatureC" :precision="2" :step="0.1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="溶解氧(mg/L)">
              <el-input-number v-model="form.dissolvedOxygenMgL" :precision="2" :step="0.1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="浊度(NTU)">
              <el-input-number v-model="form.turbidityNtu" :precision="2" :step="0.1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="电导率(mS/cm)">
              <el-input-number v-model="form.conductivityMsCm" :precision="3" :step="0.01" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="叶绿素(μg/L)">
              <el-input-number v-model="form.chlorophyllUgL" :precision="3" :step="0.01" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="蓝绿藻(μg/L)">
              <el-input-number v-model="form.cyanobacteriaUgL" :precision="3" :step="0.01" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="PH值">
              <el-input-number v-model="form.ph" :precision="2" :step="0.1" :min="0" :max="14" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="铵离子(mg/L)">
              <el-input-number v-model="form.ammoniumIonMgL" :precision="3" :step="0.01" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="氨氮(mg/L)">
              <el-input-number v-model="form.ammoniaNitrogenMgL" :precision="3" :step="0.01" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="盐度(ppt)">
              <el-input-number v-model="form.salinityPpt" :precision="3" :step="0.01" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="悬浮物(mg/L)">
              <el-input-number v-model="form.suspendedSolidsMgL" :precision="2" :step="0.1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="透明度(cm)">
              <el-input-number v-model="form.transparencyCm" :precision="1" :step="1" controls-position="right" style="width: 100%" />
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
    <el-dialog v-model="importVisible" title="批量导入水质监测记录" width="500px" destroy-on-close>
      <div class="mb-4">
        <el-button type="primary" @click="handleImportTemplate">
          <Icon icon="ep:download" class="mr-5px" />
          下载导入模板
        </el-button>
      </div>
      <div class="mb-4">
        <el-switch v-model="updateSupport" active-text="允许更新已存在记录" />
      </div>
      <el-upload
        v-model:file-list="importFileList"
        :auto-upload="false"
        :limit="1"
        accept=".xlsx,.xls"
        drag
        class="upload-demo"
      >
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
  getWaterQualityRecordPage,
  createWaterQualityRecord,
  updateWaterQualityRecord,
  deleteWaterQualityRecord,
  deleteWaterQualityRecordBatch,
  exportWaterQualityRecord,
  getWaterQualityRecordImportTemplate,
  importWaterQualityRecord,
  type WaterQualityRecordPageReqVO,
  type WaterQualityRecordVO
} from '@/api/env/waterquality'
import { getEnvironmentalMonitoringStationPage } from '@/api/env/station'

defineOptions({ name: 'ShuizhiWaterQuality' })

const message = useMessage()
const { t } = useI18n()

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const list = ref<any[]>([])
const total = ref(0)
const exporting = ref(false)

const queryParams = reactive<WaterQualityRecordPageReqVO & { pageNo: number; pageSize: number }>({
  pageNo: 1,
  pageSize: 10,
  recordDate: undefined,
  stationPkId: undefined as any,
  stationName: undefined,
  sortField: 'recordDate',
  sortOrder: 'desc'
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
  totalDissolvedSolidsGL: true,
  codMgL: true,
  waterTemperatureC: true,
  dissolvedOxygenMgL: true,
  turbidityNtu: true,
  conductivityMsCm: true,
  chlorophyllUgL: true,
  cyanobacteriaUgL: true,
  ph: true,
  ammoniumIonMgL: true,
  ammoniaNitrogenMgL: true,
  salinityPpt: true,
  suspendedSolidsMgL: true,
  transparencyCm: true,
  actions: true
})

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

// Get list
const getList = async () => {
  loading.value = true
  try {
    const params = buildPageParams(queryParams)
    const res = await getWaterQualityRecordPage(params)
    list.value = (res as any)?.list || []
    total.value = (res as any)?.total || 0
  } catch (error) {
    console.error('Failed to fetch water quality data:', error)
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
  queryParams.sortField = 'recordDate'
  queryParams.sortOrder = 'desc'
  tableRef.value?.sort?.('recordDate', 'descending')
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
    const res: any = await getEnvironmentalMonitoringStationPage({ pageNo: 1, pageSize: 100, status: 1, stationType: '水质监测' })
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

const defaultForm = (): Partial<WaterQualityRecordVO> & { stationPkId?: number } => ({
  stationPkId: undefined,
  stationName: undefined,
  recordDate: undefined,
  batteryVoltageV: undefined,
  totalDissolvedSolidsGL: undefined,
  codMgL: undefined,
  waterTemperatureC: undefined,
  dissolvedOxygenMgL: undefined,
  turbidityNtu: undefined,
  conductivityMsCm: undefined,
  chlorophyllUgL: undefined,
  cyanobacteriaUgL: undefined,
  ph: undefined,
  ammoniumIonMgL: undefined,
  ammoniaNitrogenMgL: undefined,
  salinityPpt: undefined,
  suspendedSolidsMgL: undefined,
  transparencyCm: undefined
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
  Object.assign(form, {
    ...defaultForm(),
    ...row,
    recordDate: row.recordDate ? dayjs(row.recordDate).format('YYYY-MM-DD') : undefined
  })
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
      await createWaterQualityRecord(payload as WaterQualityRecordVO)
      message.success('新增成功')
    } else {
      await updateWaterQualityRecord(payload as WaterQualityRecordVO)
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
    await deleteWaterQualityRecord(id)
    message.success(t('common.delSuccess'))
    await getList()
  } catch {}
}

const handleBatchDelete = async () => {
  if (!canBatchDelete.value) return
  try {
    await message.delConfirm()
    const ids = selection.value.map((row) => row.id)
    await deleteWaterQualityRecordBatch(ids)
    message.success(t('common.delSuccess'))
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
    const blob: any = await exportWaterQualityRecord(params as unknown as WaterQualityRecordPageReqVO)
    if (blob && blob instanceof Blob) {
      download.excel(blob, '水质监测记录.xlsx')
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
    const blob: any = await getWaterQualityRecordImportTemplate()
    if (blob && blob instanceof Blob) {
      download.excel(blob, '水质监测记录导入模板.xlsx')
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
    const result = await importWaterQualityRecord(formData)
    let msg = `导入完成！创建 ${result.createCount} 条记录`
    if (result.updateCount > 0) msg += `，更新 ${result.updateCount} 条记录`
    message.success(msg)
    if (result.autoCreatedStations && result.autoCreatedStations.length > 0) {
      message.warning(`以下站点不存在，已自动在监测站点中新建：${result.autoCreatedStations.join('、')}`)
    }
    if (result.failureRows && Object.keys(result.failureRows).length > 0) {
      const entries = Object.entries(result.failureRows)
      const preview = entries.slice(0, 10).map(([row, reason]) => `第${row}行：${reason}`)
      const more = entries.length > 10 ? ` 等共 ${entries.length} 条` : ''
      message.error(`有部分行导入失败：${preview.join('；')}${more}`)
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
const disableFutureDate = (time: Date) => time.getTime() > Date.now()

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

const fmt1 = (_row: any, _col: any, val: any) => {
  if (val === null || val === undefined || val === '') return ''
  const n = Number(val)
  return Number.isNaN(n) ? val : n.toFixed(1)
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
  return d.isValid() ? d.format('YYYY-MM-DD') : String(val).slice(0, 10)
}

const indexMethod = (index: number) => {
  return (queryParams.pageNo - 1) * queryParams.pageSize + index + 1
}

// 记录 → 站点
const goStation = (row: any) => {
  const stationId = row?.stationPkId
  const stationName = row?.stationName
  const query: any = {}
  if (stationId) query.stationId = stationId
  if (stationName) query.stationName = stationName
  router.push({ path: '/env-monitor/station', query })
}

const handleSortChange = (sort: { column?: any; prop?: string; order?: 'ascending' | 'descending' | null }) => {
  if (!sort || !sort.prop || !sort.order) {
    queryParams.sortField = 'recordDate'
    queryParams.sortOrder = 'desc'
    tableRef.value?.sort?.('recordDate', 'descending')
  } else {
    queryParams.sortField = String(sort.prop)
    queryParams.sortOrder = sort.order === 'ascending' ? 'asc' : 'desc'
  }
  queryParams.pageNo = 1
  getList()
}

onMounted(() => {
  const q: any = route.query || {}
  if (q.stationId) {
    ;(queryParams as any).stationPkId = Number(q.stationId)
  } else if (q.stationName) {
    queryParams.stationName = String(q.stationName)
  }
  getList()
})
</script>

<style scoped lang="scss">
@import './index.scss';
</style>
