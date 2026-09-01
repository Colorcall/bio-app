<template>
  <div class="metrics-analysis">
    <el-card>
      <template #header>
        <span>指标统计</span>
      </template>

      <div class="metrics-grid" v-loading="loading">
        <div class="metric-card">
          <div class="metric-icon" style="background: var(--el-color-primary-light-9)">
            <el-icon :size="32" :color="'var(--el-color-primary)'"><TrendCharts /></el-icon>
          </div>
          <div class="metric-info">
            <div class="metric-value">{{ metrics?.shannonIndex?.toFixed(3) || '-' }}</div>
            <div class="metric-label">香农多样性指数</div>
          </div>
        </div>

        <div class="metric-card">
          <div class="metric-icon" style="background: var(--el-color-success-light-9)">
            <el-icon :size="32" :color="'var(--el-color-success)'"><PieChart /></el-icon>
          </div>
          <div class="metric-info">
            <div class="metric-value">{{ metrics?.simpsonIndex?.toFixed(3) || '-' }}</div>
            <div class="metric-label">辛普森多样性指数</div>
          </div>
        </div>

        <div class="metric-card">
          <div class="metric-icon" style="background: var(--el-color-danger-light-9)">
            <el-icon :size="32" :color="'var(--el-color-danger)'"><DataAnalysis /></el-icon>
          </div>
          <div class="metric-info">
            <div class="metric-value">{{ metrics?.margalefIndex?.toFixed(3) || '-' }}</div>
            <div class="metric-label">马格列夫丰富度指数</div>
          </div>
        </div>

        <div class="metric-card">
          <div class="metric-icon" style="background: var(--el-color-warning-light-9)">
            <el-icon :size="32" :color="'var(--el-color-warning)'"><Histogram /></el-icon>
          </div>
          <div class="metric-info">
            <div class="metric-value">{{ metrics?.pielouIndex?.toFixed(3) || '-' }}</div>
            <div class="metric-label">皮尔洛均匀度指数</div>
          </div>
        </div>

        <div class="metric-card">
          <div class="metric-icon" style="background: var(--el-color-info-light-9)">
            <el-icon :size="32" :color="'var(--el-color-info)'"><Collection /></el-icon>
          </div>
          <div class="metric-info">
            <div class="metric-value">{{ metrics?.speciesCount || '-' }}</div>
            <div class="metric-label">物种数量</div>
          </div>
        </div>

        <div class="metric-card">
          <div class="metric-icon" style="background: var(--el-color-primary-light-9)">
            <el-icon :size="32" :color="'var(--el-color-primary)'"><User /></el-icon>
          </div>
          <div class="metric-info">
            <div class="metric-value">{{ metrics?.individualCount || '-' }}</div>
            <div class="metric-label">个体数量</div>
          </div>
        </div>
      </div>

      <el-divider />

      <div class="dominant-species" v-if="metrics?.dominantSpecies?.length">
        <div class="section-title">优势物种</div>
        <el-tag v-for="species in metrics.dominantSpecies" :key="species" style="margin-right: 8px">
          {{ species }}
        </el-tag>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { TrendCharts, PieChart, DataAnalysis, Histogram, Collection, User } from '@element-plus/icons-vue'
import type { BiodiversityMetrics } from '@/api/bio-ai/types'
import { AnalysisApi } from '@/api/bio-ai'

defineOptions({ name: 'BioAiAnalysisMetrics' })

const loading = ref(false)
const metrics = ref<BiodiversityMetrics | null>(null)

const loadMetrics = async () => {
  loading.value = true
  try {
    const res = await AnalysisApi.getBiodiversityMetrics()
    if (res.code === 0) metrics.value = res.data
  } catch (error) {
    console.error('加载指标失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadMetrics()
})
</script>

<style lang="scss" scoped>
.metrics-analysis {
  padding: 16px;

  .metrics-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
    gap: 16px;
  }

  .metric-card {
    display: flex;
    align-items: center;
    padding: 20px;
    background: var(--el-bg-color);
    border: 1px solid var(--el-border-color-light);
    border-radius: 8px;

    .metric-icon {
      width: 64px;
      height: 64px;
      border-radius: 12px;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-right: 16px;
    }

    .metric-info {
      .metric-value {
        font-size: 28px;
        font-weight: 600;
        color: var(--el-text-color-primary);
      }

      .metric-label {
        font-size: 14px;
        color: var(--el-text-color-secondary);
        margin-top: 4px;
      }
    }
  }

  .section-title {
    font-weight: 500;
    margin-bottom: 12px;
    color: var(--el-text-color-primary);
  }
}
</style>
