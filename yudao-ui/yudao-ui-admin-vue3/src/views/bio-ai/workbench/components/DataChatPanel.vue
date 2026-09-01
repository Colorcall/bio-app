<template>
  <div class="data-chat-panel">
    <!-- Datasource Select -->
    <div class="panel-header">
      <el-select v-model="selectedDs" placeholder="选择数据源" style="width: 200px">
        <el-option
          v-for="ds in datasources"
          :key="ds.id"
          :label="ds.name"
          :value="ds.id"
        />
      </el-select>
      <el-button type="primary" @click="executeQuery" :loading="querying" :disabled="!question.trim()">
        <el-icon><Search /></el-icon>
        执行查询
      </el-button>
    </div>

    <!-- Query Input -->
    <div class="query-input">
      <el-input
        v-model="question"
        type="textarea"
        :rows="3"
        placeholder="用自然语言描述您想查询的数据..."
      />
    </div>

    <!-- Quick Queries -->
    <div class="quick-queries">
      <el-button
        v-for="q in quickQueries"
        :key="q"
        size="small"
        round
        @click="question = q"
      >
        {{ q }}
      </el-button>
    </div>

    <!-- Results -->
    <div v-if="result" class="query-result">
      <div class="result-header">
        <span>查询结果</span>
        <div class="result-stats">
          <el-tag size="small" type="info">{{ result.rowCount }} 行</el-tag>
          <el-tag size="small" type="success">{{ result.executionTimeMs }}ms</el-tag>
        </div>
      </div>
      
      <el-table :data="result.rows" max-height="300" border stripe size="small">
        <el-table-column
          v-for="col in result.columns"
          :key="col"
          :prop="col"
          :label="col"
          min-width="100"
          show-overflow-tooltip
        />
      </el-table>

      <!-- Chart -->
      <div v-if="result.chartConfig" class="chart-container">
        <div ref="chartRef" class="chart"></div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { DatasourceApi, DataChatApi } from '@/api/bio-ai'

const props = defineProps<{
  datasourceId?: string
}>()

const emit = defineEmits<{
  (e: 'sql-executed', data: { sql: string; rowCount: number; executionMs: number }): void
  (e: 'chart-generated', config: any): void
}>()

const datasources = ref<any[]>([])
const selectedDs = ref(props.datasourceId || '')
const question = ref('')
const querying = ref(false)
const result = ref<any>(null)
const chartRef = ref<HTMLElement>()

const quickQueries = ['查询物种总数', '统计各保护级别数量', '最近新增的物种']

const loadDatasources = async () => {
  try {
    const res: any = await DatasourceApi.getDatasourceList()
    datasources.value = res?.data || res || []
    if (datasources.value.length > 0 && !selectedDs.value) {
      selectedDs.value = datasources.value[0].id
    }
  } catch (error) {
    console.error('Failed to load datasources:', error)
  }
}

const executeQuery = async () => {
  if (!selectedDs.value || !question.value.trim()) return
  
  querying.value = true
  result.value = null
  
  try {
    const res: any = await DataChatApi.queryWithNaturalLanguage({
      datasourceId: selectedDs.value,
      question: question.value,
      showSql: true,
      interpretResult: true
    })
    
    const data = res?.data || res
    if (data) {
      result.value = data
      emit('sql-executed', {
        sql: data.sql || '',
        rowCount: data.rowCount || 0,
        executionMs: data.executionTimeMs || 0
      })
      
      if (data.chartConfig) {
        emit('chart-generated', data.chartConfig)
      }
    }
  } catch (error: any) {
    ElMessage.error(error.message || '查询失败')
  } finally {
    querying.value = false
  }
}

watch(() => props.datasourceId, (val) => {
  if (val) selectedDs.value = val
})

onMounted(() => {
  loadDatasources()
})
</script>

<style lang="scss" scoped>
.data-chat-panel {
  .panel-header {
    display: flex;
    gap: 12px;
    margin-bottom: 16px;
  }
  
  .query-input {
    margin-bottom: 12px;
  }
  
  .quick-queries {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 16px;
  }
  
  .query-result {
    background: var(--el-bg-color);
    border-radius: 8px;
    padding: 16px;
    
    .result-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;
      font-weight: 500;
      
      .result-stats {
        display: flex;
        gap: 8px;
      }
    }
    
    .chart-container {
      margin-top: 16px;
      
      .chart {
        height: 300px;
      }
    }
  }
}
</style>
