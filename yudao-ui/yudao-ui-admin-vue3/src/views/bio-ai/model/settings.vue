<template>
  <div class="model-settings">
    <el-card>
      <template #header>
        <div class="header">
          <span>参数设置</span>
          <el-tag type="info" size="small">设置将应用于所有Bio AI功能</el-tag>
        </div>
      </template>

      <el-form :model="settings" label-width="140px" style="max-width: 700px">
        <el-divider content-position="left">
          <el-icon><ChatDotRound /></el-icon>
          对话参数
        </el-divider>
        
        <el-form-item label="默认 Temperature">
          <el-slider v-model="settings.defaultTemperature" :min="0" :max="2" :step="0.1" show-input style="width: 300px" />
          <div class="form-tip">控制生成内容的随机性。0 = 确定性输出，2 = 最随机</div>
        </el-form-item>

        <el-form-item label="默认 Max Tokens">
          <el-input-number v-model="settings.defaultMaxTokens" :min="100" :max="32000" :step="100" style="width: 200px" />
          <div class="form-tip">单次生成的最大token数量</div>
        </el-form-item>

        <el-form-item label="启用上下文">
          <el-switch v-model="settings.enableContext" active-text="开启" inactive-text="关闭" />
          <div class="form-tip">是否默认保留对话历史作为上下文</div>
        </el-form-item>

        <el-form-item label="上下文轮数" v-if="settings.enableContext">
          <el-input-number v-model="settings.contextRounds" :min="1" :max="20" style="width: 200px" />
          <div class="form-tip">保留最近多少轮对话作为上下文</div>
        </el-form-item>

        <el-divider content-position="left">
          <el-icon><Search /></el-icon>
          RAG检索参数
        </el-divider>

        <el-form-item label="默认 Top K">
          <el-input-number v-model="settings.defaultTopK" :min="1" :max="20" style="width: 200px" />
          <div class="form-tip">向量检索返回的文档数量</div>
        </el-form-item>

        <el-form-item label="相似度阈值">
          <el-slider v-model="settings.scoreThreshold" :min="0" :max="1" :step="0.05" show-input style="width: 300px" />
          <div class="form-tip">低于此阈值的检索结果将被过滤</div>
        </el-form-item>

        <el-divider content-position="left">
          <el-icon><Connection /></el-icon>
          模型降级与重试
        </el-divider>

        <el-form-item label="启用自动降级">
          <el-switch v-model="settings.enableFallback" active-text="开启" inactive-text="关闭" />
          <div class="form-tip">主模型失败时自动切换到备用模型</div>
        </el-form-item>

        <el-form-item label="重试次数">
          <el-input-number v-model="settings.retryCount" :min="0" :max="5" style="width: 200px" />
          <div class="form-tip">请求失败时的重试次数（0 = 不重试）</div>
        </el-form-item>

        <el-form-item label="请求超时">
          <el-input-number v-model="settings.requestTimeout" :min="10" :max="300" :step="10" style="width: 200px" />
          <span style="margin-left: 8px; color: var(--el-text-color-secondary)">秒</span>
          <div class="form-tip">单次请求的超时时间</div>
        </el-form-item>

        <el-divider />

        <el-form-item>
          <el-button type="primary" @click="saveSettings" :loading="saving">
            <el-icon><Check /></el-icon>
            保存设置
          </el-button>
          <el-button @click="resetSettings">
            <el-icon><RefreshLeft /></el-icon>
            重置默认
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ChatDotRound, Search, Connection, Check, RefreshLeft } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

defineOptions({ name: 'BioAiModelSettings' })

const saving = ref(false)

const settings = reactive({
  defaultTemperature: 0.7,
  defaultMaxTokens: 4096,
  enableContext: true,
  contextRounds: 5,
  defaultTopK: 5,
  scoreThreshold: 0.5,
  enableFallback: true,
  retryCount: 2,
  requestTimeout: 60
})

const defaultSettings = { ...settings }

const loadSettings = () => {
  // TODO: 从后端加载设置
  const saved = localStorage.getItem('bio-ai-settings')
  if (saved) {
    Object.assign(settings, JSON.parse(saved))
  }
}

const saveSettings = async () => {
  saving.value = true
  try {
    // TODO: 保存到后端
    localStorage.setItem('bio-ai-settings', JSON.stringify(settings))
    ElMessage.success('保存成功')
  } catch (error) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

const resetSettings = () => {
  Object.assign(settings, defaultSettings)
  ElMessage.info('已重置为默认值')
}

onMounted(() => {
  loadSettings()
})
</script>

<style lang="scss" scoped>
.model-settings {
  padding: 16px;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  :deep(.el-divider__text) {
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .form-tip {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 4px;
    line-height: 1.5;
  }
}
</style>
