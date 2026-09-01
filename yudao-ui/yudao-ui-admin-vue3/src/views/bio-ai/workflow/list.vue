<template>
  <div class="workflow-list">
    <el-card>
      <template #header>
        <div class="header">
          <div class="header-left">
            <el-icon :size="20" :color="'var(--el-color-primary)'"><Share /></el-icon>
            <span class="title">工作流管理</span>
            <el-tag type="success" size="small">AI自动化</el-tag>
          </div>
          <div class="header-right">
            <el-input
              v-model="searchKey"
              placeholder="搜索工作流..."
              clearable
              style="width: 200px"
              @keyup.enter="loadWorkflows"
              @clear="loadWorkflows"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <el-button @click="$router.push('/bio-ai/workflow/marketplace')">
              <el-icon><Shop /></el-icon>
              模板市场
            </el-button>
            <el-button @click="$router.push('/bio-ai/workflow/jobs')">
              <el-icon><Monitor /></el-icon>
              任务监控
            </el-button>
            <el-button @click="$router.push('/bio-ai/workflow/executions')">
              <el-icon><Timer /></el-icon>
              执行记录
            </el-button>
            <el-button type="primary" @click="$router.push('/bio-ai/workflow/designer')">
              <el-icon><Plus /></el-icon>
              新建工作流
            </el-button>
          </div>
        </div>
      </template>

      <!-- 空状态 -->
      <el-empty v-if="!loading && filteredWorkflows.length === 0" description="暂无工作流">
        <el-button type="primary" @click="$router.push('/bio-ai/workflow/designer')">
          创建第一个工作流
        </el-button>
      </el-empty>

      <el-table v-else :data="filteredWorkflows" v-loading="loading">
        <el-table-column label="工作流信息" min-width="280">
          <template #default="{ row }">
            <div class="workflow-info">
              <el-icon class="workflow-icon" :size="32" :color="getStatusColor(row.status)">
                <Share />
              </el-icon>
              <div class="workflow-detail">
                <div class="workflow-name">{{ row.name }}</div>
                <div class="workflow-desc">{{ row.description || '暂无描述' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="节点" width="80" align="center">
          <template #default="{ row }">
            <el-tag type="info" size="small">{{ row.nodes?.length || 0 }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              <el-icon v-if="row.status === 'active'"><CircleCheck /></el-icon>
              <el-icon v-else-if="row.status === 'draft'"><Edit /></el-icon>
              <el-icon v-else><Warning /></el-icon>
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="执行统计" width="140" align="center">
          <template #default="{ row }">
            <div class="exec-stats">
              <span class="total">{{ row.executionCount || 0 }} 次</span>
              <span class="success" v-if="row.successCount">
                <el-icon :color="'var(--el-color-success)'"><Check /></el-icon>
                {{ row.successCount }}
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" width="160">
          <template #default="{ row }">
            <span class="time-text">{{ formatDate(row.updatedAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="editWorkflow(row.id)">
              <el-icon><Edit /></el-icon>
            </el-button>
            <el-button link type="success" @click="executeWorkflow(row.id)" :disabled="row.status !== 'active'">
              <el-icon><VideoPlay /></el-icon>
            </el-button>
            <el-button
              link
              :type="row.status === 'active' ? 'warning' : 'success'"
              @click="toggleStatus(row)"
            >
              <el-icon v-if="row.status === 'active'"><VideoPause /></el-icon>
              <el-icon v-else><VideoPlay /></el-icon>
            </el-button>
            <el-button link type="danger" @click="deleteWorkflow(row.id)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Plus, Search, Timer, Share, CircleCheck, Edit, Warning, Check, VideoPlay, VideoPause, Delete, Shop, Monitor } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { WorkflowVO } from '@/api/bio-ai/types'
import { WorkflowApi } from '@/api/bio-ai'

defineOptions({ name: 'BioAiWorkflowList' })

const router = useRouter()
const loading = ref(false)
const searchKey = ref('')
const workflows = ref<WorkflowVO[]>([])

const filteredWorkflows = computed(() => {
  if (!searchKey.value) return workflows.value
  const key = searchKey.value.toLowerCase()
  return workflows.value.filter(w => 
    w.name.toLowerCase().includes(key) || 
    w.description?.toLowerCase().includes(key)
  )
})

const getStatusType = (status: string) => {
  const map: Record<string, string> = { draft: 'info', active: 'success', disabled: 'warning', archived: 'danger' }
  return map[status] || 'info'
}

const getStatusColor = (status: string) => {
  const map: Record<string, string> = {
    draft: 'var(--el-color-info)',
    active: 'var(--el-color-success)',
    disabled: 'var(--el-color-warning)',
    archived: 'var(--el-color-danger)'
  }
  return map[status] || 'var(--el-color-info)'
}

const getStatusText = (status: string) => {
  const map: Record<string, string> = { draft: '草稿', active: '已激活', disabled: '已禁用', archived: '已归档' }
  return map[status] || status
}

const formatDate = (dateStr: string) => new Date(dateStr).toLocaleString('zh-CN')

const loadWorkflows = async () => {
  loading.value = true
  try {
    const res = await WorkflowApi.getWorkflowList()
    if (res.code === 0) workflows.value = res.data
  } catch (error) {
    console.error('加载工作流失败:', error)
  } finally {
    loading.value = false
  }
}

const editWorkflow = (id: string) => {
  router.push(`/bio-ai/workflow/designer/${id}`)
}

const executeWorkflow = async (id: string) => {
  try {
    const res = await WorkflowApi.executeWorkflow(id, { asyncMode: true })
    if (res.code === 0) {
      ElMessage.success('工作流已开始执行')
      router.push('/bio-ai/workflow/executions')
    }
  } catch (error) {
    ElMessage.error('执行失败')
  }
}

const toggleStatus = async (workflow: WorkflowVO) => {
  try {
    if (workflow.status === 'active') {
      await WorkflowApi.disableWorkflow(workflow.id)
    } else {
      await WorkflowApi.activateWorkflow(workflow.id)
    }
    ElMessage.success('操作成功')
    loadWorkflows()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const deleteWorkflow = async (id: string) => {
  try {
    await ElMessageBox.confirm('确定删除该工作流吗？', '确认', { type: 'warning' })
    await WorkflowApi.deleteWorkflow(id)
    ElMessage.success('删除成功')
    loadWorkflows()
  } catch (error: any) {
    if (error !== 'cancel') ElMessage.error('删除失败')
  }
}

onMounted(() => {
  loadWorkflows()
})
</script>

<style lang="scss" scoped>
.workflow-list {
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

  .workflow-info {
    display: flex;
    align-items: center;
    gap: 12px;

    .workflow-icon {
      flex-shrink: 0;
    }

    .workflow-detail {
      .workflow-name {
        font-weight: 500;
        margin-bottom: 4px;
      }

      .workflow-desc {
        font-size: 12px;
        color: var(--el-text-color-secondary);
      }
    }
  }

  .exec-stats {
    display: flex;
    flex-direction: column;
    gap: 2px;

    .total {
      color: var(--el-text-color-regular);
    }

    .success {
      display: flex;
      align-items: center;
      gap: 2px;
      font-size: 12px;
      color: var(--el-color-success);
    }
  }

  .time-text {
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }
}
</style>
