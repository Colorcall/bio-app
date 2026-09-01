<template>
  <div class="knowledge-search">
    <el-page-header @back="$router.push('/bio-ai/knowledge/list')">
      <template #content>
        <div class="page-title">
          <span>向量检索测试</span>
          <el-tag v-if="selectedKbIds.length > 0" type="info" size="small" style="margin-left: 8px">
            {{ selectedKbIds.length }} 个知识库
          </el-tag>
        </div>
      </template>
    </el-page-header>

    <el-card style="margin-top: 16px">
      <el-form :model="searchForm" label-width="100px">
        <el-form-item label="知识库">
          <el-select
            v-model="selectedKbIds"
            placeholder="选择知识库（可多选）"
            style="width: 100%"
            multiple
            collapse-tags
            collapse-tags-tooltip
            :loading="loadingKbs"
            @change="onKnowledgeBaseChange"
          >
            <el-option
              v-for="kb in knowledgeBases"
              :key="kb.id"
              :label="kb.name"
              :value="kb.id"
            >
              <span>{{ kb.name }}</span>
              <span style="color: var(--el-text-color-secondary); font-size: 12px; margin-left: 8px">
                ({{ kb.documentCount || 0 }} 文档)
              </span>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="查询内容">
          <el-input
            v-model="searchForm.query"
            type="textarea"
            :rows="3"
            placeholder="输入要检索的内容..."
          />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="Top K">
              <el-input-number v-model="searchForm.topK" :min="1" :max="20" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="相似度阈值">
              <el-slider v-model="searchForm.scoreThreshold" :min="0" :max="1" :step="0.1" show-input />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item>
          <el-button type="primary" @click="search" :loading="searching">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
        </el-form-item>
      </el-form>

      <!-- 搜索结果 -->
      <div v-if="searchResults.length > 0" class="search-results">
        <el-divider />
        <div class="results-header">
          检索结果 ({{ searchResults.length }} 条，耗时 {{ searchTime }}ms)
        </div>
        <div
          v-for="(result, index) in searchResults"
          :key="index"
          class="result-item"
        >
          <div class="result-header">
            <el-tag size="small">{{ result.metadata.filename }}</el-tag>
            <span class="score">相似度: {{ (result.score * 100).toFixed(1) }}%</span>
          </div>
          <div class="result-content">{{ result.content }}</div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { VectorSearchResult, KnowledgeBaseVO } from '@/api/bio-ai/types'
import { KnowledgeApi } from '@/api/bio-ai'

defineOptions({ name: 'BioAiKnowledgeSearch' })

const route = useRoute()
const routeKbId = computed(() => route.params.id as string)

const searching = ref(false)
const searchTime = ref(0)
const searchResults = ref<VectorSearchResult[]>([])
const loadingKbs = ref(false)
const knowledgeBases = ref<KnowledgeBaseVO[]>([])
const selectedKbIds = ref<string[]>([])

const searchForm = reactive({
  query: '',
  topK: 5,
  scoreThreshold: 0.5
})

const loadKnowledgeBases = async () => {
  loadingKbs.value = true
  try {
    const res = await KnowledgeApi.getKnowledgeBaseList() as any
    let kbs: KnowledgeBaseVO[] = []
    if (res && res.code === 0) {
      kbs = res.data || []
    } else if (Array.isArray(res)) {
      kbs = res
    } else if (res && res.data) {
      kbs = res.data || []
    }
    knowledgeBases.value = kbs
    
    // If route has kb id, select it; otherwise select first one
    if (routeKbId.value && kbs.some(kb => kb.id === routeKbId.value)) {
      selectedKbIds.value = [routeKbId.value]
    } else if (kbs.length > 0) {
      selectedKbIds.value = [kbs[0].id]
    }
  } catch (error) {
    console.error('加载知识库列表失败:', error)
  } finally {
    loadingKbs.value = false
  }
}

const onKnowledgeBaseChange = (kbIds: string[]) => {
  selectedKbIds.value = kbIds
  searchResults.value = []
}

const search = async () => {
  if (!searchForm.query.trim()) {
    ElMessage.warning('请输入查询内容')
    return
  }

  searching.value = true
  const startTime = Date.now()
  
  try {
    if (selectedKbIds.value.length === 0) {
      ElMessage.warning('请选择至少一个知识库')
      return
    }
    
    let res: any
    if (selectedKbIds.value.length === 1) {
      // 单知识库搜索
      res = await KnowledgeApi.searchVectors(selectedKbIds.value[0], {
        query: searchForm.query,
        topK: searchForm.topK,
        scoreThreshold: searchForm.scoreThreshold
      })
    } else {
      // 跨知识库搜索
      res = await KnowledgeApi.searchAcrossKnowledgeBases(selectedKbIds.value, {
        query: searchForm.query,
        topK: searchForm.topK,
        scoreThreshold: searchForm.scoreThreshold
      })
    }
    
    // axios配置已提取res.data，res可能是对象直接或包含code的对象
    let results: VectorSearchResult[] = []
    if (res && res.code === 0) {
      // 标准CommonResult格式
      results = res.data?.results || res.data || []
    } else if (Array.isArray(res)) {
      results = res
    } else if (res && res.results) {
      // 直接返回的搜索结果对象
      results = res.results
    } else if (res && res.data) {
      results = res.data.results || res.data || []
    }
    
    searchResults.value = results
    searchTime.value = Date.now() - startTime
    
    if (results.length === 0) {
      ElMessage.info('未找到相关内容，请确认知识库中已有已处理的文档')
    }
  } catch (error) {
    console.error('检索失败:', error)
    ElMessage.error('检索失败')
  } finally {
    searching.value = false
  }
}

onMounted(() => {
  loadKnowledgeBases()
})
</script>

<style lang="scss" scoped>
.knowledge-search {
  padding: 16px;

  .page-title {
    display: flex;
    align-items: center;
  }

  .search-results {
    .results-header {
      margin-bottom: 16px;
      color: var(--el-text-color-regular);
    }

    .result-item {
      padding: 16px;
      background-color: var(--el-fill-color-light);
      border-radius: 8px;
      margin-bottom: 12px;

      .result-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 8px;

        .score {
          color: var(--el-text-color-secondary);
          font-size: 13px;
        }
      }

      .result-content {
        color: var(--el-text-color-primary);
        line-height: 1.6;
      }
    }
  }
}
</style>
