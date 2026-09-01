<template>
  <div class="mammal-monitor-page">
    <!-- 顶部高端渐变 Banner -->
    <div class="page-header premium-header animate-fade-in">
      <div class="header-content">
        <h2 class="title"><Icon icon="ep:compass" class="title-icon mr-2" /> 兽类多样性监测</h2>
        <p class="subtitle">动物监测系统 - 兽类样线监测数据管理，包括监测记录、样线信息和栖息生境等关键指标</p>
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
          <el-form-item label="调查活动编号" prop="recordCode">
            <el-input
              v-model="queryParams.recordCode"
              placeholder="请输入调查活动编号"
              clearable
              @keyup.enter="handleQuery"
              class="!w-full premium-input"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="调查日期" prop="surveyDate">
            <el-date-picker
              v-model="queryParams.surveyDate"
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
          <el-form-item label="记录人" prop="noteTaker">
            <el-input
              v-model="queryParams.noteTaker"
              placeholder="请输入记录人"
              clearable
              @keyup.enter="handleQuery"
              class="!w-full premium-input"
            />
          </el-form-item>
        </el-col>
        <el-col :span="6">
          <el-form-item label="调查地点" prop="surveyLocation">
            <el-input
              v-model="queryParams.surveyLocation"
              placeholder="请输入调查地点"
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
        title="兽类监测列表"
        :total="total"
        v-model="tableSize"
        @refresh="getList"
      >
        <template #actions>
          <div class="flex items-center gap-2 flex-wrap">
            <el-button class="btn-add premium-action-btn" type="primary" plain @click="openForm('create')" v-hasPermi="['animal:mammal-monitor:create']">
              <Icon icon="ep:plus" class="mr-5px" /> 新增
            </el-button>
            <el-button class="btn-import premium-action-btn" type="info" plain @click="handleImport" v-hasPermi="['animal:mammal-monitor:import']">
              <Icon icon="ep:upload" class="mr-5px" /> 导入
            </el-button>
            <el-button class="btn-batch-delete premium-action-btn" type="danger" plain @click="handleBatchDelete" :disabled="!multipleSelection.length" v-hasPermi="['animal:mammal-monitor:delete']">
              <Icon icon="ep:delete" class="mr-5px" /> 批量删除
            </el-button>
            <el-dropdown @command="handleExportCommand" v-hasPermi="['animal:mammal-monitor:export']">
              <el-button class="btn-export premium-action-btn" type="success" plain :loading="exportLoading">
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

            <!-- 批量导出图片 -->
            <el-dropdown @command="handleExportMediaCommand" v-hasPermi="['animal:mammal-monitor:export']">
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
      :size="tableSize"
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="55" />
      <el-table-column
        label="序号"
        type="index"
        align="center"
        width="80"
        :index="indexMethod"
        fixed="left"
      />
      <!-- 子表嵌入式展开：根据调查类型条件显示 -->
      <el-table-column type="expand">
        <template #default="scope">
          <div style="padding: 12px 16px; overflow-x: auto; max-width: calc(100vw - 260px);">
            <el-tabs :model-value="scope.row.surveyType?.toUpperCase().trim() === 'B' || scope.row.surveyType === '红外相机' || scope.row.surveyType === '红外相机记录' ? 'cameraTrap' : 'monitorRecordSpecies'">
              <el-tab-pane v-if="!scope.row.surveyType || scope.row.surveyType?.toUpperCase().trim() === 'A' || scope.row.surveyType === '样线调查'" label="样线物种明细" name="monitorRecordSpecies">
                <MonitorRecordSpeciesList :record-id="scope.row.id" />
              </el-tab-pane>
              <el-tab-pane v-if="!scope.row.surveyType || scope.row.surveyType?.toUpperCase().trim() === 'B' || scope.row.surveyType === '红外相机' || scope.row.surveyType === '红外相机记录'" label="红外相机记录" name="cameraTrap">
                <MammalCameraTrapList :record-id="scope.row.id" />
              </el-tab-pane>
            </el-tabs>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="调查活动编号" align="center" prop="recordCode" min-width="150" />
      <el-table-column label="调查类型" align="center" prop="surveyType" min-width="120">
        <template #default="{ row }">
          <el-tag v-if="row.surveyType?.toUpperCase().trim() === 'A' || row.surveyType === '样线调查'" type="success">样线调查</el-tag>
          <el-tag v-else-if="row.surveyType?.toUpperCase().trim() === 'B' || row.surveyType === '红外相机' || row.surveyType === '红外相机记录'" type="warning">红外相机</el-tag>
          <el-tag v-else-if="row.surveyType" type="info">{{ row.surveyType }}</el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column
        label="调查日期时间"
        align="center"
        prop="surveyDate"
        :formatter="dateFormatter"
        width="180px"
      />
      <el-table-column label="记录人" align="center" prop="noteTaker" />
      <el-table-column label="调查地点名称" align="center" prop="surveyLocation" min-width="180" />
      <el-table-column label="样线编号" align="center" prop="sampleLinenumber" />
      <el-table-column label="样线起点经纬度" align="center" prop="longitudeLatitudeStartingPointSpline" min-width="220" />
      <el-table-column label="样线终点经纬度" align="center" prop="longitudeLatitudeSampleLineStop" min-width="220" />
      <el-table-column label="监测区域/栅格" align="center" prop="monitoringArea" min-width="150" />
      <el-table-column label="栖息生境" align="center" prop="habitat" min-width="150" />
      <el-table-column label="天气" align="center" prop="weather" />
      <el-table-column label="备注" align="center" min-width="240">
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
            v-hasPermi="['animal:mammal-monitor:update']"
          >
            编辑
          </el-button>
          <el-button
            link
            type="danger"
            @click="handleDelete(scope.row.id)"
            v-hasPermi="['animal:mammal-monitor:delete']"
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
              <el-radio-button label="transect">样线调查</el-radio-button>
              <el-radio-button label="cameraTrap">红外相机</el-radio-button>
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
    <MammalMonitorForm ref="formRef" @success="getList" />
  </div>
</template>

<script setup lang="ts">
import { dateFormatter } from '@/utils/formatTime'
import download from '@/utils/download'
import { mammalMonitorApi, MammalMonitorVO } from '@/api/animal/mammal-monitor'
import MammalMonitorForm from './mammal-monitorForm.vue'
import MonitorRecordSpeciesList from './components/MonitorRecordSpeciesList.vue'
import MammalCameraTrapList from './components/MammalCameraTrapList.vue'
import { getAccessToken, getTenantId } from '@/utils/auth'
import request from '@/config/axios'
import { config as axiosConfig } from '@/config/axios/config'
import { createImageViewer } from '@/components/ImageViewer'
import ContentWrap from '@/components/ContentWrap/src/ContentWrap.vue'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'

/** 兽类监测 列表 */
defineOptions({ name: 'MammalMonitor' })

const message = useMessage() // 消息弹窗
const { t } = useI18n() // 国际化

type TableSize = 'large' | 'default' | 'small'
const tableSize = ref<TableSize>('default')

const loading = ref(true) // 列表的加载中
const list = ref<MammalMonitorVO[]>([]) // 列表的数据
const total = ref(0) // 列表的总页数
const multipleSelection = ref<MammalMonitorVO[]>([]) // 表格多选数据
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  recordCode: undefined,
  surveyDate: [],
  noteTaker: undefined,
  surveyLocation: undefined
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
  // 是否显示弹出层（导入）
  open: false,
  // 弹出层标题
  title: '',
  // 是否禁用上传
  isUploading: false,
  // 是否更新已经存在的数据（预留）
  updateSupport: 0,
  // 导入模板类型
  templateType: 'transect',
  // 设置上传的请求头部
  headers: { Authorization: 'Bearer ' + getAccessToken(), 'tenant-id': getTenantId() },
  // 上传的地址
  url: axiosConfig.base_url + '/animal/mammal-monitor/import'
})

const uploadRef = ref()

const uploadData = computed(() => ({
  templateType: upload.templateType,
  updateSupport: !!upload.updateSupport
}))

/** 导入按钮操作 */
const handleImport = () => {
  upload.title = '兽类监测导入'
  upload.updateSupport = 0
  upload.templateType = 'transect'
  upload.open = true
}

/** 下载模板操作 */
const importTemplate = async () => {
  const params: any = {}
  if (upload.templateType) {
    params.templateType = upload.templateType
  }
  const res = await request.download({ url: '/animal/mammal-monitor/get-import-template', params })

  let fileName = '兽类监测导入模板-主表+样线调查.xls'
  if (upload.templateType === 'cameraTrap') {
    fileName = '兽类监测导入模板-主表+红外相机记录.xls'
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

  let res: any = response
  if (typeof res === 'string') {
    try {
      res = JSON.parse(res)
    } catch (e) {
      console.error('兽类监测导入：解析响应失败，原始响应为：', response)
    }
  }

  if (!res || typeof res !== 'object' || res.code !== 0) {
    message.error(res?.msg || '导入失败')
    return
  }

  const data = res.data || {}
  const createRecordCodes = Array.isArray(data.createRecordCodes) ? data.createRecordCodes : []
  const updateRecordCodes = Array.isArray(data.updateRecordCodes) ? data.updateRecordCodes : []
  const failureRecordCodes =
    data.failureRecordCodes && typeof data.failureRecordCodes === 'object' ? data.failureRecordCodes : {}

  const createCount = createRecordCodes.length
  const updateCount = updateRecordCodes.length
  const failureCount = Object.keys(failureRecordCodes).length
  const firstFailureMessage =
    failureCount > 0 ? String(Object.values(failureRecordCodes)[0] || '导入失败，请检查失败记录') : ''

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

/** 提交上传文件 */
const submitFileForm = () => {
  uploadRef.value?.submit()
}

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    const data = await mammalMonitorApi.getMammalMonitorPage(queryParams)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

/** 表格多选变更 */
const handleSelectionChange = (selection: MammalMonitorVO[]) => {
  multipleSelection.value = selection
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
    await mammalMonitorApi.deleteMammalMonitor(id)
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
      await mammalMonitorApi.deleteMammalMonitor(id)
    }
    message.success('批量删除成功')
    await getList()
  } catch {}
}

const doExport = async (params: any) => {
  try {
    await message.exportConfirm()
    exportLoading.value = true
    const data = await mammalMonitorApi.exportMammalMonitor(params)
    download.excel(data, '兽类监测.xls')
  } catch {
  } finally {
    exportLoading.value = false
  }
}

const doExportDetail = async (params: any) => {
  try {
    await message.exportConfirm()
    exportLoading.value = true
    const data = await mammalMonitorApi.exportDetailMammalMonitor(params)
    download.excel(data, '兽类监测-主表及子表.xls')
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

const doExportMedia = async (params: any) => {
  try {
    await message.confirm('确认导出所选/查询地点的监测图片吗？系统将按地点进行文件夹分类。')
    exportLoading.value = true
    const data = await mammalMonitorApi.exportMedia(params)
    download.zip(data, '兽类监测图片.zip')
  } catch {
  } finally {
    exportLoading.value = false
  }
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
.mammal-monitor-page {
  padding: 24px;
  background-color: #f8fafc;
  font-family: 'Inter', 'Helvetica Neue', Arial, sans-serif;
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

// 备注单元格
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
  }

  img { width: 100%; height: 100%; object-fit: cover; }
}

.notes-thumb-video {
  width: 100%; height: 100%;
  display: flex; align-items: center; justify-content: center;
  background: #334155; color: #ffffff;
  .video-icon { font-size: 12px; }
}

.notes-more {
  font-size: 12px; font-weight: 600; color: #64748b;
  cursor: pointer; background-color: #f1f5f9;
  padding: 2px 6px; border-radius: 4px;
  transition: all 0.2s ease;
  &:hover { background-color: #e2e8f0; color: #1e293b; }
}

// 高端导入弹窗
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
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06) !important;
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
      &:hover { border-color: #4f46e5; background-color: rgba(79, 70, 229, 0.02);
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
    border: none; box-shadow: 0 4px 10px rgba(124, 58, 237, 0.25);
    transition: all 0.2s ease;
    &:hover { transform: translateY(-1px); box-shadow: 0 6px 14px rgba(124, 58, 237, 0.35); }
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
  :deep(.el-input__wrapper),
  :deep(.el-date-editor) {
    box-shadow: 0 1px 2px 0 rgba(0, 0, 0, 0.05);
    border-radius: 8px; transition: all 0.2s ease;
    border: 1px solid #e2e8f0; background-color: #ffffff;
    &:hover { border-color: #cbd5e1; }
    &.is-active, &:focus-within {
      border-color: #6366f1;
      box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.15) !important;
    }
  }
  .premium-search-btn {
    border-radius: 8px; padding: 8px 20px; font-weight: 500;
    background: linear-gradient(135deg, #4f46e5 0%, #6366f1 100%);
    border: none; box-shadow: 0 4px 10px rgba(79, 70, 229, 0.25);
    transition: all 0.2s ease;
    &:hover { transform: translateY(-1px); box-shadow: 0 6px 14px rgba(79, 70, 229, 0.35); }
  }
  .premium-reset-btn {
    border-radius: 8px; padding: 8px 20px; font-weight: 500;
    border: 1px solid #e2e8f0; background-color: #ffffff; color: #475569;
    transition: all 0.2s ease;
    &:hover { background-color: #f8fafc; border-color: #cbd5e1; color: #1e293b; }
  }
}

// 列表工具栏与按钮
.premium-table-wrap {
  border-radius: 16px; box-shadow: 0 4px 20px rgba(0, 0, 0, 0.03);
  border: 1px solid #e2e8f0; overflow: hidden;
  background-color: #ffffff; padding: 24px;
}

.premium-action-btn {
  border-radius: 8px !important; font-weight: 500 !important;
  transition: all 0.2s ease !important;
  &:hover:not(:disabled) { transform: translateY(-1px); box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08); }
}

// 高级定制版数据表
:deep(.el-table) {
  border-radius: 12px; overflow: hidden; border: none;
  .el-table__header-wrapper th {
    background-color: #f8fafc; color: #475569; font-weight: 600;
    border-bottom: 1px solid #f1f5f9; height: 48px;
  }
  .el-table__row {
    transition: all 0.2s ease;
    &:hover { background-color: #f8fafc !important; }
  }
}

// 操作按钮
.action-btn-edit {
  color: #4f46e5 !important; font-weight: 600 !important; font-size: 13px !important;
  &:hover { color: #6366f1 !important; opacity: 0.9; }
}
.action-btn-delete {
  color: #ef4444 !important; font-weight: 600 !important; font-size: 13px !important;
  &:hover { color: #f87171 !important; opacity: 0.9; }
}
</style>