<template>
  <div class="job-monitor">
    <el-card>
      <template #header>
        <div class="header">
          <div class="header-left">
            <el-icon :size="20" color="var(--el-color-primary)"><Timer /></el-icon>
            <span class="title">任务监控</span>
            <el-tag v-if="connected" type="success" size="small" effect="light">
              <el-icon><Connection /></el-icon> 实时
            </el-tag>
            <el-tag v-else type="info" size="small" effect="light">离线</el-tag>
          </div>
          <div class="header-right">
            <el-select v-model="statusFilter" placeholder="状态筛选" clearable style="width: 140px">
              <el-option label="等待中" value="pending" />
              <el-option label="执行中" value="running" />
              <el-option label="已完成" value="completed" />
              <el-option label="失败" value="failed" />
              <el-option label="已取消" value="cancelled" />
            </el-select>
            <el-button @click="loadJobs" :loading="loading">
              <el-icon><Refresh /></el-icon>
              刷新
            </el-button>
          </div>
        </div>
      </template>

      <el-empty v-if="!loading && filteredJobs.length === 0" description="暂无任务" />

      <el-table v-else :data="filteredJobs" v-loading="loading" stripe>
        <el-table-column label="任务ID" width="220" prop="job_id" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="mono">{{ row.job_id }}</span>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="160" prop="job_type">
          <template #default="{ row }">
            <el-tag size="small">{{ row.job_type || '-' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="进度" width="180">
          <template #default="{ row }">
            <el-progress
              v-if="row.status === 'running'"
              :percentage="row.progress || 0"
              :stroke-width="14"
              :status="row.progress >= 100 ? 'success' : ''"
              :text-inside="true"
            />
            <span v-else-if="row.status === 'completed'" class="text-success">100%</span>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">
            <span class="time-text">{{ formatDate(row.created_at) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="错误信息" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.error" class="text-danger">{{ row.error }}</span>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="center" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'pending' || row.status === 'running'"
              link type="warning"
              @click="handleCancel(row.job_id)"
            >
              取消
            </el-button>
            <el-button
              v-if="row.status === 'failed'"
              link type="primary"
              @click="handleRetry(row.job_id)"
            >
              重试
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { Timer, Connection, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { WorkflowApi } from '@/api/bio-ai'
import { useBioAiWebSocket } from '@/composables/useBioAiWebSocket'

defineOptions({ name: 'BioAiJobMonitor' })

const loading = ref(false)
const statusFilter = ref('')
const jobs = ref<any[]>([])

const { connected, messages, connect, disconnect } = useBioAiWebSocket()

const filteredJobs = computed(() => {
  if (!statusFilter.value) return jobs.value
  return jobs.value.filter(j => j.status === statusFilter.value)
})

const getStatusType = (status: string) => {
  const map: Record<string, string> = {
    pending: 'info', running: '', completed: 'success', failed: 'danger', cancelled: 'warning'
  }
  return map[status] || 'info'
}

const getStatusText = (status: string) => {
  const map: Record<string, string> = {
    pending: '等待中', running: '执行中', completed: '已完成', failed: '失败', cancelled: '已取消'
  }
  return map[status] || status
}

const formatDate = (dateStr: string) => {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN')
}

const loadJobs = async () => {
  loading.value = true
  try {
    const res = await WorkflowApi.getJobList({ limit: 50 })
    if (res.code === 0) {
      jobs.value = res.data || []
    }
  } catch {
    ElMessage.error('加载任务列表失败')
  } finally {
    loading.value = false
  }
}

const handleCancel = async (jobId: string) => {
  try {
    await ElMessageBox.confirm('确定取消该任务？', '确认', { type: 'warning' })
    const res = await WorkflowApi.cancelJob(jobId)
    if (res.code === 0) {
      ElMessage.success('任务已取消')
      loadJobs()
    }
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const handleRetry = async (jobId: string) => {
  try {
    const res = await WorkflowApi.retryJob(jobId)
    if (res.code === 0) {
      ElMessage.success('已重新提交任务')
      loadJobs()
    }
  } catch {
    ElMessage.error('重试失败')
  }
}

// Auto-refresh via WebSocket messages
let refreshDebounce: ReturnType<typeof setTimeout> | null = null
const watchWsMessages = () => {
  const unwatch = watch(messages, () => {
    if (refreshDebounce) clearTimeout(refreshDebounce)
    refreshDebounce = setTimeout(() => loadJobs(), 2000)
  }, { deep: true })
  return unwatch
}

let unwatchFn: (() => void) | null = null

onMounted(() => {
  loadJobs()
  connect()
  unwatchFn = watchWsMessages()
})

onUnmounted(() => {
  disconnect()
  if (unwatchFn) unwatchFn()
  if (refreshDebounce) clearTimeout(refreshDebounce)
})
</script>

<style lang="scss" scoped>
.job-monitor {
  padding: 16px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-left {
      display: flex;
      align-items: center;
      gap: 8px;
      .title { font-weight: 500; font-size: 16px; }
    }

    .header-right {
      display: flex;
      gap: 12px;
      align-items: center;
    }
  }

  .mono {
    font-family: 'Courier New', Courier, monospace;
    font-size: 12px;
  }

  .text-success { color: var(--el-color-success); }
  .text-danger { color: var(--el-color-danger); font-size: 13px; }
  .text-muted { color: var(--el-text-color-placeholder); }
  .time-text { font-size: 13px; color: var(--el-text-color-secondary); }
}
</style>
