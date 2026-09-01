<template>
  <div class="knowledge-documents">
    <el-page-header @back="$router.push('/bio-ai/knowledge/list')">
      <template #content>
        <div class="page-title">
          <span>文档管理</span>
          <el-tag type="info" size="small" style="margin-left: 8px">{{ knowledgeBaseName }}</el-tag>
        </div>
      </template>
    </el-page-header>

    <el-card style="margin-top: 16px">
      <!-- 上传区域 -->
      <el-upload
        drag
        multiple
        :auto-upload="false"
        :file-list="fileList"
        accept=".pdf,.doc,.docx,.txt,.md,.xlsx,.xls"
        @change="handleFileChange"
      >
        <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
        <div class="el-upload__text">
          拖拽文件到此处上传 或 <em>点击选择文件</em>
        </div>
        <template #tip>
          <div class="el-upload__tip">
            支持 PDF、Word、Excel、TXT、Markdown 格式，最大 100MB
          </div>
        </template>
      </el-upload>
      
      <!-- 上传进度 -->
      <div v-if="uploadProgress.length > 0" style="margin-top: 12px">
        <div v-for="(item, index) in uploadProgress" :key="index" class="upload-progress-item">
          <div class="progress-filename">{{ item.filename }}</div>
          <el-progress 
            :percentage="item.progress" 
            :status="item.status === 'completed' ? 'success' : item.status === 'failed' ? 'exception' : ''"
            :stroke-width="8"
          />
          <div class="progress-message">{{ item.message }}</div>
        </div>
      </div>
      
      <div style="margin-top: 12px; text-align: right" v-if="fileList.length > 0">
        <el-button type="primary" @click="uploadFilesAsync" :loading="uploading">
          上传 {{ fileList.length }} 个文件
        </el-button>
      </div>

      <!-- 文档列表 -->
      <el-divider />
      
      <div style="margin-bottom: 12px; display: flex; justify-content: space-between; align-items: center;">
        <span>文档列表 ({{ documents.length }} 个)</span>
        <el-button 
          v-if="documents.length > 0" 
          type="warning" 
          size="small"
          @click="reprocessAllDocuments"
          :loading="reprocessingAll"
        >
          重新处理所有文档
        </el-button>
      </div>
      
      <el-table :data="documents" v-loading="loading">
        <el-table-column label="文件名" prop="filename" min-width="200" />
        <el-table-column label="大小" width="100">
          <template #default="{ row }">
            {{ formatFileSize(row.file_size || row.fileSize) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">{{ getStatusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="分块数" prop="chunk_count" width="100" align="center" />
        <el-table-column label="上传时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.created_at || row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              @click="reprocessDocument(row.id)"
              :disabled="row.status === 'processing'"
            >
              {{ row.status === 'completed' ? '重新处理' : '处理' }}
            </el-button>
            <el-button link type="danger" @click="deleteDocument(row.id)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { UploadFilled } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type UploadFile } from 'element-plus'
import type { DocumentVO } from '@/api/bio-ai/types'
import { KnowledgeApi } from '@/api/bio-ai'

defineOptions({ name: 'BioAiKnowledgeDocuments' })

const route = useRoute()
const knowledgeBaseId = route.params.id as string
const knowledgeBaseName = ref('加载中...')

const loading = ref(false)
const uploading = ref(false)
const reprocessingAll = ref(false)
const documents = ref<DocumentVO[]>([])
const fileList = ref<UploadFile[]>([])

// 上传进度跟踪
interface UploadProgressItem {
  filename: string
  taskId: string
  documentId: string
  progress: number
  status: 'uploading' | 'processing' | 'completed' | 'failed'
  message: string
}
const uploadProgress = ref<UploadProgressItem[]>([])

const formatFileSize = (bytes: number) => {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

const formatDate = (dateStr: string) => {
  return new Date(dateStr).toLocaleString('zh-CN')
}

const getStatusType = (status: string) => {
  const map: Record<string, string> = {
    pending: 'info',
    processing: 'warning',
    completed: 'success',
    failed: 'danger'
  }
  return map[status] || 'info'
}

const getStatusText = (status: string) => {
  const map: Record<string, string> = {
    pending: '待处理',
    processing: '处理中',
    completed: '已完成',
    failed: '失败'
  }
  return map[status] || status
}

const handleFileChange = (_file: UploadFile, files: UploadFile[]) => {
  fileList.value = files
}

const loadKnowledgeBase = async () => {
  try {
    const res = await KnowledgeApi.getKnowledgeBase(knowledgeBaseId) as any
    // 兼容数组和对象响应格式
    if (res && res.name) {
      knowledgeBaseName.value = res.name
    } else if (res && (res.code === 0 || res.code === 200) && res.data) {
      knowledgeBaseName.value = res.data.name
    }
  } catch (error) {
    console.error('加载知识库信息失败:', error)
  }
}

const loadDocuments = async () => {
  loading.value = true
  try {
    const res = await KnowledgeApi.getDocumentList(knowledgeBaseId)
    // 兼容数组和对象响应格式
    if (Array.isArray(res)) {
      documents.value = res
    } else if (res && (res.code === 0 || res.code === 200)) {
      documents.value = res.data || []
    } else if (res && res.data) {
      documents.value = res.data
    }
  } catch (error) {
    console.error('加载文档失败:', error)
  } finally {
    loading.value = false
  }
}

const uploadFiles = async () => {
  if (fileList.value.length === 0) return
  uploading.value = true
  try {
    const files = fileList.value.map(f => f.raw!).filter(Boolean)
    await KnowledgeApi.uploadDocuments(knowledgeBaseId, files)
    ElMessage.success('上传成功')
    fileList.value = []
    loadDocuments()
  } catch (error) {
    ElMessage.error('上传失败')
  } finally {
    uploading.value = false
  }
}

// 异步上传文件（带进度跟踪）
const uploadFilesAsync = async () => {
  if (fileList.value.length === 0) return
  uploading.value = true
  uploadProgress.value = []
  
  const files = fileList.value.map(f => f.raw!).filter(Boolean)
  
  for (const file of files) {
    // 添加进度项
    const progressItem: UploadProgressItem = {
      filename: file.name,
      taskId: '',
      documentId: '',
      progress: 0,
      status: 'uploading',
      message: '正在上传...'
    }
    uploadProgress.value.push(progressItem)
    
    try {
      // 调用异步上传API
      const res = await KnowledgeApi.uploadDocumentAsync(knowledgeBaseId, file) as any
      const data = res?.data || res
      
      if (data?.task_id || data?.taskId) {
        progressItem.taskId = data.task_id || data.taskId
        progressItem.documentId = data.document_id || data.documentId
        progressItem.progress = 5
        progressItem.status = 'processing'
        progressItem.message = '已上传，正在处理...'
        
        // 开始轮询任务状态
        pollTaskStatus(progressItem)
      } else {
        progressItem.progress = 100
        progressItem.status = 'completed'
        progressItem.message = '上传完成'
      }
    } catch (error: any) {
      progressItem.progress = 0
      progressItem.status = 'failed'
      progressItem.message = '上传失败: ' + (error.message || '未知错误')
    }
  }
  
  fileList.value = []
  uploading.value = false
}

// 轮询任务状态
const pollTaskStatus = async (item: UploadProgressItem) => {
  if (!item.taskId) return
  
  const maxAttempts = 120  // 最多轮询2分钟
  let attempts = 0
  
  const poll = async () => {
    if (attempts >= maxAttempts) {
      item.status = 'failed'
      item.message = '处理超时，请刷新页面查看状态'
      return
    }
    
    try {
      const res = await KnowledgeApi.getTaskStatus(item.taskId) as any
      const data = res?.data || res
      
      if (data) {
        item.progress = data.progress || 0
        item.message = data.message || '处理中...'
        
        if (data.status === 'completed') {
          item.status = 'completed'
          item.progress = 100
          item.message = '处理完成'
          loadDocuments()  // 刷新文档列表
          return
        } else if (data.status === 'failed') {
          item.status = 'failed'
          item.message = data.error || '处理失败'
          loadDocuments()
          return
        }
      }
      
      attempts++
      setTimeout(poll, 1000)  // 每秒轮询一次
    } catch (error) {
      attempts++
      setTimeout(poll, 2000)  // 出错时2秒后重试
    }
  }
  
  poll()
}

const reprocessDocument = async (docId: string) => {
  try {
    await KnowledgeApi.reprocessDocument(knowledgeBaseId, docId)
    ElMessage.success('已开始处理')
    loadDocuments()
  } catch (error) {
    ElMessage.error('处理失败')
  }
}

const deleteDocument = async (docId: string) => {
  try {
    await ElMessageBox.confirm('确定删除该文档吗？', '确认', { type: 'warning' })
    await KnowledgeApi.deleteDocument(knowledgeBaseId, docId)
    ElMessage.success('删除成功')
    loadDocuments()
  } catch (error: any) {
    if (error !== 'cancel') ElMessage.error('删除失败')
  }
}

const reprocessAllDocuments = async () => {
  if (documents.value.length === 0) return
  
  try {
    await ElMessageBox.confirm(
      '将重新处理所有文档，这可能需要一些时间。确定继续吗？',
      '重新处理所有文档',
      { type: 'warning' }
    )
    
    reprocessingAll.value = true
    let successCount = 0
    let failCount = 0
    
    for (const doc of documents.value) {
      try {
        await KnowledgeApi.reprocessDocument(knowledgeBaseId, doc.id)
        successCount++
      } catch {
        failCount++
      }
    }
    
    if (failCount === 0) {
      ElMessage.success(`已成功触发 ${successCount} 个文档的重新处理`)
    } else {
      ElMessage.warning(`成功: ${successCount}, 失败: ${failCount}`)
    }
    
    // 延迟刷新以等待处理开始
    setTimeout(() => loadDocuments(), 1000)
  } catch (error: any) {
    if (error !== 'cancel') ElMessage.error('批量处理失败')
  } finally {
    reprocessingAll.value = false
  }
}

onMounted(() => {
  loadKnowledgeBase()
  loadDocuments()
})
</script>

<style lang="scss" scoped>
.knowledge-documents {
  padding: 16px;

  .page-title {
    display: flex;
    align-items: center;
  }

  :deep(.el-upload-dragger) {
    padding: 30px;
  }
  
  .upload-progress-item {
    background: var(--el-fill-color-light);
    border-radius: 6px;
    padding: 12px;
    margin-bottom: 8px;
    
    .progress-filename {
      font-weight: 500;
      margin-bottom: 8px;
      color: var(--el-text-color-primary);
    }
    
    .progress-message {
      font-size: 12px;
      color: var(--el-text-color-secondary);
      margin-top: 6px;
    }
  }
}
</style>
