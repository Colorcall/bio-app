<template>
  <div class="token-usage-dashboard">
    <!-- 页面标题 -->
    <ContentWrap>
      <div class="header-section">
        <h2 class="page-title">
          <Icon icon="ep:data-analysis" class="mr-8px" />
          Token 用量统计
        </h2>
        <div class="header-actions">
          <el-button @click="$router.push('/ai/budget')">
            <Icon icon="ep:setting" class="mr-5px" />
            预算配置
          </el-button>
          <el-button type="primary" @click="fetchUsageData" :loading="loading">
            <Icon icon="ep:refresh" class="mr-5px" />
            刷新
          </el-button>
        </div>
      </div>
    </ContentWrap>

    <!-- 统计卡片 -->
    <div class="stats-grid">
      <!-- 今日用量 -->
      <el-card shadow="hover" class="stat-card today-card">
        <template #header>
          <div class="card-header">
            <Icon icon="ep:sunrise" class="card-icon today-icon" />
            <span>今日用量</span>
          </div>
        </template>
        <div class="stat-content">
          <div class="stat-main">
            <span class="stat-value">{{ formatNumber(usageData.today.total_tokens) }}</span>
            <span class="stat-unit">Tokens</span>
          </div>
          <div class="stat-details">
            <div class="detail-item">
              <span class="detail-label">输入 (Prompt)</span>
              <span class="detail-value">{{ formatNumber(usageData.today.prompt_tokens || 0) }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">输出 (Completion)</span>
              <span class="detail-value">{{ formatNumber(usageData.today.completion_tokens || 0) }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">请求次数</span>
              <span class="detail-value">{{ formatNumber(usageData.today.total_requests || 0) }}</span>
            </div>
          </div>
        </div>
      </el-card>

      <!-- 本月用量 -->
      <el-card shadow="hover" class="stat-card month-card">
        <template #header>
          <div class="card-header">
            <Icon icon="ep:calendar" class="card-icon month-icon" />
            <span>本月用量</span>
          </div>
        </template>
        <div class="stat-content">
          <div class="stat-main">
            <span class="stat-value">{{ formatNumber(usageData.this_month.total_tokens) }}</span>
            <span class="stat-unit">Tokens</span>
          </div>
          <div class="stat-details">
            <div class="detail-item">
              <span class="detail-label">输入 (Prompt)</span>
              <span class="detail-value">{{ formatNumber(usageData.this_month.prompt_tokens || 0) }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">输出 (Completion)</span>
              <span class="detail-value">{{ formatNumber(usageData.this_month.completion_tokens || 0) }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">请求次数</span>
              <span class="detail-value">{{ formatNumber(usageData.this_month.total_requests || 0) }}</span>
            </div>
          </div>
        </div>
      </el-card>

      <!-- 预算状态 -->
      <el-card shadow="hover" class="stat-card budget-card" :class="{ 'budget-warning': !usageData.budget.allowed }">
        <template #header>
          <div class="card-header">
            <Icon icon="ep:wallet" class="card-icon budget-icon" />
            <span>预算状态</span>
          </div>
        </template>
        <div class="stat-content">
          <div class="stat-main">
            <el-tag :type="usageData.budget.allowed ? 'success' : 'danger'" size="large" effect="dark">
              {{ usageData.budget.allowed ? '正常' : '已超限' }}
            </el-tag>
          </div>
          <div class="stat-details">
            <div class="detail-item">
              <span class="detail-label">今日剩余</span>
              <span class="detail-value" :class="{ 'text-warning': getDailyRemaining() < 1000 && getDailyRemaining() >= 0 }">
                {{ formatRemaining(usageData.budget.daily_remaining) }}
              </span>
            </div>
            <div class="detail-item">
              <span class="detail-label">本月剩余</span>
              <span class="detail-value" :class="{ 'text-warning': getMonthlyRemaining() < 10000 && getMonthlyRemaining() >= 0 }">
                {{ formatRemaining(usageData.budget.monthly_remaining) }}
              </span>
            </div>
            <div v-if="usageData.budget.reason" class="detail-item reason-item">
              <span class="detail-label">原因</span>
              <span class="detail-value text-danger">{{ usageData.budget.reason }}</span>
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 使用进度 -->
    <ContentWrap v-if="hasBudgetLimits" class="progress-section">
      <h3 class="section-title">
        <Icon icon="ep:pie-chart" class="mr-8px" />
        用量进度
      </h3>
      <div class="progress-grid">
        <div v-if="usageData.budget.daily_remaining >= 0" class="progress-item">
          <div class="progress-header">
            <span>今日配额</span>
            <span>{{ getDailyUsagePercent() }}%</span>
          </div>
          <el-progress 
            :percentage="getDailyUsagePercent()" 
            :status="getDailyUsagePercent() > 90 ? 'exception' : getDailyUsagePercent() > 70 ? 'warning' : 'success'"
            :stroke-width="12"
          />
        </div>
        <div v-if="usageData.budget.monthly_remaining >= 0" class="progress-item">
          <div class="progress-header">
            <span>本月配额</span>
            <span>{{ getMonthlyUsagePercent() }}%</span>
          </div>
          <el-progress 
            :percentage="getMonthlyUsagePercent()" 
            :status="getMonthlyUsagePercent() > 90 ? 'exception' : getMonthlyUsagePercent() > 70 ? 'warning' : 'success'"
            :stroke-width="12"
          />
        </div>
      </div>
    </ContentWrap>

    <!-- 说明信息 -->
    <ContentWrap class="info-section">
      <el-alert type="info" :closable="false" show-icon>
        <template #title>
          <span class="info-title">关于 Token 用量</span>
        </template>
        <ul class="info-list">
          <li><strong>Token</strong> 是大语言模型处理文本的基本单位，中文约 1-2 个字符对应 1 个 Token</li>
          <li><strong>输入 (Prompt)</strong> 指发送给 AI 的内容，包括系统提示词、上下文和用户问题</li>
          <li><strong>输出 (Completion)</strong> 指 AI 生成的回复内容</li>
          <li>用量统计基于 UTC+8 时区，每日凌晨重置</li>
        </ul>
      </el-alert>
    </ContentWrap>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { getTokenUsageSummary, TokenUsageSummaryVO } from '@/api/bio-ai/tokenUsage'
import { ElMessage } from 'element-plus'

defineOptions({ name: 'TokenUsage' })

const loading = ref(false)

const usageData = ref<TokenUsageSummaryVO>({
  today: { total_tokens: 0, total_requests: 0 },
  this_month: { total_tokens: 0, total_requests: 0 },
  budget: { allowed: true, daily_remaining: -1, monthly_remaining: -1 }
})

const hasBudgetLimits = computed(() => {
  return usageData.value.budget.daily_remaining >= 0 || usageData.value.budget.monthly_remaining >= 0
})

const formatNumber = (num: number): string => {
  if (num >= 1000000) {
    return (num / 1000000).toFixed(2) + 'M'
  } else if (num >= 1000) {
    return (num / 1000).toFixed(1) + 'K'
  }
  return num.toLocaleString()
}

const formatRemaining = (remaining: number): string => {
  if (remaining < 0) return '无限制'
  if (remaining === 0) return '已用完'
  return formatNumber(remaining)
}

const getDailyRemaining = (): number => {
  return usageData.value.budget.daily_remaining
}

const getMonthlyRemaining = (): number => {
  return usageData.value.budget.monthly_remaining
}

const getDailyUsagePercent = (): number => {
  const remaining = usageData.value.budget.daily_remaining
  if (remaining < 0) return 0
  const used = usageData.value.today.total_tokens
  const total = used + remaining
  if (total === 0) return 0
  return Math.min(100, Math.round((used / total) * 100))
}

const getMonthlyUsagePercent = (): number => {
  const remaining = usageData.value.budget.monthly_remaining
  if (remaining < 0) return 0
  const used = usageData.value.this_month.total_tokens
  const total = used + remaining
  if (total === 0) return 0
  return Math.min(100, Math.round((used / total) * 100))
}

const fetchUsageData = async () => {
  loading.value = true
  try {
    const data = await getTokenUsageSummary()
    usageData.value = data
    if (data.error) {
      ElMessage.warning(data.error)
    }
  } catch (error) {
    ElMessage.error('获取用量数据失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchUsageData()
})
</script>

<style scoped lang="scss">
.token-usage-dashboard {
  padding: 0;
}

.header-section {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  display: flex;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
  gap: 20px;
  padding: 0 20px;
  margin-bottom: 20px;
}

.stat-card {
  border-radius: 12px;
  transition: transform 0.2s, box-shadow 0.2s;
  
  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  }
  
  :deep(.el-card__header) {
    padding: 16px 20px;
    border-bottom: 1px solid var(--el-border-color-light);
  }
  
  :deep(.el-card__body) {
    padding: 20px;
  }
}

.card-header {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
  font-weight: 600;
}

.card-icon {
  font-size: 20px;
}

.today-icon {
  color: #f59e0b;
}

.month-icon {
  color: #3b82f6;
}

.budget-icon {
  color: #10b981;
}

.budget-warning {
  border-color: var(--el-color-danger-light-5);
  background-color: var(--el-color-danger-light-9);
  
  .budget-icon {
    color: var(--el-color-danger);
  }
}

.stat-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.stat-main {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.stat-value {
  font-size: 36px;
  font-weight: 700;
  color: var(--el-text-color-primary);
  line-height: 1;
}

.stat-unit {
  font-size: 14px;
  color: var(--el-text-color-secondary);
}

.stat-details {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-top: 16px;
  border-top: 1px dashed var(--el-border-color-light);
}

.detail-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.detail-label {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.detail-value {
  font-size: 14px;
  font-weight: 500;
  color: var(--el-text-color-primary);
}

.text-warning {
  color: var(--el-color-warning) !important;
}

.text-danger {
  color: var(--el-color-danger) !important;
}

.reason-item {
  padding-top: 8px;
  border-top: 1px solid var(--el-border-color-lighter);
}

.progress-section {
  margin: 0 20px 20px;
}

.section-title {
  margin: 0 0 20px;
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  display: flex;
  align-items: center;
}

.progress-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: 24px;
}

.progress-item {
  background: var(--el-bg-color-page);
  padding: 16px;
  border-radius: 8px;
}

.progress-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
  font-size: 14px;
  color: var(--el-text-color-regular);
}

.info-section {
  margin: 0 20px 20px;
}

.info-title {
  font-weight: 600;
}

.info-list {
  margin: 8px 0 0;
  padding-left: 20px;
  font-size: 13px;
  line-height: 1.8;
  color: var(--el-text-color-regular);
  
  li {
    margin-bottom: 4px;
  }
}
</style>
