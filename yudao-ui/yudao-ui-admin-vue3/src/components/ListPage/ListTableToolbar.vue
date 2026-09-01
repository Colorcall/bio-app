<template>
  <div class="list-toolbar">
    <div class="list-toolbar__left">
      <div class="list-toolbar__title">{{ title }}</div>
      <div v-if="typeof total === 'number'" class="list-toolbar__meta">共 {{ total }} 条</div>
    </div>

    <div class="list-toolbar__right">
      <div class="list-toolbar__actions">
        <slot name="actions"></slot>
      </div>

      <div class="list-toolbar__tools">
        <el-tooltip v-if="showRefresh" content="刷新" placement="top">
          <el-button text type="primary" @click="emit('refresh')">
            <Icon icon="ep:refresh" />
          </el-button>
        </el-tooltip>

        <el-dropdown v-if="showDensity" @command="onDensityCommand">
          <el-button text type="primary">
            <Icon icon="ep:operation" />
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="large">宽松</el-dropdown-item>
              <el-dropdown-item command="default">默认</el-dropdown-item>
              <el-dropdown-item command="small">紧凑</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>

        <el-popover
          v-if="showColumnSetting"
          placement="bottom-end"
          trigger="click"
          :width="240"
        >
          <template #reference>
            <el-button text type="primary">
              <Icon icon="ep:setting" />
            </el-button>
          </template>

          <div class="column-setting">
            <div class="column-setting__title">列设置</div>
            <el-checkbox-group :model-value="checkedKeys" @change="onColumnsChange">
              <el-checkbox
                v-for="col in columns"
                :key="col.key"
                :label="col.key"
                :disabled="col.disabled"
              >
                {{ col.label }}
              </el-checkbox>
            </el-checkbox-group>
          </div>
        </el-popover>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts" name="ListTableToolbar">
import { computed } from 'vue'
import Icon from '@/components/Icon/src/Icon.vue'

type TableSize = 'large' | 'default' | 'small'

type ColumnSetting = {
  key: string
  label: string
  visible: boolean
  disabled?: boolean
}

const props = defineProps<{
  title: string
  total?: number
  modelValue?: TableSize
  showRefresh?: boolean
  showDensity?: boolean
  showColumnSetting?: boolean
  columns?: ColumnSetting[]
}>()

const emit = defineEmits<{
  (e: 'refresh'): void
  (e: 'update:modelValue', v: TableSize): void
  (e: 'update:columns', v: ColumnSetting[]): void
}>()

const showRefresh = computed(() => props.showRefresh ?? true)
const showDensity = computed(() => props.showDensity ?? true)
const showColumnSetting = computed(() => props.showColumnSetting ?? false)

const columns = computed(() => props.columns ?? [])

const checkedKeys = computed(() => columns.value.filter((c) => c.visible).map((c) => c.key))

const onDensityCommand = (cmd: TableSize) => {
  emit('update:modelValue', cmd)
}

const onColumnsChange = (keys: any) => {
  const keySet = new Set<string>(Array.isArray(keys) ? keys : [])
  emit(
    'update:columns',
    columns.value.map((c) => ({
      ...c,
      visible: keySet.has(c.key)
    }))
  )
}
</script>

<style scoped>
.list-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--app-space-4);
  padding-bottom: var(--app-space-3);
  border-bottom: 1px solid var(--app-border);
  margin-bottom: var(--app-space-4);
}

.list-toolbar__left {
  display: flex;
  align-items: center;
  gap: var(--app-space-3);
  min-width: 0;
}

.list-toolbar__title {
  font-size: 14px;
  font-weight: 600;
  color: var(--app-text);
}

.list-toolbar__meta {
  font-size: 12px;
  color: var(--app-text-secondary);
}

.list-toolbar__right {
  display: flex;
  align-items: center;
  gap: var(--app-space-3);
}

.list-toolbar__actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--app-space-2);
}

.list-toolbar__tools {
  display: flex;
  align-items: center;
  gap: var(--app-space-2);
}

.column-setting {
  display: flex;
  flex-direction: column;
  gap: var(--app-space-3);
}

.column-setting__title {
  font-size: 12px;
  font-weight: 600;
  color: var(--app-text);
}
</style>
