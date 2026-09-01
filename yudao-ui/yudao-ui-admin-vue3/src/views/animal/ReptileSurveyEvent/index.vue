<template>
  <div class="reptile-monitor-page">
    <!-- 顶部高端渐变 Banner -->
    <div class="page-header premium-header animate-fade-in">
      <div class="header-content">
        <h2 class="title"><Icon icon="ep:compass" class="title-icon mr-2" /> 爬行类多样性监测</h2>
        <p class="subtitle">动物监测系统 - 爬行类多样性监测数据管理，包括常规观测记录、标记重捕和红外相机记录等关键信息</p>
      </div>
      <div class="header-deco-circle"></div>
      <div class="header-deco-circle-small"></div>
    </div>
  <!-- 搜索工作栏 -->
  <SearchPanel :show-advanced-toggle="false">
    <el-form
      class="premium-search-form"
      :model="queryParams"
      ref="queryFormRef"
      :inline="false"
      label-width="120px"
    >
      <el-row :gutter="16">
        <el-col :span="6">
          <el-form-item label="调查活动编号" prop="surveyCode">
            <el-input v-model="queryParams.surveyCode" placeholder="请输入调查活动编号" clearable @keyup.enter="handleQuery" class="!w-full premium-input" />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="观测样地名称" prop="siteName">
            <el-input v-model="queryParams.siteName" placeholder="请输入观测样地名称" clearable @keyup.enter="handleQuery" class="!w-full premium-input" />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="日期" prop="surveyDate">
            <el-date-picker v-model="queryParams.surveyDate" value-format="YYYY-MM-DD HH:mm:ss" type="daterange" start-placeholder="开始日期" end-placeholder="结束日期" :default-time="[new Date('1 00:00:00'), new Date('1 23:59:59')]" class="!w-full premium-date-picker" />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="记录人" prop="recorder">
            <el-input v-model="queryParams.recorder" placeholder="请输入记录人" clearable @keyup.enter="handleQuery" class="!w-full premium-input" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row justify="end">
        <el-col :span="8" class="mt-2">
          <div class="flex justify-end gap-3">
            <el-button type="primary" class="premium-search-btn" @click="handleQuery">
              <Icon icon="ep:search" class="mr-5px" /> 搜索
            </el-button>
            <el-button class="premium-reset-btn" @click="resetQuery">
              <Icon icon="ep:refresh" class="mr-5px" /> 重置
            </el-button>
          </div>
        </el-col>
      </el-row>
    </el-form>
    </SearchPanel>

  <!-- 列表 -->
  <ContentWrap class="premium-table-wrap">
    <ListTableToolbar
      title="爬行类监测列表"
      :total="total"
      v-model="tableSize"
      @refresh="getList"
    >
      <template #actions>
          <div class="flex items-center gap-2 flex-wrap">
            <el-button class="premium-action-btn" type="primary" plain @click="openForm('create')" v-hasPermi="['reptile:survey-event:create']">
              <Icon icon="ep:plus" class="mr-5px" /> 新增
            </el-button>
            <el-button class="premium-action-btn" type="warning" plain @click="handleImport" v-hasPermi="['reptile:survey-event:import']">
              <Icon icon="ep:upload-filled" class="mr-5px" /> 导入
            </el-button>
            <el-button class="premium-action-btn" type="danger" plain @click="handleBatchDelete" :disabled="!multipleSelection.length" v-hasPermi="['reptile:survey-event:delete']">
              <Icon icon="ep:delete" class="mr-5px" /> 批量删除
            </el-button>
            <el-dropdown @command="handleExportCommand" v-hasPermi="['reptile:survey-event:export']">
              <el-button class="premium-action-btn" type="success" plain :loading="exportLoading">
                <Icon icon="ep:download" class="mr-5px" /> 导出
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="selected" :disabled="!multipleSelection.length">勾选导出</el-dropdown-item>
                  <el-dropdown-item command="query">按查询导出</el-dropdown-item>
                  <el-dropdown-item command="selected_detail" :disabled="!multipleSelection.length">勾选导出（含子表）</el-dropdown-item>
                  <el-dropdown-item command="query_detail">按查询导出（含子表）</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
      </template>
    </ListTableToolbar>
    <el-table
      v-loading="loading"
      :data="list"
      :stripe="true"
      :show-overflow-tooltip="true"
      :size="tableSize"
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="55" />
      <el-table-column label="序号" type="index" align="center" width="80" :index="indexMethod" fixed="left" />
      <!-- 子表的列表 -->
      <el-table-column type="expand">
        <template #default="scope">
          <div style="padding: 12px 16px; overflow-x: auto; max-width: calc(100vw - 260px);">
            <el-tabs :model-value="scope.row.surveyType?.toUpperCase().trim() === 'C' || scope.row.surveyType === '红外相机' ? 'cameraTrapC' : (scope.row.surveyType?.toUpperCase().trim() === 'B' || scope.row.surveyType === '标记重捕' ? 'obsRecaptureB' : 'obsGeneralA')">
              <el-tab-pane v-if="!scope.row.surveyType || scope.row.surveyType?.toUpperCase().trim() === 'A' || scope.row.surveyType?.includes('常规')" label="常规观测" name="obsGeneralA">
                <ObsGeneralAList :event-id="scope.row.id" />
              </el-tab-pane>
              <el-tab-pane v-if="!scope.row.surveyType || scope.row.surveyType?.toUpperCase().trim() === 'B' || scope.row.surveyType?.includes('标记')" label="标记重捕" name="obsRecaptureB">
                <ObsRecaptureBList :event-id="scope.row.id" />
              </el-tab-pane>
              <el-tab-pane v-if="!scope.row.surveyType || scope.row.surveyType?.toUpperCase().trim() === 'C' || scope.row.surveyType?.includes('红外')" label="红外相机" name="cameraTrapC">
                <CameraTrapCList :event-id="scope.row.id" />
              </el-tab-pane>
            </el-tabs>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="调查活动编号" align="center" prop="surveyCode" min-width="140" />
      <el-table-column label="调查类型" align="center" prop="surveyType" min-width="140">
        <template #default="{ row }">
          <el-tag v-if="row.surveyType?.toUpperCase().trim() === 'A' || row.surveyType?.includes('常规') || row.surveyType?.includes('样线')" type="primary">常规观测</el-tag>
          <el-tag v-else-if="row.surveyType?.toUpperCase().trim() === 'B' || row.surveyType?.includes('标记') || row.surveyType?.includes('重捕')" type="success">标记重捕</el-tag>
          <el-tag v-else-if="row.surveyType?.toUpperCase().trim() === 'C' || row.surveyType?.includes('红外') || row.surveyType?.includes('相机')" type="warning">红外相机</el-tag>
          <!-- 兜底逻辑：如果数据库中 Type 为空，根据 Code 前缀判断 -->
          <el-tag v-else-if="row.surveyCode?.toUpperCase().includes('CAM')" type="warning">红外相机</el-tag>
          <el-tag v-else-if="row.surveyCode?.toUpperCase().includes('MR')" type="success">标记重捕</el-tag>
          <el-tag v-else-if="row.surveyCode?.toUpperCase().includes('PT') || row.surveyCode?.toUpperCase().includes('REPT')" type="primary">常规观测</el-tag>
          <el-tag v-else-if="row.surveyType" type="info">{{ row.surveyType }}</el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="观测样地名称" align="center" prop="siteName" min-width="130" />
      <el-table-column label="样线/样方/陷阱编号" align="center" prop="sampleCode" min-width="160" />
      <el-table-column label="日期" align="center" prop="surveyDate" min-width="120" />
      <el-table-column label="起始时间" align="center" prop="startTime" min-width="100" />
      <el-table-column label="结束时间" align="center" prop="endTime" min-width="100" />
      <el-table-column label="观测者" align="center" prop="observers" min-width="100" />
      <el-table-column label="记录者" align="center" prop="recorder" min-width="100" />
      <el-table-column label="起点/中心点 纬度" align="center" prop="gpsStartLat" min-width="130" />
      <el-table-column label="起点/中心点 经度" align="center" prop="gpsStartLon" min-width="130" />
      <el-table-column label="终点 纬度(样线法)" align="center" prop="gpsEndLat" min-width="130" />
      <el-table-column label="终点 经度(样线法)" align="center" prop="gpsEndLon" min-width="130" />
      <el-table-column label="海拔(m)" align="center" prop="altitudeM" min-width="90" />
      <el-table-column label="天气状况" align="center" prop="weather" min-width="100" />
      <el-table-column label="气温(℃)" align="center" prop="airTempC" min-width="90" />
      <el-table-column label="风力" align="center" prop="windLevel" min-width="80" />
      <el-table-column label="人为干扰类型和程度" align="center" prop="disturbance" min-width="160" />
      <el-table-column label="水温(℃)" align="center" prop="waterTempC" min-width="90" />
      <el-table-column label="pH值" align="center" prop="waterPh" min-width="80" />
      <el-table-column label="水深(m)" align="center" prop="waterDepthM" min-width="90" />
      <el-table-column label="岸边植被类型" align="center" prop="shoreVeg" min-width="120" />
      <el-table-column
        label="创建时间"
        align="center"
        prop="createTime"
        :formatter="dateFormatter"
        width="180px"
      />
      <el-table-column label="操作" align="center" min-width="140px" fixed="right">
        <template #default="scope">
          <el-button
            link
            type="primary"
            @click="openForm('update', scope.row.id)"
            v-hasPermi="['reptile:survey-event:update']"
          >
            编辑
          </el-button>
          <el-button
            link
            type="danger"
            @click="handleDelete(scope.row.id)"
            v-hasPermi="['reptile:survey-event:delete']"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <!-- 分页 -->
    <Pagination
      :total="total"
      v-model:page="queryParams.pageNo"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />
  </ContentWrap>

  <!-- 高端导入弹窗 -->
  <el-dialog v-model="upload.open" :title="upload.title" width="540px" append-to-body class="premium-dialog">
    <div class="premium-dialog-content">
      <el-form label-width="88px" label-position="left" class="mb-4">
        <el-form-item label="导入模板" class="premium-form-item">
          <el-radio-group v-model="upload.templateType" class="premium-segmented-tabs">
            <el-radio-button label="A">表A 常规观测</el-radio-button>
            <el-radio-button label="B">表B 标记重捕</el-radio-button>
            <el-radio-button label="C">表C 红外相机</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="更新导入" class="premium-form-item mb-0">
          <el-checkbox v-model="upload.updateSupport" :true-value="1" :false-value="0" class="premium-checkbox">
            是否更新已存在的主表记录
          </el-checkbox>
        </el-form-item>
      </el-form>
      <div class="premium-upload-container">
        <el-upload
          ref="uploadRef" :limit="1" accept=".xlsx, .xls"
          :headers="upload.headers" :action="upload.url" :data="uploadData"
          :disabled="upload.isUploading"
          :on-progress="handleFileUploadProgress" :on-success="handleFileSuccess"
          :auto-upload="false" drag class="premium-uploader"
        >
          <div class="upload-accent-bg"></div>
          <Icon icon="ep:upload-filled" class="premium-upload-icon" />
          <div class="el-upload__text">将文件拖到此处，或 <em class="gradient-text">点击上传</em></div>
        </el-upload>
        <div class="premium-upload-tip">
          <span class="tip-desc">仅允许导入 xls、xlsx 格式文件</span>
          <div class="template-download-card" @click="importTemplate">
            <Icon icon="ep:download" class="download-icon" />
            下载导入模板
          </div>
        </div>
      </div>
    </div>
    <template #footer>
      <div class="premium-dialog-footer">
        <el-button class="premium-cancel-btn" @click="upload.open = false">取 消</el-button>
        <el-button type="primary" class="premium-confirm-btn" @click="submitFileForm">确认导入</el-button>
      </div>
    </template>
  </el-dialog>

  <!-- 表单弹窗：添加/修改 -->
  <SurveyEventForm ref="formRef" @success="getList" />
  </div>
</template>

<script setup lang="ts">
import { dateFormatter } from '@/utils/formatTime'
import download from '@/utils/download'
import { SurveyEventApi, SurveyEventVO } from '@/api/animal/Reptilemonitor'
import { DICT_TYPE } from '@/utils/dict'
import SurveyEventForm from './SurveyEventForm.vue'
import CameraTrapCList from './components/CameraTrapCList.vue'
import ObsGeneralAList from './components/ObsGeneralAList.vue'
import ObsRecaptureBList from './components/ObsRecaptureBList.vue'
import { getAccessToken, getTenantId } from '@/utils/auth'
import request from '@/config/axios'
import { config as axiosConfig } from '@/config/axios/config'
import ContentWrap from '@/components/ContentWrap/src/ContentWrap.vue'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'

/** 爬行动物监测-调查活动主表（A/B/C公共信息） 列表 */
defineOptions({ name: 'ReptileSurveyEvent' })

const message = useMessage() // 消息弹窗
const { t } = useI18n() // 国际化

type TableSize = 'large' | 'default' | 'small'
const tableSize = ref<TableSize>('default')

const loading = ref(true) // 列表的加载中
const list = ref<SurveyEventVO[]>([]) // 列表的数据
const total = ref(0) // 列表的总页数
const multipleSelection = ref<SurveyEventVO[]>([]) // 表格多选数据
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  surveyCode: undefined,
  siteName: undefined,
  surveyDate: [],
  recorder: undefined
})
const queryFormRef = ref() // 搜索的表单
const exportLoading = ref(false) // 导出的加载中

const indexMethod = (index: number) => {
  return (queryParams.pageNo - 1) * queryParams.pageSize + index + 1
}

/** 表格多选变更 */
const handleSelectionChange = (selection: SurveyEventVO[]) => {
  multipleSelection.value = selection
}

const upload = reactive({
  open: false,
  title: '',
  isUploading: false,
  updateSupport: 0,
  templateType: 'A',
  headers: { Authorization: 'Bearer ' + getAccessToken(), 'tenant-id': getTenantId() },
  url: axiosConfig.base_url + '/reptile/survey-event/import'
})

const uploadRef = ref()

const uploadData = computed(() => ({
  templateType: upload.templateType,
  updateSupport: !!upload.updateSupport
}))

const handleImport = () => {
  upload.title = '爬行动物监测导入'
  upload.open = true
}

const importTemplate = async () => {
  const params: any = {}
  if (upload.templateType) {
    params.templateType = upload.templateType
  }
  const res = await request.download({ url: '/reptile/survey-event/get-import-template', params })
  let fileName = '爬行动物监测导入模板-表A-常规观测记录.xls'
  if (upload.templateType === 'B') {
    fileName = '爬行动物监测导入模板-表B-标记重捕.xls'
  } else if (upload.templateType === 'C') {
    fileName = '爬行动物监测导入模板-表C-红外相机记录.xls'
  }
  download.excel(res, fileName)
}

const handleFileUploadProgress = (event, file, fileList) => {
  upload.isUploading = true
}

const handleFileSuccess = (response, file, fileList) => {
  upload.isUploading = false
  
  let res: any = response
  if (typeof res === 'string') {
    try {
      res = JSON.parse(res)
    } catch (e) {
      console.error('解析响应失败', response)
    }
  }

  if (!res || typeof res !== 'object' || res.code !== 0) {
    message.error(res?.msg || '导入失败')
    return
  }

  const data = res.data || {}
  const createEventKeys = Array.isArray(data.createEventKeys) ? data.createEventKeys : []
  const updateEventKeys = Array.isArray(data.updateEventKeys) ? data.updateEventKeys : []
  const failureEventKeys =
    data.failureEventKeys && typeof data.failureEventKeys === 'object' ? data.failureEventKeys : {}

  const createCount = createEventKeys.length
  const updateCount = updateEventKeys.length
  const failureCount = Object.keys(failureEventKeys).length
  const firstFailureMessage =
    failureCount > 0 ? String(Object.values(failureEventKeys)[0] || '导入失败，请检查失败记录') : ''

  upload.open = false
  uploadRef.value?.clearFiles()
  getList()

  if (createCount === 0 && updateCount === 0 && failureCount > 0) {
    message.error(firstFailureMessage)
  } else if (failureCount > 0) {
    message.warning(
      `导入完成：新建 ${createCount} 条，更新 ${updateCount} 条，失败 ${failureCount} 条；首条失败原因：${firstFailureMessage}`
    )
  } else {
    message.success(`导入成功：新建 ${createCount} 条，更新 ${updateCount} 条`)
  }
}

const submitFileForm = () => {
  uploadRef.value?.submit()
}

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    const data = await SurveyEventApi.getSurveyEventPage(queryParams)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

/** 搜索按钮操作 */
const handleQuery = () => {
  queryParams.pageNo = 1
  getList()
}

/** 重置按钮操作 */
const resetQuery = () => {
  queryFormRef.value.resetFields()
  handleQuery()
}

/** 添加/修改操作 */
const formRef = ref()
const openForm = (type: string, id?: number) => {
  formRef.value.open(type, id)
}

/** 删除按钮操作 */
const handleDelete = async (id: number) => {
  try {
    // 删除的二次确认
    await message.delConfirm()
    // 发起删除
    await SurveyEventApi.deleteSurveyEvent(id)
    message.success(t('common.delSuccess'))
    // 刷新列表
    await getList()
  } catch {}
}

/** 批量删除操作 */
const handleBatchDelete = async () => {
  if (!multipleSelection.value.length) {
    message.warning('请先勾选要删除的记录')
    return
  }
  try {
    await message.delConfirm()
    const ids = multipleSelection.value
      .map((item) => item.id)
      .filter((id): id is number => typeof id === 'number')
    for (const id of ids) {
      await SurveyEventApi.deleteSurveyEvent(id)
    }
    message.success('批量删除成功')
    await getList()
  } catch {}
}

const doExport = async (params: any) => {
  try {
    // 导出的二次确认
    await message.exportConfirm()
    // 发起导出
    exportLoading.value = true
    const data = await SurveyEventApi.exportSurveyEvent(params)
    download.excel(data, '爬行动物监测-调查活动主表（A/B/C公共信息）.xls')
  } catch {
  } finally {
    exportLoading.value = false
  }
}

const doExportDetail = async (params: any) => {
  try {
    await message.exportConfirm()
    exportLoading.value = true
    const data = await SurveyEventApi.exportDetailSurveyEvent(params)
    download.excel(data, '爬行动物监测-调查活动主表及子表.xls')
  } catch {
  } finally {
    exportLoading.value = false
  }
}

const handleExportCommand = async (command: string) => {
  if (command === 'selected') {
    const ids = multipleSelection.value
      .map((item) => item.id)
      .filter((id): id is number => typeof id === 'number')
    if (!ids.length) {
      message.warning('请先勾选要导出的记录')
      return
    }
    await doExport({ ...queryParams, ids: ids.join(',') })
    return
  }
  if (command === 'selected_detail') {
    const ids = multipleSelection.value
      .map((item) => item.id)
      .filter((id): id is number => typeof id === 'number')
    if (!ids.length) {
      message.warning('请先勾选要导出的记录')
      return
    }
    await doExportDetail({ ...queryParams, ids: ids.join(',') })
    return
  }
  if (command === 'query_detail') {
    await doExportDetail(queryParams)
    return
  }
  await doExport(queryParams)
}

/** 初始化 **/
onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.reptile-monitor-page {
  padding: 24px;
  background-color: #f8fafc;
  min-height: 100vh;
}

.premium-header {
  position: relative; margin-bottom: 24px; padding: 32px 40px;
  background: linear-gradient(135deg, #3b82f6 0%, #8b5cf6 50%, #ec4899 100%);
  border-radius: 16px; color: #ffffff;
  box-shadow: 0 10px 30px -10px rgba(139, 92, 246, 0.4);
  overflow: hidden;
  .header-content { position: relative; z-index: 2; }
  .title {
    margin: 0 0 8px 0; font-size: 28px; font-weight: 700;
    letter-spacing: -0.5px; display: flex; align-items: center;
    .title-icon { font-size: 32px; animation: rotate-compass 10s linear infinite; }
  }
  .subtitle { margin: 0; font-size: 15px; opacity: 0.9; font-weight: 400; max-width: 800px; line-height: 1.6; }
  .header-deco-circle {
    position: absolute; top: -50px; right: -50px; width: 240px; height: 240px;
    background: radial-gradient(circle, rgba(255,255,255,0.15) 0%, rgba(255,255,255,0) 70%);
    border-radius: 50%; z-index: 1; pointer-events: none;
  }
  .header-deco-circle-small {
    position: absolute; bottom: -30px; left: 20%; width: 140px; height: 140px;
    background: radial-gradient(circle, rgba(255,255,255,0.1) 0%, rgba(255,255,255,0) 70%);
    border-radius: 50%; z-index: 1; pointer-events: none;
  }
}
@keyframes rotate-compass {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

:deep(.premium-dialog) {
  border-radius: 16px !important;
  box-shadow: 0 20px 25px -5px rgba(0,0,0,0.1), 0 10px 10px -5px rgba(0,0,0,0.04) !important;
  overflow: hidden;
  .el-dialog__header { margin-right: 0; padding: 20px 24px; border-bottom: 1px solid #f1f5f9;
    .el-dialog__title { font-weight: 700; color: #0f172a; font-size: 18px; } }
  .el-dialog__body { padding: 24px !important; }
  .el-dialog__footer { padding: 16px 24px 20px; border-top: 1px solid #f1f5f9; background-color: #f8fafc; }
}

.premium-dialog-content {
  .premium-form-item { margin-bottom: 20px;
    :deep(.el-form-item__label) { font-weight: 600; color: #334155; } }
}

.premium-segmented-tabs {
  display: flex; background-color: #f1f5f9; padding: 4px; border-radius: 10px; width: 100%;
  :deep(.el-radio-button) { flex: 1; text-align: center; }
  :deep(.el-radio-button__inner) {
    border: none !important; background-color: transparent !important;
    color: #64748b; border-radius: 8px !important; font-weight: 600; font-size: 13px;
    width: 100%; padding: 8px 12px; box-shadow: none !important;
    transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
    &:hover { color: #0f172a; }
  }
  :deep(.el-radio-button__original-radio:checked + .el-radio-button__inner) {
    background: #ffffff !important; color: #4f46e5 !important;
    box-shadow: 0 4px 12px rgba(0,0,0,0.06) !important;
  }
}

.premium-checkbox {
  font-weight: 500; color: #475569;
  :deep(.el-checkbox__inner) { border-radius: 4px; }
}

.premium-upload-container {
  margin-top: 24px;
  .premium-uploader {
    :deep(.el-upload-dragger) {
      position: relative; border: 2px dashed #cbd5e1; border-radius: 12px;
      padding: 32px 20px; background-color: #f8fafc;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1); overflow: hidden;
      &:hover { border-color: #4f46e5; background-color: rgba(79,70,229,0.02);
        .premium-upload-icon { color: #4f46e5; transform: translateY(-4px); }
      }
      .upload-accent-bg {
        position: absolute; top: 0; left: 0; width: 100%; height: 4px;
        background: linear-gradient(90deg, #3b82f6 0%, #8b5cf6 50%, #ec4899 100%);
        opacity: 0; transition: opacity 0.3s ease;
      }
      &:hover .upload-accent-bg { opacity: 1; }
    }
  }
  .premium-upload-icon { font-size: 48px; color: #64748b; margin-bottom: 12px; transition: all 0.3s ease; }
  .gradient-text { color: #4f46e5; font-weight: 600; font-style: normal; }
}

.premium-upload-tip {
  margin-top: 16px; display: flex; flex-direction: column; align-items: center; gap: 12px;
  .tip-desc { color: #64748b; font-size: 12px; }
}

.template-download-card {
  display: inline-flex; align-items: center; gap: 8px;
  background-color: #ffffff; border: 1px solid #e2e8f0; border-radius: 8px;
  padding: 8px 16px; color: #4f46e5; font-size: 13px; font-weight: 600;
  cursor: pointer; transition: all 0.2s ease; box-shadow: 0 2px 4px rgba(0,0,0,0.02);
  &:hover { background-color: #f1f5f9; border-color: #cbd5e1; transform: translateY(-1px);
    box-shadow: 0 4px 6px rgba(0,0,0,0.05); }
  .download-icon { font-size: 14px; }
}

.premium-dialog-footer {
  display: flex; justify-content: flex-end; gap: 12px;
  .premium-confirm-btn {
    border-radius: 8px; padding: 8px 24px; font-weight: 600;
    background: linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%);
    border: none; box-shadow: 0 4px 10px rgba(124,58,237,0.25);
    transition: all 0.2s ease;
    &:hover { transform: translateY(-1px); box-shadow: 0 6px 14px rgba(124,58,237,0.35); }
  }
  .premium-cancel-btn {
    border-radius: 8px; padding: 8px 24px; font-weight: 600;
    border: 1px solid #e2e8f0; background-color: #ffffff; color: #475569;
    transition: all 0.2s ease;
    &:hover { background-color: #f1f5f9; border-color: #cbd5e1; }
  }
}

// 搜索栏高档化
.premium-search-form {
  :deep(.el-form-item) { margin-bottom: 20px; }
  :deep(.el-form-item__label) { font-weight: 500; color: #475569; }
  :deep(.el-input__wrapper), :deep(.el-date-editor) {
    box-shadow: 0 1px 2px 0 rgba(0, 0, 0, 0.05); border-radius: 8px;
    transition: all 0.2s ease; border: 1px solid #e2e8f0; background-color: #ffffff;
    &:hover { border-color: #cbd5e1; }
    &.is-active, &:focus-within { border-color: #6366f1; box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.15) !important; }
  }
  .premium-search-btn {
    border-radius: 8px; padding: 8px 20px; font-weight: 500;
    background: linear-gradient(135deg, #4f46e5 0%, #6366f1 100%);
    border: none; box-shadow: 0 4px 10px rgba(79, 70, 229, 0.25); transition: all 0.2s ease;
    &:hover { transform: translateY(-1px); box-shadow: 0 6px 14px rgba(79, 70, 229, 0.35); }
  }
  .premium-reset-btn {
    border-radius: 8px; padding: 8px 20px; font-weight: 500;
    border: 1px solid #e2e8f0; background-color: #ffffff; color: #475569; transition: all 0.2s ease;
    &:hover { background-color: #f8fafc; border-color: #cbd5e1; color: #1e293b; }
  }
}
.premium-table-wrap {
  border-radius: 16px; box-shadow: 0 4px 20px rgba(0, 0, 0, 0.03);
  border: 1px solid #e2e8f0; overflow: hidden; background-color: #ffffff; padding: 24px;
}
.premium-action-btn {
  border-radius: 8px !important; font-weight: 500 !important; transition: all 0.2s ease !important;
  &:hover:not(:disabled) { transform: translateY(-1px); box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08); }
}
:deep(.el-table) {
  border-radius: 12px; overflow: hidden; border: none;
  .el-table__header-wrapper th { background-color: #f8fafc; color: #475569; font-weight: 600; border-bottom: 1px solid #f1f5f9; height: 48px; }
  .el-table__row { transition: all 0.2s ease; &:hover { background-color: #f8fafc !important; } }
}
.action-btn-edit { color: #4f46e5 !important; font-weight: 600 !important; font-size: 13px !important; &:hover { color: #6366f1 !important; } }
.action-btn-delete { color: #ef4444 !important; font-weight: 600 !important; font-size: 13px !important; &:hover { color: #f87171 !important; } }
</style>