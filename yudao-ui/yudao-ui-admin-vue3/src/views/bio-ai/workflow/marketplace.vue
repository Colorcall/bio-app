<template>
  <div class="marketplace">
    <el-card>
      <template #header>
        <div class="header">
          <div class="header-left">
            <el-icon :size="20" color="var(--el-color-primary)"><Shop /></el-icon>
            <span class="title">模板市场</span>
            <el-tag type="warning" size="small">Phase 4.4</el-tag>
          </div>
          <div class="header-right">
            <el-button @click="$router.push('/bio-ai/workflow/list')">
              <el-icon><Back /></el-icon>
              返回工作流
            </el-button>
            <el-button type="success" @click="showImportDialog">
              <el-icon><Upload /></el-icon>
              导入模板
            </el-button>
          </div>
        </div>
      </template>

      <!-- 模板列表 -->
      <div v-loading="loading">
        <el-empty v-if="!loading && templates.length === 0" description="暂无可用模板" />

        <div v-else class="template-grid">
          <el-card
            v-for="tpl in templates"
            :key="tpl.id"
            shadow="hover"
            class="template-card"
          >
            <div class="tpl-header">
              <el-icon :size="28" color="var(--el-color-primary)"><Document /></el-icon>
              <div class="tpl-info">
                <div class="tpl-name">{{ tpl.name }}</div>
                <el-tag size="small" type="info">{{ tpl.category }}</el-tag>
              </div>
            </div>
            <div class="tpl-desc">{{ tpl.description || '暂无描述' }}</div>
            <div class="tpl-meta">
              <span>{{ tpl.nodeCount || 0 }} 个节点</span>
            </div>
            <div class="tpl-actions">
              <el-button size="small" type="primary" @click="useAsWorkflow(tpl)">
                <el-icon><Plus /></el-icon>
                使用模板
              </el-button>
              <el-button size="small" @click="exportTpl(tpl)">
                <el-icon><Download /></el-icon>
                导出
              </el-button>
            </div>
          </el-card>
        </div>
      </div>
    </el-card>

    <!-- 导入对话框 -->
    <el-dialog v-model="importDialogVisible" title="导入工作流模板" width="560px">
      <el-form label-width="100px">
        <el-form-item label="自定义名称">
          <el-input v-model="importName" placeholder="留空则使用模板原名" clearable />
        </el-form-item>
        <el-form-item label="模板JSON">
          <el-input
            v-model="importJson"
            type="textarea"
            :rows="12"
            placeholder="请粘贴导出的模板JSON..."
          />
        </el-form-item>
        <el-form-item>
          <el-upload
            :show-file-list="false"
            :before-upload="handleFileUpload"
            accept=".json"
          >
            <el-button size="small">
              <el-icon><Upload /></el-icon>
              或从文件导入
            </el-button>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="importDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="doImport" :loading="importing">
          导入
        </el-button>
      </template>
    </el-dialog>

    <!-- 导出预览对话框 -->
    <el-dialog v-model="exportDialogVisible" title="导出模板JSON" width="560px">
      <el-input
        v-model="exportJsonStr"
        type="textarea"
        :rows="14"
        readonly
      />
      <template #footer>
        <el-button @click="copyExportJson">
          <el-icon><CopyDocument /></el-icon>
          复制到剪贴板
        </el-button>
        <el-button type="primary" @click="downloadExportJson">
          <el-icon><Download /></el-icon>
          下载 JSON 文件
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  Shop, Back, Upload, Download, Plus, Document, CopyDocument
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { WorkflowApi } from '@/api/bio-ai'
import type { WorkflowTemplate } from '@/api/bio-ai/types'

defineOptions({ name: 'BioAiWorkflowMarketplace' })

const router = useRouter()
const loading = ref(false)
const templates = ref<WorkflowTemplate[]>([])

// Import state
const importDialogVisible = ref(false)
const importJson = ref('')
const importName = ref('')
const importing = ref(false)

// Export state
const exportDialogVisible = ref(false)
const exportJsonStr = ref('')
const exportFileName = ref('')

const loadTemplates = async () => {
  loading.value = true
  try {
    const res = await WorkflowApi.getTemplateList()
    if (res.code === 0) templates.value = res.data || []
  } catch {
    ElMessage.error('加载模板列表失败')
  } finally {
    loading.value = false
  }
}

const useAsWorkflow = async (tpl: WorkflowTemplate) => {
  try {
    const res = await WorkflowApi.useTemplate(tpl.id)
    if (res.code === 0) {
      ElMessage.success(`已基于模板「${tpl.name}」创建工作流`)
      router.push('/bio-ai/workflow/list')
    } else {
      ElMessage.error(res.msg || '创建失败')
    }
  } catch {
    ElMessage.error('操作失败')
  }
}

const exportTpl = async (tpl: WorkflowTemplate) => {
  try {
    const res = await WorkflowApi.exportTemplate(tpl.id)
    if (res.code === 0) {
      exportJsonStr.value = JSON.stringify(res.data, null, 2)
      exportFileName.value = `${tpl.name.replace(/\s+/g, '_')}_template.json`
      exportDialogVisible.value = true
    } else {
      ElMessage.error(res.msg || '导出失败')
    }
  } catch {
    ElMessage.error('导出失败')
  }
}

const copyExportJson = async () => {
  try {
    await navigator.clipboard.writeText(exportJsonStr.value)
    ElMessage.success('已复制到剪贴板')
  } catch {
    ElMessage.error('复制失败，请手动选中复制')
  }
}

const downloadExportJson = () => {
  const blob = new Blob([exportJsonStr.value], { type: 'application/json' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = exportFileName.value || 'template.json'
  a.click()
  URL.revokeObjectURL(url)
}

const showImportDialog = () => {
  importJson.value = ''
  importName.value = ''
  importDialogVisible.value = true
}

const handleFileUpload = (file: File) => {
  const reader = new FileReader()
  reader.onload = (e) => {
    importJson.value = e.target?.result as string
  }
  reader.readAsText(file)
  return false // prevent default upload
}

const doImport = async () => {
  if (!importJson.value.trim()) {
    ElMessage.warning('请输入或上传模板JSON')
    return
  }
  let bundle: Record<string, any>
  try {
    bundle = JSON.parse(importJson.value)
  } catch {
    ElMessage.error('JSON 格式不正确')
    return
  }

  importing.value = true
  try {
    const res = await WorkflowApi.importTemplate(bundle, importName.value || undefined)
    if (res.code === 0) {
      ElMessage.success('模板导入成功，已创建为草稿工作流')
      importDialogVisible.value = false
      router.push('/bio-ai/workflow/list')
    } else {
      ElMessage.error(res.msg || '导入失败')
    }
  } catch {
    ElMessage.error('导入失败')
  } finally {
    importing.value = false
  }
}

onMounted(() => {
  loadTemplates()
})
</script>

<style lang="scss" scoped>
.marketplace {
  padding: 16px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-left {
      display: flex;
      align-items: center;
      gap: 8px;
      .title { font-weight: 500; font-size: 16px; }
    }

    .header-right {
      display: flex;
      gap: 12px;
    }
  }
}

.template-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 16px;
}

.template-card {
  :deep(.el-card__body) {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .tpl-header {
    display: flex;
    align-items: center;
    gap: 12px;

    .tpl-info {
      display: flex;
      flex-direction: column;
      gap: 4px;
      .tpl-name { font-weight: 600; font-size: 15px; }
    }
  }

  .tpl-desc {
    color: var(--el-text-color-secondary);
    font-size: 13px;
    line-height: 1.5;
    min-height: 40px;
  }

  .tpl-meta {
    font-size: 12px;
    color: var(--el-text-color-placeholder);
  }

  .tpl-actions {
    display: flex;
    gap: 8px;
    padding-top: 8px;
    border-top: 1px solid var(--el-border-color-lighter);
  }
}
</style>
