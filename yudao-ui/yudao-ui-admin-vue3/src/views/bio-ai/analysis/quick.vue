<template>
  <div class="quick-analysis">
    <!-- Phase 3: AI Analysis Suggestions Panel -->
    <el-card v-if="analysisSuggestions.length > 0" class="suggestions-card" style="margin-bottom: 16px">
      <template #header>
        <div class="suggestions-header">
          <el-icon style="color: var(--el-color-warning)"><MagicStick /></el-icon>
          <span>AI推荐分析</span>
          <el-tag type="warning" size="small">{{ analysisSuggestions.length }}</el-tag>
          <span style="margin-left: auto; font-size: 12px; color: var(--el-text-color-secondary)">基于当前数据特征自动推荐</span>
        </div>
      </template>
      <div class="suggestions-list">
        <div
          v-for="(s, idx) in analysisSuggestions"
          :key="idx"
          class="suggestion-item"
          @click="applySuggestion(s)"
        >
          <div class="suggestion-top">
            <span class="suggestion-name">{{ s.name }}</span>
            <el-tag
              size="small"
              :type="s.confidence >= 0.9 ? 'success' : s.confidence >= 0.8 ? 'warning' : 'info'"
            >
              {{ s.confidence >= 0.9 ? '强烈推荐' : s.confidence >= 0.8 ? '推荐' : '可选' }}
            </el-tag>
          </div>
          <div class="suggestion-reason">{{ s.reason }}</div>
          <div class="suggestion-question">{{ s.suggested_question }}</div>
        </div>
      </div>
    </el-card>

    <el-card>
      <template #header>
        <div class="header">
          <span>快速分析</span>
          <el-tag type="info" size="small">AI驱动的智能数据分析</el-tag>
        </div>
      </template>

      <!-- 常用问题快捷按钮 -->
      <div class="quick-questions">
        <span class="label">常用问题：</span>
        <el-button
          v-for="q in quickQuestions"
          :key="q"
          size="small"
          @click="question = q"
        >
          {{ q }}
        </el-button>
      </div>

      <div class="analysis-input">
        <el-input
          v-model="question"
          type="textarea"
          :rows="3"
          placeholder="输入您的分析问题，例如：分析保护区内物种多样性指数的变化趋势"
        />
        <!-- Phase 1: Advanced options -->
        <div class="nl-options">
          <el-collapse>
            <el-collapse-item title="高级选项" name="advanced">
              <el-form-item label="分析侧重点">
                <el-input
                  v-model="customContext"
                  type="textarea"
                  :rows="2"
                  placeholder="例如：重点关注濒危物种的分布情况"
                />
              </el-form-item>
              <el-form-item label="输出风格">
                <el-radio-group v-model="outputStyle">
                  <el-radio-button value="summary">简洁总结</el-radio-button>
                  <el-radio-button value="detailed">详细分析</el-radio-button>
                  <el-radio-button value="technical">技术报告</el-radio-button>
                </el-radio-group>
              </el-form-item>
              <el-form-item label="分析概念">
                <el-select
                  v-model="selectedConcepts"
                  placeholder="选择分析概念（可选）"
                  multiple
                  collapse-tags
                  collapse-tags-tooltip
                  style="width: 100%"
                >
                  <el-option
                    v-for="(concept, key) in concepts"
                    :key="key"
                    :label="concept.name"
                    :value="key"
                  >
                    <div>
                      <span>{{ concept.name }}</span>
                      <div style="font-size: 12px; color: var(--el-text-color-secondary)">{{ concept.description }}</div>
                    </div>
                  </el-option>
                </el-select>
              </el-form-item>
            </el-collapse-item>
          </el-collapse>
        </div>
        <div class="input-actions">
          <el-button @click="question = ''">清空</el-button>
          <el-button type="primary" @click="analyze" :loading="analyzing">
            <el-icon><DataAnalysis /></el-icon>
            开始分析
          </el-button>
        </div>
      </div>

      <div v-if="result" class="analysis-result">
        <!-- Phase 3: suggest next analyses after getting a result -->
        <div v-if="nextSuggestions.length > 0" class="next-suggestions">
          <div class="next-title"><el-icon><MagicStick /></el-icon> 推荐下一步分析</div>
          <el-space wrap>
            <el-button
              v-for="(s, i) in nextSuggestions"
              :key="i"
              size="small"
              type="primary"
              plain
              @click="applySuggestion(s)"
            >
              {{ s.name }}
            </el-button>
          </el-space>
        </div>
        <el-divider />
        
        <div class="result-answer">
          <div class="section-title">
            <el-icon><Document /></el-icon>
            分析结果
            <el-tag v-if="wikiHits.length > 0" type="warning" size="small" effect="dark" style="margin-left: 8px">
              <el-icon><Reading /></el-icon>
              Wiki 知识增强
            </el-tag>
          </div>
          <div class="answer-content">
            <MarkdownRenderer :content="result.answer" />
          </div>
        </div>

        <!-- Phase 3: Related Wiki pages -->
        <div v-if="wikiHits.length > 0" class="result-wiki">
          <div class="section-title">
            <el-icon style="color: #f59e0b"><Reading /></el-icon>
            相关百科
            <el-tag size="small" type="warning" effect="plain">{{ wikiHits.length }}</el-tag>
          </div>
          <div class="wiki-hits">
            <div
              v-for="hit in wikiHits"
              :key="hit.page_id"
              class="wiki-hit"
              @click="openWikiDrawer(hit.page_id)"
            >
              <div class="wiki-hit-top">
                <strong>{{ hit.title }}</strong>
                <span class="wiki-hit-score">
                  {{ (hit.score * 100).toFixed(0) }}%
                  <span class="match-type">· {{ matchTypeLabel(hit.match_type) }}</span>
                </span>
              </div>
              <div v-if="hit.summary" class="wiki-hit-summary">{{ hit.summary }}</div>
              <div class="wiki-hit-meta">
                <el-tag v-if="hit.category" size="small">{{ hit.category }}</el-tag>
                <span class="wiki-slug">/{{ hit.slug }}</span>
              </div>
            </div>
          </div>
        </div>

        <div v-if="result.chartConfig" class="result-chart">
          <div class="section-title">
            <el-icon><PieChart /></el-icon>
            可视化图表
          </div>
          <ChartPanel :option="chartOption" :height="350" />
        </div>

        <div v-if="result.data" class="result-data">
          <div class="section-title">
            <el-icon><Grid /></el-icon>
            原始数据
          </div>
          <el-table :data="result.data" max-height="300" stripe>
            <el-table-column
              v-for="col in dataColumns"
              :key="col"
              :prop="col"
              :label="col"
              min-width="120"
            />
          </el-table>
        </div>
      </div>
    </el-card>

    <WikiPageDrawer v-model:visible="wikiDrawerVisible" :page-id="wikiDrawerPageId" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { DataAnalysis, PieChart, Document, Grid, MagicStick, Reading } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { QuickAnalysisResponse } from '@/api/bio-ai/types'
import { AnalysisApi, WikiApi } from '@/api/bio-ai'
import type { WikiSearchHit } from '@/api/bio-ai/wiki'
import ChartPanel from '@/components/bio-ai/ChartPanel.vue'
import MarkdownRenderer from '@/components/bio-ai/MarkdownRenderer.vue'
import WikiPageDrawer from '@/components/bio-ai/WikiPageDrawer.vue'

defineOptions({ name: 'BioAiAnalysisQuick' })

const analyzing = ref(false)
const question = ref('')
const result = ref<QuickAnalysisResponse | null>(null)

// Phase 1: NL enhancement & concepts
const customContext = ref('')
const outputStyle = ref('detailed')
const selectedConcepts = ref<string[]>([])
const concepts = ref<Record<string, { name: string; description: string }>>({})

// Phase 3: AI suggestions
interface Suggestion {
  type: string; name: string; reason: string; confidence: number; suggested_question: string
}
const analysisSuggestions = ref<Suggestion[]>([])
const nextSuggestions = ref<Suggestion[]>([])

const loadSuggestions = async (columns: string[] = []) => {
  try {
    const res: any = await AnalysisApi.suggestAnalyses({ columns, data_sample: {} })
    const data = res?.data ?? res ?? []
    analysisSuggestions.value = Array.isArray(data) ? data.slice(0, 4) : []
  } catch (e) {
    console.warn('Failed to load suggestions:', e)
  }
}

const applySuggestion = (s: Suggestion) => {
  question.value = s.suggested_question || s.name
  ElMessage.success(`已选择推荐分析: ${s.name}`)
}

onMounted(async () => {
  try {
    const res = await AnalysisApi.getConcepts()
    if (res.code === 0) concepts.value = res.data || {}
  } catch (e) {
    console.warn('Failed to load concepts:', e)
  }
  // Load default suggestions (no specific columns yet)
  await loadSuggestions()
})

const quickQuestions = [
  '物种多样性指数分析',
  '保护区物种分布统计',
  '濒危物种数量趋势',
  '监测数据年度对比'
]

const chartOption = computed(() => {
  if (!result.value?.chartConfig) return {}
  const config = result.value.chartConfig as any
  return {
    title: { text: config.title, left: 'center' },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: config.labels || [] },
    yAxis: { type: 'value' },
    series: config.datasets?.map((ds: any) => ({
      name: ds.label,
      type: config.type || 'bar',
      data: ds.data,
      smooth: true
    })) || []
  }
})

const dataColumns = computed(() => {
  if (!result.value?.data?.length) return []
  return Object.keys(result.value.data[0])
})

// Phase 3: Related Wiki integration
const wikiHits = ref<WikiSearchHit[]>([])
const wikiDrawerVisible = ref(false)
const wikiDrawerPageId = ref<number | null>(null)

const loadRelatedWiki = async (q: string) => {
  wikiHits.value = []
  try {
    const res: any = await WikiApi.searchWiki({ query: q, top_k: 5, min_score: 0.01 })
    if (res?.code === 0) {
      wikiHits.value = res.data?.results || []
    }
  } catch (e) {
    console.warn('Wiki search failed (non-critical):', e)
  }
}

const openWikiDrawer = (pageId: number) => {
  wikiDrawerPageId.value = pageId
  wikiDrawerVisible.value = true
}

const matchTypeLabel = (t: string) => {
  if (t === 'vector') return '语义'
  if (t === 'keyword') return '关键字'
  if (t === 'hybrid') return '混合'
  return t
}

const analyze = async () => {
  if (!question.value.trim()) {
    ElMessage.warning('请输入分析问题')
    return
  }
  analyzing.value = true
  result.value = null
  nextSuggestions.value = []
  try {
    const res = await AnalysisApi.quickAnalysis({
      question: question.value,
      custom_context: customContext.value || undefined,
      output_style: outputStyle.value,
      custom_concepts: selectedConcepts.value.length > 0 ? selectedConcepts.value : undefined,
    })
    if (res.code === 0) {
      result.value = res.data
      // Phase 3: Fetch related wiki pages for the question
      await loadRelatedWiki(question.value)
      // After result: suggest follow-up analyses based on result columns
      const cols = result.value?.data?.length
        ? Object.keys(result.value.data[0])
        : []
      if (cols.length > 0) {
        const sugRes: any = await AnalysisApi.suggestAnalyses({ columns: cols, data_sample: {} })
        const sugData = sugRes?.data ?? sugRes ?? []
        // Show top 3 suggestions different from current question
        nextSuggestions.value = (Array.isArray(sugData) ? sugData : [])
          .filter((s: Suggestion) => s.suggested_question !== question.value)
          .slice(0, 3)
      }
    }
  } catch (error) {
    ElMessage.error('分析失败')
  } finally {
    analyzing.value = false
  }
}
</script>

<style lang="scss" scoped>
.quick-analysis {
  padding: 16px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .quick-questions {
    margin-bottom: 16px;
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;

    .label {
      color: var(--el-text-color-secondary);
      font-size: 14px;
    }
  }

  .input-actions {
    display: flex;
    justify-content: flex-end;
    gap: 8px;
    margin-top: 12px;
  }

  .nl-options {
    margin-top: 12px;

    :deep(.el-collapse-item__header) {
      font-size: 13px;
      color: var(--el-text-color-secondary);
    }

    :deep(.el-form-item) {
      margin-bottom: 12px;
    }
  }

  .section-title {
    font-weight: 500;
    margin-bottom: 12px;
    color: var(--el-text-color-primary);
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .analysis-result {
    .next-suggestions {
      padding: 12px 16px;
      background: var(--el-color-primary-light-9);
      border-radius: 8px;
      margin-bottom: 12px;

      .next-title {
        font-size: 13px;
        font-weight: 500;
        color: var(--el-color-primary);
        margin-bottom: 8px;
        display: flex;
        align-items: center;
        gap: 4px;
      }
    }

    .result-answer,
    .result-chart,
    .result-data,
    .result-wiki {
      margin-bottom: 24px;
    }

    .result-wiki {
      .wiki-hits {
        display: grid;
        grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
        gap: 10px;
      }

      .wiki-hit {
        background: #fffbeb;
        border: 1px solid #fde68a;
        border-left: 3px solid #f59e0b;
        border-radius: 6px;
        padding: 10px 12px;
        cursor: pointer;
        transition: all 0.15s;

        &:hover {
          background: #fef3c7;
          border-left-color: #d97706;
          transform: translateY(-1px);
        }

        .wiki-hit-top {
          display: flex;
          justify-content: space-between;
          align-items: center;
          gap: 8px;
          margin-bottom: 4px;
          color: #92400e;
        }

        .wiki-hit-score {
          font-size: 11px;
          color: var(--el-color-success);
          font-weight: 500;
          white-space: nowrap;

          .match-type {
            color: var(--el-text-color-placeholder);
          }
        }

        .wiki-hit-summary {
          font-size: 12px;
          color: var(--el-text-color-regular);
          line-height: 1.5;
          margin-bottom: 6px;
          display: -webkit-box;
          -webkit-line-clamp: 2;
          -webkit-box-orient: vertical;
          overflow: hidden;
        }

        .wiki-hit-meta {
          display: flex;
          gap: 8px;
          align-items: center;

          .wiki-slug {
            font-family: monospace;
            font-size: 11px;
            color: #b45309;
          }
        }
      }
    }

    .answer-content {
      padding: 16px;
      background: var(--el-fill-color-light);
      border-radius: 8px;
      line-height: 1.8;
    }
  }
}

.suggestions-card {
  .suggestions-header {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .suggestions-list {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
    gap: 10px;
  }

  .suggestion-item {
    padding: 10px 12px;
    border: 1px solid var(--el-border-color-light);
    border-radius: 8px;
    cursor: pointer;
    transition: all 0.2s;

    &:hover {
      border-color: var(--el-color-primary);
      background: var(--el-color-primary-light-9);
    }

    .suggestion-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 4px;
    }

    .suggestion-name {
      font-weight: 500;
      font-size: 13px;
    }

    .suggestion-reason {
      font-size: 12px;
      color: var(--el-text-color-secondary);
      margin-bottom: 4px;
    }

    .suggestion-question {
      font-size: 12px;
      color: var(--el-color-primary);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  }
}
</style>
