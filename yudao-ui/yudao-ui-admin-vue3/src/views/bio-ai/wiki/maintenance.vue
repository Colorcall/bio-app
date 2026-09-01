<template>
  <div class="maintenance-container">
    <!-- Page Header -->
    <el-card shadow="never">
      <div class="page-header">
        <div class="header-title-group">
          <el-icon :size="22" style="color: var(--el-color-primary)"><Setting /></el-icon>
          <div>
            <h2 class="page-title">Wiki 维护管理</h2>
            <p class="page-subtitle">检测并修复知识库中的质量问题</p>
          </div>
        </div>
      </div>
    </el-card>

    <!-- Control Panel -->
    <el-card shadow="never">
      <div class="control-grid">
        <div class="control-item">
          <div class="control-label">检查范围</div>
          <el-select v-model="lintScope" style="width: 180px">
            <el-option label="全部检查" value="all" />
            <el-option label="过期页面" value="stale" />
            <el-option label="孤立页面" value="orphan" />
            <el-option label="失效链接" value="broken_link" />
            <el-option label="低质量页面" value="low_quality" />
            <el-option label="重复 Slug" value="duplicate" />
          </el-select>
        </div>
        <div class="control-item">
          <div class="control-label">修复模式</div>
          <div class="fix-mode-row">
            <el-switch v-model="autoFix" active-text="自动修复" inactive-text="仅报告" />
            <span class="fix-mode-hint">{{ autoFix ? '将自动尝试修复发现的问题' : '仅生成问题报告，不做修改' }}</span>
          </div>
        </div>
        <div style="margin-left: auto; display: flex; align-items: flex-end">
          <el-button type="primary" :icon="VideoPlay" :loading="running" size="large" @click="runLint">
            {{ running ? '检查中...' : '运行检查' }}
          </el-button>
        </div>
      </div>
    </el-card>

    <!-- Results -->
    <template v-if="lintResult">
      <!-- Summary cards -->
      <div class="summary-grid">
        <el-card shadow="never" :class="lintResult.total_issues > 0 ? 'issue-card-warn' : 'issue-card-ok'">
          <div class="stat-inner">
            <div class="stat-icon-wrap" :class="lintResult.total_issues > 0 ? 'icon-danger' : 'icon-success'">
              <el-icon :size="20"><Warning /></el-icon>
            </div>
            <div>
              <div class="stat-value" :style="{ color: lintResult.total_issues > 0 ? 'var(--el-color-danger)' : 'var(--el-color-success)' }">
                {{ lintResult.total_issues }}
              </div>
              <div class="stat-label">发现问题</div>
            </div>
          </div>
        </el-card>
        <el-card shadow="never">
          <div class="stat-inner">
            <div class="stat-icon-wrap icon-success">
              <el-icon :size="20"><Select /></el-icon>
            </div>
            <div>
              <div class="stat-value" style="color: var(--el-color-success)">{{ lintResult.fixed_count }}</div>
              <div class="stat-label">已修复</div>
            </div>
          </div>
        </el-card>
        <el-card shadow="never">
          <div class="stat-inner">
            <div class="stat-icon-wrap icon-primary">
              <el-icon :size="20"><Search /></el-icon>
            </div>
            <div>
              <div class="stat-value" style="color: var(--el-color-primary); font-size: 18px">{{ scopeLabel }}</div>
              <div class="stat-label">检查范围</div>
            </div>
          </div>
        </el-card>
      </div>

      <!-- Issue Table -->
      <el-card v-if="lintResult.issues.length" shadow="never">
        <template #header>
          <div class="card-header">
            <span class="card-title">问题列表</span>
            <el-tag type="danger" size="small">{{ lintResult.issues.length }} 项</el-tag>
          </div>
        </template>
        <el-table :data="lintResult.issues" style="width: 100%">
          <el-table-column prop="severity" label="严重程度" width="110">
            <template #default="{ row }">
              <el-tag :type="severityTagType(row.severity)" size="small">{{ severityLabel(row.severity) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="issue_type" label="问题类型" width="150">
            <template #default="{ row }">
              <el-tag :type="issueTagType(row.issue_type)" size="small">{{ issueTypeLabel(row.issue_type) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="slug" label="页面路径" width="200">
            <template #default="{ row }">
              <el-tag size="small" type="info" class="slug-tag">/{{ row.slug }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="message" label="问题描述" min-width="280">
            <template #default="{ row }">
              <span style="font-size: 13px; color: var(--el-text-color-regular)">{{ row.message }}</span>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <!-- All-clear empty state -->
      <el-card v-else shadow="never">
        <el-empty description="知识库健康状态良好，未发现任何问题" :image-size="80">
          <template #description>
            <div>
              <p style="font-weight: 600; color: var(--el-color-success); margin-bottom: 4px">知识库健康状态良好</p>
              <p style="font-size: 13px; color: var(--el-text-color-secondary)">未发现任何问题，Wiki 内容质量符合标准</p>
            </div>
          </template>
        </el-empty>
      </el-card>
    </template>

    <!-- Initial State -->
    <el-card v-else-if="!running" shadow="never">
      <el-empty :image-size="80">
        <template #description>
          <div style="text-align: center">
            <p style="font-size: 15px; font-weight: 600; color: var(--el-text-color-primary); margin-bottom: 6px">选择检查范围并运行扫描</p>
            <p style="font-size: 13px; color: var(--el-text-color-secondary)">系统将自动分析 Wiki 知识库，找出过期页面、孤立内容、失效链接等质量问题</p>
          </div>
        </template>
        <div class="check-types">
          <el-tag v-for="ct in checkTypes" :key="ct.key" :type="ct.tagType" size="small">{{ ct.label }}</el-tag>
        </div>
      </el-empty>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Setting, VideoPlay, Warning, Select, Search } from '@element-plus/icons-vue'
import { runWikiLint, type WikiLintResponse } from '@/api/bio-ai/wiki'

const lintScope = ref('all')
const autoFix = ref(false)
const running = ref(false)
const lintResult = ref<WikiLintResponse | null>(null)

const checkTypes = [
  { key: 'stale',        label: '过期页面',   tagType: 'warning' as const },
  { key: 'orphan',       label: '孤立页面',   tagType: 'info' as const    },
  { key: 'broken_link',  label: '失效链接',   tagType: 'danger' as const  },
  { key: 'low_quality',  label: '低质量内容', tagType: 'warning' as const },
  { key: 'duplicate',    label: '重复 Slug',  tagType: '' as const        },
]

const scopeLabel = computed(() => {
  const map: Record<string, string> = {
    all: '全部', stale: '过期', orphan: '孤立', broken_link: '失效链接',
    low_quality: '低质量', duplicate: '重复',
  }
  return map[lintScope.value] || lintScope.value
})

const runLint = async () => {
  running.value = true
  lintResult.value = null
  try {
    const res = await runWikiLint({ fix: autoFix.value, scope: lintScope.value })
    if (res.code === 0) {
      lintResult.value = res.data
      if (res.data.total_issues === 0) {
        ElMessage.success('检查完成：未发现问题')
      } else {
        ElMessage.warning(`检查完成：发现 ${res.data.total_issues} 个问题`)
      }
    } else {
      ElMessage.error(res.msg || '检查失败')
    }
  } catch (e: any) {
    ElMessage.error('维护检查失败: ' + (e.message || e))
  } finally {
    running.value = false
  }
}

const issueTypeLabel = (t: string) => {
  const map: Record<string, string> = {
    stale: '过期页面', orphan: '孤立页面', broken_link: '失效链接',
    low_quality: '低质量内容', duplicate: '重复 Slug',
  }
  return map[t] || t
}

const issueTagType = (t: string): '' | 'success' | 'warning' | 'info' | 'danger' => {
  const map: Record<string, '' | 'success' | 'warning' | 'info' | 'danger'> = {
    stale: 'warning', orphan: 'info', broken_link: 'danger', low_quality: 'warning', duplicate: '',
  }
  return map[t] || 'info'
}

const severityLabel = (s: string) => {
  const map: Record<string, string> = { high: '严重', medium: '中等', low: '轻微' }
  return map[s] || s
}

const severityTagType = (s: string): '' | 'success' | 'warning' | 'info' | 'danger' => {
  const map: Record<string, '' | 'success' | 'warning' | 'info' | 'danger'> = {
    high: 'danger', medium: 'warning', low: 'info',
  }
  return map[s] || 'info'
}
</script>

<style scoped>
.maintenance-container {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-header {
  display: flex;
  align-items: center;
}

.header-title-group {
  display: flex;
  align-items: center;
  gap: 12px;
}

.page-title {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: var(--el-text-color-primary);
  line-height: 1.3;
}

.page-subtitle {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.control-grid {
  display: flex;
  align-items: flex-end;
  gap: 24px;
  flex-wrap: wrap;
}

.control-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.control-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--el-text-color-secondary);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}

.fix-mode-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 4px 0;
}

.fix-mode-hint {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}

/* Summary grid */
.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.stat-inner {
  display: flex;
  align-items: center;
  gap: 14px;
}

.stat-icon-wrap {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.icon-danger  { background: var(--el-color-danger-light-9);  color: var(--el-color-danger); }
.icon-success { background: var(--el-color-success-light-9); color: var(--el-color-success); }
.icon-primary { background: var(--el-color-primary-light-9); color: var(--el-color-primary); }

.stat-value {
  font-size: 26px;
  font-weight: 700;
  color: var(--el-text-color-primary);
  line-height: 1;
}

.stat-label {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-top: 4px;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 10px;
}

.card-title {
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.slug-tag {
  font-family: 'SFMono-Regular', Consolas, monospace;
  font-size: 11px;
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.check-types {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
  margin-top: 8px;
}
</style>
