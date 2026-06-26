<template>
  <div class="work-order-detail">
    <!-- 工单不存在时的友好提示 -->
    <div v-if="notFound" class="not-found">
      <el-empty description="工单不存在或已被删除">
        <el-button type="primary" @click="$router.back()">返回</el-button>
        <el-button @click="$router.push('/work-order/my')">我的事务</el-button>
      </el-empty>
    </div>

    <el-card v-else-if="order">
      <template #header>
        <div class="header-info">
          <span class="order-id">{{ order.orderNo }}</span>
          <el-tag :class="statusMap[order.status]?.class" size="small">{{ statusMap[order.status]?.label }}</el-tag>
        </div>
      </template>
      
      <div class="order-info">
        <h2 class="order-title">{{ order.title }}</h2>
        
        <div class="info-row">
          <el-col :span="6">
            <div class="info-item">
              <span class="label">故障类型</span>
              <span class="value">{{ order.type }}</span>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="info-item">
              <span class="label">紧急程度</span>
              <el-tag :class="priorityMap[order.priority]?.class" size="small">{{ priorityMap[order.priority]?.label }}</el-tag>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="info-item">
              <span class="label">提交人</span>
              <span class="value">{{ order.creatorName }}</span>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="info-item">
              <span class="label">处理人</span>
              <span class="value">{{ order.assigneeName || '未分配' }}</span>
            </div>
          </el-col>
        </div>

        <div class="info-row">
          <el-col :span="6">
            <div class="info-item">
              <span class="label">提交时间</span>
              <span class="value">{{ order.createdAt }}</span>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="info-item">
              <span class="label">开始处理</span>
              <span class="value">{{ getProcessStartTime() || '-' }}</span>
            </div>
          </el-col>
          <el-col :span="6">
            <div class="info-item">
              <span class="label">完成时间</span>
              <span class="value">{{ order.completedAt || '-' }}</span>
            </div>
          </el-col>
        </div>
      </div>
      
      <div class="section">
        <h3>问题描述</h3>
        <p>{{ order.content }}</p>
      </div>

      <!-- 附件区域 -->
      <div class="section attachment-section">
        <h3>附件</h3>
        <div v-if="(order.attachments && order.attachments.length > 0) || attachments.length > 0" class="attachment-list">
          <div v-for="file in displayAttachments" :key="file.id || file.fileUrl" class="attachment-item">
            <el-icon><Document /></el-icon>
            <span class="file-name">{{ file.fileName }}</span>
            <span class="file-size">{{ formatFileSize(file.fileSize) }}</span>
            <a :href="getFileUrl(file)" target="_blank" class="download-link">打开/下载</a>
          </div>
        </div>
        <div v-else class="empty-attachments">暂无附件</div>
        <div class="upload-area">
          <el-upload
            :auto-upload="false"
            :show-file-list="false"
            :on-change="handleFileUpload"
            multiple
          >
            <el-button type="primary" size="small"><el-icon><Upload /></el-icon> 上传附件</el-button>
          </el-upload>
          <span class="upload-tip">支持上传任意文件，单文件不超过 10MB</span>
        </div>
      </div>

      <div v-if="order.resolution" class="section">
        <h3>解决方案</h3>
        <p>{{ order.resolution }}</p>
      </div>

      <div v-if="order.rating" class="section">
        <h3>评价信息</h3>
        <div class="rating-info">
          <div class="stars">
            <i v-for="i in 5" :key="i" :class="['el-icon', i <= order.rating ? 'el-icon-star-on' : 'el-icon-star-off']"></i>
          </div>
          <p class="review">{{ order.ratingComment }}</p>
        </div>
      </div>

      <div class="timeline-section">
        <h3>处理时间线</h3>
        <el-timeline>
          <el-timeline-item v-for="h in (order.histories || [])" :key="h.id" :timestamp="formatDate(h.createdAt)" placement="top">
            <el-card>{{ h.operatorName }} {{ getStatusLabel(h.fromStatus) }} → {{ getStatusLabel(h.toStatus) }} {{ h.remark ? ': ' + h.remark : '' }}</el-card>
          </el-timeline-item>
        </el-timeline>
      </div>
      
      <div class="comments-section">
        <h3>沟通记录</h3>
        <div v-if="order.comments && order.comments.length > 0" class="comments-list">
          <div v-for="comment in order.comments" :key="comment.id" class="comment-item">
            <div class="comment-header">
              <span class="comment-user">{{ comment.username }}</span>
              <span class="comment-time">{{ comment.createdAt }}</span>
            </div>
            <p class="comment-content">{{ comment.content }}</p>
          </div>
        </div>
        <div v-else class="empty-comments">暂无沟通记录</div>
        
        <div class="comment-input">
          <el-input v-model="commentText" placeholder="输入留言内容" @keyup.enter="submitComment" />
          <el-button type="primary" @click="submitComment">发送</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getWorkOrderDetail, addComment } from '@/api/workOrder'
import { uploadFile, addWorkOrderAttachment, deleteWorkOrderAttachment } from '@/api/attachment'
import { useUserStore } from '@/store/user'
import { WORK_ORDER_STATUS_MAP, PRIORITY_LEVEL_MAP } from '@/utils/dict'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, Upload } from '@element-plus/icons-vue'

const route = useRoute()
const userStore = useUserStore()

const order = ref(null)
const notFound = ref(false)
const commentText = ref('')
const attachments = ref([])

const statusMap = WORK_ORDER_STATUS_MAP
const priorityMap = PRIORITY_LEVEL_MAP

// 合并展示：工单详情返回的 attachments + 单独加载的
const displayAttachments = computed(() => {
  const fromOrder = order.value?.attachments || []
  if (fromOrder.length > 0) return fromOrder
  return attachments.value
})

function getStatusLabel(status) {
  if (!status) return ''
  return statusMap[status]?.label || status
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  return dateStr
}

function getProcessStartTime() {
  const histories = order.value?.histories || []
  const processingRecord = histories.find(h => h.toStatus === 'PROCESSING')
  return processingRecord ? formatDate(processingRecord.createdAt) : null
}

async function loadOrder() {
  const id = route.params.id
  if (!id) return

  try {
    order.value = await getWorkOrderDetail(id)
    notFound.value = false
  } catch (error) {
    console.error('Failed to load order:', error)
    order.value = null
    notFound.value = true
  }
}

// --- 附件相关（两步上传） ---
const API_BASE = 'http://localhost:8081'

async function loadAttachments() {
  // 工单详情接口已返回 attachments 字段，此函数作为备用
  const id = route.params.id
  if (!id) return
}

function formatFileSize(bytes) {
  if (!bytes || bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i]
}

function getFileUrl(file) {
  const url = file.fileUrl || file.filePath || file.url
  if (!url || url === '#') return '#'
  if (url.startsWith('http')) return url
  return API_BASE + url
}

// 两步上传：先上传文件获取 URL，再关联到工单
async function handleFileUpload(uploadFileObj) {
  const file = uploadFileObj.raw
  if (!file || !order.value?.id) return

  if (file.size / 1024 / 1024 > 10) {
    ElMessage.error('文件大小不能超过 10MB')
    return
  }

  try {
    // 第一步：上传文件
    const uploadedUrl = await uploadFile(file, 'order')
    let fileUrl = ''
    if (typeof uploadedUrl === 'string') {
      fileUrl = uploadedUrl
    } else if (uploadedUrl && typeof uploadedUrl === 'object') {
      fileUrl = uploadedUrl.url || uploadedUrl.data || uploadedUrl.filePath || ''
    }
    if (!fileUrl) throw new Error('上传未返回有效地址')

    // 第二步：关联到工单
    await addWorkOrderAttachment(order.value.id, {
      fileUrl,
      fileName: file.name,
      fileSize: file.size
    })
    ElMessage.success('附件上传成功')
    await loadOrder()
  } catch (e) {
    ElMessage.error('附件上传失败: ' + (e?.message || '未知错误'))
  }
}

async function submitComment() {
  if (!commentText.value.trim() || !order.value) return
  
  try {
    await addComment(order.value.id, {
      content: commentText.value
    })
    commentText.value = ''
    loadOrder()
    ElMessage.success('留言成功')
  } catch (error) {
    ElMessage.error(error || '留言失败')
  }
}

onMounted(() => {
  loadOrder()
  loadAttachments()
})
</script>

<style scoped>
.work-order-detail {
  max-width: 920px;
  margin: 0 auto;
  padding: 0 16px;
}

.work-order-detail :deep(.el-card) {
  border-radius: 12px;
}

.header-info {
  display: flex;
  align-items: center;
  gap: 16px;
}

.order-id {
  font-weight: 700;
  font-size: 17px;
  color: #1a1a1a;
}

.order-title {
  font-size: 21px;
  margin: 0 0 24px;
  color: #1a1a1a;
  font-weight: 600;
}

.info-row {
  margin-bottom: 20px;
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
  min-width: 140px;
}

.info-item .label {
  font-size: 12px;
  color: #aaa;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  font-weight: 500;
}

.info-item .value {
  font-size: 15px;
  color: #333;
  font-weight: 500;
}

.section {
  margin: 24px 0;
  padding: 18px 20px;
  background: #fafbfc;
  border-radius: 10px;
  border: 1px solid #f0f0f0;
}

.section h3 {
  margin: 0 0 12px;
  font-size: 14px;
  font-weight: 600;
  color: #444;
}

.section p {
  margin: 0;
  line-height: 1.7;
  color: #555;
}

.rating-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.stars {
  color: #faad14;
  font-size: 18px;
}

.review {
  color: #666;
  line-height: 1.6;
}

.timeline-section {
  margin: 24px 0;
}

.timeline-section h3 {
  margin: 0 0 18px;
  font-size: 15px;
  font-weight: 600;
  color: #444;
}

.comments-section {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid #f0f0f0;
}

.comments-section h3 {
  margin: 0 0 16px;
  font-size: 15px;
  font-weight: 600;
  color: #444;
}

.comments-list {
  margin-bottom: 16px;
}

.comment-item {
  padding: 14px 16px;
  background: #fafbfc;
  border-radius: 10px;
  margin-bottom: 10px;
  border: 1px solid #f0f0f0;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
}

.comment-user {
  font-weight: 600;
  font-size: 14px;
  color: #333;
}

.comment-time {
  font-size: 12px;
  color: #bbb;
}

.comment-content {
  margin: 0;
  color: #555;
  line-height: 1.6;
}

.empty-comments {
  text-align: center;
  padding: 32px;
  color: #bbb;
  background: #fafbfc;
  border-radius: 10px;
  border: 1px dashed #e0e0e0;
  margin-bottom: 16px;
  font-size: 13px;
}

.comment-input {
  display: flex;
  gap: 12px;
}

.comment-input .el-input {
  flex: 1;
}

.not-found {
  padding: 60px 20px;
}

.attachment-section .attachment-list {
  margin-bottom: 16px;
}

.attachment-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e8e8e8;
  margin-bottom: 8px;
}

.attachment-item i.el-icon-document {
  color: #409eff;
  font-size: 18px;
}

.file-name {
  flex: 1;
  font-size: 13px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-size {
  font-size: 12px;
  color: #999;
}

.download-link {
  font-size: 12px;
  color: #409eff;
  text-decoration: none;
  cursor: pointer;
}

.download-link:hover {
  text-decoration: underline;
}

.empty-attachments {
  text-align: center;
  padding: 24px;
  color: #bbb;
  background: #fafbfc;
  border-radius: 10px;
  border: 1px dashed #e0e0e0;
  margin-bottom: 16px;
  font-size: 13px;
}

.upload-area {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 12px;
}

.upload-tip {
  font-size: 12px;
  color: #bbb;
}
</style>