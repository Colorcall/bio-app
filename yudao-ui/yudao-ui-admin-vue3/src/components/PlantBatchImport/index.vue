<template>
  <el-dialog
    v-model="dialogVisible"
    :title="title"
    width="800px"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    :center="true"
  >
    <div class="import-container">
      <!-- 导入步骤指引 -->
      <div class="import-steps">
        <div
          v-for="(step, index) in stepList"
          :key="step.key"
          class="step-item"
          :class="{ 'is-active': index === currentStep, 'is-finished': index < currentStep }"
        >
          <div class="step-top">
            <div class="step-circle">
              <span class="step-index">{{ index + 1 }}</span>
            </div>
            <div v-if="index < stepList.length - 1" class="step-connector"></div>
          </div>
          <div class="step-text">
            <div class="step-title" :title="step.desc">
              {{ step.title }}
            </div>
          </div>
        </div>
      </div>

      <!-- 步骤1: 模板下载 -->
      <div v-if="currentStep === 0" class="step-content">
        <div class="template-info">
          <el-card class="template-card" shadow="never">
            <template #header>
              <div class="template-header">
                <Icon icon="ep:document" class="template-header-icon" />
                <div class="template-header-text">
                  <div class="template-header-title">{{ layerTypeName }}监测数据导入模板</div>
                  <div class="template-header-subtitle">单文件模板：支持 Excel / CSV，每行对应一条“样方 × 物种”监测数据</div>
                </div>
              </div>
            </template>
            <div class="template-description">
              <p><strong>主要字段分组：</strong></p>
              <ul>
                <li>
                  <strong>样地与样方信息：</strong>
                  地点名称、样地编号、样地面积、样方编号、样方长×宽、经度、纬度、海拔、天气、调查日期、调查人员、记录备注等
                </li>
                <li v-if="layerType === 'tree'">
                  <strong>乔木层物种指标：</strong>
                  中文名、拉丁名、株数、胸径(cm)、高度(m)、枝下高(m)、冠幅长(cm)、冠幅宽(cm)、物候期、物种备注等
                </li>
                <li v-else-if="layerType === 'shrub'">
                  <strong>灌木层物种指标：</strong>
                  中文名、拉丁名、株丛数、最大基径(cm)、平均基径(cm)、盖度、最大高度(m)、平均高度(m)、物候期、物种备注等
                </li>
                <li v-else>
                  <strong>草本层物种指标：</strong>
                  中文名、拉丁名、密度、盖度、多度、最大高度、平均高度、物候期、物种备注等
                </li>
              </ul>
              <p class="template-note">
                <Icon icon="ep:warning" />
                请勿修改模板表头；Excel 与 CSV 均可导入，必填字段不能为空
              </p>
            </div>
          </el-card>
        </div>
        
        <div class="template-actions">
          <el-button
            type="primary"
            size="large"
            @click="downloadTemplate"
            :loading="downloadLoading"
          >
            <Icon icon="ep:download" />
            下载{{ layerTypeName }}导入模板
          </el-button>
        </div>
      </div>

      <!-- 步骤2: 数据填写指引 -->
      <div v-if="currentStep === 1" class="step-content">
        <div class="fill-guide">
          <el-card class="guide-card">
            <template #header>
              <div class="guide-header">
                <Icon icon="ep:edit" />
                数据填写指南
              </div>
            </template>
            <div class="guide-content">
              <h4>基础信息填写要点：</h4>
              <ul class="guide-list">
                <li><strong>地点名称 / 样地编号 / 样方编号：</strong>三者用于定位样地与样方，请保持同一对象的填写口径一致</li>
                <li><strong>样地面积 / 样方长×宽：</strong>请按模板字段原样填写，例如样地面积可写“400㎡”，样方长×宽可写“20×20”</li>
                <li><strong>经度 / 纬度 / 海拔：</strong>建议填写数值格式，经纬度可保留 6 位左右小数</li>
                <li><strong>调查日期：</strong>建议使用 YYYY-MM-DD，Excel 日期单元格和常见日期字符串都可识别</li>
                <li><strong>调查人员 / 天气 / 记录备注：</strong>填写本次监测的基础说明，其中调查人员为必填字段</li>
                <li><strong>文件格式：</strong>当前支持上传 .xlsx、.xls、.csv 文件，文件大小不超过 10MB</li>
              </ul>
              
              <h4>物种信息填写要点：</h4>
              <ul class="guide-list">
                <li><strong>中文名 / 拉丁名：</strong>建议尽量同时填写，系统会优先按物种信息进行匹配，中文名为必填字段</li>
                <li v-if="layerType === 'tree'"><strong>乔木层指标：</strong>填写株数、胸径(cm)、高度(m)，可补充枝下高(m)、冠幅长(cm)、冠幅宽(cm)、物候期、物种备注</li>
                <li v-else-if="layerType === 'shrub'"><strong>灌木层指标：</strong>填写株丛数，可补充最大基径(cm)、平均基径(cm)、盖度、最大高度(m)、平均高度(m)、物候期、物种备注</li>
                <li v-else><strong>草本层指标：</strong>可填写密度、盖度、多度、最大高度、平均高度、物候期、物种备注</li>
                <li><strong>一行一条物种数据：</strong>每一行表示一个“样方 × 物种”组合，同一样方下可填写多行不同物种</li>
                <li><strong>导入归组规则：</strong>系统会按地点名称、样地编号、样方编号、调查日期等信息自动归组到同一条监测记录下</li>
              </ul>
            </div>
          </el-card>
        </div>
      </div>

      <!-- 步骤3: 文件上传 -->
      <div v-if="currentStep === 2" class="step-content">
        <div class="upload-area">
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
            accept=".xlsx,.xls,.csv"
            class="upload-dragger"
          >
            <div class="upload-content">
              <Icon icon="ep:upload-filled" class="upload-icon" />
              <div class="upload-text">
                <p class="upload-title">将Excel文件拖拽到此处，或点击上传</p>
                <p class="upload-hint">只能上传.xlsx/.xls格式文件，且不超过10MB</p>
              </div>
            </div>
          </el-upload>
        </div>

        <!-- 上传进度 -->
        <div v-if="uploadProgress > 0" class="upload-progress">
          <el-progress
            :percentage="uploadProgress"
            :status="uploadStatus"
            :stroke-width="8"
          />
          <p class="progress-text">{{ uploadProgressText }}</p>
        </div>

        <!-- 错误信息 -->
        <div v-if="errorMessage" class="error-info">
          <el-alert
            :title="errorMessage"
            type="error"
            :closable="false"
            show-icon
          />
        </div>
      </div>

      <!-- 步骤4: 导入结果 -->
      <div v-if="currentStep === 3" class="step-content">
        <div class="result-info">
          <el-card class="result-card" shadow="hover">
            <el-result
              :icon="importResult.success ? 'success' : 'error'"
              :title="importResult.title"
              :sub-title="importResult.subtitle"
            >
              <template #extra>
                <div class="result-details">
                  <div class="result-summary-title">本次导入概览</div>

                  <div v-if="importResult.success" class="success-stats">
                    <el-statistic
                      title="成功导入样地"
                      :value="importResult.stats.siteCount"
                      suffix="个"
                    />
                    <el-statistic
                      title="成功导入样方"
                      :value="importResult.stats.quadratCount"
                      suffix="个"
                    />
                    <el-statistic
                      title="成功导入物种"
                      :value="importResult.stats.speciesCount"
                      suffix="种"
                    />
                  </div>
                  
                  <div v-if="importResult.warnings && importResult.warnings.length > 0" class="warning-list">
                    <h4>导入提示：</h4>
                    <ul>
                      <li v-for="warning in importResult.warnings" :key="warning">
                        {{ warning }}
                      </li>
                    </ul>
                  </div>
                </div>
              </template>
            </el-result>
          </el-card>
        </div>
      </div>
    </div>

    <!-- 对话框底部操作栏 -->
    <template #footer>
      <div class="dialog-footer">
        <el-button v-if="currentStep > 0 && currentStep < 3" @click="prevStep">
          上一步
        </el-button>
        <el-button v-if="currentStep < 2" type="primary" @click="nextStep">
          下一步
        </el-button>
        <el-button v-if="currentStep === 3" type="primary" @click="closeDialog">
          完成
        </el-button>
        <el-button @click="closeDialog">
          {{ currentStep === 3 ? '关闭' : '取消' }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAccessToken, getTenantId } from '@/utils/auth'
import request from '@/config/axios'
import { config as axiosConfig } from '@/config/axios/config'

interface ImportResult {
  success: boolean
  title: string
  subtitle: string
  stats: {
    siteCount: number
    quadratCount: number
    speciesCount: number
  }
  warnings?: string[]
}

interface Props {
  layerType: 'tree' | 'shrub' | 'herb'
}

interface Emits {
  (e: 'success'): void
  (e: 'close'): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

// 对话框状态
const dialogVisible = ref(false)
const currentStep = ref(0)
const downloadLoading = ref(false)

// 文件上传相关
const uploadRef = ref()
const fileList = ref([])
const uploadProgress = ref(0)
const uploadStatus = ref<'success' | 'exception' | 'warning' | ''>('')
const uploadProgressText = ref('')
const errorMessage = ref('')

// 导入结果
const importResult = ref<ImportResult>({
  success: false,
  title: '',
  subtitle: '',
  stats: {
    siteCount: 0,
    quadratCount: 0,
    speciesCount: 0
  }
})

// 计算属性
const title = computed(() => `${layerTypeName.value}监测数据批量导入`)

const layerTypeName = computed(() => {
  const names = {
    tree: '乔木层',
    shrub: '灌木层',
    herb: '草本层'
  }
  return names[props.layerType] || '植物'
})

const stepList = [
  { key: 0, title: '下载模板', desc: '下载Excel模板文件' },
  { key: 1, title: '填写数据', desc: '按模板格式填写监测数据' },
  { key: 2, title: '上传文件', desc: '上传填写好的Excel文件' },
  { key: 3, title: '导入完成', desc: '数据导入成功' }
]

const uploadAction = computed(() => {
  // 统一使用 axios 的 base_url，确保开发环境下直接请求后端，而不是打到 Vite dev 服务器
  // axiosConfig.base_url 形如：http://localhost:48080/admin-api
  return `${axiosConfig.base_url}/plant/monitor-record/import-excel`
})

const uploadHeaders = computed(() => ({
  'Authorization': `Bearer ${getAccessToken()}`,
  'tenant-id': String(getTenantId() ?? '')
}))

const uploadData = computed(() => {
  const map: Record<'tree'|'shrub'|'herb', number> = { tree: 1, shrub: 2, herb: 3 }
  return { type: map[props.layerType] || 1 }
})

// 监听对话框显示状态
watch(dialogVisible, (visible) => {
  if (visible) {
    resetDialog()
  } else {
    emit('close')
  }
})

// 打开对话框
const open = () => {
  dialogVisible.value = true
}

// 重置对话框状态
const resetDialog = () => {
  currentStep.value = 0
  fileList.value = []
  uploadProgress.value = 0
  uploadStatus.value = ''
  uploadProgressText.value = ''
  errorMessage.value = ''
  downloadLoading.value = false
  importResult.value = {
    success: false,
    title: '',
    subtitle: '',
    stats: {
      siteCount: 0,
      quadratCount: 0,
      speciesCount: 0
    }
  }
}

// 关闭对话框
const closeDialog = () => {
  dialogVisible.value = false
  if (currentStep.value === 3 && importResult.value.success) {
    emit('success')
  }
}

// 步骤控制
const nextStep = () => {
  if (currentStep.value < 3) {
    currentStep.value++
  }
}

const prevStep = () => {
  if (currentStep.value > 0) {
    currentStep.value--
  }
}

// 下载模板
const downloadTemplate = async () => {
  downloadLoading.value = true
  try {
    const typeMap = { tree: 1, shrub: 2, herb: 3 } as const
    const typeNumber = typeMap[props.layerType] || 1

    // 使用 axios 封装（自动携带 base_url 与拦截器头信息）
    const blob = await request.download<Blob>({
      url: '/plant/monitor-record/download-template',
      params: { type: typeNumber },
      responseType: 'blob'
    })

    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${layerTypeName.value}_监测记录导入模板.xlsx`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)

    ElMessage.success('模板下载成功')
    nextStep()
  } catch (error: any) {
    console.error('下载模板失败:', error)
    ElMessage.error(`下载模板失败: ${error?.message || '未知错误'}`)
  } finally {
    downloadLoading.value = false
  }
}

// 文件上传前检查
const beforeUpload = (file: File) => {
  const isExcel = file.type === 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' ||
                 file.type === 'application/vnd.ms-excel'
  const isCsv = file.type === 'text/csv' || file.name.toLowerCase().endsWith('.csv')
  const isLt10M = file.size / 1024 / 1024 < 10

  if (!isExcel && !isCsv) {
    ElMessage.error('只能上传Excel(.xlsx/.xls)或CSV(.csv)文件!')
    return false
  }
  if (!isLt10M) {
    ElMessage.error('上传文件大小不能超过10MB!')
    return false
  }

  uploadProgress.value = 0
  uploadStatus.value = ''
  uploadProgressText.value = '准备上传...'
  errorMessage.value = ''
  
  return true
}

// 处理文件超出限制
const handleExceed = () => {
  ElMessage.warning('只能上传一个文件，请先删除已上传的文件')
}

// 上传成功处理
const handleUploadSuccess = (response: any) => {
  uploadProgress.value = 100
  uploadStatus.value = 'success'
  uploadProgressText.value = '上传成功，正在处理数据...'
  
  setTimeout(() => {
    // 兼容不同后端成功码：当前项目后端 CommonResult 成功码为 200，历史代码可能为 0
    const code = response && typeof response === 'object' ? response.code : undefined
    const ok = code === 200 || code === 0 || response === true
    if (ok) {
      const payload: any = (response && typeof response === 'object' && 'data' in response) ? (response as any).data : response
      const stats = (payload && typeof payload === 'object' && 'stats' in payload)
        ? (payload as any).stats
        : { siteCount: 0, quadratCount: 0, speciesCount: 0 }
      const warnings = (payload && typeof payload === 'object' && 'warnings' in payload)
        ? (payload as any).warnings
        : []
      importResult.value = {
        success: true,
        title: '导入成功',
        subtitle: '数据已成功导入',
        stats,
        warnings
      }
    } else {
      importResult.value = {
        success: false,
        title: '导入失败',
        subtitle: (response && response.msg) ? response.msg : '导入过程中发生错误',
        stats: {
          siteCount: 0,
          quadratCount: 0,
          speciesCount: 0
        }
      }
    }
    currentStep.value = 3
  }, 1500)
}

// 上传失败处理
const handleUploadError = (error: any) => {
  uploadProgress.value = 0
  uploadStatus.value = 'exception'
  uploadProgressText.value = '上传失败'
  
  let errorMsg = '上传失败，请稍后重试'
  try {
    const errorData = JSON.parse(error.message)
    errorMsg = errorData.msg || errorMsg
  } catch (e) {
    // 解析失败，使用默认错误信息
  }
  
  errorMessage.value = errorMsg
  ElMessage.error(errorMsg)
}

// 暴露方法
defineExpose({
  open
})
</script>

<style scoped>
.import-container {
  padding: 20px 0;
  background: linear-gradient(135deg, #f5f7fa 0%, #ffffff 55%, #f9fafb 100%);
  border-radius: 8px;
}

.import-steps {
  display: flex;
  width: fit-content;
  margin: 0 auto 24px auto;
  padding: 0;
}

.step-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  margin: 0 18px;
}

.step-top {
  display: flex;
  align-items: center;
}

.step-circle {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 2px solid #dcdfe6;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #ffffff;
  color: #909399;
  font-size: 14px;
  font-weight: 500;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.04);
}

.step-connector {
  flex: 1;
  height: 2px;
  margin-left: 12px;
  border-radius: 999px;
  background: linear-gradient(90deg, #e4e7ed 0%, #f2f6fc 100%);
}

.step-text {
  margin-top: 8px;
  text-align: center;
}

.step-title {
  font-size: 13px;
  font-weight: 500;
  color: #909399;
  white-space: nowrap;
}

.step-desc {
  margin-top: 2px;
  font-size: 12px;
  color: #909399;
  line-height: 1.4;
}

.step-item.is-active .step-circle {
  border-color: #67c23a;
  background-color: #67c23a;
  color: #fff;
  box-shadow: 0 0 0 4px rgba(103, 194, 58, 0.16);
}

.step-item.is-active .step-title {
  color: #303133;
  font-weight: 600;
}

.step-item.is-finished .step-circle {
  border-color: #67c23a;
  color: #67c23a;
}

.step-item.is-finished .step-connector {
  background: linear-gradient(90deg, #67c23a 0%, #b3e19d 100%);
}

.step-item.is-finished .step-title {
  color: #67c23a;
}

.step-content {
  min-height: 300px;
  padding: 20px;
  background-color: #ffffff;
  border-radius: 10px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.04);
  max-width: 720px;
  margin: 0 auto;
}

/* 模板下载步骤 */
.template-info {
  margin-bottom: 20px;
}

.template-card {
  border-radius: 10px;
}

.template-header {
  display: flex;
  align-items: center;
  gap: 12px;
}

.template-header-icon {
  font-size: 24px;
  color: #409eff;
}

.template-header-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.template-header-subtitle {
  font-size: 12px;
  color: #909399;
}

.template-description {
  line-height: 1.6;
}

.template-description ul {
  margin: 10px 0;
  padding-left: 20px;
}

.template-description li {
  margin: 5px 0;
}

.template-note {
  margin-top: 15px;
  padding: 10px;
  background-color: #fffaf0;
  border-radius: 6px;
  color: #856404;
  display: flex;
  align-items: center;
  gap: 8px;
}

.template-actions {
  text-align: center;
  padding: 20px 0;
}

/* 数据填写指南 */
.fill-guide {
  display: flex;
  justify-content: center;
}

.guide-card {
  width: 100%;
  max-width: 600px;
}

.guide-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
}

.guide-content h4 {
  margin: 15px 0 8px 0;
  color: #303133;
  font-size: 14px;
}

.guide-list {
  margin: 0 0 20px 0;
  padding-left: 20px;
}

.guide-list li {
  margin: 8px 0;
  line-height: 1.5;
}

/* 文件上传 */
.upload-area {
  display: flex;
  justify-content: center;
  margin-bottom: 20px;
}

.upload-dragger {
  width: 100%;
}

.upload-dragger :deep(.el-upload-dragger) {
  width: 100%;
  height: 180px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.upload-content {
  text-align: center;
}

.upload-icon {
  font-size: 48px;
  color: #c0c4cc;
  margin-bottom: 16px;
}

.upload-title {
  font-size: 16px;
  color: #303133;
  margin: 0 0 8px 0;
}

.upload-hint {
  font-size: 14px;
  color: #909399;
  margin: 0;
}

/* 上传进度 */
.upload-progress {
  margin: 20px 0;
  text-align: center;
}

.progress-text {
  margin-top: 10px;
  color: #606266;
  font-size: 14px;
}

/* 错误信息 */
.error-info {
  margin: 20px 0;
}

/* 导入结果 */
.result-info {
  text-align: center;
  display: flex;
  justify-content: center;
}

.result-card {
  width: 100%;
  max-width: 640px;
  border-radius: 14px;
  border: none;
}

.result-card :deep(.el-result__icon svg) {
  font-size: 52px;
}

.result-card :deep(.el-result__title) {
  font-size: 20px;
  font-weight: 600;
}

.result-card :deep(.el-result__subtitle) {
  font-size: 14px;
  color: #909399;
}

.result-details {
  margin-top: 20px;
}

.result-summary-title {
  font-size: 14px;
  color: #606266;
  margin-bottom: 12px;
  text-align: left;
}

.success-stats {
  display: flex;
  justify-content: space-between;
  margin-bottom: 20px;
  gap: 24px;
}

.success-stats :deep(.el-statistic) {
  flex: 1;
  padding: 12px 10px;
  background-color: #f5f7fa;
  border-radius: 10px;
}

.success-stats :deep(.el-statistic__title) {
  font-size: 12px;
  color: #909399;
}

.success-stats :deep(.el-statistic__content) {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}

.warning-list {
  text-align: left;
  background-color: #fffaf0;
  padding: 12px 16px;
  border-radius: 6px;
  margin-top: 16px;
  border-left: 4px solid #f0ad4e;
}

.warning-list h4 {
  margin: 0 0 10px 0;
  color: #856404;
}

.warning-list ul {
  margin: 0;
  padding-left: 20px;
}

.warning-list li {
  margin: 5px 0;
  color: #856404;
}

/* 对话框底部 */
.dialog-footer {
  text-align: right;
}

.dialog-footer .el-button {
  margin-left: 10px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .import-steps {
    margin-bottom: 30px;
  }
  
  .import-steps :deep(.el-step__head.is-process) {
    border-color: #67c23a;
    background-color: #67c23a;
  }

  .import-steps :deep(.el-step__title.is-process) {
    color: #303133;
    font-weight: 600;
  }

  .import-steps :deep(.el-step__title.is-finish) {
    color: #67c23a;
  }

  .import-steps :deep(.el-step__description) {
    font-size: 12px;
  }
  
  .success-stats {
    flex-direction: column;
    gap: 15px;
  }
  
  .upload-dragger :deep(.el-upload-dragger) {
    height: 120px;
  }
  
  .upload-icon {
    font-size: 32px;
    margin-bottom: 8px;
  }
  
  .upload-title {
    font-size: 14px;
  }
  
  .upload-hint {
    font-size: 12px;
  }
}
</style>
