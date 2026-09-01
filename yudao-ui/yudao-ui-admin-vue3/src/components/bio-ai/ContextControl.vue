<template>
  <div class="context-control">
    <div class="section">
      <div class="section-title">
        <el-icon><Collection /></el-icon>
        知识库上下文
      </div>
      <el-select
        v-model="selectedKbs"
        multiple
        collapse-tags
        collapse-tags-tooltip
        placeholder="选择知识库"
        style="width: 100%"
        @change="emitChange"
      >
        <el-option
          v-for="kb in knowledgeBases"
          :key="kb.id"
          :label="kb.name"
          :value="kb.id"
        >
          <div class="kb-option">
            <span>{{ kb.name }}</span>
            <el-tag size="small" type="info">{{ kb.documentCount || 0 }}文档</el-tag>
          </div>
        </el-option>
      </el-select>
    </div>

    <div class="section">
      <div class="section-title">
        <el-icon><Setting /></el-icon>
        RAG 设置
      </div>
      <div class="setting-item">
        <el-switch v-model="settings.enableRag" @change="emitChange" />
        <span class="setting-label">启用 RAG 检索</span>
      </div>
      <div class="setting-item">
        <el-switch v-model="settings.enableWiki" @change="emitChange" />
        <span class="setting-label">
          启用 Wiki 百科检索
          <el-tooltip content="结合 Wiki 知识百科进行语义检索，即便未选知识库也可工作" placement="right">
            <el-icon style="margin-left: 4px; cursor: help"><QuestionFilled /></el-icon>
          </el-tooltip>
        </span>
      </div>
      <div v-if="settings.enableRag" class="rag-options">
        <div class="option-row">
          <span class="option-label">检索精度</span>
          <el-radio-group v-model="settings.ragLevel" size="small" @change="emitChange">
            <el-radio-button value="low">低</el-radio-button>
            <el-radio-button value="medium">中</el-radio-button>
            <el-radio-button value="high">高</el-radio-button>
          </el-radio-group>
        </div>
        <div class="option-row">
          <span class="option-label">TopK</span>
          <el-input-number
            v-model="settings.topK"
            :min="1"
            :max="20"
            size="small"
            @change="emitChange"
          />
        </div>
      </div>
    </div>

    <div class="section">
      <div class="section-title">
        <el-icon><View /></el-icon>
        显示选项
      </div>
      <div class="setting-item">
        <el-switch v-model="settings.showCitations" @change="emitChange" />
        <span class="setting-label">显示引用来源</span>
      </div>
      <div class="setting-item">
        <el-switch v-model="settings.showChunks" @change="emitChange" />
        <span class="setting-label">显示检索片段</span>
      </div>
      <div class="setting-item">
        <el-switch v-model="settings.enableContext" @change="emitChange" />
        <span class="setting-label">保留对话上下文</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { Collection, Setting, View, QuestionFilled } from '@element-plus/icons-vue'
import { KnowledgeApi } from '@/api/bio-ai'

interface KnowledgeBase {
  id: string
  name: string
  documentCount?: number
}

interface ContextSettings {
  enableRag: boolean
  enableWiki: boolean
  ragLevel: 'low' | 'medium' | 'high'
  topK: number
  showCitations: boolean
  showChunks: boolean
  enableContext: boolean
}

const props = defineProps<{
  modelValue?: {
    knowledgeBaseIds: string[]
    settings: ContextSettings
  }
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: { knowledgeBaseIds: string[], settings: ContextSettings }): void
  (e: 'change', value: { knowledgeBaseIds: string[], settings: ContextSettings }): void
}>()

const knowledgeBases = ref<KnowledgeBase[]>([])
const selectedKbs = ref<string[]>(props.modelValue?.knowledgeBaseIds || [])
const settings = ref<ContextSettings>({
  enableRag: true,
  enableWiki: true,
  ragLevel: 'medium',
  topK: 5,
  showCitations: true,
  showChunks: false,
  enableContext: true,
  ...(props.modelValue?.settings || {}),
})

const emitChange = () => {
  const value = {
    knowledgeBaseIds: selectedKbs.value,
    settings: settings.value
  }
  emit('update:modelValue', value)
  emit('change', value)
}

const loadKnowledgeBases = async () => {
  try {
    const res: any = await KnowledgeApi.getKnowledgeBaseList()
    if (Array.isArray(res)) {
      knowledgeBases.value = res
    } else if (res?.code === 0 && res.data) {
      knowledgeBases.value = res.data
    }
  } catch (error) {
    console.error('Failed to load knowledge bases:', error)
  }
}

watch(() => props.modelValue, (val) => {
  if (val) {
    selectedKbs.value = val.knowledgeBaseIds || []
    settings.value = val.settings || settings.value
  }
}, { deep: true })

onMounted(() => {
  loadKnowledgeBases()
})
</script>

<style lang="scss" scoped>
.context-control {
  padding: 16px;
  
  .section {
    margin-bottom: 20px;
    
    &:last-child {
      margin-bottom: 0;
    }
  }
  
  .section-title {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    font-weight: 500;
    color: var(--el-text-color-primary);
    margin-bottom: 12px;
  }
  
  .kb-option {
    display: flex;
    justify-content: space-between;
    align-items: center;
    width: 100%;
  }
  
  .setting-item {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 10px;
    
    .setting-label {
      font-size: 13px;
      color: var(--el-text-color-regular);
    }
  }
  
  .rag-options {
    margin-top: 12px;
    padding: 12px;
    background: var(--el-fill-color-lighter);
    border-radius: 8px;
    
    .option-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 10px;
      
      &:last-child {
        margin-bottom: 0;
      }
      
      .option-label {
        font-size: 12px;
        color: var(--el-text-color-secondary);
      }
    }
  }
}
</style>
