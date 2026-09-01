<template>
  <Dialog :title="'动物数据导入'" v-model="dialogVisible">
    <el-upload
      ref="uploadRef"
      :auto-upload="false"
      :limit="1"
      :on-exceed="handleExceed"
      :on-change="handleChange"
      :before-upload="beforeUpload"
      :http-request="importRequest"
      accept=".xls,.xlsx"
      drag
    >
      <div class="upload-content">
        <Icon icon="ep:upload-filled" style="font-size: 58px; color: #409EFF; margin-bottom: 20px" />
        <div class="el-upload__text" style="font-size: 16px; margin-bottom: 10px;">
          将文件拖到此处，或<em>点击上传</em>
        </div>
        <div class="el-upload__tip" style="font-size: 14px; color: #606266;">
          仅允许导入xls、xlsx格式文件，文件大小不超过10MB。<br />
          <el-link type="primary" @click="downloadTemplate" style="font-weight: bold; margin-top: 8px; display: inline-block;">下载导入模板</el-link>
        </div>
      </div>
      <template #tip>
        <div class="mt-10px">
          <el-progress
            v-if="isUploading"
            :percentage="uploadProgress"
            :status="uploadStatus"
          />
        </div>
      </template>
    </el-upload>
    <template #footer>
      <el-button @click="dialogVisible = false">取 消</el-button>
      <el-button type="primary" @click="submitUpload" :loading="uploadLoading">确 定</el-button>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { UploadInstance, UploadProps, UploadRawFile } from 'element-plus'
import { importAnimalData, downloadImportTemplate } from '@/api/bio/species/animal'
import Dialog from '@/components/Dialog/src/Dialog.vue'
import Icon from '@/components/Icon/src/Icon.vue'

const emit = defineEmits(['success'])
const dialogVisible = ref(false)
const uploadRef = ref<UploadInstance>()
const uploadLoading = ref(false)
const isUploading = ref(false)
const uploadProgress = ref(0)
const uploadStatus = ref('')
const selectedFile = ref<UploadRawFile | null>(null)

// 打开导入弹窗
const open = () => {
  dialogVisible.value = true
  resetUpload()
}

// 重置上传状态
const resetUpload = () => {
  uploadRef.value?.clearFiles()
  selectedFile.value = null
  uploadLoading.value = false
  isUploading.value = false
  uploadProgress.value = 0
  uploadStatus.value = ''
}

// 文件超出数量限制
const handleExceed: UploadProps['onExceed'] = () => {
  ElMessage.warning('最多只能上传一个文件')
}

// 文件状态改变时的钩子
const handleChange: UploadProps['onChange'] = (file) => {
  if (file.status === 'ready') {
    selectedFile.value = file.raw
  }
}

// 上传前校验
const beforeUpload: UploadProps['beforeUpload'] = (file) => {
  const isExcel = file.type === 'application/vnd.ms-excel' || 
                 file.type === 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
  if (!isExcel) {
    ElMessage.error('只能上传Excel文件！')
    return false
  }
  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    ElMessage.error('文件大小不能超过10MB！')
    return false
  }
  return true
}

// 上传请求（自定义）
const importRequest = async (options: any) => {
  try {
    isUploading.value = true
    uploadProgress.value = 30
    const formData = new FormData()
    formData.append('file', options.file)

    const res = await importAnimalData(formData)
    uploadProgress.value = 100
    
    // 处理导入结果
    if (res && res.data) {
      const result = res.data
      const successCount = result.successCount || 0
      const skipCount = result.skipCount || 0
      const failCount = result.failCount || 0
      const failedRecords = result.failedRecords || []
      
      if (failCount === 0) {
        // 全部成功
        uploadStatus.value = 'success'
        if (skipCount > 0) {
          ElMessage.success(`导入成功！成功 ${successCount} 条，跳过 ${skipCount} 条（重复记录）`)
        } else {
          ElMessage.success(`导入成功！成功 ${successCount} 条`)
        }
      } else {
        // 有失败记录
        uploadStatus.value = 'warning'
        let message = `导入完成：成功 ${successCount} 条，跳过 ${skipCount} 条，失败 ${failCount} 条`
        
        // 显示失败详情
        if (failedRecords.length > 0) {
          const details = failedRecords.slice(0, 5).map(
            (r: any) => `• ${r.speciesName || '未知'}: ${r.reason}`
          ).join('\n')
          const moreHint = failedRecords.length > 5 ? `\n... 还有 ${failedRecords.length - 5} 条失败` : ''
          
          ElMessage({
            type: 'warning',
            message: message,
            duration: 5000
          })
          
          // 使用 alert 显示详细失败原因
          setTimeout(() => {
            alert(`导入失败详情：\n\n${details}${moreHint}`)
          }, 100)
        } else {
          ElMessage.warning(message)
        }
      }
    } else {
      uploadStatus.value = 'success'
      ElMessage.success('导入成功！')
    }
    
    dialogVisible.value = false
    
    // 添加延迟确保数据库事务完成
    setTimeout(() => {
      emit('success')
    }, 500)
    return res
  } catch (error) {
    uploadStatus.value = 'exception'
    uploadProgress.value = 100
    ElMessage.error('导入失败！')
    throw error
  } finally {
    isUploading.value = false
    uploadLoading.value = false
  }
}

// 点击上传按钮
const submitUpload = () => {
  if (!selectedFile.value) {
    ElMessage.warning('请先选择要上传的文件！')
    return
  }
  uploadLoading.value = true
  uploadRef.value?.submit()
}

// 下载导入模板
const downloadTemplate = async () => {
  try {
    const res = await downloadImportTemplate()
    // 获取文件名
    const fileName = getDownloadFileName(res) || '动物信息导入模板.xlsx'
    // 使用blob处理并下载文件
    if (res instanceof Blob) {
      const blob = new Blob([res], { type: res.type })
      const blobUrl = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = blobUrl
      link.download = fileName
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(blobUrl)
      ElMessage.success('模板下载成功')
    }
  } catch (error) {
    console.error('下载模板失败:', error)
    ElMessage.error('模板下载失败，请稍后重试')
  }
}

// 从响应头获取文件名
const getDownloadFileName = (res: any): string | null => {
  if (!res || !res.headers) return null
  const contentDisposition = res.headers['content-disposition']
  if (!contentDisposition) return null
  const fileNameMatch = contentDisposition.match(/filename=([^;]+)/)
  return fileNameMatch ? decodeURIComponent(fileNameMatch[1]) : null
}

defineExpose({
  open
})
</script>

<style scoped>
.upload-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.el-upload {
  width: 100%;
}

.el-upload-dragger {
  width: 100%;
  height: 200px;
}
</style>
