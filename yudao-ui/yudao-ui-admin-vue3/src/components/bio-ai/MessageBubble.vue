<template>
  <div :class="['message-bubble', role, { 'with-sources': showSources && sources?.length }]">
    <div class="avatar">
      <el-avatar v-if="role === 'user'" :size="avatarSize" icon="User" />
      <el-avatar v-else :size="avatarSize" icon="Cpu" style="background-color: #409eff" />
    </div>
    <div class="content-wrapper">
      <div class="message-header" v-if="showHeader">
        <span class="role-name">{{ role === 'user' ? '用户' : 'AI 助手' }}</span>
        <span class="time" v-if="time">{{ formatTime(time) }}</span>
      </div>
      <div class="message-content">
        <MarkdownRenderer v-if="role === 'assistant'" :content="content" />
        <div v-else class="plain-text">{{ content }}</div>
        <span v-if="isStreaming" class="cursor">▌</span>
      </div>
      <!-- 来源引用 -->
      <div v-if="showSources && sources?.length" class="sources-section">
        <el-collapse>
          <el-collapse-item name="sources">
            <template #title>
              <el-icon><Document /></el-icon>
              <span style="margin-left: 4px">来源引用 ({{ sources.length }})</span>
            </template>
            <div class="sources-list">
              <div v-for="(source, index) in sources" :key="index" class="source-item">
                <div class="source-header">
                  <el-tag size="small" type="info">{{ source.filename || '未知来源' }}</el-tag>
                  <span class="source-score">
                    相似度: {{ ((source.score || 0) * 100).toFixed(1) }}%
                  </span>
                </div>
                <p class="source-content">{{ source.content }}</p>
              </div>
            </div>
          </el-collapse-item>
        </el-collapse>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { Document } from '@element-plus/icons-vue'
import MarkdownRenderer from './MarkdownRenderer.vue'
import type { SourceReference } from '@/api/bio-ai/types'

defineOptions({ name: 'MessageBubble' })

interface Props {
  role: 'user' | 'assistant'
  content: string
  sources?: SourceReference[]
  time?: string
  isStreaming?: boolean
  showSources?: boolean
  showHeader?: boolean
  avatarSize?: number
}

withDefaults(defineProps<Props>(), {
  sources: () => [],
  isStreaming: false,
  showSources: true,
  showHeader: false,
  avatarSize: 36
})

const formatTime = (time: string) => {
  return new Date(time).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}
</script>

<style lang="scss" scoped>
.message-bubble {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;

  &.user {
    flex-direction: row-reverse;

    .content-wrapper {
      align-items: flex-end;
    }

    .message-content {
      background-color: #ecf5ff;
      border-color: #b3d8ff;
    }

    .message-header {
      text-align: right;
    }
  }

  .avatar {
    flex-shrink: 0;
  }

  .content-wrapper {
    display: flex;
    flex-direction: column;
    max-width: 70%;
  }

  .message-header {
    margin-bottom: 4px;
    font-size: 12px;
    color: #909399;

    .role-name {
      font-weight: 500;
      margin-right: 8px;
    }
  }

  .message-content {
    padding: 12px 16px;
    background-color: #f4f4f5;
    border-radius: 8px;
    line-height: 1.6;

    .plain-text {
      white-space: pre-wrap;
      word-break: break-word;
    }

    .cursor {
      animation: blink 1s infinite;
    }

    @keyframes blink {
      0%, 50% { opacity: 1; }
      51%, 100% { opacity: 0; }
    }
  }

  .sources-section {
    margin-top: 8px;
    width: 100%;

    :deep(.el-collapse-item__header) {
      font-size: 13px;
      color: #606266;
      height: 32px;
      line-height: 32px;
    }

    .sources-list {
      .source-item {
        padding: 10px;
        background-color: #fafafa;
        border-radius: 4px;
        margin-bottom: 8px;

        &:last-child {
          margin-bottom: 0;
        }

        .source-header {
          display: flex;
          align-items: center;
          gap: 8px;

          .source-score {
            font-size: 12px;
            color: #909399;
          }
        }

        .source-content {
          margin: 8px 0 0;
          font-size: 13px;
          color: #606266;
          line-height: 1.5;
        }
      }
    }
  }
}
</style>
