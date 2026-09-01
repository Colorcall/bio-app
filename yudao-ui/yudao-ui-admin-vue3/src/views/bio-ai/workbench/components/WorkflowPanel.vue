<template>
  <div class="workflow-panel">
    <div class="panel-header">
      <el-select v-model="selectedWorkflow" placeholder="选择工作流" style="width: 240px">
        <el-option v-for="wf in workflows" :key="wf.id" :label="wf.name" :value="wf.id" />
      </el-select>
      <el-button type="primary" @click="executeWorkflow" :loading="executing" :disabled="!selectedWorkflow">
        <el-icon><VideoPlay /></el-icon>
        执行
      </el-button>
    </div>

    <div v-if="currentExecution" class="execution-status">
      <div class="status-header">
        <span>执行状态</span>
        <el-tag :type="getStatusType(currentExecution.status)" size="small">
          {{ getStatusLabel(currentExecution.status) }}
        </el-tag>
      </div>
      
      <div class="node-list">
        <div v-for="node in currentExecution.nodeExecutions" :key="node.nodeId" :class="['node-item', node.status]">
          <div class="node-header">
            <el-icon :class="['node-icon', node.status]">
              <Loading v-if="node.status === 'running'" />
              <CircleCheck v-else-if="node.status === 'success'" />
              <CircleClose v-else-if="node.status === 'failed'" />
              <Clock v-else />
            </el-icon>
            <span class="node-name">{{ node.nodeName }}</span>
            <span v-if="node.durationMs" class="node-duration">{{ node.durationMs }}ms</span>
          </div>
          <div v-if="node.status === 'failed' && node.error" class="node-error">{{ node.error }}</div>
        </div>
      </div>
    </div>

    <div v-else class="empty-state">
      <el-icon :size="48"><Share /></el-icon>
      <p>选择工作流并执行</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { VideoPlay, Loading, CircleCheck, CircleClose, Clock, Share } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { WorkflowApi } from '@/api/bio-ai'

const emit = defineEmits<{ (e: 'execution-update', execution: any): void }>()

const workflows = ref<any[]>([])
const selectedWorkflow = ref('')
const executing = ref(false)
const currentExecution = ref<any>(null)

const getStatusType = (status: string) => {
  const map: Record<string, string> = { completed: 'success', failed: 'danger', running: 'primary' }
  return map[status] || 'info'
}

const getStatusLabel = (status: string) => {
  const map: Record<string, string> = { pending: '等待中', running: '执行中', completed: '已完成', failed: '失败' }
  return map[status] || status
}

const loadWorkflows = async () => {
  try {
    const res: any = await WorkflowApi.getWorkflowList()
    workflows.value = res?.data?.items || res?.data || res || []
  } catch (error) {
    console.error('Failed to load workflows:', error)
  }
}

const executeWorkflow = async () => {
  if (!selectedWorkflow.value) return
  executing.value = true
  try {
    const res: any = await WorkflowApi.executeWorkflow(selectedWorkflow.value, {})
    currentExecution.value = res?.data || res
    emit('execution-update', currentExecution.value)
  } catch (error: any) {
    ElMessage.error(error.message || '执行失败')
  } finally {
    executing.value = false
  }
}

onMounted(() => { loadWorkflows() })
</script>

<style lang="scss" scoped>
.workflow-panel {
  .panel-header { display: flex; gap: 12px; margin-bottom: 16px; }
  .execution-status { background: var(--el-bg-color); border-radius: 8px; padding: 16px; }
  .status-header { display: flex; justify-content: space-between; margin-bottom: 16px; font-weight: 500; }
  .node-item { padding: 12px; background: var(--el-fill-color-lighter); border-radius: 6px; margin-bottom: 8px; border-left: 3px solid var(--el-border-color);
    &.running { border-left-color: var(--el-color-primary); }
    &.success { border-left-color: var(--el-color-success); }
    &.failed { border-left-color: var(--el-color-danger); }
  }
  .node-header { display: flex; align-items: center; gap: 8px;
    .node-icon { &.running { color: var(--el-color-primary); animation: spin 1s linear infinite; } &.success { color: var(--el-color-success); } &.failed { color: var(--el-color-danger); } }
    .node-name { flex: 1; font-size: 13px; }
    .node-duration { font-size: 11px; color: var(--el-text-color-secondary); }
  }
  .node-error { margin-top: 8px; font-size: 12px; color: var(--el-color-danger); }
  .empty-state { text-align: center; padding: 40px; color: var(--el-text-color-secondary); p { margin-top: 12px; } }
}
@keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
</style>
