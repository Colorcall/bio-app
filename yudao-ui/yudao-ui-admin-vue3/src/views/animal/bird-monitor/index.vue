<template>
  <div class="bird-monitor-page">
    <div class="page-header premium-header animate-fade-in">
      <div class="header-content">
        <h2 class="title"><Icon icon="ep:compass" class="title-icon mr-2" /> 鸟类多样性监测</h2>
        <p class="subtitle">动物监测系统 - 鸟类多样性监测数据管理，包括观测事件、样点/样线和红外相机记录等关键信息</p>
      </div>
      <div class="header-deco-circle"></div>
      <div class="header-deco-circle-small"></div>
    </div>
    <!-- 搜索工作栏 -->
    <SearchPanel :show-advanced-toggle="false">
      <el-form
        :model="queryParams"
        ref="queryFormRef"
        :inline="false"
        label-width="96px"
        class="search-form premium-search-form"
      >
        <el-row :gutter="16">
          <el-col :span="6">
            <el-form-item label="调查活动编号" prop="reportId">
              <el-input
                v-model="queryParams.reportId"
                placeholder="请输入调查活动编号"
                clearable
                @keyup.enter="handleQuery"
                class="!w-full premium-input"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="日期" prop="eventDate">
              <el-date-picker
                v-model="queryParams.eventDate"
                value-format="YYYY-MM-DD HH:mm:ss"
                type="daterange"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                :default-time="[new Date('1 00:00:00'), new Date('1 23:59:59')]"
                class="!w-full premium-date-picker"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="观测/记录者" prop="observer">
              <el-input
                v-model="queryParams.observer"
                placeholder="请输入观测/记录者"
                clearable
                @keyup.enter="handleQuery"
                class="!w-full premium-input"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="地点名称" prop="locationName">
              <el-input
                v-model="queryParams.locationName"
                placeholder="请输入地点名称"
                clearable
                @keyup.enter="handleQuery"
                class="!w-full premium-input"
              />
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
        title="鸟类监测列表"
        :total="total"
        v-model="tableSize"
        @refresh="getList"
      >
        <template #actions>
          <div class="flex items-center gap-2 flex-wrap">
            <el-button
              class="btn-add premium-action-btn"
              type="primary"
              plain
              @click="openForm('create')"
              v-hasPermi="['animal:bird-monitor:create']"
            >
              <Icon icon="ep:plus" class="mr-5px" /> 新增
            </el-button>
            <el-button
              class="btn-import premium-action-btn"
              type="info"
              plain
              @click="handleImport"
              v-hasPermi="['animal:bird-monitor:import']"
            >
              <Icon icon="ep:upload" class="mr-5px" /> 导入
            </el-button>
            <el-button
              class="btn-batch-delete premium-action-btn"
              type="danger"
              plain
              @click="handleBatchDelete"
              :disabled="!multipleSelection.length"
              v-hasPermi="['animal:bird-monitor:delete']"
            >
              <Icon icon="ep:delete" class="mr-5px" /> 批量删除
            </el-button>
            <el-dropdown @command="handleExportCommand" v-hasPermi="['animal:bird-monitor:export']">
              <el-button class="btn-export premium-action-btn" type="success" plain :loading="exportLoading">
                <Icon icon="ep:download" class="mr-5px" /> 导出
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="selected" :disabled="!multipleSelection.length">勾选导出</el-dropdown-item>
                  <el-dropdown-item command="query">按查询导出</el-dropdown-item>
                  <el-dropdown-item command="selected_detail" :disabled="!multipleSelection.length">
                    勾选导出（含子表）
                  </el-dropdown-item>
                  <el-dropdown-item command="query_detail">按查询导出（含子表）</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>

            <!-- 批量导出图片 -->
            <el-dropdown @command="handleExportMediaCommand" v-hasPermi="['animal:bird-monitor:export']">
              <el-button class="premium-action-btn" type="warning" plain :loading="exportLoading">
                <Icon icon="ep:picture" class="mr-5px" /> 批量导出图片
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="selected" :disabled="!multipleSelection.length">勾选导出图片</el-dropdown-item>
                  <el-dropdown-item command="query">按查询导出图片</el-dropdown-item>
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
      <!-- 子表嵌入式展开 -->
      <el-table-column type="expand">
        <template #default="scope">
          <div style="padding: 12px 16px; overflow-x: auto; max-width: calc(100vw - 260px);">
            <el-tabs model-value="surveyDetail">
              <el-tab-pane label="样点/样线/分区观测细节" name="surveyDetail">
                <SurveyDetailList :event-id="scope.row.id" />
              </el-tab-pane>
              <el-tab-pane label="鸟体测量数据" name="measurement">
                <MeasurementList :event-id="scope.row.id" />
              </el-tab-pane>
              <el-tab-pane label="红外相机记录" name="cameraTrapRecord">
                <CameraTrapRecordList :event-id="scope.row.id" />
              </el-tab-pane>
              <el-tab-pane label="声纹记录" name="voiceprintRecord">
                <VoiceprintRecordList :event-id="scope.row.id" />
              </el-tab-pane>
            </el-tabs>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="调查活动编号" align="center" prop="reportId" min-width="120" />
      <el-table-column label="观测方法" align="center" prop="observationMethod" min-width="120">
        <template #default="{ row }">
          <el-tag :type="getMethodTagType(row.observationMethod)" effect="light" class="custom-method-tag">
            {{ row.observationMethod || '其他' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="日期" align="center" prop="eventDate" min-width="120" />
      <el-table-column label="观测/记录者" align="center" prop="observer" min-width="110" />
      <el-table-column label="地点名称" align="center" prop="locationName" min-width="160" />
      <el-table-column label="经度" align="center" prop="longitude" min-width="100" />
      <el-table-column label="纬度" align="center" prop="latitude" min-width="100" />
      <el-table-column label="海拔" align="center" prop="altitude" min-width="80" />
      <el-table-column label="天气" align="center" prop="weather" min-width="80" />
      <el-table-column label="温度" align="center" prop="temperature" min-width="80" />
      <el-table-column label="观测目标" align="center" prop="observationGoal" min-width="140" />
      <el-table-column label="备注" align="center" min-width="200">
        <template #default="{ row }">
          <div class="notes-cell">
            <div class="notes-text">
              {{ parseNotesText(row.notes) || '—' }}
            </div>
            <div v-if="getAllMedia(row).length" class="notes-media-row">
              <div
                v-for="(url, index) in getAllMedia(row).slice(0, 3)"
                :key="url + index"
                class="notes-thumb"
                @click.stop="handlePreviewMedia(url)"
              >
                <img v-if="!isVideoUrl(url)" :src="url" alt="附件预览" />
                <div v-else class="notes-thumb-video">
                  <span class="video-icon">▶</span>
                </div>
              </div>
              <span
                v-if="getAllMedia(row).length > 3"
                class="notes-more"
                @click.stop="openForm('update', row.id)"
              >
                +{{ getAllMedia(row).length - 3 }}
              </span>
            </div>
          </div>
        </template>
      </el-table-column>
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
            v-hasPermi="['animal:bird-monitor:update']"
            class="action-btn-edit"
          >
            <Icon icon="ep:edit" class="mr-3px" /> 编辑
          </el-button>
          <el-button
            link
            type="danger"
            @click="handleDelete(scope.row.id)"
            v-hasPermi="['animal:bird-monitor:delete']"
            class="action-btn-delete"
          >
            <Icon icon="ep:delete" class="mr-3px" /> 删除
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

    <!-- 用户导入对话框 -->
    <el-dialog
      v-model="upload.open"
      :title="upload.title"
      width="540px"
      append-to-body
      class="premium-dialog"
    >
      <div class="premium-dialog-content">
        <el-form label-width="88px" label-position="left" class="mb-4">
          <el-form-item label="导入模板" class="premium-form-item">
            <el-radio-group v-model="upload.templateType" class="premium-segmented-tabs">
              <el-radio-button label="surveyDetail">样点/样线/分区</el-radio-button>
              <el-radio-button label="measurement">鸟体测量</el-radio-button>
              <el-radio-button label="cameraTrap">红外相机</el-radio-button>
              <el-radio-button label="voiceprint">声纹记录</el-radio-button>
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
            ref="uploadRef"
            :limit="1"
            accept=".xlsx, .xls"
            :headers="upload.headers"
            :action="upload.url"
            :data="uploadData"
            :disabled="upload.isUploading"
            :on-progress="handleFileUploadProgress"
            :on-success="handleFileSuccess"
            :auto-upload="false"
            drag
            class="premium-uploader"
          >
            <div class="upload-accent-bg"></div>
            <Icon icon="ep:upload-filled" class="premium-upload-icon" />
            <div class="el-upload__text">将文件拖到此处，或 <em class="gradient-text">点击上传</em></div>
            <template #tip>
              <div class="el-upload__tip premium-upload-tip text-center">
                <span class="tip-desc">仅支持导入 xls、xlsx 格式文件。</span>
                <div class="template-download-card" @click="importTemplate">
                  <Icon icon="ep:download" class="download-icon" />
                  <span>下载对应数据模板</span>
                </div>
              </div>
            </template>
          </el-upload>
        </div>
      </div>

      <template #footer>
        <div class="dialog-footer premium-dialog-footer">
          <el-button type="primary" class="premium-confirm-btn" @click="submitFileForm">确 定</el-button>
          <el-button class="premium-cancel-btn" @click="upload.open = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 表单弹窗：添加/修改 -->
    <monitorForm ref="formRef" @success="getList" />
  </div>
</template>

<script setup lang="ts">
import { dateFormatter } from '@/utils/formatTime'
import download from '@/utils/download'
import { monitorApi, monitorVO } from '@/api/animal/bird-monitor'
import monitorForm from './monitorForm.vue'
import MeasurementList from './components/MeasurementList.vue'
import SurveyDetailList from './components/SurveyDetailList.vue'
import CameraTrapRecordList from './components/CameraTrapRecordList.vue'
import VoiceprintRecordList from './components/VoiceprintRecordList.vue'
import { getAccessToken, getTenantId } from '@/utils/auth'
import request from '@/config/axios'
import { createImageViewer } from '@/components/ImageViewer'
import ContentWrap from '@/components/ContentWrap/src/ContentWrap.vue'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'

/** 鸟类监测 列表 */
defineOptions({ name: 'monitor' })

const message = useMessage() // 消息弹窗
const { t } = useI18n() // 国际化

type TableSize = 'large' | 'default' | 'small'
const tableSize = ref<TableSize>('default')

const getMethodTagType = (method: string) => {
  if (!method) return 'info'
  if (method.includes('样点') || method.includes('样线') || method.includes('分区')) {
    return 'success'
  }
  if (method.includes('测量') || method.includes('捕获')) {
    return 'primary'
  }
  if (method.includes('相机') || method.includes('视频')) {
    return 'warning'
  }
  if (method.includes('声纹') || method.includes('录音')) {
    return 'danger'
  }
  if (method.includes('雾网') || method.includes('网捕') || method.includes('宏网')) {
    return 'purple'
  }
  return 'info'
}

const loading = ref(true) // 列表的加载中
const list = ref<monitorVO[]>([]) // 列表的数据
const total = ref(0) // 列表的总页数
const multipleSelection = ref<monitorVO[]>([]) // 表格多选数据
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  reportId: undefined,
  eventDate: [],
  observer: undefined,
  locationName: undefined
})
const queryFormRef = ref() // 搜索的表单
const exportLoading = ref(false) // 导出的加载中

const parseNotesText = (notes?: string | null) => {
  if (!notes) {
    return ''
  }
  try {
    const obj = JSON.parse(notes)
    if (typeof obj.text === 'string') {
      return obj.text
    }
    return ''
  } catch {
    return notes
  }
}

/** 表格多选变更 */
const handleSelectionChange = (selection: monitorVO[]) => {
  multipleSelection.value = selection
}

const parseNotesMedia = (notes?: string | null): string[] => {
  if (!notes) {
    return []
  }
  try {
    const obj = JSON.parse(notes)
    if (Array.isArray(obj.media)) {
      return obj.media.filter((item: unknown) => typeof item === 'string' && item) as string[]
    }
    return []
  } catch {
    return []
  }
}

const getAllMedia = (row: any): string[] => {
  const mediaList: string[] = []
  // 从 attachmentUrls 获取
  if (row.attachmentUrls) {
    mediaList.push(...row.attachmentUrls.split(',').filter((url: string) => url))
  }
  // 从 legacy notes (JSON) 获取
  mediaList.push(...parseNotesMedia(row.notes))
  return mediaList
}

const isVideoUrl = (url: string) => {
  const lower = url.toLowerCase()
  const exts = ['.mp4', '.avi', '.mov', '.wmv', '.flv', '.webm', '.mkv', '.m4v', '.3gp', '.ogg', '.ogv']
  return exts.some((ext) => lower.includes(ext))
}

const handlePreviewMedia = (url: string) => {
  if (!url) return
  if (isVideoUrl(url)) {
    const win = window.open('', '_blank', 'width=800,height=600')
    if (win) {
      const safeUrl = url.replace(/"/g, '&quot;')
      win.document.write(`<!DOCTYPE html>
        <html><head><meta charset="UTF-8"><title>视频预览</title>
        <style>
          body { margin: 0; padding: 20px; background: #f5f5f5; font-family: Arial, sans-serif; }
          .container { background: #fff; padding: 20px; border-radius: 8px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); max-width: 750px; margin: 0 auto; }
          video { width: 100%; max-height: 400px; background: #000; border-radius: 4px; }
        </style>
        </head><body>
          <div class="container">
            <video controls preload="metadata">
              <source src="${safeUrl}" />
              您的浏览器不支持视频播放
            </video>
          </div>
        </body></html>`)
      win.document.close()
    }
  } else {
    createImageViewer({
      zIndex: 999999,
      urlList: [url]
    })
  }
}

/** 导入参数 */
const upload = reactive({
  // 是否显示弹出层（用户导入）
  open: false,
  // 弹出层标题（用户导入）
  title: '',
  // 是否禁用上传
  isUploading: false,
  // 是否更新已经存在的用户数据
  updateSupport: 0,
  // 导入模板类型：surveyDetail(样点/样线/分区)、measurement(鸟体测量)、cameraTrap(红外相机)
  templateType: 'surveyDetail',
  // 设置上传的请求头部
  headers: { Authorization: 'Bearer ' + getAccessToken(), 'tenant-id': getTenantId() },
  // 上传的地址
  url: import.meta.env.VITE_BASE_URL + '/admin-api/animal/bird-monitor/import'
})

const uploadRef = ref()

const uploadData = computed(() => ({
  templateType: upload.templateType,
  updateSupport: !!upload.updateSupport
}))

/** 导入按钮操作 */
const handleImport = () => {
  upload.title = '鸟类监测导入'
  upload.updateSupport = 0
  upload.templateType = 'surveyDetail'
  upload.open = true
}

/** 下载模板操作 */
const importTemplate = async () => {
  const params: any = {}
  if (upload.templateType) {
    params.templateType = upload.templateType
  }
  const res = await request.download({ url: '/animal/bird-monitor/get-import-template', params })

  let fileName = '鸟类监测导入模板-主表+样点-样线-分区细节.xls'
  if (upload.templateType === 'measurement') {
    fileName = '鸟类监测导入模板-主表+鸟体测量.xls'
  } else if (upload.templateType === 'cameraTrap') {
    fileName = '鸟类监测导入模板-主表+红外相机记录.xls'
  } else if (upload.templateType === 'voiceprint') {
    fileName = '鸟类监测导入模板-主表+声纹记录.xls'
  }

  download.excel(res, fileName)
}

/** 文件上传中处理 */
const handleFileUploadProgress = (event, file, fileList) => {
  upload.isUploading = true
}

/** 文件上传成功处理 */
const handleFileSuccess = (response, file, fileList) => {
  upload.isUploading = false
  if (!response || response.code !== 0) {
    message.error(response?.msg || '导入失败')
    return
  }

  const data = response.data || {}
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
    // 全部失败
    message.error(firstFailureMessage)
  } else if (failureCount > 0) {
    // 部分成功，部分失败
    message.warning(
      `导入完成：新建 ${createCount} 条，更新 ${updateCount} 条，失败 ${failureCount} 条；首条失败原因：${firstFailureMessage}`
    )
  } else {
    // 全部成功
    message.success(`导入成功：新建 ${createCount} 条，更新 ${updateCount} 条`)
  }
}

/** 提交上传文件 */
const submitFileForm = () => {
  uploadRef.value?.submit()
}

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    const data = await monitorApi.getmonitorPage(queryParams)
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
    await monitorApi.deletemonitor(id)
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
      await monitorApi.deletemonitor(id)
    }
    message.success('批量删除成功')
    await getList()
  } catch {}
}

const doExport = async (params: any) => {
  try {
    await message.exportConfirm()
    exportLoading.value = true
    const data = await monitorApi.exportmonitor(params)
    download.excel(data, '鸟类监测.xls')
  } catch {
  } finally {
    exportLoading.value = false
  }
}

const doExportDetail = async (params: any) => {
  try {
    await message.exportConfirm()
    exportLoading.value = true
    const data = await monitorApi.exportDetailmonitor(params)
    download.excel(data, '鸟类监测-主表及子表.xls')
  } catch {
  } finally {
    exportLoading.value = false
  }
}

const doExportMedia = async (params: any) => {
  try {
    await message.confirm('确认导出所选/查询地点的监测图片吗？系统将按地点进行文件夹分类。')
    exportLoading.value = true
    const data = await monitorApi.exportMedia(params)
    download.zip(data, '鸟类监测图片.zip')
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

const handleExportMediaCommand = async (command: string) => {
  if (command === 'selected') {
    const ids = multipleSelection.value
      .map((item) => item.id)
      .filter((id): id is number => typeof id === 'number')
    if (!ids.length) {
      message.warning('请先勾选要导出的记录')
      return
    }
    await doExportMedia({ ...queryParams, ids: ids.join(',') })
    return
  }
  await doExportMedia(queryParams)
}

/** 表格序号（跨页连续） */
const indexMethod = (index: number) => {
  return (queryParams.pageNo - 1) * queryParams.pageSize + index + 1
}

/** 初始化 **/
onMounted(() => {
  getList()
})
</script>

<style lang="scss" scoped>
.bird-monitor-page {
  padding: 24px;
  background-color: #f8fafc;
  min-height: 100vh;
}

// 顶部高档渐变 Banner
.premium-header {
  position: relative;
  margin-bottom: 24px;
  padding: 32px 40px;
  background: linear-gradient(135deg, #3b82f6 0%, #8b5cf6 50%, #ec4899 100%);
  border-radius: 16px;
  color: #ffffff;
  box-shadow: 0 10px 30px -10px rgba(139, 92, 246, 0.4);
  overflow: hidden;

  .header-content {
    position: relative;
    z-index: 2;
  }

  .title {
    margin: 0 0 8px 0;
    font-size: 28px;
    font-weight: 700;
    letter-spacing: -0.5px;
    display: flex;
    align-items: center;
    
    .title-icon {
      font-size: 32px;
      animation: rotate-compass 10s linear infinite;
    }
  }

  .subtitle {
    margin: 0;
    font-size: 15px;
    opacity: 0.9;
    font-weight: 400;
    max-width: 800px;
    line-height: 1.6;
  }

  // 炫丽装饰圆球
  .header-deco-circle {
    position: absolute;
    top: -50px;
    right: -50px;
    width: 240px;
    height: 240px;
    background: radial-gradient(circle, rgba(255,255,255,0.15) 0%, rgba(255,255,255,0) 70%);
    border-radius: 50%;
    z-index: 1;
    pointer-events: none;
  }

  .header-deco-circle-small {
    position: absolute;
    bottom: -30px;
    left: 20%;
    width: 140px;
    height: 140px;
    background: radial-gradient(circle, rgba(255,255,255,0.1) 0%, rgba(255,255,255,0) 70%);
    border-radius: 50%;
    z-index: 1;
    pointer-events: none;
  }
}

// 动画
@keyframes rotate-compass {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

// 搜索栏高档化
.premium-search-form {
  :deep(.el-form-item) {
    margin-bottom: 20px;
  }

  :deep(.el-form-item__label) {
    font-weight: 500;
    color: #475569;
  }

  :deep(.el-input__wrapper),
  :deep(.el-date-editor) {
    box-shadow: 0 1px 2px 0 rgba(0, 0, 0, 0.05);
    border-radius: 8px;
    transition: all 0.2s ease;
    border: 1px solid #e2e8f0;
    background-color: #ffffff;
    
    &:hover {
      border-color: #cbd5e1;
    }
    
    &.is-active, &:focus-within {
      border-color: #6366f1;
      box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.15) !important;
    }
  }

  .premium-search-btn {
    border-radius: 8px;
    padding: 8px 20px;
    font-weight: 500;
    background: linear-gradient(135deg, #4f46e5 0%, #6366f1 100%);
    border: none;
    box-shadow: 0 4px 10px rgba(79, 70, 229, 0.25);
    transition: all 0.2s ease;

    &:hover {
      transform: translateY(-1px);
      box-shadow: 0 6px 14px rgba(79, 70, 229, 0.35);
    }
  }

  .premium-reset-btn {
    border-radius: 8px;
    padding: 8px 20px;
    font-weight: 500;
    border: 1px solid #e2e8f0;
    background-color: #ffffff;
    color: #475569;
    transition: all 0.2s ease;

    &:hover {
      background-color: #f8fafc;
      border-color: #cbd5e1;
      color: #1e293b;
    }
  }
}

// 列表工具栏与按钮
.premium-table-wrap {
  border-radius: 16px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.03);
  border: 1px solid #e2e8f0;
  overflow: hidden;
  background-color: #ffffff;
  padding: 24px;
}

.premium-action-btn {
  border-radius: 8px !important;
  font-weight: 500 !important;
  transition: all 0.2s ease !important;
  
  &:hover:not(:disabled) {
    transform: translateY(-1px);
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  }
}

// 高级定制版数据表
:deep(.el-table) {
  border-radius: 12px;
  overflow: hidden;
  border: none;

  .el-table__header-wrapper th {
    background-color: #f8fafc;
    color: #475569;
    font-weight: 600;
    border-bottom: 1px solid #f1f5f9;
    height: 48px;
  }

  .el-table__row {
    transition: all 0.2s ease;
    
    &:hover {
      background-color: #f8fafc !important;
    }
  }
}

// 自定义标签样式
.custom-method-tag {
  border-radius: 6px;
  font-weight: 600;
  padding: 4px 10px;
  border: none;
  font-size: 12px;
  letter-spacing: 0.2px;

  &.el-tag--success {
    background-color: rgba(34, 197, 94, 0.1) !important;
    color: #15803d !important;
  }
  &.el-tag--primary {
    background-color: rgba(59, 130, 246, 0.1) !important;
    color: #1d4ed8 !important;
  }
  &.el-tag--warning {
    background-color: rgba(245, 158, 11, 0.1) !important;
    color: #b45309 !important;
  }
  &.el-tag--danger {
    background-color: rgba(239, 68, 68, 0.1) !important;
    color: #b91c1c !important;
  }
  &.el-tag--info {
    background-color: rgba(100, 116, 139, 0.1) !important;
    color: #475569 !important;
  }
  &.el-tag--purple {
    background-color: rgba(139, 92, 246, 0.1) !important;
    color: #6d28d9 !important;
  }
}

// 表格操作按钮
.action-btn-edit {
  color: #4f46e5 !important;
  font-weight: 600 !important;
  font-size: 13px !important;
  
  &:hover {
    color: #6366f1 !important;
    opacity: 0.9;
  }
}

.action-btn-delete {
  color: #ef4444 !important;
  font-weight: 600 !important;
  font-size: 13px !important;

  &:hover {
    color: #f87171 !important;
    opacity: 0.9;
  }
}

// 备注单元格与媒体文件
.notes-cell {
  display: inline-flex;
  flex-direction: column;
  align-items: flex-start;
  justify-content: center;
  gap: 6px;
}

.notes-text {
  max-width: 220px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #475569;
  font-size: 13px;
}

.notes-media-row {
  display: flex;
  align-items: center;
  gap: 6px;
}

.notes-thumb {
  width: 44px;
  height: 44px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid #e2e8f0;
  background-color: #f8fafc;
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.02);

  &:hover {
    transform: scale(1.08);
    box-shadow: 0 4px 8px rgba(0, 0, 0, 0.1);
    border-color: #cbd5e1;
  }

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.notes-thumb-video {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #334155;
  color: #ffffff;
  
  .video-icon {
    font-size: 12px;
  }
}

.notes-more {
  font-size: 12px;
  font-weight: 600;
  color: #64748b;
  cursor: pointer;
  background-color: #f1f5f9;
  padding: 2px 6px;
  border-radius: 4px;
  transition: all 0.2s ease;

  &:hover {
    background-color: #e2e8f0;
    color: #1e293b;
  }
}

// 导入弹窗高档化 (Premium Dialog Styling)
:deep(.premium-dialog) {
  border-radius: 16px !important;
  box-shadow: 0 20px 25px -5px rgba(0,0,0,0.1), 0 10px 10px -5px rgba(0,0,0,0.04) !important;
  overflow: hidden;

  .el-dialog__header {
    margin-right: 0;
    padding: 20px 24px;
    border-bottom: 1px solid #f1f5f9;
    
    .el-dialog__title {
      font-weight: 700;
      color: #0f172a;
      font-size: 18px;
    }
  }

  .el-dialog__body {
    padding: 24px !important;
  }

  .el-dialog__footer {
    padding: 16px 24px 20px;
    border-top: 1px solid #f1f5f9;
    background-color: #f8fafc;
  }
}

.premium-dialog-content {
  .premium-form-item {
    margin-bottom: 20px;
    
    :deep(.el-form-item__label) {
      font-weight: 600;
      color: #334155;
    }
  }
}

// 分段选择卡片 (Segmented tabs)
.premium-segmented-tabs {
  display: flex;
  background-color: #f1f5f9;
  padding: 4px;
  border-radius: 10px;
  width: 100%;

  :deep(.el-radio-button) {
    flex: 1;
    text-align: center;
  }

  :deep(.el-radio-button__inner) {
    border: none !important;
    background-color: transparent !important;
    color: #64748b;
    border-radius: 8px !important;
    font-weight: 600;
    font-size: 13px;
    width: 100%;
    padding: 8px 12px;
    box-shadow: none !important;
    transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);

    &:hover {
      color: #0f172a;
    }
  }

  :deep(.el-radio-button__original-radio:checked + .el-radio-button__inner) {
    background: #ffffff !important;
    color: #4f46e5 !important;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06) !important;
  }
}

// 漂亮的复选框
.premium-checkbox {
  font-weight: 500;
  color: #475569;
  
  :deep(.el-checkbox__inner) {
    border-radius: 4px;
  }
}

// 高档上传拖拽盒
.premium-upload-container {
  margin-top: 24px;
  
  .premium-uploader {
    :deep(.el-upload-dragger) {
      position: relative;
      border: 2px dashed #cbd5e1;
      border-radius: 12px;
      padding: 32px 20px;
      background-color: #f8fafc;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
      overflow: hidden;
      
      &:hover {
        border-color: #4f46e5;
        background-color: rgba(79, 70, 229, 0.02);
        
        .premium-upload-icon {
          color: #4f46e5;
          transform: translateY(-4px);
        }
      }
      
      .upload-accent-bg {
        position: absolute;
        top: 0;
        left: 0;
        width: 100%;
        height: 4px;
        background: linear-gradient(90deg, #3b82f6 0%, #8b5cf6 50%, #ec4899 100%);
        opacity: 0;
        transition: opacity 0.3s ease;
      }
      
      &:hover .upload-accent-bg {
        opacity: 1;
      }
    }
  }
  
  .premium-upload-icon {
    font-size: 48px;
    color: #64748b;
    margin-bottom: 12px;
    transition: all 0.3s ease;
  }

  .gradient-text {
    color: #4f46e5;
    font-weight: 600;
    font-style: normal;
  }
}

.premium-upload-tip {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  
  .tip-desc {
    color: #64748b;
    font-size: 12px;
  }
}

// 模板下载交互卡片
.template-download-card {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  background-color: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  padding: 8px 16px;
  color: #4f46e5;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 2px 4px rgba(0,0,0,0.02);
  
  &:hover {
    background-color: #f1f5f9;
    border-color: #cbd5e1;
    transform: translateY(-1px);
    box-shadow: 0 4px 6px rgba(0,0,0,0.05);
  }
  
  .download-icon {
    font-size: 14px;
  }
}

// 弹窗确认与取消按钮
.premium-dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  
  .premium-confirm-btn {
    border-radius: 8px;
    padding: 8px 24px;
    font-weight: 600;
    background: linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%);
    border: none;
    box-shadow: 0 4px 10px rgba(124, 58, 237, 0.25);
    transition: all 0.2s ease;
    
    &:hover {
      transform: translateY(-1px);
      box-shadow: 0 6px 14px rgba(124, 58, 237, 0.35);
    }
  }
  
  .premium-cancel-btn {
    border-radius: 8px;
    padding: 8px 24px;
    font-weight: 600;
    border: 1px solid #e2e8f0;
    background-color: #ffffff;
    color: #475569;
    transition: all 0.2s ease;
    
    &:hover {
      background-color: #f1f5f9;
      border-color: #cbd5e1;
    }
  }
}

:deep(.observation-goal-column .cell) {
  white-space: normal;
  text-overflow: unset;
  overflow: visible;
}

:deep(.observation-method-column .cell) {
  white-space: normal;
  text-overflow: unset;
  overflow: visible;
}
</style>