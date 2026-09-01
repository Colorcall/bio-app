<template>
  <ContentWrap>
    <div class="search-panel">
      <div class="search-panel__header">
        <div class="search-panel__title">筛选条件</div>
        <el-button v-if="showAdvancedToggle" text type="primary" @click="toggleAdvanced">
          <Icon :icon="advancedValue ? 'ep:arrow-up' : 'ep:arrow-down'" class="mr-4px" />
          {{ advancedValue ? '收起' : '高级筛选' }}
        </el-button>
      </div>
      <div class="search-panel__body">
        <slot :advanced="advancedValue"></slot>
      </div>
    </div>
  </ContentWrap>
</template>

<script setup lang="ts" name="SearchPanel">
import { computed } from 'vue'
import ContentWrap from '@/components/ContentWrap/src/ContentWrap.vue'
import Icon from '@/components/Icon/src/Icon.vue'

const props = defineProps<{ advanced?: boolean; showAdvancedToggle?: boolean }>()

const emit = defineEmits<{
  (e: 'update:advanced', v: boolean): void
}>()

const advancedValue = computed(() => props.advanced ?? false)
const showAdvancedToggle = computed(() => props.showAdvancedToggle ?? true)

const toggleAdvanced = () => {
  emit('update:advanced', !advancedValue.value)
}
</script>

<style scoped>
.search-panel {
  display: flex;
  flex-direction: column;
  gap: var(--app-space-4);
}

.search-panel__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.search-panel__title {
  font-size: 14px;
  font-weight: 600;
  color: var(--app-text);
}

.search-panel__body {
  width: 100%;
}
</style>
