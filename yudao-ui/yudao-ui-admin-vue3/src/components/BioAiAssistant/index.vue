<template>
  <div class="bio-ai-assistant">
    <!-- 悬浮按钮 -->
    <div
      class="floating-button"
      :class="{ expanded: isExpanded }"
      @click="togglePanel"
      :style="buttonPosition"
    >
      <el-icon :size="24" v-if="!isExpanded"><ChatDotRound /></el-icon>
      <el-icon :size="24" v-else><Close /></el-icon>
    </div>

    <!-- 快捷面板 -->
    <transition name="slide-up">
      <div v-if="isExpanded" class="quick-panel" :style="panelPosition">
        <div class="panel-header">
          <div class="header-left">
            <el-icon :size="20" color="#409eff"><MagicStick /></el-icon>
            <span class="title">AI 助手</span>
          </div>
          <el-button link @click="openFullChat">
            <el-icon><FullScreen /></el-icon>
          </el-button>
        </div>

        <!-- 快捷操作 -->
        <div class="quick-actions">
          <div class="action-item" @click="quickAction('chat')">
            <el-icon :size="24" color="#409eff"><ChatLineSquare /></el-icon>
            <span>智能对话</span>
          </div>
          <div class="action-item" @click="quickAction('analysis')">
            <el-icon :size="24" color="#67c23a"><DataAnalysis /></el-icon>
            <span>数据分析</span>
          </div>
          <div class="action-item" @click="quickAction('datachat')">
            <el-icon :size="24" color="#e6a23c"><DataLine /></el-icon>
            <span>数据问答</span>
          </div>
          <div class="action-item" @click="quickAction('knowledge')">
            <el-icon :size="24" color="#909399"><FolderOpened /></el-icon>
            <span>知识库</span>
          </div>
        </div>

        <!-- 快捷输入 -->
        <div class="quick-input">
          <el-input
            v-model="quickMessage"
            placeholder="输入问题，按Enter发送..."
            @keyup.enter="sendQuickMessage"
            :prefix-icon="Edit"
          />
        </div>

        <!-- 最近对话 -->
        <div class="recent-chats" v-if="recentChats.length > 0">
          <div class="section-title">最近对话</div>
          <div
            v-for="chat in recentChats"
            :key="chat.id"
            class="chat-item"
            @click="openChat(chat.id)"
          >
            <el-icon><ChatLineRound /></el-icon>
            <span class="chat-title">{{ chat.title }}</span>
            <span class="chat-time">{{ formatTime(chat.updatedAt) }}</span>
          </div>
        </div>

        <!-- 快捷提示 -->
        <div class="quick-tips">
          <div class="section-title">试试问我</div>
          <div class="tips-list">
            <el-tag
              v-for="tip in quickTips"
              :key="tip"
              size="small"
              effect="plain"
              class="tip-tag"
              @click="useTip(tip)"
            >
              {{ tip }}
            </el-tag>
          </div>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  ChatDotRound, Close, MagicStick, FullScreen, ChatLineSquare,
  DataAnalysis, DataLine, FolderOpened, Edit, ChatLineRound
} from '@element-plus/icons-vue'
import * as ChatApi from '@/api/bio-ai/chat'

defineOptions({ name: 'BioAiAssistant' })

const router = useRouter()
const isExpanded = ref(false)
const quickMessage = ref('')
const recentChats = ref<{ id: string; title: string; updatedAt: string }[]>([])

const quickTips = [
  '分析物种分布趋势',
  '查询濒危植物数量',
  '生成监测报告',
  '解释生态指标含义'
]

const buttonPosition = computed(() => ({
  bottom: '24px',
  right: '24px'
}))

const panelPosition = computed(() => ({
  bottom: '80px',
  right: '24px'
}))

const togglePanel = () => {
  isExpanded.value = !isExpanded.value
  if (isExpanded.value) {
    loadRecentChats()
  }
}

const loadRecentChats = async () => {
  try {
    const res = await ChatApi.getConversationList()
    if (res.code === 0) {
      recentChats.value = res.data.map((s: any) => ({
        id: s.id,
        title: s.title || '新对话',
        updatedAt: s.updatedAt
      }))
    }
  } catch (error) {
    console.error('加载最近对话失败:', error)
  }
}

const quickAction = (type: string) => {
  isExpanded.value = false
  const routes: Record<string, string> = {
    chat: '/bio-ai/chat',
    analysis: '/bio-ai/analysis/new',
    datachat: '/bio-ai/data-chat/query',
    knowledge: '/bio-ai/knowledge/list'
  }
  router.push(routes[type] || '/bio-ai/chat')
}

const sendQuickMessage = () => {
  if (!quickMessage.value.trim()) return
  isExpanded.value = false
  router.push({
    path: '/bio-ai/chat',
    query: { message: quickMessage.value }
  })
  quickMessage.value = ''
}

const openFullChat = () => {
  isExpanded.value = false
  router.push('/bio-ai/chat')
}

const openChat = (id: string) => {
  isExpanded.value = false
  router.push(`/bio-ai/chat/${id}`)
}

const useTip = (tip: string) => {
  quickMessage.value = tip
}

const formatTime = (dateStr: string) => {
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const minutes = Math.floor(diff / 60000)
  if (minutes < 60) return `${minutes}分钟前`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours}小时前`
  return `${Math.floor(hours / 24)}天前`
}

const handleClickOutside = (e: MouseEvent) => {
  const target = e.target as HTMLElement
  if (!target.closest('.bio-ai-assistant')) {
    isExpanded.value = false
  }
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
})

onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
})
</script>

<style lang="scss" scoped>
.bio-ai-assistant {
  position: fixed;
  z-index: 9999;

  .floating-button {
    position: fixed;
    width: 56px;
    height: 56px;
    border-radius: 50%;
    background: linear-gradient(135deg, #409eff 0%, #66b1ff 100%);
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    box-shadow: 0 4px 12px rgba(64, 158, 255, 0.4);
    transition: all 0.3s ease;

    &:hover {
      transform: scale(1.1);
      box-shadow: 0 6px 16px rgba(64, 158, 255, 0.5);
    }

    &.expanded {
      background: linear-gradient(135deg, #f56c6c 0%, #f89898 100%);
      box-shadow: 0 4px 12px rgba(245, 108, 108, 0.4);
    }
  }

  .quick-panel {
    position: fixed;
    width: 320px;
    max-height: 480px;
    background: #fff;
    border-radius: 12px;
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
    overflow: hidden;

    .panel-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 16px;
      border-bottom: 1px solid #ebeef5;
      background: linear-gradient(135deg, #f5f7fa 0%, #fff 100%);

      .header-left {
        display: flex;
        align-items: center;
        gap: 8px;

        .title {
          font-weight: 600;
          font-size: 16px;
        }
      }
    }

    .quick-actions {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 8px;
      padding: 16px;
      border-bottom: 1px solid #ebeef5;

      .action-item {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 6px;
        padding: 12px 8px;
        border-radius: 8px;
        cursor: pointer;
        transition: background 0.2s;

        &:hover {
          background: #f5f7fa;
        }

        span {
          font-size: 12px;
          color: #606266;
        }
      }
    }

    .quick-input {
      padding: 12px 16px;
      border-bottom: 1px solid #ebeef5;
    }

    .recent-chats {
      padding: 12px 16px;
      border-bottom: 1px solid #ebeef5;

      .section-title {
        font-size: 12px;
        color: #909399;
        margin-bottom: 8px;
      }

      .chat-item {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 8px;
        border-radius: 6px;
        cursor: pointer;
        transition: background 0.2s;

        &:hover {
          background: #f5f7fa;
        }

        .chat-title {
          flex: 1;
          font-size: 13px;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }

        .chat-time {
          font-size: 11px;
          color: #c0c4cc;
        }
      }
    }

    .quick-tips {
      padding: 12px 16px;

      .section-title {
        font-size: 12px;
        color: #909399;
        margin-bottom: 8px;
      }

      .tips-list {
        display: flex;
        flex-wrap: wrap;
        gap: 8px;

        .tip-tag {
          cursor: pointer;
          transition: all 0.2s;

          &:hover {
            background: #ecf5ff;
            border-color: #409eff;
            color: #409eff;
          }
        }
      }
    }
  }
}

.slide-up-enter-active,
.slide-up-leave-active {
  transition: all 0.3s ease;
}

.slide-up-enter-from,
.slide-up-leave-to {
  opacity: 0;
  transform: translateY(20px);
}
</style>
