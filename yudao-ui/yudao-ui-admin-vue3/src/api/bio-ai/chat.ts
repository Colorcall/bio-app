/**
 * Bio AI - 对话API
 * 
 * 对应后端 /ai-api/v1/chat 和 /ai-api/v1/conversations 相关接口
 */

import request from '@/config/axios'
import { getAccessToken, getTenantId } from '@/utils/auth'
import type {
  CommonResult,
  ConversationVO,
  MessageVO,
  ChatRequest,
  ChatResponse
} from './types'

const API_PREFIX = '/ai-api/v1'

// ========== 会话管理 ==========

/** 获取会话列表 */
export const getConversationList = (): Promise<CommonResult<ConversationVO[]>> => {
  return request.get({ url: `${API_PREFIX}/conversations` })
}

/** 获取会话详情（含消息历史） */
export const getConversation = (id: string): Promise<CommonResult<ConversationVO & { messages: MessageVO[] }>> => {
  return request.get({ url: `${API_PREFIX}/conversations/${id}` })
}

/** 创建会话 */
export const createConversation = (title?: string): Promise<CommonResult<ConversationVO>> => {
  return request.post({ url: `${API_PREFIX}/conversations`, params: { title } })
}

/** 更新会话标题 */
export const updateConversationTitle = (id: string, title: string): Promise<CommonResult<ConversationVO>> => {
  return request.put({ url: `${API_PREFIX}/conversations/${id}`, data: { title } })
}

/** 删除会话 */
export const deleteConversation = (id: string): Promise<CommonResult<boolean>> => {
  return request.delete({ url: `${API_PREFIX}/conversations/${id}` })
}

/** 清空会话消息 */
export const clearConversationMessages = (id: string): Promise<CommonResult<boolean>> => {
  return request.delete({ url: `${API_PREFIX}/conversations/${id}/messages` })
}

// ========== 对话 ==========

/** 发送消息（非流式） */
export const sendMessage = (data: ChatRequest): Promise<CommonResult<ChatResponse>> => {
  return request.post({ url: `${API_PREFIX}/chat`, data: { ...data, stream: false } })
}

/**
 * 发送消息（流式SSE）
 * 
 * @param data 对话请求
 * @param onMessage 收到消息回调
 * @param onError 错误回调
 * @param onDone 完成回调
 * @returns AbortController用于取消请求
 */
export const sendMessageStream = (
  data: ChatRequest,
  onMessage: (content: string, sources?: any[], meta?: any) => void,
  onError?: (error: Error) => void,
  onDone?: (fullContent: string) => void
): AbortController => {
  const controller = new AbortController()
  
  // 获取token/tenant
  const accessToken = getAccessToken() || ''
  const tenantId = getTenantId()
  const tenantIdStr = tenantId !== undefined && tenantId !== null ? String(tenantId) : ''

  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    'Authorization': `Bearer ${accessToken}`
  }
  if (tenantIdStr) {
    headers['tenant-id'] = tenantIdStr
  }
  
  fetch(`${API_PREFIX}/chat`, {
    method: 'POST',
    headers,
    body: JSON.stringify({ ...data, stream: true }),
    signal: controller.signal
  })
    .then(async response => {
      if (!response.ok) {
        throw new Error(`HTTP error! status: ${response.status}`)
      }
      
      const reader = response.body?.getReader()
      if (!reader) {
        throw new Error('No response body')
      }
      
      const decoder = new TextDecoder()
      let fullContent = ''
      let lastSources: any[] | undefined
      let buffer = ''
      
      while (true) {
        const { done, value } = await reader.read()
        if (done) break
        
        buffer += decoder.decode(value, { stream: true })

        // SSE event is separated by blank line (\n\n)
        const events = buffer.split('\n\n')
        buffer = events.pop() || ''

        for (const event of events) {
          const lines = event.split('\n')
          for (const line of lines) {
            if (!line.startsWith('data: ')) continue

            const payload = line.slice(6)
            if (!payload || payload === '[DONE]') {
              onDone?.(fullContent)
              return
            }

            try {
              const parsed = JSON.parse(payload)

              // Backend StreamChunk format:
              // { type: 'delta'|'source'|'done'|'error'|'conversation', content?, source?, metadata? }
              if (parsed.type === 'delta' && parsed.content) {
                fullContent += parsed.content
                onMessage(parsed.content, lastSources)
              } else if (parsed.type === 'source' && parsed.source) {
                lastSources = (lastSources || []).concat([parsed.source])
                // Let UI know sources exist even if no content in this chunk
                onMessage('', lastSources)
              } else if (parsed.type === 'conversation') {
                onMessage('', lastSources, parsed.metadata)
              } else if (parsed.type === 'done') {
                onDone?.(fullContent)
                return
              } else if (parsed.type === 'error') {
                throw new Error(parsed.content || 'Stream error')
              } else {
                // legacy fallback: { content, sources }
                if (parsed.sources?.length) {
                  lastSources = parsed.sources
                }
                if (parsed.content) {
                  fullContent += parsed.content
                  onMessage(parsed.content, lastSources)
                }
              }
            } catch {
              // 忽略解析错误
            }
          }
        }
      }
      
      onDone?.(fullContent)
    })
    .catch(error => {
      if (error.name !== 'AbortError') {
        onError?.(error)
      }
    })
  
  return controller
}

/** 停止生成 */
export const stopGeneration = (controller: AbortController) => {
  controller.abort()
}

// ========== 消息历史 ==========

/** 获取会话消息历史 */
export const getMessages = (conversationId: string): Promise<CommonResult<MessageVO[]>> => {
  return request.get({ url: `${API_PREFIX}/conversations/${conversationId}/messages` })
}
