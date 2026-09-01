<template>
  <div class="wiki-container">
    <!-- Page Header -->
    <el-card class="header-card" shadow="never">
      <div class="page-header">
        <div class="header-title-group">
          <el-icon :size="22" style="color: var(--el-color-primary)"><Collection /></el-icon>
          <div>
            <h2 class="page-title">Wiki 知识百科</h2>
            <p class="page-subtitle">管理和检索生物多样性知识库页面</p>
          </div>
        </div>
        <div class="header-actions">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索Wiki页面..."
            clearable
            style="width: 220px"
            @input="handleSearch"
          >
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-select v-model="filterCategory" placeholder="全部分类" clearable style="width: 120px" @change="loadPages">
            <el-option label="全部分类" value="" />
            <el-option label="物种" value="species" />
            <el-option label="栖息地" value="habitat" />
            <el-option label="概念" value="concept" />
            <el-option label="分析" value="analysis" />
            <el-option label="报告" value="report" />
          </el-select>
          <el-select v-model="filterStatus" placeholder="全部状态" clearable style="width: 110px" @change="loadPages">
            <el-option label="全部状态" value="" />
            <el-option label="已发布" value="published" />
            <el-option label="草稿" value="draft" />
            <el-option label="已归档" value="archived" />
          </el-select>
          <el-button :icon="Refresh" @click="loadPages(); loadStats()" />
          <el-button type="primary" :icon="Plus" @click="showIngestDialog = true">摄入来源</el-button>
        </div>
      </div>
    </el-card>

    <!-- Stats Cards -->
    <div class="stats-grid" v-if="stats">
      <el-card shadow="never" class="stat-card">
        <div class="stat-inner">
          <div class="stat-icon-wrap stat-blue">
            <el-icon :size="18"><Document /></el-icon>
          </div>
          <div>
            <div class="stat-value">{{ stats.total_pages }}</div>
            <div class="stat-label">总页面数</div>
          </div>
        </div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="stat-inner">
          <div class="stat-icon-wrap stat-green">
            <el-icon :size="18"><Select /></el-icon>
          </div>
          <div>
            <div class="stat-value" style="color: var(--el-color-success)">{{ stats.published_pages }}</div>
            <div class="stat-label">已发布</div>
          </div>
        </div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="stat-inner">
          <div class="stat-icon-wrap stat-warning">
            <el-icon :size="18"><Edit /></el-icon>
          </div>
          <div>
            <div class="stat-value" style="color: var(--el-color-warning)">{{ stats.draft_pages }}</div>
            <div class="stat-label">草稿</div>
          </div>
        </div>
      </el-card>
      <el-card shadow="never" class="stat-card">
        <div class="stat-inner">
          <div class="stat-icon-wrap stat-purple">
            <el-icon :size="18"><Link /></el-icon>
          </div>
          <div>
            <div class="stat-value" style="color: var(--el-color-primary)">{{ stats.total_links }}</div>
            <div class="stat-label">关联链接</div>
          </div>
        </div>
      </el-card>
    </div>

    <!-- Page Table -->
    <el-card shadow="never" class="table-card">
      <template #header>
        <div class="table-header">
          <span class="table-title">页面列表</span>
          <span class="table-count" v-if="pages.length">共 {{ pages.length }} 个页面</span>
        </div>
      </template>
      <el-table :data="pages" v-loading="loading" style="width: 100%">
        <el-table-column prop="title" label="页面标题" min-width="220">
          <template #default="{ row }">
            <el-link type="primary" @click="openDetail(row)" style="font-weight: 500">
              {{ row.title }}
            </el-link>
          </template>
        </el-table-column>
        <el-table-column prop="slug" label="路径" width="200">
          <template #default="{ row }">
            <el-tag size="small" type="info" class="slug-tag">
              /{{ row.slug }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="category" label="分类" width="100">
          <template #default="{ row }">
            <el-tag :type="categoryTagType(row.category)" size="small">{{ categoryLabel(row.category) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="tags" label="标签" width="140">
          <template #default="{ row }">
            <el-tag
              v-for="t in (row.tags || []).slice(0, 2)"
              :key="t"
              size="small"
              type="info"
              style="margin-right: 4px"
            >{{ t }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="source_type" label="来源" width="140">
          <template #default="{ row }">
            <div class="source-cell">
              <el-tag :type="sourceTagType(row.source_type)" size="small">{{ sourceLabel(row.source_type) }}</el-tag>
              <span v-if="row.source_id" class="source-id" :title="row.source_id">{{ truncate(row.source_id, 8) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="links" label="关联" width="90" align="center">
          <template #default="{ row }">
            <div class="links-cell">
              <el-tooltip content="出链 / 入链" placement="top">
                <span class="links-count">{{ row.outgoing_links || 0 }} / {{ row.incoming_links || 0 }}</span>
              </el-tooltip>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="updated_at" label="更新时间" width="150">
          <template #default="{ row }">
            <span style="font-size: 12px; color: var(--el-text-color-placeholder)">{{ row.updated_at }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row)">查看</el-button>
            <el-button link type="warning" size="small" @click="editPage(row)">编辑</el-button>
            <el-popconfirm title="确认删除此Wiki页面?" @confirm="deletePage(row.id)" width="200">
              <template #reference>
                <el-button link type="danger" size="small">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- Wiki Query Panel -->
    <el-card shadow="never" class="query-card">
      <template #header>
        <div class="query-header">
          <el-icon style="color: var(--el-color-primary)"><ChatLineRound /></el-icon>
          <span class="query-title">Wiki 智能问答</span>
          <span class="query-desc">基于知识库内容的语义搜索与智能回答</span>
        </div>
      </template>
      <div class="query-input-row">
        <el-input
          v-model="queryQuestion"
          placeholder="输入您的问题，Wiki将智能检索并回答..."
          @keyup.enter="runQuery"
        />
        <el-button type="primary" :loading="querying" @click="runQuery">
          {{ querying ? '检索中...' : '提问' }}
        </el-button>
      </div>
      <div v-if="queryResult" class="query-result">
        <div class="answer-block">
          <div class="answer-label">
            <el-icon style="color: var(--el-color-primary)"><ChatLineRound /></el-icon>
            AI 回答
          </div>
          <div class="answer-text">{{ queryResult.answer }}</div>
        </div>
        <div v-if="queryResult.sources?.length" class="result-section">
          <span class="result-label">来源页面</span>
          <div class="chips-row">
            <el-tag
              v-for="s in queryResult.sources"
              :key="s.id"
              type="primary"
              size="small"
              style="cursor: pointer"
              @click="openDetailById(s.id)"
            >{{ s.title }}</el-tag>
          </div>
        </div>
        <div v-if="queryResult.follow_ups?.length" class="result-section">
          <span class="result-label">相关问题</span>
          <div class="chips-row">
            <el-button
              v-for="(q, i) in queryResult.follow_ups"
              :key="i"
              link type="primary" size="small"
              @click="queryQuestion = q; runQuery()"
            >{{ q }}</el-button>
          </div>
        </div>
      </div>
    </el-card>

    <!-- Detail Drawer -->
    <el-drawer v-model="showDetail" :title="detailPage?.title" size="55%">
      <div v-if="detailPage" class="drawer-content">
        <div class="drawer-meta">
          <el-tag :type="categoryTagType(detailPage.category)">{{ categoryLabel(detailPage.category) }}</el-tag>
          <el-tag :type="statusTagType(detailPage.status)">{{ statusLabel(detailPage.status) }}</el-tag>
          <el-tag type="info" size="small">/{{ detailPage.slug }}</el-tag>
          <el-tag v-if="detailPage.source_type" :type="sourceTagType(detailPage.source_type)" size="small">
            {{ sourceLabel(detailPage.source_type) }}
          </el-tag>
        </div>
        <el-alert
          v-if="detailPage.summary"
          :title="detailPage.summary"
          type="info"
          :closable="false"
          show-icon
          style="margin-bottom: 16px"
        />
        <div class="drawer-body" v-html="renderMarkdown(detailPage.content)"></div>
        <div v-if="detailPage.tags?.length" class="drawer-tags">
          <el-tag v-for="t in detailPage.tags" :key="t" size="small" style="margin-right: 6px">{{ t }}</el-tag>
        </div>
        <!-- Related Pages Section -->
        <div v-if="detailPage.related_pages?.length" class="drawer-related">
          <div class="related-title">
            <el-icon><Link /></el-icon>
            关联页面 ({{ detailPage.related_pages.length }})
          </div>
          <div class="related-list">
            <el-tag
              v-for="p in detailPage.related_pages"
              :key="p.id"
              type="primary"
              size="small"
              style="cursor: pointer; margin-right: 6px; margin-bottom: 6px;"
              @click="openDetailById(p.id)"
            >
              {{ p.title }}
            </el-tag>
          </div>
        </div>
      </div>
    </el-drawer>

    <!-- Edit Dialog -->
    <el-dialog v-model="showEdit" title="编辑 Wiki 页面" width="680px" :close-on-click-modal="false">
      <el-form :model="editForm" label-width="72px">
        <el-form-item label="标题">
          <el-input v-model="editForm.title" placeholder="请输入页面标题" />
        </el-form-item>
        <el-form-item label="摘要">
          <el-input v-model="editForm.summary" type="textarea" :rows="2" placeholder="简短描述页面核心内容" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="editForm.content" type="textarea" :rows="14" placeholder="支持 Markdown 格式" />
        </el-form-item>
        <div class="form-row">
          <el-form-item label="分类" class="form-row-item">
            <el-select v-model="editForm.category" style="width: 100%">
              <el-option label="物种" value="species" />
              <el-option label="栖息地" value="habitat" />
              <el-option label="概念" value="concept" />
              <el-option label="分析" value="analysis" />
              <el-option label="报告" value="report" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态" class="form-row-item">
            <el-select v-model="editForm.status" style="width: 100%">
              <el-option label="草稿" value="draft" />
              <el-option label="已发布" value="published" />
              <el-option label="已归档" value="archived" />
            </el-select>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="showEdit = false">取消</el-button>
        <el-button type="primary" @click="saveEdit" :loading="saving">保存更改</el-button>
      </template>
    </el-dialog>

    <!-- Ingest Dialog -->
    <el-dialog v-model="showIngestDialog" title="从来源摄入 Wiki" width="540px" :close-on-click-modal="false">
      <el-alert
        title="AI 将自动解析来源内容，生成结构化 Wiki 页面"
        type="info"
        :closable="false"
        show-icon
        style="margin-bottom: 20px"
      />
      <el-form :model="ingestForm" label-width="96px">
        <el-form-item label="来源类型">
          <el-select v-model="ingestForm.source_type" style="width: 100%" @change="onSourceTypeChange">
            <el-option label="网页 URL" value="url" />
            <el-option label="文件上传" value="file" />
            <el-option label="知识库文档" value="document" />
            <el-option label="分析结果" value="analysis" />
            <el-option label="手动输入" value="manual" />
          </el-select>
        </el-form-item>
        <!-- File: upload -->
        <el-form-item v-if="ingestForm.source_type === 'file'" label="上传文件">
          <el-upload
            ref="fileUploadRef"
            v-model:file-list="fileList"
            action="#"
            :auto-upload="false"
            :limit="1"
            :on-exceed="handleFileExceed"
            :before-upload="beforeFileUpload"
            drag
            style="width: 100%"
          >
            <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
            <div class="el-upload__text">
              拖拽文件到此处或 <em>点击上传</em>
            </div>
            <template #tip>
              <div class="el-upload__tip">
                支持 PDF, Word (.doc/.docx), Markdown (.md) 文件，最大 50MB
              </div>
            </template>
          </el-upload>
        </el-form-item>
        <!-- URL: plain textarea -->
        <el-form-item v-if="ingestForm.source_type === 'url'" label="网页 URL">
          <el-input v-model="ingestForm.source_id" type="textarea" :rows="2" placeholder="https://zh.wikipedia.org/wiki/大熊猫" />
        </el-form-item>
        <!-- Document: pick KB then document -->
        <template v-if="ingestForm.source_type === 'document'">
          <el-form-item label="知识库">
            <el-select
              v-model="selectedKbId"
              placeholder="选择知识库"
              style="width: 100%"
              :loading="loadingDropdown && !selectedKbId"
              @change="onKbChange"
            >
              <el-option v-for="kb in kbList" :key="kb.id" :label="kb.name" :value="kb.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="选择文档">
            <el-select
              v-model="ingestForm.source_id"
              placeholder="请先选择知识库"
              style="width: 100%"
              :loading="loadingDropdown && !!selectedKbId"
              :disabled="!selectedKbId || loadingDropdown"
              filterable
            >
              <el-option v-for="doc in docList" :key="doc.id" :label="doc.title || doc.id" :value="doc.id" />
            </el-select>
          </el-form-item>
        </template>
        <!-- Analysis: pick from list -->
        <el-form-item v-if="ingestForm.source_type === 'analysis'" label="分析结果">
          <el-select
            v-model="ingestForm.source_id"
            placeholder="选择分析结果"
            style="width: 100%"
            :loading="loadingDropdown"
            filterable
          >
            <el-option
              v-for="ar in analysisList"
              :key="ar.id"
              :value="ar.id"
              :label="ar.title || ar.analysis_type || ar.id"
            >
              <div style="display:flex;justify-content:space-between;align-items:center">
                <span>{{ ar.title || ar.analysis_type || ar.id }}</span>
                <el-tag v-if="ar.analysis_type" size="small" type="info" style="margin-left:8px">{{ ar.analysis_type }}</el-tag>
              </div>
            </el-option>
          </el-select>
        </el-form-item>
        <!-- Manual: plain input -->
        <el-form-item v-if="ingestForm.source_type === 'manual'" label="页面标题">
          <el-input v-model="ingestForm.source_id" placeholder="请输入 Wiki 页面标题" />
        </el-form-item>
        <el-form-item label="页面标题">
          <el-input v-model="ingestForm.title" placeholder="自定义标题（不填则自动生成）" clearable />
        </el-form-item>
        <el-form-item v-if="ingestForm.source_type === 'manual'" label="内容">
          <el-input v-model="ingestForm.manual_content" type="textarea" :rows="6" placeholder="输入要创建 Wiki 页面的内容..." />
        </el-form-item>
        <el-form-item label="最大页面数">
          <el-input-number v-model="ingestForm.max_pages" :min="1" :max="20" />
          <span class="form-hint">LLM 将内容分割为最多多少个 Wiki 页面</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showIngestDialog = false">取消</el-button>
        <el-button type="primary" @click="doIngest" :loading="ingesting">
          {{ ingesting ? '摄入中...' : '开始摄入' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import {
  Collection, Document, Select, Edit, Link,
  Refresh, Plus, Search, ChatLineRound, UploadFilled,
} from '@element-plus/icons-vue'
import bioAiRequest from '@/api/bio-ai/request'
import {
  getWikiPages,
  getWikiPage,
  updateWikiPage,
  deleteWikiPage as deleteWikiPageApi,
  queryWiki,
  ingestWikiSourceAsync,
  getWikiStats,
  getAnalysisResultsForIngest,
  type WikiPageSummary,
  type WikiPageDetail,
  type WikiQueryResponse,
  type WikiStatsResponse,
} from '@/api/bio-ai/wiki'
import { getKnowledgeBaseList, getDocumentList } from '@/api/bio-ai/knowledge'

// State
const loading = ref(false)
const pages = ref<WikiPageSummary[]>([])
const stats = ref<WikiStatsResponse | null>(null)
const searchKeyword = ref('')
const filterCategory = ref('')
const filterStatus = ref('')

// Detail
const showDetail = ref(false)
const detailPage = ref<WikiPageDetail | null>(null)

// Edit
const showEdit = ref(false)
const saving = ref(false)
const editPageId = ref<number | null>(null)
const editForm = ref({
  title: '',
  content: '',
  summary: '',
  category: '',
  status: '',
})

// Query
const queryQuestion = ref('')
const querying = ref(false)
const queryResult = ref<WikiQueryResponse | null>(null)

// Ingest
const showIngestDialog = ref(false)
const ingesting = ref(false)
const ingestForm = ref({
  source_id: '',
  source_type: 'url',
  max_pages: 5,
  title: '',
})

// File upload
const fileList = ref<any[]>([])
const fileUploadRef = ref<any>(null)

// Ingest dropdown options
const kbList = ref<Array<{ id: string; name: string }>>([]
)
const selectedKbId = ref('')
const docList = ref<Array<{ id: string; filename?: string; title?: string; name?: string }>>([]
)
const analysisList = ref<Array<{ id: string; title?: string; analysis_type?: string; created_at?: string }>>([]
)
const loadingDropdown = ref(false)

const sourceIdLabel = computed(() => {
  const map: Record<string, string> = {
    url: '网页 URL',
    file: '上传文件',
    document: '知识库文档',
    analysis: '分析结果',
    manual: '页面标题',
  }
  return map[ingestForm.value.source_type] || '来源'
})

const sourceIdPlaceholder = computed(() => {
  const map: Record<string, string> = {
    url: 'https://zh.wikipedia.org/wiki/大熊猫',
    file: '请上传文件',
    document: '请选择文档',
    analysis: '请选择分析结果',
    manual: '请输入 Wiki 页面标题',
  }
  return map[ingestForm.value.source_type] || '请输入来源 ID'
})

// File upload handlers
const handleFileExceed = () => {
  ElMessage.warning('只能上传一个文件，请删除已上传的文件后再上传')
}

const beforeFileUpload = (file: File) => {
  const allowedTypes = [
    'application/pdf',
    'application/msword',
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    'text/markdown',
    'text/plain',
  ]
  const allowedExt = ['.pdf', '.doc', '.docx', '.md', '.txt']
  const ext = file.name.slice(file.name.lastIndexOf('.')).toLowerCase()

  if (!allowedTypes.includes(file.type) && !allowedExt.includes(ext)) {
    ElMessage.error('仅支持 PDF, Word (.doc/.docx), Markdown (.md) 文件')
    return false
  }
  if (file.size > 50 * 1024 * 1024) {
    ElMessage.error('文件大小不能超过 50MB')
    return false
  }
  return true
}

const onSourceTypeChange = async () => {
  ingestForm.value.source_id = ''
  ingestForm.value.title = ''
  selectedKbId.value = ''
  docList.value = []
  fileList.value = []
  if (fileUploadRef.value) {
    fileUploadRef.value.clearFiles()
  }
  if (ingestForm.value.source_type === 'document') {
    loadingDropdown.value = true
    try {
      const res = await getKnowledgeBaseList()
      if (res.code === 0) kbList.value = (res.data || []).map((kb: any) => ({ id: String(kb.id), name: kb.name || kb.id }))
    } catch (e: any) {
      console.error('Failed to load knowledge bases:', e)
    } finally {
      loadingDropdown.value = false
    }
  } else if (ingestForm.value.source_type === 'analysis') {
    loadingDropdown.value = true
    try {
      const res = await getAnalysisResultsForIngest()
      if (res.code === 0) analysisList.value = res.data || []
    } catch (e: any) {
      console.error('Failed to load analysis results:', e)
    } finally {
      loadingDropdown.value = false
    }
  }
}

const onKbChange = async (kbId: string) => {
  ingestForm.value.source_id = ''
  docList.value = []
  if (!kbId) return
  loadingDropdown.value = true
  try {
    const res = await getDocumentList(kbId)
    if (res.code === 0) docList.value = (res.data || []).map((d: any) => ({ id: String(d.id), title: d.filename || d.title || d.name || d.id }))
  } catch (e: any) {
    console.error('Failed to load documents:', e)
  } finally {
    loadingDropdown.value = false
  }
}

// ---- Methods ----

const loadPages = async () => {
  loading.value = true
  try {
    const res = await getWikiPages({
      keyword: searchKeyword.value || undefined,
      category: filterCategory.value || undefined,
      status: filterStatus.value || undefined,
    })
    if (res.code === 0) {
      pages.value = res.data || []
    } else {
      ElMessage.error('加载失败: ' + (res.msg || '未知错误'))
    }
  } catch (e: any) {
    ElMessage.error('加载页面失败: ' + (e.message || e))
  } finally {
    loading.value = false
  }
}

const loadStats = async () => {
  try {
    const res = await getWikiStats()
    if (res.code === 0) {
      stats.value = res.data
    }
  } catch {
    // silent
  }
}

let searchTimer: any = null
const handleSearch = () => {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(() => loadPages(), 300)
}

const openDetail = async (row: WikiPageSummary) => {
  try {
    const res = await getWikiPage(row.id)
    if (res.code === 0) {
      detailPage.value = res.data
      showDetail.value = true
    }
  } catch {
    ElMessage.error('获取详情失败')
  }
}

const openDetailById = async (id: number) => {
  try {
    const res = await getWikiPage(id)
    if (res.code === 0) {
      detailPage.value = res.data
      showDetail.value = true
    }
  } catch {
    ElMessage.error('获取详情失败')
  }
}

const editPage = async (row: WikiPageSummary) => {
  try {
    const res = await getWikiPage(row.id)
    if (res.code === 0 && res.data) {
      editPageId.value = row.id
      editForm.value = {
        title: res.data.title || '',
        content: res.data.content || '',
        summary: res.data.summary || '',
        category: res.data.category || '',
        status: res.data.status || 'draft',
      }
      showEdit.value = true
    }
  } catch {
    ElMessage.error('加载页面数据失败')
  }
}

const saveEdit = async () => {
  if (!editPageId.value) return
  saving.value = true
  try {
    const res = await updateWikiPage(editPageId.value, editForm.value)
    if (res.code === 0) {
      ElMessage.success('保存成功')
      showEdit.value = false
      loadPages()
    } else {
      ElMessage.error(res.msg || '保存失败')
    }
  } catch (e: any) {
    ElMessage.error('保存失败: ' + (e.message || e))
  } finally {
    saving.value = false
  }
}

const deletePage = async (id: number) => {
  try {
    const res = await deleteWikiPageApi(id)
    if (res.code === 0) {
      ElMessage.success('删除成功')
      loadPages()
      loadStats()
    }
  } catch {
    ElMessage.error('删除失败')
  }
}

const runQuery = async () => {
  if (!queryQuestion.value.trim()) return
  querying.value = true
  queryResult.value = null
  try {
    const res = await queryWiki({ question: queryQuestion.value })
    if (res.code === 0) {
      queryResult.value = res.data
    } else {
      ElMessage.error(res.msg || '查询失败')
    }
  } catch (e: any) {
    ElMessage.error('查询失败: ' + (e.message || e))
  } finally {
    querying.value = false
  }
}

const doIngest = async () => {
  if (ingestForm.value.source_type === 'manual') {
    ElMessage.warning('手动输入请使用「编辑」功能直接创建页面')
    showIngestDialog.value = false
    return
  }

  // Handle file upload
  if (ingestForm.value.source_type === 'file') {
    if (fileList.value.length === 0) {
      ElMessage.warning('请先上传文件')
      return
    }
    const file = fileList.value[0].raw
    if (!file) {
      ElMessage.warning('文件数据无效')
      return
    }

    ingesting.value = true
    try {
      const formData = new FormData()
      formData.append('file', file)
      if (ingestForm.value.title) {
        formData.append('title', ingestForm.value.title)
      }
      formData.append('max_pages', String(ingestForm.value.max_pages || 5))

      const res = await bioAiRequest.post('/ai-api/v1/wiki/ingest/file', formData, {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      })
      if (res.code !== 0 || !res.data) {
        ElMessage.error(res.msg || '文件上传失败')
        return
      }
      const jobId = res.data.job_id
      if (!jobId) {
        ElMessage.error('未能获取任务 ID')
        return
      }
      ElMessage.info('文件已上传，正在生成 Wiki 页面，请稍候...')
      showIngestDialog.value = false
      fileList.value = []
      await pollJobStatus(jobId)
    } catch (e: any) {
      ElMessage.error('文件上传失败: ' + (e.message || e))
    } finally {
      ingesting.value = false
    }
    return
  }

  // Handle other source types
  if (!ingestForm.value.source_id) {
    ElMessage.warning(`请输入${sourceIdLabel.value}`)
    return
  }
  if (ingestForm.value.source_type === 'url') {
    const url = ingestForm.value.source_id.trim()
    if (!url.startsWith('http://') && !url.startsWith('https://')) {
      ElMessage.warning('请输入有效的网页 URL (以 http:// 或 https:// 开头)')
      return
    }
  }
  ingesting.value = true
  try {
    const res = await ingestWikiSourceAsync(ingestForm.value)
    if (res.code !== 0 || !res.data) {
      ElMessage.error(res.msg || '摄入任务提交失败')
      return
    }
    const jobId = res.data.job_id
    if (!jobId) {
      ElMessage.error('未能获取任务 ID')
      return
    }
    ElMessage.info('任务已提交，正在生成 Wiki 页面，请稍候...')
    showIngestDialog.value = false
    await pollJobStatus(jobId)
  } catch (e: any) {
    ElMessage.error('摄入失败: ' + (e.message || e))
  } finally {
    ingesting.value = false
  }
}

const pollJobStatus = async (jobId: string) => {
  const maxAttempts = 60
  let attempts = 0
  const poll = async (): Promise<void> => {
    attempts++
    try {
      const res = await bioAiRequest.get(`/ai-api/v1/jobs/${jobId}`)
      if (res.code === 0 && res.data) {
        const { status, result, error } = res.data
        if (status === 'success' || status === 'completed') {
          const pagesCreated = result?.pages_created || 0
          const pagesUpdated = result?.pages_updated || 0
          if (pagesCreated > 0 || pagesUpdated > 0) {
            ElMessage.success(`摄入成功: 创建 ${pagesCreated} 个页面, 更新 ${pagesUpdated} 个页面`)
          } else {
            ElMessage.warning(result?.message || '任务完成但未生成页面')
          }
          loadPages()
          loadStats()
          return
        } else if (status === 'failed' || status === 'error') {
          ElMessage.error('摄入失败: ' + (error || result?.message || '未知错误'))
          return
        } else if (status === 'canceled') {
          ElMessage.warning('任务已被取消')
          return
        }
        if (attempts < maxAttempts) {
          setTimeout(poll, 3000)
        } else {
          ElMessage.warning('任务处理时间过长，请稍后手动刷新页面查看结果')
          loadPages()
          loadStats()
        }
      }
    } catch (e: any) {
      console.error('Poll job status failed:', e)
      if (attempts < maxAttempts) setTimeout(poll, 3000)
    }
  }
  setTimeout(poll, 2000)
}

// HTML escape utility to prevent XSS
const escapeHtml = (text: string): string => {
  const div = document.createElement('div')
  div.textContent = text
  return div.innerHTML
}

// Markdown renderer with XSS protection
const renderMarkdown = (md: string): string => {
  if (!md) return ''
  // First escape HTML, then apply markdown formatting
  return md
    .replace(/^### (.+)$/gm, (_, text) => `<h4>${escapeHtml(text)}</h4>`)
    .replace(/^## (.+)$/gm, (_, text) => `<h3>${escapeHtml(text)}</h3>`)
    .replace(/^# (.+)$/gm, (_, text) => `<h2>${escapeHtml(text)}</h2>`)
    .replace(/^\- (.+)$/gm, (_, text) => `<li>${escapeHtml(text)}</li>`)
    .replace(/\*\*(.+?)\*\*/g, (_, text) => `<strong>${escapeHtml(text)}</strong>`)
    .replace(/\n/g, '<br/>')
}

// Label & tag type helpers
const categoryLabel = (cat: string) => {
  const map: Record<string, string> = {
    species: '物种', habitat: '栖息地', concept: '概念', analysis: '分析', report: '报告',
  }
  return map[cat] || cat
}

const categoryTagType = (cat: string): '' | 'success' | 'warning' | 'info' | 'danger' => {
  const map: Record<string, '' | 'success' | 'warning' | 'info' | 'danger'> = {
    species: 'success', habitat: 'warning', concept: 'info', analysis: 'danger', report: '',
  }
  return map[cat] || 'info'
}

const statusLabel = (s: string) => {
  const map: Record<string, string> = { published: '已发布', draft: '草稿', archived: '已归档' }
  return map[s] || s
}

const statusTagType = (s: string): '' | 'success' | 'warning' | 'info' | 'danger' => {
  const map: Record<string, '' | 'success' | 'warning' | 'info' | 'danger'> = {
    published: 'success', draft: 'warning', archived: 'info',
  }
  return map[s] || 'info'
}

const sourceLabel = (s: string | null) => {
  const map: Record<string, string> = {
    url: '网页', document: '文档', analysis: '分析', manual: '手动', url_ingest: 'URL',
  }
  return map[s || ''] || (s || '未知')
}

const sourceTagType = (s: string | null): '' | 'success' | 'warning' | 'info' | 'danger' => {
  const map: Record<string, '' | 'success' | 'warning' | 'info' | 'danger'> = {
    url: 'info', document: 'success', analysis: 'warning', manual: '', url_ingest: 'info',
  }
  return map[s || ''] || 'info'
}

const truncate = (s: string | null, len: number) => {
  if (!s) return ''
  return s.length > len ? s.slice(0, len) + '…' : s
}

// Lifecycle
onMounted(() => {
  loadPages()
  loadStats()
})
</script>

<style scoped>
.wiki-container {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* Header card */
.header-card {
  margin-bottom: 0;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.header-title-group {
  display: flex;
  align-items: center;
  gap: 12px;
}

.page-title {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: var(--el-text-color-primary);
  line-height: 1.3;
}

.page-subtitle {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

/* Stats grid */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  margin-bottom: 0;
}

.stat-card {
  margin-bottom: 0;
}

.stat-inner {
  display: flex;
  align-items: center;
  gap: 14px;
}

.stat-icon-wrap {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stat-blue   { background: var(--el-color-primary-light-9); color: var(--el-color-primary); }
.stat-green  { background: var(--el-color-success-light-9); color: var(--el-color-success); }
.stat-warning{ background: var(--el-color-warning-light-9); color: var(--el-color-warning); }
.stat-purple { background: var(--el-color-primary-light-9); color: var(--el-color-primary); }

.stat-value {
  font-size: 26px;
  font-weight: 700;
  color: var(--el-text-color-primary);
  line-height: 1;
}

.stat-label {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-top: 4px;
}

/* Table card */
.table-card {
  margin-bottom: 0;
}

.table-header {
  display: flex;
  align-items: center;
  gap: 10px;
}

.table-title {
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.table-count {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.slug-tag {
  font-family: 'SFMono-Regular', Consolas, monospace;
  font-size: 11px;
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.source-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  align-items: flex-start;
}

.source-id {
  font-size: 10px;
  color: var(--el-text-color-placeholder);
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.links-cell {
  font-size: 12px;
}

.links-count {
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
  padding: 2px 8px;
  border-radius: 10px;
  font-weight: 500;
  cursor: help;
}

/* Query card */
.query-card {
  margin-bottom: 0;
}

.query-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.query-title {
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.query-desc {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-left: 4px;
}

.query-input-row {
  display: flex;
  gap: 8px;
}

/* Query result */
.query-result {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--el-border-color-lighter);
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.answer-block {
  background: var(--el-color-primary-light-9);
  border: 1px solid var(--el-color-primary-light-7);
  border-radius: 8px;
  padding: 14px 16px;
}

.answer-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  font-weight: 600;
  color: var(--el-color-primary);
  text-transform: uppercase;
  letter-spacing: 0.5px;
  margin-bottom: 8px;
}

.answer-text {
  font-size: 14px;
  line-height: 1.8;
  color: var(--el-text-color-primary);
  white-space: pre-wrap;
}

.result-section {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.result-label {
  font-size: 11px;
  font-weight: 600;
  color: var(--el-text-color-placeholder);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.chips-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

/* Detail drawer */
.drawer-content {
  padding: 4px 0 20px;
}

.drawer-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.drawer-body {
  font-size: 14px;
  line-height: 1.8;
  color: var(--el-text-color-regular);
}

.drawer-tags {
  margin-top: 16px;
}

.drawer-related {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid var(--el-border-color-lighter);
}

.related-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-secondary);
  margin-bottom: 10px;
}

.related-list {
  display: flex;
  flex-wrap: wrap;
}

.drawer-body :deep(h2) { font-size: 18px; font-weight: 700; color: var(--el-text-color-primary); margin: 20px 0 8px; }
.drawer-body :deep(h3) { font-size: 16px; font-weight: 600; color: var(--el-text-color-primary); margin: 16px 0 6px; }
.drawer-body :deep(h4) { font-size: 14px; font-weight: 600; color: var(--el-text-color-primary); margin: 12px 0 4px; }
.drawer-body :deep(li) { margin-left: 20px; margin-bottom: 4px; }
.drawer-body :deep(strong) { color: var(--el-text-color-primary); font-weight: 600; }

/* Form helpers */
.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}

.form-hint {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  margin-left: 10px;
}
</style>
