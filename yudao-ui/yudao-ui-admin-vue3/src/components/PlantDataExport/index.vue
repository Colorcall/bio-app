<template>
  <el-dialog
    v-model="dialogVisible"
    :title="title"
    width="600px"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
  >
    <div class="export-container">
      <!-- 导出类型选择 -->
      <el-card class="export-type-card" shadow="never">
        <template #header>
          <div class="card-header">
            <Icon icon="ep:download" />
            选择导出类型
          </div>
        </template>
        <el-radio-group v-model="exportType" class="export-type-selector">
          <el-radio value="batch" class="export-option">
            <div class="option-content">
              <div class="option-title">
                <Icon icon="ep:files" />
                批量数据导出
              </div>
              <div class="option-description">
                导出完整的监测数据（样地信息+物种信息），Excel格式，包含两个工作表
              </div>
            </div>
          </el-radio>
          <el-radio value="species" class="export-option">
            <div class="option-content">
              <div class="option-title">
                <Icon icon="ep:document" />
                物种清单导出
              </div>
              <div class="option-description">
                仅导出物种信息清单，CSV格式，便于物种统计分析
              </div>
            </div>
          </el-radio>
        </el-radio-group>
      </el-card>

      <!-- 导出筛选条件 -->
      <el-card class="filter-card" shadow="never">
        <template #header>
          <div class="card-header">
            <Icon icon="ep:filter" />
            筛选条件
          </div>
        </template>
        <el-form :model="exportFilters" ref="filterFormRef" label-width="100px">
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="地点名称">
                <el-input
                  v-model="exportFilters.siteName"
                  placeholder="按地点名称筛选"
                  clearable
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="样地编号">
                <el-input
                  v-model="exportFilters.sampleCode"
                  placeholder="按样地编号筛选"
                  clearable
                />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="调查时间">
                <el-date-picker
                  v-model="exportFilters.dateRange"
                  type="daterange"
                  range-separator="至"
                  start-placeholder="开始日期"
                  end-placeholder="结束日期"
                  value-format="YYYY-MM-DD"
                  style="width: 100%"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="调查人员">
                <el-input
                  v-model="exportFilters.monitorUser"
                  placeholder="按调查人员筛选"
                  clearable
                />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </el-card>

      <!-- 导出选项 -->
      <el-card class="options-card" shadow="never">
        <template #header>
          <div class="card-header">
            <Icon icon="ep:setting" />
            导出选项
          </div>
        </template>
        <div class="export-options">
          <div class="option-group">
            <h4>数据范围</h4>
            <el-radio-group v-model="exportOptions.dataRange">
              <el-radio value="all">全部数据</el-radio>
              <el-radio value="selected">仅选中数据</el-radio>
              <el-radio value="filtered">按筛选条件</el-radio>
            </el-radio-group>
          </div>
          
          <div v-if="exportType === 'batch'" class="option-group">
            <h4>包含字段</h4>
            <el-checkbox-group v-model="exportOptions.includeFields">
              <el-checkbox value="basicInfo">基本信息</el-checkbox>
              <el-checkbox value="locationInfo">位置信息</el-checkbox>
              <el-checkbox value="quadratInfo">样方信息</el-checkbox>
              <el-checkbox value="speciesInfo">物种信息</el-checkbox>
              <el-checkbox value="monitorInfo">监测信息</el-checkbox>
              <el-checkbox value="images">图片信息</el-checkbox>
            </el-checkbox-group>
          </div>

          <div v-if="exportType === 'species'" class="option-group">
            <h4>物种字段</h4>
            <el-checkbox-group v-model="exportOptions.speciesFields">
              <el-checkbox value="name">物种名称</el-checkbox>
              <el-checkbox value="scientificName">学名</el-checkbox>
              <el-checkbox value="family">科</el-checkbox>
              <el-checkbox value="genus">属</el-checkbox>
              <el-checkbox value="count">数量统计</el-checkbox>
              <el-checkbox v-if="layerType === 'tree'" value="dbh">胸径</el-checkbox>
              <el-checkbox v-if="layerType === 'tree'" value="height">树高</el-checkbox>
              <el-checkbox v-if="layerType === 'shrub'" value="shrubHeight">株高</el-checkbox>
              <el-checkbox v-if="layerType === 'shrub'" value="crownDiameter">冠幅</el-checkbox>
              <el-checkbox v-if="layerType === 'herb'" value="herbHeight">株高</el-checkbox>
              <el-checkbox v-if="layerType === 'herb'" value="coverage">覆盖度</el-checkbox>
            </el-checkbox-group>
          </div>
        </div>
      </el-card>

      <!-- 导出预览信息 -->
      <el-card v-if="previewInfo" class="preview-card" shadow="never">
        <template #header>
          <div class="card-header">
            <Icon icon="ep:view" />
            导出预览
          </div>
        </template>
        <div class="preview-info">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="导出类型">
              {{ exportType === 'batch' ? '批量数据导出' : '物种清单导出' }}
            </el-descriptions-item>
            <el-descriptions-item label="文件格式">
              {{ exportType === 'batch' ? 'Excel (.xlsx)' : 'CSV (.csv)' }}
            </el-descriptions-item>
            <el-descriptions-item label="预计记录数">
              {{ previewInfo.recordCount }} 条
            </el-descriptions-item>
            <el-descriptions-item label="预计文件大小">
              {{ previewInfo.estimatedSize }}
            </el-descriptions-item>
          </el-descriptions>
        </div>
      </el-card>

      <!-- 导出进度 -->
      <div v-if="exporting" class="export-progress">
        <el-progress
          :percentage="exportProgress"
          :status="exportStatus"
          :stroke-width="8"
        />
        <p class="progress-text">{{ exportProgressText }}</p>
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

    <!-- 对话框底部操作栏 -->
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="closeDialog">取消</el-button>
        <el-button type="info" @click="getPreview">
          <Icon icon="ep:view" />
          预览
        </el-button>
        <el-button 
          type="primary" 
          @click="startExport"
          :loading="exporting"
        >
          <Icon icon="ep:download" />
          开始导出
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getAccessToken } from '@/utils/auth'

interface ExportFilters {
  siteName?: string
  sampleCode?: string
  dateRange?: string[]
  monitorUser?: string
}

interface ExportOptions {
  dataRange: 'all' | 'selected' | 'filtered'
  includeFields: string[]
  speciesFields: string[]
}

interface PreviewInfo {
  recordCount: number
  estimatedSize: string
}

interface Props {
  layerType: 'tree' | 'shrub' | 'herb'
  selectedIds?: number[]
}

interface Emits {
  (e: 'success'): void
  (e: 'close'): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

// 对话框状态
const dialogVisible = ref(false)
const exportType = ref<'batch' | 'species'>('batch')
const exporting = ref(false)
const exportProgress = ref(0)
const exportStatus = ref<'success' | 'exception' | 'warning' | ''>('')
const exportProgressText = ref('')
const errorMessage = ref('')

// 表单引用
const filterFormRef = ref()

// 导出筛选条件
const exportFilters = ref<ExportFilters>({
  siteName: undefined,
  sampleCode: undefined,
  dateRange: undefined,
  monitorUser: undefined
})

// 导出选项
const exportOptions = ref<ExportOptions>({
  dataRange: 'all',
  includeFields: ['basicInfo', 'locationInfo', 'quadratInfo', 'speciesInfo', 'monitorInfo'],
  speciesFields: ['name', 'scientificName', 'family', 'genus', 'count']
})

// 预览信息
const previewInfo = ref<PreviewInfo | null>(null)

// 计算属性
const title = computed(() => `${layerTypeName.value}数据导出`)

const layerTypeName = computed(() => {
  const names = {
    tree: '乔木层',
    shrub: '灌木层',
    herb: '草本层'
  }
  return names[props.layerType] || '植物'
})

// 监听导出类型变化
watch(exportType, (newType) => {
  // 重置选项
  if (newType === 'batch') {
    exportOptions.value.includeFields = ['basicInfo', 'locationInfo', 'quadratInfo', 'speciesInfo', 'monitorInfo']
  } else {
    exportOptions.value.speciesFields = ['name', 'scientificName', 'family', 'genus', 'count']
  }
  previewInfo.value = null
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
  exportType.value = 'batch'
  exporting.value = false
  exportProgress.value = 0
  exportStatus.value = ''
  exportProgressText.value = ''
  errorMessage.value = ''
  previewInfo.value = null
  
  // 重置筛选条件
  exportFilters.value = {
    siteName: undefined,
    sampleCode: undefined,
    dateRange: undefined,
    monitorUser: undefined
  }
  
  // 重置导出选项
  exportOptions.value = {
    dataRange: 'all',
    includeFields: ['basicInfo', 'locationInfo', 'quadratInfo', 'speciesInfo', 'monitorInfo'],
    speciesFields: ['name', 'scientificName', 'family', 'genus', 'count']
  }
}

// 关闭对话框
const closeDialog = () => {
  dialogVisible.value = false
}

// 获取导出预览
const getPreview = async () => {
  try {
    const requestData = {
      layerType: props.layerType,
      exportType: exportType.value,
      filters: exportFilters.value,
      options: exportOptions.value,
      selectedIds: props.selectedIds
    }
    
    const response = await fetch('/api/plant/data-export/preview', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${getAccessToken()}`
      },
      body: JSON.stringify(requestData)
    })
    
    const result = await response.json()
    
    if (result.code === 0) {
      previewInfo.value = result.data
      ElMessage.success('预览信息获取成功')
    } else {
      throw new Error(result.msg || '获取预览信息失败')
    }
  } catch (error: any) {
    console.error('获取预览失败:', error)
    ElMessage.error(`获取预览失败: ${error.message}`)
  }
}

// 开始导出
const startExport = async () => {
  if (!previewInfo.value) {
    ElMessage.warning('请先获取预览信息')
    return
  }
  
  if (previewInfo.value.recordCount === 0) {
    ElMessage.warning('没有符合条件的数据可导出')
    return
  }
  
  exporting.value = true
  exportProgress.value = 0
  exportStatus.value = ''
  exportProgressText.value = '正在准备导出数据...'
  errorMessage.value = ''
  
  try {
    // 模拟导出进度
    const progressInterval = setInterval(() => {
      if (exportProgress.value < 90) {
        exportProgress.value += 10
        exportProgressText.value = `正在导出数据... ${exportProgress.value}%`
      }
    }, 500)
    
    const requestData = {
      layerType: props.layerType,
      exportType: exportType.value,
      filters: exportFilters.value,
      options: exportOptions.value,
      selectedIds: props.selectedIds
    }
    
    const response = await fetch('/api/plant/data-export/download', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${getAccessToken()}`
      },
      body: JSON.stringify(requestData)
    })
    
    clearInterval(progressInterval)
    
    if (!response.ok) {
      throw new Error(`导出失败: ${response.statusText}`)
    }
    
    // 获取文件名
    const contentDisposition = response.headers.get('content-disposition')
    let filename = `${layerTypeName.value}监测数据.${exportType.value === 'batch' ? 'xlsx' : 'csv'}`
    if (contentDisposition) {
      const matches = /filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/.exec(contentDisposition)
      if (matches != null && matches[1]) {
        filename = matches[1].replace(/['"]/g, '')
      }
    }
    
    // 下载文件
    const blob = await response.blob()
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = filename
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    
    exportProgress.value = 100
    exportStatus.value = 'success'
    exportProgressText.value = '导出完成!'
    
    ElMessage.success('数据导出成功')
    
    setTimeout(() => {
      emit('success')
      closeDialog()
    }, 1500)
    
  } catch (error: any) {
    exportProgress.value = 0
    exportStatus.value = 'exception'
    exportProgressText.value = '导出失败'
    errorMessage.value = error.message || '导出过程中发生错误'
    ElMessage.error(errorMessage.value)
  } finally {
    exporting.value = false
  }
}

// 暴露方法
defineExpose({
  open
})
</script>

<style scoped>
.export-container {
  padding: 20px 0;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: #303133;
}

.export-type-card,
.filter-card,
.options-card,
.preview-card {
  margin-bottom: 20px;
}

.export-type-selector {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.export-option {
  width: 100%;
  margin: 0;
  padding: 15px;
  border: 2px solid #e4e7ed;
  border-radius: 8px;
  transition: all 0.3s;
}

.export-option:hover {
  border-color: #409eff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.1);
}

.export-option.is-checked {
  border-color: #409eff;
  background-color: #f0f9ff;
}

.export-option :deep(.el-radio__input) {
  position: absolute;
  top: 15px;
  right: 15px;
}

.export-option :deep(.el-radio__label) {
  width: 100%;
  padding: 0;
}

.option-content {
  width: 100%;
}

.option-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
  font-size: 16px;
}

.option-description {
  color: #606266;
  font-size: 14px;
  line-height: 1.5;
}

.export-options {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.option-group h4 {
  margin: 0 0 10px 0;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.option-group :deep(.el-checkbox-group),
.option-group :deep(.el-radio-group) {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.option-group :deep(.el-checkbox),
.option-group :deep(.el-radio) {
  margin: 0;
  white-space: nowrap;
}

.preview-info {
  padding: 10px 0;
}

.export-progress {
  margin: 20px 0;
  text-align: center;
}

.progress-text {
  margin-top: 10px;
  color: #606266;
  font-size: 14px;
}

.error-info {
  margin: 20px 0;
}

.dialog-footer {
  text-align: right;
}

.dialog-footer .el-button {
  margin-left: 10px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .export-type-selector {
    gap: 10px;
  }
  
  .export-option {
    padding: 10px;
  }
  
  .option-title {
    font-size: 14px;
  }
  
  .option-description {
    font-size: 12px;
  }
  
  .option-group :deep(.el-checkbox-group),
  .option-group :deep(.el-radio-group) {
    flex-direction: column;
    gap: 5px;
  }
}
</style>
