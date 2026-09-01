<template>
  <Dialog :title="'导入灌木层监测记录'" v-model="dialogVisible" width="600px">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="120px"
      v-loading="formLoading"
    >

      <el-form-item label="监测Excel文件">
        <el-upload
          ref="uploadRef"
          :action="UPLOAD_URL"
          :headers="uploadHeaders"
          :multiple="false"
          :limit="1"
          :on-exceed="handleExceed"
          :on-success="handleUploadSuccess"
          :on-error="handleUploadError"
          :before-upload="beforeUpload"
          v-model:file-list="fileList"
          :auto-upload="false"
          :data="{ type: 2 }"
          accept=".xlsx,.xls,.csv"
        >
          <el-button type="primary" @click="handleManualUpload">
            <Icon icon="ep:upload" class="mr-5px" /> 选择文件
          </el-button>
          <el-button 
            type="success" 
            @click="handleConfirmUpload" 
            :disabled="fileList.length === 0"
            style="margin-left: 10px;"
          >
            <Icon icon="ep:check" class="mr-5px" /> 开始导入
          </el-button>
          <template #tip>
            <div class="el-upload__tip mt-8px">
              请上传 .xls、.xlsx 或 .csv 格式文件，
              <el-link
                :underline="false"
                type="primary"
                @click="downloadTemplate"
                >点击下载模板</el-link
              >
            </div>
          </template>
        </el-upload>
      </el-form-item>

      <el-form-item label="导入结果">
        <div v-if="importResults.total">
          <el-alert title="导入结果" type="info" :closable="false">
            <div class="my-8px">
              总数：{{ importResults.total }} &nbsp;&nbsp; 成功：
              <span class="text-green-500">{{ importResults.success }}</span>
              &nbsp;&nbsp; 失败：
              <span class="text-red-500">{{ importResults.error }}</span>
            </div>
          </el-alert>
          <el-table
            v-if="importResults.error > 0 && importResults.errorList"
            :data="importResults.errorList"
            size="small"
            max-height="200px"
          >
            <el-table-column label="行号" prop="rowIndex" width="80" />
            <el-table-column label="错误信息" prop="errorMsg" show-overflow-tooltip />
          </el-table>

          <el-alert
            v-if="importResults.warnings && importResults.warnings.length > 0"
            type="warning"
            :closable="false"
            show-icon
            class="mt-8px"
          >
            <template #title>导入提示</template>
            <ul class="text-12px">
              <li v-for="w in importResults.warnings" :key="w">{{ w }}</li>
            </ul>
          </el-alert>
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">关 闭</el-button>
    </template>
  </Dialog>
</template>

<script lang="ts" setup>

import { ref, computed } from 'vue'
import type { UploadFile } from 'element-plus'
import { useMessage } from '@/hooks/web/useMessage'
import { getAccessToken, getTenantId } from '@/utils/auth'
import { config as axiosConfig } from '@/config/axios/config'

// Define interfaces for type safety
interface FormData {
  // Empty for now, can be extended later
}

interface ImportResult {
  total: number
  success: number
  error: number
  errorList: ErrorItem[]
  warnings?: string[]
}

interface ErrorItem {
  rowIndex: number
  errorMsg: string
}

interface ImportStats {
  siteCount?: number
  quadratCount?: number
  speciesCount?: number
}

interface ImportResponse {
  code?: number
  msg?: string
  data?: {
    // 兼容旧结构
    total?: number
    createCount?: number
    errorCount?: number
    errorList?: ErrorItem[]
    // 兼容新结构（与 PlantBatchImport 一致）
    stats?: ImportStats
    warnings?: string[]
  }
}

defineOptions({ name: 'ShrubMonitorImport' })

const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗的是否展示
const formLoading = ref(false) // 表单的加载中
const formRef = ref() // 表单 Ref
const uploadRef = ref() // 上传 Ref
const fileList = ref([]) // 上传的文件列表

// 导入相关变量
const UPLOAD_URL = `${axiosConfig.base_url}/plant/monitor-record/import-excel` // 统一上传地址（支持 Excel/CSV）

// 上传请求头
const uploadHeaders = computed(() => ({
  Authorization: 'Bearer ' + getAccessToken(),
  'tenant-id': String(getTenantId() ?? '')
}))

// 表单数据
const formData = ref<FormData>({})

// 表单校验规则
const formRules = {}

// 导入结果
const importResults = ref<ImportResult>({
  total: 0,
  success: 0,
  error: 0,
  errorList: [],
  warnings: []
})

// 初始化表单数据
const initFormData = () => {
  formData.value = {}
  fileList.value = []
  importResults.value = {
    total: 0,
    success: 0,
    error: 0,
    errorList: []
  }
}

// 下载模板 - 统一模板下载（带鉴权与租户头）
const downloadTemplate = async () => {
  try {
    const resp = await fetch(`/admin-api/plant/monitor-record/download-template?type=2`, {
      method: 'GET',
      headers: {
        'Authorization': 'Bearer ' + getAccessToken(),
        'tenant-id': String(getTenantId() ?? '')
      }
    })
    if (!resp.ok) throw new Error(`下载失败: ${resp.statusText}`)
    const blob = await resp.blob()
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = '灌木层_监测记录导入模板.xlsx'
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    window.URL.revokeObjectURL(url)
    message.success('导入模板下载成功')
  } catch (e:any) {
    message.error(e?.message || '模板下载失败')
  }
}

// 限制用户上传文件数量
const handleExceed = () => {
  message.warning('最多只能上传一个文件')
}

// 上传前的校验
const beforeUpload = (file: File) => {
  // 校验文件类型 - 支持Excel和CSV格式
  const isExcel = file.type === 'application/vnd.ms-excel' || 
                 file.type === 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
  const isCSV = file.type === 'text/csv' || file.name.toLowerCase().endsWith('.csv')
  
  if (!isExcel && !isCSV) {
    message.error('只能上传 .xls、.xlsx 或 .csv 格式的文件!')
    return false
  }
  
  // 校验文件大小（小于 10MB）
  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    message.error('文件大小不能超过 10MB!')
    return false
  }
  
  return true
}

// 上传成功的回调
const handleUploadSuccess = (response: ImportResponse, _uploadFile: UploadFile) => {
  const code = response && typeof response === 'object' ? response.code : undefined
  const ok = code === 200 || code === 0
  if (!ok) {
    message.error(response.msg || '导入失败')
    return
  }

  const data = response.data || {}
  const stats: ImportStats = data.stats || {}

  // 优先使用新的 stats.speciesCount 作为总数与成功数；兼容旧结构的 total/createCount
  const total = (stats.speciesCount != null ? stats.speciesCount : data.total) || 0
  const successCount = (data.createCount != null ? data.createCount : total) || 0
  const errorCount = data.errorCount || 0
  const errorList = data.errorList || []
  const warnings = data.warnings || []

  // 更新导入结果
  importResults.value = {
    total,
    success: successCount,
    error: errorCount,
    errorList,
    warnings
  }
  
  if (importResults.value.error === 0) {
    message.success(`成功导入 ${importResults.value.success} 条数据`)
    // 通知父组件刷新
    emit('success')
  } else {
    message.warning(`成功导入 ${importResults.value.success} 条数据，失败 ${importResults.value.error} 条`)
  }
}

// 上传失败的回调
const handleUploadError = () => {
  message.error('导入失败，请稍后重试')
}

// 手动上传文件
const handleManualUpload = () => {
  // 触发文件选择
  const input = uploadRef.value?.$el.querySelector('input[type="file"]')
  if (input) {
    input.click()
  }
}

// 确认开始导入
const handleConfirmUpload = () => {
  if (fileList.value.length === 0) {
    message.warning('请先选择要导入的文件')
    return
  }
  
  // 手动触发上传
  uploadRef.value.submit()
}

// 打开弹窗
const open = () => {
  dialogVisible.value = true
  initFormData()
}

const emit = defineEmits(['success'])
defineExpose({ open }) // 提供 open 方法
</script>
