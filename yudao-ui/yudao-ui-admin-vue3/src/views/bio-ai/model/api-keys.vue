<template>
  <div class="api-keys">
    <el-card>
      <template #header>
        <div class="header">
          <span>API 密钥管理</span>
          <el-button type="primary" @click="showAddDialog = true">
            <el-icon><Plus /></el-icon>
            添加密钥
          </el-button>
        </div>
      </template>

      <el-alert type="warning" :closable="false" style="margin-bottom: 16px">
        API密钥将加密存储，请妥善保管
      </el-alert>

      <div class="api-key-list" v-loading="loading">
        <div v-for="key in apiKeys" :key="key.id" class="api-key-card">
          <div class="key-header">
            <el-icon
              :size="24"
              :color="key.status === 'active' ? 'var(--el-color-success)' : 'var(--el-text-color-secondary)'"
            >
              <Key />
            </el-icon>
            <span class="provider">{{ getProviderName(key.provider) }}</span>
            <el-tag :type="key.status === 'active' ? 'success' : 'info'" size="small">
              {{ key.status === 'active' ? '已启用' : '已禁用' }}
            </el-tag>
          </div>
          <div class="key-info">
            <div class="info-row">
              <span class="label">API Key:</span>
              <span class="value">{{ key.maskedKey }}</span>
            </div>
            <div class="info-row">
              <span class="label">Base URL:</span>
              <span class="value">{{ key.baseUrl }}</span>
            </div>
            <div class="info-row">
              <span class="label">可用模型:</span>
              <span class="value">{{ key.availableModels?.join(', ') || '-' }}</span>
            </div>
            <div class="info-row">
              <span class="label">最后验证:</span>
              <span class="value">{{ key.lastVerified ? formatDate(key.lastVerified) : '-' }}</span>
            </div>
          </div>
          <div class="key-actions">
            <el-button size="small" @click="verifyKey(key.id)" :loading="verifying === key.id">
              验证
            </el-button>
            <el-button size="small" @click="editKey(key)">编辑</el-button>
            <el-button
              size="small"
              :type="key.status === 'active' ? 'warning' : 'success'"
              @click="toggleKeyStatus(key)"
            >
              {{ key.status === 'active' ? '禁用' : '启用' }}
            </el-button>
            <el-button size="small" type="danger" @click="deleteKey(key.id)">
              删除
            </el-button>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 添加/编辑对话框 -->
    <el-dialog
      v-model="showAddDialog"
      :title="editingKey ? '编辑 API 密钥' : '添加 API 密钥'"
      width="500px"
      @close="resetForm"
    >
      <el-form :model="formData" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="服务商" prop="provider">
          <el-select v-model="formData.provider" style="width: 100%">
            <el-option label="DeepSeek" value="deepseek" />
            <el-option label="阿里云 Qwen" value="qwen" />
            <el-option label="智谱 GLM" value="zhipu" />
            <el-option label="百度文心" value="baidu" />
            <el-option label="OpenAI" value="openai" />
            <el-option label="自定义" value="custom" />
          </el-select>
        </el-form-item>
        <el-form-item label="API Key" prop="apiKey">
          <el-input v-model="formData.apiKey" type="password" show-password placeholder="sk-xxx" />
        </el-form-item>
        <el-form-item label="Base URL">
          <el-input v-model="formData.baseUrl" placeholder="使用默认地址" />
        </el-form-item>
        <el-form-item label="备注名称">
          <el-input v-model="formData.name" placeholder="可选" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitting">
          保存
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { Plus, Key } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import type { ApiKeyVO, ApiKeyCreateRequest } from '@/api/bio-ai/types'
import { ModelApi } from '@/api/bio-ai'

defineOptions({ name: 'BioAiModelApiKeys' })

const loading = ref(false)
const submitting = ref(false)
const verifying = ref<string | null>(null)
const showAddDialog = ref(false)
const editingKey = ref<ApiKeyVO | null>(null)
const apiKeys = ref<ApiKeyVO[]>([])
const formRef = ref<FormInstance>()

const formData = reactive<ApiKeyCreateRequest>({
  provider: 'deepseek',
  apiKey: '',
  baseUrl: '',
  name: ''
})

const rules: FormRules = {
  provider: [{ required: true, message: '请选择服务商', trigger: 'change' }],
  apiKey: [{ required: true, message: '请输入API Key', trigger: 'blur' }]
}

const providerNames: Record<string, string> = {
  deepseek: 'DeepSeek',
  qwen: '阿里云 Qwen',
  zhipu: '智谱 GLM',
  baidu: '百度文心',
  openai: 'OpenAI',
  custom: '自定义'
}

const getProviderName = (provider: string) => providerNames[provider] || provider

const formatDate = (dateStr: string) => new Date(dateStr).toLocaleString('zh-CN')

const loadApiKeys = async () => {
  loading.value = true
  try {
    const res = await ModelApi.getApiKeyList()
    if (res.code === 0) {
      apiKeys.value = res.data
    }
  } catch (error) {
    console.error('加载API密钥失败:', error)
  } finally {
    loading.value = false
  }
}

const verifyKey = async (id: string) => {
  verifying.value = id
  try {
    const res = await ModelApi.verifyApiKey(id)
    if (res.code === 0 && res.data?.valid) {
      ElMessage({
        message: 'API Key验证成功',
        type: 'success',
        duration: 3000
      })
    } else {
      ElMessage.error(res.data?.message || '验证失败')
    }
    loadApiKeys()
  } catch (error) {
    ElMessage.error('验证失败')
  } finally {
    verifying.value = null
  }
}

const editKey = (key: ApiKeyVO) => {
  editingKey.value = key
  Object.assign(formData, {
    provider: key.provider,
    apiKey: '',
    baseUrl: key.baseUrl,
    name: key.name
  })
  showAddDialog.value = true
}

const toggleKeyStatus = async (key: ApiKeyVO) => {
  try {
    if (key.status === 'active') {
      await ModelApi.disableApiKey(key.id)
      ElMessage.success('已禁用')
    } else {
      await ModelApi.enableApiKey(key.id)
      ElMessage.success('已启用')
    }
    loadApiKeys()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const deleteKey = async (id: string) => {
  try {
    await ElMessageBox.confirm('确定删除该API密钥吗？', '确认', { type: 'warning' })
    await ModelApi.deleteApiKey(id)
    ElMessage.success('删除成功')
    loadApiKeys()
  } catch (error: any) {
    if (error !== 'cancel') ElMessage.error('删除失败')
  }
}

const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate()
  
  submitting.value = true
  try {
    if (editingKey.value) {
      await ModelApi.updateApiKey(editingKey.value.id, formData)
    } else {
      await ModelApi.createApiKey(formData)
    }
    ElMessage.success('保存成功')
    showAddDialog.value = false
    loadApiKeys()
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  editingKey.value = null
  Object.assign(formData, { provider: 'deepseek', apiKey: '', baseUrl: '', name: '' })
}

onMounted(() => {
  loadApiKeys()
})
</script>

<style lang="scss" scoped>
.api-keys {
  padding: 16px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    color: var(--el-text-color-primary);
  }

  .api-key-list {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .api-key-card {
    background: var(--el-bg-color);
    border: 1px solid var(--el-border-color-light);
    border-radius: 8px;
    padding: 16px;
    transition: all 0.3s;

    &:hover {
      box-shadow: var(--el-box-shadow-light);
      border-color: var(--el-color-primary-light-5);
    }

    .key-header {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 12px;

      .provider {
        flex: 1;
        font-weight: 500;
        font-size: 16px;
        color: var(--el-text-color-primary);
      }
    }

    .key-info {
      margin-bottom: 12px;

      .info-row {
        display: flex;
        margin-bottom: 4px;

        .label {
          width: 80px;
          color: var(--el-text-color-secondary);
        }

        .value {
          color: var(--el-text-color-regular);
        }
      }
    }

    .key-actions {
      display: flex;
      gap: 8px;
    }
  }

  :deep(.el-card) {
    background: var(--el-bg-color);
    border-color: var(--el-border-color-light);
  }
}
</style>
