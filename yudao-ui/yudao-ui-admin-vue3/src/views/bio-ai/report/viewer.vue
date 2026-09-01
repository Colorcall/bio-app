<template>
  <div class="report-viewer">
    <el-container class="viewer-container">
      <!-- 左侧目录 -->
      <el-aside width="260px" class="viewer-sidebar">
        <div class="toc-header">
          <el-icon><List /></el-icon>
          <span>目录</span>
        </div>
        <el-scrollbar class="toc-scroll">
          <ul class="toc-list">
            <li
              v-for="item in tocItems"
              :key="item.id"
              class="toc-item"
              :class="[`toc-level-${item.level}`, { active: activeSection === item.id }]"
              @click="scrollToSection(item.id)"
            >
              {{ item.title }}
            </li>
          </ul>
        </el-scrollbar>
      </el-aside>

      <!-- 主内容区 -->
      <el-main class="viewer-main" ref="mainRef">
        <!-- 工具栏 -->
        <div class="report-toolbar">
          <div class="toolbar-left">
            <el-button text @click="$router.back()">
              <el-icon><ArrowLeft /></el-icon>
              返回
            </el-button>
            <div class="report-meta-bar" v-if="report.title">
              <span class="report-title-text">{{ report.title }}</span>
              <el-tag size="small" :type="getAnalysisTypeTag((report as any).analysis_type)">
                {{ (report as any).analysis_type || '分析报告' }}
              </el-tag>
              <span class="meta-date">
                <el-icon><Clock /></el-icon>
                {{ formatDate((report as any).created_at) }}
              </span>
            </div>
          </div>
          <div class="toolbar-right">
            <el-button @click="handlePrint" :loading="printing">
              <el-icon><Printer /></el-icon>
              打印
            </el-button>
            <el-button @click="handleDownloadHtml">
              <el-icon><Download /></el-icon>
              下载 HTML
            </el-button>
            <el-button type="primary" @click="handleEdit">
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
          </div>
        </div>

        <!-- 报告内容：直接渲染后端 HTML -->
        <div class="report-content-wrapper" v-loading="loading" element-loading-text="加载报告中...">
          <div
            v-if="rawHtml"
            ref="reportBodyRef"
            class="report-html-body"
            v-html="sanitizedHtml"
            @click="handleBodyClick"
          ></div>
          <el-empty v-else-if="!loading" description="报告内容为空或加载失败">
            <el-button type="primary" @click="loadReport">重新加载</el-button>
          </el-empty>
        </div>

        <el-backtop target=".viewer-main" :bottom="80" :right="32" />
      </el-main>
    </el-container>

    <!-- 打印用隐藏 iframe -->
    <iframe ref="printFrameRef" style="display:none" title="print-frame"></iframe>

    <!-- Wiki 页面抽屉 -->
    <WikiPageDrawer v-model:visible="wikiDrawerVisible" :page-id="wikiDrawerPageId" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  ArrowLeft, Clock, Download, Edit, Printer, List
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import DOMPurify from 'dompurify'
import type { ReportVO } from '@/api/bio-ai/types'
import { ReportApi } from '@/api/bio-ai'
import WikiPageDrawer from '@/components/bio-ai/WikiPageDrawer.vue'

defineOptions({ name: 'ReportViewer' })

const router = useRouter()
const route = useRoute()

const report = ref<Partial<ReportVO> & Record<string, any>>({ title: '', id: '' })
const loading = ref(false)
const printing = ref(false)
const rawHtml = ref('')
const reportBodyRef = ref<HTMLElement>()
const mainRef = ref<any>()
const printFrameRef = ref<HTMLIFrameElement>()
const activeSection = ref('')

interface TocItem { id: string; title: string; level: number }
const tocItems = ref<TocItem[]>([])

const sanitizedHtml = computed(() => {
  if (!rawHtml.value) return ''
  return DOMPurify.sanitize(rawHtml.value, {
    ADD_TAGS: ['style'],
    ADD_ATTR: [
      'style', 'class', 'id', 'border', 'cellpadding', 'cellspacing',
      'data-wiki-page-id', 'data-wiki-slug', 'data-wiki-score',
    ],
  })
})

// Phase 4: Wiki drawer integration for reports
const wikiDrawerVisible = ref(false)
const wikiDrawerPageId = ref<number | null>(null)

const handleBodyClick = (e: MouseEvent) => {
  const target = e.target as HTMLElement | null
  if (!target) return
  // Walk up to find a .wiki-entry ancestor
  const entry = target.closest('.wiki-entry') as HTMLElement | null
  if (!entry) return
  const idAttr = entry.getAttribute('data-wiki-page-id')
  if (!idAttr) return
  const pid = parseInt(idAttr, 10)
  if (!Number.isFinite(pid)) return
  wikiDrawerPageId.value = pid
  wikiDrawerVisible.value = true
}

const buildToc = () => {
  if (!reportBodyRef.value) return
  const headings = Array.from(
    reportBodyRef.value.querySelectorAll('h1, h2, h3')
  ) as HTMLElement[]
  const items: TocItem[] = []
  headings.forEach((el, idx) => {
    const level = parseInt(el.tagName[1])
    if (!el.id) el.id = `rh-${idx}`
    items.push({ id: el.id, title: el.textContent?.trim() || '', level })
  })
  tocItems.value = items
  if (items.length > 0) activeSection.value = items[0].id
}

const handleScroll = () => {
  if (tocItems.value.length === 0) return
  const mainEl = mainRef.value?.$el
  const scrollTop = mainEl ? mainEl.scrollTop : window.scrollY
  for (let i = tocItems.value.length - 1; i >= 0; i--) {
    const el = document.getElementById(tocItems.value[i].id)
    if (el && el.offsetTop - 120 <= scrollTop) {
      activeSection.value = tocItems.value[i].id
      break
    }
  }
}

const scrollToSection = (id: string) => {
  const el = document.getElementById(id)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'start' })
    activeSection.value = id
  }
}


const loadReport = async () => {
  const reportId = route.params.id as string
  if (!reportId) {
    ElMessage.error('报告 ID 缺失')
    router.back()
    return
  }
  loading.value = true
  try {
    // getReport detail includes html_content directly — avoids the broken /html endpoint
    // (request.get does res.data which loses a plain string response from the /html endpoint)
    const metaRes: any = await ReportApi.getReport(reportId)
    const metaData = metaRes?.id ? metaRes : (metaRes?.data ?? metaRes ?? null)
    if (metaData) report.value = metaData

    // Try html_content from detail first
    const content: string = metaData?.html_content || ''

    if (content && content.trim().length > 0) {
      rawHtml.value = content
      await nextTick()
      buildToc()
    } else {
      ElMessage.warning('报告内容为空')
    }
  } catch (error) {
    console.error('加载报告失败:', error)
    ElMessage.error('加载报告失败，请重试')
  } finally {
    loading.value = false
  }
}

const handlePrint = async () => {
  if (!rawHtml.value) return
  printing.value = true
  try {
    const iframe = printFrameRef.value!
    iframe.style.display = 'block'
    const doc = iframe.contentDocument || iframe.contentWindow?.document
    if (!doc) throw new Error('无法访问打印框架')
    doc.open()
    doc.write(rawHtml.value)
    doc.close()
    await new Promise<void>(resolve => {
      iframe.onload = () => resolve()
      setTimeout(resolve, 1500)
    })
    iframe.contentWindow?.focus()
    iframe.contentWindow?.print()
    iframe.style.display = 'none'
  } catch (e) {
    ElMessage.error('打印失败')
  } finally {
    printing.value = false
  }
}

const handleDownloadHtml = () => {
  if (!rawHtml.value) return
  const title = (report.value as any)?.title || 'report'
  const blob = new Blob([rawHtml.value], { type: 'text/html;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `${title}.html`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('报告已下载')
}

const handleEdit = () => {
  router.push(`/bio-ai/report/edit/${(report.value as any).id}`)
}

const getAnalysisTypeTag = (type: string) => {
  const map: Record<string, string> = {
    species_distribution: 'primary',
    biodiversity_index: 'success',
    conservation_status: 'warning',
    habitat_assessment: 'info',
    threat_analysis: 'danger',
    from_analysis: 'primary',
    custom: 'info'
  }
  return map[type] || 'info'
}

const formatDate = (dateStr: string) => {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleString('zh-CN')
}

onMounted(() => {
  loadReport()
  const mainEl = mainRef.value?.$el
  if (mainEl) mainEl.addEventListener('scroll', handleScroll)
  else window.addEventListener('scroll', handleScroll)
})

onUnmounted(() => {
  const mainEl = mainRef.value?.$el
  if (mainEl) mainEl.removeEventListener('scroll', handleScroll)
  else window.removeEventListener('scroll', handleScroll)
})
</script>

<style lang="scss" scoped>
.report-viewer {
  height: 100vh;
  overflow: hidden;
  background: #f5f7fa;
}

.viewer-container {
  height: 100%;
}

.viewer-sidebar {
  background: var(--el-bg-color);
  border-right: 1px solid var(--el-border-color-lighter);
  display: flex;
  flex-direction: column;
  overflow: hidden;

  .toc-header {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 16px 20px 12px;
    font-weight: 600;
    font-size: 14px;
    color: var(--el-text-color-primary);
    border-bottom: 1px solid var(--el-border-color-lighter);
    flex-shrink: 0;
  }

  .toc-scroll {
    flex: 1;
  }

  .toc-list {
    list-style: none;
    margin: 0;
    padding: 8px 0;
  }

  .toc-item {
    padding: 7px 20px;
    cursor: pointer;
    font-size: 13px;
    color: var(--el-text-color-regular);
    line-height: 1.4;
    border-left: 3px solid transparent;
    transition: all 0.2s;
    word-break: break-all;

    &:hover {
      background: var(--el-fill-color-light);
      color: var(--el-color-primary);
    }

    &.active {
      background: var(--el-color-primary-light-9);
      color: var(--el-color-primary);
      border-left-color: var(--el-color-primary);
      font-weight: 500;
    }

    &.toc-level-1 { padding-left: 20px; font-weight: 600; }
    &.toc-level-2 { padding-left: 32px; }
    &.toc-level-3 { padding-left: 44px; font-size: 12px; color: var(--el-text-color-secondary); }
  }
}

.viewer-main {
  padding: 0;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
}

.report-toolbar {
  position: sticky;
  top: 0;
  z-index: 10;
  background: var(--el-bg-color);
  border-bottom: 1px solid var(--el-border-color-lighter);
  padding: 12px 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  flex-shrink: 0;

  .toolbar-left {
    display: flex;
    align-items: center;
    gap: 16px;
    flex: 1;
    min-width: 0;

    .report-meta-bar {
      display: flex;
      align-items: center;
      gap: 10px;
      min-width: 0;

      .report-title-text {
        font-weight: 600;
        font-size: 15px;
        color: var(--el-text-color-primary);
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
        max-width: 280px;
      }

      .meta-date {
        display: flex;
        align-items: center;
        gap: 4px;
        font-size: 12px;
        color: var(--el-text-color-secondary);
        white-space: nowrap;
      }
    }
  }

  .toolbar-right {
    display: flex;
    gap: 8px;
    flex-shrink: 0;
  }
}

.report-content-wrapper {
  flex: 1;
  padding: 32px 48px;
  min-height: 400px;
}

.report-html-body {
  max-width: 960px;
  margin: 0 auto;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 2px 16px rgba(0, 0, 0, 0.08);
  padding: 40px 48px;

  :deep(h1) { color: #1a365d; border-bottom: 3px solid #3182ce; padding-bottom: 12px; font-size: 1.8rem; margin-top: 0; }
  :deep(h2) { color: #2b6cb0; margin-top: 28px; font-size: 1.25rem; }
  :deep(h3) { color: #2d3748; font-size: 1rem; margin-top: 16px; }
  /* ===== Table Styles - High Contrast per UI/UX Guidelines ===== */
  :deep(table) {
    border-collapse: collapse;
    width: 100%;
    margin: 16px 0;
    font-size: 14px;
    box-shadow: 0 1px 3px rgba(0,0,0,0.1);
    border-radius: 8px;
    overflow: hidden;
  }
  :deep(th) {
    background: #1e40af !important;
    color: #ffffff !important;
    text-align: left;
    padding: 12px 16px;
    border: none;
    font-weight: 600;
    font-size: 13px;
  }
  :deep(td) {
    padding: 10px 16px;
    border-bottom: 1px solid #e2e8f0;
    color: #1f2937 !important;
    background: #ffffff;
  }
  :deep(tr:nth-child(even) td) { background: #f8fafc; }
  :deep(tr:hover td) { background: #eff6ff; }
  :deep(tr:last-child td) { border-bottom: none; }
  /* ===== Global Text Color Protection ===== */
  :deep(*) { color: #1f2937; }
  :deep(h1, h2, h3, h4, h5, h6) { color: #1e3a8a !important; }
  :deep(p, li, span, div) { color: #1f2937 !important; }
  :deep(strong, b) { color: #111827 !important; }
  :deep(ul), :deep(ol) { padding-left: 24px; line-height: 1.8; color: #2d3748; }
  :deep(.executive-summary) { background: linear-gradient(135deg, #ebf8ff, #e6fffa) !important; border-left: 4px solid #3182ce !important; padding: 16px 20px; margin: 20px 0; border-radius: 6px; }
  :deep(.executive-summary h2) { color: #1e40af !important; margin-top: 0; }
  :deep(.executive-summary p) { line-height: 1.8; margin: 0; color: #1f2937 !important; }
  :deep(.narrative) { background: #f7fafc !important; border-left: 3px solid #68d391 !important; padding: 10px 14px; margin: 10px 0; border-radius: 4px; font-style: italic; color: #1f2937 !important; line-height: 1.7; }
  :deep(.section) { margin-bottom: 36px; padding: 20px; border-radius: 8px; border: 1px solid #e2e8f0; }
  :deep(.recommendations) { background: #fff5f5 !important; border: 1px solid #feb2b2 !important; border-radius: 8px; padding: 16px 20px; margin: 20px 0; }
  :deep(.recommendations h2) { color: #c53030 !important; margin-top: 0; }
  :deep(.recommendations p), :deep(.recommendations li) { color: #1f2937 !important; line-height: 1.8; }
  :deep(.draft) { background: #fefce8 !important; border-left: 3px solid #eab308 !important; padding: 10px 15px; margin: 10px 0; border-radius: 4px; color: #92400e !important; }
  :deep(.notes) { background: #f0fdf4 !important; border-left: 3px solid #22c55e !important; padding: 10px 15px; border-radius: 4px; }
  :deep(.notes p) { color: #1f2937 !important; }
  :deep(.rag-chunk) { background: #faf5ff !important; border: 1px solid #d8b4fe !important; border-radius: 6px; padding: 12px 16px; margin: 10px 0; }
  :deep(.rag-chunk p), :deep(.rag-content) { color: #1f2937 !important; }
  :deep(.rag-meta) { color: #7c3aed !important; font-size: 13px; margin-bottom: 8px; }
  :deep(hr) { border: none; border-top: 1px solid #e2e8f0; margin: 24px 0; }
  :deep(.rec-content) { line-height: 1.8; white-space: pre-wrap; color: #1f2937 !important; }
}

@media print {
  .viewer-sidebar, .report-toolbar { display: none !important; }
  .viewer-main { overflow: visible !important; }
  .report-content-wrapper { padding: 0 !important; }
  .report-html-body { box-shadow: none !important; border-radius: 0 !important; padding: 0 !important; max-width: 100% !important; }
}
</style>
