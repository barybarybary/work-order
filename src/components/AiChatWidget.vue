<template>
  <Teleport to="body">
    <!-- ========== 聊天弹窗 ========== -->
    <Transition name="bubble-pop">
      <div v-if="open" class="cb-dialog" :style="dialogStyle">
        <!-- 头部 -->
        <div class="cb-header">
          <div class="cb-header-left">
            <div class="cb-ai-icon">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
                <circle cx="12" cy="12" r="10"/>
                <path d="M8 14s1.5 2 4 2 4-2 4-2"/>
                <line x1="9" y1="9" x2="9.01" y2="9"/>
                <line x1="15" y1="9" x2="15.01" y2="9"/>
              </svg>
            </div>
            <div>
              <div class="cb-title">AI 助手</div>
              <div class="cb-status">在线 · 随时为你服务</div>
            </div>
          </div>
          <div class="cb-header-right">
            <button class="cb-hd-btn" @click="startNewChat" title="新对话">
              <el-icon :size="14"><Plus /></el-icon>
            </button>
            <button class="cb-hd-btn" @click="open = false" title="收起">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2.5">
                <line x1="5" y1="12" x2="19" y2="12"/>
              </svg>
            </button>
          </div>
        </div>

        <!-- 消息区 -->
        <div class="cb-messages" ref="msgContainer">
          <!-- 空状态 -->
          <div v-if="messages.length === 0" class="cb-empty">
            <div class="cb-empty-avatar">
              <svg viewBox="0 0 64 64" width="52" height="52">
                <circle cx="32" cy="32" r="30" fill="none" stroke="#409eff" stroke-width="2" stroke-dasharray="4 4"/>
                <circle cx="22" cy="27" r="4" fill="#409eff" opacity="0.8"/>
                <circle cx="42" cy="27" r="4" fill="#409eff" opacity="0.8"/>
                <path d="M20 42 Q32 52 44 42" fill="none" stroke="#409eff" stroke-width="2.5" stroke-linecap="round"/>
              </svg>
            </div>
            <h4>你好，有什么可以帮助你的？</h4>
            <p>试试问我工单相关的问题吧</p>
            <div class="cb-quick">
              <button v-for="(q, i) in quickQuestions" :key="i" @click="sendMessage(q)">
                <span class="cb-quick-icon">{{ ['📋','📊','📅'][i] }}</span>
                {{ q }}
              </button>
            </div>
          </div>

          <!-- 时间标签 -->
          <div v-if="messages.length > 0" class="cb-time-divider">
            <span>{{ todayLabel }}</span>
          </div>

          <!-- 消息列表 -->
          <div v-for="(msg, idx) in messages" :key="idx" class="cb-msg" :class="msg.role">
            <div class="cb-msg-avatar">
              <span v-if="msg.role === 'assistant'" class="cb-avatar-ai">
                <svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.5">
                  <circle cx="12" cy="12" r="10"/>
                  <path d="M8 14s1.5 2 4 2 4-2 4-2"/>
                </svg>
              </span>
              <span v-else class="cb-avatar-user">{{ userInitial }}</span>
            </div>
            <div class="cb-msg-main">
              <div class="cb-msg-name">{{ msg.role === 'assistant' ? 'AI 助手' : '我' }}</div>
              <div class="cb-msg-bubble" :class="msg.role">
                <div v-if="msg.role === 'assistant'" class="cb-msg-html" v-html="renderContent(msg.content)"></div>
                <div v-else class="cb-msg-text">{{ msg.content }}</div>
              </div>
              <span v-if="msg.role === 'assistant' && msg.streaming" class="cb-typing">|</span>
              <div v-if="msg.role === 'assistant' && !msg.streaming && msg.content" class="cb-msg-actions">
                <button class="cb-act-btn" @click="copyText(msg.content)" title="复制">
                  <el-icon :size="13"><DocumentCopy /></el-icon>
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- 输入区 -->
        <div class="cb-footer">
          <!-- 快捷工具栏 -->
          <div class="cb-toolbar">
            <button class="cb-tool-btn" :class="{ active: emojiOpen }" @click="toggleEmoji" title="表情">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="12" cy="12" r="10"/>
                <path d="M8 14s1.5 2 4 2 4-2 4-2"/>
                <line x1="9" y1="9" x2="9.01" y2="9"/>
                <line x1="15" y1="9" x2="15.01" y2="9"/>
              </svg>
            </button>
          </div>
          <!-- 表情面板 -->
          <Transition name="emoji-drop">
            <div v-if="emojiOpen" class="cb-emoji-panel" v-click-outside="closeEmoji">
              <div class="cb-emoji-tabs">
                <button
                  v-for="cat in emojiCategories"
                  :key="cat.key"
                  class="cb-emoji-tab"
                  :class="{ active: emojiTab === cat.key }"
                  @click="emojiTab = cat.key"
                >{{ cat.icon }}</button>
              </div>
              <div class="cb-emoji-grid">
                <button
                  v-for="em in currentEmojis"
                  :key="em"
                  class="cb-emoji-item"
                  @click="insertEmoji(em)"
                >{{ em }}</button>
              </div>
            </div>
          </Transition>
          <!-- 输入行 -->
          <div class="cb-input-row">
            <textarea
              ref="inputEl"
              v-model="inputText"
              class="cb-input"
              placeholder="输入消息..."
              rows="1"
              @keydown.enter.exact.prevent="sendMessage()"
              @input="autoResize"
              :disabled="isStreaming"
            ></textarea>
            <button
              v-if="!isStreaming"
              class="cb-send"
              :class="{ off: !inputText.trim() }"
              @click="sendMessage()"
              :disabled="!inputText.trim()"
            >
              <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
                <path d="M2.01 21L23 12 2.01 3 2 10l15 2-15 2z"/>
              </svg>
            </button>
            <button v-else class="cb-stop" @click="stopStreaming" title="停止生成">
              <svg viewBox="0 0 24 24" width="12" height="12" fill="currentColor">
                <rect x="6" y="6" width="12" height="12" rx="2"/>
              </svg>
            </button>
          </div>
        </div>
      </div>
    </Transition>

    <!-- ========== 悬浮气泡 ========== -->
    <Transition name="bubble-fade">
      <button
        v-if="!open"
        ref="bubbleRef"
        class="cb-float-btn"
        :style="bubbleStyle"
        @mousedown.prevent="onDragStart"
        @touchstart.prevent="onDragStart"
        @click="onBubbleClick"
        title="AI 助手"
      >
        <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <circle cx="12" cy="12" r="10"/>
          <path d="M8 14s1.5 2 4 2 4-2 4-2"/>
          <line x1="9" y1="9" x2="9.01" y2="9"/>
          <line x1="15" y1="9" x2="15.01" y2="9"/>
        </svg>
      </button>
    </Transition>
  </Teleport>
</template>

<script setup>
import { ref, nextTick, computed, reactive, onMounted, onUnmounted } from 'vue'
import { useUserStore } from '@/store/user'
import { chatStream } from '@/api/ai'
import { Plus, DocumentCopy } from '@element-plus/icons-vue'

const userStore = useUserStore()
const userInitial = computed(() => {
  const name = userStore.user?.name || userStore.user?.username || '?'
  return name.charAt(0).toUpperCase()
})

// 气泡拖拽
const bubbleRef = ref(null)
const bubblePos = reactive({ x: 0, y: 0 })
const dragging = ref(false)
const dragStart = reactive({ x: 0, y: 0, posX: 0, posY: 0 })
const hasMoved = ref(false)

const DIALOG_GAP = 96 // 弹窗与气泡间距
const PADDING = 16

const bubbleStyle = computed(() => {
  if (bubblePos.x === 0 && bubblePos.y === 0) return {}
  return {
    right: 'auto',
    bottom: 'auto',
    left: bubblePos.x + 'px',
    top: bubblePos.y + 'px'
  }
})

const dialogStyle = computed(() => {
  const btnW = 56
  const dlgW = 420
  const dlgH = 600
  const gap = 12
  let left, top

  if (bubblePos.x === 0 && bubblePos.y === 0) {
    // 默认右下角
    left = window.innerWidth - dlgW - 28
    top = window.innerHeight - dlgH - btnW - gap - 28
  } else {
    // 跟随气泡
    const bx = bubblePos.x + btnW / 2
    const by = bubblePos.y
    if (by > window.innerHeight / 2) {
      top = by - dlgH - gap
    } else {
      top = by + btnW + gap
    }
    if (bx < window.innerWidth / 2) {
      left = bubblePos.x
    } else {
      left = bubblePos.x + btnW - dlgW
    }
  }
  top = Math.max(8, Math.min(top, window.innerHeight - dlgH - 8))
  left = Math.max(8, Math.min(left, window.innerWidth - dlgW - 8))
  return {
    right: 'auto',
    bottom: 'auto',
    left: left + 'px',
    top: top + 'px'
  }
})

function onBubbleClick() {
  if (!hasMoved.value) {
    open.value = true
  }
}

function onDragStart(e) {
  dragging.value = true
  hasMoved.value = false
  const clientX = e.touches ? e.touches[0].clientX : e.clientX
  const clientY = e.touches ? e.touches[0].clientY : e.clientY

  const rect = bubbleRef.value.getBoundingClientRect()
  if (bubblePos.x === 0 && bubblePos.y === 0) {
    bubblePos.x = rect.left
    bubblePos.y = rect.top
  }
  dragStart.x = clientX
  dragStart.y = clientY
  dragStart.posX = bubblePos.x
  dragStart.posY = bubblePos.y

  document.addEventListener('mousemove', onDragMove)
  document.addEventListener('mouseup', onDragEnd)
  document.addEventListener('touchmove', onDragMove, { passive: false })
  document.addEventListener('touchend', onDragEnd)
}

function onDragMove(e) {
  if (!dragging.value) return
  const clientX = e.touches ? e.touches[0].clientX : e.clientX
  const clientY = e.touches ? e.touches[0].clientY : e.clientY
  const dx = clientX - dragStart.x
  const dy = clientY - dragStart.y
  if (Math.abs(dx) > 3 || Math.abs(dy) > 3) {
    hasMoved.value = true
  }
  if (!hasMoved.value) return

  const maxX = window.innerWidth - 56 - PADDING
  const maxY = window.innerHeight - 56 - PADDING
  bubblePos.x = Math.min(maxX, Math.max(PADDING, dragStart.posX + dx))
  bubblePos.y = Math.min(maxY, Math.max(PADDING, dragStart.posY + dy))
}

function onDragEnd() {
  dragging.value = false
  document.removeEventListener('mousemove', onDragMove)
  document.removeEventListener('mouseup', onDragEnd)
  document.removeEventListener('touchmove', onDragMove)
  document.removeEventListener('touchend', onDragEnd)
}

// 鼠标移入气泡时禁止页面文本选中
function onBubbleMouseEnter() {
  if (bubbleRef.value) {
    bubbleRef.value.style.userSelect = 'none'
  }
}

onMounted(() => {
  if (bubbleRef.value) {
    bubbleRef.value.addEventListener('mouseenter', onBubbleMouseEnter)
  }
})
onUnmounted(() => {
  document.removeEventListener('mousemove', onDragMove)
  document.removeEventListener('mouseup', onDragEnd)
  document.removeEventListener('touchmove', onDragMove)
  document.removeEventListener('touchend', onDragEnd)
})

const todayLabel = computed(() => {
  const d = new Date()
  return `${d.getFullYear()}/${d.getMonth() + 1}/${d.getDate()}`
})

// 核心状态
const open = ref(false)
const messages = ref([])
const inputText = ref('')
const inputEl = ref(null)
const msgContainer = ref(null)
const isStreaming = ref(false)
const conversationId = ref(null)
let streamController = null

// 表情
const emojiOpen = ref(false)
const emojiTab = ref('face')

const emojiCategories = [
  { key: 'face', icon: '😀' },
  { key: 'gesture', icon: '👍' },
  { key: 'object', icon: '💡' },
  { key: 'symbol', icon: '❤️' }
]

const emojiMap = {
  face: ['😀','😃','😄','😁','😆','😅','🤣','😂','🙂','😊','😇','🥰','😍','🤩','😘','😗','😚','😋','😛','😜','🤪','😝','🤑','🤗','🤭','🤫','🤔','🤐','🤨','😐','😑','😶','😏','😒','🙄','😬','🤥','😌','😔','😪','🤤','😴','😷','🤒','🤕','🤢','🤮','🥵','🥶','😵','🤯','😕','😟','🙁','😮','😯','😲','😳','🥺','😦','😧','😨','😰','😥','😢','😭','😱','😖','😣','😞','😓','😩','😫','🥱','😤','😡','😠','🤬','💀','☠️','💩','🤡','👹','👺','👻','👽','🤖','😺','😸','😹','😻','😼','😽','🙀','😿','😾'],
  gesture: ['👋','🤚','✋','🖐','👌','🤌','🤏','✌️','🤞','🤟','🤘','🤙','👈','👉','👆','🖕','👇','☝️','👍','👎','✊','👊','🤛','🤜','👏','🙌','👐','🤲','🤝','🙏','✍️','💅','🤳','💪','🦵','🦶','👂','🦻','👃','🧠','🦷','🦴','👀','👁','👅','👄'],
  object: ['💼','📁','📂','📋','📝','📌','📎','🖇','✂️','🔍','🔎','💡','💰','💳','💵','📱','💻','🖥','⌨️','🖨','📞','📟','📠','📺','📻','🎙','🎚','🎛','⏰','⌚️','📡','🔋','🔌','🛠','⚙️','🔧','🔨','⚒','🪓','💣','🔪','🗡','⚔️','🛡','📦','🏷','📅','📆','🗓','📇','📈','📉','📊'],
  symbol: ['❤️','🧡','💛','💚','💙','💜','🖤','🤍','🤎','💔','❣️','💕','💞','💓','💗','💖','💘','💝','💟','☮️','✝️','☪️','🕉','☸️','✡️','🔯','🕎','☯️','☦️','🛐','♈️','♉️','♊️','♋️','♌️','♍️','♎️','♏️','♐️','♑️','♒️','♓️','⛎','✅','❌','❓','❗️','💯','🔞','⚠️','🚸','♻️','☢️','☣️','⬆️','↗️','➡️','↘️','⬇️','↙️','⬅️','↖️','↕️','↔️','🔄','🔃','🔙','🔚','🔛','🔜','🔝']
}

const currentEmojis = computed(() => emojiMap[emojiTab.value] || emojiMap.face)

function toggleEmoji() {
  emojiOpen.value = !emojiOpen.value
}
function closeEmoji() {
  emojiOpen.value = false
}
function insertEmoji(em) {
  inputText.value += em
  autoResize()
  inputEl.value?.focus()
}

// click-outside 指令
const vClickOutside = {
  mounted(el, binding) {
    el.__clickOutside = (e) => {
      if (!(el === e.target || el.contains(e.target))) {
        binding.value(e)
      }
    }
    document.addEventListener('click', el.__clickOutside)
  },
  unmounted(el) {
    document.removeEventListener('click', el.__clickOutside)
  }
}

const quickQuestions = [
  '我有哪些待处理的高优工单？',
  '帮我看看最近提交的工单进展',
  '今天有多少新工单？'
]

function startNewChat() {
  if (isStreaming.value) return
  conversationId.value = null
  messages.value = []
}

async function sendMessage(text) {
  const msgText = (text || inputText.value).trim()
  if (!msgText || isStreaming.value) return
  inputText.value = ''
  resetTextarea()
  emojiOpen.value = false

  messages.value.push({ role: 'user', content: msgText, streaming: false })
  await scrollToBottom()

  const aiMsg = { role: 'assistant', content: '', streaming: true }
  messages.value.push(aiMsg)
  isStreaming.value = true

  streamController = chatStream(msgText, {
    onStart(convId) { conversationId.value = convId },
    onChunk(text) { aiMsg.content += text; scrollToBottom() },
    onDone() {
      aiMsg.streaming = false
      isStreaming.value = false
      streamController = null
    },
    onError(err) {
      aiMsg.content = aiMsg.content || `出错了：${err}`
      aiMsg.streaming = false
      isStreaming.value = false
      streamController = null
    }
  }, conversationId.value)
}

function stopStreaming() {
  if (streamController) { streamController.abort(); streamController = null }
  const last = messages.value[messages.value.length - 1]
  if (last && last.role === 'assistant') last.streaming = false
  isStreaming.value = false
}

async function copyText(text) {
  try { await navigator.clipboard.writeText(text); ElMessage.success('已复制') } catch { ElMessage.error('复制失败') }
}

function renderContent(text) {
  if (!text) return ''
  let html = escapeHtml(text)
  html = html.replace(/```(\w*)\n([\s\S]*?)```/g, (_, lang, code) => `<pre class="md-code"><code>${code.trim()}</code></pre>`)
  html = html.replace(/`([^`]+)`/g, '<code class="md-inline">$1</code>')
  html = html.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
  html = html.replace(/^- (.+)$/gm, '<li>$1</li>')
  html = html.replace(/(<li>.*<\/li>)/s, '<ul>$1</ul>')
  html = html.replace(/\n\n/g, '</p><p>')
  html = html.replace(/\n/g, '<br>')
  if (!html.startsWith('<')) html = `<p>${html}</p>`
  return html
}

function escapeHtml(text) {
  const map = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }
  return text.replace(/[&<>"']/g, ch => map[ch])
}

function autoResize() {
  const el = inputEl.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 90) + 'px'
}
function resetTextarea() {
  if (inputEl.value) inputEl.value.style.height = 'auto'
}
async function scrollToBottom() {
  await nextTick()
  const el = msgContainer.value
  if (el) el.scrollTop = el.scrollHeight
}
</script>

<style scoped>
/* ==================== 悬浮气泡 ==================== */
.cb-float-btn {
  position: fixed;
  bottom: 28px;
  right: 28px;
  z-index: 2000;
  width: 56px;
  height: 56px;
  border: none;
  border-radius: 50%;
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
  color: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 24px rgba(79, 172, 254, 0.45);
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
}
.cb-float-btn:hover {
  transform: scale(1.1);
  box-shadow: 0 8px 32px rgba(79, 172, 254, 0.6);
}
.cb-float-btn:active {
  transform: scale(0.95);
}

/* ==================== 弹窗 ==================== */
.cb-dialog {
  position: fixed;
  z-index: 2000;
  width: 420px;
  height: 600px;
  max-height: calc(100vh - 130px);
  background: #fff;
  border-radius: 20px;
  box-shadow:
    0 12px 48px rgba(0, 0, 0, 0.12),
    0 2px 8px rgba(0, 0, 0, 0.06);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* ==================== Header ==================== */
.cb-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 18px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #fff;
  flex-shrink: 0;
}
.cb-header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}
.cb-ai-icon {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.cb-title {
  font-size: 15px;
  font-weight: 600;
  line-height: 1.2;
}
.cb-status {
  font-size: 11px;
  opacity: 0.75;
  font-weight: 400;
}
.cb-header-right {
  display: flex;
  gap: 4px;
}
.cb-hd-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.15);
  color: #fff;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.2s;
}
.cb-hd-btn:hover {
  background: rgba(255, 255, 255, 0.28);
}

/* ==================== Messages ==================== */
.cb-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px 18px;
  background: #f7f8fc;
}
.cb-messages::-webkit-scrollbar { width: 5px; }
.cb-messages::-webkit-scrollbar-track { background: transparent; }
.cb-messages::-webkit-scrollbar-thumb { background: #d4d8e0; border-radius: 4px; }
.cb-messages::-webkit-scrollbar-thumb:hover { background: #bcc1cc; }

/* 空状态 */
.cb-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  text-align: center;
  padding-bottom: 20px;
}
.cb-empty-avatar {
  margin-bottom: 12px;
}
.cb-empty h4 {
  margin: 0 0 6px;
  font-size: 16px;
  color: #2c3e50;
  font-weight: 600;
}
.cb-empty p {
  margin: 0 0 18px;
  font-size: 13px;
  color: #95a5a6;
}
.cb-quick {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
  max-width: 280px;
}
.cb-quick button {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  border: 1px solid #e8ecf1;
  border-radius: 12px;
  background: #fff;
  color: #4a5568;
  font-size: 13px;
  cursor: pointer;
  text-align: left;
  transition: all 0.2s;
  box-shadow: 0 1px 2px rgba(0,0,0,0.03);
}
.cb-quick button:hover {
  border-color: #667eea;
  color: #667eea;
  background: #f5f3ff;
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.12);
}
.cb-quick-icon {
  font-size: 16px;
}

/* 时间分割线 */
.cb-time-divider {
  text-align: center;
  margin-bottom: 16px;
}
.cb-time-divider span {
  display: inline-block;
  padding: 3px 12px;
  background: #e8ecf1;
  border-radius: 10px;
  font-size: 11px;
  color: #95a5a6;
}

/* 消息项 */
.cb-msg {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
}
.cb-msg.user {
  flex-direction: row-reverse;
}
.cb-msg-avatar {
  flex-shrink: 0;
  padding-top: 2px;
}
.cb-avatar-ai {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: #fff;
}
.cb-avatar-user {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: linear-gradient(135deg, #f093fb, #f5576c);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
}
.cb-msg-main {
  max-width: 78%;
}
.cb-msg-name {
  font-size: 11px;
  color: #a0aec0;
  margin-bottom: 4px;
  padding: 0 4px;
}
.cb-msg.user .cb-msg-name {
  text-align: right;
}
.cb-msg-bubble {
  padding: 10px 14px;
  border-radius: 16px;
  font-size: 13px;
  line-height: 1.65;
  color: #2d3748;
  word-break: break-word;
  position: relative;
}
.cb-msg.assistant .cb-msg-bubble {
  background: #fff;
  border-top-left-radius: 4px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}
.cb-msg.user .cb-msg-bubble {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #fff;
  border-top-right-radius: 4px;
}
/* 纯emoji消息（仅有表情）变大显示 */
/* .cb-msg-bubble :deep(.emoji-only) { font-size: 28px; line-height: 1.3; } */

/* Markdown */
.cb-msg-bubble :deep(p) { margin: 0 0 6px; }
.cb-msg-bubble :deep(p:last-child) { margin-bottom: 0; }
.cb-msg-bubble :deep(strong) { font-weight: 700; }
.cb-msg-bubble :deep(ul),
.cb-msg-bubble :deep(ol) { margin: 4px 0; padding-left: 18px; }
.cb-msg-bubble :deep(li) { margin-bottom: 2px; }
.cb-msg-bubble :deep(.md-code) {
  margin: 6px 0;
  padding: 10px 12px;
  background: #1a202c;
  color: #e2e8f0;
  border-radius: 8px;
  overflow-x: auto;
  font-size: 12px;
  line-height: 1.55;
}
.cb-msg-bubble :deep(.md-code code) {
  font-family: 'SF Mono', 'Consolas', 'Monaco', monospace;
}
.cb-msg-bubble :deep(.md-inline) {
  padding: 2px 5px;
  background: rgba(0, 0, 0, 0.07);
  border-radius: 4px;
  font-family: 'SF Mono', 'Consolas', 'Monaco', monospace;
  font-size: 12px;
}
.cb-msg.user .cb-msg-bubble :deep(.md-inline) {
  background: rgba(255, 255, 255, 0.2);
}

/* 打字光标 */
.cb-typing {
  display: inline-block;
  width: 2px;
  height: 15px;
  background: #667eea;
  margin-left: 2px;
  margin-top: 2px;
  animation: cb-blink 1s step-end infinite;
  vertical-align: middle;
  border-radius: 1px;
}
@keyframes cb-blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0; }
}

/* 操作按钮 */
.cb-msg-actions {
  margin-top: 4px;
  padding-left: 2px;
}
.cb-act-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: #cbd5e0;
  cursor: pointer;
  font-size: 13px;
  transition: all 0.15s;
}
.cb-act-btn:hover {
  background: #edf2f7;
  color: #4a5568;
}

/* ==================== 底部输入区 ==================== */
.cb-footer {
  flex-shrink: 0;
  background: #fff;
  border-top: 1px solid #edf2f7;
  position: relative;
}
.cb-toolbar {
  display: flex;
  padding: 6px 16px 0;
  gap: 2px;
}
.cb-tool-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #a0aec0;
  cursor: pointer;
  transition: all 0.15s;
}
.cb-tool-btn:hover {
  background: #f7f8fc;
  color: #667eea;
}
.cb-tool-btn.active {
  background: #f0f0ff;
  color: #667eea;
}

/* 表情面板 */
.cb-emoji-panel {
  position: absolute;
  bottom: 100%;
  left: 0;
  right: 0;
  background: #fff;
  border: 1px solid #edf2f7;
  border-radius: 14px;
  margin: 0 12px 8px;
  box-shadow: 0 -4px 20px rgba(0, 0, 0, 0.08);
  overflow: hidden;
  z-index: 10;
}
.cb-emoji-tabs {
  display: flex;
  border-bottom: 1px solid #f0f0f5;
  padding: 4px 6px;
  gap: 2px;
}
.cb-emoji-tab {
  width: 32px;
  height: 28px;
  border: none;
  border-radius: 6px;
  background: transparent;
  font-size: 15px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.15s;
}
.cb-emoji-tab:hover {
  background: #f7f8fc;
}
.cb-emoji-tab.active {
  background: #f0f0ff;
}
.cb-emoji-grid {
  display: grid;
  grid-template-columns: repeat(10, 1fr);
  gap: 2px;
  padding: 8px;
  max-height: 200px;
  overflow-y: auto;
}
.cb-emoji-grid::-webkit-scrollbar { width: 4px; }
.cb-emoji-grid::-webkit-scrollbar-thumb { background: #ddd; border-radius: 2px; }
.cb-emoji-item {
  width: 100%;
  aspect-ratio: 1;
  border: none;
  border-radius: 6px;
  background: transparent;
  font-size: 18px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.1s;
}
.cb-emoji-item:hover {
  background: #f0f2ff;
  transform: scale(1.15);
}

/* 表情面板动画 */
.emoji-drop-enter-active { transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1); }
.emoji-drop-leave-active { transition: all 0.15s ease-in; }
.emoji-drop-enter-from,
.emoji-drop-leave-to { opacity: 0; transform: translateY(10px); }

/* 输入行 */
.cb-input-row {
  display: flex;
  align-items: flex-end;
  gap: 6px;
  padding: 8px 12px 10px 6px;
}
.cb-input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  font-size: 13px;
  line-height: 1.55;
  resize: none;
  max-height: 90px;
  min-height: 24px;
  color: #2d3748;
  font-family: inherit;
  padding: 4px 8px;
}
.cb-input::placeholder {
  color: #cbd5e0;
}
.cb-input:disabled {
  opacity: 0.5;
}
.cb-send {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border: none;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea, #764ba2);
  color: #fff;
  cursor: pointer;
  transition: all 0.2s;
  flex-shrink: 0;
  box-shadow: 0 2px 8px rgba(102, 126, 234, 0.3);
}
.cb-send:hover {
  transform: scale(1.05);
  box-shadow: 0 4px 14px rgba(102, 126, 234, 0.45);
}
.cb-send.off {
  background: #cbd5e0;
  box-shadow: none;
  cursor: not-allowed;
  transform: none;
}
.cb-stop {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border: 1.5px solid #fc8181;
  border-radius: 50%;
  background: #fff;
  color: #fc8181;
  cursor: pointer;
  flex-shrink: 0;
  transition: all 0.2s;
}
.cb-stop:hover {
  background: #fff5f5;
}

/* ==================== 过渡动画 ==================== */
.bubble-pop-enter-active {
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.bubble-pop-leave-active {
  transition: all 0.2s ease-in;
}
.bubble-pop-enter-from {
  opacity: 0;
  transform: translateY(30px) scale(0.9);
}
.bubble-pop-leave-to {
  opacity: 0;
  transform: translateY(15px) scale(0.92);
}

.bubble-fade-enter-active,
.bubble-fade-leave-active {
  transition: all 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.bubble-fade-enter-from,
.bubble-fade-leave-to {
  opacity: 0;
  transform: scale(0.7);
}
</style>
