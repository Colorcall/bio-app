<template>
  <div class="report-diff">
    <el-card class="diff-card">
      <template #header>
        <div class="diff-header">
          <div class="header-left">
            <el-button text @click="$router.back()">
              <el-icon><ArrowLeft /></el-icon>
            </el-button>
            <span class="title">报告对比</span>
          </div>
          <div class="header-right">
            <el-radio-group v-model="diffMode" size="small">
              <el-radio-button value="side-by-side">
                <el-icon><Grid /></el-icon>
                并排对比
              </el-radio-button>
              <el-radio-button value="unified">
                <el-icon><Document /></el-icon>
                统一视图
              </el-radio-button>
            </el-radio-group>
          </div>
        </div>
      </template>

      <!-- 版本选择 -->
      <div class="version-selector">
        <div class="version-item">
          <span class="label">当前版本</span>
          <el-select v-model="currentVersion" style="width: 200px" @change="loadVersion">
            <el-option
              v-for="v in versions"
              :key="v.id"
              :label="`${v.name} (${formatDate(v.createdAt)})`"
              :value="v.id"
            />
          </el-select>
        </div>

        <el-icon class="compare-arrow"><DArrowRight /></el-icon>

        <div class="version-item">
          <span class="label">对比版本</span>
          <el-select v-model="compareVersion" style="width: 200px" @change="loadCompareVersion">
            <el-option
              v-for="v in versions"
              :key="v.id"
              :label="`${v.name} (${formatDate(v.createdAt)})`"
              :value="v.id"
              :disabled="v.id === currentVersion"
            />
          </el-select>
        </div>
      </div>

      <!-- 差异统计 -->
      <div class="diff-stats" v-if="diffResult">
        <el-tag :type="diffResult.additions > 0 ? 'success' : 'info'">
          +{{ diffResult.additions }} 新增
        </el-tag>
        <el-tag :type="diffResult.deletions > 0 ? 'danger' : 'info'">
          {{ diffResult.deletions }} 删除
        </el-tag>
        <el-tag :type="diffResult.changes > 0 ? 'warning' : 'info'">
          ~{{ diffResult.changes }} 修改
        </el-tag>
        <span class="changed-sections" v-if="diffResult.changedSections?.length">
          <el-divider direction="vertical" />
          <span>变更章节:</span>
          <el-tag
            v-for="sec in diffResult.changedSections"
            :key="sec"
            size="small"
            type="info"
          >
            {{ sec }}
          </el-tag>
        </span>
      </div>

      <!-- 差异内容 -->
      <div class="diff-content" v-loading="loading">
        <div v-if="diffMode === 'side-by-side'" class="side-by-side">
          <div class="diff-pane old">
            <div class="pane-header">
              <span class="pane-title">{{ getVersionName(currentVersion) }}</span>
            </div>
            <div class="pane-content" v-html="oldContentHtml"></div>
          </div>

          <div class="diff-pane new">
            <div class="pane-header">
              <span class="pane-title">{{ getVersionName(compareVersion) }}</span>
            </div>
            <div class="pane-content" v-html="newContentHtml"></div>
          </div>
        </div>

        <div v-else class="unified-view">
          <div class="unified-content" v-html="unifiedDiffHtml"></div>
        </div>
      </div>

      <!-- 操作按钮 -->
      <div class="diff-actions">
        <el-button @click="handleRevert" :disabled="!canRevert">
          <el-icon><RefreshLeft /></el-icon>
          回滚到此版本
        </el-button>
        <el-button @click="handleExport">
          <el-icon><Download /></el-icon>
          导出差异报告
        </el-button>
        <el-button type="primary" @click="handleAccept">
          <el-icon><Check /></el-icon>
          接受更改
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowLeft, Grid, Document, DArrowRight, RefreshLeft, Download, Check
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { marked } from 'marked'
import DOMPurify from 'dompurify'
import { ReportApi } from '@/api/bio-ai'

defineOptions({ name: 'ReportDiff' })

const route = useRoute()
const router = useRouter()

const diffMode = ref<'side-by-side' | 'unified'>('side-by-side')
const currentVersion = ref('')
const compareVersion = ref('')
const loading = ref(false)
const canRevert = ref(false)

// 版本列表
interface Version {
  id: string
  name: string
  createdAt: string
  content: string
}

const versions = ref<Version[]>([
  { id: 'v1', name: '版本 1', createdAt: '2024-03-20 10:00:00', content: '' },
  { id: 'v2', name: '版本 2', createdAt: '2024-03-21 14:30:00', content: '' },
  { id: 'v3', name: '版本 3', createdAt: '2024-03-22 09:15:00', content: '' }
])

// 差异结果
const diffResult = ref<{
  additions: number
  deletions: number
  changes: number
  changedSections?: string[]
} | null>(null)

const oldContentHtml = ref('')
const newContentHtml = ref('')
const unifiedDiffHtml = ref('')

// 渲染 Markdown
const renderMarkdown = (text: string) => {
  if (!text) return ''
  try {
    const html = marked.parse(text) as string
    return DOMPurify.sanitize(html)
  } catch (error) {
    return text
  }
}

// 简单 diff 算法（实际应使用专门的 diff 库如 diff-match-patch）
const computeDiff = (oldText: string, newText: string) => {
  const oldLines = oldText.split('\n')
  const newLines = newText.split('\n')

  let additions = 0
  let deletions = 0
  let changes = 0

  // 简化的行级对比
  const maxLen = Math.max(oldLines.length, newLines.length)
  for (let i = 0; i < maxLen; i++) {
    const oldLine = oldLines[i]
    const newLine = newLines[i]

    if (oldLine === undefined) {
      additions++
    } else if (newLine === undefined) {
      deletions++
    } else if (oldLine !== newLine) {
      changes++
    }
  }

  // 检测变更章节
  const changedSections: string[] = []
  const sectionPattern = /^#{2,3}\s+(.+)/gm
  let match

  const oldSections = new Set<string>()
  while ((match = sectionPattern.exec(oldText)) !== null) {
    oldSections.add(match[1].trim())
  }

  const newSections = new Set<string>()
  sectionPattern.lastIndex = 0
  while ((match = sectionPattern.exec(newText)) !== null) {
    newSections.add(match[1].trim())
  }

  // 新增章节
  for (const sec of newSections) {
    if (!oldSections.has(sec)) {
      changedSections.push(sec)
    }
  }

  // 删除章节
  for (const sec of oldSections) {
    if (!newSections.has(sec)) {
      changedSections.push(`[删除] ${sec}`)
    }
  }

  return { additions, deletions, changes, changedSections }
}

// 生成并排对比 HTML
const generateSideBySideDiff = (oldText: string, newText: string) => {
  const oldLines = oldText.split('\n')
  const newLines = newText.split('\n')
  const maxLen = Math.max(oldLines.length, newLines.length)

  let oldHtml = ''
  let newHtml = ''

  for (let i = 0; i < maxLen; i++) {
    const oldLine = oldLines[i] ?? ''
    const newLine = newLines[i] ?? ''

    if (oldLine === newLine) {
      oldHtml += `<div class="diff-line unchanged"><span class="line-num">${i + 1}</span>${escapeHtml(oldLine)}</div>`
      newHtml += `<div class="diff-line unchanged"><span class="line-num">${i + 1}</span>${escapeHtml(newLine)}</div>`
    } else {
      if (oldLine) {
        oldHtml += `<div class="diff-line deleted"><span class="line-num">${i + 1}</span><span class="diff-marker">-</span>${escapeHtml(oldLine)}</div>`
      }
      if (newLine) {
        newHtml += `<div class="diff-line added"><span class="line-num">${i + 1}</span><span class="diff-marker">+</span>${escapeHtml(newLine)}</div>`
      }
    }
  }

  oldContentHtml.value = oldHtml
  newContentHtml.value = newHtml
}

// 生成统一视图 diff
const generateUnifiedDiff = (oldText: string, newText: string) => {
  const oldLines = oldText.split('\n')
  const newLines = newText.split('\n')

  let html = '<div class="unified-diff">'

  // 简化的统一 diff 格式
  const allLines = [...new Set([...oldLines, ...newLines])]
  for (const line of allLines) {
    if (oldLines.includes(line) && !newLines.includes(line)) {
      html += `<div class="diff-line deleted"><span class="diff-marker">-</span>${escapeHtml(line)}</div>`
    } else if (!oldLines.includes(line) && newLines.includes(line)) {
      html += `<div class="diff-line added"><span class="diff-marker">+</span>${escapeHtml(line)}</div>`
    } else {
      html += `<div class="diff-line context">${escapeHtml(line)}</div>`
    }
  }

  html += '</div>'
  unifiedDiffHtml.value = html
}

// HTML 转义
const escapeHtml = (text: string) => {
  const div = document.createElement('div')
  div.textContent = text
  return div.innerHTML
}

// 加载版本
const loadVersion = async () => {
  loading.value = true
  try {
    // 实际应从 API 获取版本内容
    const version = versions.value.find(v => v.id === currentVersion.value)
    if (version) {
      // 模拟加载
      version.content = `# 报告内容 - ${version.name}\n\n这是版本内容示例...`
      compareVersions()
    }
  } finally {
    loading.value = false
  }
}

const loadCompareVersion = async () => {
  const version = versions.value.find(v => v.id === compareVersion.value)
  if (version && !version.content) {
    version.content = `# 报告内容 - ${version.name}\n\n这是对比版本内容...`
  }
  compareVersions()
}

// 对比版本
const compareVersions = () => {
  const oldVersion = versions.value.find(v => v.id === currentVersion.value)
  const newVersion = versions.value.find(v => v.id === compareVersion.value)

  if (!oldVersion || !newVersion) return

  diffResult.value = computeDiff(oldVersion.content, newVersion.content)
  generateSideBySideDiff(oldVersion.content, newVersion.content)
  generateUnifiedDiff(oldVersion.content, newVersion.content)
}

const getVersionName = (versionId: string) => {
  const version = versions.value.find(v => v.id === versionId)
  return version?.name || versionId
}

const formatDate = (dateStr: string) => {
  return new Date(dateStr).toLocaleString('zh-CN')
}

// 回滚
const handleRevert = () => {
  ElMessageBox.confirm('确定要回滚到此版本吗？当前内容将被覆盖。', '确认回滚', {
    type: 'warning',
    confirmButtonText: '确定',
    cancelButtonText: '取消'
  }).then(() => {
    ElMessage.success('已回滚到选定版本')
  }).catch(() => {})
}

// 导出
const handleExport = () => {
  ElMessage.success('差异报告已导出')
}

// 接受更改
const handleAccept = () => {
  ElMessageBox.confirm('接受所有更改并保存为新版本？', '确认', {
    type: 'success'
  }).then(() => {
    ElMessage.success('更改已保存')
    router.back()
  }).catch(() => {})
}

onMounted(() => {
  // 初始化版本列表
  if (versions.value.length >= 2) {
    currentVersion.value = versions.value[versions.value.length - 1].id
    compareVersion.value = versions.value[versions.value.length - 2].id
    loadVersion()
  }
})
</script>

<style lang="scss" scoped>
.report-diff {
  padding: 16px;
}

.diff-card {
  :deep(.el-card__header) {
    padding: 0;
    background: var(--el-fill-color-lighter);
  }
}

.diff-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 20px;

  .header-left {
    display: flex;
    align-items: center;
    gap: 12px;

    .title {
      font-size: 16px;
      font-weight: 600;
    }
  }
}

.version-selector {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 24px;
  padding: 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);

  .version-item {
    display: flex;
    flex-direction: column;
    gap: 8px;

    .label {
      font-size: 12px;
      color: var(--el-text-color-secondary);
    }
  }

  .compare-arrow {
    font-size: 24px;
    color: var(--el-text-color-placeholder);
  }
}

.diff-stats {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 20px;
  background: var(--el-fill-color-extra-light);
  border-bottom: 1px solid var(--el-border-color-lighter);

  .changed-sections {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-left: 16px;
    font-size: 13px;
    color: var(--el-text-color-secondary);
  }
}

.diff-content {
  min-height: 400px;
  max-height: 60vh;
  overflow: auto;
  padding: 0;

  .side-by-side {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 1px;
    background: var(--el-border-color-lighter);

    .diff-pane {
      background: var(--el-bg-color);

      .pane-header {
        padding: 12px 16px;
        background: var(--el-fill-color-lighter);
        border-bottom: 1px solid var(--el-border-color-lighter);
        position: sticky;
        top: 0;
        z-index: 10;

        .pane-title {
          font-weight: 600;
          font-size: 14px;
        }
      }

      .pane-content {
        font-family: 'Monaco', 'Menlo', monospace;
        font-size: 13px;
        line-height: 1.6;

        .diff-line {
          display: flex;
          padding: 2px 16px;
          white-space: pre-wrap;
          word-break: break-word;

          .line-num {
            display: inline-block;
            width: 40px;
            color: var(--el-text-color-placeholder);
            user-select: none;
            flex-shrink: 0;
          }

          .diff-marker {
            display: inline-block;
            width: 20px;
            font-weight: bold;
            flex-shrink: 0;
          }

          &.unchanged {
            background: transparent;
          }

          &.added {
            background: rgba(103, 194, 58, 0.1);

            .diff-marker {
              color: var(--el-color-success);
            }
          }

          &.deleted {
            background: rgba(245, 108, 108, 0.1);

            .diff-marker {
              color: var(--el-color-danger);
            }
          }
        }
      }
    }
  }

  .unified-view {
    padding: 20px;

    .unified-diff {
      font-family: 'Monaco', 'Menlo', monospace;
      font-size: 13px;
      line-height: 1.6;

      .diff-line {
        padding: 2px 8px;
        white-space: pre-wrap;
        word-break: break-word;

        .diff-marker {
          display: inline-block;
          width: 20px;
          font-weight: bold;
          margin-right: 8px;
        }

        &.context {
          color: var(--el-text-color-regular);
        }

        &.added {
          background: rgba(103, 194, 58, 0.1);
          color: var(--el-color-success);

          .diff-marker {
            color: var(--el-color-success);
          }
        }

        &.deleted {
          background: rgba(245, 108, 108, 0.1);
          color: var(--el-color-danger);

          .diff-marker {
            color: var(--el-color-danger);
          }
        }
      }
    }
  }
}

.diff-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 20px;
  border-top: 1px solid var(--el-border-color-lighter);
  background: var(--el-fill-color-extra-light);
}
</style>
