<template>
  <div class="data-query">
    <div class="query-layout">
      <!-- 左侧：查询面板 -->
      <div class="query-panel">
        <el-card>
          <template #header>
            <div class="card-header">
              <div class="header-left">
                <el-icon :size="20" :color="'var(--el-color-primary)'"><ChatLineSquare /></el-icon>
                <span class="title">数据问答</span>
                <el-tag type="success" size="small">Text2SQL</el-tag>
              </div>
              <el-button text @click="$router.push('/bio-ai/data-chat/datasources')">
                <el-icon><Setting /></el-icon>
                数据源管理
              </el-button>
            </div>
          </template>

          <!-- 数据源选择 -->
          <div class="query-header">
            <el-select v-model="selectedDatasource" placeholder="选择数据源" style="width: 100%">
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

          <!-- 常用查询快捷按钮 -->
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

          <!-- 查询输入 -->
          <div class="query-input">
            <el-input
              v-model="question"
              type="textarea"
              :rows="4"
              placeholder="用自然语言描述您想查询的数据，例如：&#10;• 查询物种数量最多的前10个保护区&#10;• 统计各保护级别的物种数量&#10;• 分析近三年物种新增趋势"
            />
            <div class="query-actions">
              <div class="options">
                <el-checkbox v-model="showSql">
                  <el-icon><Document /></el-icon> 显示SQL
                </el-checkbox>
                <el-checkbox v-model="interpretResult">
                  <el-icon><MagicStick /></el-icon> AI解读
                </el-checkbox>
              </div>
              <div class="buttons">
                <el-button @click="clearQuery" :disabled="!question && !queryResult">
                  清空
                </el-button>
                <el-button
                  type="primary"
                  @click="executeQuery"
                  :loading="querying"
                  :disabled="!selectedDatasource || !question.trim()"
                >
                  <el-icon><Search /></el-icon>
                  执行查询
                </el-button>
              </div>
            </div>
          </div>
        </el-card>

        <!-- 查询结果 -->
        <el-card v-if="queryResult" class="result-card">
          <template #header>
            <div class="result-header">
              <span>查询结果</span>
              <div class="result-stats">
                <el-tag type="info" size="small">{{ queryResult.rowCount }} 行</el-tag>
                <el-tag type="success" size="small">{{ queryResult.executionTimeMs }}ms</el-tag>
                <el-button size="small" @click="exportCsv">
                  <el-icon><Download /></el-icon>
                  导出CSV
                </el-button>
              </div>
            </div>
          </template>
          
          <!-- SQL展示 -->
          <div v-if="showSql && queryResult.sql" class="sql-display">
            <div class="section-title">
              <el-icon><Document /></el-icon>
              生成的SQL
              <el-button size="small" text @click="copySql">复制</el-button>
            </div>
            <div class="sql-card">
              <pre>{{ queryResult.sql }}</pre>
            </div>
          </div>

          <!-- 结果表格 -->
          <div class="result-table">
            <el-table :data="queryResult.rows" max-height="350" border stripe>
              <el-table-column
                v-for="col in queryResult.columns"
                :key="col"
                :prop="col"
                :label="col"
                min-width="120"
                show-overflow-tooltip
              />
            </el-table>
          </div>

          <!-- AI解读 -->
          <div v-if="interpretResult && queryResult.interpretation" class="interpretation">
            <div class="section-title">
              <el-icon><MagicStick /></el-icon>
              AI智能解读
            </div>
            <div class="interpretation-content">
              <MarkdownRenderer :content="queryResult.interpretation" />
            </div>
          </div>

          <!-- 推荐追问 -->
          <div v-if="queryResult.followupQuestions?.length" class="followup">
            <div class="section-title">
              <el-icon><ChatLineRound /></el-icon>
              推荐追问
            </div>
            <div class="followup-tags">
              <el-tag
                v-for="(q, i) in queryResult.followupQuestions"
                :key="i"
                class="followup-tag"
                effect="plain"
                :disable-transitions="true"
                @click="handleFollowupClick(q)"
              >
                {{ q }}
              </el-tag>
            </div>
          </div>
        </el-card>

        <!-- 空状态 -->
        <el-card v-else-if="!querying" class="empty-card">
          <el-empty description="输入问题开始查询">
            <template #image>
              <el-icon :size="60" :color="'var(--el-text-color-placeholder)'"><DataAnalysis /></el-icon>
            </template>
          </el-empty>
        </el-card>
      </div>

      <!-- 右侧：历史记录 -->
      <div class="history-panel">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>查询历史</span>
              <el-button text size="small" @click="clearHistory" :disabled="!queryHistory.length">
                清空
              </el-button>
            </div>
          </template>

          <div v-if="queryHistory.length" class="history-list">
            <div
              v-for="(item, index) in queryHistory"
              :key="index"
              class="history-item"
              @click="replayQuery(item)"
            >
              <div class="history-question">{{ item.question }}</div>
              <div class="history-meta">
                <span>{{ item.rowCount }}行</span>
                <span>{{ formatTime(item.timestamp) }}</span>
              </div>
            </div>
          </div>
          <el-empty v-else description="暂无历史记录" :image-size="60" />
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Search, Download, Document, MagicStick, Setting, ChatLineSquare, ChatLineRound, DataAnalysis } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { DatasourceVO, DataChatResponse } from '@/api/bio-ai/types'
import { DatasourceApi, DataChatApi } from '@/api/bio-ai'
import MarkdownRenderer from '@/components/bio-ai/MarkdownRenderer.vue'

defineOptions({ name: 'BioAiDataQuery' })

interface QueryHistoryItem {
  question: string
  rowCount: number
  timestamp: number
}

const querying = ref(false)
const selectedDatasource = ref('')
const question = ref('')
const showSql = ref(true)
const interpretResult = ref(true)
const datasources = ref<DatasourceVO[]>([])
const queryResult = ref<DataChatResponse | null>(null)
const queryHistory = ref<QueryHistoryItem[]>([])

const quickQueries = [
  '查询物种总数',
  '统计各保护级别数量',
  '最近新增的物种',
  '物种分布统计'
]

const loadDatasources = async () => {
  try {
    const res = await DatasourceApi.getDatasourceList()
    if (res.code === 0) {
      datasources.value = res.data
      if (res.data.length > 0) {
        selectedDatasource.value = res.data[0].id
      }
    }
  } catch (error) {
    console.error('加载数据源失败:', error)
  }
}

const executeQuery = async () => {
  if (!selectedDatasource.value || !question.value.trim()) return
  
  querying.value = true
  queryResult.value = null
  
  try {
    const res: any = await DataChatApi.queryWithNaturalLanguage({
      datasourceId: selectedDatasource.value,
      question: question.value,
      showSql: showSql.value,
      interpretResult: interpretResult.value
    })
    const isCommonResult = res && typeof res.code === 'number' && 'data' in res
    if (isCommonResult && res.code !== 0) {
      ElMessage.error(res.msg || '查询失败')
      return
    }

    const data: DataChatResponse | null = isCommonResult ? res.data : res
    if (!data) {
      ElMessage.error('查询失败')
      return
    }

    queryResult.value = data
    if (data.success) {
      queryHistory.value.unshift({
        question: question.value,
        rowCount: data.rowCount || 0,
        timestamp: Date.now()
      })
      if (queryHistory.value.length > 10) {
        queryHistory.value.pop()
      }
    } else if (data.error) {
      ElMessage.error(data.error)
    }
  } catch (error) {
    ElMessage.error('查询失败')
  } finally {
    querying.value = false
  }
}

const clearQuery = () => {
  question.value = ''
  queryResult.value = null
}

const copySql = () => {
  if (queryResult.value?.sql) {
    navigator.clipboard.writeText(queryResult.value.sql)
    ElMessage.success('已复制到剪贴板')
  }
}

const exportCsv = async () => {
  if (!queryResult.value?.sql) return
  try {
    await DataChatApi.downloadCsv(selectedDatasource.value, queryResult.value.sql)
    ElMessage.success('导出成功')
  } catch (error) {
    ElMessage.error('导出失败')
  }
}

const handleFollowupClick = async (q: string) => {
  if (querying.value) return
  question.value = q
  if (!selectedDatasource.value) {
    ElMessage.warning('请先选择数据源')
    return
  }
  await executeQuery()
}

const replayQuery = (item: QueryHistoryItem) => {
  question.value = item.question
}

const clearHistory = () => {
  queryHistory.value = []
}

const formatTime = (timestamp: number) => {
  const date = new Date(timestamp)
  return `${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`
}

onMounted(() => {
  loadDatasources()
})
</script>

<style lang="scss" scoped>
.data-query {
  padding: 16px;

  .query-layout {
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

  .query-header {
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

  .quick-queries {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 16px;
  }

  .query-input {
    .query-actions {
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
    margin-bottom: 8px;
    color: var(--el-text-color-primary);
  }

  .sql-display {
    margin-bottom: 16px;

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
  }

  .result-table {
    margin-bottom: 16px;
  }

  .interpretation {
    margin-bottom: 16px;

    .interpretation-content {
      padding: 12px;
      background: var(--el-fill-color-light);
      border-radius: 8px;
    }
  }

  .followup {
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
          font-size: 12px;
          color: var(--el-text-color-secondary);
          margin-top: 4px;
        }
      }
    }
  }
}

@media (max-width: 900px) {
  .data-query .query-layout {
    grid-template-columns: 1fr;
  }
}
</style>
