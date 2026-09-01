<template>
  <div class="epidemic-monitor-page">
    <!-- Station Search Panel -->
    <SearchPanel
      v-model:visible="showStationSearch"
    >
      <el-form
        :model="stationQuery"
        ref="stationFormRef"
        :inline="true"
        label-width="96px"
      >
        <el-form-item label="监测站名称" prop="stationName">
          <el-input v-model="stationQuery.stationName" placeholder="请输入监测站名称" clearable class="!w-240px" @keyup.enter="handleStationQuery" />
        </el-form-item>
        <el-form-item label="监测站级别" prop="stationLevel">
          <el-input v-model="stationQuery.stationLevel" placeholder="请输入级别" clearable class="!w-160px" @keyup.enter="handleStationQuery" />
        </el-form-item>
        <el-form-item label="负责人" prop="principal">
          <el-input v-model="stationQuery.principal" placeholder="请输入负责人" clearable class="!w-160px" @keyup.enter="handleStationQuery" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleStationQuery"><Icon icon="ep:search" class="mr-5px" /> 搜索</el-button>
          <el-button @click="resetStationQuery"><Icon icon="ep:refresh" class="mr-5px" /> 重置</el-button>
        </el-form-item>
      </el-form>
    </SearchPanel>

    <ContentWrap>
      <div class="section-title">
        <span>监测站台账</span>
        <el-tag v-if="selectedStation" type="success" class="ml-10px">当前选中：{{ selectedStation.stationName }}</el-tag>
        <el-tag v-else type="info" class="ml-10px">点击行以查看该站监测记录</el-tag>
      </div>
      <ListTableToolbar
        title="监测站列表"
        :total="stationTotal"
        v-model="stationTableSize"
        @refresh="getStationList"
      >
        <template #actions>
          <el-button
            type="primary"
            plain
            @click="openStationForm('create')"
            v-hasPermi="['animal:epidemic-station:create']"
          >
            <Icon icon="ep:plus" class="mr-5px" /> 新增
          </el-button>
          <el-button
            type="info"
            plain
            @click="handleStationImport"
            v-hasPermi="['animal:epidemic-station:create']"
          >
            <Icon icon="ep:upload" class="mr-5px" /> 导入
          </el-button>
          <el-button
            type="danger"
            plain
            @click="handleStationBatchDelete"
            :disabled="!stationSelection.length"
            v-hasPermi="['animal:epidemic-station:delete']"
          >
            <Icon icon="ep:delete" class="mr-5px" /> 批量删除
          </el-button>
          <el-button
            type="success"
            plain
            @click="handleStationExport"
            v-hasPermi="['animal:epidemic-station:export']"
          >
            <Icon icon="ep:download" class="mr-5px" /> 导出
          </el-button>
        </template>
      </ListTableToolbar>
      <el-table
        v-loading="stationLoading"
        :data="stationList"
        :stripe="true"
        :show-overflow-tooltip="true"
        :size="stationTableSize"
        :highlight-current-row="true"
        @current-change="handleStationSelect"
        @selection-change="(v) => stationSelection = v"
      >
        <el-table-column type="selection" width="45" align="center" />
        <el-table-column label="监测站名称" align="center" prop="stationName" min-width="160" />
        <el-table-column label="级别" align="center" prop="stationLevel" width="100" />
        <el-table-column label="负责人" align="center" prop="principal" width="100" />
        <el-table-column label="联系电话" align="center" prop="contactPhone" width="130" />
        <el-table-column label="备注" align="center" prop="notes" min-width="140" />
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
        <el-table-column label="创建时间" align="center" prop="createTime" :formatter="dateFormatter" width="160" />
        <el-table-column label="操作" align="center" width="120" fixed="right">
          <template #default="scope">
            <el-button link type="primary" @click.stop="openStationForm('update', scope.row.id)" v-hasPermi="['animal:epidemic-station:update']">编辑</el-button>
            <el-button link type="danger" @click.stop="handleStationDelete(scope.row.id)" v-hasPermi="['animal:epidemic-station:delete']">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <Pagination :total="stationTotal" v-model:page="stationQuery.pageNo" v-model:limit="stationQuery.pageSize" @pagination="getStationList" />
    </ContentWrap>

    <!-- Record section shown only when a station is selected -->
    <el-collapse-transition>
      <div v-if="selectedStation">
        <SearchPanel
          v-model:visible="showRecordSearch"
        >
          <el-form
            :model="recordQuery"
            ref="recordFormRef"
            :inline="true"
            label-width="96px"
          >
            <el-form-item label="物种名称" prop="speciesName">
              <el-input v-model="recordQuery.speciesName" placeholder="请输入物种名称" clearable class="!w-240px" @keyup.enter="handleRecordQuery" />
            </el-form-item>
            <el-form-item label="监测人" prop="monitorUser">
              <el-input v-model="recordQuery.monitorUser" placeholder="请输入监测人" clearable class="!w-160px" @keyup.enter="handleRecordQuery" />
            </el-form-item>
            <el-form-item label="日期" prop="monitorDate">
              <el-date-picker
                v-model="recordQuery.monitorDate"
                value-format="YYYY-MM-DD HH:mm:ss"
                type="daterange"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                :default-time="[new Date('1 00:00:00'), new Date('1 23:59:59')]"
                class="!w-220px"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleRecordQuery"><Icon icon="ep:search" class="mr-5px" /> 搜索</el-button>
              <el-button @click="resetRecordQuery"><Icon icon="ep:refresh" class="mr-5px" /> 重置</el-button>
            </el-form-item>
          </el-form>
        </SearchPanel>

        <ContentWrap>
          <div class="section-title">
            <span>{{ selectedStation.stationName }} - 监测记录</span>
          </div>
          <ListTableToolbar
            title="监测记录列表"
            :total="recordTotal"
            v-model="recordTableSize"
            @refresh="getRecordList"
          >
            <template #actions>
              <el-button
                type="primary"
                plain
                @click="openRecordForm('create')"
                v-hasPermi="['animal:epidemic-record:create']"
              >
                <Icon icon="ep:plus" class="mr-5px" /> 新增记录
              </el-button>
              <el-button
                type="info"
                plain
                @click="handleRecordImport"
                v-hasPermi="['animal:epidemic-record:create']"
              >
                <Icon icon="ep:upload" class="mr-5px" /> 导入记录
              </el-button>
              <el-button
                type="danger"
                plain
                @click="handleRecordBatchDelete"
                :disabled="!recordSelection.length"
                v-hasPermi="['animal:epidemic-record:delete']"
              >
                <Icon icon="ep:delete" class="mr-5px" /> 批量删除
              </el-button>
              <el-button
                type="success"
                plain
                @click="handleRecordExport"
                v-hasPermi="['animal:epidemic-record:export']"
              >
                <Icon icon="ep:download" class="mr-5px" /> 导出记录
              </el-button>
            </template>
          </ListTableToolbar>
          <el-table
            v-loading="recordLoading"
            :data="recordList"
            :stripe="true"
            :show-overflow-tooltip="true"
            :size="recordTableSize"
            @selection-change="(v) => recordSelection = v"
          >
            <el-table-column type="selection" width="45" align="center" />
            <el-table-column label="日期" align="center" prop="monitorDate" :formatter="dateFormatter2" width="120" />
            <el-table-column label="物种名称" align="center" prop="speciesName" min-width="130" />
            <el-table-column label="种群数量" align="center" prop="populationCount" width="90" />
            <el-table-column label="经度" align="center" prop="longitude" width="110" />
            <el-table-column label="纬度" align="center" prop="latitude" width="110" />
            <el-table-column label="生态特征" align="center" prop="ecoFeatures" min-width="140" />
            <el-table-column label="监测人" align="center" prop="monitorUser" width="100" />
            <el-table-column label="巡护路线" align="center" prop="patrolRoute" min-width="150" />
            <el-table-column label="备注" align="center" prop="notes" min-width="120" />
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
            <el-table-column label="操作" align="center" width="120" fixed="right">
              <template #default="scope">
                <el-button link type="primary" @click="openRecordForm('update', scope.row.id)" v-hasPermi="['animal:epidemic-record:update']">编辑</el-button>
                <el-button link type="danger" @click="handleRecordDelete(scope.row.id)" v-hasPermi="['animal:epidemic-record:delete']">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <Pagination :total="recordTotal" v-model:page="recordQuery.pageNo" v-model:limit="recordQuery.pageSize" @pagination="getRecordList" />
        </ContentWrap>
      </div>
    </el-collapse-transition>

    <!-- 导入对话框 (Station) -->
    <el-dialog v-model="stationUpload.open" :title="stationUpload.title" width="400px" append-to-body>
      <el-upload
        ref="stationUploadRef"
        :limit="1"
        accept=".xlsx, .xls"
        :headers="stationUpload.headers"
        :action="stationUpload.url"
        :disabled="stationUpload.isUploading"
        :on-progress="() => { stationUpload.isUploading = true }"
        :on-success="handleStationFileSuccess"
        :auto-upload="false"
        drag
      >
        <Icon icon="ep:upload-filled" class="el-icon--upload" />
        <div class="el-upload__text">将文件拖到此处，或 <em>点击上传</em></div>
        <template #tip>
          <div class="el-upload__tip text-center">
            <span>仅允许导入 xls、xlsx 格式文件。</span>
            <el-link type="primary" :underline="false" style="font-size: 12px; vertical-align: baseline" @click="importStationTemplate">下载模板</el-link>
          </div>
        </template>
      </el-upload>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="() => stationUploadRef?.submit()">确 定</el-button>
          <el-button @click="stationUpload.open = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 导入对话框 (Record) -->
    <el-dialog v-model="recordUpload.open" :title="recordUpload.title" width="400px" append-to-body>
      <el-upload
        ref="recordUploadRef"
        :limit="1"
        accept=".xlsx, .xls"
        :headers="recordUpload.headers"
        :action="recordUpload.url"
        :disabled="recordUpload.isUploading"
        :on-progress="() => { recordUpload.isUploading = true }"
        :on-success="handleRecordFileSuccess"
        :auto-upload="false"
        drag
      >
        <Icon icon="ep:upload-filled" class="el-icon--upload" />
        <div class="el-upload__text">将文件拖到此处，或 <em>点击上传</em></div>
        <template #tip>
          <div class="el-upload__tip text-center">
            <span>仅允许导入 xls、xlsx 格式文件。</span>
            <el-link type="primary" :underline="false" style="font-size: 12px; vertical-align: baseline" @click="importRecordTemplate">下载模板</el-link>
          </div>
        </template>
      </el-upload>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="() => recordUploadRef?.submit()">确 定</el-button>
          <el-button @click="recordUpload.open = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- Dialogs -->
    <EpidemicStationForm ref="stationFormRef2" @success="getStationList" />
    <EpidemicRecordForm ref="recordFormRef2" :stationId="selectedStation ? selectedStation.id : undefined" @success="getRecordList" />
  </div>
</template>

<script setup lang="ts">
import { dateFormatter, dateFormatter2 } from '@/utils/formatTime'
import download from '@/utils/download'
import request from '@/config/axios'
import { config as axiosConfig } from '@/config/axios/config'
import { getAccessToken, getTenantId } from '@/utils/auth'
import { EpidemicStationApi, EpidemicStationVO } from '@/api/animal/epidemicstation'
import { EpidemicRecordApi, EpidemicRecordVO } from '@/api/animal/epidemicrecord'
import EpidemicStationForm from './EpidemicStationForm.vue'
import EpidemicRecordForm from '../epidemic-record/EpidemicRecordForm.vue'
import SearchPanel from '@/components/ListPage/SearchPanel.vue'
import ListTableToolbar from '@/components/ListPage/ListTableToolbar.vue'
import { createImageViewer } from '@/components/ImageViewer'

defineOptions({ name: 'EpidemicMonitor' })

const message = useMessage()
const { t } = useI18n()

// ===== Station =====
const stationLoading = ref(true)
const stationList = ref<EpidemicStationVO[]>([])
const stationTotal = ref(0)
const showStationSearch = ref(true)
const stationTableSize = ref('default')
const stationSelection = ref<EpidemicStationVO[]>([])
const selectedStation = ref<EpidemicStationVO | null>(null)
const stationFormRef = ref()
const stationFormRef2 = ref()
const stationQuery = reactive({
  pageNo: 1,
  pageSize: 10,
  stationName: undefined,
  stationLevel: undefined,
  principal: undefined,
})

const stationUpload = reactive({
  open: false,
  title: '',
  isUploading: false,
  headers: { Authorization: 'Bearer ' + getAccessToken(), 'tenant-id': getTenantId() },
  url: axiosConfig.base_url + '/animal/epidemic-station/import'
})
const stationUploadRef = ref()

const getStationList = async () => {
  stationLoading.value = true
  try {
    const data = await EpidemicStationApi.getEpidemicStationPage(stationQuery)
    stationList.value = data.list
    stationTotal.value = data.total
  } finally {
    stationLoading.value = false
  }
}

const handleStationQuery = () => { stationQuery.pageNo = 1; getStationList() }
const resetStationQuery = () => { stationFormRef.value?.resetFields(); handleStationQuery() }
const openStationForm = (type: string, id?: number) => stationFormRef2.value.open(type, id)

const handleStationSelect = (row: EpidemicStationVO | null) => {
  selectedStation.value = row
  if (row) {
    recordQuery.stationId = row.id
    recordQuery.pageNo = 1
    getRecordList()
  }
}

const handleStationDelete = async (id: number) => {
  try {
    await message.delConfirm()
    await EpidemicStationApi.deleteEpidemicStation(id)
    message.success(t('common.delSuccess'))
    if (selectedStation.value?.id === id) selectedStation.value = null
    await getStationList()
  } catch {}
}

const handleStationBatchDelete = async () => {
  if (!stationSelection.value.length) return
  try {
    await message.delConfirm()
    for (const item of stationSelection.value) {
      if (item.id) await EpidemicStationApi.deleteEpidemicStation(item.id)
      if (selectedStation.value?.id === item.id) selectedStation.value = null
    }
    message.success('批量删除成功')
    await getStationList()
  } catch {}
}

const handleStationImport = () => {
  stationUpload.title = '疫源疫病监测站导入'
  stationUpload.open = true
}

const importStationTemplate = async () => {
  const res = await request.download({ url: '/animal/epidemic-station/get-import-template' })
  download.excel(res, '疫源疫病监测站导入模板.xls')
}

const handleStationFileSuccess = (response: any) => {
  stationUpload.isUploading = false
  let res = response
  if (typeof res === 'string') {
    try { res = JSON.parse(res) } catch (e) {}
  }
  if (!res || res.code !== 0) {
    message.error(res?.msg || '导入失败')
    return
  }
  stationUpload.open = false
  stationUploadRef.value?.clearFiles()
  message.success(`导入成功`)
  getStationList()
}

const handleStationExport = async () => {
  try {
    await message.exportConfirm()
    const data = await EpidemicStationApi.exportEpidemicStation(stationQuery)
    download.excel(data, '监测站信息.xls')
  } catch {}
}

// ===== Record =====
const recordLoading = ref(false)
const recordList = ref<EpidemicRecordVO[]>([])
const recordTotal = ref(0)
const showRecordSearch = ref(true)
const recordTableSize = ref('default')
const recordSelection = ref<EpidemicRecordVO[]>([])
const recordFormRef = ref()
const recordFormRef2 = ref()
const recordQuery = reactive({
  pageNo: 1,
  pageSize: 10,
  stationId: undefined as number | undefined,
  speciesName: undefined,
  monitorUser: undefined,
  monitorDate: [] as string[],
})

const recordUpload = reactive({
  open: false,
  title: '',
  isUploading: false,
  headers: { Authorization: 'Bearer ' + getAccessToken(), 'tenant-id': getTenantId() },
  url: axiosConfig.base_url + '/animal/epidemic-record/import'
})
const recordUploadRef = ref()

const getRecordList = async () => {
  if (!selectedStation.value) return
  recordLoading.value = true
  try {
    const data = await EpidemicRecordApi.getEpidemicRecordPage(recordQuery)
    recordList.value = data.list
    recordTotal.value = data.total
  } finally {
    recordLoading.value = false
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

const handleRecordQuery = () => { recordQuery.pageNo = 1; getRecordList() }
const resetRecordQuery = () => { recordFormRef.value?.resetFields(); handleRecordQuery() }
const openRecordForm = (type: string, id?: number) => recordFormRef2.value.open(type, id)

const handleRecordDelete = async (id: number) => {
  try {
    await message.delConfirm()
    await EpidemicRecordApi.deleteEpidemicRecord(id)
    message.success(t('common.delSuccess'))
    await getRecordList()
  } catch {}
}

const handleRecordBatchDelete = async () => {
  if (!recordSelection.value.length) return
  try {
    await message.delConfirm()
    for (const item of recordSelection.value) {
      if (item.id) await EpidemicRecordApi.deleteEpidemicRecord(item.id)
    }
    message.success('批量删除成功')
    await getRecordList()
  } catch {}
}

const handleRecordImport = () => {
  recordUpload.title = '疫源疫病记录导入'
  recordUpload.open = true
}

const importRecordTemplate = async () => {
  const res = await request.download({ url: '/animal/epidemic-record/get-import-template' })
  download.excel(res, '疫源疫病记录导入模板.xls')
}

const handleRecordFileSuccess = (response: any) => {
  recordUpload.isUploading = false
  let res = response
  if (typeof res === 'string') {
    try { res = JSON.parse(res) } catch (e) {}
  }
  if (!res || res.code !== 0) {
    message.error(res?.msg || '导入失败')
    return
  }
  recordUpload.open = false
  recordUploadRef.value?.clearFiles()
  message.success(`导入成功`)
  getRecordList()
}

const handleRecordExport = async () => {
  try {
    await message.exportConfirm()
    const data = await EpidemicRecordApi.exportEpidemicRecord(recordQuery)
    download.excel(data, '监测记录.xls')
  } catch {}
}

onMounted(() => getStationList())
</script>

<style scoped>
.epidemic-monitor-page {
  display: flex;
  flex-direction: column;
  gap: 0;
}
.section-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 12px;
}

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
