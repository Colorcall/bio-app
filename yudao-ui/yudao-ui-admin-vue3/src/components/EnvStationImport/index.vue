<template>
  <el-dialog
    v-model="dialogVisible"
    :title="'环境监测站点批量导入'"
    width="760px"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    :center="true"
  >
    <div class="import-container">
      <div class="import-steps">
        <div
          v-for="(step, index) in stepList"
          :key="step.key"
          class="step-item"
          :class="{ 'is-active': index === currentStep, 'is-finished': index < currentStep }"
        >
          <div class="step-top">
            <div class="step-circle"><span class="step-index">{{ index + 1 }}</span></div>
            <div v-if="index < stepList.length - 1" class="step-connector"></div>
          </div>
          <div class="step-text"><div class="step-title">{{ step.title }}</div></div>
        </div>
      </div>

      <div v-if="currentStep === 0" class="step-content">
        <el-card shadow="never">
          <template #header>导入说明</template>
          <div class="template-description">
            <p>必填项：站点名称、监测类型、状态。</p>
            <p>监测类型仅允许填写：水质监测、水文监测、气象监测。</p>
          </div>
        </el-card>
        <div class="template-actions">
          <el-button type="primary" size="large" :loading="downloadLoading" @click="downloadTemplate">
            下载导入模板
          </el-button>
        </div>
      </div>

      <div v-if="currentStep === 1" class="step-content">
        <el-upload
          ref="uploadRef"
          :action="uploadAction"
          :headers="uploadHeaders"
          :data="uploadData"
          :on-success="handleUploadSuccess"
          :on-error="handleUploadError"
          :before-upload="beforeUpload"
          :file-list="fileList"
          :limit="1"
          :on-exceed="handleExceed"
          drag
          accept=".xlsx,.xls"
          class="upload-dragger"
        >
          <div class="upload-content">
            <Icon icon="ep:upload-filled" class="upload-icon" />
            <div class="upload-text">
              <p class="upload-title">将Excel文件拖拽到此处，或点击上传</p>
              <p class="upload-hint">支持 .xlsx / .xls，大小 ≤ 10MB</p>
            </div>
          </div>
        </el-upload>

        <div v-if="uploadProgress > 0" class="upload-progress">
          <el-progress :percentage="uploadProgress" :status="uploadStatus" :stroke-width="8" />
          <p class="progress-text">{{ uploadProgressText }}</p>
        </div>

        <div v-if="errorMessage" class="error-info">
          <el-alert :title="errorMessage" type="error" :closable="false" show-icon />
        </div>
      </div>

      <div v-if="currentStep === 2" class="step-content">
        <el-card shadow="hover">
          <el-result :icon="importResult.success ? 'success' : 'error'" :title="importResult.title" :sub-title="importResult.subtitle">
            <template #extra>
              <div class="result-details" v-if="importResult.success">
                <el-statistic title="新建" :value="importResult.createCount" suffix="条" />
                <el-statistic title="更新" :value="importResult.updateCount" suffix="条" />
                <el-statistic title="失败" :value="importResult.failureCount" suffix="条" />
                <div v-if="importResult.warnings && importResult.warnings.length" class="warning-list">
                  <h4>提示</h4>
                  <ul>
                    <li v-for="w in importResult.warnings" :key="w">{{ w }}</li>
                  </ul>
                </div>
              </div>
            </template>
          </el-result>
        </el-card>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button v-if="currentStep > 0 && currentStep < 2" @click="prevStep">上一步</el-button>
        <el-button v-if="currentStep < 1" type="primary" @click="nextStep">下一步</el-button>
        <el-button v-if="currentStep === 2" type="primary" @click="closeDialog">完成</el-button>
        <el-button @click="closeDialog">{{ currentStep === 2 ? '关闭' : '取消' }}</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getAccessToken, getTenantId } from '@/utils/auth'
import request from '@/config/axios'
import { config as axiosConfig } from '@/config/axios/config'

interface ImportResp {
  createCount: number
  updateCount: number
  failureCount: number
  warnings?: string[]
}

const emit = defineEmits<{ (e: 'success'): void; (e: 'close'): void }>()

const dialogVisible = ref(false)
const currentStep = ref(0)
const downloadLoading = ref(false)

const uploadRef = ref()
const fileList = ref<any[]>([])
const uploadProgress = ref(0)
const uploadStatus = ref<'success' | 'exception' | 'warning' | ''>('')
const uploadProgressText = ref('')
const errorMessage = ref('')

const importResult = ref({
  success: false,
  title: '',
  subtitle: '',
  createCount: 0,
  updateCount: 0,
  failureCount: 0,
  warnings: [] as string[]
})

const stepList = [
  { key: 0, title: '下载模板' },
  { key: 1, title: '上传文件' },
  { key: 2, title: '导入完成' }
]

const uploadAction = computed(() => `${axiosConfig.base_url}/env/station/import-excel?updateSupport=true`)
const uploadHeaders = computed(() => ({
  Authorization: `Bearer ${getAccessToken()}`,
  'tenant-id': String(getTenantId() ?? '')
}))
const uploadData = computed(() => ({}))

watch(dialogVisible, (v) => {
  if (v) resetDialog(); else emit('close')
})

const open = () => { dialogVisible.value = true }
const closeDialog = () => {
  dialogVisible.value = false
  if (currentStep.value === 2 && importResult.value.success) emit('success')
}

const resetDialog = () => {
  currentStep.value = 0
  fileList.value = []
  uploadProgress.value = 0
  uploadStatus.value = ''
  uploadProgressText.value = ''
  errorMessage.value = ''
  downloadLoading.value = false
  importResult.value = { success: false, title: '', subtitle: '', createCount: 0, updateCount: 0, failureCount: 0, warnings: [] }
}

const nextStep = () => { if (currentStep.value < 2) currentStep.value++ }
const prevStep = () => { if (currentStep.value > 0) currentStep.value-- }

const downloadTemplate = async () => {
  downloadLoading.value = true
  try {
    const blob = await request.download<Blob>({ url: '/env/station/download-template', responseType: 'blob' })
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = '环境监测站点_导入模板.xlsx'
    document.body.appendChild(a)
    a.click()
    document.body.removeChild(a)
    window.URL.revokeObjectURL(url)
    ElMessage.success('模板下载成功')
    nextStep()
  } catch (e: any) {
    ElMessage.error(`下载失败: ${e?.message || '未知错误'}`)
  } finally {
    downloadLoading.value = false
  }
}

const beforeUpload = (file: File) => {
  const isExcel = file.type === 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' || file.type === 'application/vnd.ms-excel'
  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isExcel) { ElMessage.error('仅支持Excel文件'); return false }
  if (!isLt10M) { ElMessage.error('文件不能超过10MB'); return false }
  uploadProgress.value = 0
  uploadStatus.value = ''
  uploadProgressText.value = '准备上传...'
  errorMessage.value = ''
  return true
}

const handleExceed = () => { ElMessage.warning('只能上传一个文件，请先删除已上传的文件') }

const handleUploadSuccess = (response: any) => {
  uploadProgress.value = 100
  uploadStatus.value = 'success'
  uploadProgressText.value = '上传成功，正在处理数据...'
  setTimeout(() => {
    const code = response && typeof response === 'object' ? response.code : undefined
    const ok = code === 200 || code === 0 || response === true
    if (ok) {
      const payload: any = (response && typeof response === 'object' && 'data' in response) ? (response as any).data : response
      const data: ImportResp = payload as ImportResp
      importResult.value = {
        success: true,
        title: '导入成功',
        subtitle: '数据已导入',
        createCount: data?.createCount || 0,
        updateCount: data?.updateCount || 0,
        failureCount: data?.failureCount || 0,
        warnings: data?.warnings || []
      }
    } else {
      importResult.value = {
        success: false,
        title: '导入失败',
        subtitle: (response && response.msg) ? response.msg : '导入过程中发生错误',
        createCount: 0,
        updateCount: 0,
        failureCount: 0,
        warnings: []
      }
    }
    currentStep.value = 2
  }, 1200)
}

const handleUploadError = () => {
  uploadProgress.value = 0
  uploadStatus.value = 'exception'
  uploadProgressText.value = '上传失败'
  errorMessage.value = '上传失败，请稍后重试'
  ElMessage.error(errorMessage.value)
}

defineExpose({ open })
</script>

<style scoped>
.import-steps{display:flex;justify-content:space-between;margin-bottom:16px}
.step-item{flex:1;text-align:center;position:relative}
.step-item .step-top{display:flex;align-items:center;justify-content:center}
.step-circle{width:28px;height:28px;border-radius:50%;background:#e5e7eb;display:flex;align-items:center;justify-content:center}
.step-item.is-active .step-circle{background:#409eff;color:#fff}
.step-item.is-finished .step-circle{background:#67c23a;color:#fff}
.step-connector{height:2px;background:#e5e7eb;flex:1;margin:0 8px}
.step-title{margin-top:6px;font-size:12px;color:#606266}
.template-actions{margin-top:16px;text-align:center}
.upload-dragger{margin-top:8px}
.upload-content{display:flex;flex-direction:column;align-items:center;padding:20px}
.upload-icon{font-size:40px;color:#909399}
.upload-title{font-weight:500}
.upload-hint{font-size:12px;color:#909399}
.result-details{display:flex;gap:24px;align-items:flex-start}
.warning-list{margin-top:12px}
</style>
