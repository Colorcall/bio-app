<template>
  <Dialog v-model="visible" :title="dialogTitle" width="760px">
    <div class="export-field-selector">
      <div class="selector-toolbar">
        <div class="selector-toolbar-left">
          <div class="selector-tip">请选择需要导出的字段，至少保留 1 个字段</div>
          <div class="selector-summary">已选 {{ selectedKeys.length }} 项</div>
        </div>
        <div class="selector-actions">
          <el-dropdown trigger="click" @command="handleApplyTemplate">
            <el-button size="small">
              常用模板
              <Icon icon="ep:arrow-down" class="selector-template-icon" />
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item
                  v-for="template in exportTemplateOptions"
                  :key="template.key"
                  :command="template.key"
                >
                  {{ template.label }}
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-button size="small" @click="handleSelectAll">全选</el-button>
          <el-button size="small" @click="handleClearAll">清空</el-button>
          <el-button size="small" @click="handleReset">恢复默认</el-button>
        </div>
      </div>

      <div class="selector-groups">
        <div v-for="group in localGroups" :key="group.title" class="selector-group-card">
          <div class="selector-group-header">
            <div class="selector-group-title">{{ group.title }}</div>
            <div class="selector-group-actions">
              <el-button link type="primary" @click="handleSelectGroup(group)">全选</el-button>
              <el-button link type="primary" @click="handleClearGroup(group)">取消</el-button>
            </div>
          </div>
          <el-checkbox-group v-model="selectedKeys" class="selector-checkbox-group">
            <el-checkbox
              v-for="field in group.fields"
              :key="field.key"
              :value="field.key"
              class="selector-checkbox"
            >
              {{ field.label }}
            </el-checkbox>
          </el-checkbox-group>
        </div>
      </div>
    </div>

    <template #footer>
      <div class="selector-footer">
        <span class="selector-footer-tip">
          <Icon icon="ep:info-filled" class="selector-footer-tip-icon" />
          仅导出已勾选字段
        </span>
        <div class="selector-footer-actions">
          <el-button @click="visible = false">取消</el-button>
          <el-button type="primary" :loading="confirmLoading" @click="handleConfirm">确定导出</el-button>
        </div>
      </div>
    </template>
  </Dialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { exportTemplateOptions } from './config/exportFieldConfig'
import type { ExportFieldGroup } from './config/exportFieldConfig'

const props = defineProps<{
  title?: string
}>()

const emit = defineEmits<{
  (e: 'confirm', keys: string[]): void
}>()

const visible = ref(false)
const confirmLoading = ref(false)
const localGroups = ref<ExportFieldGroup[]>([])
const selectedKeys = ref<string[]>([])
const defaultKeys = ref<string[]>([])

const dialogTitle = computed(() => props.title || '选择导出字段')

const metricGroupKeys = ['metrics', 'species']

const open = (groups: ExportFieldGroup[]) => {
  localGroups.value = groups.map(group => ({
    ...group,
    fields: group.fields.map(field => ({ ...field }))
  }))
  defaultKeys.value = localGroups.value
    .flatMap(group => group.fields)
    .filter(field => field.checked)
    .map(field => field.key)
  selectedKeys.value = [...defaultKeys.value]
  visible.value = true
}

const handleSelectAll = () => {
  selectedKeys.value = localGroups.value.flatMap(group => group.fields.map(field => field.key))
}

const handleClearAll = () => {
  selectedKeys.value = []
}

const handleReset = () => {
  selectedKeys.value = [...defaultKeys.value]
}

const handleSelectGroup = (group: ExportFieldGroup) => {
  const next = new Set(selectedKeys.value)
  group.fields.forEach(field => next.add(field.key))
  selectedKeys.value = Array.from(next)
}

const handleClearGroup = (group: ExportFieldGroup) => {
  const groupKeys = new Set(group.fields.map(field => field.key))
  selectedKeys.value = selectedKeys.value.filter(key => !groupKeys.has(key))
}

const handleApplyTemplate = (templateKey: 'basic' | 'survey' | 'full' | 'metrics') => {
  if (templateKey === 'full') {
    handleSelectAll()
    return
  }

  if (templateKey === 'basic') {
    selectedKeys.value = localGroups.value
      .filter(group => group.key === 'basic' || group.key === 'species')
      .flatMap(group => group.fields.map(field => field.key))
    return
  }

  if (templateKey === 'survey') {
    selectedKeys.value = localGroups.value
      .filter(group => group.key === 'basic' || group.key === 'survey' || group.key === 'species')
      .flatMap(group => group.fields.map(field => field.key))
    return
  }

  selectedKeys.value = localGroups.value
    .filter(group => metricGroupKeys.includes(group.key))
    .flatMap(group => group.fields.map(field => field.key))
}

const handleConfirm = async () => {
  if (selectedKeys.value.length === 0) {
    ElMessage.warning('请至少选择一个导出字段')
    return
  }
  confirmLoading.value = true
  try {
    emit('confirm', [...selectedKeys.value])
    visible.value = false
  } finally {
    confirmLoading.value = false
  }
}

defineExpose({ open })
</script>

<style scoped lang="scss">
.export-field-selector {
  padding-top: 4px;

  .selector-toolbar {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 18px;
    padding: 14px 16px;
    border: 1px solid #e2e8f0;
    border-radius: 14px;
    background: linear-gradient(180deg, #f8fbff 0%, #f3f7ff 100%);
    box-shadow: 0 6px 18px rgba(15, 23, 42, 0.04);
  }

  .selector-toolbar-left {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .selector-tip {
    font-size: 13px;
    color: #64748b;
  }

  .selector-summary {
    display: inline-flex;
    align-items: center;
    width: fit-content;
    padding: 4px 10px;
    border-radius: 999px;
    background: rgba(59, 130, 246, 0.1);
    color: #2563eb;
    font-size: 12px;
    font-weight: 600;
  }

  .selector-actions {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
    justify-content: flex-end;
  }

  .selector-template-icon {
    margin-left: 4px;
  }

  .selector-groups {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 14px;
  }

  .selector-group-card {
    padding: 16px;
    border: 1px solid #e5e7eb;
    border-radius: 14px;
    background: linear-gradient(180deg, #ffffff 0%, #f8fbff 100%);
    box-shadow: 0 8px 20px rgba(15, 23, 42, 0.05);
    transition: all 0.2s ease;
  }

  .selector-group-card:hover {
    border-color: #cbd5e1;
    box-shadow: 0 10px 24px rgba(15, 23, 42, 0.08);
  }

  .selector-group-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 12px;
  }

  .selector-group-title {
    font-size: 14px;
    font-weight: 700;
    color: #1f2937;
  }

  .selector-group-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
  }

  .selector-checkbox-group {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px 12px;
  }

  .selector-checkbox {
    margin-right: 0;
    min-height: 38px;
    padding: 8px 10px;
    border: 1px solid #e5e7eb;
    border-radius: 10px;
    background: #ffffff;
    transition: all 0.2s ease;
  }

  .selector-checkbox:hover {
    border-color: #93c5fd;
    background: #f8fbff;
  }

  :deep(.selector-checkbox .el-checkbox__label) {
    color: #334155;
    font-size: 13px;
  }

  :deep(.selector-checkbox.is-checked) {
    border-color: rgba(34, 197, 94, 0.28);
    background: rgba(34, 197, 94, 0.06);
  }

  :deep(.selector-checkbox.is-checked .el-checkbox__label) {
    color: #0f766e;
    font-weight: 600;
  }

  .selector-footer {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 12px;
    width: 100%;
    padding-top: 14px;
    border-top: 1px solid #e5e7eb;
  }

  .selector-footer-tip {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    font-size: 11px;
    color: #c0cad8;
    white-space: nowrap;
    flex-shrink: 0;
    align-self: flex-end;
  }

  .selector-footer-tip-icon {
    font-size: 11px;
    color: #cbd5e1;
    flex-shrink: 0;
  }

  .selector-footer-actions {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;
  }
}

@media (max-width: 900px) {
  .export-field-selector {
    .selector-toolbar {
      flex-direction: column;
      align-items: stretch;
    }

    .selector-actions {
      justify-content: flex-start;
    }

    .selector-group-header {
      flex-direction: column;
      align-items: flex-start;
    }

    .selector-footer {
      align-items: stretch;
    }

    .selector-footer-tip {
      align-self: flex-start;
      white-space: normal;
    }

    .selector-footer-actions {
      justify-content: flex-end;
    }

    .selector-groups,
    .selector-checkbox-group {
      grid-template-columns: 1fr;
    }
  }
}
</style>
