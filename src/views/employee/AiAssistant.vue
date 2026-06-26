<template>
  <div class="ai-assistant">
    <!-- 左侧历史会话列表 -->
    <aside class="conv-sidebar" :class="{ collapsed: sidebarCollapsed }">
      <div class="conv-sidebar-header">
        <span v-if="!sidebarCollapsed" class="conv-title">对话记录</span>
        <button class="conv-new-btn" @click="startNewChat" :title="sidebarCollapsed ? '新建对话' : ''">
          <i class="el-icon-plus"></i>
          <span v-if="!sidebarCollapsed">新建</span>
        </button>
      </div>
      <div class="conv-list" v-if="!sidebarCollapsed">
        <div
          v-for="conv in conversations"
          :key="conv.id"
          class="conv-item"
          :class="{ active: currentConvId === conv.id }"
          @click="switchConversation(conv.id)"
        >
          <div class="conv-item-content">
            <span class="conv-item-title">{{ conv.title }}</span>
            <span class="conv-item-time">{{ conv.time }}</span>
          </div>
          <button class="conv-delete-btn" @click.stop="handleDeleteConv(conv.id)" title="删除">
            <i class="el-icon-delete"></i>
          </button>
        </div>
        <div v-if="conversations.length === 0" class="conv-empty">暂无对话记录</div>
      </div>
      <div class="conv-sidebar-toggle" @click="sidebarCollapsed = !sidebarCollapsed">
        <i :class="['el-icon', sidebarCollapsed ? 'el-icon-s-fold' : 'el-icon-s-unfold']"></i>
      </div>
    </aside>

    <!-- 主聊天区域 -->
    <div class="chat-main">
      <!-- 顶部栏 -->
      <div class="chat-header">
        <span class="chat-header-title">{{ currentConvTitle }}</span>
        <button v-if="isStreaming" class="stop-btn" @click="stopStreaming">
          <i class="el-icon-close"></i> 停止生成
        </button>
      </div>

      <!-- 消息列表 -->
      <div class="chat-messages" ref="msgContainer">
        <div v-if="messages.length === 0" class="chat-empty">
          <div class="empty-icon">
            <svg viewBox="0 0 64 64" width="80" height="80">
              <circle cx="32" cy="32" r="30" fill="none" stroke="#409eff" stroke-width="2" stroke-dasharray="4 4"/>
              <circle cx="22" cy="27" r="4" fill="#409eff"/>
              <circle cx="42" cy="27" r="4" fill="#409eff"/>
              <path d="M20 42 Q32 52 44 42" fill="none" stroke="#409eff" stroke-width="2.5" stroke-linecap="round"/>
            </svg>
          </div>
          <h3>你好，我是 AI 助手</h3>
          <p>有什么可以帮助你的？试试问我工单相关问题。</p>
          <div class="quick-questions">
            <button
              v-for="q in quickQuestions"
              :key="q"
              class="quick-q-btn"
              @click="sendMessage(q)"
            >{{ q }}</button>
          </div>
        </div>

        <div
          v-for="(msg, index) in messages"
          :key="index"
          class="message-row"
          :class="msg.role"
        >
          <div class="msg-avatar">
            <span v-if="msg.role === 'assistant'" class="ai-icon">AI</span>
            <span v-else class="user-icon">{{ userInitial }}</span>
          </div>
          <div class="msg-bubble">
            <div v-if="msg.role === 'assistant'" class="msg-content" v-html="renderContent(msg.content)"></div>
            <div v-else class="msg-content">{{ msg.content }}</div>
            <!-- 流式生成中显示光标 -->
            <span v-if="msg.role === 'assistant' && msg.streaming" class="typing-cursor">|</span>
            <!-- 复制按钮 -->
            <div v-if="msg.role === 'assistant' && !msg.streaming && msg.content" class="msg-actions">
              <button class="action-btn" @click="copyText(msg.content)" title="复制">
                <i class="el-icon-document-copy"></i>
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- 输入区域 -->
      <div class="chat-input-area">
        <div class="input-wrapper">
          <textarea
            ref="inputEl"
            v-model="inputText"
            class="chat-input"
            placeholder="输入你的问题..."
            rows="1"
            @keydown.enter.exact.prevent="sendMessage()"
            @input="autoResize"
            :disabled="isStreaming"
          ></textarea>
          <button
            v-if="!isStreaming"
            class="send-btn"
            :class="{ disabled: !inputText.trim() }"
            @click="sendMessage()"
            :disabled="!inputText.trim()"
          >
            <i class="el-icon-s-promotion"></i>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted, watch, computed } from 'vue'
import { useUserStore } from '@/store/user'
import { chatStream, getConversationHistory, deleteConversation } from '@/api/ai'

const userStore = useUserStore()

const userInitial = computed(() => {
  const name = userStore.user?.name || userStore.user?.username || '?'
  return name.charAt(0).toUpperCase()
})

// 侧边栏
const sidebarCollapsed = ref(false)
const conversations = ref(loadConversations())
const currentConvId = ref(null)
const currentConvTitle = ref('AI 助手')

// 消息
const messages = ref([])
const inputText = ref('')
const inputEl = ref(null)
const msgContainer = ref(null)
const isStreaming = ref(false)
let streamController = null

const quickQuestions = [
  '我有哪些待处理的高优工单？',
  '帮我看看最近提交的工单进展',
  '今天有多少新工单？'
]

// 本地存储
function loadConversations() {
  try {
    return JSON.parse(localStorage.getItem('ai_conversations') || '[]')
  } catch {
    return []
  }
}

function saveConversations() {
  localStorage.setItem('ai_conversations', JSON.stringify(conversations.value))
}

function loadMessages(convId) {
  if (!convId) return []
  try {
    return JSON.parse(localStorage.getItem(`ai_msgs_${convId}`) || '[]')
  } catch {
    return []
  }
}

function saveMessages(convId, msgs) {
  if (!convId) return
  localStorage.setItem(`ai_msgs_${convId}`, JSON.stringify(msgs))
}

// 新建会话
function startNewChat() {
  if (isStreaming.value) return
  currentConvId.value = null
  currentConvTitle.value = 'AI 助手'
  messages.value = []
}

// 切换会话
async function switchConversation(convId) {
  if (isStreaming.value || convId === currentConvId.value) return
  currentConvId.value = convId
  const conv = conversations.value.find(c => c.id === convId)
  if (conv) {
    currentConvTitle.value = conv.title
  }
  // 先从本地加载
  const local = loadMessages(convId)
  if (local.length > 0) {
    messages.value = local
  } else {
    // 从服务端加载历史
    try {
      const history = await getConversationHistory(convId)
      messages.value = history.map(h => ({
        role: h.role,
        content: h.content,
        streaming: false
      }))
      saveMessages(convId, messages.value)
    } catch {
      messages.value = []
    }
  }
  await scrollToBottom()
}

// 删除会话
async function handleDeleteConv(convId) {
  try {
    await ElConfirm('确定要删除该对话记录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await deleteConversation(convId)
  } catch {
    // 服务端删除失败也继续清理本地
  }
  conversations.value = conversations.value.filter(c => c.id !== convId)
  localStorage.removeItem(`ai_msgs_${convId}`)
  saveConversations()
  if (currentConvId.value === convId) {
    startNewChat()
  }
}

// 发送消息
async function sendMessage(text) {
  const msgText = (text || inputText.value).trim()
  if (!msgText || isStreaming.value) return

  inputText.value = ''
  resetTextarea()

  // 如果没有当前会话，先生成一个
  if (!currentConvId.value) {
    // 先用临时ID
  }

  // 添加用户消息
  messages.value.push({ role: 'user', content: msgText, streaming: false })
  await scrollToBottom()

  // 添加 AI 占位消息（流式填充）
  const aiMsg = { role: 'assistant', content: '', streaming: true }
  messages.value.push(aiMsg)
  isStreaming.value = true

  streamController = chatStream(msgText, {
    onStart(convId) {
      currentConvId.value = convId
      // 更新会话列表
      const exists = conversations.value.find(c => c.id === convId)
      if (!exists) {
        const title = msgText.length > 20 ? msgText.slice(0, 20) + '...' : msgText
        conversations.value.unshift({
          id: convId,
          title,
          time: formatTime(new Date())
        })
        saveConversations()
      }
      currentConvTitle.value = conversations.value.find(c => c.id === convId)?.title || 'AI 助手'
    },
    onChunk(text) {
      aiMsg.content += text
      scrollToBottom()
    },
    onDone(convId) {
      aiMsg.streaming = false
      isStreaming.value = false
      streamController = null
      // 保存消息
      if (convId) {
        saveMessages(convId, messages.value)
      }
      scrollToBottom()
    },
    onError(err) {
      aiMsg.content = aiMsg.content || `出错了：${err}`
      aiMsg.streaming = false
      isStreaming.value = false
      streamController = null
      if (currentConvId.value) {
        saveMessages(currentConvId.value, messages.value)
      }
    }
  }, currentConvId.value)
}

// 停止流式生成
function stopStreaming() {
  if (streamController) {
    streamController.abort()
    streamController = null
  }
  const lastMsg = messages.value[messages.value.length - 1]
  if (lastMsg && lastMsg.role === 'assistant') {
    lastMsg.streaming = false
  }
  isStreaming.value = false
}

// 复制文本
async function copyText(text) {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制到剪贴板')
  } catch {
    ElMessage.error('复制失败')
  }
}

// 简单的 markdown 渲染
function renderContent(text) {
  if (!text) return ''
  let html = escapeHtml(text)

  // 代码块 ```code```
  html = html.replace(/```(\w*)\n([\s\S]*?)```/g, (_, lang, code) => {
    return `<pre class="code-block"><code>${code.trim()}</code></pre>`
  })

  // 行内代码 `code`
  html = html.replace(/`([^`]+)`/g, '<code class="inline-code">$1</code>')

  // 粗体 **text**
  html = html.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')

  // 无序列表
  html = html.replace(/^- (.+)$/gm, '<li>$1</li>')
  html = html.replace(/(<li>.*<\/li>)/s, '<ul>$1</ul>')

  // 有序列表
  html = html.replace(/^\d+\.\s(.+)$/gm, '<li>$1</li>')

  // 换行
  html = html.replace(/\n\n/g, '</p><p>')
  html = html.replace(/\n/g, '<br>')

  // 如果内容不以标签开头，包裹在 p 中
  if (!html.startsWith('<')) {
    html = `<p>${html}</p>`
  }

  return html
}

function escapeHtml(text) {
  const map = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }
  return text.replace(/[&<>"']/g, ch => map[ch])
}

function formatTime(date) {
  const now = new Date()
  const diff = now - date
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  const month = date.getMonth() + 1
  const day = date.getDate()
  return `${month}/${day}`
}

// 自动 resizing textarea
function autoResize() {
  const el = inputEl.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 120) + 'px'
}

function resetTextarea() {
  const el = inputEl.value
  if (!el) return
  el.style.height = 'auto'
}

// 滚动到底部
async function scrollToBottom() {
  await nextTick()
  const el = msgContainer.value
  if (el) {
    el.scrollTop = el.scrollHeight
  }
}

onMounted(() => {
  // 默认新对话
  startNewChat()
})
</script>

<style scoped>
.ai-assistant {
  display: flex;
  height: calc(100vh - 64px - 40px);
  background: #f5f6fa;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

/* ========== 侧边栏 ========== */
.conv-sidebar {
  width: 260px;
  background: #fff;
  border-right: 1px solid #ebeef5;
  display: flex;
  flex-direction: column;
  transition: width 0.3s;
  flex-shrink: 0;
}
.conv-sidebar.collapsed {
  width: 48px;
}

.conv-sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px;
  border-bottom: 1px solid #ebeef5;
  min-height: 56px;
}
.conv-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
}
.conv-new-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 12px;
  border: none;
  border-radius: 6px;
  background: #409eff;
  color: #fff;
  font-size: 13px;
  cursor: pointer;
  transition: background 0.2s;
  flex-shrink: 0;
}
.conv-new-btn:hover {
  background: #337ecc;
}
.conv-new-btn i {
  font-size: 14px;
}

.conv-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}
.conv-list::-webkit-scrollbar {
  width: 4px;
}
.conv-list::-webkit-scrollbar-thumb {
  background: #ddd;
  border-radius: 2px;
}

.conv-item {
  display: flex;
  align-items: center;
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  margin-bottom: 4px;
  transition: background 0.15s;
}
.conv-item:hover {
  background: #f0f2f5;
}
.conv-item.active {
  background: #ecf5ff;
}
.conv-item-content {
  flex: 1;
  min-width: 0;
  overflow: hidden;
}
.conv-item-title {
  display: block;
  font-size: 13px;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.conv-item-time {
  display: block;
  font-size: 11px;
  color: #c0c4cc;
  margin-top: 2px;
}
.conv-delete-btn {
  display: none;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  border: none;
  border-radius: 4px;
  background: transparent;
  color: #c0c4cc;
  cursor: pointer;
  font-size: 13px;
  flex-shrink: 0;
}
.conv-item:hover .conv-delete-btn {
  display: flex;
}
.conv-delete-btn:hover {
  background: #fde2e2;
  color: #f56c6c;
}

.conv-empty {
  text-align: center;
  color: #c0c4cc;
  font-size: 13px;
  padding: 40px 0;
}

.conv-sidebar-toggle {
  padding: 12px;
  text-align: center;
  border-top: 1px solid #ebeef5;
  cursor: pointer;
  color: #909399;
  transition: color 0.2s;
  flex-shrink: 0;
}
.conv-sidebar-toggle:hover {
  color: #409eff;
}

/* ========== 主聊天区 ========== */
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  background: #fff;
}

.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  border-bottom: 1px solid #ebeef5;
  min-height: 56px;
}
.chat-header-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.stop-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 14px;
  border: 1px solid #f56c6c;
  border-radius: 6px;
  background: #fff;
  color: #f56c6c;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}
.stop-btn:hover {
  background: #fef0f0;
}

/* 消息列表 */
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
}
.chat-messages::-webkit-scrollbar {
  width: 6px;
}
.chat-messages::-webkit-scrollbar-thumb {
  background: #ddd;
  border-radius: 3px;
}

/* 空状态 */
.chat-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  text-align: center;
  padding-bottom: 60px;
}
.empty-icon {
  margin-bottom: 16px;
  opacity: 0.7;
}
.chat-empty h3 {
  margin: 0 0 8px;
  font-size: 20px;
  color: #303133;
  font-weight: 600;
}
.chat-empty p {
  margin: 0 0 24px;
  color: #909399;
  font-size: 14px;
}
.quick-questions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
}
.quick-q-btn {
  padding: 8px 18px;
  border: 1px solid #dcdfe6;
  border-radius: 20px;
  background: #fff;
  color: #606266;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}
.quick-q-btn:hover {
  border-color: #409eff;
  color: #409eff;
  background: #ecf5ff;
}

/* 消息行 */
.message-row {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
}
.message-row.user {
  flex-direction: row-reverse;
}
.msg-avatar {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 600;
}
.ai-icon {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: linear-gradient(135deg, #409eff, #337ecc);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
}
.user-icon {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
  font-weight: 600;
}

.msg-bubble {
  max-width: 72%;
  position: relative;
}
.message-row.user .msg-bubble {
  text-align: right;
}

.msg-content {
  display: inline-block;
  padding: 12px 16px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.7;
  color: #303133;
  word-break: break-word;
  text-align: left;
}
.message-row.assistant .msg-content {
  background: #f4f6f9;
  border-top-left-radius: 4px;
}
.message-row.user .msg-content {
  background: linear-gradient(135deg, #409eff, #337ecc);
  color: #fff;
  border-top-right-radius: 4px;
}

/* markdown 内容样式 */
.msg-content :deep(p) {
  margin: 0 0 8px;
}
.msg-content :deep(p:last-child) {
  margin-bottom: 0;
}
.msg-content :deep(strong) {
  font-weight: 600;
}
.msg-content :deep(ul),
.msg-content :deep(ol) {
  margin: 4px 0;
  padding-left: 20px;
}
.msg-content :deep(li) {
  margin-bottom: 2px;
}
.msg-content :deep(.code-block) {
  margin: 8px 0;
  padding: 12px 16px;
  background: #1e1e1e;
  color: #d4d4d4;
  border-radius: 8px;
  overflow-x: auto;
  font-size: 13px;
  line-height: 1.5;
}
.msg-content :deep(.code-block code) {
  font-family: 'Consolas', 'Monaco', monospace;
}
.msg-content :deep(.inline-code) {
  padding: 2px 6px;
  background: rgba(0,0,0,0.06);
  border-radius: 4px;
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 13px;
}
.message-row.user .msg-content :deep(.inline-code) {
  background: rgba(255,255,255,0.2);
  color: #fff;
}

/* 打字光标 */
.typing-cursor {
  display: inline-block;
  width: 2px;
  height: 18px;
  background: #409eff;
  margin-left: 2px;
  animation: blink 1s step-end infinite;
  vertical-align: text-bottom;
}
@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0; }
}

/* 操作按钮 */
.msg-actions {
  margin-top: 6px;
}
.action-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: #c0c4cc;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.15s;
}
.action-btn:hover {
  background: #e8eaed;
  color: #606266;
}

/* 输入区域 */
.chat-input-area {
  padding: 12px 20px 16px;
  border-top: 1px solid #ebeef5;
}
.input-wrapper {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  background: #f4f6f9;
  border-radius: 12px;
  padding: 8px 8px 8px 16px;
  border: 1px solid transparent;
  transition: border-color 0.2s;
}
.input-wrapper:focus-within {
  border-color: #409eff;
  background: #fff;
}
.chat-input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14px;
  line-height: 1.5;
  resize: none;
  max-height: 120px;
  min-height: 24px;
  color: #303133;
  font-family: inherit;
}
.chat-input::placeholder {
  color: #c0c4cc;
}
.chat-input:disabled {
  opacity: 0.6;
}
.send-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border: none;
  border-radius: 50%;
  background: #409eff;
  color: #fff;
  cursor: pointer;
  font-size: 18px;
  transition: all 0.2s;
  flex-shrink: 0;
}
.send-btn:hover {
  background: #337ecc;
  transform: scale(1.05);
}
.send-btn.disabled {
  background: #c0c4cc;
  cursor: not-allowed;
  transform: none;
}
</style>
