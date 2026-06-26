<template>
  <div class="approval-steps" v-if="approval">
    <h4 class="section-title"><i class="el-icon-date"></i> 审批进度</h4>

    <div v-if="!approval.records?.length" class="empty-records">
      <i class="el-icon-document"></i>
      <p>暂无审批流程</p>
    </div>

    <div v-else class="steps-container">
      <el-steps :active="currentStepIndex" direction="vertical" finish-status="success" process-status="process">
        <el-step
          v-for="item in approval.records"
          :key="item.id"
          :title="item.nodeName || '审批节点'"
        >
          <template #icon>
            <div class="step-icon-wrapper" :class="recordClass(item)">
              <i :class="recordIcon(item)"></i>
            </div>
          </template>
          <template #description>
            <div class="record-detail">
              <div class="record-meta">
                <span>审批人：{{ item.approverName || '-' }}</span>
                <span v-if="item.actionTime">时间：{{ item.actionTime }}</span>
              </div>
              <div v-if="item.comment" class="record-comment">
                <i class="el-icon-chat-line-square"></i> {{ item.comment }}
              </div>
              <div v-if="isMyPending(item)" class="record-actions">
                <el-button type="success" size="small" @click="handleApprove(item)" :loading="actionLoading">
                  <i class="el-icon-check"></i> 同意
                </el-button>
                <el-button type="danger" size="small" @click="handleReject(item)" :loading="actionLoading">
                  <i class="el-icon-close"></i> 驳回
                </el-button>
              </div>
              <div v-else-if="item.action" class="record-action-tag">
                <el-tag :type="item.action === 'APPROVED' ? 'success' : 'danger'" size="small">
                  {{ item.action === 'APPROVED' ? '已同意' : '已驳回' }}
                </el-tag>
              </div>
              <div v-else class="record-action-tag">
                <el-tag type="primary" size="small">待处理</el-tag>
              </div>
            </div>
          </template>
        </el-step>
      </el-steps>
    </div>

    <div v-if="canWithdraw" class="withdraw-bar">
      <el-popconfirm title="确定撤回该申请？" confirmButtonText="确定" cancelButtonText="取消" @confirm="$emit('withdraw', approval.id)">
        <template #reference>
          <el-button type="warning" plain icon="el-icon-refresh-left" size="small">撤回申请</el-button>
        </template>
      </el-popconfirm>
    </div>

    <el-dialog v-model="showDialog" :title="dialogType === 'approve' ? '同意审批' : '驳回审批'" width="420px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item :label="dialogType === 'approve' ? '审批意见（可选）' : '驳回原因（必填）'">
          <el-input
            v-model="comment"
            type="textarea"
            :rows="4"
            :placeholder="dialogType === 'approve' ? '请输入审批意见...' : '请输入驳回原因...'"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button :type="dialogType === 'approve' ? 'success' : 'danger'" @click="confirmAction" :loading="actionLoading">
          {{ dialogType === 'approve' ? '确认同意' : '确认驳回' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useUserStore } from '@/store/user'
import { approveRecord, rejectRecord } from '@/api/approval'
import { ElMessage } from 'element-plus'

const props = defineProps({
  approval: { type: Object, default: null },
  applicantId: { type: [String, Number], default: null }
})

const emit = defineEmits(['approved', 'rejected', 'withdrawn'])

const userStore = useUserStore()
const actionLoading = ref(false)
const showDialog = ref(false)
const dialogType = ref('')
const comment = ref('')
const currentRecord = ref(null)

const currentUserId = computed(() => userStore.user?.id || userStore.user?.userId)

const canWithdraw = computed(() => {
  if (!props.approval) return false
  return String(props.applicantId) === String(currentUserId.value)
    && ['DRAFT', 'APPROVING'].includes(props.approval.status)
})

const currentStepIndex = computed(() => {
  const records = props.approval?.records || []
  const pendingIdx = records.findIndex(r => !r.action)
  return pendingIdx === -1 ? records.length : pendingIdx
})

function isMyPending(record) {
  return !record.action && String(record.approverId) === String(currentUserId.value)
}

function recordClass(record) {
  if (record.action === 'APPROVED') return 'approved'
  if (record.action === 'REJECTED') return 'rejected'
  if (isMyPending(record)) return 'pending-me'
  if (!record.action) return 'pending'
  return ''
}

function recordIcon(record) {
  if (record.action === 'APPROVED') return 'el-icon-check'
  if (record.action === 'REJECTED') return 'el-icon-close'
  return 'el-icon-time'
}

function handleApprove(record) {
  currentRecord.value = record
  dialogType.value = 'approve'
  comment.value = ''
  showDialog.value = true
}

function handleReject(record) {
  currentRecord.value = record
  dialogType.value = 'reject'
  comment.value = ''
  showDialog.value = true
}

async function confirmAction() {
  if (dialogType.value === 'reject' && !comment.value.trim()) {
    ElMessage.warning('请输入驳回原因')
    return
  }
  actionLoading.value = true
  try {
    if (dialogType.value === 'approve') {
      await approveRecord(currentRecord.value.id, { comment: comment.value })
      ElMessage.success('已同意')
      emit('approved')
    } else {
      await rejectRecord(currentRecord.value.id, { comment: comment.value })
      ElMessage.success('已驳回')
      emit('rejected')
    }
    showDialog.value = false
  } catch (e) {
    ElMessage.error(e || '操作失败')
  } finally {
    actionLoading.value = false
  }
}
</script>

<style scoped>
.approval-steps { margin-top: 24px; }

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

.empty-records {
  text-align: center;
  color: #c0c4cc;
  padding: 30px 0;
}
.empty-records i { font-size: 32px; display: block; margin-bottom: 8px; }

.steps-container { padding-left: 4px; }

.record-detail { padding-left: 4px; }
.record-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
}
.record-comment {
  font-size: 13px;
  color: #606266;
  margin-top: 4px;
  padding: 4px 8px;
  background: #f5f7fa;
  border-radius: 4px;
}
.record-comment i { color: #409eff; margin-right: 4px; }

.record-actions { margin-top: 8px; display: flex; gap: 8px; }
.record-action-tag { margin-top: 6px; }

.step-icon-wrapper {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  color: #fff;
}
.step-icon-wrapper.approved { background: #52c41a; }
.step-icon-wrapper.rejected { background: #ff4d4f; }
.step-icon-wrapper.pending { background: #dcdfe6; color: #909399; }
.step-icon-wrapper.pending-me {
  background: linear-gradient(135deg, #409eff, #337ecc);
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% { box-shadow: 0 0 0 0 rgba(64, 158, 255, 0.4); }
  50% { box-shadow: 0 0 0 8px rgba(64, 158, 255, 0); }
}

.withdraw-bar {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed #dcdfe6;
}
</style>
