<template>
  <ContentWrap>
    <!-- 搜索工作栏 -->
    <SearchPanel v-model:visible="showSearch">
      <el-form :model="queryParams" ref="queryFormRef" :inline="true" label-width="80px">
        <el-form-item label="地点" prop="location">
          <el-input v-model="queryParams.location" placeholder="请输入地点" clearable @keyup.enter="handleQuery" class="!w-240px" />
        </el-form-item>
        <el-form-item label="监测年度" prop="monitorYear">
          <el-input-number v-model="queryParams.monitorYear" placeholder="监测年度" clearable class="!w-240px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery"><Icon icon="ep:search" class="mr-5px" /> 搜索</el-button>
          <el-button @click="resetQuery"><Icon icon="ep:refresh" class="mr-5px" /> 重置</el-button>
        </el-form-item>
      </el-form>
    </SearchPanel>

    <!-- 列表工具栏 -->
    <ListTableToolbar title="鸟巢监测列表" :total="total" v-model="tableSize" @refresh="getList">
      <template #actions>
        <el-button type="primary" plain @click="openForm('create')" v-hasPermi="['animal:bird-nest:create']">
          <Icon icon="ep:plus" class="mr-5px" /> 新增
        </el-button>
        <el-button type="info" plain @click="handleImport" v-hasPermi="['animal:bird-nest:create']">
          <Icon icon="ep:upload" class="mr-5px" /> 导入
        </el-button>
        <el-button type="danger" plain @click="handleBatchDelete" :disabled="!multipleSelection.length" v-hasPermi="['animal:bird-nest:delete']">
          <Icon icon="ep:delete" class="mr-5px" /> 批量删除
        </el-button>
        <el-button type="success" plain @click="handleExport" v-hasPermi="['animal:bird-nest:export']">
          <Icon icon="ep:download" class="mr-5px" /> 导出
        </el-button>
        <!-- 批量导出图片 -->
        <el-dropdown @command="handleExportMediaCommand" v-hasPermi="['animal:bird-nest:export']">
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
      show-summary
      :summary-method="getSummaries"
      @selection-change="(v) => multipleSelection = v"
    >
      <el-table-column type="selection" width="45" align="center" fixed="left" />
      <el-table-column label="地点" align="center" prop="location" fixed="left" min-width="100" />
      <el-table-column label="监测年度" align="center" prop="monitorYear" width="100" />
      <el-table-column label="总巢数" align="center" prop="totalNests" />
      <el-table-column label="营巢数" align="center" prop="activeNests" />
      <el-table-column label="营巢率" align="center" prop="nestingRate">
        <template #default="scope">
          <span>{{ scope.row.nestingRate }}%</span>
        </template>
      </el-table-column>
      <el-table-column label="幼鸟数" align="center" prop="chickCount" />
      <el-table-column label="巢均幼鸟" align="center" prop="avgChicksPerNest" />
      <el-table-column label="冬季补充" align="center" prop="winterSupplement" />
      <el-table-column label="冬季营巢" align="center" prop="winterActiveNests" />
      <el-table-column label="总巢数(累计)" align="center" prop="totalCumulativeNests" />
      <el-table-column label="总营巢(累计)" align="center" prop="totalCumulativeActive" />
      <el-table-column label="总营巢率" align="center" prop="totalNestingRate">
        <template #default="scope">
          <span>{{ scope.row.totalNestingRate }}%</span>
        </template>
      </el-table-column>
      <el-table-column label="备注/附件" align="center" min-width="150">
        <template #default="scope">
          <div class="flex flex-col gap-1 items-center">
             <div v-if="scope.row.attachmentUrls && scope.row.attachmentUrls.length" class="notes-media-row justify-center">
                <div v-for="(url, idx) in scope.row.attachmentUrls" :key="idx" class="notes-thumb" @click.stop="handlePreviewMedia(url)">
                  <img v-if="!isVideoUrl(url)" :src="url" alt="预览" />
                  <div v-else class="notes-thumb-video">
                    <span class="video-icon">▶</span>
                  </div>
                </div>
              </div>
              <div v-if="scope.row.notes" class="text-xs text-gray-500">{{ scope.row.notes }}</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="120" fixed="right">
        <template #default="scope">
          <el-button link type="primary" @click="openForm('update', scope.row.id)" v-hasPermi="['animal:bird-nest:update']">编辑</el-button>
          <el-button link type="danger" @click="handleDelete(scope.row.id)" v-hasPermi="['animal:bird-nest:delete']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <Pagination :total="total" v-model:page="queryParams.pageNo" v-model:limit="queryParams.pageSize" @pagination="getList" />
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
          <el-link type="primary" :underline="false" style="font-size: 12px; vertical-align: baseline" @click="importTemplate">下载模板</el-link>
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

  <!-- 表单弹窗 -->
  <BirdNestForm ref="formRef" @success="getList" />
</template>

<script setup lang="ts">
import download from '@/utils/download'
import { config as axiosConfig } from '@/config/axios/config'
import { getAccessToken, getTenantId } from '@/utils/auth'
import { BirdNestApi, BirdNestVO } from '@/api/animal/birdnest'
import BirdNestForm from './BirdNestForm.vue'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'
import { createImageViewer } from '@/components/ImageViewer'

/** 鸟巢监测统计 列表 */
defineOptions({ name: 'BirdNest' })

const message = useMessage()
const { t } = useI18n()

const loading = ref(true)
const list = ref<BirdNestVO[]>([])
const total = ref(0)
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  location: undefined,
  monitorYear: undefined,
})
const queryFormRef = ref()
const showSearch = ref(true)
const tableSize = ref('default')
const multipleSelection = ref<BirdNestVO[]>([])

/** 导入参数 */
const upload = reactive({
  open: false,
  title: '',
  isUploading: false,
  headers: { Authorization: 'Bearer ' + getAccessToken(), 'tenant-id': getTenantId() },
  url: axiosConfig.base_url + '/animal/bird-nest/import'
})
const uploadRef = ref()

/** 查询列表 */
const getList = async () => {
  loading.value = true
  try {
    const data = await BirdNestApi.getBirdNestPage(queryParams)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

/** 合计计算方法 */
const getSummaries = (param: any) => {
  const { columns, data } = param
  const sums: string[] = []
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = '总计'
      return
    }
    
    const property = column.property
    const values = data.map(item => Number(item[property]))
    
    // 需要求和的字段
    const sumFields = ['totalNests', 'activeNests', 'chickCount', 'winterSupplement', 'winterActiveNests', 'totalCumulativeNests', 'totalCumulativeActive']
    
    if (sumFields.includes(property)) {
      if (!values.every(value => isNaN(value))) {
        sums[index] = values.reduce((prev, curr) => {
          const value = Number(curr)
          if (!isNaN(value)) {
            return prev + curr
          } else {
            return prev
          }
        }, 0).toString()
      } else {
        sums[index] = 'N/A'
      }
    } else if (property === 'nestingRate') {
      // 营巢率合计 = 总营巢 / 总巢数
      const totalNests = data.reduce((p, c) => p + (Number(c.totalNests) || 0), 0)
      const activeNests = data.reduce((p, c) => p + (Number(c.activeNests) || 0), 0)
      sums[index] = totalNests > 0 ? ((activeNests / totalNests) * 100).toFixed(2) + '%' : '0.00%'
    } else if (property === 'avgChicksPerNest') {
      // 巢均幼鸟合计 = 总幼鸟 / 总营巢
      const activeNests = data.reduce((p, c) => p + (Number(c.activeNests) || 0), 0)
      const chickCount = data.reduce((p, c) => p + (Number(c.chickCount) || 0), 0)
      sums[index] = activeNests > 0 ? (chickCount / activeNests).toFixed(1) : '0.0'
    } else if (property === 'totalNestingRate') {
      // 总营巢率合计 = 总累计营巢 / 总累计巢数
      const cumuNests = data.reduce((p, c) => p + (Number(c.totalCumulativeNests) || 0), 0)
      const cumuActive = data.reduce((p, c) => p + (Number(c.totalCumulativeActive) || 0), 0)
      sums[index] = cumuNests > 0 ? ((cumuActive / cumuNests) * 100).toFixed(2) + '%' : '0.00%'
    } else {
      sums[index] = ''
    }
  })
  return sums
}

const handleQuery = () => {
  queryParams.pageNo = 1
  getList()
}

const resetQuery = () => {
  queryFormRef.value.resetFields()
  handleQuery()
}

const formRef = ref()
const openForm = (type: string, id?: number) => {
  formRef.value.open(type, id)
}

const handleDelete = async (id: number) => {
  try {
    await message.delConfirm()
    await BirdNestApi.deleteBirdNest(id)
    message.success(t('common.delSuccess'))
    await getList()
  } catch {}
}

const handleBatchDelete = async () => {
  if (!multipleSelection.value.length) return
  try {
    await message.delConfirm()
    for (const item of multipleSelection.value) {
      if (item.id) await BirdNestApi.deleteBirdNest(item.id)
    }
    message.success('批量删除成功')
    await getList()
  } catch {}
}

const handleImport = () => {
  upload.title = '鸟巢统计导入'
  upload.open = true
}

const importTemplate = async () => {
  const data = await BirdNestApi.importTemplate()
  download.excel(data, '鸟巢监测统计导入模板.xls')
}

const handleFileUploadProgress = () => { upload.isUploading = true }

const handleFileSuccess = (response: any) => {
  upload.isUploading = false
  if (response.code !== 0) {
    message.error(response.msg || '导入失败')
    return
  }
  upload.open = false
  uploadRef.value?.clearFiles()
  message.success('导入成功')
  getList()
}

const submitFileForm = () => { uploadRef.value?.submit() }

const handleExport = async () => {
  try {
    // 导出的二次确认
    await message.exportConfirm()
    // 发起导出
    exportLoading.value = true
    const data = await BirdNestApi.exportBirdNest(queryParams)
    download.excel(data, '鸟巢监测统计.xls')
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
    
    const data = await BirdNestApi.exportMedia(params)
    download.zip(data, '鸟巢监测图片.zip')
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

onMounted(() => getList())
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
