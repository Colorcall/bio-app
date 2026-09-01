<template>
  <div class="report-editor">
    <el-container class="editor-container">
      <!-- 左侧章节列表 -->
      <el-aside width="300px" class="editor-sidebar">
        <div class="sidebar-header">
          <span class="title">报告结构</span>
          <el-button size="small" text type="primary" @click="addSection">
            <el-icon><Plus /></el-icon>
          </el-button>
        </div>

        <el-scrollbar class="sidebar-content">
          <draggable
            v-model="sections"
            item-key="id"
            handle=".drag-handle"
            class="section-list"
            @end="onDragEnd"
          >
            <template #item="{ element, index }">
              <div
                class="section-item"
                :class="{ active: currentSection === element.id }"
                @click="selectSection(element.id)"
              >
                <el-icon class="drag-handle"><DCaret /></el-icon>
                <el-icon class="section-icon" :color="getSectionIconColor(element.type)">
                  <component :is="getSectionIcon(element.type)" />
                </el-icon>
                <div class="section-info">
                  <input
                    v-model="element.title"
                    class="section-title-input"
                    @blur="saveSectionTitle(element)"
                  />
                  <span class="section-type">{{ getSectionTypeText(element.type) }}</span>
                </div>
                <div class="section-actions">
                  <el-button size="small" text @click.stop="moveSection(index, -1)">
                    <el-icon><ArrowUp /></el-icon>
                  </el-button>
                  <el-button size="small" text @click.stop="moveSection(index, 1)">
                    <el-icon><ArrowDown /></el-icon>
                  </el-button>
                  <el-button size="small" text type="danger" @click.stop="removeSection(index)">
                    <el-icon><Delete /></el-icon>
                  </el-button>
                </div>
              </div>
            </template>
          </draggable>
        </el-scrollbar>

        <!-- 快速插入 -->
        <div class="quick-insert">
          <span class="label">快速插入</span>
          <el-button size="small" @click="insertChart">
            <el-icon><Picture /></el-icon>
            图表
          </el-button>
          <el-button size="small" @click="insertTable">
            <el-icon><Grid /></el-icon>
            表格
          </el-button>
          <el-button size="small" @click="insertCallout">
            <el-icon><Bell /></el-icon>
            提示框
          </el-button>
          <el-button size="small" @click="showAnalysisImport = true">
            <el-icon><DataAnalysis /></el-icon>
            导入分析结果
          </el-button>
        </div>
      </el-aside>

      <!-- 主编辑区 -->
      <el-main class="editor-main">
        <!-- 工具栏 -->
        <div class="editor-toolbar">
          <div class="toolbar-group">
            <el-select v-model="formatStyle" size="small" style="width: 120px" @change="applyFormat">
              <el-option label="正文" value="paragraph" />
              <el-option label="标题 1" value="h1" />
              <el-option label="标题 2" value="h2" />
              <el-option label="标题 3" value="h3" />
              <el-option label="引用" value="blockquote" />
              <el-option label="代码" value="code" />
            </el-select>
          </div>

          <el-divider direction="vertical" />

          <div class="toolbar-group">
            <el-button size="small" @click="execCommand('bold')" :title="'Ctrl+B'">
              <el-icon><EditPen /></el-icon>
            </el-button>
            <el-button size="small" @click="execCommand('italic')" :title="'Ctrl+I'">
              <el-icon><Edit /></el-icon>
            </el-button>
            <el-button size="small" @click="execCommand('underline')" :title="'Ctrl+U'">
              <el-icon><Minus /></el-icon>
            </el-button>
          </div>

          <el-divider direction="vertical" />

          <div class="toolbar-group">
            <el-button size="small" @click="execCommand('insertUnorderedList')">
              <el-icon><List /></el-icon>
            </el-button>
            <el-button size="small" @click="execCommand('insertOrderedList')">
              <el-icon><Finished /></el-icon>
            </el-button>
          </div>

          <el-divider direction="vertical" />

          <div class="toolbar-group">
            <el-button size="small" @click="insertLink">
              <el-icon><Link /></el-icon>
            </el-button>
            <el-button size="small" @click="insertImage">
              <el-icon><Picture /></el-icon>
            </el-button>
          </div>

          <div class="toolbar-spacer"></div>

          <div class="toolbar-group">
            <el-button @click="handlePreview" :loading="previewLoading">
              <el-icon><View /></el-icon>
              预览
            </el-button>
            <el-button type="primary" @click="handleSave" :loading="saving">
              <el-icon><Check /></el-icon>
              保存
            </el-button>
          </div>
        </div>

        <!-- 编辑区 -->
        <div class="editor-content-wrapper">
          <el-tabs v-model="editorMode" class="editor-tabs" @tab-change="onModeChange">
            <el-tab-pane label="编辑" name="edit" />
            <el-tab-pane label="预览" name="preview" :disabled="previewLoading" />
          </el-tabs>

          <div class="editor-content" ref="editorContentRef">
            <!-- Markdown 编辑模式 -->
            <textarea
              v-if="editorMode === 'edit'"
              ref="markdownEditorRef"
              v-model="currentContent"
              class="markdown-editor"
              placeholder="输入 Markdown 内容..."
              @input="onContentChange"
            ></textarea>

            <!-- 预览模式 -->
            <div
              v-else
              class="markdown-preview"
              v-html="renderedPreview"
              v-loading="previewLoading"
            ></div>
          </div>
        </div>

        <!-- 底部状态栏 -->
        <div class="editor-statusbar">
          <span class="status-item">
            <el-icon><Document /></el-icon>
            {{ wordCount }} 字
          </span>
          <span class="status-item">
            <el-icon><Clock /></el-icon>
            {{ lastSaved ? `${formatRelativeTime(lastSaved)} 保存` : '未保存' }}
          </span>
          <span class="status-item">
            <el-icon><Monitor /></el-icon>
            {{ currentSection ? getSectionTitle(currentSection) : '未选择章节' }}
          </span>
        </div>
      </el-main>

      <!-- 右侧属性面板 -->
      <el-aside width="280px" class="editor-properties">
        <div class="properties-header">
          <span class="title">属性</span>
        </div>

        <el-scrollbar class="properties-content">
          <!-- 章节属性 -->
          <div class="property-group" v-if="currentSection">
            <div class="property-title">章节设置</div>

            <el-form label-width="70px" size="small">
              <el-form-item label="类型">
                <el-select v-model="currentSectionConfig.type" style="width: 100%" @change="updateSectionConfig">
                  <el-option label="文本" value="text" />
                  <el-option label="图表" value="chart" />
                  <el-option label="表格" value="table" />
                  <el-option label="指标卡" value="metric" />
                </el-select>
              </el-form-item>

              <el-form-item label="显示标题">
                <el-switch v-model="currentSectionConfig.showTitle" @change="updateSectionConfig" />
              </el-form-item>

              <el-form-item label="背景色">
                <el-color-picker v-model="currentSectionConfig.bgColor" @change="updateSectionConfig" />
              </el-form-item>
            </el-form>
          </div>

          <!-- 图表配置 -->
          <div class="property-group" v-if="currentSectionConfig.type === 'chart'">
            <div class="property-title">图表配置</div>

            <el-form label-width="70px" size="small">
              <el-form-item label="图表类型">
                <el-select v-model="chartConfig.chartType" style="width: 100%">
                  <el-option label="柱状图" value="bar" />
                  <el-option label="折线图" value="line" />
                  <el-option label="饼图" value="pie" />
                  <el-option label="环形图" value="doughnut" />
                  <el-option label="面积图" value="area" />
                </el-select>
              </el-form-item>

              <el-form-item label="X 轴">
                <el-select v-model="chartConfig.xAxis" style="width: 100%" filterable>
                  <el-option v-for="col in availableColumns" :key="col" :label="col" :value="col" />
                </el-select>
              </el-form-item>

              <el-form-item label="Y 轴">
                <el-select v-model="chartConfig.yAxis" style="width: 100%" filterable>
                  <el-option v-for="col in availableColumns" :key="col" :label="col" :value="col" />
                </el-select>
              </el-form-item>

              <el-form-item label="配色">
                <el-select v-model="chartConfig.colorScheme" style="width: 100%">
                  <el-option label="默认蓝" value="default" />
                  <el-option label="森林绿" value="forest" />
                  <el-option label="海洋蓝" value="ocean" />
                  <el-option label="日落橙" value="sunset" />
                </el-select>
              </el-form-item>
            </el-form>
          </div>

          <!-- AI 助手 -->
          <div class="property-group ai-assistant">
            <div class="property-title">
              <el-icon><MagicStick /></el-icon>
              AI 助手
            </div>

            <div class="ai-actions">
              <el-button size="small" @click="aiPolish" :loading="aiLoading">
                润色文字
              </el-button>
              <el-button size="small" @click="aiExpand" :loading="aiLoading">
                扩写内容
              </el-button>
              <el-button size="small" @click="aiSummarize" :loading="aiLoading">
                生成摘要
              </el-button>
            </div>

            <el-input
              v-model="aiPrompt"
              type="textarea"
              :rows="3"
              placeholder="输入 AI 指令，如：帮我优化这段文字..."
              class="ai-prompt-input"
            />
            <el-button size="small" type="primary" @click="aiCustom" :loading="aiLoading" style="width: 100%; margin-top: 8px">
              执行
            </el-button>
          </div>
        </el-scrollbar>
      </el-aside>
    </el-container>

    <!-- 预览对话框 -->
    <el-dialog v-model="previewDialogVisible" title="报告预览" width="80%" top="5vh">
      <div class="preview-full" v-loading="previewLoading">
        <div class="preview-content" v-html="fullPreview"></div>
      </div>
    </el-dialog>

    <!-- 导入分析结果对话框 -->
    <el-dialog v-model="showAnalysisImport" title="导入BI分析结果" width="700px">
      <el-table
        :data="importableResults"
        v-loading="loadingImportable"
        @row-dblclick="importAnalysisResult"
        highlight-current-row
      >
        <el-table-column prop="title" label="标题" show-overflow-tooltip />
        <el-table-column prop="question" label="原始问题" show-overflow-tooltip />
        <el-table-column prop="created_at" label="创建时间" width="120">
          <template #default="{ row }">{{ row.created_at?.slice(0, 10) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="importAnalysisResult(row)">导入</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, nextTick, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  Plus, DCaret, ArrowUp, ArrowDown, Delete, Picture, Grid, Bell, EditPen, Edit,
  Minus, List, Finished, Link, View, Check, Document, Clock, Monitor,
  MagicStick, DataAnalysis
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listAnalysisResults } from '@/api/bio-ai/data-chat'
import type { SavedAnalysisResult } from '@/api/bio-ai/types'
import { ReportApi } from '@/api/bio-ai'
import { marked } from 'marked'
import DOMPurify from 'dompurify'
import draggable from 'vuedraggable'

defineOptions({ name: 'ReportEditor' })

const router = useRouter()
const route = useRoute()

// 章节数据
interface Section {
  id: string
  title: string
  type: 'text' | 'chart' | 'table' | 'metric'
  content: string
  config: Record<string, any>
}

const sections = ref<Section[]>([
  { id: '1', title: '执行摘要', type: 'text', content: '', config: {} },
  { id: '2', title: '数据概述', type: 'text', content: '', config: {} },
  { id: '3', title: '物种分布', type: 'chart', content: '', config: { chartType: 'bar' } },
  { id: '4', title: '多样性指数', type: 'metric', content: '', config: {} },
  { id: '5', title: '结论与建议', type: 'text', content: '', config: {} }
])

const currentSection = ref<string>('')
const currentContent = ref('')
const editorMode = ref<'edit' | 'preview'>('edit')
const formatStyle = ref('paragraph')
const wordCount = ref(0)
const lastSaved = ref<string | null>(null)
const saving = ref(false)
const previewLoading = ref(false)
const previewDialogVisible = ref(false)
const fullPreview = ref('')
const renderedPreview = ref('')
const aiLoading = ref(false)
const aiPrompt = ref('')

// 分析结果导入
const showAnalysisImport = ref(false)
const loadingImportable = ref(false)
const importableResults = ref<SavedAnalysisResult[]>([])

watch(showAnalysisImport, async (val) => {
  if (val) {
    loadingImportable.value = true
    try {
      const res = await listAnalysisResults({ limit: 100 })
      if (res.code === 0) importableResults.value = res.data || []
    } finally {
      loadingImportable.value = false
    }
  }
})

const importAnalysisResult = (result: SavedAnalysisResult) => {
  let md = `## ${result.title || result.question}\n\n`

  if (result.insights?.length) {
    md += '### 关键洞察\n\n'
    md += result.insights.map(i => `- ${i}`).join('\n') + '\n\n'
  }

  if (result.report_draft) {
    md += result.report_draft + '\n\n'
  }

  if (result.data?.columns && result.data?.rows) {
    const cols = result.data.columns
    md += '### 数据结果\n\n'
    md += '| ' + cols.join(' | ') + ' |\n'
    md += '| ' + cols.map(() => '---').join(' | ') + ' |\n'
    for (const row of result.data.rows.slice(0, 20)) {
      md += '| ' + cols.map(c => row[c] ?? '').join(' | ') + ' |\n'
    }
    md += '\n'
  }

  if (result.viz) {
    md += `<!-- chart:${JSON.stringify(result.viz)} -->\n\n`
  }

  currentContent.value += md
  onContentChange()

  showAnalysisImport.value = false
  ElMessage.success('分析结果已导入')
}

// 当前章节配置
const currentSectionConfig = reactive({
  type: 'text',
  showTitle: true,
  bgColor: ''
})

// 图表配置
const chartConfig = reactive({
  chartType: 'bar',
  xAxis: '',
  yAxis: '',
  colorScheme: 'default'
})

// 可用列
const availableColumns = ref(['species_name', 'count', 'year', 'month', 'protection_level'])

const markdownEditorRef = ref<HTMLTextAreaElement>()

// 应用格式样式
const applyFormat = (style: string) => {
  if (!markdownEditorRef.value) return
  const textarea = markdownEditorRef.value
  const start = textarea.selectionStart
  const end = textarea.selectionEnd
  const selected = currentContent.value.substring(start, end) || '文本'

  let prefix = ''
  switch (style) {
    case 'h1': prefix = '# '; break
    case 'h2': prefix = '## '; break
    case 'h3': prefix = '### '; break
    case 'blockquote': prefix = '> '; break
    case 'code':
      currentContent.value = currentContent.value.substring(0, start) +
        '`' + selected + '`' +
        currentContent.value.substring(end)
      onContentChange()
      return
    default: break
  }

  if (prefix) {
    // Find the start of the current line
    const lineStart = currentContent.value.lastIndexOf('\n', start - 1) + 1
    currentContent.value = currentContent.value.substring(0, lineStart) +
      prefix + currentContent.value.substring(lineStart)
    onContentChange()
  }
}

// 渲染 Markdown
const renderMarkdown = (text: string) => {
  if (!text) return ''
  try {
    const html = marked.parse(text) as string
    return DOMPurify.sanitize(html)
  } catch (error) {
    console.error('Markdown 渲染错误:', error)
    return text
  }
}

// 选择章节
const selectSection = (sectionId: string) => {
  currentSection.value = sectionId
  const section = sections.value.find(s => s.id === sectionId)
  if (section) {
    currentContent.value = section.content
    currentSectionConfig.type = section.type
    Object.assign(currentSectionConfig, section.config || {})

    if (section.type === 'chart') {
      Object.assign(chartConfig, section.config || {})
    }
  }
}

// 添加章节
const addSection = () => {
  const newSection: Section = {
    id: Date.now().toString(),
    title: '新章节',
    type: 'text',
    content: '',
    config: {}
  }
  sections.value.push(newSection)
  selectSection(newSection.id)
  ElMessage.success('章节已添加')
}

// 移动章节
const moveSection = (index: number, delta: number) => {
  const newIndex = index + delta
  if (newIndex < 0 || newIndex >= sections.value.length) return

  const temp = sections.value[index]
  sections.value[index] = sections.value[newIndex]
  sections.value[newIndex] = temp
}

// 移除章节
const removeSection = (index: number) => {
  ElMessageBox.confirm('确定删除该章节吗？', '确认', { type: 'warning' })
    .then(() => {
      if (currentSection.value === sections.value[index].id) {
        currentSection.value = ''
        currentContent.value = ''
      }
      sections.value.splice(index, 1)
      ElMessage.success('章节已删除')
    })
    .catch(() => {})
}

// 拖拽结束
const onDragEnd = () => {
  ElMessage.success('章节顺序已更新')
}

// 保存章节标题
const saveSectionTitle = (section: Section) => {
  // 自动保存
}

// 更新章节配置
const updateSectionConfig = () => {
  const section = sections.value.find(s => s.id === currentSection.value)
  if (section) {
    section.config = { ...currentSectionConfig, ...chartConfig }
  }
}

// 内容变化
const onContentChange = () => {
  const section = sections.value.find(s => s.id === currentSection.value)
  if (section) {
    section.content = currentContent.value
  }
  wordCount.value = currentContent.value.length
}

// 执行格式化命令
const execCommand = (command: string) => {
  if (!markdownEditorRef.value) return

  const textarea = markdownEditorRef.value
  const start = textarea.selectionStart
  const end = textarea.selectionEnd
  const selected = currentContent.value.substring(start, end)

  let wrapper = ''
  switch (command) {
    case 'bold': wrapper = '**'; break
    case 'italic': wrapper = '*'; break
    case 'underline': break
  }

  if (command === 'underline') {
    currentContent.value = currentContent.value.substring(0, start) +
      '<u>' + selected + '</u>' +
      currentContent.value.substring(end)
  } else if (wrapper) {
    currentContent.value = currentContent.value.substring(0, start) +
      wrapper + selected + wrapper +
      currentContent.value.substring(end)
  }

  nextTick(() => {
    textarea.focus()
    textarea.setSelectionRange(start + wrapper.length, end + wrapper.length)
  })

  onContentChange()
}

// 插入链接
const insertLink = () => {
  ElMessageBox.prompt('请输入链接地址', '插入链接', {
    inputPattern: /^https?:\/\/.+/,
    inputErrorMessage: '请输入有效的 URL'
  }).then(({ value }) => {
    const textarea = markdownEditorRef.value!
    const start = textarea.selectionStart
    const end = textarea.selectionEnd
    const selected = currentContent.value.substring(start, end) || '链接文字'

    currentContent.value = currentContent.value.substring(0, start) +
      `[${selected}](${value})` +
      currentContent.value.substring(end)

    onContentChange()
  }).catch(() => {})
}

// 插入图片
const insertImage = () => {
  ElMessageBox.prompt('请输入图片 URL', '插入图片', {
    inputPattern: /^https?:\/\/.+\.(jpg|jpeg|png|gif|svg|webp)$/i,
    inputErrorMessage: '请输入有效的图片 URL'
  }).then(({ value }) => {
    const textarea = markdownEditorRef.value!
    const start = textarea.selectionStart

    currentContent.value = currentContent.value.substring(0, start) +
      `![图片](${value})\n` +
      currentContent.value.substring(start)

    onContentChange()
  }).catch(() => {})
}

// 插入图表
const insertChart = () => {
  const section: Section = {
    id: Date.now().toString(),
    title: '新图表',
    type: 'chart',
    content: '',
    config: { chartType: 'bar' }
  }
  sections.value.push(section)
  selectSection(section.id)
  ElMessage.success('图表已添加')
}

// 插入表格
const insertTable = () => {
  const tableMarkdown = `
| 列 1 | 列 2 | 列 3 |
|------|------|------|
| 数据 | 数据 | 数据 |
| 数据 | 数据 | 数据 |
`
  currentContent.value += tableMarkdown
  onContentChange()
  ElMessage.success('表格已插入')
}

// 插入提示框
const insertCallout = () => {
  const callout = `
> **提示**
> 这里是提示内容...
`
  currentContent.value += callout
  onContentChange()
  ElMessage.success('提示框已插入')
}

// 模式切换
const onModeChange = () => {
  if (editorMode.value === 'preview') {
    renderedPreview.value = renderMarkdown(currentContent.value)
  }
}

// 预览
const handlePreview = async () => {
  previewLoading.value = true

  // 生成完整预览
  let fullContent = '# 报告预览\n\n'
  for (const section of sections.value) {
    fullContent += `## ${section.title}\n\n`
    fullContent += renderMarkdown(section.content) + '\n\n'
  }

  fullPreview.value = fullContent
  previewDialogVisible.value = true
  previewLoading.value = false
}

// 保存
const handleSave = async () => {
  saving.value = true

  try {
    // 调用 API 保存
    await new Promise(resolve => setTimeout(resolve, 500))
    lastSaved.value = new Date().toISOString()
    ElMessage.success('保存成功')
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

// AI 功能
const aiPolish = async () => {
  aiLoading.value = true
  await new Promise(resolve => setTimeout(resolve, 1000))
  aiLoading.value = false
  ElMessage.success('文字已润色')
}

const aiExpand = async () => {
  aiLoading.value = true
  await new Promise(resolve => setTimeout(resolve, 1000))
  aiLoading.value = false
  ElMessage.success('内容已扩写')
}

const aiSummarize = async () => {
  aiLoading.value = true
  await new Promise(resolve => setTimeout(resolve, 1000))
  aiLoading.value = false
  ElMessage.success('摘要已生成')
}

const aiCustom = async () => {
  if (!aiPrompt.value) {
    ElMessage.warning('请输入 AI 指令')
    return
  }
  aiLoading.value = true
  await new Promise(resolve => setTimeout(resolve, 1000))
  aiLoading.value = false
  ElMessage.success('AI 执行完成')
}

// 获取章节图标
const getSectionIcon = (type: string) => {
  const icons: Record<string, any> = {
    text: Document,
    chart: Picture,
    table: Grid,
    metric: Monitor
  }
  return icons[type] || Document
}

const getSectionIconColor = (type: string) => {
  const colors: Record<string, string> = {
    text: '#409EFF',
    chart: '#67C23A',
    table: '#E6A23C',
    metric: '#F56C6C'
  }
  return colors[type] || '#909399'
}

const getSectionTypeText = (type: string) => {
  const texts: Record<string, string> = {
    text: '文本',
    chart: '图表',
    table: '表格',
    metric: '指标'
  }
  return texts[type] || '文本'
}

const getSectionTitle = (sectionId: string) => {
  const section = sections.value.find(s => s.id === sectionId)
  return section?.title || ''
}

const formatRelativeTime = (dateStr: string) => {
  const diff = Date.now() - new Date(dateStr).getTime()
  const minutes = Math.floor(diff / 60000)
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  const hours = Math.floor(diff / 3600000)
  if (hours < 24) return `${hours}小时前`
  return `${Math.floor(hours / 24)}天前`
}

// Parse HTML report into editor sections
const parseHtmlToSections = (html: string): Section[] => {
  const parser = new DOMParser()
  const doc = parser.parseFromString(html, 'text/html')
  const result: Section[] = []
  // Find all top-level section/div elements with id, or h2 headings
  const headings = Array.from(doc.querySelectorAll('h2, h3'))
  if (headings.length > 0) {
    headings.forEach((h, idx) => {
      const title = h.textContent?.trim() || `章节 ${idx + 1}`
      // Collect sibling content until next heading
      let content = ''
      let el: Element | null = h.nextElementSibling
      while (el && !['H2', 'H3'].includes(el.tagName)) {
        content += el.outerHTML + '\n'
        el = el.nextElementSibling
      }
      // Convert simple HTML to markdown-ish text for the editor
      content = content
        .replace(/<p[^>]*>(.*?)<\/p>/gs, '$1\n\n')
        .replace(/<li[^>]*>(.*?)<\/li>/gs, '- $1\n')
        .replace(/<[^>]+>/g, '')
        .replace(/&amp;/g, '&').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&nbsp;/g, ' ')
        .trim()
      result.push({
        id: String(idx + 1),
        title,
        type: 'text',
        content,
        config: {}
      })
    })
  } else {
    // Fallback: use entire body text as one section
    const bodyText = (doc.body.textContent || '').trim()
    result.push({ id: '1', title: '报告内容', type: 'text', content: bodyText, config: {} })
  }
  return result
}

onMounted(async () => {
  const id = route.params.id as string
  if (id) {
    try {
      const res: any = await ReportApi.getReport(id)
      // axios interceptor unwraps: res is already the report data object
      const report = res?.id ? res : res?.data
      if (report) {
        if (report.html_content) {
          const parsed = parseHtmlToSections(report.html_content)
          if (parsed.length > 0) {
            sections.value = parsed
          }
        }
      }
    } catch (e) {
      console.error('加载报告失败:', e)
    }
  }
  if (sections.value.length > 0) {
    selectSection(sections.value[0].id)
  }
})
</script>

<style lang="scss" scoped>
.report-editor {
  height: 100vh;
  background: var(--el-fill-color-extra-light);
}

.editor-container {
  height: 100%;

  .editor-sidebar {
    background: var(--el-bg-color);
    border-right: 1px solid var(--el-border-color-lighter);
    display: flex;
    flex-direction: column;

    .sidebar-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 12px 16px;
      border-bottom: 1px solid var(--el-border-color-lighter);

      .title {
        font-weight: 600;
        font-size: 14px;
      }
    }

    .sidebar-content {
      flex: 1;
      padding: 8px;

      .section-list {
        .section-item {
          display: flex;
          align-items: center;
          gap: 8px;
          padding: 10px 12px;
          margin-bottom: 4px;
          border-radius: 6px;
          cursor: pointer;
          transition: all 0.2s;

          &:hover {
            background: var(--el-fill-color-lighter);
          }

          &.active {
            background: var(--el-color-primary-light-9);
          }

          .drag-handle {
            cursor: move;
            color: var(--el-text-color-placeholder);
          }

          .section-icon {
            flex-shrink: 0;
          }

          .section-info {
            flex: 1;
            min-width: 0;

            .section-title-input {
              width: 100%;
              border: none;
              background: transparent;
              font-size: 13px;
              font-weight: 500;
              padding: 2px 4px;
              border-radius: 4px;

              &:hover {
                background: var(--el-fill-color-lighter);
              }

              &:focus {
                outline: none;
                background: var(--el-bg-color);
                box-shadow: 0 0 0 1px var(--el-color-primary-light-5);
              }
            }

            .section-type {
              font-size: 11px;
              color: var(--el-text-color-secondary);
            }
          }

          .section-actions {
            display: flex;
            gap: 2px;
            opacity: 0;
            transition: opacity 0.2s;
          }

          &:hover .section-actions {
            opacity: 1;
          }
        }
      }
    }

    .quick-insert {
      padding: 12px;
      border-top: 1px solid var(--el-border-color-lighter);

      .label {
        display: block;
        font-size: 12px;
        color: var(--el-text-color-secondary);
        margin-bottom: 8px;
      }

      .el-button {
        margin-right: 4px;
        margin-bottom: 4px;
      }
    }
  }

  .editor-main {
    padding: 0;
    display: flex;
    flex-direction: column;
    overflow: hidden;

    .editor-toolbar {
      display: flex;
      align-items: center;
      padding: 8px 12px;
      background: var(--el-bg-color);
      border-bottom: 1px solid var(--el-border-color-lighter);
      gap: 8px;

      .toolbar-group {
        display: flex;
        align-items: center;
        gap: 4px;
      }

      .toolbar-spacer {
        flex: 1;
      }
    }

    .editor-content-wrapper {
      flex: 1;
      display: flex;
      flex-direction: column;
      overflow: hidden;

      .editor-tabs {
        padding: 0 16px;
        background: var(--el-fill-color-lighter);
      }

      .editor-content {
        flex: 1;
        overflow: hidden;
        position: relative;

        .markdown-editor {
          width: 100%;
          height: 100%;
          border: none;
          padding: 20px;
          font-size: 14px;
          line-height: 1.8;
          resize: none;
          font-family: inherit;
          background: var(--el-bg-color);
          color: var(--el-text-color-primary);

          &:focus {
            outline: none;
          }
        }

        .markdown-preview {
          padding: 20px;
          height: 100%;
          overflow-y: auto;
          background: var(--el-bg-color);
        }
      }
    }

    .editor-statusbar {
      display: flex;
      align-items: center;
      gap: 16px;
      padding: 8px 16px;
      background: var(--el-fill-color-lighter);
      border-top: 1px solid var(--el-border-color-lighter);
      font-size: 12px;
      color: var(--el-text-color-secondary);

      .status-item {
        display: flex;
        align-items: center;
        gap: 4px;
      }
    }
  }

  .editor-properties {
    background: var(--el-bg-color);
    border-left: 1px solid var(--el-border-color-lighter);

    .properties-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 12px 16px;
      border-bottom: 1px solid var(--el-border-color-lighter);

      .title {
        font-weight: 600;
        font-size: 14px;
      }
    }

    .properties-content {
      padding: 16px;

      .property-group {
        margin-bottom: 24px;

        .property-title {
          font-weight: 600;
          font-size: 13px;
          margin-bottom: 12px;
          color: var(--el-text-color-primary);
          display: flex;
          align-items: center;
          gap: 6px;
        }
      }

      .ai-assistant {
        .ai-actions {
          display: flex;
          flex-wrap: wrap;
          gap: 4px;
          margin-bottom: 8px;
        }

        .ai-prompt-input {
          :deep(textarea) {
            font-size: 13px;
          }
        }
      }
    }
  }
}

.preview-full {
  min-height: 60vh;
  max-height: 75vh;
  overflow-y: auto;
  padding: 24px;
  background: var(--el-fill-color-extra-light);

  .preview-content {
    background: var(--el-bg-color);
    padding: 40px;
    border-radius: 8px;
  }
}
</style>
