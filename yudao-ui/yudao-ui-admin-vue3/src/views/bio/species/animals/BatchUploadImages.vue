<template>
  <Dialog v-model="dialogVisible" title="批量上传动物图片" width="600px">
    <div class="batch-upload-container">
      <!-- 使用说明 -->
      <el-alert type="info" :closable="false" class="mb-20px">
        <template #title>
          <div class="tips-title">ZIP文件结构要求：</div>
        </template>
        <div class="tips-content">
          <pre>
动物图片.zip
  └── 物种中文名（如：东北虎）/
      ├── 外观/
      │   └── image.jpg
      ├── 头部/
      │   └── image.jpg
      ├── 身体/
      │   └── image.jpg
      ├── 栖息地/
      │   └── image.jpg
      ├── 四肢/
      │   └── image.jpg
      └── 尾部/
          └── image.jpg
          </pre>
        </div>
      </el-alert>

      <!-- 上传区域 -->
      <el-upload
        ref="uploadRef"
        :auto-upload="false"
        :limit="1"
        :on-change="handleFileChange"
        :on-exceed="handleExceed"
        accept=".zip"
        drag
        class="upload-dragger"
        :disabled="uploading"
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">
          将ZIP文件拖到此处，或<em>点击上传</em>
        </div>
        <template #tip>
          <div class="el-upload__tip">只能上传 .zip 文件，最大500MB</div>
        </template>
      </el-upload>

      <!-- 上传进度条 -->
      <div v-if="uploading" class="progress-container mt-20px">
        <div class="progress-header">
          <span>{{ uploadStage }}</span>
          <span>{{ uploadProgress }}%</span>
        </div>
        <el-progress 
          :percentage="uploadProgress" 
          :status="uploadProgress === 100 ? 'success' : ''"
          :stroke-width="20"
          :text-inside="true"
        />
        <div v-if="uploadProgress === 100" class="progress-tip">
          正在处理图片，请稍候...
        </div>
      </div>

      <!-- 上传结果 -->
      <div v-if="uploadResult" class="upload-result mt-20px">
        <el-descriptions title="上传结果" :column="2" border>
          <el-descriptions-item label="总物种数">{{ uploadResult.totalSpecies }}</el-descriptions-item>
          <el-descriptions-item label="匹配物种数">
            <span class="text-success">{{ uploadResult.matchedSpecies }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="未匹配物种数">
            <span class="text-warning">{{ uploadResult.unmatchedSpecies }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="总图片数">{{ uploadResult.totalImages }}</el-descriptions-item>
          <el-descriptions-item label="已上传图片数">
            <span class="text-success">{{ uploadResult.uploadedImages }}</span>
          </el-descriptions-item>
        </el-descriptions>
        
        <!-- 未匹配列表 -->
        <div v-if="uploadResult.unmatchedList && uploadResult.unmatchedList.length > 0" class="unmatched-container mt-10px">
          <div class="unmatched-title">未匹配的物种：</div>
          <div class="unmatched-list">
            <el-tag 
              v-for="name in uploadResult.unmatchedList" 
              :key="name" 
              type="warning"
              class="mr-5px mb-5px"
            >
              {{ name }}
            </el-tag>
          </div>
        </div>
      </div>
    </div>
    
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="handleUpload" :loading="uploading" :disabled="!selectedFile">
        开始上传
      </el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { batchUploadImagesApi, BatchImageUploadResultVO } from '@/api/bio/species/animal'

defineOptions({ name: 'AnimalBatchUploadImages' })

const emit = defineEmits(['success'])

const dialogVisible = ref(false)
const uploading = ref(false)
const selectedFile = ref<File | null>(null)
const uploadResult = ref<BatchImageUploadResultVO | null>(null)
const uploadRef = ref()
const uploadProgress = ref(0)
const uploadStage = ref('正在上传文件...')

/** 打开对话框 */
const open = () => {
  dialogVisible.value = true
  selectedFile.value = null
  uploadResult.value = null
  uploadProgress.value = 0
  uploadStage.value = '正在上传文件...'
  uploadRef.value?.clearFiles()
}

/** 文件选择变化 */
const handleFileChange = (file: any) => {
  if (file.raw) {
    selectedFile.value = file.raw
  }
}

/** 超出限制 */
const handleExceed = () => {
  ElMessage.warning('只能上传一个ZIP文件')
}

/** 上传 */
const handleUpload = async () => {
  if (!selectedFile.value) {
    ElMessage.warning('请先选择ZIP文件')
    return
  }

  // 检查文件大小（限制500MB）
  const maxSize = 500 * 1024 * 1024
  if (selectedFile.value.size > maxSize) {
    ElMessage.error('文件大小不能超过500MB')
    return
  }

  uploading.value = true
  uploadResult.value = null
  uploadProgress.value = 0
  uploadStage.value = '正在上传文件...'

  try {
    const result = await batchUploadImagesApi(selectedFile.value, (percent) => {
      uploadProgress.value = percent
      if (percent === 100) {
        uploadStage.value = '正在处理图片...'
      }
    })
    uploadResult.value = result
    
    if (result.matchedSpecies > 0) {
      ElMessage.success(`成功上传 ${result.uploadedImages} 张图片，匹配 ${result.matchedSpecies} 个物种`)
      emit('success')
    } else if (result.errorMessage) {
      ElMessage.error(result.errorMessage)
    } else {
      ElMessage.warning('未匹配到任何物种，请检查ZIP文件结构')
    }
  } catch (error: any) {
    console.error('批量上传图片失败:', error)
    ElMessage.error('上传失败: ' + (error.message || '未知错误'))
  } finally {
    uploading.value = false
    uploadProgress.value = 0
  }
}

defineExpose({ open })
</script>

<style scoped lang="scss">
.batch-upload-container {
  padding: 10px;
}

.tips-title {
  font-weight: bold;
  margin-bottom: 5px;
}

.tips-content pre {
  margin: 0;
  font-size: 12px;
  line-height: 1.5;
  white-space: pre-wrap;
}

.upload-dragger {
  width: 100%;
}

.text-success {
  color: #67c23a;
  font-weight: bold;
}

.text-warning {
  color: #e6a23c;
  font-weight: bold;
}

.unmatched-container {
  background: #f5f7fa;
  padding: 15px;
  border-radius: 4px;
}

.unmatched-title {
  font-weight: bold;
  margin-bottom: 10px;
  color: #e6a23c;
}

.unmatched-list {
  margin-top: 8px;
  max-height: 100px;
  overflow-y: auto;
}

.progress-container {
  background: #f0f9eb;
  padding: 15px;
  border-radius: 4px;
  border: 1px solid #e1f3d8;
}

.progress-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 10px;
  font-size: 14px;
  color: #67c23a;
}

.progress-tip {
  margin-top: 10px;
  font-size: 12px;
  color: #909399;
  text-align: center;
}
</style>
