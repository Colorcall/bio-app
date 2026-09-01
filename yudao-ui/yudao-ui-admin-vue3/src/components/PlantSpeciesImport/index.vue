<template>
  <el-dialog
    v-model="dialogVisible"
    :title="title"
    width="700px"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
  >
    <div class="species-import-container">
      <!-- 导入说明 -->
      <el-alert
        title="物种数据导入说明"
        type="info"
        :closable="false"
        show-icon
        class="import-alert"
      >
        <template #default>
          <div class="import-description">
            <p><strong>支持两种导入方式：</strong></p>
            <ul>
              <li><strong>CSV文件导入：</strong>下载模板，填写物种数据后上传</li>
              <li><strong>文本批量导入：</strong>直接粘贴物种名称，每行一个物种</li>
            </ul>
            <p class="import-note">
              <Icon icon="ep:info" />
              导入的物种将添加到当前样方中，如物种不存在系统将自动创建
            </p>
          </div>
        </template>
      </el-alert>

      <!-- 导入方式选择 -->
      <el-radio-group v-model="importMode" class="import-mode-selector">
        <el-radio value="csv">CSV文件导入</el-radio>
        <el-radio value="text">文本批量导入</el-radio>
      </el-radio-group>

      <!-- CSV文件导入 -->
      <div v-if="importMode === 'csv'" class="csv-import-section">
        <div class="template-download">
          <el-button
            type="primary"
            @click="downloadSpeciesTemplate"
            :loading="downloadLoading"
          >
            <Icon icon="ep:download" />
            下载{{ layerTypeName }}物种导入模板
          </el-button>
          <span class="template-hint">模板包含{{ layerTypeName }}相关的物种字段</span>
        </div>

        <div class="file-upload">
          <el-upload
            ref="csvUploadRef"
            :action="csvUploadAction"
            :headers="uploadHeaders"
            :data="uploadData"
            :on-success="handleCsvUploadSuccess"
            :on-error="handleCsvUploadError"
            :before-upload="beforeCsvUpload"
            :file-list="csvFileList"
            :limit="1"
            :on-exceed="handleCsvExceed"
            drag
            accept=".csv"
            class="csv-upload-dragger"
          >
            <div class="upload-content">
              <Icon icon="ep:upload-filled" class="upload-icon" />
              <div class="upload-text">
                <p class="upload-title">将CSV文件拖拽到此处，或点击上传</p>
                <p class="upload-hint">只能上传.csv格式文件，且不超过5MB</p>
              </div>
            </div>
          </el-upload>
        </div>
      </div>

      <!-- 文本批量导入 -->
      <div v-if="importMode === 'text'" class="text-import-section">
        <div class="text-input-area">
          <el-input
            v-model="speciesText"
            type="textarea"
            placeholder="请输入物种名称，每行一个物种&#10;例如：&#10;杉树&#10;银杏&#10;梧桐树"
            :rows="8"
            maxlength="5000"
            show-word-limit
            class="species-textarea"
          />
        </div>
        
        <div class="text-import-options">
          <el-checkbox v-model="autoCreateSpecies">
            自动创建不存在的物种
          </el-checkbox>
          <el-checkbox v-model="removeDuplicates">
            自动去除重复物种
          </el-checkbox>
        </div>

        <div class="text-preview" v-if="textSpeciesList.length > 0">
          <h4>
            <Icon icon="ep:view" />
            解析结果预览（共{{ textSpeciesList.length }}个物种）
          </h4>
          <div class="species-tags">
            <el-tag
              v-for="species in textSpeciesList.slice(0, 20)"
              :key="species"
              size="small"
              class="species-tag"
            >
              {{ species }}
            </el-tag>
            <el-tag v-if="textSpeciesList.length > 20" type="info" size="small">
              ...还有{{ textSpeciesList.length - 20 }}个物种
            </el-tag>
          </div>
        </div>
      </div>

      <!-- 导入预览（CSV导入后显示） -->
      <div v-if="previewData.length > 0" class="import-preview">
        <h4>
          <Icon icon="ep:view" />
          导入数据预览（共{{ previewData.length }}条记录）
        </h4>
        <el-table
          :data="previewData.slice(0, 10)"
          class="preview-table"
          size="small"
          border
        >
          <el-table-column label="序号" type="index" width="60" align="center" />
          <el-table-column label="物种名称" prop="name" min-width="120" show-overflow-tooltip />
          <el-table-column label="学名" prop="scientificName" min-width="150" show-overflow-tooltip />
          <el-table-column v-if="layerType === 'tree'" label="胸径(cm)" prop="dbh" width="80" align="center" />
          <el-table-column v-if="layerType === 'tree'" label="树高(m)" prop="height" width="80" align="center" />
          <el-table-column v-if="layerType === 'shrub'" label="株高(cm)" prop="height" width="80" align="center" />
          <el-table-column v-if="layerType === 'shrub'" label="冠幅(cm)" prop="crownDiameter" width="80" align="center" />
          <el-table-column v-if="layerType === 'herb'" label="株高(cm)" prop="height" width="80" align="center" />
          <el-table-column v-if="layerType === 'herb'" label="覆盖度(%)" prop="coverage" width="90" align="center" />
          <el-table-column label="状态" width="80" align="center">
            <template #default="scope">
              <el-tag 
                :type="scope.row.status === 'new' ? 'success' : 'info'"
                size="small"
              >
                {{ scope.row.status === 'new' ? '新建' : '已存在' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="previewData.length > 10" class="preview-more">
          <el-text type="info">只显示前10条记录，实际将导入{{ previewData.length }}条数据</el-text>
        </div>
      </div>

      <!-- 导入进度 -->
      <div v-if="importing" class="import-progress">
        <el-progress
          :percentage="importProgress"
          :status="importStatus"
          :stroke-width="8"
        />
        <p class="progress-text">{{ importProgressText }}</p>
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
        <el-button 
          v-if="importMode === 'text'" 
          type="primary" 
          @click="handleTextImport"
          :loading="importing"
          :disabled="textSpeciesList.length === 0"
        >
          导入{{ textSpeciesList.length }}个物种
        </el-button>
        <el-button 
          v-if="importMode === 'csv' && previewData.length > 0" 
          type="primary" 
          @click="confirmCsvImport"
          :loading="importing"
        >
          确认导入{{ previewData.length }}条数据
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getAccessToken } from '@/utils/auth'
import { PlantSpeciesApi } from '@/api/plant/species'

interface SpeciesData {
  name: string
  scientificName?: string
  latinName?: string
  family?: string
  genus?: string
  dbh?: number // 胸径(乔木层)
  height?: number // 高度
  crownDiameter?: number // 冠幅(灌木层)
  coverage?: number // 覆盖度(草本层)
  status: 'new' | 'existing'
}

interface Props {
  layerType: 'tree' | 'shrub' | 'herb'
  quadratId?: number
}

interface Emits {
  (e: 'success', data: SpeciesData[]): void
  (e: 'close'): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

// 对话框状态
const dialogVisible = ref(false)
const importMode = ref<'csv' | 'text'>('text')
const downloadLoading = ref(false)
const importing = ref(false)
const importProgress = ref(0)
const importStatus = ref<'success' | 'exception' | 'warning' | ''>('')
const importProgressText = ref('')
const errorMessage = ref('')

// CSV导入相关
const csvUploadRef = ref()
const csvFileList = ref([])
const previewData = ref<SpeciesData[]>([])

// 文本导入相关
const speciesText = ref('')
const autoCreateSpecies = ref(true)
const removeDuplicates = ref(true)

// 计算属性
const title = computed(() => `${layerTypeName.value}物种数据导入`)

const layerTypeName = computed(() => {
  const names = {
    tree: '乔木层',
    shrub: '灌木层',
    herb: '草本层'
  }
  return names[props.layerType] || '植物'
})

const csvUploadAction = computed(() => {
  return `/api/plant/${props.layerType}/species/preview-import`
})

const uploadHeaders = computed(() => ({
  'Authorization': `Bearer ${getAccessToken()}`
}))

const uploadData = computed(() => ({
  layerType: props.layerType,
  quadratId: props.quadratId
}))

const textSpeciesList = computed(() => {
  if (!speciesText.value.trim()) return []
  
  let species = speciesText.value
    .split('\n')
    .map(line => line.trim())
    .filter(line => line.length > 0)
  
  if (removeDuplicates.value) {
    species = [...new Set(species)]
  }
  
  return species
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
  importMode.value = 'text'
  speciesText.value = ''
  csvFileList.value = []
  previewData.value = []
  importing.value = false
  importProgress.value = 0
  importStatus.value = ''
  importProgressText.value = ''
  errorMessage.value = ''
  downloadLoading.value = false
  autoCreateSpecies.value = true
  removeDuplicates.value = true
}

// 关闭对话框
const closeDialog = () => {
  dialogVisible.value = false
}

// 下载物种模板
const downloadSpeciesTemplate = async () => {
  downloadLoading.value = true
  try {
    const response = await fetch(`/api/plant/${props.layerType}/species/download-template`, {
      method: 'GET',
      headers: {
        'Authorization': `Bearer ${getAccessToken()}`
      }
    })
    
    if (!response.ok) {
      throw new Error(`下载失败: ${response.statusText}`)
    }
    
    const blob = await response.blob()
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${layerTypeName.value}物种导入模板.csv`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    
    ElMessage.success('模板下载成功')
  } catch (error) {
    console.error('下载模板失败:', error)
    ElMessage.error(`下载模板失败: ${error.message}`)
  } finally {
    downloadLoading.value = false
  }
}

// CSV上传前检查
const beforeCsvUpload = (file: File) => {
  const isCSV = file.type === 'text/csv' || file.name.endsWith('.csv')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isCSV) {
    ElMessage.error('只能上传CSV格式文件!')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('上传文件大小不能超过5MB!')
    return false
  }

  errorMessage.value = ''
  previewData.value = []
  
  return true
}

// 处理CSV文件超出限制
const handleCsvExceed = () => {
  ElMessage.warning('只能上传一个文件，请先删除已上传的文件')
}

// CSV上传成功处理
const handleCsvUploadSuccess = (response: any) => {
  if (response.code === 0) {
    previewData.value = response.data || []
    ElMessage.success(`成功解析${previewData.value.length}条物种数据`)
  } else {
    errorMessage.value = response.msg || 'CSV文件解析失败'
    ElMessage.error(errorMessage.value)
  }
}

// CSV上传失败处理
const handleCsvUploadError = (error: any) => {
  let errorMsg = 'CSV文件上传失败，请检查文件格式'
  try {
    const errorData = JSON.parse(error.message)
    errorMsg = errorData.msg || errorMsg
  } catch (e) {
    // 解析失败，使用默认错误信息
  }
  
  errorMessage.value = errorMsg
  ElMessage.error(errorMsg)
}

// 确认CSV导入
const confirmCsvImport = async () => {
  if (previewData.value.length === 0) {
    ElMessage.warning('没有可导入的数据')
    return
  }
  
  await executeImport(previewData.value)
}

// 处理文本导入
const handleTextImport = async () => {
  if (textSpeciesList.value.length === 0) {
    ElMessage.warning('请输入物种名称')
    return
  }
  
  // 转换文本为物种数据格式
  const speciesData: SpeciesData[] = textSpeciesList.value.map(name => ({
    name,
    status: 'new'
  }))
  
  await executeImport(speciesData)
}

// 执行导入
const executeImport = async (data: SpeciesData[]) => {
  importing.value = true
  importProgress.value = 0
  importStatus.value = ''
  importProgressText.value = '正在导入物种数据...'
  
  try {
    // 模拟导入进度
    const progressInterval = setInterval(() => {
      if (importProgress.value < 90) {
        importProgress.value += 10
      }
    }, 200)
    
    // 调用导入API
    const importData = {
      layerType: props.layerType,
      quadratId: props.quadratId,
      speciesData: data,
      autoCreate: autoCreateSpecies.value
    }
    
    const response = await fetch('/api/plant/species/batch-import', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${getAccessToken()}`
      },
      body: JSON.stringify(importData)
    })
    
    clearInterval(progressInterval)
    
    const result = await response.json()
    
    if (result.code === 0) {
      importProgress.value = 100
      importStatus.value = 'success'
      importProgressText.value = `成功导入${data.length}个物种`
      
      ElMessage.success(`成功导入${data.length}个物种`)
      
      setTimeout(() => {
        emit('success', result.data || data)
        closeDialog()
      }, 1500)
    } else {
      throw new Error(result.msg || '导入失败')
    }
  } catch (error) {
    importProgress.value = 0
    importStatus.value = 'exception'
    importProgressText.value = '导入失败'
    errorMessage.value = error.message || '导入过程中发生错误'
    ElMessage.error(errorMessage.value)
  } finally {
    importing.value = false
  }
}

// 暴露方法
defineExpose({
  open
})
</script>

<style scoped>
.species-import-container {
  padding: 20px 0;
}

.import-alert {
  margin-bottom: 20px;
}

.import-description {
  line-height: 1.6;
}

.import-description ul {
  margin: 10px 0;
  padding-left: 20px;
}

.import-description li {
  margin: 5px 0;
}

.import-note {
  margin-top: 15px;
  padding: 10px;
  background-color: #e6f7ff;
  border-radius: 4px;
  color: #0050b3;
  display: flex;
  align-items: center;
  gap: 8px;
}

.import-mode-selector {
  margin: 20px 0;
  display: flex;
  justify-content: center;
  gap: 30px;
}

/* CSV导入样式 */
.csv-import-section {
  margin-top: 20px;
}

.template-download {
  margin-bottom: 20px;
  text-align: center;
}

.template-hint {
  margin-left: 10px;
  color: #909399;
  font-size: 14px;
}

.csv-upload-dragger {
  width: 100%;
}

.csv-upload-dragger :deep(.el-upload-dragger) {
  width: 100%;
  height: 120px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.upload-content {
  text-align: center;
}

.upload-icon {
  font-size: 32px;
  color: #c0c4cc;
  margin-bottom: 8px;
}

.upload-title {
  font-size: 14px;
  color: #303133;
  margin: 0 0 4px 0;
}

.upload-hint {
  font-size: 12px;
  color: #909399;
  margin: 0;
}

/* 文本导入样式 */
.text-import-section {
  margin-top: 20px;
}

.text-input-area {
  margin-bottom: 15px;
}

.species-textarea {
  width: 100%;
}

.text-import-options {
  margin-bottom: 15px;
  display: flex;
  gap: 20px;
}

.text-preview {
  margin-top: 20px;
  padding: 15px;
  background-color: #f5f7fa;
  border-radius: 6px;
}

.text-preview h4 {
  margin: 0 0 10px 0;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #303133;
  font-size: 14px;
}

.species-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.species-tag {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 导入预览样式 */
.import-preview {
  margin-top: 20px;
  padding: 15px;
  background-color: #f5f7fa;
  border-radius: 6px;
}

.import-preview h4 {
  margin: 0 0 15px 0;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #303133;
  font-size: 14px;
}

.preview-table {
  width: 100%;
}

.preview-more {
  margin-top: 10px;
  text-align: center;
}

/* 导入进度样式 */
.import-progress {
  margin: 20px 0;
  text-align: center;
}

.progress-text {
  margin-top: 10px;
  color: #606266;
  font-size: 14px;
}

/* 错误信息样式 */
.error-info {
  margin: 20px 0;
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
  .import-mode-selector {
    flex-direction: column;
    align-items: center;
    gap: 15px;
  }
  
  .text-import-options {
    flex-direction: column;
    gap: 10px;
  }
  
  .species-tags {
    justify-content: center;
  }
  
  .csv-upload-dragger :deep(.el-upload-dragger) {
    height: 100px;
  }
  
  .upload-icon {
    font-size: 24px;
    margin-bottom: 5px;
  }
  
  .upload-title {
    font-size: 12px;
  }
  
  .upload-hint {
    font-size: 11px;
  }
}
</style>
