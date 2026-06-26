<template>
  <div class="expense-detail" v-loading="loading">
    <el-card v-if="detail">
      <template #header>
        <div class="card-header">
          <span>报销详情</span>
          <el-tag :type="statusTagType(detail.status)" size="large">{{ statusLabel(detail.status) }}</el-tag>
        </div>
      </template>

      <!-- 基本信息 -->
      <el-descriptions :column="2" border class="info-section">
        <el-descriptions-item label="报销编号">{{ detail.id }}</el-descriptions-item>
        <el-descriptions-item label="报销类型">
          <el-tag :type="typeTagType(detail.expenseType)" size="small">{{ typeLabel(detail.expenseType) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="报销金额">
          <span class="amount-large">&yen;{{ Number(detail.amount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="发生日期">{{ detail.expenseDate }}</el-descriptions-item>
        <el-descriptions-item label="申请人">{{ detail.applicantName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="当前状态">
          <span class="status-text" :style="{ color: statusColor(detail.status), background: statusBgColor(detail.status) }">
            {{ statusLabel(detail.status) }}
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="申请时间">{{ detail.createdAt }}</el-descriptions-item>
      </el-descriptions>

      <!-- 费用说明 -->
      <div class="section-block">
        <h4 class="section-title"><i class="el-icon-edit-outline"></i> 费用说明</h4>
        <div class="desc-content">{{ detail.description || '-' }}</div>
      </div>

      <!-- 费用明细 -->
      <div class="section-block" v-if="detail.items && detail.items.length">
        <h4 class="section-title"><i class="el-icon-s-grid"></i> 费用明细</h4>
        <el-table :data="detail.items" border size="small" show-summary :summary-method="getSummary">
          <el-table-column prop="itemName" label="项目名称" min-width="140" />
          <el-table-column prop="itemAmount" label="金额(元)" width="140" align="right">
            <template #default="{ row }">
              &yen;{{ Number(row.itemAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="160" />
        </el-table>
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

      <!-- 凭证附件 -->
      <div class="section-block" v-if="detail.attachments && detail.attachments.length">
        <h4 class="section-title"><i class="el-icon-picture-outline"></i> 发票/凭证</h4>
        <div class="attachment-grid">
          <div v-for="(file, idx) in detail.attachments" :key="idx" class="attachment-card">
            <i class="el-icon-picture-outline-round"></i>
            <span>{{ file.fileName || file }}</span>
          </div>
        </div>
      </div>

      <!-- 操作区 -->
      <div class="action-bar">
        <el-button @click="$router.push('/expense/list')">返回列表</el-button>
        <el-button type="primary" @click="$router.push('/expense/apply')">新建报销</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getExpenseDetail } from '@/api/expense'
import { ElMessage } from 'element-plus'

const route = useRoute()
const loading = ref(false)
const detail = ref(null)

function getSummary({ columns, data }) {
  const sums = []
  columns.forEach((col, idx) => {
    if (idx === 0) { sums[idx] = '合计'; return }
    if (col.property === 'itemAmount') {
      sums[idx] = '\u00a5' + data.reduce((s, r) => s + (Number(r.itemAmount) || 0), 0).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
      return
    }
    sums[idx] = ''
  })
  return sums
}

function typeLabel(val) {
  const map = { TRAVEL: '差旅费', TRANSPORT: '交通费', MEAL: '餐饮费', OFFICE: '办公用品', ENTERTAINMENT: '业务招待', TRAINING: '培训费用', OTHER: '其他' }
  return map[val] || val || '-'
}
function typeTagType(val) {
  const map = { TRAVEL: '', TRANSPORT: 'success', MEAL: 'warning', OFFICE: 'info', ENTERTAINMENT: 'danger', TRAINING: '', OTHER: 'info' }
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
    detail.value = await getExpenseDetail(route.params.id)
  } catch (e) {
    ElMessage.error('加载报销详情失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => loadDetail())
</script>

<style scoped>
.expense-detail { max-width: 960px; }

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.card-header span { font-size: 17px; font-weight: 600; }

.info-section { margin-bottom: 24px; }

.amount-large {
  font-size: 18px;
  font-weight: 700;
  color: #f5222d;
  font-family: 'DIN Alternate', 'Roboto Mono', monospace;
}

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

.desc-content {
  background: #fafbfc;
  border-radius: 8px;
  padding: 16px 20px;
  line-height: 1.8;
  color: #606266;
  white-space: pre-wrap;
}

.timeline-content p { margin: 4px 0; font-size: 13px; color: #606266; }
.comment-text { color: #909399; }

.attachment-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 12px;
}
.attachment-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 18px 12px;
  background: #f5f7fa;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.2s;
}
.attachment-card:hover { background: #ecf5ff; transform: translateY(-2px); }
.attachment-card i { font-size: 32px; color: #409eff; }
.attachment-card span { font-size: 12px; color: #606266; text-align: center; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; width: 100%; }

.action-bar {
  margin-top: 28px;
  padding-top: 20px;
  border-top: 1px dashed #dcdfe6;
  text-align: right;
}

.expense-detail :deep(.el-card) { border-radius: 12px; }
.expense-detail :deep(.el-descriptions__label) { font-weight: 500; width: 110px; }
.expense-detail :deep(.el-table__footer-wrapper td) { font-weight: 700; color: #303133; }
</style>
