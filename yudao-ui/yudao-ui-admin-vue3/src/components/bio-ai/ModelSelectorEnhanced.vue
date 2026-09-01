<template>
  <div class="model-selector-enhanced">
    <el-select
      v-model="selectedModel"
      placeholder="选择模型"
      :loading="loading"
      @change="handleChange"
    >
      <el-option
        v-for="model in models"
        :key="model.id"
        :label="model.name"
        :value="model.id"
        :disabled="!model.available"
      >
        <div class="model-option">
          <span class="model-name">{{ model.name }}</span>
          <div class="model-badges">
            <el-tag v-if="model.fallback" size="small" type="warning">降级</el-tag>
            <el-tag v-if="!model.available" size="small" type="danger">不可用</el-tag>
          </div>
        </div>
      </el-option>
    </el-select>

    <el-tag v-if="currentModel" size="small" effect="plain" class="selected-model">
      {{ currentModel.name }}
    </el-tag>
    
    <el-tooltip v-if="currentModelStatus" :content="currentModelStatus" placement="bottom">
      <el-icon :class="['status-icon', statusClass]">
        <CircleCheck v-if="statusClass === 'ok'" />
        <Warning v-else-if="statusClass === 'fallback'" />
        <CircleClose v-else />
      </el-icon>
    </el-tooltip>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { CircleCheck, Warning, CircleClose } from '@element-plus/icons-vue'
import { ModelApi } from '@/api/bio-ai'

interface Model {
  id: string
  name: string
  provider: string
  available: boolean
  fallback?: boolean
}

const props = defineProps<{
  modelValue?: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'change', model: Model | undefined): void
}>()

const models = ref<Model[]>([])
const selectedModel = ref(props.modelValue || '')
const loading = ref(false)

const currentModel = computed(() => {
  return models.value.find(m => m.id === selectedModel.value)
})

const currentModelStatus = computed(() => {
  if (!currentModel.value) return ''
  if (currentModel.value.fallback) return '已自动降级到备用模型'
  if (!currentModel.value.available) return '模型不可用'
  return '模型正常'
})

const statusClass = computed(() => {
  if (!currentModel.value) return ''
  if (currentModel.value.fallback) return 'fallback'
  if (!currentModel.value.available) return 'down'
  return 'ok'
})

const handleChange = () => {
  emit('update:modelValue', selectedModel.value)
  emit('change', currentModel.value)
}

const loadModels = async () => {
  loading.value = true
  try {
    const res: any = await ModelApi.getChatModels()
    const list = Array.isArray(res) ? res : (res?.data || [])
    models.value = list.map((m: any) => ({
      id: m.id,
      name: m.name,
      provider: m.provider || 'unknown',
      available: m.available !== false,
      fallback: m.fallback || false
    }))
    
    if (models.value.length > 0 && !selectedModel.value) {
      const available = models.value.find(m => m.available)
      if (available) {
        selectedModel.value = available.id
        handleChange()
      }
    }
  } catch (error) {
    console.error('Failed to load models:', error)
  } finally {
    loading.value = false
  }
}

watch(() => props.modelValue, (val) => {
  if (val) selectedModel.value = val
})

onMounted(() => {
  loadModels()
})
</script>

<style lang="scss" scoped>
.model-selector-enhanced {
  display: flex;
  align-items: center;
  gap: 8px;

  .selected-model {
    font-size: 12px;
  }
  
  .model-option {
    display: flex;
    justify-content: space-between;
    align-items: center;
    width: 100%;
    
    .model-badges {
      display: flex;
      gap: 4px;
    }
  }
  
  .status-icon {
    font-size: 16px;
    
    &.ok { color: var(--el-color-success); }
    &.fallback { color: var(--el-color-warning); }
    &.down { color: var(--el-color-danger); }
  }
}
</style>
