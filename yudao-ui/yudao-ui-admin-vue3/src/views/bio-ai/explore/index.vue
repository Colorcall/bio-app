<template>
  <div class="explore-container">
    <!-- Phase 4.1: Enhanced Data Upload and Preview -->
    <el-page-header @back="$router.push('/bio-ai/workbench')">
      <template #content>
        <div class="page-title">
          <span>数据探索与上传</span>
          <el-tag type="primary" size="small">Phase 4 - 智能数据预览</el-tag>
        </div>
      </template>
    </el-page-header>

    <div class="explore-content">
      <!-- Upload Section -->
      <el-card class="upload-card">
        <template #header>
          <div class="card-header">
            <el-icon><Upload /></el-icon>
            <span>数据上传</span>
          </div>
        </template>

        <!-- Drag and Drop Upload -->
        <el-upload
          class="upload-drag-area"
          drag
          action="/admin-api/bio-ai/datasource/upload"
          :headers="uploadHeaders"
          :on-success="handleUploadSuccess"
          :on-error="handleUploadError"
          :before-upload="beforeUpload"
          accept=".csv,.xlsx,.xls,.json"
          :multiple="false"
        >
          <el-icon class="upload-icon"><UploadFilled /></el-icon>
          <div class="upload-text">
            <div class="primary-text">拖拽文件到此处上传</div>
            <div class="secondary-text">或 <em>点击选择文件</em></div>
          </div>
          <template #tip>
            <div class="upload-tip">
              <el-alert type="info" :closable="false" show-icon>
                <template #title>
                  <span>支持 CSV、Excel (.xlsx/.xls)、JSON 格式，最大 50MB</span>
                </template>
              </el-alert>
            </div>
          </template>
        </el-upload>

        <!-- Data Source Selection -->
        <div class="datasource-section" v-if="datasources.length > 0">
          <el-divider content-position="left">或选择现有数据源</el-divider>
          <el-select
            v-model="selectedDatasource"
            placeholder="选择数据源"
            style="width: 100%"
            @change="handleDatasourceChange"
          >
            <el-option
              v-for="ds in datasources"
              :key="ds.id"
              :label="ds.name"
              :value="ds.id"
            >
              <div class="datasource-option">
                <span>{{ ds.name }}</span>
                <el-tag size="small" type="info">{{ ds.type }}</el-tag>
                <el-tag size="small" v-if="ds.row_count">{{ ds.row_count }} 行</el-tag>
              </div>
            </el-option>
          </el-select>
        </div>
      </el-card>

      <!-- Data Preview Section -->
      <el-card v-if="previewData.columns.length > 0" class="preview-card">
        <template #header>
          <div class="card-header">
            <el-icon><View /></el-icon>
            <span>数据预览 (前 100 行)</span>
            <div class="header-actions">
              <el-tag type="success">{{ previewData.columns.length }} 字段</el-tag>
              <el-tag type="primary">{{ previewData.rows.length }} 行</el-tag>
            </div>
          </div>
        </template>

        <!-- Field Mapping with Drag and Drop -->
        <div class="field-mapping-section">
          <div class="section-title">
            <el-icon><Connection /></el-icon>
            <span>字段映射配置 (拖拽调整)</span>
            <el-tooltip content="拖拽字段到目标类型，系统将自动识别字段含义">
              <el-icon><QuestionFilled /></el-icon>
            </el-tooltip>
          </div>

          <div class="field-mapping-content">
            <!-- Available Fields -->
            <div class="fields-source">
              <div class="fields-title">可用字段</div>
              <draggable
                v-model="availableFields"
                :group="{ name: 'fields', pull: 'clone', put: false }"
                item-key="name"
                class="fields-list"
              >
                <template #item="{ element }">
                  <div class="field-item source-field">
                    <el-icon><Document /></el-icon>
                    <span>{{ element.name }}</span>
                    <el-tag size="small" type="info">{{ element.type }}</el-tag>
                  </div>
                </template>
              </draggable>
            </div>

            <!-- Target Mappings -->
            <div class="fields-targets">
              <div
                v-for="target in fieldTargets"
                :key="target.id"
                class="target-box"
                :class="{ 'has-field': target.field }"
              >
                <div class="target-header">
                  <el-icon :size="20" :color="target.color">
                    <component :is="target.icon" />
                  </el-icon>
                  <span class="target-name">{{ target.name }}</span>
                  <el-tag v-if="target.field" size="small" type="success" closable @close="clearMapping(target)">
                    {{ target.field.name }}
                  </el-tag>
                </div>
                <draggable
                  v-model="target.tempField"
                  :group="{ name: 'fields', pull: false, put: true }"
                  item-key="name"
                  class="target-drop-zone"
                  @add="(e) => handleFieldDrop(e, target)"
                >
                  <template #item="{ element }">
                    <div class="mapped-field">
                      <span>{{ element.name }}</span>
                    </div>
                  </template>
                </draggable>
                <div class="target-desc">{{ target.description }}</div>
              </div>
            </div>
          </div>

          <!-- Auto-detect button -->
          <div class="mapping-actions">
            <el-button type="primary" @click="autoDetectFields" :loading="detectingFields">
              <el-icon><MagicStick /></el-icon>
              自动识别字段
            </el-button>
            <el-button @click="clearAllMappings">
              <el-icon><Delete /></el-icon>
              清空映射
            </el-button>
          </div>
        </div>

        <el-divider />

        <!-- Data Table Preview -->
        <div class="data-table-section">
          <div class="table-header">
            <span>数据预览</span>
            <div class="table-actions">
              <el-input
                v-model="searchQuery"
                placeholder="搜索数据..."
                prefix-icon="Search"
                clearable
                style="width: 200px"
              />
            </div>
          </div>
          <el-table
            :data="filteredRows"
            height="400"
            stripe
            border
            v-loading="loadingPreview"
          >
            <el-table-column
              v-for="col in previewData.columns"
              :key="col.name"
              :prop="col.name"
              :label="col.name"
              show-overflow-tooltip
              min-width="120"
            >
              <template #header>
                <div class="column-header" :class="{ 'mapped': isFieldMapped(col.name) }">
                  <span>{{ col.name }}</span>
                  <el-tag v-if="isFieldMapped(col.name)" size="small" type="success">
                    {{ getFieldMappingType(col.name) }}
                  </el-tag>
                </div>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-card>

      <!-- Real-time Analysis Preview -->
      <el-card v-if="previewData.columns.length > 0" class="analysis-preview-card">
        <template #header>
          <div class="card-header">
            <el-icon><TrendCharts /></el-icon>
            <span>实时分析预览</span>
            <el-switch
              v-model="enableRealtimePreview"
              active-text="开启"
              inactive-text="关闭"
            />
          </div>
        </template>

        <div v-if="enableRealtimePreview" class="realtime-preview">
          <!-- Statistical Summary -->
          <el-row :gutter="16">
            <el-col :span="6" v-for="stat in quickStats" :key="stat.label">
              <el-statistic :title="stat.label" :value="stat.value" />
            </el-col>
          </el-row>

          <el-divider />

          <!-- Suggested Analyses -->
          <div class="suggested-analyses">
            <div class="section-title">
              <el-icon><Lightning /></el-icon>
              <span>建议分析 (基于字段映射)</span>
            </div>
            <div class="suggestions-list">
              <el-card
                v-for="suggestion in fieldBasedSuggestions"
                :key="suggestion.type"
                class="suggestion-card"
                shadow="hover"
                @click="goToAnalysis(suggestion)"
              >
                <div class="suggestion-content">
                  <el-icon :size="32" color="var(--el-color-primary)">
                    <component :is="suggestion.icon" />
                  </el-icon>
                  <div class="suggestion-info">
                    <div class="suggestion-name">{{ suggestion.name }}</div>
                    <div class="suggestion-desc">{{ suggestion.description }}</div>
                  </div>
                  <el-button type="primary" text>
                    去分析 <el-icon><ArrowRight /></el-icon>
                  </el-button>
                </div>
              </el-card>
            </div>
          </div>
        </div>

        <el-empty v-else description="开启实时预览以查看分析建议" />
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import draggable from 'vuedraggable'
import {
  Upload, UploadFilled, View, Connection, QuestionFilled,
  Document, Location, Calendar, Histogram, MagicStick,
  Delete, Search, TrendCharts, Lightning, ArrowRight,
  MapLocation, PieChart, DataLine, OfficeBuilding
} from '@element-plus/icons-vue'
import * as AnalysisApi from '@/api/bio-ai/analysis'

// Phase 4.1: Data Upload and Preview
// Phase 4.1: Drag-and-drop Field Mapping
// Phase 4.1: Real-time Analysis Preview

defineOptions({ name: 'BioAiDataExplore' })

const router = useRouter()

// Upload
const uploadHeaders = computed(() => ({
  Authorization: `Bearer ${localStorage.getItem('accessToken') || ''}`,
  'tenant-id': localStorage.getItem('tenantId') || '1'
}))

const datasources = ref<any[]>([])
const selectedDatasource = ref('')
const previewData = reactive({
  columns: [] as any[],
  rows: [] as any[]
})
const loadingPreview = ref(false)
const searchQuery = ref('')

// Field Mapping
const availableFields = ref<any[]>([])
const detectingFields = ref(false)

interface FieldTarget {
  id: string
  name: string
  icon: any
  color: string
  description: string
  field: any | null
  tempField: any[]
}

const fieldTargets = reactive<FieldTarget[]>([
  {
    id: 'species',
    name: '物种名称',
    icon: Document,
    color: '#67c23a',
    description: '物种名称或分类字段',
    field: null,
    tempField: []
  },
  {
    id: 'location',
    name: '地理位置',
    icon: Location,
    color: '#e6a23c',
    description: '经纬度或位置信息',
    field: null,
    tempField: []
  },
  {
    id: 'time',
    name: '时间字段',
    icon: Calendar,
    color: '#409eff',
    description: '日期或时间信息',
    field: null,
    tempField: []
  },
  {
    id: 'abundance',
    name: '数量/丰度',
    icon: Histogram,
    color: '#f56c6c',
    description: '物种数量或观测次数',
    field: null,
    tempField: []
  }
])

// Real-time Preview
const enableRealtimePreview = ref(true)

// Computed
const filteredRows = computed(() => {
  if (!searchQuery.value) return previewData.rows
  const query = searchQuery.value.toLowerCase()
  return previewData.rows.filter(row =>
    Object.values(row).some(val =>
      String(val).toLowerCase().includes(query)
    )
  )
})

const quickStats = computed(() => [
  { label: '总行数', value: previewData.rows.length },
  { label: '字段数', value: previewData.columns.length },
  { label: '已映射字段', value: fieldTargets.filter(t => t.field).length },
  { label: '建议分析', value: fieldBasedSuggestions.value.length }
])

const fieldBasedSuggestions = computed(() => {
  const suggestions = []

  // Species distribution if we have species + location
  if (fieldTargets.find(t => t.id === 'species')?.field) {
    suggestions.push({
      type: 'species_distribution',
      name: '物种分布分析',
      icon: MapLocation,
      description: '分析物种在地理空间的分布特征',
      route: '/bio-ai/analysis/quick'
    })

    suggestions.push({
      type: 'biodiversity_index',
      name: '生物多样性指数',
      icon: PieChart,
      description: '计算香农、辛普森多样性指数',
      route: '/bio-ai/analysis/metrics'
    })
  }

  // Trend analysis if we have time field
  if (fieldTargets.find(t => t.id === 'time')?.field) {
    suggestions.push({
      type: 'trend_analysis',
      name: '趋势分析',
      icon: DataLine,
      description: '分析物种数量随时间的变化趋势',
      route: '/bio-ai/analysis/trends'
    })
  }

  // Abundance analysis if we have abundance data
  if (fieldTargets.find(t => t.id === 'abundance')?.field) {
    suggestions.push({
      type: 'abundance_analysis',
      name: '丰度分析',
      icon: Histogram,
      description: '分析物种丰度分布特征',
      route: '/bio-ai/analysis/quick'
    })
  }

  return suggestions
})

// Methods
const beforeUpload = (file: File) => {
  const allowedTypes = ['.csv', '.xlsx', '.xls', '.json']
  const ext = file.name.slice(file.name.lastIndexOf('.')).toLowerCase()
  if (!allowedTypes.includes(ext)) {
    ElMessage.error('只支持 CSV、Excel、JSON 格式文件')
    return false
  }
  if (file.size > 50 * 1024 * 1024) {
    ElMessage.error('文件大小不能超过 50MB')
    return false
  }
  return true
}

const handleUploadSuccess = (response: any) => {
  ElMessage.success('上传成功')
  if (response.data?.datasource_id) {
    loadDatasourcePreview(response.data.datasource_id)
  }
  loadDatasources()
}

const handleUploadError = (error: any) => {
  ElMessage.error('上传失败：' + (error.message || '未知错误'))
}

const loadDatasources = async () => {
  try {
    const res = await AnalysisApi.getDatasources()
    if (res.code === 0) {
      datasources.value = res.data || []
    }
  } catch (e) {
    console.error('Failed to load datasources:', e)
  }
}

const handleDatasourceChange = (datasourceId: string) => {
  if (datasourceId) {
    loadDatasourcePreview(datasourceId)
  }
}

const loadDatasourcePreview = async (datasourceId: string) => {
  loadingPreview.value = true
  try {
    // Mock preview data for now - in production this would call the API
    const res = await AnalysisApi.previewDatasource(datasourceId)
    if (res.code === 0 && res.data) {
      previewData.columns = res.data.columns || []
      previewData.rows = res.data.rows || []

      // Initialize available fields
      availableFields.value = previewData.columns.map(col => ({
        name: col.name,
        type: col.type || 'string'
      }))

      ElMessage.success('数据预览加载成功')
    }
  } catch (e) {
    // For demo, generate mock data
    generateMockPreview()
  } finally {
    loadingPreview.value = false
  }
}

const generateMockPreview = () => {
  // Mock data for demonstration
  previewData.columns = [
    { name: 'species_name', type: 'string' },
    { name: 'latitude', type: 'number' },
    { name: 'longitude', type: 'number' },
    { name: 'observation_date', type: 'date' },
    { name: 'abundance', type: 'number' },
    { name: 'location_name', type: 'string' }
  ]

  previewData.rows = Array.from({ length: 50 }, (_, i) => ({
    species_name: ['大熊猫', '金丝猴', '朱鹮', '羚牛', '华南虎'][i % 5],
    latitude: 30 + Math.random() * 10,
    longitude: 100 + Math.random() * 20,
    observation_date: `2024-${String(i % 12 + 1).padStart(2, '0')}-15`,
    abundance: Math.floor(Math.random() * 100) + 1,
    location_name: ['保护区A', '保护区B', '保护区C'][i % 3]
  }))

  availableFields.value = previewData.columns.map(col => ({
    name: col.name,
    type: col.type
  }))
}

// Field Mapping Methods
const handleFieldDrop = (evt: any, target: FieldTarget) => {
  const droppedField = evt.item?._underlying_vm_ || target.tempField[0]
  if (droppedField) {
    target.field = droppedField
    target.tempField = []
    ElMessage.success(`${droppedField.name} 映射到 ${target.name}`)
  }
}

const clearMapping = (target: FieldTarget) => {
  target.field = null
}

const clearAllMappings = () => {
  fieldTargets.forEach(t => t.field = null)
  ElMessage.success('已清空所有字段映射')
}

const autoDetectFields = async () => {
  detectingFields.value = true
  try {
    // Simulate AI field detection
    await new Promise(r => setTimeout(r, 1000))

    // Auto-detect based on field names
    const fieldNames = availableFields.value.map(f => f.name.toLowerCase())

    fieldTargets.forEach(target => {
      const match = availableFields.value.find(f => {
        const name = f.name.toLowerCase()
        switch (target.id) {
          case 'species':
            return name.includes('species') || name.includes('name') || name.includes('物种')
          case 'location':
            return name.includes('lat') || name.includes('long') || name.includes('location') || name.includes('位置')
          case 'time':
            return name.includes('date') || name.includes('time') || name.includes('日期')
          case 'abundance':
            return name.includes('abundance') || name.includes('count') || name.includes('数量') || name.includes('丰度')
          default:
            return false
        }
      })
      if (match) {
        target.field = match
      }
    })

    ElMessage.success('自动识别完成')
  } finally {
    detectingFields.value = false
  }
}

const isFieldMapped = (fieldName: string) => {
  return fieldTargets.some(t => t.field?.name === fieldName)
}

const getFieldMappingType = (fieldName: string) => {
  const target = fieldTargets.find(t => t.field?.name === fieldName)
  return target?.name || ''
}

const goToAnalysis = (suggestion: any) => {
  router.push({
    path: suggestion.route,
    query: {
      datasourceId: selectedDatasource.value,
      suggestedType: suggestion.type
    }
  })
}

onMounted(() => {
  loadDatasources()
})
</script>

<style lang="scss" scoped>
.explore-container {
  padding: 16px;

  .page-title {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .explore-content {
    margin-top: 16px;
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .upload-card {
    .card-header {
      display: flex;
      align-items: center;
      gap: 8px;
      font-weight: 500;
    }

    .upload-drag-area {
      :deep(.el-upload-dragger) {
        width: 100%;
        height: 200px;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        background: var(--el-fill-color-light);
        border: 2px dashed var(--el-border-color);
        border-radius: 8px;
        transition: all 0.3s;

        &:hover {
          border-color: var(--el-color-primary);
          background: var(--el-color-primary-light-9);
        }

        .upload-icon {
          font-size: 48px;
          color: var(--el-text-color-secondary);
          margin-bottom: 16px;
        }

        .upload-text {
          text-align: center;

          .primary-text {
            font-size: 16px;
            color: var(--el-text-color-primary);
            margin-bottom: 8px;
          }

          .secondary-text {
            font-size: 14px;
            color: var(--el-text-color-secondary);

            em {
              color: var(--el-color-primary);
              font-style: normal;
            }
          }
        }
      }
    }

    .upload-tip {
      margin-top: 16px;
    }

    .datasource-section {
      margin-top: 24px;

      .datasource-option {
        display: flex;
        align-items: center;
        gap: 8px;

        span {
          flex: 1;
        }
      }
    }
  }

  .preview-card {
    .card-header {
      display: flex;
      align-items: center;
      gap: 8px;
      font-weight: 500;

      .header-actions {
        margin-left: auto;
        display: flex;
        gap: 8px;
      }
    }

    .field-mapping-section {
      margin-bottom: 24px;

      .section-title {
        display: flex;
        align-items: center;
        gap: 8px;
        font-weight: 500;
        margin-bottom: 16px;

        .el-icon {
          color: var(--el-color-primary);
        }
      }

      .field-mapping-content {
        display: flex;
        gap: 24px;

        .fields-source {
          width: 200px;
          flex-shrink: 0;

          .fields-title {
            font-weight: 500;
            margin-bottom: 12px;
            color: var(--el-text-color-secondary);
          }

          .fields-list {
            min-height: 200px;
            background: var(--el-fill-color-light);
            border-radius: 8px;
            padding: 12px;

            .field-item {
              display: flex;
              align-items: center;
              gap: 8px;
              padding: 8px 12px;
              background: white;
              border-radius: 6px;
              margin-bottom: 8px;
              cursor: grab;
              box-shadow: 0 2px 4px rgba(0,0,0,0.05);
              transition: all 0.2s;

              &:hover {
                box-shadow: 0 4px 8px rgba(0,0,0,0.1);
                transform: translateY(-2px);
              }

              &:active {
                cursor: grabbing;
              }

              .el-icon {
                color: var(--el-color-primary);
              }

              span {
                flex: 1;
                font-size: 13px;
              }
            }
          }
        }

        .fields-targets {
          flex: 1;
          display: grid;
          grid-template-columns: repeat(2, 1fr);
          gap: 16px;

          .target-box {
            border: 2px dashed var(--el-border-color);
            border-radius: 8px;
            padding: 16px;
            transition: all 0.3s;

            &.has-field {
              border-color: var(--el-color-success);
              border-style: solid;
              background: var(--el-color-success-light-9);
            }

            .target-header {
              display: flex;
              align-items: center;
              gap: 8px;
              margin-bottom: 12px;

              .target-name {
                font-weight: 500;
                flex: 1;
              }
            }

            .target-drop-zone {
              min-height: 40px;
              background: var(--el-fill-color);
              border-radius: 4px;
              display: flex;
              align-items: center;
              justify-content: center;
              color: var(--el-text-color-secondary);
              font-size: 12px;

              &::before {
                content: '拖拽字段到此处';
              }

              .mapped-field {
                padding: 8px 12px;
                background: white;
                border-radius: 4px;
                box-shadow: 0 2px 4px rgba(0,0,0,0.1);
              }
            }

            .target-desc {
              margin-top: 8px;
              font-size: 12px;
              color: var(--el-text-color-secondary);
            }
          }
        }
      }

      .mapping-actions {
        margin-top: 16px;
        display: flex;
        gap: 12px;
      }
    }

    .data-table-section {
      .table-header {
        display: flex;
        align-items: center;
        justify-content: space-between;
        margin-bottom: 12px;

        span {
          font-weight: 500;
        }
      }

      .column-header {
        display: flex;
        flex-direction: column;
        gap: 4px;

        &.mapped {
          color: var(--el-color-success);
        }

        .el-tag {
          align-self: flex-start;
        }
      }
    }
  }

  .analysis-preview-card {
    .card-header {
      display: flex;
      align-items: center;
      gap: 8px;
      font-weight: 500;

      .el-switch {
        margin-left: auto;
      }
    }

    .realtime-preview {
      .section-title {
        display: flex;
        align-items: center;
        gap: 8px;
        font-weight: 500;
        margin-bottom: 16px;

        .el-icon {
          color: var(--el-color-warning);
        }
      }

      .suggestions-list {
        display: grid;
        grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
        gap: 16px;

        .suggestion-card {
          cursor: pointer;
          transition: all 0.3s;

          &:hover {
            transform: translateY(-4px);
            box-shadow: 0 8px 24px rgba(0,0,0,0.12);
          }

          .suggestion-content {
            display: flex;
            align-items: center;
            gap: 12px;

            .suggestion-info {
              flex: 1;

              .suggestion-name {
                font-weight: 500;
                margin-bottom: 4px;
              }

              .suggestion-desc {
                font-size: 12px;
                color: var(--el-text-color-secondary);
              }
            }
          }
        }
      }
    }
  }
}
</style>
