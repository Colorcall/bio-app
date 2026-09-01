<template>
  <el-select
    v-model="selectedModel"
    :placeholder="placeholder"
    :disabled="disabled"
    :loading="loading"
    :clearable="clearable"
    :style="{ width }"
    filterable
  >
    <el-option-group
      v-for="(providerModels, provider) in groupedModels"
      :key="provider"
      :label="getProviderLabel(provider)"
    >
      <el-option
        v-for="model in providerModels"
        :key="model.id"
        :label="model.displayName"
        :value="model.id"
        :disabled="model.status !== 'enabled'"
      >
        <div class="model-option">
          <span class="model-name">{{ model.displayName }}</span>
          <el-tag
            v-if="model.priority === 1"
            type="primary"
            size="small"
            effect="plain"
          >
            主模型
          </el-tag>
          <el-tag
            v-if="model.status !== 'enabled'"
            type="info"
            size="small"
            effect="plain"
          >
            已禁用
          </el-tag>
        </div>
      </el-option>
    </el-option-group>
  </el-select>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import type { ModelVO } from '@/api/bio-ai/types'
import { ModelApi } from '@/api/bio-ai'

interface Props {
  modelValue?: string
  placeholder?: string
  disabled?: boolean
  clearable?: boolean
  width?: string
  type?: 'chat' | 'embedding' | 'all'
  autoLoad?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  placeholder: '选择模型',
  disabled: false,
  clearable: false,
  width: '100%',
  type: 'chat',
  autoLoad: true
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'change', model: ModelVO | undefined): void
}>()

const loading = ref(false)
const models = ref<ModelVO[]>([])

const selectedModel = computed({
  get: () => props.modelValue,
  set: (val) => {
    emit('update:modelValue', val)
    emit('change', models.value.find(m => m.id === val))
  }
})

const groupedModels = computed(() => {
  const groups: Record<string, ModelVO[]> = {}
  for (const model of models.value) {
    if (!groups[model.provider]) {
      groups[model.provider] = []
    }
    groups[model.provider].push(model)
  }
  return groups
})

const providerLabels: Record<string, string> = {
  deepseek: 'DeepSeek',
  qwen: '阿里云 Qwen',
  zhipu: '智谱 GLM',
  baidu: '百度文心',
  openai: 'OpenAI'
}

const getProviderLabel = (provider: string) => {
  return providerLabels[provider] || provider
}

const loadModels = async () => {
  loading.value = true
  try {
    let res
    if (props.type === 'embedding') {
      res = await ModelApi.getEmbeddingModels()
    } else {
      res = await ModelApi.getChatModels()
    }
    if (res.code === 0) {
      models.value = res.data
      // 自动选择第一个可用模型
      if (!selectedModel.value && models.value.length > 0) {
        const firstEnabled = models.value.find(m => m.status === 'enabled')
        if (firstEnabled) {
          selectedModel.value = firstEnabled.id
        }
      }
    }
  } catch (error) {
    console.error('加载模型失败:', error)
  } finally {
    loading.value = false
  }
}

// 暴露刷新方法
defineExpose({ loadModels })

onMounted(() => {
  if (props.autoLoad) {
    loadModels()
  }
})
</script>

<style lang="scss" scoped>
.model-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;

  .model-name {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .el-tag {
    margin-left: 8px;
  }
}
</style>
