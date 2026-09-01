<template>
  <div class="wiki-graph-page">
    <!-- Header toolbar -->
    <el-card shadow="never" class="toolbar">
      <div class="toolbar-row">
        <div class="toolbar-left">
          <h2 style="margin: 0">🧠 Wiki 知识图谱</h2>
          <el-tag v-if="stats" type="info" size="small">
            {{ stats.pages }} 页 · {{ stats.concepts }} 概念 · {{ stats.edges }} 边 · {{ stats.communities }} 社区
          </el-tag>
        </div>
        <div class="toolbar-right">
          <el-button :icon="Refresh" @click="loadAll" :loading="loading">刷新图谱</el-button>
          <el-button type="warning" :icon="Odometer" @click="handleAnalyze" :loading="analyzing">
            运行分析
          </el-button>
          <el-button type="primary" :icon="MagicStick" @click="handleRebuild" :loading="rebuilding">
            重建图谱 (LLM)
          </el-button>
        </div>
      </div>
      <div v-if="stats" class="toolbar-row filters">
        <span>社区筛选：</span>
        <el-tag
          :effect="communityFilter === null ? 'dark' : 'plain'"
          style="cursor: pointer; margin-right: 4px"
          @click="communityFilter = null"
        >全部</el-tag>
        <el-tag
          v-for="cid in communityIds"
          :key="cid"
          :color="communityColor(cid)"
          :effect="communityFilter === cid ? 'dark' : 'plain'"
          style="cursor: pointer; margin-right: 4px; color: #fff"
          @click="communityFilter = cid"
        >社区 {{ cid }}</el-tag>
        <el-divider direction="vertical" />
        <el-checkbox v-model="showConcepts">概念节点</el-checkbox>
        <el-checkbox v-model="showConfidenceEdges">仅 EXTRACTED 边</el-checkbox>
      </div>
    </el-card>

    <!-- Main layout: graph + sidebar -->
    <div class="main-layout">
      <el-card shadow="never" class="graph-card">
        <div ref="chartRef" class="chart-container" v-loading="loading"></div>
      </el-card>

      <div class="sidebar">
        <el-card shadow="never" class="insight-card">
          <template #header><strong>⭐ 上帝节点 <el-tag size="small">最核心概念</el-tag></strong></template>
          <div v-if="stats && stats.god_nodes.length">
            <div
              v-for="g in stats.god_nodes"
              :key="g.id"
              class="insight-item"
              @click="focusNode(g.id)"
            >
              <div class="insight-title">
                <span :class="['badge', g.type]">{{ g.type === 'page' ? '页' : '概' }}</span>
                {{ g.label }}
              </div>
              <div class="insight-meta">
                degree={{ g.degree }} · PR={{ g.pagerank.toFixed(4) }}
              </div>
            </div>
          </div>
          <el-empty v-else description="尚无数据，请先运行分析" :image-size="60" />
        </el-card>

        <el-card shadow="never" class="insight-card">
          <template #header><strong>🔗 惊喜连接 <el-tag size="small" type="warning">跨社区桥梁</el-tag></strong></template>
          <div v-if="stats && stats.surprising_connections.length">
            <div v-for="(c, i) in stats.surprising_connections" :key="i" class="bridge-item">
              <div class="bridge-line">
                <span class="bridge-end">{{ c.source_label }}</span>
                <span class="bridge-arrow">—{{ c.relation }}—&gt;</span>
                <span class="bridge-end">{{ c.target_label }}</span>
              </div>
              <div class="bridge-meta">
                <el-tag size="small" :type="confidenceTagType(c.confidence)">{{ c.confidence }}</el-tag>
                <span style="margin-left: 6px">{{ c.why }}</span>
              </div>
            </div>
          </div>
          <el-empty v-else description="尚无跨社区连接" :image-size="60" />
        </el-card>

        <el-card shadow="never" class="insight-card">
          <template #header><strong>❓ 建议问题 <el-tag size="small" type="success">图谱独特</el-tag></strong></template>
          <div v-if="stats && stats.suggested_questions.length">
            <div
              v-for="(q, i) in stats.suggested_questions"
              :key="i"
              class="question-item"
              @click="copyQuestion(q)"
            >
              {{ q }}
            </div>
          </div>
          <el-empty v-else description="尚无建议问题" :image-size="60" />
        </el-card>
      </div>
    </div>

    <!-- Node details drawer -->
    <el-drawer v-model="drawerVisible" title="节点详情" size="420">
      <template v-if="selectedNode">
        <h3 style="margin-top: 0">{{ selectedNode.label }}</h3>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="类型">
            <el-tag :type="selectedNode.type === 'page' ? 'primary' : 'info'">
              {{ selectedNode.type === 'page' ? 'Wiki 页面' : '概念' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item v-if="selectedNode.category" label="分类">
            {{ selectedNode.category }}
          </el-descriptions-item>
          <el-descriptions-item v-if="selectedNode.concept_type" label="概念类型">
            {{ selectedNode.concept_type }}
          </el-descriptions-item>
          <el-descriptions-item label="社区">
            <el-tag :color="communityColor(selectedNode.community)" style="color: #fff">
              社区 {{ selectedNode.community ?? '未分配' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="度">{{ selectedNode.degree }}</el-descriptions-item>
          <el-descriptions-item label="PageRank">
            {{ (selectedNode.pagerank ?? 0).toFixed(5) }}
          </el-descriptions-item>
        </el-descriptions>
        <div v-if="neighbourList.length" style="margin-top: 16px">
          <h4>邻居节点 ({{ neighbourList.length }})</h4>
          <div v-for="n in neighbourList" :key="n.id" class="neighbour-row" @click="focusNode(n.id)">
            <span :class="['badge', n.type]">{{ n.type === 'page' ? '页' : '概' }}</span>
            {{ n.label }}
            <span class="neighbour-meta">— {{ n.relation }}</span>
          </div>
        </div>
        <el-button
          v-if="selectedNode.page_id"
          type="primary"
          style="margin-top: 16px"
          @click="openPage(selectedNode.page_id)"
        >打开 Wiki 页面</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, nextTick, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Odometer, MagicStick } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import {
  analyzeWikiGraph,
  getWikiGraphData,
  getWikiGraphStats,
  rebuildWikiGraph,
  type WikiGraphData,
  type WikiGraphNode,
  type WikiGraphEdge,
  type WikiGraphStats,
} from '@/api/bio-ai/wiki'

defineOptions({ name: 'WikiKnowledgeGraph' })

// ---- State ----
const loading = ref(false)
const analyzing = ref(false)
const rebuilding = ref(false)
const chartRef = ref<HTMLDivElement | null>(null)
let chart: echarts.ECharts | null = null

const graphData = ref<WikiGraphData | null>(null)
const stats = ref<WikiGraphStats | null>(null)

const communityFilter = ref<number | null>(null)
const showConcepts = ref(true)
const showConfidenceEdges = ref(false)
const selectedNode = ref<WikiGraphNode | null>(null)
const drawerVisible = ref(false)

// ---- Derived ----
const communityIds = computed(() => {
  const set = new Set<number>()
  graphData.value?.nodes.forEach((n) => {
    if (n.community !== undefined && n.community !== null) set.add(n.community)
  })
  return [...set].sort((a, b) => a - b)
})

const neighbourList = computed(() => {
  if (!selectedNode.value || !graphData.value) return []
  const id = selectedNode.value.id
  const nodeMap = new Map(graphData.value.nodes.map((n) => [n.id, n]))
  const out: Array<WikiGraphNode & { relation: string }> = []
  graphData.value.edges.forEach((e) => {
    if (e.source === id) {
      const target = nodeMap.get(e.target)
      if (target) out.push({ ...target, relation: e.relation })
    } else if (e.target === id) {
      const source = nodeMap.get(e.source)
      if (source) out.push({ ...source, relation: e.relation })
    }
  })
  return out
})

// ---- Colors ----
const PALETTE = [
  '#5470c6', '#91cc75', '#fac858', '#ee6666', '#73c0de',
  '#3ba272', '#fc8452', '#9a60b4', '#ea7ccc', '#d48265',
  '#2f4554', '#61a0a8', '#c23531', '#6e7074', '#546570',
]

function communityColor(cid: number | null | undefined): string {
  if (cid === null || cid === undefined) return '#bfbfbf'
  return PALETTE[cid % PALETTE.length]
}

function confidenceTagType(c: string): 'success' | 'warning' | 'danger' | 'info' {
  if (c === 'EXTRACTED') return 'success'
  if (c === 'INFERRED') return 'warning'
  if (c === 'AMBIGUOUS') return 'danger'
  return 'info'
}

// ---- Chart rendering ----
function renderChart() {
  if (!chart || !graphData.value) return
  const data = graphData.value

  const visibleNodes = data.nodes.filter((n) => {
    if (!showConcepts.value && n.type === 'concept') return false
    if (communityFilter.value !== null && n.community !== communityFilter.value) return false
    return true
  })
  const visibleIds = new Set(visibleNodes.map((n) => n.id))

  const visibleEdges = data.edges.filter((e) => {
    if (!visibleIds.has(e.source) || !visibleIds.has(e.target)) return false
    if (showConfidenceEdges.value && e.confidence !== 'EXTRACTED') return false
    return true
  })

  // Compute symbol size from degree (log scale)
  const maxDegree = Math.max(1, ...visibleNodes.map((n) => n.degree))
  const sizeFor = (d: number) => 12 + Math.min(40, (Math.log1p(d) / Math.log1p(maxDegree)) * 40)

  const nodes = visibleNodes.map((n) => ({
    id: n.id,
    name: n.label,
    symbolSize: sizeFor(n.degree),
    symbol: n.type === 'page' ? 'circle' : 'diamond',
    itemStyle: {
      color: communityColor(n.community),
      borderColor: n.type === 'page' ? '#fff' : '#333',
      borderWidth: 1.5,
    },
    label: {
      show: n.degree >= 3 || n.pagerank > 0.01,
      position: 'right' as const,
      fontSize: 11,
    },
    value: n.degree,
    category: n.community ?? 0,
    _raw: n,
  }))

  const edges = visibleEdges.map((e) => ({
    source: e.source,
    target: e.target,
    label: { show: false, formatter: e.relation },
    lineStyle: {
      color:
        e.confidence === 'EXTRACTED' ? '#909399' :
        e.confidence === 'INFERRED' ? '#e6a23c' : '#f56c6c',
      width: Math.max(0.5, e.weight),
      opacity: e.confidence === 'EXTRACTED' ? 0.6 : 0.4,
      type: e.confidence === 'AMBIGUOUS' ? 'dashed' : 'solid',
    },
  }))

  const categories = communityIds.value.map((cid) => ({
    name: `社区 ${cid}`,
    itemStyle: { color: communityColor(cid) },
  }))

  chart.setOption(
    {
      tooltip: {
        formatter: (params: any) => {
          if (params.dataType === 'node') {
            const n = params.data._raw as WikiGraphNode
            return `<b>${n.label}</b><br/>
              类型: ${n.type === 'page' ? 'Wiki 页面' : '概念'}<br/>
              社区: ${n.community ?? '-'}<br/>
              度: ${n.degree}<br/>
              PageRank: ${(n.pagerank ?? 0).toFixed(5)}`
          }
          return `${params.data.source} → ${params.data.target}`
        },
      },
      legend: [{ data: categories.map((c) => c.name), show: false }],
      series: [
        {
          type: 'graph',
          layout: 'force',
          roam: true,
          draggable: true,
          data: nodes,
          links: edges,
          categories,
          force: {
            repulsion: 180,
            edgeLength: [60, 160],
            gravity: 0.08,
            friction: 0.6,
          },
          emphasis: { focus: 'adjacency', lineStyle: { width: 3 } },
          label: {
            show: true,
            color: '#303133',
          },
          lineStyle: { curveness: 0.08 },
        },
      ],
    },
    true,
  )
}

function focusNode(nodeId: string) {
  const n = graphData.value?.nodes.find((x) => x.id === nodeId)
  if (!n) return
  selectedNode.value = n
  drawerVisible.value = true
  if (chart) {
    chart.dispatchAction({ type: 'focusNodeAdjacency', seriesIndex: 0, dataIndex: nodeId })
  }
}

function openPage(pageId: number) {
  window.open(`#/bio-ai/wiki?pageId=${pageId}`, '_blank')
}

function copyQuestion(q: string) {
  navigator.clipboard?.writeText(q).catch(() => {})
  ElMessage.success(`已复制问题：${q}`)
}

// ---- Actions ----
async function loadAll() {
  loading.value = true
  try {
    const [d, s] = await Promise.all([getWikiGraphData(), getWikiGraphStats()])
    if (d.code === 0) graphData.value = d.data
    if (s.code === 0) stats.value = s.data
    renderChart()
  } catch (e: any) {
    ElMessage.error('加载失败: ' + (e?.message || e))
  } finally {
    loading.value = false
  }
}

async function handleAnalyze() {
  analyzing.value = true
  try {
    const res = await analyzeWikiGraph()
    if (res.code === 0) {
      stats.value = res.data
      ElMessage.success(`分析完成：${res.data.communities} 个社区`)
      await loadAll()
    } else {
      ElMessage.error('分析失败: ' + res.msg)
    }
  } catch (e: any) {
    ElMessage.error('分析失败: ' + (e?.message || e))
  } finally {
    analyzing.value = false
  }
}

async function handleRebuild() {
  try {
    await ElMessageBox.confirm(
      '重建将对所有 Wiki 页面调用 LLM 抽取概念与关系，耗时可能较长（每页约 10 秒）。是否继续？',
      '确认',
      { type: 'warning' },
    )
  } catch {
    return
  }
  rebuilding.value = true
  try {
    const res = await rebuildWikiGraph({})
    if (res.code === 0) {
      ElMessage.success('后台任务已提交：' + (res.data?.job_id ?? res.data?.message ?? ''))
    } else {
      ElMessage.error('提交失败: ' + res.msg)
    }
  } catch (e: any) {
    ElMessage.error('提交失败: ' + (e?.message || e))
  } finally {
    rebuilding.value = false
  }
}

// ---- Lifecycle ----
onMounted(async () => {
  await nextTick()
  if (chartRef.value) {
    chart = echarts.init(chartRef.value)
    chart.on('click', (params: any) => {
      if (params.dataType === 'node') focusNode(params.data.id)
    })
    window.addEventListener('resize', handleResize)
  }
  await loadAll()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
  chart = null
})

function handleResize() { chart?.resize() }

watch([communityFilter, showConcepts, showConfidenceEdges], () => renderChart())
</script>

<style scoped lang="scss">
.wiki-graph-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 12px;
  height: calc(100vh - 100px);
}

.toolbar {
  flex-shrink: 0;
  .toolbar-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    flex-wrap: wrap;
    &.filters { margin-top: 10px; padding-top: 10px; border-top: 1px dashed #e4e7ed; }
  }
  .toolbar-left { display: flex; gap: 12px; align-items: center; }
  .toolbar-right { display: flex; gap: 8px; }
}

.main-layout {
  display: grid;
  grid-template-columns: 1fr 360px;
  gap: 12px;
  flex: 1;
  min-height: 0;

  .graph-card {
    :deep(.el-card__body) { padding: 0; height: 100%; }
  }
  .chart-container {
    width: 100%;
    height: 100%;
    min-height: 500px;
  }

  .sidebar {
    display: flex;
    flex-direction: column;
    gap: 12px;
    overflow-y: auto;
  }
}

.insight-card {
  :deep(.el-card__header) { padding: 10px 14px; }
  :deep(.el-card__body) { padding: 10px 14px; }
}

.insight-item, .question-item {
  padding: 8px 10px;
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.15s;
  &:hover { background: #f5f7fa; }
}
.insight-title {
  display: flex; align-items: center; gap: 6px;
  font-weight: 500; color: #303133;
}
.insight-meta {
  font-size: 12px; color: #909399; margin-left: 24px;
}

.bridge-item {
  padding: 8px 10px;
  border-left: 3px solid #e6a23c;
  margin-bottom: 6px;
  background: #fdf6ec;
  border-radius: 4px;
}
.bridge-line { font-weight: 500; font-size: 13px; }
.bridge-arrow { color: #e6a23c; margin: 0 4px; font-family: monospace; font-size: 11px; }
.bridge-meta { margin-top: 4px; font-size: 12px; color: #909399; }

.question-item { color: #409eff; font-size: 13px; border: 1px dashed #d9ecff; margin-bottom: 6px; }

.badge {
  display: inline-block;
  width: 20px; height: 20px;
  border-radius: 4px;
  text-align: center;
  line-height: 20px;
  font-size: 11px;
  color: #fff;
  &.page { background: #409eff; }
  &.concept { background: #909399; }
}

.neighbour-row {
  padding: 6px 8px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 13px;
  &:hover { background: #f5f7fa; }
  .neighbour-meta { color: #909399; margin-left: 6px; font-size: 12px; }
}
</style>
