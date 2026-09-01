<template>
  <div class="jobs-panel">
    <div class="panel-header">
      <el-icon><Timer /></el-icon>
      <span>后台任务</span>
      <el-badge :value="runningCount" :hidden="runningCount === 0" type="primary" />
      <el-button size="small" text @click="refresh" :loading="loading">
        <el-icon><Refresh /></el-icon>
      </el-button>
    </div>
    
    <div v-if="jobs.length === 0" class="empty-state">
      <el-icon :size="32" color="#c0c4cc"><Finished /></el-icon>
      <p>暂无后台任务</p>
    </div>
    
    <div v-else class="jobs-list">
      <div
        v-for="job in jobs"
        :key="job.id"
        class="job-item"
        :class="job.status"
      >
        <div class="job-header">
          <el-icon :class="['job-icon', job.status]">
            <component :is="getStatusIcon(job.status)" />
          </el-icon>
          <span class="job-type">{{ getJobTypeLabel(job.type) }}</span>
          <el-tag :type="getStatusTagType(job.status)" size="small">
            {{ getStatusLabel(job.status) }}
          </el-tag>
        </div>
        
        <div v-if="job.progress !== undefined && job.status === 'running'" class="job-progress">
          <el-progress :percentage="job.progress" :stroke-width="4" />
        </div>
        
        <div class="job-meta">
          <span v-if="job.createdAt">{{ formatTime(job.createdAt) }}</span>
          <span v-if="job.error" class="job-error">{{ job.error }}</span>
        </div>
        
        <div class="job-actions">
          <el-button
            v-if="job.status === 'failed'"
            size="small"
            text
            type="primary"
            @click="retryJob(job.id)"
          >
            重试
          </el-button>
          <el-button
            v-if="job.status === 'running' || job.status === 'pending'"
            size="small"
            text
            type="danger"
            @click="cancelJob(job.id)"
          >
            取消
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { Timer, Refresh, Finished, Loading, CircleCheck, CircleClose, Clock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { bioAiHttp } from '@/api/bio-ai/request'

interface Job {
  id: string
  type: string
  status: 'pending' | 'running' | 'success' | 'failed' | 'canceled'
  progress?: number
  error?: string
  createdAt?: string
  completedAt?: string
}

const jobs = ref<Job[]>([])
const loading = ref(false)
let pollInterval: ReturnType<typeof setInterval> | null = null

const runningCount = computed(() => {
  return jobs.value.filter(j => j.status === 'running' || j.status === 'pending').length
})

const getStatusIcon = (status: string) => {
  switch (status) {
    case 'pending': return Clock
    case 'running': return Loading
    case 'success': return CircleCheck
    case 'failed': return CircleClose
    case 'canceled': return CircleClose
    default: return Clock
  }
}

const getStatusTagType = (status: string) => {
  switch (status) {
    case 'pending': return 'info'
    case 'running': return 'primary'
    case 'success': return 'success'
    case 'failed': return 'danger'
    case 'canceled': return 'warning'
    default: return 'info'
  }
}

const getStatusLabel = (status: string) => {
  switch (status) {
    case 'pending': return '等待中'
    case 'running': return '执行中'
    case 'success': return '已完成'
    case 'failed': return '失败'
    case 'canceled': return '已取消'
    default: return status
  }
}

const getJobTypeLabel = (type: string) => {
  switch (type) {
    case 'document_process': return '文档处理'
    case 'report_generate': return '报告生成'
    case 'workflow_execute': return '工作流执行'
    case 'knowledge_sync': return '知识库同步'
    default: return type
  }
}

const formatTime = (dateStr: string) => {
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  return date.toLocaleDateString()
}

const refresh = async () => {
  loading.value = true
  try {
    const res: any = await bioAiHttp.get('/ai-api/v1/jobs', { limit: 20 })
    if (res.code === 0 && res.data) {
      jobs.value = res.data.items || res.data || []
    }
  } catch (error) {
    console.error('Failed to load jobs:', error)
  } finally {
    loading.value = false
  }
}

const retryJob = async (jobId: string) => {
  try {
    const res: any = await bioAiHttp.post(`/ai-api/v1/jobs/${jobId}/retry`)
    if (res.code === 0) {
      ElMessage.success('任务已重新提交')
      refresh()
    }
  } catch (error) {
    ElMessage.error('重试失败')
  }
}

const cancelJob = async (jobId: string) => {
  try {
    const res: any = await bioAiHttp.post(`/ai-api/v1/jobs/${jobId}/cancel`)
    if (res.code === 0) {
      ElMessage.success('任务已取消')
      refresh()
    }
  } catch (error) {
    ElMessage.error('取消失败')
  }
}

onMounted(() => {
  refresh()
  pollInterval = setInterval(refresh, 10000)
})

onUnmounted(() => {
  if (pollInterval) {
    clearInterval(pollInterval)
  }
})
</script>

<style lang="scss" scoped>
.jobs-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  
  .panel-header {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px 16px;
    border-bottom: 1px solid var(--el-border-color-light);
    font-weight: 500;
    font-size: 14px;
    
    .el-button {
      margin-left: auto;
    }
  }
  
  .empty-state {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    color: var(--el-text-color-secondary);
    
    p {
      margin-top: 8px;
      font-size: 13px;
    }
  }
  
  .jobs-list {
    flex: 1;
    overflow-y: auto;
    padding: 12px;
  }
  
  .job-item {
    padding: 12px;
    background: var(--el-fill-color-lighter);
    border-radius: 8px;
    margin-bottom: 10px;
    border-left: 3px solid var(--el-border-color);
    
    &.running { border-left-color: var(--el-color-primary); }
    &.success { border-left-color: var(--el-color-success); }
    &.failed { border-left-color: var(--el-color-danger); }
    &.pending { border-left-color: var(--el-color-info); }
    
    &:last-child {
      margin-bottom: 0;
    }
    
    .job-header {
      display: flex;
      align-items: center;
      gap: 8px;
      
      .job-icon {
        &.running { color: var(--el-color-primary); animation: spin 1s linear infinite; }
        &.success { color: var(--el-color-success); }
        &.failed { color: var(--el-color-danger); }
      }
      
      .job-type {
        font-size: 13px;
        font-weight: 500;
      }
    }
    
    .job-progress {
      margin: 8px 0;
    }
    
    .job-meta {
      display: flex;
      justify-content: space-between;
      font-size: 11px;
      color: var(--el-text-color-placeholder);
      margin-top: 8px;
      
      .job-error {
        color: var(--el-color-danger);
        max-width: 150px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }
    
    .job-actions {
      margin-top: 8px;
      display: flex;
      gap: 8px;
    }
  }
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}
</style>
