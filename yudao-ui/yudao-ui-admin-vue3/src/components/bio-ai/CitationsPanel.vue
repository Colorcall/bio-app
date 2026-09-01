<template>
  <div class="citations-panel">
    <div class="panel-header">
      <el-icon><Document /></el-icon>
      <span>引用来源</span>
      <el-tag size="small" type="info">{{ citations.length }}</el-tag>
    </div>

    <div v-if="citations.length === 0" class="empty-state">
      <el-icon :size="32" color="#c0c4cc"><DocumentRemove /></el-icon>
      <p>暂无引用来源</p>
    </div>

    <div v-else class="citations-list">
      <!-- Wiki sources -->
      <template v-if="wikiCitations.length > 0">
        <div class="group-header wiki-group">
          <el-icon><Reading /></el-icon>
          <span>Wiki 百科</span>
          <el-tag size="small" type="warning" effect="plain">{{ wikiCitations.length }}</el-tag>
        </div>
        <div
          v-for="(citation, index) in wikiCitations"
          :key="'wiki-' + (citation.wiki_page_id || index)"
          class="citation-item wiki-item"
          @click="handleCitationClick(citation)"
        >
          <div class="citation-header">
            <el-tag size="small" type="warning" effect="dark">
              <el-icon><Reading /></el-icon>
              {{ citation.title || '未命名页面' }}
            </el-tag>
            <span v-if="citation.score" class="score">
              {{ (citation.score * 100).toFixed(0) }}%
              <span v-if="citation.match_type" class="match-type">
                · {{ matchTypeLabel(citation.match_type) }}
              </span>
            </span>
          </div>
          <div v-if="citation.slug" class="citation-slug">/{{ citation.slug }}</div>
          <div v-if="citation.category" class="citation-meta">
            <el-tag size="small">{{ citation.category }}</el-tag>
          </div>
        </div>
      </template>

      <!-- Document sources -->
      <template v-if="docCitations.length > 0">
        <div v-if="wikiCitations.length > 0" class="group-header">
          <el-icon><Document /></el-icon>
          <span>知识库文档</span>
          <el-tag size="small" type="info" effect="plain">{{ docCitations.length }}</el-tag>
        </div>
        <div
          v-for="(citation, index) in docCitations"
          :key="'doc-' + (citation.chunk_id || index)"
          class="citation-item"
          @click="handleCitationClick(citation)"
        >
          <div class="citation-header">
            <el-tag size="small" effect="plain">
              <el-icon><Document /></el-icon>
              {{ citation.filename || '未知文档' }}
            </el-tag>
            <span v-if="citation.score" class="score">
              {{ (citation.score * 100).toFixed(0) }}%
            </span>
          </div>
          <div class="citation-content">
            {{ truncateContent(citation.content) }}
          </div>
          <div class="citation-meta">
            <span v-if="citation.page_number">第 {{ citation.page_number }} 页</span>
            <span v-if="citation.chunk_index">片段 #{{ citation.chunk_index }}</span>
          </div>
        </div>
      </template>
    </div>

    <!-- Wiki drawer -->
    <WikiPageDrawer
      v-model:visible="drawerVisible"
      :page-id="drawerPageId"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { Document, DocumentRemove, Reading } from '@element-plus/icons-vue'
import WikiPageDrawer from './WikiPageDrawer.vue'

export interface Citation {
  // Document citation fields
  chunk_id?: string
  chunk_index?: number
  document_id?: string
  filename?: string
  content?: string
  score?: number
  page_number?: number
  start_char?: number
  end_char?: number
  // Wiki citation fields
  source?: string
  wiki_page_id?: number
  title?: string
  slug?: string
  category?: string
  match_type?: 'vector' | 'keyword' | 'hybrid'
}

const props = defineProps<{
  citations: Citation[]
}>()

const emit = defineEmits<{
  (e: 'click', citation: Citation): void
}>()

const wikiCitations = computed(() => (props.citations || []).filter(c => c.source === 'wiki' || c.wiki_page_id))
const docCitations = computed(() => (props.citations || []).filter(c => c.source !== 'wiki' && !c.wiki_page_id))

const drawerVisible = ref(false)
const drawerPageId = ref<number | null>(null)

const truncateContent = (content: string | undefined, maxLength = 150) => {
  if (!content) return ''
  if (content.length <= maxLength) return content
  return content.slice(0, maxLength) + '...'
}

const matchTypeLabel = (t: string) => {
  if (t === 'vector') return '语义'
  if (t === 'keyword') return '关键字'
  if (t === 'hybrid') return '混合'
  return t
}

const handleCitationClick = (citation: Citation) => {
  if (citation.wiki_page_id) {
    drawerPageId.value = citation.wiki_page_id
    drawerVisible.value = true
  }
  emit('click', citation)
}
</script>

<style lang="scss" scoped>
.citations-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  
  .panel-header {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px 16px;
    border-bottom: 1px solid var(--el-border-color-light);
    font-weight: 500;
    font-size: 14px;
  }
  
  .empty-state {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    color: var(--el-text-color-secondary);
    
    p {
      margin-top: 8px;
      font-size: 13px;
    }
  }
  
  .citations-list {
    flex: 1;
    overflow-y: auto;
    padding: 12px;
  }

  .group-header {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin: 4px 0 8px 2px;
    font-weight: 500;

    &.wiki-group { color: #92400e; }
  }
  
  .citation-item {
    padding: 12px;
    background: var(--el-fill-color-lighter);
    border-radius: 8px;
    margin-bottom: 10px;
    cursor: pointer;
    transition: all 0.2s;
    border: 1px solid transparent;
    
    &:hover {
      background: var(--el-fill-color);
      border-color: var(--el-color-primary-light-7);
    }
    
    &:last-child {
      margin-bottom: 0;
    }
    
    .citation-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 8px;
      gap: 8px;
      
      .score {
        font-size: 12px;
        color: var(--el-color-success);
        font-weight: 500;
        white-space: nowrap;

        .match-type {
          color: var(--el-text-color-placeholder);
          margin-left: 2px;
        }
      }
    }

    &.wiki-item {
      background: #fffbeb;
      border-left: 3px solid #f59e0b;

      &:hover {
        background: #fef3c7;
        border-color: #d97706;
      }
    }

    .citation-slug {
      font-size: 12px;
      color: #b45309;
      margin-bottom: 4px;
      font-family: monospace;
    }
    
    .citation-content {
      font-size: 13px;
      line-height: 1.5;
      color: var(--el-text-color-regular);
      word-break: break-word;
    }
    
    .citation-meta {
      display: flex;
      gap: 12px;
      margin-top: 8px;
      font-size: 11px;
      color: var(--el-text-color-placeholder);
    }
  }
}
</style>
