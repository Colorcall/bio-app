<template>
  <div class="chat-history">
    <el-card>
      <template #header>
        <div class="header">
          <span>对话记录</span>
          <el-button type="primary" @click="$router.push('/bio-ai/chat/new')">
            <el-icon><Plus /></el-icon>
            新建对话
          </el-button>
        </div>
      </template>

      <!-- 搜索和批量操作 -->
      <div class="toolbar">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索对话..."
          clearable
          style="width: 300px"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button
          v-if="selectedIds.length > 0"
          type="danger"
          @click="batchDelete"
        >
          <el-icon><Delete /></el-icon>
          删除选中 ({{ selectedIds.length }})
        </el-button>
      </div>

      <!-- 对话列表 -->
      <div class="conversation-list">
        <el-table 
          :data="filteredConversations" 
          v-loading="loading"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="55" />
          <el-table-column label="对话标题" prop="title" min-width="200">
            <template #default="{ row }">
              <el-link type="primary" @click="openConversation(row.id)">
                {{ row.title || '未命名对话' }}
              </el-link>
            </template>
          </el-table-column>
          <el-table-column label="消息数" prop="messageCount" width="100" align="center" />
          <el-table-column label="知识库" width="200">
            <template #default="{ row }">
              <!-- 兼容单个knowledgeBaseId和数组knowledgeBaseIds -->
              <template v-if="row.knowledgeBaseId">
                <el-tag size="small">
                  {{ getKnowledgeBaseName(row.knowledgeBaseId) }}
                </el-tag>
              </template>
              <template v-else-if="row.knowledgeBaseIds?.length">
                <el-tag
                  v-for="kbId in row.knowledgeBaseIds.slice(0, 2)"
                  :key="kbId"
                  size="small"
                  style="margin-right: 4px"
                >
                  {{ getKnowledgeBaseName(kbId) }}
                </el-tag>
                <el-tag v-if="row.knowledgeBaseIds.length > 2" size="small" type="info">
                  +{{ row.knowledgeBaseIds.length - 2 }}
                </el-tag>
              </template>
              <span v-else class="text-gray-400">-</span>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" prop="createdAt" width="180">
            <template #default="{ row }">
              {{ formatDate(row.createdAt) }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openConversation(row.id)">
                继续
              </el-button>
              <el-button link type="danger" @click="deleteConversation(row.id)">
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Plus, Search, Delete } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { ConversationVO, KnowledgeBaseVO } from '@/api/bio-ai/types'
import { ChatApi, KnowledgeApi } from '@/api/bio-ai'

defineOptions({ name: 'BioAiChatHistory' })

const router = useRouter()
const loading = ref(false)
const searchKeyword = ref('')
const conversations = ref<ConversationVO[]>([])
const knowledgeBases = ref<KnowledgeBaseVO[]>([])
const selectedIds = ref<string[]>([])

// 选择变化处理
const handleSelectionChange = (selection: ConversationVO[]) => {
  selectedIds.value = selection.map(item => item.id)
}

const filteredConversations = computed(() => {
  if (!searchKeyword.value) return conversations.value
  return conversations.value.filter(c =>
    c.title?.toLowerCase().includes(searchKeyword.value.toLowerCase())
  )
})

const formatDate = (dateStr: string | Date | null | undefined) => {
  if (!dateStr) return '-'
  try {
    const date = new Date(dateStr)
    if (isNaN(date.getTime())) return '-'
    return date.toLocaleString('zh-CN')
  } catch {
    return '-'
  }
}

const getKnowledgeBaseName = (id: string) => {
  const kb = knowledgeBases.value.find(k => k.id === id)
  return kb?.name || id
}

const loadConversations = async () => {
  loading.value = true
  try {
    const res = await ChatApi.getConversationList()
    // axios配置可能已提取res.data，处理多种响应格式
    if (Array.isArray(res)) {
      conversations.value = res
    } else if (res && (res.code === 0 || res.code === 200)) {
      conversations.value = res.data || []
    } else if (res && res.data) {
      conversations.value = res.data
    }
  } catch (error) {
    console.error('加载对话列表失败:', error)
  } finally {
    loading.value = false
  }
}

const loadKnowledgeBases = async () => {
  try {
    const res = await KnowledgeApi.getKnowledgeBaseList()
    // axios配置可能已提取res.data，处理多种响应格式
    if (Array.isArray(res)) {
      knowledgeBases.value = res
    } else if (res && (res.code === 0 || res.code === 200)) {
      knowledgeBases.value = res.data || []
    } else if (res && res.data) {
      knowledgeBases.value = res.data
    }
  } catch (error) {
    console.error('加载知识库失败:', error)
  }
}

const openConversation = (id: string) => {
  router.push({ path: '/bio-ai/chat/new', query: { conversationId: id } })
}

const deleteConversation = async (id: string) => {
  try {
    await ElMessageBox.confirm('确定要删除这个对话吗？', '确认删除', {
      type: 'warning'
    })
    const res = await ChatApi.deleteConversation(id) as any
    // 兼容多种响应格式
    if (res === true || res?.data === true || res?.code === 0 || res?.code === 200) {
      ElMessage.success('删除成功')
      loadConversations()
    } else {
      ElMessage.error(res?.msg || '删除失败')
    }
  } catch (error: any) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

// 批量删除
const batchDelete = async () => {
  if (selectedIds.value.length === 0) return
  
  try {
    await ElMessageBox.confirm(
      `确定要删除选中的 ${selectedIds.value.length} 个对话吗？`,
      '批量删除',
      { type: 'warning' }
    )
    
    loading.value = true
    let successCount = 0
    let failCount = 0
    
    // 逐个删除
    for (const id of selectedIds.value) {
      try {
        const res = await ChatApi.deleteConversation(id) as any
        if (res === true || res?.data === true || res?.code === 0 || res?.code === 200) {
          successCount++
        } else {
          failCount++
        }
      } catch {
        failCount++
      }
    }
    
    if (successCount > 0) {
      ElMessage.success(`成功删除 ${successCount} 个对话`)
    }
    if (failCount > 0) {
      ElMessage.warning(`${failCount} 个对话删除失败`)
    }
    
    selectedIds.value = []
    loadConversations()
  } catch (error: any) {
    if (error !== 'cancel') {
      console.error('批量删除失败:', error)
    }
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadConversations()
  loadKnowledgeBases()
})
</script>

<style lang="scss" scoped>
.chat-history {
  padding: 16px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    color: var(--el-text-color-primary);
  }

  .toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;
    gap: 16px;
  }

  :deep(.el-card) {
    background: var(--el-bg-color);
    border-color: var(--el-border-color-light);
  }

  :deep(.el-table) {
    --el-table-bg-color: var(--el-bg-color);
    --el-table-tr-bg-color: var(--el-bg-color);
    --el-table-header-bg-color: var(--el-fill-color-light);
  }
}
</style>
