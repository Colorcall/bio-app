<template>
  <div class="report-generate">
    <el-page-header @back="$router.push('/bio-ai/report/list')">
      <template #content>
        <div class="page-title">
          <span>组装报告</span>
          <el-tag type="success" size="small">从分析结果生成</el-tag>
        </div>
      </template>
    </el-page-header>

    <div class="generate-content">
      <el-card class="form-card">
        <template #header>
          <div class="card-header">
            <el-icon><Edit /></el-icon>
            <span>报告配置</span>
          </div>
        </template>

        <el-form :model="formData" :rules="rules" ref="formRef" label-width="100px">
          <el-form-item label="报告标题" prop="title">
            <el-input v-model="formData.title" placeholder="请输入报告标题" maxlength="100" show-word-limit />
          </el-form-item>

          <el-form-item label="输出格式">
            <el-radio-group v-model="formData.format">
              <el-radio-button value="html">
                <el-icon><Monitor /></el-icon> HTML
              </el-radio-button>
              <el-radio-button value="markdown">
                <el-icon><Memo /></el-icon> Markdown
              </el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="包含图表">
            <el-switch v-model="formData.includeCharts" />
          </el-form-item>

          <el-form-item label="分析结果" prop="analysisResultIds">
            <div class="analysis-picker">
              <el-button @click="showPicker = true" type="primary" plain>
                <el-icon><Plus /></el-icon> 选择分析结果
              </el-button>
              <div class="selected-results" v-if="selectedResults.length">
                <draggable
                  v-model="selectedResults"
                  item-key="id"
                  handle=".drag-handle"
                  animation="200"
                >
                  <template #item="{ element, index }">
                    <div class="result-card">
                      <el-icon class="drag-handle"><Rank /></el-icon>
                      <div class="result-info">
                        <span class="result-title">{{ element.title || element.question }}</span>
                        <el-tag size="small" type="info">{{ (element.created_at || element.create_time)?.slice(0, 10) }}</el-tag>
                        <el-tag size="small" v-if="element.insights?.length">{{ element.insights.length }} 条洞察</el-tag>
                        <el-tag size="small" type="warning" v-if="element.viz">图表</el-tag>
                        <!-- Phase 3: version badge -->
                        <el-tag size="small" type="success" v-if="element.version && element.version > 1">
                          v{{ element.version }}
                        </el-tag>
                        <!-- Phase 3: version history popover -->
                        <el-popover
                          v-if="element.parent_id || element.version > 1"
                          placement="top"
                          width="300"
                          trigger="hover"
                          @show="loadVersionHistory(element)"
                        >
                          <template #reference>
                            <el-button size="small" text type="primary">
                              <el-icon><Timer /></el-icon>
                            </el-button>
                          </template>
                          <div class="version-history">
                            <div class="version-title">版本历史</div>
                            <el-timeline v-if="versionHistories[element.id]?.length">
                              <el-timeline-item
                                v-for="v in versionHistories[element.id]"
                                :key="v.id"
                                :timestamp="v.create_time?.slice(0, 16)"
                                placement="top"
                              >
                                <div class="history-item">
                                  <el-tag size="small">v{{ v.version || 1 }}</el-tag>
                                  <span style="margin-left:6px; font-size:12px">{{ v.refinement_notes || v.question?.slice(0, 40) }}</span>
                                  <el-button
                                    v-if="v.id !== element.id"
                                    size="small" text type="primary"
                                    style="margin-left: auto"
                                    @click="swapVersion(index, v)"
                                  >切换</el-button>
                                </div>
                              </el-timeline-item>
                            </el-timeline>
                            <el-empty v-else description="无历史记录" :image-size="40" />
                          </div>
                        </el-popover>
                      </div>
                      <el-button size="small" type="danger" text @click="selectedResults.splice(index, 1)">
                        <el-icon><Delete /></el-icon>
                      </el-button>
                    </div>
                  </template>
                </draggable>
              </div>
              <div class="empty-hint" v-else>
                请至少选择一项分析结果来组装报告
              </div>
            </div>
          </el-form-item>

          <el-form-item label="知识库内容">
            <div class="rag-picker">
              <el-row :gutter="8" style="margin-bottom: 8px">
                <el-col :span="14">
                  <el-select
                    v-model="selectedKbIds"
                    placeholder="选择知识库（可多选）"
                    style="width: 100%"
                    multiple
                    collapse-tags
                    collapse-tags-tooltip
                    :loading="loadingKbs"
                  >
                    <el-option
                      v-for="kb in knowledgeBases"
                      :key="kb.id"
                      :label="kb.name"
                      :value="kb.id"
                    >
                      <span>{{ kb.name }}</span>
                      <span style="color: var(--el-text-color-secondary); font-size: 12px; margin-left: 8px">
                        ({{ kb.documentCount || 0 }} 文档)
                      </span>
                    </el-option>
                  </el-select>
                </el-col>
                <el-col :span="10">
                  <el-input v-model="ragSearchQuery" placeholder="输入搜索关键词" @keyup.enter="searchRag">
                    <template #append>
                      <el-button :icon="Search" :loading="searchingRag" @click="searchRag" />
                    </template>
                  </el-input>
                </el-col>
              </el-row>

              <!-- Search results -->
              <div v-if="ragSearchResults.length > 0" class="rag-search-results">
                <div class="results-header">检索结果 ({{ ragSearchResults.length }} 条)</div>
                <div v-for="(result, idx) in ragSearchResults" :key="idx" class="rag-result-item">
                  <div class="rag-result-header">
                    <el-tag size="small" type="info">{{ result.metadata.filename }}</el-tag>
                    <el-tag size="small" type="success">{{ (result.score * 100).toFixed(0) }}%</el-tag>
                    <el-button
                      size="small"
                      type="primary"
                      text
                      :disabled="isRagChunkSelected(result)"
                      @click="addRagChunk(result)"
                    >
                      {{ isRagChunkSelected(result) ? '已添加' : '添加' }}
                    </el-button>
                  </div>
                  <div class="rag-result-content">{{ result.content.slice(0, 200) }}{{ result.content.length > 200 ? '...' : '' }}</div>
                </div>
              </div>

              <!-- Selected RAG chunks -->
              <div v-if="selectedRagChunks.length" class="selected-rag-chunks" style="margin-top: 8px">
                <div class="results-header">已选知识库内容 ({{ selectedRagChunks.length }} 条)</div>
                <draggable
                  v-model="selectedRagChunks"
                  item-key="id"
                  handle=".drag-handle"
                  animation="200"
                >
                  <template #item="{ element, index }">
                    <div class="result-card">
                      <el-icon class="drag-handle"><Rank /></el-icon>
                      <div class="result-info">
                        <span class="result-title">{{ element.source || '知识库内容' }}</span>
                        <el-tag size="small" type="info" v-if="element.kb_name">{{ element.kb_name }}</el-tag>
                        <el-tag size="small" type="success">{{ (element.score * 100).toFixed(0) }}%</el-tag>
                      </div>
                      <el-button size="small" type="danger" text @click="selectedRagChunks.splice(index, 1)">
                        <el-icon><Delete /></el-icon>
                      </el-button>
                    </div>
                  </template>
                </draggable>
              </div>
            </div>
          </el-form-item>

          <!-- Phase 2: Enhanced report options -->
          <el-divider content-position="left">
            <span style="font-size: 13px; color: var(--el-text-color-secondary)">增强选项（Phase 2）</span>
          </el-divider>

          <el-form-item label="叙述风格">
            <el-radio-group v-model="formData.narrativeStyle">
              <el-radio-button value="technical">
                <el-tooltip content="专业技术报告，包含数据来源和分析方法" placement="top">
                  <span>技术报告</span>
                </el-tooltip>
              </el-radio-button>
              <el-radio-button value="executive">
                <el-tooltip content="简洁高管摘要风格，突出关键发现和决策建议" placement="top">
                  <span>高管摘要</span>
                </el-tooltip>
              </el-radio-button>
              <el-radio-button value="educational">
                <el-tooltip content="通俗易懂，解释专业概念并提供背景信息" placement="top">
                  <span>科普教育</span>
                </el-tooltip>
              </el-radio-button>
            </el-radio-group>
          </el-form-item>

          <!-- Phase 4.2: Enhanced Report Template Selector -->
          <el-form-item label="报告模板">
            <div class="template-selector">
              <div
                v-for="template in reportTemplates"
                :key="template.value"
                class="template-card"
                :class="{ active: formData.reportTemplate === template.value }"
                @click="formData.reportTemplate = template.value"
              >
                <div class="template-preview" :style="{ background: template.gradient }">
                  <div class="preview-layout">
                    <div class="preview-title-bar" :style="{ background: template.titleColor }"></div>
                    <div class="preview-content">
                      <div class="preview-line" v-for="i in 4" :key="i" :style="{ width: template.lineWidths[i-1] }"></div>
                    </div>
                  </div>
                </div>
                <div class="template-info">
                  <div class="template-name">{{ template.name }}</div>
                  <div class="template-desc">{{ template.description }}</div>
                  <div class="template-features">
                    <el-tag v-for="feature in template.features" :key="feature" size="small" type="info">
                      {{ feature }}
                    </el-tag>
                  </div>
                </div>
                <div class="template-check" v-if="formData.reportTemplate === template.value">
                  <el-icon color="var(--el-color-primary)" :size="24"><CircleCheckFilled /></el-icon>
                </div>
              </div>
            </div>
          </el-form-item>

          <el-form-item label="自动排序">
            <el-switch v-model="formData.autoOrganize" />
            <span style="margin-left: 8px; font-size: 13px; color: var(--el-text-color-secondary)">
              按分析类型自动排列章节顺序
            </span>
          </el-form-item>

          <el-form-item label="保护建议">
            <el-switch v-model="formData.includeRecommendations" />
            <span style="margin-left: 8px; font-size: 13px; color: var(--el-text-color-secondary)">
              AI自动生成数据驱动的保护行动建议
            </span>
          </el-form-item>

          <el-form-item label="补充说明">
            <el-input
              v-model="formData.additionalNotes"
              type="textarea"
              :rows="2"
              placeholder="可选：添加额外的说明..."
            />
          </el-form-item>

          <el-form-item>
            <!-- Phase 2: Executive summary preview button -->
            <el-button
              type="info"
              @click="previewExecutiveSummary"
              :loading="previewLoading"
              size="large"
              :disabled="!selectedResults.length"
              style="margin-right: 8px"
            >
              <el-icon><View /></el-icon>
              预览执行摘要
            </el-button>
            <el-button type="primary" @click="generateReport" :loading="generating" size="large"
              :disabled="!selectedResults.length">
              <el-icon><Document /></el-icon>
              生成报告
            </el-button>
            <el-button @click="$router.push('/bio-ai/report/list')" size="large">取消</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <el-card class="preview-card">
        <template #header>
          <div class="card-header">
            <el-icon><View /></el-icon>
            <span>报告预览</span>
          </div>
        </template>

        <div class="preview-content">
          <div class="preview-title">{{ formData.title || '未命名报告' }}</div>
          <el-divider />
          <div class="preview-info">
            <div class="info-item">
              <span class="label">分析来源:</span>
              <el-tag size="small">{{ selectedResults.length }} 项分析结果</el-tag>
              <el-tag size="small" type="success" v-if="selectedRagChunks.length">{{ selectedRagChunks.length }} 条知识库参考</el-tag>
            </div>
            <div class="info-item">
              <span class="label">输出格式:</span>
              <el-tag size="small" type="info">{{ formData.format?.toUpperCase() }}</el-tag>
            </div>
            <div class="info-item">
              <span class="label">叙述风格:</span>
              <el-tag size="small" type="warning">
                {{ { technical: '技术报告', executive: '高管摘要', educational: '科普教育' }[formData.narrativeStyle] || formData.narrativeStyle }}
              </el-tag>
              <el-tag size="small" type="success" v-if="formData.autoOrganize">自动排序</el-tag>
              <el-tag size="small" type="danger" v-if="formData.includeRecommendations">含保护建议</el-tag>
            </div>
          </div>
          <el-divider />
          <div class="preview-sections">
            <div class="section-item" v-for="(r, i) in selectedResults" :key="r.id">
              <span class="section-num">{{ i + 1 }}</span>
              <span>{{ r.title || r.question }}</span>
              <div class="section-tags">
                <el-tag size="small" type="info" v-if="r.insights?.length">洞察</el-tag>
                <el-tag size="small" type="warning" v-if="r.viz">图表</el-tag>
                <el-tag size="small" type="success" v-if="r.report_draft">报告</el-tag>
              </div>
            </div>
            <div class="section-item rag-section-item" v-for="(chunk, j) in selectedRagChunks" :key="'rag-' + j">
              <span class="section-num rag-num">{{ selectedResults.length + j + 1 }}</span>
              <span>{{ chunk.source || '知识库内容' }}</span>
              <div class="section-tags">
                <el-tag size="small" type="success">知识库</el-tag>
                <el-tag size="small" type="info" v-if="chunk.kb_name">{{ chunk.kb_name }}</el-tag>
              </div>
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <!-- Analysis picker dialog -->
    <el-dialog v-model="showPicker" title="选择分析结果" width="750px">
      <el-table
        :data="availableResults"
        v-loading="loadingResults"
        @selection-change="onPickerChange"
        row-key="id"
      >
        <el-table-column type="selection" width="40" />
        <el-table-column prop="title" label="标题" show-overflow-tooltip />
        <el-table-column prop="question" label="原始问题" show-overflow-tooltip />
        <el-table-column label="数据源" width="120">
          <template #default="{ row }">{{ row.datasource_id || '-' }}</template>
        </el-table-column>
        <el-table-column prop="created_at" label="创建时间" width="110">
          <template #default="{ row }">{{ row.created_at?.slice(0, 10) }}</template>
        </el-table-column>
        <el-table-column label="洞察" width="60">
          <template #default="{ row }">{{ row.insights?.length || 0 }}</template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="showPicker = false">取消</el-button>
        <el-button type="primary" @click="confirmPicker">确认添加</el-button>
      </template>
    </el-dialog>

    <!-- Phase 2: Executive Summary Preview Dialog -->
    <el-dialog
      v-model="showPreviewDialog"
      title="执行摘要预览"
      width="700px"
      :close-on-click-modal="false"
    >
      <div class="preview-dialog-content">
        <div v-if="previewLoading" class="preview-loading">
          <el-skeleton :rows="6" animated />
        </div>
        <div v-else class="summary-content">
          <div class="summary-header">
            <el-icon size="24" color="var(--el-color-primary)"><Document /></el-icon>
            <span class="summary-title">AI 生成的执行摘要</span>
          </div>
          <el-divider />
          <div class="summary-body">
            {{ executiveSummaryPreview }}
          </div>
          <el-divider />
          <div class="summary-footer">
            <el-alert
              title="此摘要基于当前选中的分析结果生成，实际报告将包含更详细的内容"
              type="info"
              :closable="false"
              show-icon
            />
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="showPreviewDialog = false">关闭</el-button>
        <el-button type="primary" @click="showPreviewDialog = false; generateReport()">
          确认并生成报告
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Edit, Monitor, Memo, Plus, Delete, Rank, Document, View, Search, Timer, CircleCheckFilled } from '@element-plus/icons-vue'
import draggable from 'vuedraggable'
import { listAnalysisResults } from '@/api/bio-ai/data-chat'
import type { SavedAnalysisResult, VectorSearchResult, KnowledgeBaseVO } from '@/api/bio-ai/types'
import { ReportApi, KnowledgeApi, AnalysisApi } from '@/api/bio-ai'
import { safeApiCall, extractApiData } from '@/utils/api-helper'
import { RAG_CONSTANTS } from '@/constants/rag'

defineOptions({ name: 'BioAiReportGenerate' })

const router = useRouter()
const generating = ref(false)

// Phase 4.2: Enhanced Template Selector Data
const reportTemplates = ref([
  {
    value: 'scientific',
    name: '学术论文',
    description: '学术格式，包含摘要、关键词、参考文献标准结构',
    gradient: 'linear-gradient(135deg, #f5f7fa 0%, #e4e7f1 100%)',
    titleColor: '#1a365d',
    lineWidths: ['60%', '80%', '70%', '50%'],
    features: ['摘要', '关键词', '参考文献']
  },
  {
    value: 'management',
    name: '管理简报',
    description: '管理决策导向，突出关键指标、风险评估和行动建议',
    gradient: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    titleColor: '#2c3e50',
    lineWidths: ['40%', '90%', '85%', '60%'],
    features: ['关键指标', '风险评估', '行动建议']
  },
  {
    value: 'public',
    name: '公众传播',
    description: '公众传播风格，图文并茂，语言通俗',
    gradient: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)',
    titleColor: '#e74c3c',
    lineWidths: ['70%', '60%', '80%', '40%'],
    features: ['图文并茂', '通俗语言', '案例故事']
  }
])
const formRef = ref<FormInstance>()

const formData = reactive({
  title: '',
  format: 'html' as string,
  includeCharts: true,
  additionalNotes: '',
  narrativeStyle: 'technical' as string,
  reportTemplate: 'scientific' as string, // Phase 2: template selector
  autoOrganize: true,
  includeRecommendations: false,
})

const rules: FormRules = {
  title: [{ required: true, message: '请输入报告标题', trigger: 'blur' }],
}

const selectedResults = ref<SavedAnalysisResult[]>([])
const showPicker = ref(false)

// Phase 2: Executive summary preview
const showPreviewDialog = ref(false)
const previewLoading = ref(false)
const executiveSummaryPreview = ref('')

const previewExecutiveSummary = async () => {
  if (!selectedResults.value.length) {
    ElMessage.warning('请至少选择一项分析结果')
    return
  }
  previewLoading.value = true
  try {
    // Call backend to generate preview
    const res: any = await ReportApi.previewReport({
      analysisResultIds: selectedResults.value.map(r => r.id),
      narrativeStyle: formData.narrativeStyle,
      reportTemplate: formData.reportTemplate,
      includeRecommendations: formData.includeRecommendations,
    })
    const data = res?.data ?? res ?? {}
    executiveSummaryPreview.value = data.executive_summary || '暂无预览内容'
    showPreviewDialog.value = true
  } catch (e) {
    console.error('Preview failed:', e)
    ElMessage.error('预览生成失败')
  } finally {
    previewLoading.value = false
  }
}

// Phase 3: version history cache
const versionHistories = ref<Record<string, any[]>>({})
const loadingHistory = ref<Record<string, boolean>>({})

const loadVersionHistory = async (item: SavedAnalysisResult) => {
  if (versionHistories.value[item.id] || loadingHistory.value[item.id]) return
  loadingHistory.value[item.id] = true
  try {
    const res: any = await AnalysisApi.getAnalysisHistory(item.id)
    const data = res?.data ?? res ?? []
    versionHistories.value[item.id] = Array.isArray(data) ? data : []
  } catch (e) {
    console.warn('Failed to load history:', e)
  } finally {
    loadingHistory.value[item.id] = false
  }
}

const swapVersion = (index: number, version: any) => {
  selectedResults.value[index] = version
}
const loadingResults = ref(false)
const availableResults = ref<SavedAnalysisResult[]>([])
const pickerSelection = ref<SavedAnalysisResult[]>([])

// RAG search state
interface RagChunk {
  id: string
  content: string
  source: string
  score: number
  kb_name: string
}

const loadingKbs = ref(false)
const knowledgeBases = ref<KnowledgeBaseVO[]>([])
const selectedKbIds = ref<string[]>([])
const ragSearchQuery = ref('')
const searchingRag = ref(false)
const ragSearchResults = ref<VectorSearchResult[]>([])
const selectedRagChunks = ref<RagChunk[]>([])

// Load knowledge bases on mount
onMounted(async () => {
  loadingKbs.value = true
  try {
    const result = await safeApiCall(() => KnowledgeApi.getKnowledgeBaseList() as any, {
      silent: true
    })
    if (result.success) {
      knowledgeBases.value = extractApiData(result.data, [])
    }
  } catch (error) {
    console.error('加载知识库列表失败:', error)
  } finally {
    loadingKbs.value = false
  }
})

watch(showPicker, async (val) => {
  if (val) {
    loadingResults.value = true
    try {
      const result = await safeApiCall(() => listAnalysisResults({ limit: 200 }), {
        silent: true
      })
      if (result.success) {
        availableResults.value = extractApiData(result.data, [])
      }
    } finally {
      loadingResults.value = false
    }
  }
})

const onPickerChange = (sel: SavedAnalysisResult[]) => {
  pickerSelection.value = sel
}

const confirmPicker = () => {
  for (const item of pickerSelection.value) {
    if (!selectedResults.value.find(r => r.id === item.id)) {
      selectedResults.value.push(item)
    }
  }
  showPicker.value = false
  pickerSelection.value = []
}

// RAG search
const searchRag = async () => {
  if (!ragSearchQuery.value.trim()) {
    ElMessage.warning('请输入搜索关键词')
    return
  }
  if (selectedKbIds.value.length === 0) {
    ElMessage.warning('请先选择知识库')
    return
  }

  searchingRag.value = true
  try {
    let apiCall
    if (selectedKbIds.value.length === 1) {
      apiCall = () => KnowledgeApi.searchVectors(selectedKbIds.value[0], {
        query: ragSearchQuery.value,
        topK: RAG_CONSTANTS.SEARCH.DEFAULT_TOP_K,
        scoreThreshold: RAG_CONSTANTS.SEARCH.DEFAULT_SCORE_THRESHOLD
      })
    } else {
      apiCall = () => KnowledgeApi.searchAcrossKnowledgeBases(selectedKbIds.value, {
        query: ragSearchQuery.value,
        topK: RAG_CONSTANTS.SEARCH.DEFAULT_TOP_K,
        scoreThreshold: RAG_CONSTANTS.SEARCH.DEFAULT_SCORE_THRESHOLD
      })
    }

    const result = await safeApiCall(apiCall, {
      showErrorMessage: true,
      errorMessage: '搜索失败'
    })

    if (result.success) {
      ragSearchResults.value = extractApiData(result.data, [])
      if (ragSearchResults.value.length === 0) {
        ElMessage.info('未找到相关结果')
      }
    }
  } finally {
    searchingRag.value = false
  }
}

const isRagChunkSelected = (result: VectorSearchResult): boolean => {
  return selectedRagChunks.value.some(
    c => c.content === result.content && c.source === result.metadata.filename
  )
}

const addRagChunk = (result: VectorSearchResult) => {
  if (isRagChunkSelected(result)) return

  // Find the correct knowledge base name for this chunk
  let kbName = ''

  if (selectedKbIds.value.length === 1) {
    // Single KB selection - use the selected KB name
    const selectedKb = knowledgeBases.value.find(kb => selectedKbIds.value.includes(kb.id))
    kbName = selectedKb?.name || ''
  } else {
    // Multiple KB selection - use a generic label since we can't determine the exact KB from the result
    kbName = '多知识库'
  }

  selectedRagChunks.value.push({
    id: `${result.metadata.filename}-${result.metadata.chunkIndex}-${Date.now()}`,
    content: result.content,
    source: result.metadata.filename,
    score: result.score,
    kb_name: kbName,
  })
}

const generateReport = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (!selectedResults.value.length) {
    ElMessage.warning('请至少选择一项分析结果')
    return
  }

  generating.value = true
  try {
    const res: any = await ReportApi.generateReportFromAnalysis({
      title: formData.title,
      format: formData.format,
      includeCharts: formData.includeCharts,
      analysisResultIds: selectedResults.value.map(r => r.id),
      additionalNotes: formData.additionalNotes || undefined,
      ragChunks: selectedRagChunks.value.length > 0
        ? selectedRagChunks.value.map(c => ({
            content: c.content,
            source: c.source,
            score: c.score,
            kb_name: c.kb_name,
          }))
        : undefined,
      narrativeStyle: formData.narrativeStyle,
      reportTemplate: formData.reportTemplate,
      autoOrganize: formData.autoOrganize,
      includeRecommendations: formData.includeRecommendations,
    })
    // Interceptor unwraps code=0 responses, so res may be {id} directly or CommonResult
    const reportId = res?.id || res?.data?.id
    if (reportId) {
      ElMessage.success('报告已从分析结果生成')
      router.push('/bio-ai/report/list')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '生成报告失败')
  } finally {
    generating.value = false
  }
}
</script>

<style lang="scss" scoped>
.report-generate {
  padding: 16px;

  // Phase 2: Preview dialog styles
  .preview-dialog-content {
    min-height: 200px;

    .preview-loading {
      padding: 20px;
    }

    .summary-content {
      .summary-header {
        display: flex;
        align-items: center;
        gap: 12px;
        margin-bottom: 16px;

        .summary-title {
          font-size: 18px;
          font-weight: 600;
          color: var(--el-text-color-primary);
        }
      }

      .summary-body {
        font-size: 14px;
        line-height: 1.8;
        color: var(--el-text-color-regular);
        white-space: pre-wrap;
        padding: 16px;
        background: var(--el-fill-color-light);
        border-radius: 8px;
        min-height: 150px;
      }

      .summary-footer {
        margin-top: 16px;
      }
    }
  }

  .page-title {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .generate-content {
    display: grid;
    grid-template-columns: 1fr 360px;
    gap: 16px;
    margin-top: 16px;
  }

  .card-header {
    display: flex;
    align-items: center;
    gap: 8px;
    font-weight: 500;
  }

  .analysis-picker {
    width: 100%;

    .selected-results {
      margin-top: 12px;

      .result-card {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 8px 12px;
        background: var(--el-fill-color-light);
        border: 1px solid var(--el-border-color-lighter);
        border-radius: 4px;
        margin-bottom: 6px;

        .drag-handle {
          cursor: grab;
          color: var(--el-text-color-secondary);
        }

        .result-info {
          flex: 1;
          display: flex;
          align-items: center;
          gap: 8px;
          min-width: 0;

          .result-title {
            font-weight: 500;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
          }
        }
      }
    }

    .empty-hint {
      margin-top: 12px;
      padding: 16px;
      text-align: center;
      color: var(--el-text-color-secondary);
      background: var(--el-fill-color-light);
      border-radius: 4px;
    }
  }

  .rag-picker {
    width: 100%;

    .rag-search-results {
      margin-top: 8px;
      max-height: 300px;
      overflow-y: auto;
      border: 1px solid var(--el-border-color-lighter);
      border-radius: 4px;
      padding: 8px;

      .rag-result-item {
        padding: 8px;
        border-bottom: 1px solid var(--el-border-color-lighter);

        &:last-child {
          border-bottom: none;
        }

        .rag-result-header {
          display: flex;
          align-items: center;
          gap: 8px;
          margin-bottom: 4px;
        }

        .rag-result-content {
          font-size: 13px;
          color: var(--el-text-color-regular);
          line-height: 1.5;
          white-space: pre-wrap;
        }
      }
    }

    .results-header {
      font-size: 13px;
      font-weight: 500;
      color: var(--el-text-color-secondary);
      margin-bottom: 8px;
    }

    .selected-rag-chunks {
      .result-card {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 8px 12px;
        background: var(--el-fill-color-light);
        border: 1px solid var(--el-border-color-lighter);
        border-radius: 4px;
        margin-bottom: 6px;

        .drag-handle {
          cursor: grab;
          color: var(--el-text-color-secondary);
        }

        .result-info {
          flex: 1;
          display: flex;
          align-items: center;
          gap: 8px;
          min-width: 0;

          .result-title {
            font-weight: 500;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
          }
        }
      }
    }
  }

  .preview-card {
    .preview-content {
      .preview-title {
        font-size: 18px;
        font-weight: 600;
        text-align: center;
      }

      .preview-info .info-item {
        display: flex;
        align-items: center;
        gap: 8px;
        margin-bottom: 8px;

        .label {
          color: var(--el-text-color-secondary);
          font-size: 13px;
        }
      }

      .preview-sections .section-item {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 8px 12px;
        background: var(--el-fill-color-light);
        border: 1px solid var(--el-border-color-lighter);
        border-radius: 4px;
        margin-bottom: 6px;
        font-size: 13px;

        .section-num {
          width: 20px;
          height: 20px;
          border-radius: 50%;
          background: var(--el-color-primary);
          color: #fff;
          display: flex;
          align-items: center;
          justify-content: center;
          font-size: 12px;
          flex-shrink: 0;
        }

        .rag-num {
          background: var(--el-color-success);
        }

        .section-tags {
          margin-left: auto;
          display: flex;
          gap: 4px;
        }
      }

      .rag-section-item {
        background: var(--el-fill-color-lighter);
        border-color: var(--el-color-success-light-7);
      }
    }

    // Phase 4.2: Enhanced Template Selector Styles
    .template-selector {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 16px;

      .template-card {
        position: relative;
        border: 2px solid var(--el-border-color-lighter);
        border-radius: 12px;
        overflow: hidden;
        cursor: pointer;
        transition: all 0.3s ease;
        background: white;

        &:hover {
          transform: translateY(-4px);
          box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
          border-color: var(--el-color-primary-light-5);
        }

        &.active {
          border-color: var(--el-color-primary);
          box-shadow: 0 0 0 3px var(--el-color-primary-light-8);
        }

        .template-preview {
          height: 120px;
          padding: 16px;
          display: flex;
          align-items: center;
          justify-content: center;

          .preview-layout {
            width: 100%;
            max-width: 160px;
            background: white;
            border-radius: 6px;
            overflow: hidden;
            box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);

            .preview-title-bar {
              height: 8px;
              width: 100%;
            }

            .preview-content {
              padding: 12px;
              display: flex;
              flex-direction: column;
              gap: 6px;

              .preview-line {
                height: 4px;
                background: #e2e8f0;
                border-radius: 2px;
              }
            }
          }
        }

        .template-info {
          padding: 16px;
          border-top: 1px solid var(--el-border-color-lighter);

          .template-name {
            font-weight: 600;
            font-size: 16px;
            margin-bottom: 6px;
            color: var(--el-text-color-primary);
          }

          .template-desc {
            font-size: 13px;
            color: var(--el-text-color-secondary);
            line-height: 1.5;
            margin-bottom: 12px;
            min-height: 40px;
          }

          .template-features {
            display: flex;
            flex-wrap: wrap;
            gap: 6px;
          }
        }

        .template-check {
          position: absolute;
          top: 12px;
          right: 12px;
          width: 24px;
          height: 24px;
          background: white;
          border-radius: 50%;
          display: flex;
          align-items: center;
          justify-content: center;
          box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
        }
      }
    }
  }
}

@media (max-width: 900px) {
  .report-generate .generate-content {
    grid-template-columns: 1fr;
  }

  .template-selector {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 1200px) and (min-width: 901px) {
  .template-selector {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
