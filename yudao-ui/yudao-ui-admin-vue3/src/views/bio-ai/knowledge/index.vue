<template>
  <div class="knowledge-list">
    <el-card>
      <template #header>
        <div class="header">
          <span>知识库管理</span>
          <el-button type="primary" @click="showCreateDialog = true">
            <el-icon><Plus /></el-icon>
            创建知识库
          </el-button>
        </div>
      </template>

      <!-- 搜索 -->
      <div class="search-bar">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索知识库..."
          clearable
          style="width: 300px"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button @click="loadKnowledgeBases">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
      </div>

      <!-- 知识库卡片列表 -->
      <div class="kb-grid" v-loading="loading">
        <div
          v-for="kb in filteredKnowledgeBases"
          :key="kb.id"
          class="kb-card"
        >
          <div class="kb-header">
            <el-icon :size="24" :color="'var(--el-color-primary)'"><Collection /></el-icon>
            <span class="kb-name">{{ kb.name }}</span>
            <el-tag :type="getStatusType(kb.status)" size="small">
              {{ getStatusText(kb.status) }}
            </el-tag>
          </div>
          <div class="kb-desc">{{ kb.description || '暂无描述' }}</div>
          <div class="kb-stats">
            <div class="stat-item">
              <el-icon><Document /></el-icon>
              <span>{{ kb.documentCount }} 文档</span>
            </div>
            <div class="stat-item">
              <el-icon><DataAnalysis /></el-icon>
              <span>{{ kb.vectorCount }} 向量</span>
            </div>
          </div>
          <div class="kb-time">
            更新时间: {{ formatDate(kb.updatedAt) }}
          </div>
          <div class="kb-actions">
            <el-button size="small" @click="goToDocuments(kb.id)">
              管理文档
            </el-button>
            <el-button size="small" @click="goToSearch(kb.id)">
              检索测试
            </el-button>
            <el-dropdown trigger="click">
              <el-button size="small">
                更多<el-icon class="el-icon--right"><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="editKnowledgeBase(kb)">编辑</el-dropdown-item>
                  <el-dropdown-item @click="deleteKnowledgeBase(kb.id)" style="color: var(--el-color-danger)">
                    删除
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>

        <!-- 创建卡片 -->
        <div class="kb-card create-card" @click="showCreateDialog = true">
          <el-icon :size="48" :color="'var(--el-text-color-placeholder)'"><Plus /></el-icon>
          <span>创建新知识库</span>
        </div>
      </div>
    </el-card>

    <!-- 创建/编辑对话框 -->
    <el-dialog
      v-model="showCreateDialog"
      :title="editingKb ? '编辑知识库' : '创建知识库'"
      width="500px"
    >
      <el-form :model="formData" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入知识库名称" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="formData.description"
            type="textarea"
            :rows="3"
            placeholder="请输入描述"
          />
        </el-form-item>
        <el-form-item label="嵌入模型" prop="embeddingModel">
          <el-select v-model="formData.embeddingModel" style="width: 100%">
            <el-option label="text-embedding-v3 (推荐)" value="text-embedding-v3" />
            <el-option label="text-embedding-ada-002" value="text-embedding-ada-002" />
          </el-select>
        </el-form-item>
        <el-form-item label="检索数量" prop="topK">
          <el-input-number v-model="formData.topK" :min="1" :max="20" />
        </el-form-item>
        <el-form-item label="相似度阈值" prop="scoreThreshold">
          <el-slider v-model="formData.scoreThreshold" :min="0" :max="1" :step="0.1" show-input />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting">
          {{ editingKb ? '保存' : '创建' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { Plus, Search, Refresh, Collection, Document, DataAnalysis, ArrowDown } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import type { KnowledgeBaseVO, KnowledgeBaseCreateRequest } from '@/api/bio-ai/types'
import { KnowledgeApi } from '@/api/bio-ai'

defineOptions({ name: 'BioAiKnowledgeList' })

const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const searchKeyword = ref('')
const knowledgeBases = ref<KnowledgeBaseVO[]>([])
const showCreateDialog = ref(false)
const editingKb = ref<KnowledgeBaseVO | null>(null)
const formRef = ref<FormInstance>()

const formData = reactive<KnowledgeBaseCreateRequest>({
  name: '',
  description: '',
  embeddingModel: 'text-embedding-v3',
  topK: 5,
  scoreThreshold: 0.5
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入知识库名称', trigger: 'blur' }]
}

const filteredKnowledgeBases = computed(() => {
  if (!searchKeyword.value) return knowledgeBases.value
  return knowledgeBases.value.filter(kb =>
    kb.name.toLowerCase().includes(searchKeyword.value.toLowerCase())
  )
})

const formatDate = (dateStr: string) => {
  return new Date(dateStr).toLocaleDateString('zh-CN')
}

const getStatusType = (status: string) => {
  const map: Record<string, string> = {
    ready: 'success',
    processing: 'warning',
    error: 'danger'
  }
  return map[status] || 'info'
}

const getStatusText = (status: string) => {
  const map: Record<string, string> = {
    ready: '已就绪',
    processing: '处理中',
    error: '错误'
  }
  return map[status] || status
}

const loadKnowledgeBases = async () => {
  loading.value = true
  try {
    const res = await KnowledgeApi.getKnowledgeBaseList()
    // axios/index.ts 已经解包了 res.data，所以直接使用
    // res 可能是 { code, data } 或直接是 data 数组
    if (Array.isArray(res)) {
      knowledgeBases.value = res
    } else if (res && (res.code === 0 || res.code === 200)) {
      knowledgeBases.value = res.data || []
    } else if (res && res.data) {
      knowledgeBases.value = res.data
    }
  } catch (error) {
    console.error('加载知识库失败:', error)
  } finally {
    loading.value = false
  }
}

const goToDocuments = (id: string) => {
  router.push(`/bio-ai/knowledge/documents/${id}`)
}

const goToSearch = (id: string) => {
  router.push(`/bio-ai/knowledge/search/${id}`)
}

const editKnowledgeBase = (kb: KnowledgeBaseVO) => {
  editingKb.value = kb
  Object.assign(formData, {
    name: kb.name,
    description: kb.description,
    embeddingModel: kb.embeddingModel,
    topK: kb.config.topK,
    scoreThreshold: kb.config.scoreThreshold
  })
  showCreateDialog.value = true
}

const deleteKnowledgeBase = async (id: string) => {
  try {
    await ElMessageBox.confirm('确定要删除这个知识库吗？所有文档和向量都将被删除。', '确认删除', {
      type: 'warning'
    })
    const res = await KnowledgeApi.deleteKnowledgeBase(id)
    if (res.code === 0) {
      ElMessage.success('删除成功')
      loadKnowledgeBases()
    }
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  
  submitting.value = true
  try {
    if (editingKb.value) {
      await KnowledgeApi.updateKnowledgeBase(editingKb.value.id, formData)
      ElMessage.success('更新成功')
    } else {
      await KnowledgeApi.createKnowledgeBase(formData)
      ElMessage.success('创建成功')
    }
    showCreateDialog.value = false
    resetForm()
    loadKnowledgeBases()
  } catch (error) {
    ElMessage.error(editingKb.value ? '更新失败' : '创建失败')
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  editingKb.value = null
  Object.assign(formData, {
    name: '',
    description: '',
    embeddingModel: 'text-embedding-v3',
    topK: 5,
    scoreThreshold: 0.5
  })
}

onMounted(() => {
  loadKnowledgeBases()
})
</script>

<style lang="scss" scoped>
.knowledge-list {
  padding: 16px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    color: var(--el-text-color-primary);
  }

  .search-bar {
    display: flex;
    gap: 12px;
    margin-bottom: 20px;
  }

  .kb-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
    gap: 16px;
  }

  .kb-card {
    background: var(--el-bg-color);
    border: 1px solid var(--el-border-color-light);
    border-radius: 8px;
    padding: 16px;
    transition: all 0.3s;

    &:hover {
      box-shadow: var(--el-box-shadow-light);
      border-color: var(--el-color-primary-light-5);
    }

    .kb-header {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 12px;

      .kb-name {
        flex: 1;
        font-weight: 500;
        font-size: 16px;
        color: var(--el-text-color-primary);
      }
    }

    .kb-desc {
      color: var(--el-text-color-secondary);
      font-size: 13px;
      margin-bottom: 12px;
      line-height: 1.5;
      height: 40px;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .kb-stats {
      display: flex;
      gap: 20px;
      margin-bottom: 12px;

      .stat-item {
        display: flex;
        align-items: center;
        gap: 4px;
        color: var(--el-text-color-regular);
        font-size: 13px;
      }
    }

    .kb-time {
      font-size: 12px;
      color: var(--el-text-color-placeholder);
      margin-bottom: 12px;
    }

    .kb-actions {
      display: flex;
      gap: 8px;
    }

    &.create-card {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      min-height: 200px;
      cursor: pointer;
      border-style: dashed;
      color: var(--el-text-color-placeholder);

      &:hover {
        border-color: var(--el-color-primary);
        color: var(--el-color-primary);
      }

      span {
        margin-top: 12px;
      }
    }
  }
}
</style>
