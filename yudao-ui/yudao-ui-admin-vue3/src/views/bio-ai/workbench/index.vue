<template>
  <div class="bio-ai-workbench">
    <!-- Connection Guard -->
    <ConnectionGuard />
    
    <div class="workbench-layout">
      <!-- Left Sidebar: Sessions & Knowledge Bases -->
      <div class="left-sidebar" :class="{ collapsed: leftCollapsed }">
        <div class="sidebar-toggle" @click="leftCollapsed = !leftCollapsed">
          <el-icon><ArrowLeft v-if="!leftCollapsed" /><ArrowRight v-else /></el-icon>
        </div>
        
        <template v-if="!leftCollapsed">
          <!-- Session List -->
          <div class="sidebar-section">
            <div class="section-header">
              <span>会话列表</span>
              <el-button size="small" type="primary" text @click="newConversation">
                <el-icon><Plus /></el-icon>
              </el-button>
            </div>
            <div class="conversation-list">
              <div
                v-for="conv in conversations"
                :key="conv.id"
                :class="['conv-item', { active: currentConvId === conv.id }]"
                @click="selectConversation(conv.id)"
              >
                <el-icon><ChatDotRound /></el-icon>
                <span class="conv-title">{{ conv.title || '新对话' }}</span>
              </div>
              <div v-if="conversations.length === 0" class="empty-hint">
                暂无会话
              </div>
            </div>
          </div>
          
          <!-- Quick Access -->
          <div class="sidebar-section">
            <div class="section-header">
              <span>快速入口</span>
            </div>
            <div class="quick-links">
              <div class="quick-link" @click="switchMode('chat')">
                <el-icon><ChatLineSquare /></el-icon>
                <span>智能对话</span>
              </div>
              <div class="quick-link" @click="switchMode('data-chat')">
                <el-icon><DataAnalysis /></el-icon>
                <span>数据问答</span>
              </div>
              <div class="quick-link" @click="switchMode('workflow')">
                <el-icon><Share /></el-icon>
                <span>工作流</span>
              </div>
            </div>
          </div>
          
          <!-- Knowledge Bases Quick Switch -->
          <div class="sidebar-section">
            <div class="section-header">
              <span>知识库</span>
              <el-button size="small" text @click="$router.push('/bio-ai/knowledge')">
                管理
              </el-button>
            </div>
            <div class="kb-list">
              <div
                v-for="kb in knowledgeBases"
                :key="kb.id"
                :class="['kb-item', { active: selectedKbs.includes(kb.id) }]"
                @click="toggleKb(kb.id)"
              >
                <el-checkbox :model-value="selectedKbs.includes(kb.id)" @click.stop />
                <span class="kb-name">{{ kb.name }}</span>
                <el-tag size="small" type="info">{{ kb.documentCount || 0 }}</el-tag>
              </div>
            </div>
          </div>
        </template>
      </div>
      
      <!-- Main Content Area -->
      <div class="main-content">
        <!-- Mode Tabs -->
        <div class="mode-tabs">
          <el-radio-group v-model="currentMode" size="default">
            <el-radio-button value="chat">
              <el-icon><ChatLineSquare /></el-icon>
              智能对话
            </el-radio-button>
            <el-radio-button value="data-chat">
              <el-icon><DataAnalysis /></el-icon>
              数据问答
            </el-radio-button>
            <el-radio-button value="workflow">
              <el-icon><Share /></el-icon>
              工作流
            </el-radio-button>
          </el-radio-group>
          
          <div class="mode-actions">
            <ModelSelectorEnhanced v-model="selectedModel" />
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
        
        <!-- Chat Mode -->
        <div v-if="currentMode === 'chat'" class="chat-area">
          <div ref="messagesRef" class="messages-container">
            <div v-if="messages.length === 0" class="empty-state">
              <el-icon :size="48"><ChatDotRound /></el-icon>
              <h3>开始新对话</h3>
              <p>选择知识库后，可以基于知识库内容进行智能问答</p>
            </div>
            <template v-else>
              <div
                v-for="(msg, index) in messages"
                :key="index"
                :class="['message', msg.role]"
              >
                <div class="message-avatar">
                  <el-avatar v-if="msg.role === 'user'" :size="32" icon="User" />
                  <el-avatar v-else :size="32" icon="Cpu" style="background: var(--el-color-primary)" />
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
                    <el-tag
                      v-if="msg.role === 'assistant'"
                      size="small"
                      effect="plain"
                      class="debug-citations"
                    >
                      引用: {{ msg.sources?.length || 0 }}
                    </el-tag>
                  </div>
                  <div v-if="msg.sources?.length" class="message-citations">
                    <el-button size="small" text @click="showCitations(msg.sources)">
                      <el-icon><Document /></el-icon>
                      {{ msg.sources.length }} 个引用
                    </el-button>
                  </div>
                </div>
              </div>
              <!-- Streaming message -->
              <div v-if="isStreaming" class="message assistant">
                <div class="message-avatar">
                  <el-avatar :size="32" icon="Cpu" style="background: var(--el-color-primary)" />
                </div>
                <div class="message-content">
                  <div class="message-text">
                    <MarkdownRenderer :content="streamingContent" />
                    <span class="cursor">▌</span>
                  </div>
                </div>
              </div>
            </template>
          </div>
          
          <!-- Input Area -->
          <div class="input-area">
            <el-input
              v-model="inputMessage"
              type="textarea"
              :rows="3"
              placeholder="输入您的问题... (Ctrl+Enter 发送)"
              :disabled="isStreaming"
              @keydown.ctrl.enter="sendMessage"
            />
            <div class="input-actions">
              <el-button v-if="isStreaming" type="danger" @click="stopStreaming">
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
        </div>
        
        <!-- Data Chat Mode -->
        <div v-else-if="currentMode === 'data-chat'" class="data-chat-area">
          <DataChatPanel
            :datasource-id="selectedDatasource"
            @sql-executed="handleSqlExecuted"
            @chart-generated="handleChartGenerated"
          />
        </div>
        
        <!-- Workflow Mode -->
        <div v-else-if="currentMode === 'workflow'" class="workflow-area">
          <WorkflowPanel @execution-update="handleWorkflowUpdate" />
        </div>
      </div>
      
      <!-- Right Sidebar: Context & Citations -->
      <div class="right-sidebar" :class="{ collapsed: rightCollapsed }">
        <div class="sidebar-toggle" @click="rightCollapsed = !rightCollapsed">
          <el-icon><ArrowRight v-if="!rightCollapsed" /><ArrowLeft v-else /></el-icon>
        </div>
        
        <template v-if="!rightCollapsed">
          <el-tabs v-model="rightTab" class="right-tabs">
            <el-tab-pane label="上下文" name="context">
              <ContextControl v-model="contextSettings" @change="handleContextChange" />
            </el-tab-pane>
            <el-tab-pane label="引用" name="citations">
              <CitationsPanel :citations="currentCitations" @click="handleCitationClick" />
            </el-tab-pane>
            <el-tab-pane label="任务" name="jobs">
              <JobsPanel />
            </el-tab-pane>
            <el-tab-pane v-if="currentMode === 'data-chat'" label="SQL" name="sql">
              <div class="sql-panel">
                <div class="section-title">生成的 SQL</div>
                <div class="sql-code">
                  <pre>{{ currentSql || '暂无 SQL' }}</pre>
                </div>
                <div v-if="sqlStats" class="sql-stats">
                  <el-tag size="small" type="info">{{ sqlStats.rowCount }} 行</el-tag>
                  <el-tag size="small" type="success">{{ sqlStats.executionMs }}ms</el-tag>
                </div>
              </div>
            </el-tab-pane>
          </el-tabs>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import {
  ArrowLeft, ArrowRight, Plus, ChatDotRound, ChatLineSquare,
  DataAnalysis, Share, Document, VideoPause, Promotion, DocumentCopy, Download
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

import ConnectionGuard from '@/components/bio-ai/ConnectionGuard.vue'
import ContextControl from '@/components/bio-ai/ContextControl.vue'
import CitationsPanel from '@/components/bio-ai/CitationsPanel.vue'
import JobsPanel from '@/components/bio-ai/JobsPanel.vue'
import ModelSelectorEnhanced from '@/components/bio-ai/ModelSelectorEnhanced.vue'
import DataChatPanel from './components/DataChatPanel.vue'
import WorkflowPanel from './components/WorkflowPanel.vue'
import MarkdownRenderer from '@/components/bio-ai/MarkdownRenderer.vue'

import { ChatApi, KnowledgeApi } from '@/api/bio-ai'
import type { Citation } from '@/components/bio-ai/CitationsPanel.vue'

defineOptions({ name: 'BioAiWorkbench' })

// Layout state
const leftCollapsed = ref(false)
const rightCollapsed = ref(false)
const rightTab = ref('context')

// Mode
const currentMode = ref<'chat' | 'data-chat' | 'workflow'>('chat')

// Conversations
const conversations = ref<any[]>([])
const currentConvId = ref<string>()
const messages = ref<any[]>([])

// Knowledge bases
const knowledgeBases = ref<any[]>([])
const selectedKbs = ref<string[]>([])

// Chat state
const inputMessage = ref('')
const isStreaming = ref(false)
const streamingContent = ref('')
const messagesRef = ref<HTMLElement>()
let abortController: AbortController | null = null

// Model
const selectedModel = ref('')

// Context settings (persisted in localStorage)
const CTX_SETTINGS_KEY = 'bio-ai-workbench-context-settings'
const defaultContextSettings = () => ({
  knowledgeBaseIds: [] as string[],
  settings: {
    enableRag: true,
    enableWiki: true,
    ragLevel: 'medium' as const,
    topK: 5,
    showCitations: true,
    showChunks: false,
    enableContext: true
  }
})
const loadContextSettings = () => {
  try {
    const raw = localStorage.getItem(CTX_SETTINGS_KEY)
    if (raw) {
      const parsed = JSON.parse(raw)
      const defaults = defaultContextSettings()
      return {
        knowledgeBaseIds: parsed.knowledgeBaseIds || defaults.knowledgeBaseIds,
        settings: { ...defaults.settings, ...(parsed.settings || {}) }
      }
    }
  } catch (_e) { /* ignore */ }
  return defaultContextSettings()
}
const contextSettings = ref(loadContextSettings())

// Citations
const currentCitations = ref<Citation[]>([])

// Data chat state
const selectedDatasource = ref('')
const currentSql = ref('')
const sqlStats = ref<{ rowCount: number; executionMs: number } | null>(null)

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
  a.download = `bio-ai-workbench-${new Date().toISOString().slice(0, 10)}.md`
  a.click()
  URL.revokeObjectURL(url)
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}

const loadConversations = async () => {
  try {
    const res: any = await ChatApi.getConversationList()
    conversations.value = Array.isArray(res) ? res : (res?.data || [])
  } catch (error) {
    console.error('Failed to load conversations:', error)
  }
}

const loadKnowledgeBases = async () => {
  try {
    const res: any = await KnowledgeApi.getKnowledgeBaseList()
    knowledgeBases.value = Array.isArray(res) ? res : (res?.data || [])
  } catch (error) {
    console.error('Failed to load knowledge bases:', error)
  }
}

const newConversation = () => {
  currentConvId.value = undefined
  messages.value = []
  currentCitations.value = []
}

const selectConversation = async (id: string) => {
  currentConvId.value = id
  try {
    const res: any = await ChatApi.getConversation(id)
    const data = res?.messages ? res : res?.data
    if (data) {
      messages.value = data.messages || []
      scrollToBottom()
    }
  } catch (error) {
    console.error('Failed to load conversation:', error)
  }
}

const toggleKb = (kbId: string) => {
  const index = selectedKbs.value.indexOf(kbId)
  if (index >= 0) {
    selectedKbs.value.splice(index, 1)
  } else {
    selectedKbs.value.push(kbId)
  }
  contextSettings.value.knowledgeBaseIds = selectedKbs.value
}

const switchMode = (mode: 'chat' | 'data-chat' | 'workflow') => {
  currentMode.value = mode
}

const sendMessage = async () => {
  if (!inputMessage.value.trim() || isStreaming.value) return
  
  const userMessage = inputMessage.value.trim()
  inputMessage.value = ''
  
  messages.value.push({
    role: 'user',
    content: userMessage,
    timestamp: new Date().toISOString()
  })
  scrollToBottom()
  
  isStreaming.value = true
  streamingContent.value = ''
  
  let collectedSources: any[] = []
  let receivedConversationId: string | undefined
  
  try {
    abortController = ChatApi.sendMessageStream(
      {
        message: userMessage,
        conversationId: currentConvId.value,
        knowledgeBaseIds: selectedKbs.value,
        modelId: selectedModel.value,
        stream: true,
        useRag: contextSettings.value.settings.enableRag,
        useWiki: contextSettings.value.settings.enableWiki,
        enableContext: contextSettings.value.settings.enableContext,
        topK: contextSettings.value.settings.topK
      },
      (content, sources, meta) => {
        streamingContent.value += content
        if (sources?.length) {
          collectedSources = sources
        }
        if (meta?.conversation_id) {
          receivedConversationId = meta.conversation_id
          currentConvId.value = meta.conversation_id
        }
        scrollToBottom()
      },
      (error) => {
        ElMessage.error(`对话出错: ${error.message}`)
        isStreaming.value = false
      },
      (fullContent) => {
        if (receivedConversationId) {
          currentConvId.value = receivedConversationId
        }
        messages.value.push({
          role: 'assistant',
          content: fullContent,
          sources: collectedSources,
          timestamp: new Date().toISOString()
        })
        if (collectedSources?.length && contextSettings.value.settings.showCitations) {
          currentCitations.value = collectedSources
          rightTab.value = 'citations'
        } else if (
          contextSettings.value.settings.enableRag &&
          (selectedKbs.value?.length || 0) > 0 &&
          contextSettings.value.settings.showCitations
        ) {
          ElMessage.warning({
            message: '已启用知识库检索，但未返回引用来源。\n请检查：1) Qdrant 向量数据库是否启动 2) 文档是否已处理入库 3) 租户ID是否一致',
            duration: 8000,
            showClose: true
          })
        }
        isStreaming.value = false
        streamingContent.value = ''
        scrollToBottom()
      }
    )
  } catch (error: any) {
    ElMessage.error(`发送失败: ${error.message}`)
    isStreaming.value = false
  }
}

const stopStreaming = () => {
  if (abortController) {
    ChatApi.stopGeneration(abortController)
    abortController = null
  }
  if (streamingContent.value) {
    messages.value.push({
      role: 'assistant',
      content: streamingContent.value + '\n\n*[已停止]*',
      timestamp: new Date().toISOString()
    })
  }
  isStreaming.value = false
  streamingContent.value = ''
}

const showCitations = (sources: Citation[]) => {
  currentCitations.value = sources
  rightTab.value = 'citations'
  rightCollapsed.value = false
}

const handleCitationClick = (citation: Citation) => {
  console.log('Citation clicked:', citation)
}

const handleContextChange = (value: any) => {
  selectedKbs.value = value.knowledgeBaseIds
  try {
    localStorage.setItem(CTX_SETTINGS_KEY, JSON.stringify(value))
  } catch (_e) { /* storage quota errors ignored */ }
}

const handleSqlExecuted = (data: { sql: string; rowCount: number; executionMs: number }) => {
  currentSql.value = data.sql
  sqlStats.value = { rowCount: data.rowCount, executionMs: data.executionMs }
  rightTab.value = 'sql'
}

const handleChartGenerated = (chartConfig: any) => {
  console.log('Chart generated:', chartConfig)
}

const handleWorkflowUpdate = (execution: any) => {
  console.log('Workflow update:', execution)
}

onMounted(() => {
  loadConversations()
  loadKnowledgeBases()
})
</script>

<style lang="scss" scoped>
.bio-ai-workbench {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  background: var(--el-bg-color-page);
}

.workbench-layout {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.left-sidebar,
.right-sidebar {
  width: 280px;
  background: var(--el-bg-color);
  border-right: 1px solid var(--el-border-color-light);
  display: flex;
  flex-direction: column;
  transition: width 0.3s;
  position: relative;
  
  &.collapsed {
    width: 40px;
  }
  
  .sidebar-toggle {
    position: absolute;
    top: 50%;
    right: -12px;
    transform: translateY(-50%);
    width: 24px;
    height: 48px;
    background: var(--el-bg-color);
    border: 1px solid var(--el-border-color-light);
    border-radius: 0 8px 8px 0;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    z-index: 10;
    
    &:hover {
      background: var(--el-fill-color-light);
    }
  }
}

.right-sidebar {
  border-right: none;
  border-left: 1px solid var(--el-border-color-light);
  
  .sidebar-toggle {
    right: auto;
    left: -12px;
    border-radius: 8px 0 0 8px;
  }
}

.sidebar-section {
  padding: 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  
  .section-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    font-size: 12px;
    font-weight: 500;
    color: var(--el-text-color-secondary);
    margin-bottom: 8px;
  }
}

.conversation-list {
  .conv-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 12px;
    border-radius: 6px;
    cursor: pointer;
    font-size: 13px;
    
    &:hover {
      background: var(--el-fill-color-light);
    }
    
    &.active {
      background: var(--el-color-primary-light-9);
      color: var(--el-color-primary);
    }
    
    .conv-title {
      flex: 1;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }
  
  .empty-hint {
    text-align: center;
    color: var(--el-text-color-placeholder);
    font-size: 12px;
    padding: 16px;
  }
}

.quick-links {
  .quick-link {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 12px;
    border-radius: 6px;
    cursor: pointer;
    font-size: 13px;
    
    &:hover {
      background: var(--el-fill-color-light);
    }
  }
}

.kb-list {
  .kb-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 6px 8px;
    border-radius: 4px;
    cursor: pointer;
    font-size: 12px;
    
    &:hover {
      background: var(--el-fill-color-light);
    }
    
    &.active {
      background: var(--el-color-primary-light-9);
    }
    
    .kb-name {
      flex: 1;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }
}

.main-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  
  .mode-tabs {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    background: var(--el-bg-color);
    border-bottom: 1px solid var(--el-border-color-light);
  }

  .mode-actions {
    display: flex;
    align-items: center;
    gap: 8px;
  }
}

.chat-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  
  .messages-container {
    flex: 1;
    overflow-y: auto;
    padding: 20px;
    
    .empty-state {
      height: 100%;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      color: var(--el-text-color-secondary);
      
      h3 {
        margin: 16px 0 8px;
      }
      
      p {
        font-size: 13px;
      }
    }
  }
  
  .message {
    display: flex;
    gap: 12px;
    margin-bottom: 20px;
    
    &.user {
      flex-direction: row-reverse;
      
      .message-content {
        align-items: flex-end;
      }
      
      .message-text {
        background: var(--el-color-primary-light-9);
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
      background: var(--el-fill-color);
      border-radius: 8px;
      line-height: 1.6;
      border: 1px solid var(--el-border-color-lighter);
      
      .cursor {
        animation: blink 1s infinite;
      }
    }

    .message-actions {
      margin-top: 4px;
      display: flex;
      align-items: center;
      justify-content: flex-end;
      gap: 8px;

      .debug-citations {
        font-size: 11px;
        color: var(--el-text-color-secondary);
      }
    }
    
    .message-citations {
      margin-top: 4px;
    }
  }
  
  .input-area {
    padding: 16px;
    background: var(--el-bg-color);
    border-top: 1px solid var(--el-border-color-light);
    
    .input-actions {
      display: flex;
      justify-content: flex-end;
      margin-top: 12px;
    }
  }
}

.data-chat-area,
.workflow-area {
  flex: 1;
  overflow: auto;
  padding: 16px;
}

.right-tabs {
  height: 100%;
  
  :deep(.el-tabs__content) {
    height: calc(100% - 40px);
    overflow: auto;
  }
  
  :deep(.el-tab-pane) {
    height: 100%;
  }
}

.sql-panel {
  padding: 16px;
  
  .section-title {
    font-size: 13px;
    font-weight: 500;
    margin-bottom: 12px;
  }
  
  .sql-code {
    background: var(--el-fill-color-darker);
    border-radius: 8px;
    padding: 12px;
    
    pre {
      color: var(--el-text-color-primary);
      font-family: 'Monaco', 'Menlo', monospace;
      font-size: 12px;
      margin: 0;
      white-space: pre-wrap;
    }
  }
  
  .sql-stats {
    margin-top: 12px;
    display: flex;
    gap: 8px;
  }
}

@keyframes blink {
  0%, 50% { opacity: 1; }
  51%, 100% { opacity: 0; }
}
</style>
