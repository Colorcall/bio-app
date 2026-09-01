<template>
  <div class="report-list">
    <el-card>
      <template #header>
        <div class="header">
          <div class="header-left">
            <span class="title">分析报告</span>
            <el-tag type="info" size="small">AI生成的专业分析报告</el-tag>
          </div>
          <div class="header-right">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索报告..."
              style="width: 200px"
              clearable
              @clear="loadReports"
              @keyup.enter="loadReports"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            <el-button type="primary" @click="$router.push('/bio-ai/report/generate')">
              <el-icon><Plus /></el-icon>
              生成报告
            </el-button>
          </div>
        </div>
      </template>

      <!-- 空状态 -->
      <el-empty v-if="!loading && reports.length === 0" description="暂无分析报告">
        <el-button type="primary" @click="$router.push('/bio-ai/report/generate')">
          立即生成
        </el-button>
      </el-empty>

      <el-table v-else :data="reports" v-loading="loading">
        <el-table-column label="报告信息" min-width="280">
          <template #default="{ row }">
            <div class="report-info">
              <el-icon class="report-icon" :size="32"><Document /></el-icon>
              <div class="report-detail">
                <div class="report-title">{{ row.title }}</div>
                <div class="report-meta">
                  <el-tag size="small" type="info">{{ getAnalysisTypeText(row.analysis_type) }}</el-tag>
                  <span class="report-date">{{ formatDate(row.created_at) }}</span>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="格式" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="getFormatType(row.output_format)">
              {{ (row.output_format || 'HTML').toUpperCase() }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              <el-icon v-if="row.status === 'generating'" class="is-loading"><Loading /></el-icon>
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" align="center">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              :disabled="row.status !== 'completed'"
              @click="viewReport(row)"
            >
              <el-icon><View /></el-icon>
              查看
            </el-button>
            <el-button
              link
              type="warning"
              :disabled="row.status !== 'completed'"
              @click="editReport(row)"
            >
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button
              link
              type="info"
              :disabled="row.status !== 'completed'"
              @click="compareReport(row)"
            >
              <el-icon><DArrowRight /></el-icon>
              对比
            </el-button>
            <el-button link type="danger" @click="deleteReport(row.id)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div v-if="total > pageSize" class="pagination">
        <el-pagination
          v-model:current-page="currentPage"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next"
          @current-change="loadReports"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Plus, Search, Document, View, Delete, Loading, Edit, DArrowRight } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { ReportVO } from '@/api/bio-ai/types'
import { ReportApi } from '@/api/bio-ai'

defineOptions({ name: 'BioAiReportList' })

const router = useRouter()

const loading = ref(false)
const reports = ref<ReportVO[]>([])
const searchKeyword = ref('')
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const getAnalysisTypeText = (type: string) => {
  const map: Record<string, string> = {
    species_distribution: '物种分布',
    biodiversity_index: '生物多样性指数',
    conservation_status: '保护状态',
    habitat_assessment: '栖息地评估',
    threat_analysis: '威胁分析',
    custom: '自定义'
  }
  return map[type] || type
}

const getStatusType = (status: string) => {
  const map: Record<string, string> = {
    pending: 'info', generating: 'warning', completed: 'success', failed: 'danger'
  }
  return map[status] || 'info'
}

const getStatusText = (status: string) => {
  const map: Record<string, string> = {
    pending: '等待中', generating: '生成中', completed: '已完成', failed: '失败'
  }
  return map[status] || status
}

const getFormatType = (format: string) => {
  const map: Record<string, string> = {
    html: 'primary', pdf: 'danger', markdown: 'success'
  }
  return map[format] || 'info'
}

const formatDate = (dateStr: string) => new Date(dateStr).toLocaleString('zh-CN')

const loadReports = async () => {
  loading.value = true
  try {
    const res: any = await ReportApi.getReportList()
    // Axios interceptor unwraps code=0: res may be array directly or {list:[]}
    let list: ReportVO[] = []
    if (Array.isArray(res)) {
      list = res
    } else if (res?.list) {
      list = res.list
    } else if (res?.data?.list) {
      list = res.data.list
    } else if (Array.isArray(res?.data)) {
      list = res.data
    }
    if (searchKeyword.value) {
      list = list.filter(r => r.title.includes(searchKeyword.value))
    }
    reports.value = list
    total.value = list.length
  } catch (error) {
    console.error('加载报告失败:', error)
  } finally {
    loading.value = false
  }
}

const viewReport = async (report: ReportVO) => {
  // 使用新的查看器路由
  router.push(`/bio-ai/report/view/${report.id}`)
}

const editReport = async (report: ReportVO) => {
  // 使用新的编辑器路由
  router.push(`/bio-ai/report/edit/${report.id}`)
}

const compareReport = async (report: ReportVO) => {
  // 使用新的对比路由
  router.push(`/bio-ai/report/diff/${report.id}`)
}

const deleteReport = async (id: string) => {
  try {
    await ElMessageBox.confirm('确定删除该报告吗？', '确认', { type: 'warning' })
    await ReportApi.deleteReport(id)
    ElMessage.success('删除成功')
    loadReports()
  } catch (error: any) {
    if (error !== 'cancel') ElMessage.error('删除失败')
  }
}

onMounted(() => {
  loadReports()
})
</script>

<style lang="scss" scoped>
.report-list {
  padding: 16px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-left {
      display: flex;
      align-items: center;
      gap: 12px;

      .title {
        font-weight: 500;
        font-size: 16px;
      }
    }

    .header-right {
      display: flex;
      align-items: center;
      gap: 12px;
    }
  }

  .report-info {
    display: flex;
    align-items: center;
    gap: 12px;

    .report-icon {
      color: var(--el-color-primary);
    }

    .report-detail {
      .report-title {
        font-weight: 500;
        margin-bottom: 4px;
      }

      .report-meta {
        display: flex;
        align-items: center;
        gap: 8px;

        .report-date {
          font-size: 12px;
          color: var(--el-text-color-secondary);
        }
      }
    }
  }

  .pagination {
    margin-top: 16px;
    display: flex;
    justify-content: flex-end;
  }

}
</style>
