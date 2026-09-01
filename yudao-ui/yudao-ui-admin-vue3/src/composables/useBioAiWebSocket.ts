/**
 * Bio AI WebSocket composable — Phase 4.6
 *
 * Provides reactive WebSocket connection to the bio-ai-service
 * for real-time job progress and agent step notifications.
 *
 * Usage:
 *   const { connect, subscribe, messages, connected } = useBioAiWebSocket()
 *   connect()
 *   subscribe('job:abc123')
 */

import { ref, onUnmounted } from 'vue'
import { getAccessToken, getTenantId } from '@/utils/auth'
import { ElNotification } from 'element-plus'

export interface WsMessage {
  type: string
  channel?: string
  data?: any
  message?: string
  timestamp?: string
}

export function useBioAiWebSocket() {
  const connected = ref(false)
  const messages = ref<WsMessage[]>([])
  let ws: WebSocket | null = null
  let reconnectTimer: ReturnType<typeof setTimeout> | null = null
  let pingTimer: ReturnType<typeof setInterval> | null = null

  const getWsUrl = (): string => {
    const loc = window.location
    const proto = loc.protocol === 'https:' ? 'wss:' : 'ws:'
    // Use same host, vite proxy handles /ai-api path
    return `${proto}//${loc.host}/ai-api/v1/ws`
  }

  const connect = () => {
    if (ws && (ws.readyState === WebSocket.OPEN || ws.readyState === WebSocket.CONNECTING)) {
      return
    }

    const url = getWsUrl()
    const token = getAccessToken()
    const tenantId = getTenantId()
    const params = new URLSearchParams()
    if (token) params.set('token', token)
    if (tenantId) params.set('tenant_id', String(tenantId))

    ws = new WebSocket(`${url}?${params.toString()}`)

    ws.onopen = () => {
      connected.value = true
      // Start ping keepalive
      pingTimer = setInterval(() => {
        if (ws?.readyState === WebSocket.OPEN) {
          ws.send(JSON.stringify({ type: 'ping' }))
        }
      }, 30000)
    }

    ws.onmessage = (event) => {
      try {
        const msg: WsMessage = JSON.parse(event.data)
        messages.value.push(msg)
        // Keep last 100 messages
        if (messages.value.length > 100) {
          messages.value = messages.value.slice(-100)
        }
        handleNotification(msg)
      } catch {
        // ignore non-JSON
      }
    }

    ws.onclose = () => {
      connected.value = false
      cleanup()
      // Auto-reconnect after 5s
      reconnectTimer = setTimeout(() => connect(), 5000)
    }

    ws.onerror = () => {
      connected.value = false
    }
  }

  const disconnect = () => {
    if (reconnectTimer) {
      clearTimeout(reconnectTimer)
      reconnectTimer = null
    }
    cleanup()
    if (ws) {
      ws.close()
      ws = null
    }
    connected.value = false
  }

  const cleanup = () => {
    if (pingTimer) {
      clearInterval(pingTimer)
      pingTimer = null
    }
  }

  const subscribe = (channel: string) => {
    if (ws?.readyState === WebSocket.OPEN) {
      ws.send(JSON.stringify({ type: 'subscribe', channel }))
    }
  }

  const unsubscribe = (channel: string) => {
    if (ws?.readyState === WebSocket.OPEN) {
      ws.send(JSON.stringify({ type: 'unsubscribe', channel }))
    }
  }

  const handleNotification = (msg: WsMessage) => {
    if (msg.type === 'job_progress' && msg.data?.progress === 100) {
      ElNotification({
        title: '任务完成',
        message: msg.data?.job_type || '后台任务已完成',
        type: 'success',
        duration: 4000
      })
    } else if (msg.type === 'job_failed') {
      ElNotification({
        title: '任务失败',
        message: msg.data?.error || '后台任务执行失败',
        type: 'error',
        duration: 6000
      })
    }
  }

  onUnmounted(() => {
    disconnect()
  })

  return {
    connected,
    messages,
    connect,
    disconnect,
    subscribe,
    unsubscribe
  }
}
