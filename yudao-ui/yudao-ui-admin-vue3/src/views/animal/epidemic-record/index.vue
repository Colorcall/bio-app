<template>
  <ContentWrap>
    <!-- 搜索工作栏 -->
    <SearchPanel
      v-model:visible="showSearch"
    >
      <el-form
        :model="queryParams"
        ref="queryFormRef"
        :inline="true"
        label-width="96px"
      >
        <el-form-item label="监测站" prop="stationId">
          <el-select
            v-model="queryParams.stationId"
            placeholder="请选择监测站"
            clearable
            class="!w-240px"
          >
            <el-option
              v-for="s in stationList"
              :key="s.id"
              :label="s.stationName"
              :value="s.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="日期" prop="monitorDate">
          <el-date-picker
            v-model="queryParams.monitorDate"
            value-format="YYYY-MM-DD HH:mm:ss"
            type="daterange"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            :default-time="[new Date('1 00:00:00'), new Date('1 23:59:59')]"
            class="!w-220px"
          />
        </el-form-item>
        <el-form-item label="物种名称" prop="speciesName">
          <el-input
            v-model="queryParams.speciesName"
            placeholder="请输入物种名称"
            clearable
            @keyup.enter="handleQuery"
            class="!w-240px"
          />
        </el-form-item>
        <el-form-item label="监测人" prop="monitorUser">
          <el-input
            v-model="queryParams.monitorUser"
            placeholder="请输入监测人"
            clearable
            @keyup.enter="handleQuery"
            class="!w-240px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery"><Icon icon="ep:search" class="mr-5px" /> 搜索</el-button>
          <el-button @click="resetQuery"><Icon icon="ep:refresh" class="mr-5px" /> 重置</el-button>
        </el-form-item>
      </el-form>
    </SearchPanel>

    <!-- 列表工具栏 -->
    <ListTableToolbar
      title="监测记录列表"
      :total="total"
      v-model="tableSize"
      @refresh="getList"
    >
      <template #actions>
        <el-button
          type="primary"
          plain
          @click="openForm('create')"
          v-hasPermi="['animal:epidemic-record:create']"
        >
          <Icon icon="ep:plus" class="mr-5px" /> 新增
        </el-button>
        <el-button
          type="info"
          plain
          @click="handleImport"
          v-hasPermi="['animal:epidemic-record:create']"
        >
          <Icon icon="ep:upload" class="mr-5px" /> 导入
        </el-button>
        <el-button
          type="danger"
          plain
          @click="handleBatchDelete"
          :disabled="!multipleSelection.length"
          v-hasPermi="['animal:epidemic-record:delete']"
        >
          <Icon icon="ep:delete" class="mr-5px" /> 批量删除
        </el-button>
        <el-button
          type="success"
          plain
          @click="handleExport"
          :loading="exportLoading"
          v-hasPermi="['animal:epidemic-record:export']"
        >
          <Icon icon="ep:download" class="mr-5px" /> 导出
        </el-button>
        <!-- 批量导出图片 -->
        <el-dropdown @command="handleExportMediaCommand" v-hasPermi="['animal:epidemic-record:export']">
          <el-button type="primary" plain :loading="exportLoading">
            <Icon icon="ep:picture" class="mr-5px" /> 批量导出图片
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="selected" :disabled="!multipleSelection.length">勾选导出图片</el-dropdown-item>
              <el-dropdown-item command="query">按查询导出图片</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </template>
    </ListTableToolbar>

    <el-table
      v-loading="loading"
      :data="list"
      :stripe="true"
      :show-overflow-tooltip="true"
      :size="tableSize"
      @selection-change="(v) => multipleSelection = v"
    >
      <el-table-column type="selection" width="45" align="center" />
      <el-table-column label="监测日期" align="center" prop="monitorDate" :formatter="dateFormatter" width="180px" />
      <el-table-column label="物种名称" align="center" prop="speciesName" />
      <el-table-column label="种群数量" align="center" prop="populationCount" />
      <el-table-column label="经度" align="center" prop="longitude" />
      <el-table-column label="纬度" align="center" prop="latitude" />
      <el-table-column label="生态特征" align="center" prop="ecoFeatures" />
      <el-table-column label="监测人" align="center" prop="monitorUser" />
      <el-table-column label="备注" align="center" prop="notes" />
      <el-table-column label="附件" align="center" prop="attachmentUrls" min-width="130">
        <template #default="scope">
          <div v-if="scope.row.attachmentUrls && scope.row.attachmentUrls.length" class="notes-media-row justify-center">
            <div
              v-for="(url, idx) in scope.row.attachmentUrls"
              :key="idx"
              class="notes-thumb"
              @click.stop="handlePreviewMedia(url)"
            >
              <img v-if="!isVideoUrl(url)" :src="url" alt="预览" />
              <div v-else class="notes-thumb-video">
                <span class="video-icon">▶</span>
              </div>
            </div>
          </div>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" min-width="120px">
        <template #default="scope">
          <el-button
            link
            type="primary"
            @click="openForm('update', scope.row.id)"
            v-hasPermi="['animal:epidemic-record:update']"
          >
            编辑
          </el-button>
          <el-button
            link
            type="danger"
            @click="handleDelete(scope.row.id)"
            v-hasPermi="['animal:epidemic-record:delete']"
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

  <!-- 导入对话框 -->
  <el-dialog v-model="upload.open" :title="upload.title" width="400px" append-to-body>
    <el-upload
      ref="uploadRef"
      :limit="1"
      accept=".xlsx, .xls"
      :headers="upload.headers"
      :action="upload.url"
      :disabled="upload.isUploading"
      :on-progress="handleFileUploadProgress"
      :on-success="handleFileSuccess"
      :auto-upload="false"
      drag
    >
      <Icon icon="ep:upload-filled" class="el-icon--upload" />
      <div class="el-upload__text">将文件拖到此处，或 <em>点击上传</em></div>
      <template #tip>
        <div class="el-upload__tip text-center">
          <span>仅允许导入 xls、xlsx 格式文件。</span>
          <el-link
            type="primary"
            :underline="false"
            style="font-size: 12px; vertical-align: baseline"
            @click="importTemplate"
          >
            下载模板
          </el-link>
        </div>
      </template>
    </el-upload>
    <template #footer>
      <div class="dialog-footer">
        <el-button type="primary" @click="submitFileForm">确 定</el-button>
        <el-button @click="upload.open = false">取 消</el-button>
      </div>
    </template>
  </el-dialog>

  <!-- 表单弹窗：添加/修改 -->
  <EpidemicRecordForm ref="formRef" @success="getList" />
</template>

<script setup lang="ts">
import { dateFormatter } from '@/utils/formatTime'
import download from '@/utils/download'
import request from '@/config/axios'
import { config as axiosConfig } from '@/config/axios/config'
import { getAccessToken, getTenantId } from '@/utils/auth'
import { EpidemicRecordApi, EpidemicRecordVO } from '@/api/animal/epidemicrecord'
import { EpidemicStationApi, EpidemicStationVO } from '@/api/animal/epidemicstation'
import EpidemicRecordForm from './EpidemicRecordForm.vue'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'
import { createImageViewer } from '@/components/ImageViewer'

/** 疫源疫病监测记录 列表 */
defineOptions({ name: 'EpidemicRecord' })

const message = useMessage() // 消息弹窗
const { t } = useI18n() // 国际化

const loading = ref(true) // 列表的加载中
const list = ref<EpidemicRecordVO[]>([]) // 列表的数据
const total = ref(0) // 列表的总页数
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  stationId: undefined,
  speciesName: undefined,
  monitorUser: undefined,
  monitorDate: [],
})
const queryFormRef = ref() // 搜索的表单
const exportLoading = ref(false) // 导出的加载中
const showSearch = ref(true)

type TableSize = 'large' | 'default' | 'small'
const tableSize = ref<TableSize>('default')

const multipleSelection = ref<EpidemicRecordVO[]>([])
const stationList = ref<EpidemicStationVO[]>([])

/** 导入参数 */
const upload = reactive({
  open: false,
  title: '',
  isUploading: false,
  headers: { Authorization: 'Bearer ' + getAccessToken(), 'tenant-id': getTenantId() },
  url: axiosConfig.base_url + '/animal/epidemic-record/import'
})
const uploadRef = ref()

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    const data = await EpidemicRecordApi.getEpidemicRecordPage(queryParams)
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
    await EpidemicRecordApi.deleteEpidemicRecord(id)
    message.success(t('common.delSuccess'))
    // 刷新列表
    await getList()
  } catch {}
}

/** 批量删除操作 */
const handleBatchDelete = async () => {
  if (!multipleSelection.value.length) return
  try {
    await message.delConfirm()
    for (const item of multipleSelection.value) {
      if (item.id) await EpidemicRecordApi.deleteEpidemicRecord(item.id)
    }
    message.success('批量删除成功')
    await getList()
  } catch {}
}

/** 导入操作 */
const handleImport = () => {
  upload.title = '疫源疫病记录导入'
  upload.open = true
}

const importTemplate = async () => {
  const res = await request.download({ url: '/animal/epidemic-record/get-import-template' })
  download.excel(res, '疫源疫病记录导入模板.xls')
}

const handleFileUploadProgress = () => { upload.isUploading = true }

const handleFileSuccess = (response: any) => {
  upload.isUploading = false
  let res = response
  if (typeof res === 'string') {
    try { res = JSON.parse(res) } catch (e) {}
  }
  if (!res || res.code !== 0) {
    message.error(res?.msg || '导入失败')
    return
  }
  upload.open = false
  uploadRef.value?.clearFiles()
  message.success(`导入成功`)
  getList()
}

const submitFileForm = () => { uploadRef.value?.submit() }

/** 导出按钮操作 */
const handleExport = async () => {
  try {
    // 导出的二次确认
    await message.exportConfirm()
    // 发起导出
    exportLoading.value = true
    const data = await EpidemicRecordApi.exportEpidemicRecord(queryParams)
    download.excel(data, '疫源疫病监测记录.xls')
  } catch {
  } finally {
    exportLoading.value = false
  }
}

/** 批量导出图片命令处理 */
const handleExportMediaCommand = async (command: string) => {
  try {
    const isSelected = command === 'selected'
    await message.confirm(isSelected ? '确认导出勾选记录的监测图片吗？' : '确认导出符合当前查询条件的所有记录的监测图片吗？')
    
    exportLoading.value = true
    const params = { ...queryParams }
    if (isSelected) {
      params.ids = multipleSelection.value.map(item => item.id).join(',')
    } else {
      params.pageSize = 1000 // 限制最大导出量，防止后端超时
    }
    
    const data = await EpidemicRecordApi.exportMedia(params)
    download.zip(data, '疫源疫病图片.zip')
  } catch {
  } finally {
    exportLoading.value = false
  }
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

/** 初始化 **/
onMounted(async () => {
  getList()
  // 获取站列表
  stationList.value = await EpidemicStationApi.getEpidemicStationList()
})
</script>

<style scoped>
.notes-media-row {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
}

.notes-thumb {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  overflow: hidden;
  border: 1px solid #ebeef5;
  background-color: #f5f7fa;
  cursor: pointer;
  transition: transform 0.2s;
}

.notes-thumb:hover {
  transform: scale(1.1);
  z-index: 10;
}

.notes-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.notes-thumb-video {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #606266;
  color: #fff;
  font-size: 12px;
}

.video-icon {
  font-size: 16px;
}
</style>