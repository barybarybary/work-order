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
  return fetch(`${BASE}/conversations/${conversationId}`, {
    method: 'GET',
    headers: getHeaders()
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
  return fetch(`${BASE}/conversations/${conversationId}`, {
    method: 'DELETE',
    headers: getHeaders()
  }).then(async response => {
    const json = await response.json()
    if (json.code !== 200) {
      throw new Error(json.message || '请求失败')
    }
  })
}

/**
 * 智能分派 — 根据工单标题和内容推荐类型/优先级/处理人
 * @param {{ title: string, content: string }} data
 * @returns {Promise<AutoAssignResponse>}
 */
export function autoAssign(data) {
  return fetch(`${BASE}/work-order/auto-assign`, {
    method: 'POST',
    headers: getHeaders(),
    body: JSON.stringify(data)
  }).then(async response => {
    const json = await response.json()
    if (json.code !== 200) {
      throw new Error(json.message || '请求失败')
    }
    return json.data
  })
}

/**
 * 辅助处理建议 — 根据工单 ID 推荐解决方案
 * @param {{ workOrderId: string|number }} data
 * @returns {Promise<ResolutionSuggestResponse>}
 */
export function resolutionSuggest(data) {
  return fetch(`${BASE}/work-order/resolution-suggest`, {
    method: 'POST',
    headers: getHeaders(),
    body: JSON.stringify(data)
  }).then(async response => {
    const json = await response.json()
    if (json.code !== 200) {
      throw new Error(json.message || '请求失败')
    }
    return json.data
  })
}

/**
 * 智能填写 — 根据标题/描述自动补全工单字段
 * @param {{ title?: string, content?: string }} data
 * @returns {Promise<{suggestedTitle: string, suggestedContent: string, suggestedType: string, suggestedPriority: string, reason: string}>}
 */
export function smartFill(data) {
  return fetch(`${BASE}/work-order/smart-fill`, {
    method: 'POST',
    headers: getHeaders(),
    body: JSON.stringify(data)
  }).then(async response => {
    const json = await response.json()
    if (json.code !== 200) {
      throw new Error(json.message || '请求失败')
    }
    return json.data
  })
}

/**
 * 审批智能分析 — 根据审批实例 ID 提供风险分析和审批建议
 * @param {{ instanceId: string|number }} data
 * @returns {Promise<ApprovalInsightResponse>}
 */
export function approvalInsight(data) {
  return fetch(`${BASE}/approval/insight`, {
    method: 'POST',
    headers: getHeaders(),
    body: JSON.stringify(data)
  }).then(async response => {
    const json = await response.json()
    if (json.code !== 200) {
      throw new Error(json.message || '请求失败')
    }
    return json.data
  })
}

/**
 * 生成周报（SSE 流式）
 * @param {{ startDate: string, endDate: string, scope: string }} params
 * @param {{ onStart?: (text: string) => void, onChunk?: (text: string) => void, onDone?: (meta: object) => void, onError?: (err: Error) => void }} callbacks
 * @returns {AbortController} 用于取消请求
 */
export function generateWeeklyReport(params, callbacks) {
  const controller = new AbortController()

  fetch(`${BASE}/report/weekly`, {
    method: 'POST',
    headers: getHeaders(),
    body: JSON.stringify({
      startDate: params.startDate,
      endDate: params.endDate,
      scope: params.scope
    }),
    signal: controller.signal
  }).then(async response => {
    if (!response.ok) {
      const text = await response.text().catch(() => '')
      callbacks.onError?.(new Error(text || `HTTP ${response.status}`))
      return
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    function dispatchSSE(eventType, data, callbacks) {
      switch (eventType) {
        case 'start':
          callbacks.onStart?.(data)
          break
        case 'chunk':
          callbacks.onChunk?.(data)
          break
        case 'done':
          try {
            const meta = JSON.parse(data)
            callbacks.onDone?.(meta)
          } catch {
            callbacks.onDone?.({ length: 0, reportId: '', filePath: '' })
          }
          break
        case 'error':
          callbacks.onError?.(new Error(data || '报表生成失败'))
          break
        default:
          // 未声明 event 的行默认视为 chunk
          callbacks.onChunk?.(data)
      }
    }

    let readResult = await reader.read()
    while (!readResult.done) {
      buffer += decoder.decode(readResult.value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      let eventType = ''
      let dataBuffer = ''

      for (const line of lines) {
        if (line === '' || line === '\r') {
          // SSE 空行 = 事件结束，派发累积的数据
          if (dataBuffer !== '') {
            dispatchSSE(eventType, dataBuffer, callbacks)
            dataBuffer = ''
          }
          eventType = ''
          continue
        }

        if (line.startsWith('event:')) {
          // 新事件开始：先派发上一个事件的数据
          if (dataBuffer !== '') {
            dispatchSSE(eventType, dataBuffer, callbacks)
            dataBuffer = ''
          }
          eventType = line.slice(6).trim()
        } else if (line.startsWith('data:')) {
          // SSE 规范：data: 后面可能有空格
          let value = line.slice(5)
          if (value.startsWith(' ')) value = value.slice(1)
          // 多行 data: 用 \n 拼接
          dataBuffer += (dataBuffer ? '\n' : '') + value
        }
      }

      // 处理最后一个事件
      if (dataBuffer !== '') {
        dispatchSSE(eventType, dataBuffer, callbacks)
        dataBuffer = ''
      }

      readResult = await reader.read()
    }
  }).catch(err => {
    if (err.name !== 'AbortError') {
      callbacks.onError?.(err instanceof Error ? err : new Error(err.message || '网络错误'))
    }
  })

  return controller
}

/**
 * 获取周报历史列表
 * @param {{ page: number, size: number }} params
 * @returns {Promise<{ records: Array, total: number }>}
 */
export function getReportList(params) {
  const query = new URLSearchParams({
    page: String(params.page ?? 0),
    size: String(params.size ?? 10)
  }).toString()
  return fetch(`${BASE}/report/list?${query}`, {
    method: 'GET',
    headers: getHeaders()
  }).then(async response => {
    if (!response.ok) {
      const text = await response.text().catch(() => '')
      throw new Error(`获取报表列表失败 (HTTP ${response.status}): ${text || '无响应内容'}`)
    }
    const json = await response.json()
    if (json.code !== 200) throw new Error(json.message || `获取报表列表失败 (code: ${json.code})`)
    return json.data
  })
}

/**
 * 获取单个周报详情
 * @param {string|number} id
 * @returns {Promise<{ id: string|number, content: string, startDate: string, endDate: string, scope: string, createdAt: string }>}
 */
export function getReport(id) {
  return fetch(`${BASE}/report/${encodeURIComponent(id)}`, {
    method: 'GET',
    headers: getHeaders()
  }).then(async response => {
    if (!response.ok) {
      const text = await response.text().catch(() => '')
      throw new Error(`获取报表详情失败 (HTTP ${response.status}): ${text || '无响应内容'}`)
    }
    const json = await response.json()
    if (json.code !== 200) throw new Error(json.message || `获取报表详情失败 (code: ${json.code})`)
    return json.data
  })
}

/**
 * 删除周报
 * @param {string|number} id
 * @returns {Promise<void>}
 */
export function deleteReport(id) {
  return fetch(`${BASE}/report/${encodeURIComponent(id)}`, {
    method: 'DELETE',
    headers: getHeaders()
  }).then(async response => {
    if (!response.ok) {
      const text = await response.text().catch(() => '')
      throw new Error(`删除报表失败 (HTTP ${response.status}): ${text || '无响应内容'}`)
    }
    const json = await response.json()
    if (json.code !== 200) throw new Error(json.message || `删除报表失败 (code: ${json.code})`)
  })
}

/**
 * 审批智能分析（手动触发）
 * @param {string|number} instanceId
 * @returns {Promise<{summary: string, recommendation: string, reasoning: string, riskFlags: Array}>}
 */
export function getApprovalInsight(instanceId) {
  return fetch(`${BASE}/approval/insight`, {
    method: 'POST',
    headers: getHeaders(),
    body: JSON.stringify({ instanceId })
  }).then(async response => {
    if (!response.ok) {
      const text = await response.text().catch(() => '')
      throw new Error(`AI分析失败 (HTTP ${response.status}): ${text || '无响应内容'}`)
    }
    const json = await response.json()
    if (json.code !== 200) throw new Error(json.message || 'AI分析失败')
    return json.data
  })
}
