import { useUserStore } from '@/store/user'

const BASE = '/api/ai'

function getHeaders() {
  const userStore = useUserStore()
  return {
    'Content-Type': 'application/json',
    'Authorization': `Bearer ${userStore.token}`
  }
}

/**
 * 流式对话（SSE）
 * @param {string} message
 * @param {object} callbacks - { onStart(conversationId), onChunk(text), onDone(conversationId), onError(err) }
 * @param {string} [conversationId]
 * @returns {AbortController} 用于取消请求
 */
export function chatStream(message, callbacks, conversationId) {
  const controller = new AbortController()
  const body = { message }
  if (conversationId) {
    body.conversationId = conversationId
  }

  fetch(`${BASE}/chat/stream`, {
    method: 'POST',
    headers: getHeaders(),
    body: JSON.stringify(body),
    signal: controller.signal
  }).then(async response => {
    if (!response.ok) {
      const text = await response.text().catch(() => '')
      callbacks.onError?.(text || `HTTP ${response.status}`)
      return
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    let reading = true

    while (reading) {
      const { done, value } = await reader.read()
      if (done) {
        reading = false
        break
      }

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      // 最后一个可能不完整，保留
      buffer = lines.pop() || ''

      let eventType = ''
      for (const line of lines) {
        if (line.startsWith('event:')) {
          eventType = line.slice(6).trim()
        } else if (line.startsWith('data:')) {
          const data = line.slice(5).trim()
          try {
            const parsed = JSON.parse(data)
            if (eventType === 'start' || eventType === 'done') {
              if (parsed.conversationId) {
                if (eventType === 'start') {
                  callbacks.onStart?.(parsed.conversationId)
                } else {
                  callbacks.onDone?.(parsed.conversationId)
                }
              }
            } else {
              // chunk 事件：data 是纯文本
              callbacks.onChunk?.(data)
            }
          } catch {
            // chunk 的 data 是纯文本，不是 JSON
            callbacks.onChunk?.(data)
          }
          eventType = ''
        }
      }
    }
  }).catch(err => {
    if (err.name !== 'AbortError') {
      callbacks.onError?.(err.message || '网络错误')
    }
  })

  return controller
}

/**
 * 普通对话（非流式）
 * @param {string} message
 * @returns {Promise<string>}
 */
export function chat(message) {
  const userStore = useUserStore()
  return fetch(`${BASE}/chat`, {
    method: 'POST',
    headers: getHeaders(),
    body: JSON.stringify({ message })
  }).then(async response => {
    const json = await response.json()
    if (json.code !== 200) {
      throw new Error(json.message || '请求失败')
    }
    return json.data
  })
}

/**
 * 加载会话历史
 * @param {string} conversationId
 * @returns {Promise<Array<{role:string, content:string}>>}
 */
export function getConversationHistory(conversationId) {
  const userStore = useUserStore()
  return fetch(`${BASE}/conversations/${conversationId}`, {
    method: 'GET',
    headers: {
      'Authorization': `Bearer ${userStore.token}`
    }
  }).then(async response => {
    const json = await response.json()
    if (json.code !== 200) {
      throw new Error(json.message || '请求失败')
    }
    return json.data || []
  })
}

/**
 * 删除会话
 * @param {string} conversationId
 * @returns {Promise<void>}
 */
export function deleteConversation(conversationId) {
  const userStore = useUserStore()
  return fetch(`${BASE}/conversations/${conversationId}`, {
    method: 'DELETE',
    headers: {
      'Authorization': `Bearer ${userStore.token}`
    }
  }).then(async response => {
    const json = await response.json()
    if (json.code !== 200) {
      throw new Error(json.message || '请求失败')
    }
  })
}
