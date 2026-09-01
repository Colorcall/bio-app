<template>
  <div class="model-list">
    <el-card>
      <template #header>
        <div class="header">
          <span>模型管理</span>
          <el-button @click="loadModels" :loading="loading">
            <el-icon><Refresh /></el-icon>
            刷新
          </el-button>
        </div>
      </template>

      <el-alert type="info" :closable="false" style="margin-bottom: 16px">
        配置API密钥后，可用的模型将自动显示在此列表中。设置优先级可控制模型降级顺序。
      </el-alert>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="对话模型" name="chat">
          <el-empty v-if="chatModels.length === 0 && !loading" description="暂无可用模型，请先配置API密钥">
            <el-button type="primary" @click="$router.push('/bio-ai/model/api-keys')">
              配置API密钥
            </el-button>
          </el-empty>
          <el-table v-else :data="chatModels" v-loading="loading">
            <el-table-column label="模型名称" prop="name" min-width="180">
              <template #default="{ row }">
                <div class="model-name-cell">
                  <span>{{ row.name }}</span>
                  <el-tag v-if="row.priority === 1" type="primary" size="small" style="margin-left: 8px">
                    主模型
                  </el-tag>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="服务商" prop="provider" width="120">
              <template #default="{ row }">
                <el-tag size="small" effect="plain">{{ getProviderName(row.provider) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="模型ID" prop="id" width="180" show-overflow-tooltip />
            <el-table-column label="优先级" width="100" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.priority === 1" type="success" size="small">1 (主)</el-tag>
                <el-tag v-else-if="row.priority === 2" type="warning" size="small">2 (备用)</el-tag>
                <span v-else class="priority-text">{{ row.priority || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-switch
                  v-model="row.enabled"
                  @change="(val: boolean) => toggleModelStatus(row, val)"
                  inline-prompt
                  active-text="启用"
                  inactive-text="禁用"
                />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" align="center">
              <template #default="{ row }">
                <el-button link type="primary" @click="configureModel(row)">
                  <el-icon><Setting /></el-icon>
                  配置
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="嵌入模型" name="embedding">
          <el-empty v-if="embeddingModels.length === 0 && !loading" description="暂无可用嵌入模型">
            <el-button type="primary" @click="$router.push('/bio-ai/model/api-keys')">
              配置API密钥
            </el-button>
          </el-empty>
          <el-table v-else :data="embeddingModels" v-loading="loading">
            <el-table-column label="模型名称" prop="name" min-width="200" />
            <el-table-column label="服务商" prop="provider" width="120">
              <template #default="{ row }">
                <el-tag size="small" effect="plain">{{ getProviderName(row.provider) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="模型ID" prop="id" width="200" show-overflow-tooltip />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-switch
                  v-model="row.enabled"
                  @change="(val: boolean) => toggleModelStatus(row, val)"
                  inline-prompt
                  active-text="启用"
                  inactive-text="禁用"
                />
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- 配置对话框 -->
    <el-dialog v-model="showConfigDialog" title="模型配置" width="500px" destroy-on-close>
      <el-form v-if="configModel" :model="configForm" label-width="120px">
        <el-form-item label="模型">
          <el-input :model-value="configModel.name" disabled />
        </el-form-item>
        <el-divider content-position="left">生成参数</el-divider>
        <el-form-item label="Temperature">
          <el-slider v-model="configForm.temperature" :min="0" :max="2" :step="0.1" show-input />
          <div class="form-tip">控制生成随机性，0为确定性输出，2为最随机</div>
        </el-form-item>
        <el-form-item label="Max Tokens">
          <el-input-number v-model="configForm.maxTokens" :min="100" :max="32000" :step="100" style="width: 200px" />
          <div class="form-tip">单次生成的最大token数量</div>
        </el-form-item>
        <el-divider content-position="left">降级设置</el-divider>
        <el-form-item label="优先级">
          <el-input-number v-model="configForm.priority" :min="1" :max="10" style="width: 200px" />
          <div class="form-tip">1 为主模型，主模型失败时按优先级切换备用</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showConfigDialog = false">取消</el-button>
        <el-button type="primary" @click="saveConfig" :loading="saving">保存配置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { Refresh, Setting } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import type { ModelVO } from '@/api/bio-ai/types'
import { ModelApi } from '@/api/bio-ai'

defineOptions({ name: 'BioAiModelList' })

const loading = ref(false)
const saving = ref(false)
const activeTab = ref('chat')
const showConfigDialog = ref(false)
const configModel = ref<ModelVO | null>(null)
const chatModels = ref<ModelVO[]>([])
const embeddingModels = ref<ModelVO[]>([])

const configForm = reactive({
  temperature: 0.7,
  maxTokens: 4096,
  priority: 1
})

const providerNames: Record<string, string> = {
  deepseek: 'DeepSeek',
  qwen: '阿里云',
  zhipu: '智谱',
  baidu: '百度',
  openai: 'OpenAI'
}

const getProviderName = (provider: string) => providerNames[provider] || provider

const loadModels = async () => {
  loading.value = true
  try {
    const [chatRes, embedRes] = await Promise.all([
      ModelApi.getChatModels(),
      ModelApi.getEmbeddingModels()
    ])
    if (chatRes.code === 0) chatModels.value = chatRes.data
    if (embedRes.code === 0) embeddingModels.value = embedRes.data
  } catch (error) {
    console.error('加载模型失败:', error)
  } finally {
    loading.value = false
  }
}

const configureModel = (model: ModelVO) => {
  configModel.value = model
  Object.assign(configForm, {
    temperature: model.config.temperature ?? 0.7,
    maxTokens: model.config.maxTokens ?? 4096,
    priority: model.priority ?? 1
  })
  showConfigDialog.value = true
}

const saveConfig = async () => {
  if (!configModel.value) return
  saving.value = true
  try {
    await ModelApi.configureModel(configModel.value.id, configForm)
    ElMessage.success('保存成功')
    showConfigDialog.value = false
    loadModels()
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

const toggleModelStatus = async (model: ModelVO, enable: boolean) => {
  try {
    if (enable) {
      await ModelApi.enableModel(model.id)
      ElMessage.success('已启用')
    } else {
      await ModelApi.disableModel(model.id)
      ElMessage.success('已禁用')
    }
    loadModels()
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

onMounted(() => {
  loadModels()
})
</script>

<style lang="scss" scoped>
.model-list {
  padding: 16px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    color: var(--el-text-color-primary);
  }

  .model-name-cell {
    display: flex;
    align-items: center;
  }

  .priority-text {
    color: var(--el-text-color-secondary);
  }

  .form-tip {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 4px;
  }

  :deep(.el-card) {
    background: var(--el-bg-color);
    border-color: var(--el-border-color-light);
  }

  :deep(.el-table) {
    --el-table-bg-color: var(--el-bg-color);
    --el-table-tr-bg-color: var(--el-bg-color);
    --el-table-header-bg-color: var(--el-fill-color-light);
  }
}
</style>
