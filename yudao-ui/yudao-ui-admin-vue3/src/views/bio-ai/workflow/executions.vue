<template>
  <div class="workflow-executions">
    <el-card>
      <template #header>
        <div class="header">
          <div class="header-left">
            <el-icon :size="20" :color="'var(--el-color-primary)'"><Timer /></el-icon>
            <span class="title">执行记录</span>
          </div>
          <div class="header-right">
            <el-select v-model="statusFilter" placeholder="状态筛选" clearable style="width: 120px">
              <el-option label="全部" value="" />
              <el-option label="运行中" value="running" />
              <el-option label="已完成" value="completed" />
              <el-option label="失败" value="failed" />
              <el-option label="已取消" value="cancelled" />
            </el-select>
            <el-button @click="loadExecutions">
              <el-icon><Refresh /></el-icon>
              刷新
            </el-button>
            <el-button @click="$router.push('/bio-ai/workflow/list')">
              <el-icon><Back /></el-icon>
              返回列表
            </el-button>
          </div>
        </div>
      </template>

      <!-- 空状态 -->
      <el-empty v-if="!loading && filteredExecutions.length === 0" description="暂无执行记录" />

      <el-table v-else :data="filteredExecutions" v-loading="loading">
        <el-table-column label="工作流" min-width="220">
          <template #default="{ row }">
            <div class="workflow-cell">
              <el-icon :size="20" :color="'var(--el-color-primary)'"><Share /></el-icon>
              <span class="workflow-name">{{ row.workflowName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              <el-icon v-if="row.status === 'running'" class="is-loading"><Loading /></el-icon>
              <el-icon v-else-if="row.status === 'completed'"><CircleCheck /></el-icon>
              <el-icon v-else-if="row.status === 'failed'"><CircleClose /></el-icon>
              <el-icon v-else><Clock /></el-icon>
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="节点" width="80" align="center">
          <template #default="{ row }">
            <el-tag type="info" size="small">{{ row.nodeCount || 0 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="开始时间" width="160">
          <template #default="{ row }">
            <span class="time-text">{{ formatDate(row.startedAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="耗时" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.durationMs" type="success" size="small">
              {{ formatDuration(row.durationMs) }}
            </el-tag>
            <span v-else class="time-text">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewDetail(row.id)">
              <el-icon><View /></el-icon>
              详情
            </el-button>
            <el-button
              v-if="row.status === 'running'"
              link
              type="danger"
              @click="cancelExecution(row.id)"
            >
              <el-icon><Close /></el-icon>
              取消
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 执行详情抽屉 -->
    <el-drawer v-model="showDetail" title="执行详情" size="50%">
      <template v-if="executionDetail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="工作流">{{ executionDetail.workflowName }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="getStatusType(executionDetail.status)">
              {{ getStatusText(executionDetail.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ formatDate(executionDetail.startedAt) }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ formatDate(executionDetail.completedAt) }}</el-descriptions-item>
        </el-descriptions>

        <el-divider>节点执行</el-divider>

        <el-timeline>
          <el-timeline-item
            v-for="node in executionDetail.nodeExecutions"
            :key="node.nodeId"
            :type="getNodeStatusType(node.status)"
          >
            <div class="node-execution">
              <div class="node-header">
                <span class="node-name">{{ node.nodeName }}</span>
                <el-tag size="small" type="info">{{ node.nodeType }}</el-tag>
                <span class="node-duration" v-if="node.durationMs">
                  {{ node.durationMs }}ms
                </span>
              </div>
              <div v-if="node.error" class="node-error">
                {{ node.error }}
              </div>
            </div>
          </el-timeline-item>
        </el-timeline>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Timer, Refresh, Back, Share, Loading, CircleCheck, CircleClose, Clock, View, Close } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { WorkflowExecutionSummary, WorkflowExecutionVO } from '@/api/bio-ai/types'
import { WorkflowApi } from '@/api/bio-ai'

defineOptions({ name: 'BioAiWorkflowExecutions' })

const loading = ref(false)
const showDetail = ref(false)
const statusFilter = ref('')
const executions = ref<WorkflowExecutionSummary[]>([])
const executionDetail = ref<WorkflowExecutionVO | null>(null)

const filteredExecutions = computed(() => {
  if (!statusFilter.value) return executions.value
  return executions.value.filter(e => e.status === statusFilter.value)
})

const getStatusType = (status: string) => {
  const map: Record<string, string> = {
    pending: 'info', running: 'warning', waiting: 'warning',
    completed: 'success', failed: 'danger', cancelled: 'info', timeout: 'danger'
  }
  return map[status] || 'info'
}

const getStatusText = (status: string) => {
  const map: Record<string, string> = {
    pending: '等待中', running: '运行中', waiting: '等待确认',
    completed: '已完成', failed: '失败', cancelled: '已取消', timeout: '超时'
  }
  return map[status] || status
}

const getNodeStatusType = (status: string) => {
  const map: Record<string, string> = { completed: 'success', failed: 'danger', running: 'primary' }
  return map[status] || 'info'
}

const formatDate = (dateStr?: string) => {
  return dateStr ? new Date(dateStr).toLocaleString('zh-CN') : '-'
}

const formatDuration = (ms: number) => {
  if (ms < 1000) return `${ms}ms`
  return `${(ms / 1000).toFixed(2)}s`
}

const loadExecutions = async () => {
  loading.value = true
  try {
    const res = await WorkflowApi.getExecutionList({ limit: 50 })
    if (res.code === 0) executions.value = res.data
  } catch (error) {
    console.error('加载执行记录失败:', error)
  } finally {
    loading.value = false
  }
}

const viewDetail = async (id: string) => {
  try {
    const res = await WorkflowApi.getExecution(id)
    if (res.code === 0) {
      executionDetail.value = res.data
      showDetail.value = true
    }
  } catch (error) {
    ElMessage.error('加载详情失败')
  }
}

const cancelExecution = async (id: string) => {
  try {
    await WorkflowApi.cancelExecution(id)
    ElMessage.success('已取消')
    loadExecutions()
  } catch (error) {
    ElMessage.error('取消失败')
  }
}

onMounted(() => {
  loadExecutions()
})
</script>

<style lang="scss" scoped>
.workflow-executions {
  padding: 16px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-left {
      display: flex;
      align-items: center;
      gap: 8px;

      .title {
        font-weight: 500;
        font-size: 16px;
      }
    }

    .header-right {
      display: flex;
      align-items: center;
      gap: 12px;
    }
  }

  .workflow-cell {
    display: flex;
    align-items: center;
    gap: 8px;

    .workflow-name {
      font-weight: 500;
    }
  }

  .time-text {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }

  .node-execution {
    .node-header {
      display: flex;
      align-items: center;
      gap: 8px;

      .node-name {
        font-weight: 500;
      }

      .node-duration {
        color: var(--el-text-color-secondary);
        font-size: 12px;
      }
    }

    .node-error {
      margin-top: 8px;
      padding: 8px;
      background: var(--el-color-danger-light-9);
      color: var(--el-color-danger);
      border-radius: 4px;
      font-size: 13px;
    }
  }
}
</style>
