<template>
  <div class="bi-analyze">
    <div class="analyze-layout">
      <!-- 左侧：分析面板 -->
      <div class="analyze-panel">
        <el-card>
          <template #header>
            <div class="card-header">
              <div class="header-left">
                <el-icon :size="20" :color="'var(--el-color-primary)'"><TrendCharts /></el-icon>
                <span class="title">BI智能分析</span>
                <el-tag type="warning" size="small">GPT-Vis</el-tag>
              </div>
              <el-button text @click="$router.push('/bio-ai/data-chat/datasources')">
                <el-icon><Setting /></el-icon>
                数据源管理
              </el-button>
            </div>
          </template>

          <!-- 数据源选择 -->
          <div class="analyze-header">
            <el-select v-model="selectedDatasource" placeholder="选择数据源" style="width: 100%" @change="onDatasourceChange">
              <el-option
                v-for="ds in datasources"
                :key="ds.id"
                :label="ds.name"
                :value="ds.id"
              >
                <div class="ds-option">
                  <span>{{ ds.name }}</span>
                  <div class="ds-info">
                    <el-tag size="small">{{ ds.type.toUpperCase() }}</el-tag>
                    <span class="table-count">{{ ds.tableCount || 0 }}表</span>
                  </div>
                </div>
              </el-option>
            </el-select>
          </div>

          <!-- 数据模块选择 -->
          <div class="primary-tables-section">
            <div class="section-label">
              <span>数据模块（可多选）</span>
              <el-tooltip content="选择要分析的数据模块，可跨模块联合分析" placement="top">
                <el-icon><QuestionFilled /></el-icon>
              </el-tooltip>
            </div>
            <el-select
              v-model="selectedModules"
              multiple
              collapse-tags
              collapse-tags-tooltip
              :max-collapse-tags="3"
              placeholder="选择数据模块（可多选）"
              style="width: 100%"
              filterable
            >
              <el-option-group
                v-for="group in moduleGroups"
                :key="group.label"
                :label="group.label"
              >
                <el-option
                  v-for="mod in group.modules"
                  :key="mod.key"
                  :label="mod.label"
                  :value="mod.key"
                >
                  <div class="table-option">
                    <span class="table-name">{{ mod.label }}</span>
                  </div>
                </el-option>
              </el-option-group>
            </el-select>
          </div>

          <!-- 常用分析快捷按钮 -->
          <div class="quick-analyses">
            <el-button
              v-for="q in quickAnalyses"
              :key="q"
              size="small"
              round
              @click="question = q"
            >
              {{ q }}
            </el-button>
          </div>

          <!-- 分析技能选择 -->
          <div class="skill-selector" v-if="selectedDatasource">
            <div class="section-label">
              <el-icon><MagicStick /></el-icon>
              <span>分析技能</span>
              <el-tooltip content="选择分析技能可指定分析方式，留空则由AI自动选择" placement="top">
                <el-icon><QuestionFilled /></el-icon>
              </el-tooltip>
            </div>
            <div class="skill-controls">
              <el-select
                v-model="selectedSkill"
                placeholder="自动选择"
                clearable
                style="flex: 1"
              >
                <el-option
                  v-for="skill in availableSkills"
                  :key="skill.value"
                  :label="skill.label"
                  :value="skill.value"
                >
                  <div class="skill-option">
                    <span class="skill-label">{{ skill.label }}</span>
                    <span class="skill-desc">{{ skill.description }}</span>
                  </div>
                </el-option>
              </el-select>
              <el-radio-group v-model="selectedSkillMode" size="small">
                <el-radio-button value="auto">自动</el-radio-button>
                <el-radio-button value="manual">手动</el-radio-button>
                <el-radio-button value="hybrid">混合</el-radio-button>
              </el-radio-group>
            </div>
          </div>

          <!-- 分析输入 -->
          <div class="analyze-input">
            <el-input
              v-model="question"
              type="textarea"
              :rows="4"
              placeholder="描述您想分析的数据问题，例如：&#10;• 分析各科物种数量分布&#10;• 比较不同保护级别的物种数量&#10;• 统计年度物种新增趋势"
            />
            <!-- Phase 1: NL enhancement options -->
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
            <div class="analyze-actions">
              <div class="options">
                <el-checkbox v-model="enableViz">
                  <el-icon><PieChart /></el-icon> 智能图表
                </el-checkbox>
                <el-checkbox v-model="enableInsights">
                  <el-icon><Opportunity /></el-icon> 数据洞察
                </el-checkbox>
              </div>
              <div class="buttons">
                <el-button @click="clearAnalyze" :disabled="!question && !analyzeResult">
                  清空
                </el-button>
                <el-button
                  type="primary"
                  @click="executeAnalyze"
                  :loading="analyzing"
                  :disabled="!selectedDatasource || !question.trim()"
                >
                  <el-icon><TrendCharts /></el-icon>
                  开始分析
                </el-button>
              </div>
            </div>
          </div>
        </el-card>

        <!-- 分析结果 -->
        <el-card v-if="analyzeResult" class="result-card">
          <template #header>
            <div class="result-header">
              <span>分析结果</span>
              <div class="result-stats">
                <el-tag v-if="analyzeResult.skillName" type="primary" size="small" effect="dark">
                  <el-icon><MagicStick /></el-icon>
                  {{ skillDisplayName(analyzeResult.skillName) }}
                </el-tag>
                <el-tag type="info" size="small">{{ analyzeResult.data?.rowCount || 0 }} 行</el-tag>
                <el-tag type="success" size="small">{{ analyzeResult.meta?.processingTimeMs || 0 }}ms</el-tag>
                <el-tag v-if="analyzeResult.sqlPlan?.permissionApplied" type="warning" size="small">
                  <el-icon><Lock /></el-icon> 已应用权限
                </el-tag>
                <el-button
                  type="success"
                  size="small"
                  :loading="saving"
                  @click="saveCurrentResult"
                >
                  <el-icon><Star /></el-icon>
                  保存分析结果
                </el-button>
                <el-button
                  v-if="lastSavedResultId"
                  type="primary"
                  size="small"
                  plain
                  :loading="refining"
                  @click="showRefineDialog = true"
                >
                  <el-icon><Refresh /></el-icon>
                  优化分析
                </el-button>
                <el-button
                  v-if="lastSavedResultId"
                  type="info"
                  size="small"
                  plain
                  @click="loadAnalysisHistory"
                >
                  <el-icon><Document /></el-icon>
                  版本历史
                </el-button>
              </div>
            </div>
          </template>

          <!-- 分析摘要（来自技能） -->
          <div v-if="analyzeResult.reportDraft" class="report-draft-section">
            <div class="section-title">
              <el-icon><MagicStick /></el-icon>
              分析摘要
            </div>
            <div class="report-draft-content">
              {{ analyzeResult.reportDraft }}
            </div>
          </div>

          <!-- 语义理解 -->
          <div v-if="analyzeResult.semantic" class="semantic-section">
            <div class="section-title">
              <el-icon><Cpu /></el-icon>
              语义理解
            </div>
            <div class="semantic-content">
              <el-tag type="primary">{{ intentLabels[analyzeResult.semantic.intent] || analyzeResult.semantic.intent }}</el-tag>
              <el-tag v-for="entity in analyzeResult.semantic.entities" :key="entity" type="info">{{ entity }}</el-tag>
              <el-tag v-if="analyzeResult.semantic.confidence" type="success">
                置信度: {{ (analyzeResult.semantic.confidence * 100).toFixed(0) }}%
              </el-tag>
            </div>
          </div>

          <!-- 图表展示 -->
          <div v-if="analyzeResult.viz && enableViz" class="chart-section">
            <div class="section-title">
              <el-icon><PieChart /></el-icon>
              {{ analyzeResult.viz.title || '可视化图表' }}
            </div>
            <div class="chart-container">
              <ChartPanel 
                :option="chartOption" 
                :height="350" 
                :columns="analyzeResult.data?.columns || []" 
                @update:axes="handleAxesChange"
              />
            </div>
          </div>

          <!-- SQL展示 -->
          <div v-if="analyzeResult.sqlPlan" class="sql-section">
            <div class="section-title">
              <el-icon><Document /></el-icon>
              SQL查询
              <el-button size="small" text @click="copySql">复制</el-button>
              <el-button size="small" text @click="showSqlDetail = !showSqlDetail">
                {{ showSqlDetail ? '收起' : '详情' }}
              </el-button>
            </div>
            <div class="sql-card">
              <pre>{{ analyzeResult.sqlPlan.rewrittenSql || analyzeResult.sqlPlan.generatedSql }}</pre>
            </div>
            <div v-if="showSqlDetail && analyzeResult.sqlPlan.explanation" class="sql-explanation">
              <el-alert type="info" :closable="false">
                {{ analyzeResult.sqlPlan.explanation }}
              </el-alert>
            </div>
          </div>

          <!-- 结果表格 -->
          <div v-if="analyzeResult.data?.rows?.length" class="result-table">
            <div class="section-title">
              <el-icon><Grid /></el-icon>
              数据结果
              <el-button size="small" @click="exportCsv">
                <el-icon><Download /></el-icon>
                导出CSV
              </el-button>
            </div>
            <el-table :data="analyzeResult.data.rows" max-height="300" border stripe>
              <el-table-column
                v-for="col in analyzeResult.data.columns"
                :key="col"
                :prop="col"
                :label="col"
                min-width="120"
                show-overflow-tooltip
              />
            </el-table>
            <div v-if="analyzeResult.data.truncated" class="truncated-warning">
              <el-alert type="warning" :closable="false">
                结果已截断，仅显示前 {{ analyzeResult.data.rowCount }} 行
              </el-alert>
            </div>
          </div>

          <!-- 数据洞察 -->
          <div v-if="analyzeResult.insights?.length && enableInsights" class="insights-section">
            <div class="section-title">
              <el-icon><Opportunity /></el-icon>
              数据洞察
            </div>
            <div class="insights-list">
              <div v-for="(insight, index) in analyzeResult.insights" :key="index" class="insight-item">
                <el-icon :color="'var(--el-color-success)'"><CircleCheck /></el-icon>
                <span>{{ insight }}</span>
              </div>
            </div>
          </div>

          <!-- 推荐追问 -->
          <div v-if="analyzeResult.followups?.length" class="followup-section">
            <div class="section-title">
              <el-icon><ChatLineRound /></el-icon>
              推荐追问
            </div>
            <div class="followup-tags">
              <el-tag
                v-for="(q, i) in analyzeResult.followups"
                :key="i"
                class="followup-tag"
                effect="plain"
                @click="handleFollowupClick(q)"
              >
                {{ q }}
              </el-tag>
            </div>
          </div>
        </el-card>

        <!-- 空状态 -->
        <el-card v-else-if="!analyzing" class="empty-card">
          <el-empty description="输入问题开始智能分析">
            <template #image>
              <el-icon :size="60" :color="'var(--el-text-color-placeholder)'"><TrendCharts /></el-icon>
            </template>
          </el-empty>
        </el-card>
      </div>

      <!-- 右侧：分析历史 + Phase 2: AI建议 -->
      <div class="history-panel">
        <!-- Phase 2: AI Analysis Suggestions -->
        <el-card v-if="analysisSuggestions.length > 0" class="suggestions-card" style="margin-bottom: 12px">
          <template #header>
            <div class="card-header">
              <el-icon style="color: var(--el-color-warning)"><MagicStick /></el-icon>
              <span>AI推荐分析</span>
              <el-tag type="warning" size="small">{{ analysisSuggestions.length }}</el-tag>
            </div>
          </template>
          <div class="suggestions-list">
            <div
              v-for="(s, idx) in analysisSuggestions"
              :key="idx"
              class="suggestion-item"
              @click="applySuggestion(s)"
            >
              <div class="suggestion-header">
                <span class="suggestion-name">{{ s.name }}</span>
                <el-tag
                  size="small"
                  :type="s.confidence === 'high' ? 'success' : s.confidence === 'medium' ? 'warning' : 'info'"
                >
                  {{ s.confidence === 'high' ? '强烈推荐' : s.confidence === 'medium' ? '推荐' : '可选' }}
                </el-tag>
              </div>
              <div class="suggestion-reason">{{ s.reason }}</div>
              <div class="suggestion-question">{{ s.suggested_question }}</div>
            </div>
          </div>
        </el-card>

        <el-card>
          <template #header>
            <div class="card-header">
              <span>分析历史</span>
              <el-button text size="small" @click="clearHistory" :disabled="!analyzeHistory.length">
                清空
              </el-button>
            </div>
          </template>

          <div v-if="analyzeHistory.length" class="history-list">
            <div
              v-for="(item, index) in analyzeHistory"
              :key="index"
              class="history-item"
              @click="replayAnalyze(item)"
            >
              <div class="history-question">{{ item.question }}</div>
              <div class="history-meta">
                <el-tag size="small" :type="item.chartType ? 'success' : 'info'">
                  {{ item.chartType || '表格' }}
                </el-tag>
                <span>{{ formatTime(item.timestamp) }}</span>
              </div>
            </div>
          </div>
          <el-empty v-else description="暂无历史记录" :image-size="60" />
        </el-card>
      </div>
    </div>

    <!-- Phase 1: Refine Analysis Dialog -->
    <el-dialog v-model="showRefineDialog" title="优化分析" width="500px">
      <el-form label-width="80px">
        <el-form-item label="优化说明">
          <el-input
            v-model="refineNotes"
            type="textarea"
            :rows="3"
            placeholder="描述您希望如何优化这个分析，例如：重点关注濒危物种"
          />
        </el-form-item>
        <el-form-item label="输出风格">
          <el-radio-group v-model="refineOutputStyle">
            <el-radio-button value="summary">简洁</el-radio-button>
            <el-radio-button value="detailed">详细</el-radio-button>
            <el-radio-button value="technical">技术</el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showRefineDialog = false">取消</el-button>
        <el-button type="primary" @click="refineAnalysis" :loading="refining">开始优化</el-button>
      </template>
    </el-dialog>

    <!-- Phase 1: Analysis History Dialog -->
    <el-dialog v-model="showHistoryDialog" title="分析版本历史" width="600px">
      <el-timeline v-if="analysisHistory.length > 0">
        <el-timeline-item
          v-for="item in analysisHistory"
          :key="item.id"
          :timestamp="item.created_at"
          placement="top"
          :type="item.id === lastSavedResultId ? 'primary' : 'info'"
        >
          <div>
            <strong>{{ item.title || item.question }}</strong>
            <el-tag v-if="item.version" size="small" style="margin-left: 8px">v{{ item.version }}</el-tag>
          </div>
          <div v-if="item.refinement_notes" style="color: var(--el-text-color-secondary); font-size: 13px; margin-top: 4px">
            {{ item.refinement_notes }}
          </div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无版本历史" :image-size="60" />
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import {
  TrendCharts, Download, Document, Setting, ChatLineRound,
  PieChart, Opportunity, Grid, Lock, Cpu, CircleCheck, QuestionFilled,
  MagicStick, Star, Refresh
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { DatasourceVO, BIAnalyzeResponse, BIChartType, SkillOption } from '@/api/bio-ai/types'
import { DatasourceApi, DataChatApi, AnalysisApi } from '@/api/bio-ai'
import ChartPanel from '@/components/bio-ai/ChartPanel.vue'

defineOptions({ name: 'BioAiDataAnalyze' })

interface AnalyzeHistoryItem {
  question: string
  chartType?: BIChartType
  timestamp: number
}

const analyzing = ref(false)
const saving = ref(false)
const selectedDatasource = ref('')
const question = ref('')
const enableViz = ref(true)
const enableInsights = ref(true)
const showSqlDetail = ref(false)
const selectedSkill = ref('')
const selectedSkillMode = ref<'auto' | 'manual' | 'hybrid'>('auto')

// Phase 1: NL enhancement & concepts
const customContext = ref('')
const outputStyle = ref('detailed')
const selectedConcepts = ref<string[]>([])
const concepts = ref<Record<string, { name: string; description: string }>>({})

// Load concepts on mount
const loadConcepts = async () => {
  try {
    const res = await AnalysisApi.getConcepts()
    if (res.code === 0) concepts.value = res.data || {}
  } catch (e) {
    console.warn('Failed to load concepts:', e)
  }
}

// Phase 1: Refine & History
const lastSavedResultId = ref('')
const showRefineDialog = ref(false)
const refineNotes = ref('')
const refineOutputStyle = ref('detailed')
const refining = ref(false)
const showHistoryDialog = ref(false)
const analysisHistory = ref<any[]>([])

// Phase 2: Analysis Suggestions
interface AnalysisSuggestion {
  type: string
  name: string
  reason: string
  confidence: 'high' | 'medium' | 'low'
  suggested_question: string
}
const analysisSuggestions = ref<AnalysisSuggestion[]>([])

interface ModuleDef {
  key: string
  label: string
  tables: string[]
}

interface ModuleGroupDef {
  label: string
  modules: ModuleDef[]
}

const moduleGroups: ModuleGroupDef[] = [
  {
    label: '🌿 名录信息',
    modules: [
      {
        key: 'classification',
        label: '分类信息管理',
        tables: ['bio_classification', 'bio_kingdom', 'bio_phylum', 'bio_class', 'bio_order', 'bio_family', 'bio_genus'],
      },
      {
        key: 'plants_catalog',
        label: '植物名录',
        tables: ['bio_plants', 'bio_plant_distribution', 'bio_classification'],
      },
      {
        key: 'animals_catalog',
        label: '动物名录',
        tables: ['bio_animals', 'bio_animal_distribution', 'bio_classification'],
      },
      {
        key: 'fungi_catalog',
        label: '真菌名录',
        tables: ['bio_fungi', 'bio_fungi_distribution', 'bio_classification'],
      },
    ],
  },
  {
    label: '🌱 植物监测',
    modules: [
      {
        key: 'plant_tree',
        label: '乔木层监测',
        tables: ['plant_monitor_species_tree', 'plant_monitor_record', 'plant_quadrat', 'plant_monitor_site'],
      },
      {
        key: 'plant_shrub',
        label: '灌木层监测',
        tables: ['plant_monitor_species_shrub', 'plant_monitor_record', 'plant_quadrat', 'plant_monitor_site'],
      },
      {
        key: 'plant_herb',
        label: '草本层监测',
        tables: ['plant_monitor_species_herb', 'plant_monitor_record', 'plant_quadrat', 'plant_monitor_site'],
      },
      {
        key: 'plant_site',
        label: '样地管理',
        tables: ['plant_monitor_site', 'plant_quadrat', 'plant_quadrat_species'],
      },
    ],
  },
  {
    label: '🐾 动物监测',
    modules: [
      {
        key: 'bird_monitor',
        label: '鸟类监测',
        tables: ['bird_observation_event', 'bird_survey_detail', 'bird_measurement', 'bird_camera_trap_record', 'bird_voiceprint_record'],
      },
      {
        key: 'mammal_monitor',
        label: '兽类监测',
        tables: ['monitor_record_main', 'mammal_monitor_record_species', 'mammal_camera_trap'],
      },
      {
        key: 'fish_monitor',
        label: '鱼类监测',
        tables: ['fish_survey_event', 'fish_obs_adult_catch_a', 'fish_obs_early_resource_b', 'fish_obs_sonar_c', 'fish_obs_mark_recap_d'],
      },
      {
        key: 'amphib_monitor',
        label: '两栖动物监测',
        tables: ['amphib_survey_event', 'amphib_obs_general_a', 'amphib_obs_mark_recap_b', 'amphib_camera_trap_c'],
      },
      {
        key: 'reptile_monitor',
        label: '爬行动物监测',
        tables: ['reptile_survey_event', 'reptile_obs_general_a', 'reptile_obs_recapture_b', 'reptile_camera_trap_c'],
      },
    ],
  },
  {
    label: '🌍 生态监测',
    modules: [
      {
        key: 'env_station',
        label: '环境监测',
        tables: ['webgis_environmental_monitoring_station', 'env_station_module_info'],
      },
      {
        key: 'water_quality',
        label: '水质监测',
        tables: ['shuizhi_water_quality', 'webgis_environmental_monitoring_station'],
      },
      {
        key: 'hydrology',
        label: '水文监测',
        tables: ['sw_hydrology_record', 'webgis_environmental_monitoring_station'],
      },
      {
        key: 'meteorology',
        label: '气象监测',
        tables: ['meteorology_record', 'webgis_environmental_monitoring_station'],
      },
    ],
  },
]

const selectedModules = ref<string[]>([])

const moduleMap = computed(() => {
  const map = new Map<string, ModuleDef>()
  for (const group of moduleGroups) {
    for (const mod of group.modules) {
      map.set(mod.key, mod)
    }
  }
  return map
})

const selectedPrimaryTables = computed(() => {
  const tables = new Set<string>()
  for (const key of selectedModules.value) {
    const mod = moduleMap.value.get(key)
    if (mod) {
      for (const t of mod.tables) tables.add(t)
    }
  }
  return [...tables]
})

const loadSuggestions = async (columns: string[]) => {
  if (!columns.length) return
  try {
    const res = await AnalysisApi.suggestAnalyses({ columns, data_sample: {} })
    if (res.code === 0) analysisSuggestions.value = res.data || []
  } catch (e) {
    console.warn('Failed to load suggestions:', e)
  }
}

const applySuggestion = (s: AnalysisSuggestion) => {
  question.value = s.suggested_question
  ElMessage.success(`已选择推荐分析: ${s.name}`)
}

const availableSkills: SkillOption[] = [
  { value: '', label: '自动选择', description: '根据问题自动匹配最佳分析技能' },
  { value: 'summary_analysis', label: '数据概览', description: '通用数据统计与概览' },
  { value: 'trend_analysis', label: '趋势分析', description: '时间序列趋势检测与增长率' },
  { value: 'comparison_analysis', label: '对比分析', description: '分组对比与差异分析' },
  { value: 'distribution_analysis', label: '分布分析', description: '各类别占比与分布计算' },
  { value: 'ranking_analysis', label: '排名分析', description: 'Top-N 排名与累计占比' },
  { value: 'kpi_analysis', label: 'KPI 指标', description: '关键指标卡片与汇总' },
]
const datasources = ref<DatasourceVO[]>([])
const analyzeResult = ref<BIAnalyzeResponse | null>(null)
const analyzeHistory = ref<AnalyzeHistoryItem[]>([])

const quickAnalyses = [
  '各科物种数量分布',
  '保护级别物种统计',
  '年度新增趋势',
  '物种分布Top10'
]

const intentLabels: Record<string, string> = {
  aggregation: '聚合统计',
  comparison: '对比分析',
  trend: '趋势分析',
  distribution: '分布分析',
  ranking: '排名分析',
  correlation: '关联分析',
  detail: '明细查询'
}

// 用户选择的坐标轴
const userSelectedAxes = ref<{ xAxis: string; yAxis: string } | null>(null)

const chartOption = computed(() => {
  if (!analyzeResult.value?.viz || !analyzeResult.value?.data?.rows) return {}
  
  const viz = analyzeResult.value.viz
  const data = analyzeResult.value.data

  // Detect numeric columns from actual data for smart fallback
  const detectNumericCol = (): string | undefined => {
    if (!data.rows.length || !data.columns.length) return undefined
    for (const col of data.columns) {
      const sample = data.rows.slice(0, 20).map(r => r[col]).filter(v => v != null)
      if (sample.length && sample.every(v => typeof v === 'number'))
        return col
    }
    return undefined
  }
  const detectCategoricalCol = (): string | undefined => {
    if (!data.rows.length || !data.columns.length) return undefined
    for (const col of data.columns) {
      const sample = data.rows.slice(0, 20).map(r => r[col]).filter(v => v != null)
      if (sample.length && sample.some(v => typeof v === 'string'))
        return col
    }
    return data.columns[0]
  }

  // 使用用户选择的轴或AI推荐的轴，最后才用智能检测
  const xAxisKey = userSelectedAxes.value?.xAxis || viz.xAxis || detectCategoricalCol() || data.columns[0]
  const yAxisKey = userSelectedAxes.value?.yAxis || viz.yAxis || detectNumericCol() || data.columns[1] || data.columns[0]
  
  const xAxisData = data.rows.map(row => row[xAxisKey])
  const seriesData = data.rows.map(row => row[yAxisKey])

  const baseOption: any = {
    title: { text: viz.title, left: 'center' },
    tooltip: { trigger: viz.chartType === 'pie' ? 'item' : 'axis' },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true }
  }

  if (viz.chartType === 'pie') {
    return {
      ...baseOption,
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        data: data.rows.map(row => ({
          name: row[xAxisKey],
          value: row[yAxisKey]
        })),
        emphasis: { itemStyle: { shadowBlur: 10 } }
      }]
    }
  }

  return {
    ...baseOption,
    xAxis: { type: 'category', data: xAxisData, name: xAxisKey },
    yAxis: { type: 'value', name: yAxisKey },
    series: [{
      type: viz.chartType || 'bar',
      data: seriesData,
      smooth: viz.chartType === 'line'
    }]
  }
})

// 处理坐标轴变更
const handleAxesChange = (axes: { xAxis: string; yAxis: string }) => {
  userSelectedAxes.value = axes
}

const loadDatasources = async () => {
  try {
    const res = await DatasourceApi.getDatasourceList()
    if (res.code === 0) {
      datasources.value = res.data
      if (res.data.length > 0) {
        selectedDatasource.value = res.data[0].id
        onDatasourceChange(res.data[0].id)
      }
    }
  } catch (error) {
    console.error('加载数据源失败:', error)
  }
}

const onDatasourceChange = (_datasourceId: string) => {
  selectedModules.value = []
  analysisSuggestions.value = []
  const schemaHints = ['species', 'survey_date', 'location', 'count', 'status']
  loadSuggestions(schemaHints)
}

const executeAnalyze = async () => {
  if (!selectedDatasource.value || !question.value.trim()) return
  
  analyzing.value = true
  analyzeResult.value = null
  showSqlDetail.value = false
  userSelectedAxes.value = null // Reset axis selection for new query
  
  try {
    const res: any = await DataChatApi.analyzeWithBI({
      datasourceId: selectedDatasource.value,
      question: question.value,
      enableViz: enableViz.value,
      enableInsights: enableInsights.value,
      primaryTables: selectedPrimaryTables.value.length > 0 ? selectedPrimaryTables.value : undefined,
      skill: selectedSkill.value || undefined,
      skillMode: selectedSkillMode.value,
    })
    
    const isCommonResult = res && typeof res.code === 'number' && 'data' in res
    if (isCommonResult && res.code !== 0) {
      ElMessage.error(res.msg || '分析失败')
      return
    }

    const data: BIAnalyzeResponse | null = isCommonResult ? res.data : res
    if (!data) {
      ElMessage.error('分析失败')
      return
    }

    analyzeResult.value = data
    analyzeHistory.value.unshift({
      question: question.value,
      chartType: data.viz?.chartType,
      timestamp: Date.now()
    })
    if (analyzeHistory.value.length > 10) {
      analyzeHistory.value.pop()
    }
  } catch (error) {
    ElMessage.error('分析失败')
  } finally {
    analyzing.value = false
  }
}

const clearAnalyze = () => {
  question.value = ''
  analyzeResult.value = null
  showSqlDetail.value = false
}

const saveCurrentResult = async () => {
  if (!analyzeResult.value) return

  saving.value = true
  try {
    const res = await DataChatApi.saveAnalysisResult({
      question: question.value,
      title: question.value.slice(0, 100),
      datasource_id: selectedDatasource.value,
      data: analyzeResult.value.data,
      viz: analyzeResult.value.viz,
      semantic: analyzeResult.value.semantic,
      sql_plan: analyzeResult.value.sqlPlan,
      insights: analyzeResult.value.insights,
      followups: analyzeResult.value.followups,
      report_draft: analyzeResult.value.reportDraft,
      skill_name: analyzeResult.value.skillName,
      meta: analyzeResult.value.meta,
      // Phase 1 fields
      custom_context: customContext.value || undefined,
      output_style: outputStyle.value,
      custom_concepts: selectedConcepts.value.length > 0 ? selectedConcepts.value : undefined,
    })
    if (res.code === 0) {
      ElMessage.success('分析结果已保存，可在报告中引用')
      lastSavedResultId.value = res.data?.id || ''
    }
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

const refineAnalysis = async () => {
  if (!lastSavedResultId.value) {
    ElMessage.warning('请先保存分析结果')
    return
  }
  if (!refineNotes.value.trim()) {
    ElMessage.warning('请输入优化说明')
    return
  }

  refining.value = true
  try {
    const res = await DataChatApi.refineAnalysisResult(lastSavedResultId.value, {
      refinement_notes: refineNotes.value,
      custom_context: customContext.value || undefined,
      output_style: refineOutputStyle.value,
      custom_concepts: selectedConcepts.value.length > 0 ? selectedConcepts.value : undefined,
    })
    if (res.code === 0) {
      ElMessage.success('分析优化成功，已创建新版本')
      lastSavedResultId.value = res.data?.id || ''
      showRefineDialog.value = false
      refineNotes.value = ''
      // Load history
      await loadAnalysisHistory()
    }
  } catch (e) {
    ElMessage.error('优化失败')
  } finally {
    refining.value = false
  }
}

const loadAnalysisHistory = async () => {
  if (!lastSavedResultId.value) return
  try {
    const res = await DataChatApi.getAnalysisHistory(lastSavedResultId.value)
    if (res.code === 0) {
      analysisHistory.value = res.data || []
      if (analysisHistory.value.length > 1) {
        showHistoryDialog.value = true
      }
    }
  } catch (e) {
    console.warn('Failed to load history:', e)
  }
}

const copySql = () => {
  const sql = analyzeResult.value?.sqlPlan?.rewrittenSql || analyzeResult.value?.sqlPlan?.generatedSql
  if (sql) {
    navigator.clipboard.writeText(sql)
    ElMessage.success('已复制到剪贴板')
  }
}

const exportCsv = async () => {
  const sql = analyzeResult.value?.sqlPlan?.rewrittenSql || analyzeResult.value?.sqlPlan?.generatedSql
  if (!sql) {
    ElMessage.warning('没有可导出的SQL语句')
    return
  }
  if (!selectedDatasource.value) {
    ElMessage.warning('请先选择数据源')
    return
  }
  try {
    console.log('Exporting CSV with:', { datasourceId: selectedDatasource.value, sql })
    await DataChatApi.downloadCsv(selectedDatasource.value, sql)
    ElMessage.success('导出成功')
  } catch (error: any) {
    console.error('CSV export error:', error)
    ElMessage.error(`导出失败: ${error?.message || '未知错误'}`)
  }
}

const handleFollowupClick = async (q: string) => {
  if (analyzing.value) return
  question.value = q
  if (!selectedDatasource.value) {
    ElMessage.warning('请先选择数据源')
    return
  }
  await executeAnalyze()
}

const replayAnalyze = (item: AnalyzeHistoryItem) => {
  question.value = item.question
}

const clearHistory = () => {
  analyzeHistory.value = []
}

const formatTime = (timestamp: number) => {
  const date = new Date(timestamp)
  return `${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`
}

/** 将技能名称转为显示标签 */
const skillDisplayName = (name: string): string => {
  const found = availableSkills.find(s => s.value === name)
  if (found) return found.label
  // Handle merged skill names like "trend_analysis+summary_analysis"
  const parts = name.split('+')
  if (parts.length > 1) {
    return parts.map(p => {
      const s = availableSkills.find(sk => sk.value === p.trim())
      return s ? s.label : p.trim()
    }).join(' + ')
  }
  return name
}

onMounted(() => {
  loadDatasources()
  loadConcepts()
})
</script>

<style lang="scss" scoped>
.bi-analyze {
  padding: 16px;

  .analyze-layout {
    display: grid;
    grid-template-columns: 1fr 300px;
    gap: 16px;
  }

  .card-header {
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
  }

  .analyze-header {
    margin-bottom: 16px;

    .ds-option {
      display: flex;
      justify-content: space-between;
      align-items: center;
      width: 100%;

      .ds-info {
        display: flex;
        align-items: center;
        gap: 8px;

        .table-count {
          font-size: 12px;
          color: var(--el-text-color-secondary);
        }
      }
    }
  }

  .primary-tables-section {
    margin-bottom: 16px;

    .section-label {
      display: flex;
      align-items: center;
      gap: 4px;
      margin-bottom: 8px;
      font-size: 13px;
      color: var(--el-text-color-regular);

      .el-icon {
        color: var(--el-text-color-secondary);
        cursor: help;
      }
    }

    .table-option {
      display: flex;
      justify-content: space-between;
      align-items: center;
      width: 100%;

      .table-name {
        font-size: 13px;
      }

      .table-desc {
        font-size: 11px;
        color: var(--el-text-color-placeholder);
        font-family: monospace;
      }
    }
  }

  .quick-analyses {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 16px;
  }

  .skill-selector {
    margin-bottom: 16px;

    .section-label {
      display: flex;
      align-items: center;
      gap: 4px;
      margin-bottom: 8px;
      font-size: 13px;
      color: var(--el-text-color-regular);

      .el-icon {
        color: var(--el-color-primary);
        &:last-child {
          color: var(--el-text-color-secondary);
          cursor: help;
        }
      }
    }

    .skill-controls {
      display: flex;
      gap: 12px;
      align-items: center;
    }

    .skill-option {
      display: flex;
      justify-content: space-between;
      align-items: center;
      width: 100%;

      .skill-label {
        font-size: 13px;
      }

      .skill-desc {
        font-size: 12px;
        color: var(--el-text-color-secondary);
        margin-left: 12px;
      }
    }
  }

  .analyze-input {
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

    .analyze-actions {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-top: 12px;

      .options {
        display: flex;
        gap: 16px;
      }

      .buttons {
        display: flex;
        gap: 8px;
      }
    }
  }

  .result-card {
    margin-top: 16px;

    .result-header {
      display: flex;
      justify-content: space-between;
      align-items: center;

      .result-stats {
        display: flex;
        align-items: center;
        gap: 8px;
      }
    }
  }

  .section-title {
    display: flex;
    align-items: center;
    gap: 6px;
    font-weight: 500;
    margin-bottom: 12px;
    color: var(--el-text-color-primary);
  }

  .report-draft-section {
    margin-bottom: 20px;

    .report-draft-content {
      padding: 12px 16px;
      background: var(--el-color-primary-light-9);
      border-left: 3px solid var(--el-color-primary);
      border-radius: 0 8px 8px 0;
      font-size: 14px;
      line-height: 1.6;
      color: var(--el-text-color-primary);
    }
  }

  .semantic-section {
    margin-bottom: 20px;

    .semantic-content {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }
  }

  .chart-section {
    margin-bottom: 20px;

    .chart-container {
      background: var(--el-fill-color-light);
      border-radius: 8px;
      padding: 16px;
    }
  }

  .sql-section {
    margin-bottom: 20px;

    .sql-card {
      background-color: var(--el-fill-color-darker);
      border-radius: 8px;
      padding: 12px 16px;

      pre {
        color: var(--el-text-color-primary);
        margin: 0;
        font-family: 'Monaco', 'Menlo', monospace;
        font-size: 13px;
        white-space: pre-wrap;
      }
    }

    .sql-explanation {
      margin-top: 12px;
    }
  }

  .result-table {
    margin-bottom: 20px;

    .truncated-warning {
      margin-top: 8px;
    }
  }

  .insights-section {
    margin-bottom: 20px;

    .insights-list {
      .insight-item {
        display: flex;
        align-items: flex-start;
        gap: 8px;
        padding: 8px 12px;
        background: var(--el-color-success-light-9);
        border-radius: 6px;
        margin-bottom: 8px;

        &:last-child {
          margin-bottom: 0;
        }
      }
    }
  }

  .followup-section {
    .followup-tags {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }

    .followup-tag {
      cursor: pointer;

      &:hover {
        border-color: var(--el-color-primary);
        color: var(--el-color-primary);
      }
    }
  }

  .empty-card {
    margin-top: 16px;
  }

  .history-panel {
    .suggestions-list {
      .suggestion-item {
        padding: 10px 12px;
        border-radius: 6px;
        cursor: pointer;
        margin-bottom: 8px;
        background: var(--el-color-warning-light-9);
        border: 1px solid var(--el-color-warning-light-7);
        transition: all 0.2s;

        &:hover {
          background: var(--el-color-warning-light-8);
          border-color: var(--el-color-warning);
        }

        &:last-child { margin-bottom: 0; }

        .suggestion-header {
          display: flex;
          justify-content: space-between;
          align-items: center;
          margin-bottom: 4px;
        }

        .suggestion-name {
          font-size: 13px;
          font-weight: 500;
          color: var(--el-text-color-primary);
        }

        .suggestion-reason {
          font-size: 12px;
          color: var(--el-text-color-secondary);
          margin-bottom: 4px;
        }

        .suggestion-question {
          font-size: 12px;
          color: var(--el-color-primary);
          font-style: italic;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }
      }
    }

    .history-list {
      .history-item {
        padding: 10px 12px;
        border-radius: 6px;
        cursor: pointer;
        margin-bottom: 8px;
        background: var(--el-fill-color-light);
        transition: all 0.2s;

        &:hover {
          background: var(--el-color-primary-light-9);
        }

        &:last-child {
          margin-bottom: 0;
        }

        .history-question {
          font-size: 13px;
          color: var(--el-text-color-primary);
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }

        .history-meta {
          display: flex;
          justify-content: space-between;
          align-items: center;
          font-size: 12px;
          color: var(--el-text-color-secondary);
          margin-top: 4px;
        }
      }
    }
  }
}

@media (max-width: 900px) {
  .bi-analyze .analyze-layout {
    grid-template-columns: 1fr;
  }
}
</style>
