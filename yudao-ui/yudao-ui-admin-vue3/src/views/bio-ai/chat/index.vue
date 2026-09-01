<template>
  <div class="bio-ai-chat">
    <!-- 左侧会话列表 -->
    <div class="conversation-sidebar">
      <div class="sidebar-header">
        <span>历史会话</span>
        <el-button type="primary" size="small" @click="newConversation">
          <el-icon><Plus /></el-icon>
          新建
        </el-button>
      </div>
      <div class="conversation-list">
        <div
          v-for="conv in conversations"
          :key="conv.id"
          :class="['conversation-item', { active: conversationId === conv.id }]"
          @click="loadConversation(conv.id)"
        >
          <div class="conv-title">{{ conv.title || '新对话' }}</div>
          <div class="conv-info">
            <span>{{ conv.messageCount || 0 }}条消息</span>
            <el-icon class="delete-btn" @click.stop="deleteConv(conv.id)"><Delete /></el-icon>
          </div>
        </div>
        <div v-if="conversations.length === 0" class="no-conversations">
          暂无会话记录
        </div>
      </div>
    </div>
    
    <!-- 右侧聊天区域 -->
    <el-card class="chat-container">
      <!-- 顶部工具栏 -->
      <template #header>
        <div class="chat-header">
          <div class="header-left">
            <el-icon><ChatDotRound /></el-icon>
            <span class="title">智能对话</span>
          </div>
          <div class="header-right">
            <el-select
              v-model="selectedKnowledgeBases"
              multiple
              collapse-tags
              collapse-tags-tooltip
              placeholder="选择知识库"
              style="width: 240px; margin-right: 12px"
            >
              <el-option
                v-for="kb in knowledgeBases"
                :key="kb.id"
                :label="kb.name"
                :value="kb.id"
              />
            </el-select>
            <el-select
              v-model="selectedModel"
              placeholder="选择模型"
              style="width: 180px"
            >
              <el-option
                v-for="model in models"
                :key="model.id"
                :label="model.name"
                :value="model.id"
              />
            </el-select>

            <el-divider direction="vertical" />
            <el-button text type="primary" @click="copyConversation">
              <el-icon><DocumentCopy /></el-icon>
              复制
            </el-button>
            <el-button text type="primary" @click="exportConversation">
              <el-icon><Download /></el-icon>
              导出
            </el-button>
          </div>
        </div>
      </template>

      <!-- 消息列表 -->
      <div ref="messagesContainer" class="messages-container">
        <div v-if="messages.length === 0" class="empty-state">
          <el-icon :size="64" :color="'var(--el-text-color-placeholder)'"><ChatDotRound /></el-icon>
          <p>开始一个新对话</p>
          <p class="tip">选择知识库后，可以基于知识库内容进行智能问答</p>
        </div>
        <div v-else class="messages-list">
          <div
            v-for="(msg, index) in messages"
            :key="index"
            :class="['message-item', msg.role]"
          >
            <div class="message-avatar">
              <el-avatar v-if="msg.role === 'user'" :size="36" icon="User" />
              <el-avatar v-else :size="36" icon="Cpu" style="background-color: var(--el-color-primary)" />
            </div>
            <div class="message-content">
              <div class="message-text">
                <MarkdownRenderer :content="msg.content" />
              </div>
              <div class="message-actions">
                <el-button text size="small" @click="copyMessage(msg.content)">
                  <el-icon><DocumentCopy /></el-icon>
                  复制
                </el-button>
              </div>
              <div v-if="msg.sources && msg.sources.length > 0" class="message-sources">
                <el-collapse>
                  <el-collapse-item title="来源引用" name="sources">
                    <div
                      v-for="(source, sIndex) in msg.sources"
                      :key="sIndex"
                      class="source-item"
                    >
                      <el-tag size="small" type="info">{{ source.filename }}</el-tag>
                      <span class="source-score">相似度: {{ (source.score * 100).toFixed(1) }}%</span>
                      <p class="source-content">{{ source.content }}</p>
                    </div>
                  </el-collapse-item>
                </el-collapse>
              </div>
            </div>
          </div>
          <div v-if="isGenerating" class="message-item assistant">
            <div class="message-avatar">
              <el-avatar :size="36" icon="Cpu" style="background-color: var(--el-color-primary)" />
            </div>
            <div class="message-content">
              <div class="message-text">
                <MarkdownRenderer :content="streamingContent" />
                <span class="cursor">▌</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 输入区域 -->
      <div class="input-container">
        <div class="input-options">
          <el-checkbox v-model="useRag">启用RAG</el-checkbox>
          <el-checkbox v-model="enableContext">保留上下文</el-checkbox>
          <el-checkbox v-model="showSources">显示来源</el-checkbox>
        </div>
        <div class="input-box">
          <el-input
            v-model="inputMessage"
            type="textarea"
            :rows="3"
            placeholder="输入您的问题..."
            :disabled="isGenerating"
            @keydown.enter.ctrl="sendMessage"
          />
          <div class="input-actions">
            <el-button v-if="isGenerating" type="danger" @click="stopGeneration">
              <el-icon><VideoPause /></el-icon>
              停止
            </el-button>
            <el-button
              v-else
              type="primary"
              :disabled="!inputMessage.trim()"
              @click="sendMessage"
            >
              <el-icon><Promotion /></el-icon>
              发送
            </el-button>
          </div>
        </div>
        <div class="input-tip">Ctrl + Enter 发送消息</div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import { ChatDotRound, VideoPause, Promotion, Plus, Delete, DocumentCopy, Download } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { MessageVO, KnowledgeBaseVO, ModelVO, ConversationVO } from '@/api/bio-ai/types'
import { ChatApi, KnowledgeApi, ModelApi } from '@/api/bio-ai'
import MarkdownRenderer from '@/components/bio-ai/MarkdownRenderer.vue'

defineOptions({ name: 'BioAiChat' })

// 状态
const messages = ref<MessageVO[]>([])
const inputMessage = ref('')
const isGenerating = ref(false)
const streamingContent = ref('')
const conversationId = ref<string>()
const messagesContainer = ref<HTMLElement>()
const conversations = ref<ConversationVO[]>([])

// 配置
const selectedKnowledgeBases = ref<string[]>([])
const selectedModel = ref('')
const useRag = ref(true)
const enableContext = ref(true)
const showSources = ref(true)

// 数据
const knowledgeBases = ref<KnowledgeBaseVO[]>([])
const models = ref<ModelVO[]>([])

// 控制器
let abortController: AbortController | null = null

const copyMessage = async (content: string) => {
  try {
    await navigator.clipboard.writeText(content || '')
    ElMessage.success('已复制')
  } catch (error) {
    ElMessage.error('复制失败')
  }
}

const copyConversation = async () => {
  const text = messages.value
    .map((m) => {
      const role = m.role === 'user' ? '用户' : '助手'
      return `## ${role}\n\n${m.content || ''}`
    })
    .join('\n\n---\n\n')

  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制')
  } catch (error) {
    ElMessage.error('复制失败')
  }
}

const exportConversation = () => {
  const text = messages.value
    .map((m) => {
      const role = m.role === 'user' ? '用户' : '助手'
      return `## ${role}\n\n${m.content || ''}`
    })
    .join('\n\n---\n\n')
  const blob = new Blob([text], { type: 'text/markdown;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `bio-ai-chat-${new Date().toISOString().slice(0, 10)}.md`
  a.click()
  URL.revokeObjectURL(url)
}

// 滚动到底部
const scrollToBottom = () => {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

// 发送消息
const sendMessage = async () => {
  if (!inputMessage.value.trim() || isGenerating.value) return

  const userMessage = inputMessage.value.trim()
  inputMessage.value = ''

  // 添加用户消息
  messages.value.push({
    id: Date.now().toString(),
    conversationId: conversationId.value || '',
    role: 'user',
    content: userMessage,
    createdAt: new Date().toISOString()
  })
  scrollToBottom()

  // 开始生成
  isGenerating.value = true
  streamingContent.value = ''

  let collectedSources: any[] = []

  try {
    abortController = ChatApi.sendMessageStream(
      {
        message: userMessage,
        conversationId: conversationId.value,
        knowledgeBaseIds: selectedKnowledgeBases.value,
        modelId: selectedModel.value,
        stream: true,
        useRag: useRag.value,
        enableContext: enableContext.value
      },
      (content, sources, meta) => {
        streamingContent.value += content
        if (sources?.length) {
          collectedSources = sources
        }
        if (meta?.conversation_id && !conversationId.value) {
          conversationId.value = meta.conversation_id
        }
        scrollToBottom()
      },
      (error) => {
        ElMessage.error(`对话出错: ${error.message}`)
        isGenerating.value = false
      },
      (fullContent) => {
        // 完成后添加助手消息
        messages.value.push({
          id: Date.now().toString(),
          conversationId: conversationId.value || '',
          role: 'assistant',
          content: fullContent,
          sources: showSources.value ? collectedSources : undefined,
          createdAt: new Date().toISOString()
        })
        isGenerating.value = false
        streamingContent.value = ''
        scrollToBottom()
      }
    )
  } catch (error: any) {
    ElMessage.error(`发送失败: ${error.message}`)
    isGenerating.value = false
  }
}

// 停止生成
const stopGeneration = () => {
  if (abortController) {
    ChatApi.stopGeneration(abortController)
    abortController = null
  }
  if (streamingContent.value) {
    messages.value.push({
      id: Date.now().toString(),
      conversationId: conversationId.value || '',
      role: 'assistant',
      content: streamingContent.value + '\n\n*[生成已停止]*',
      createdAt: new Date().toISOString()
    })
  }
  isGenerating.value = false
  streamingContent.value = ''
}

// 加载知识库列表
const loadKnowledgeBases = async () => {
  try {
    const res = await KnowledgeApi.getKnowledgeBaseList()
    // axios配置已经提取了res.data，所以res可能是数组或{code, data}对象
    if (Array.isArray(res)) {
      knowledgeBases.value = res
    } else if (res && (res.code === 0 || res.code === 200)) {
      knowledgeBases.value = res.data || []
    } else if (res && res.data) {
      knowledgeBases.value = res.data
    }
  } catch (error) {
    console.error('加载知识库失败:', error)
  }
}

// 加载模型列表
const loadModels = async () => {
  try {
    const res = await ModelApi.getChatModels()
    // axios配置已经提取了res.data，所以res可能是数组或{code, data}对象
    let modelList: ModelVO[] = []
    if (Array.isArray(res)) {
      modelList = res
    } else if (res && (res.code === 0 || res.code === 200)) {
      modelList = res.data || []
    } else if (res && res.data) {
      modelList = res.data
    }
    models.value = modelList
    if (modelList.length > 0) {
      selectedModel.value = modelList[0].id
    }
  } catch (error) {
    console.error('加载模型失败:', error)
  }
}

// 加载会话列表
const loadConversations = async () => {
  try {
    const res = await ChatApi.getConversationList()
    // axios配置已经提取了res.data，所以res可能是数组或{code, data}对象
    if (Array.isArray(res)) {
      conversations.value = res
    } else if (res && (res.code === 0 || res.code === 200)) {
      conversations.value = res.data || []
    } else if (res && res.data) {
      conversations.value = res.data
    }
  } catch (error) {
    console.error('加载会话列表失败:', error)
  }
}

// 加载会话详情
const loadConversation = async (id: string) => {
  try {
    const res = await ChatApi.getConversation(id) as any
    // axios配置可能已提取res.data，处理多种响应格式
    let convData: any = null
    if (res && res.messages) {
      // res本身就是会话数据
      convData = res
    } else if (res && (res.code === 0 || res.code === 200) && res.data) {
      convData = res.data
    } else if (res && res.data) {
      convData = res.data
    }
    
    if (convData) {
      conversationId.value = id
      messages.value = convData.messages || []
      scrollToBottom()
    }
  } catch (error) {
    console.error('加载会话失败:', error)
  }
}

// 新建会话
const newConversation = () => {
  conversationId.value = undefined
  messages.value = []
}

// 删除会话
const deleteConv = async (id: string) => {
  try {
    await ElMessageBox.confirm('确定删除该会话?', '提示', { type: 'warning' })
    const res = await ChatApi.deleteConversation(id) as any
    // 兼容多种响应格式
    if (res === true || res?.data === true || res?.code === 0 || res?.code === 200) {
      ElMessage.success('删除成功')
      if (conversationId.value === id) {
        newConversation()
      }
      loadConversations()
    } else {
      ElMessage.error(res?.msg || '删除失败')
    }
  } catch (error: any) {
    if (error !== 'cancel') {
      console.error('删除会话失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

onMounted(() => {
  loadKnowledgeBases()
  loadModels()
  loadConversations()
})
</script>

<style lang="scss" scoped>
.bio-ai-chat {
  height: calc(100vh - 120px);
  padding: 16px;
  display: flex;
  gap: 16px;

  .conversation-sidebar {
    width: 260px;
    background: var(--el-bg-color);
    border-radius: 8px;
    box-shadow: var(--el-box-shadow-light);
    border: 1px solid var(--el-border-color-light);
    display: flex;
    flex-direction: column;

    .sidebar-header {
      padding: 16px;
      border-bottom: 1px solid var(--el-border-color-light);
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-weight: 500;
      color: var(--el-text-color-primary);
    }

    .conversation-list {
      flex: 1;
      overflow-y: auto;
      padding: 8px;

      .conversation-item {
        padding: 12px;
        border-radius: 6px;
        cursor: pointer;
        margin-bottom: 4px;
        transition: background 0.2s;
        color: var(--el-text-color-primary);

        &:hover {
          background: var(--el-fill-color-light);
        }

        &.active {
          background: var(--el-color-primary-light-9);
          border-left: 3px solid var(--el-color-primary);
        }

        .conv-title {
          font-size: 14px;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }

        .conv-info {
          font-size: 12px;
          color: var(--el-text-color-secondary);
          margin-top: 4px;
          display: flex;
          justify-content: space-between;
          align-items: center;

          .delete-btn {
            opacity: 0;
            transition: opacity 0.2s;
            color: var(--el-color-danger);
            cursor: pointer;
          }
        }

        &:hover .conv-info .delete-btn {
          opacity: 1;
        }
      }

      .no-conversations {
        text-align: center;
        color: var(--el-text-color-secondary);
        padding: 20px;
        font-size: 14px;
      }
    }
  }

  .chat-container {
    flex: 1;
    height: 100%;
    display: flex;
    flex-direction: column;

    :deep(.el-card__header) {
      padding: 12px 20px;
      border-bottom: 1px solid var(--el-border-color-light);
    }

    :deep(.el-card__body) {
      flex: 1;
      display: flex;
      flex-direction: column;
      padding: 0;
      overflow: hidden;
    }
  }

  .chat-header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .header-left {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 16px;
      font-weight: 500;
      color: var(--el-text-color-primary);
    }
  }

  .messages-container {
    flex: 1;
    overflow-y: auto;
    padding: 20px;
    background: var(--el-bg-color-page);

    .empty-state {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      height: 100%;
      color: var(--el-text-color-secondary);

      p {
        margin: 8px 0;
      }

      .tip {
        font-size: 12px;
        color: var(--el-text-color-placeholder);
      }
    }

    .message-item {
      display: flex;
      gap: 12px;
      margin-bottom: 20px;

      &.user {
        flex-direction: row-reverse;

        .message-content {
          align-items: flex-end;
        }

        .message-text {
          background-color: var(--el-color-primary-light-9);
          border: 1px solid var(--el-color-primary-light-7);
        }
      }

      .message-content {
        display: flex;
        flex-direction: column;
        max-width: 70%;
      }

      .message-text {
        padding: 12px 16px;
        background-color: var(--el-fill-color);
        border-radius: 8px;
        line-height: 1.6;
        color: var(--el-text-color-primary);
        border: 1px solid var(--el-border-color-lighter);

        :deep(p) {
          margin: 0 0 8px 0;

          &:last-child {
            margin-bottom: 0;
          }
        }

        .cursor {
          animation: blink 1s infinite;
        }

        @keyframes blink {
          0%, 50% { opacity: 1; }
          51%, 100% { opacity: 0; }
        }
      }

      .message-actions {
        margin-top: 4px;
        display: flex;
        justify-content: flex-end;
      }

      .message-sources {
        margin-top: 8px;
        
        .source-item {
          padding: 8px;
          background-color: var(--el-fill-color-light);
          border-radius: 4px;
          margin-bottom: 8px;
          border: 1px solid var(--el-border-color-lighter);

          .source-score {
            margin-left: 8px;
            font-size: 12px;
            color: var(--el-text-color-secondary);
          }

          .source-content {
            margin-top: 8px;
            font-size: 13px;
            color: var(--el-text-color-regular);
            line-height: 1.5;
          }
        }
      }
    }
  }

  .input-container {
    border-top: 1px solid var(--el-border-color-light);
    padding: 16px 20px;
    background: var(--el-bg-color);

    .input-options {
      margin-bottom: 12px;

      :deep(.el-checkbox) {
        margin-right: 20px;
      }
    }

    .input-box {
      display: flex;
      gap: 12px;

      :deep(.el-textarea) {
        flex: 1;
      }

      .input-actions {
        display: flex;
        align-items: flex-end;
      }
    }

    .input-tip {
      margin-top: 8px;
      font-size: 12px;
      color: var(--el-text-color-placeholder);
    }
  }
}
</style>
