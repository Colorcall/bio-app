<template>
  <div class="trends-analysis">
    <el-card>
      <template #header>
        <div class="header">
          <span>趋势分析</span>
          <div class="header-actions">
            <el-radio-group v-model="timeRange" @change="loadTrends">
              <el-radio-button value="week">周</el-radio-button>
              <el-radio-button value="month">月</el-radio-button>
              <el-radio-button value="quarter">季</el-radio-button>
              <el-radio-button value="year">年</el-radio-button>
            </el-radio-group>
            <el-button @click="loadTrends" :loading="loading">
              <el-icon><Refresh /></el-icon>
            </el-button>
          </div>
        </div>
      </template>

      <div class="chart-container" v-loading="loading">
        <ChartPanel v-if="trendData" :option="chartOption" :height="400" />
        <div v-else class="chart-empty">
          <el-icon :size="64" :color="'var(--el-text-color-placeholder)'"><TrendCharts /></el-icon>
          <p>暂无趋势数据</p>
        </div>
      </div>

      <el-divider />

      <div class="indicator-selector">
        <div class="section-title">选择指标</div>
        <el-checkbox-group v-model="selectedIndicators" @change="loadTrends">
          <el-checkbox value="species_count">物种数量</el-checkbox>
          <el-checkbox value="individual_count">个体数量</el-checkbox>
          <el-checkbox value="shannon_index">香农指数</el-checkbox>
          <el-checkbox value="simpson_index">辛普森指数</el-checkbox>
        </el-checkbox-group>
      </div>

      <!-- 数据统计摘要 -->
      <div v-if="trendData" class="trend-summary">
        <el-divider />
        <div class="section-title">数据摘要</div>
        <el-descriptions :column="4" border>
          <el-descriptions-item label="数据点数">{{ trendData.labels?.length || 0 }}</el-descriptions-item>
          <el-descriptions-item label="最大值">{{ maxValue.toFixed(2) }}</el-descriptions-item>
          <el-descriptions-item label="最小值">{{ minValue.toFixed(2) }}</el-descriptions-item>
          <el-descriptions-item label="平均值">{{ avgValue.toFixed(2) }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { TrendCharts, Refresh } from '@element-plus/icons-vue'
import { AnalysisApi } from '@/api/bio-ai'
import ChartPanel from '@/components/bio-ai/ChartPanel.vue'

defineOptions({ name: 'BioAiAnalysisTrends' })

const loading = ref(false)
const timeRange = ref('month')
const selectedIndicators = ref(['species_count', 'individual_count'])
const trendData = ref<any>(null)

const indicatorNames: Record<string, string> = {
  species_count: '物种数量',
  individual_count: '个体数量',
  shannon_index: '香农指数',
  simpson_index: '辛普森指数'
}

const chartOption = computed(() => {
  if (!trendData.value) return {}
  return {
    title: { text: '生物多样性趋势', left: 'center' },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'cross' }
    },
    legend: {
      data: selectedIndicators.value.map(i => indicatorNames[i]),
      bottom: 0
    },
    grid: { left: '3%', right: '4%', bottom: '15%', containLabel: true },
    xAxis: {
      type: 'category',
      data: trendData.value.labels || [],
      axisLabel: { rotate: 45 }
    },
    yAxis: { type: 'value' },
    series: selectedIndicators.value.map((indicator, idx) => ({
      name: indicatorNames[indicator],
      type: 'line',
      smooth: true,
      data: trendData.value.datasets?.[idx]?.data || [],
      areaStyle: { opacity: 0.1 }
    }))
  }
})

const allValues = computed(() => {
  if (!trendData.value?.datasets) return []
  return trendData.value.datasets.flatMap((ds: any) => ds.data || [])
})

const maxValue = computed(() => allValues.value.length ? Math.max(...allValues.value) : 0)
const minValue = computed(() => allValues.value.length ? Math.min(...allValues.value) : 0)
const avgValue = computed(() => {
  if (!allValues.value.length) return 0
  return allValues.value.reduce((a: number, b: number) => a + b, 0) / allValues.value.length
})

const loadTrends = async () => {
  loading.value = true
  try {
    const res = await AnalysisApi.getTrendData({
      indicator: selectedIndicators.value[0] || 'species_count',
      timeRange: timeRange.value as any
    })
    if (res.code === 0) trendData.value = res.data
  } catch (error) {
    console.error('加载趋势数据失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadTrends()
})
</script>

<style lang="scss" scoped>
.trends-analysis {
  padding: 16px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-actions {
      display: flex;
      align-items: center;
      gap: 12px;
    }
  }

  .chart-container {
    min-height: 400px;

    .chart-empty {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      height: 400px;
      background: var(--el-fill-color-light);
      border-radius: 8px;
      color: var(--el-text-color-secondary);
    }
  }

  .section-title {
    font-weight: 500;
    margin-bottom: 12px;
    color: var(--el-text-color-primary);
  }

  .indicator-selector {
    :deep(.el-checkbox) {
      margin-right: 24px;
    }
  }

  .trend-summary {
    margin-top: 16px;
  }
}
</style>
