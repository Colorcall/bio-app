<template>
  <div class="connection-guard" :class="{ expanded: isExpanded }">
    <div class="guard-header" @click="isExpanded = !isExpanded">
      <div class="status-summary">
        <el-icon :class="overallStatusClass"><component :is="overallStatusIcon" /></el-icon>
        <span class="status-text">{{ overallStatusText }}</span>
      </div>
      <div class="status-badges">
        <el-tag
          v-for="dep in dependencies"
          :key="dep.name"
          :type="getTagType(dep.status)"
          size="small"
          effect="plain"
        >
          {{ dep.label }}
        </el-tag>
      </div>
      <el-icon class="expand-icon">
        <ArrowDown v-if="!isExpanded" />
        <ArrowUp v-else />
      </el-icon>
    </div>
    
    <transition name="slide">
      <div v-if="isExpanded" class="guard-details">
        <div class="dep-grid">
          <div
            v-for="dep in dependencies"
            :key="dep.name"
            class="dep-item"
            :class="dep.status"
          >
            <div class="dep-icon">
              <el-icon :size="20">
                <component :is="getDepIcon(dep.name)" />
              </el-icon>
            </div>
            <div class="dep-info">
              <div class="dep-name">{{ dep.label }}</div>
              <div class="dep-status">
                <span :class="['status-dot', dep.status]"></span>
                {{ getStatusText(dep.status) }}
                <span v-if="dep.latency_ms" class="latency">{{ dep.latency_ms.toFixed(1) }}ms</span>
              </div>
              <div v-if="dep.message && dep.status !== 'ok'" class="dep-message">
                {{ dep.message }}
              </div>
            </div>
          </div>
        </div>
        
        <div class="guard-actions">
          <el-button size="small" @click="refresh" :loading="loading">
            <el-icon><Refresh /></el-icon>
            刷新状态
          </el-button>
          <el-button v-if="hasErrors" size="small" type="danger" text @click="showTroubleshoot">
            <el-icon><QuestionFilled /></el-icon>
            故障排查
          </el-button>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import {
  ArrowDown, ArrowUp, Refresh, QuestionFilled,
  Connection, Coin, Box, Link, Cpu,
  CircleCheck, Warning, CircleClose
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { bioAiHttp } from '@/api/bio-ai/request'

interface Dependency {
  name: string
  label: string
  status: 'ok' | 'degraded' | 'down' | 'unknown'
  latency_ms?: number
  message?: string
}

const isExpanded = ref(false)
const loading = ref(false)
const dependencies = ref<Dependency[]>([
  { name: 'redis', label: 'Redis', status: 'unknown' },
  { name: 'mysql', label: 'MySQL', status: 'unknown' },
  { name: 'qdrant', label: 'Qdrant', status: 'unknown' },
  { name: 'java_api', label: 'Java API', status: 'unknown' }
])

let refreshInterval: ReturnType<typeof setInterval> | null = null

const overallStatusClass = computed(() => {
  const hasDown = dependencies.value.some(d => d.status === 'down')
  const hasDegraded = dependencies.value.some(d => d.status === 'degraded')
  const allOk = dependencies.value.every(d => d.status === 'ok')
  
  if (hasDown) return 'status-down'
  if (hasDegraded) return 'status-degraded'
  if (allOk) return 'status-ok'
  return 'status-unknown'
})

const overallStatusIcon = computed(() => {
  const hasDown = dependencies.value.some(d => d.status === 'down')
  const hasDegraded = dependencies.value.some(d => d.status === 'degraded')
  const allOk = dependencies.value.every(d => d.status === 'ok')
  
  if (hasDown) return CircleClose
  if (hasDegraded) return Warning
  if (allOk) return CircleCheck
  return Warning
})

const overallStatusText = computed(() => {
  const hasDown = dependencies.value.some(d => d.status === 'down')
  const hasDegraded = dependencies.value.some(d => d.status === 'degraded')
  const allOk = dependencies.value.every(d => d.status === 'ok')
  
  if (hasDown) return '部分服务不可用'
  if (hasDegraded) return '服务降级运行'
  if (allOk) return '所有服务正常'
  return '检查中...'
})

const hasErrors = computed(() => {
  return dependencies.value.some(d => d.status === 'down' || d.status === 'degraded')
})

const getTagType = (status: string) => {
  switch (status) {
    case 'ok': return 'success'
    case 'degraded': return 'warning'
    case 'down': return 'danger'
    default: return 'info'
  }
}

const getDepIcon = (name: string) => {
  switch (name) {
    case 'redis': return Connection
    case 'mysql': return Coin
    case 'qdrant': return Box
    case 'java_api': return Link
    case 'llm': return Cpu
    default: return Connection
  }
}

const getStatusText = (status: string) => {
  switch (status) {
    case 'ok': return '正常'
    case 'degraded': return '降级'
    case 'down': return '不可用'
    default: return '未知'
  }
}

const refresh = async () => {
  loading.value = true
  try {
    const res: any = await bioAiHttp.get('/ai-api/v1/health/ready')
    if (res.code === 0 && res.data?.deps) {
      const depsData = res.data.deps
      dependencies.value = dependencies.value.map(dep => ({
        ...dep,
        status: depsData[dep.name] || 'unknown'
      }))
    }
    
    // Also get config for more details
    const configRes: any = await bioAiHttp.get('/ai-api/v1/config')
    if (configRes.code === 0 && configRes.data?.deps) {
      const detailedDeps = configRes.data.deps
      dependencies.value = dependencies.value.map(dep => {
        const detail = detailedDeps[dep.name]
        if (detail) {
          return {
            ...dep,
            status: detail.status || dep.status,
            latency_ms: detail.latency_ms,
            message: detail.message
          }
        }
        return dep
      })
    }
  } catch (error: any) {
    ElMessage.error('获取服务状态失败')
    dependencies.value = dependencies.value.map(dep => ({
      ...dep,
      status: 'unknown',
      message: '无法连接到 AI 服务'
    }))
  } finally {
    loading.value = false
  }
}

const showTroubleshoot = () => {
  const downDeps = dependencies.value.filter(d => d.status === 'down' || d.status === 'degraded')
  const messages = downDeps.map(d => `• ${d.label}: ${d.message || '服务不可用'}`).join('\n')
  ElMessage({
    type: 'warning',
    message: `故障服务:\n${messages}\n\n请检查服务配置或联系管理员`,
    duration: 5000,
    showClose: true
  })
}

onMounted(() => {
  refresh()
  // Auto refresh every 30 seconds
  refreshInterval = setInterval(refresh, 30000)
})

onUnmounted(() => {
  if (refreshInterval) {
    clearInterval(refreshInterval)
  }
})
</script>

<style lang="scss" scoped>
.connection-guard {
  background: var(--el-bg-color);
  border-bottom: 1px solid var(--el-border-color-light);
  
  .guard-header {
    display: flex;
    align-items: center;
    padding: 8px 16px;
    cursor: pointer;
    transition: background 0.2s;
    
    &:hover {
      background: var(--el-fill-color-light);
    }
    
    .status-summary {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-right: 16px;
      
      .status-text {
        font-size: 13px;
        font-weight: 500;
      }
    }
    
    .status-badges {
      flex: 1;
      display: flex;
      gap: 8px;
    }
    
    .expand-icon {
      color: var(--el-text-color-secondary);
    }
  }
  
  .guard-details {
    padding: 16px;
    background: var(--el-fill-color-lighter);
    border-top: 1px solid var(--el-border-color-lighter);
    
    .dep-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
      gap: 12px;
      margin-bottom: 12px;
    }
    
    .dep-item {
      display: flex;
      gap: 12px;
      padding: 12px;
      background: var(--el-bg-color);
      border-radius: 8px;
      border: 1px solid var(--el-border-color-lighter);
      
      &.ok { border-left: 3px solid var(--el-color-success); }
      &.degraded { border-left: 3px solid var(--el-color-warning); }
      &.down { border-left: 3px solid var(--el-color-danger); }
      
      .dep-icon {
        color: var(--el-text-color-secondary);
      }
      
      .dep-info {
        flex: 1;
        
        .dep-name {
          font-weight: 500;
          font-size: 14px;
        }
        
        .dep-status {
          display: flex;
          align-items: center;
          gap: 6px;
          font-size: 12px;
          color: var(--el-text-color-secondary);
          margin-top: 4px;
          
          .status-dot {
            width: 6px;
            height: 6px;
            border-radius: 50%;
            
            &.ok { background: var(--el-color-success); }
            &.degraded { background: var(--el-color-warning); }
            &.down { background: var(--el-color-danger); }
            &.unknown { background: var(--el-text-color-placeholder); }
          }
          
          .latency {
            color: var(--el-text-color-placeholder);
          }
        }
        
        .dep-message {
          font-size: 11px;
          color: var(--el-color-danger);
          margin-top: 4px;
          word-break: break-all;
        }
      }
    }
    
    .guard-actions {
      display: flex;
      gap: 8px;
    }
  }
}

.status-ok { color: var(--el-color-success); }
.status-degraded { color: var(--el-color-warning); }
.status-down { color: var(--el-color-danger); }
.status-unknown { color: var(--el-text-color-placeholder); }

.slide-enter-active,
.slide-leave-active {
  transition: all 0.3s ease;
}

.slide-enter-from,
.slide-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}
</style>
