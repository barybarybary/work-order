<template>
  <div class="leave-detail" v-loading="loading">
    <el-card v-if="detail">
      <template #header>
        <div class="card-header">
          <span>请假详情</span>
          <el-tag :type="statusTagType(detail.status)" size="large">{{ statusLabel(detail.status) }}</el-tag>
        </div>
      </template>

      <!-- 基本信息 -->
      <el-descriptions :column="2" border class="info-section">
        <el-descriptions-item label="申请编号">{{ detail.id }}</el-descriptions-item>
        <el-descriptions-item label="请假类型">
          <el-tag :type="typeTagType(detail.leaveType)" size="small">{{ typeLabel(detail.leaveType) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="开始时间">{{ detail.startDate }}</el-descriptions-item>
        <el-descriptions-item label="结束时间">{{ detail.endDate }}</el-descriptions-item>
        <el-descriptions-item label="请假天数">{{ detail.days }} 天</el-descriptions-item>
        <el-descriptions-item label="申请人">{{ detail.applicantName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="当前状态">
          <span class="status-text" :style="{ color: statusColor(detail.status), background: statusBgColor(detail.status) }">
            {{ statusLabel(detail.status) }}
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="申请时间">{{ detail.createdAt }}</el-descriptions-item>
      </el-descriptions>

      <!-- 请假原因 -->
      <div class="section-block">
        <h4 class="section-title"><i class="el-icon-edit-outline"></i> 请假原因</h4>
        <div class="reason-content">{{ detail.reason || '-' }}</div>
      </div>

      <!-- 审批流程 -->
      <div class="section-block" v-if="detail.records && detail.records.length">
        <h4 class="section-title"><i class="el-icon-date"></i> 审批进度</h4>
        <el-timeline>
          <el-timeline-item
            v-for="record in detail.records"
            :key="record.id"
            :timestamp="record.actionTime || record.createdAt"
            placement="top"
            :type="recordTimelineType(record)"
            :hollow="!record.action"
          >
            <div class="timeline-content">
              <strong>{{ record.nodeName || record.approverRole || '审批节点' }}</strong>
              <p>审批人：{{ record.approverName || '待指定' }}</p>
              <p v-if="record.action">
                <el-tag :type="record.action === 'APPROVED' ? 'success' : 'danger'" size="small">
                  {{ record.action === 'APPROVED' ? '同意' : '驳回' }}
                </el-tag>
                <span v-if="record.comment" class="comment-text">：{{ record.comment }}</span>
              </p>
              <p v-else><el-tag type="warning" size="small">待处理</el-tag></p>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>

      <!-- 附件 -->
      <div class="section-block" v-if="detail.attachments && detail.attachments.length">
        <h4 class="section-title"><i class="el-icon-paperclip"></i> 附件</h4>
        <div class="attachment-list">
          <div v-for="(file, idx) in detail.attachments" :key="idx" class="attachment-item">
            <i class="el-icon-document"></i>
            <span>{{ file.fileName || file }}</span>
          </div>
        </div>
      </div>

      <!-- 操作区 -->
      <div class="action-bar">
        <el-button @click="$router.push('/leave/list')">返回列表</el-button>
        <el-button type="primary" @click="$router.push('/leave/apply')">新建请假</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getLeaveDetail } from '@/api/leave'
import { ElMessage } from 'element-plus'

const route = useRoute()
const loading = ref(false)
const detail = ref(null)

function typeLabel(val) {
  const map = { PERSONAL: '事假', SICK: '病假', ANNUAL: '年假', MARRIAGE: '婚假', MATERNITY: '产假/陪产假', OTHER: '其他' }
  return map[val] || val || '-'
}
function typeTagType(val) {
  const map = { PERSONAL: '', SICK: 'danger', ANNUAL: 'success', MARRIAGE: 'warning', MATERNITY: 'info', OTHER: 'info' }
  return map[val] || ''
}

function statusLabel(status) {
  const map = { PENDING: '待审批', APPROVED: '已通过', REJECTED: '已驳回', CANCELLED: '已撤销' }
  return map[status] || status || '-'
}
function statusColor(status) {
  const map = { PENDING: '#1890ff', APPROVED: '#52c41a', REJECTED: '#ff4d4f', CANCELLED: '#909399' }
  return map[status] || '#909399'
}
function statusBgColor(status) {
  const map = { PENDING: '#e6f7ff', APPROVED: '#f6ffed', REJECTED: '#fff1f0', CANCELLED: '#f5f5f5' }
  return map[status] || '#f5f5f5'
}
function statusTagType(status) {
  const map = { PENDING: '', APPROVED: 'success', REJECTED: 'danger', CANCELLED: 'info' }
  return map[status] || 'info'
}

function recordTimelineType(record) {
  if (record.action === 'APPROVED') return 'success'
  if (record.action === 'REJECTED') return 'danger'
  return 'warning'
}

async function loadDetail() {
  loading.value = true
  try {
    detail.value = await getLeaveDetail(route.params.id)
  } catch (e) {
    ElMessage.error('加载请假详情失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => loadDetail())
</script>

<style scoped>
.leave-detail { max-width: 900px; }

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.card-header span { font-size: 17px; font-weight: 600; }

.info-section { margin-bottom: 24px; }

.status-text {
  display: inline-block;
  padding: 2px 12px;
  border-radius: 12px;
  font-size: 13px;
  font-weight: 500;
}

.section-block { margin-top: 28px; }

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  margin: 0 0 14px;
  padding-bottom: 10px;
  border-bottom: 2px solid #f0f0f0;
  display: flex;
  align-items: center;
  gap: 8px;
}
.section-title i { color: #409eff; }

.reason-content {
  background: #fafbfc;
  border-radius: 8px;
  padding: 16px 20px;
  line-height: 1.8;
  color: #606266;
  white-space: pre-wrap;
}

.timeline-content p { margin: 4px 0; font-size: 13px; color: #606266; }
.comment-text { color: #909399; }

.attachment-list { display: flex; flex-wrap: wrap; gap: 10px; }
.attachment-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  background: #f5f7fa;
  border-radius: 6px;
  font-size: 13px;
  color: #409eff;
  cursor: pointer;
}
.attachment-item:hover { background: #ecf5ff; }
.attachment-item i { font-size: 16px; }

.action-bar {
  margin-top: 28px;
  padding-top: 20px;
  border-top: 1px dashed #dcdfe6;
  text-align: right;
}

.leave-detail :deep(.el-card) { border-radius: 12px; }
.leave-detail :deep(.el-descriptions__label) { font-weight: 500; width: 110px; }
</style>
