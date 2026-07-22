<template>
  <div class="approval-detail" v-loading="loading">
    <el-card v-if="detail">
      <template #header>
        <div class="card-header">
          <span>审批详情 #{{ detail.id }}</span>
          <StatusDot :status="detail.status" />
        </div>
      </template>

      <el-descriptions :column="2" border size="small">
        <el-descriptions-item label="审批编号">{{ detail.id }}</el-descriptions-item>
        <el-descriptions-item label="申请标题">{{ detail.title }}</el-descriptions-item>
        <el-descriptions-item label="审批模板">{{ detail.templateName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="申请人">{{ detail.applicantName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="当前状态"><StatusDot :status="detail.status" /></el-descriptions-item>
        <el-descriptions-item label="当前节点">第 {{ detail.currentNodeOrder || '?' }} 级</el-descriptions-item>
        <el-descriptions-item label="申请时间">{{ detail.createdAt || '-' }}</el-descriptions-item>
      </el-descriptions>

      <!-- 表单数据 -->
      <div v-if="detail.formData && Object.keys(detail.formData).length" class="detail-section">
        <strong>表单数据</strong>
        <div class="form-grid">
          <div v-for="[key, val] in formEntries" :key="key" class="form-field">
            <span class="field-label">{{ getFieldLabel(key) }}</span>
            <span class="field-value">{{ formatValue(val) }}</span>
          </div>
        </div>
      </div>

      <!-- AI 审批智能分析卡片 -->
      <div v-if="aiInsight && aiInsight.summary" class="ai-insight-card">
        <div class="ai-card-header">
          <span class="ai-card-title">
            <el-icon><MagicStick /></el-icon> AI 审批智能分析
          </span>
          <span class="ai-card-close" @click="aiInsight = null"><el-icon><Close /></el-icon></span>
        </div>
        <div class="ai-card-body">
          <!-- 摘要 -->
          <div class="insight-section">
            <div class="insight-label">摘要</div>
            <div class="insight-summary">{{ aiInsight.summary }}</div>
          </div>
          <!-- 风险标记 -->
          <div v-if="aiInsight.riskFlags && aiInsight.riskFlags.length" class="insight-section">
            <div class="insight-label">风险标记</div>
            <div class="risk-list">
              <div v-for="(risk, idx) in aiInsight.riskFlags" :key="idx" class="risk-item">
                <el-tag :type="riskTagType(risk.level)" size="small">{{ risk.level || 'INFO' }}</el-tag>
                <span class="risk-desc">{{ risk.description || risk.desc || risk.message || risk }}</span>
              </div>
            </div>
          </div>
          <!-- 审批建议 -->
          <div class="insight-section">
            <div class="insight-label">审批建议</div>
            <el-tag :type="recommendationTagType(aiInsight.recommendation)" size="large" effect="dark">
              {{ aiInsight.recommendation || '-' }}
            </el-tag>
          </div>
          <!-- 判断理由 -->
          <div v-if="aiInsight.reasoning" class="insight-section">
            <div class="insight-label">判断理由</div>
            <div class="insight-reasoning">{{ aiInsight.reasoning }}</div>
          </div>
        </div>
      </div>

      <!-- 审批步骤（复用组件） -->
      <ApprovalSteps
        :approval="detail"
        :applicant-id="detail.applicantId"
        @approved="loadDetail"
        @rejected="loadDetail"
        @withdrawn="$router.push('/approval/workbench')"
      />

      <!-- AI 智能分析（手动触发） -->
      <div class="detail-section ai-section">
        <div class="ai-header">
          <strong>AI 智能分析</strong>
          <el-button type="primary" size="small" @click="fetchInsight" :loading="insightLoading">
            {{ insightData ? '重新分析' : '开始分析' }}
          </el-button>
        </div>
        <div v-if="insightLoading" class="ai-loading">
          <el-icon class="is-loading"><Loading /></el-icon> AI 正在分析中...
        </div>
        <div v-else-if="insightData" class="ai-result">
          <div class="ai-row"><span>概括：</span>{{ insightData.summary }}</div>
          <div class="ai-row"><span>建议：</span>
            <el-tag :type="recTag(insightData.recommendation)">{{ insightData.recommendation }}</el-tag>
          </div>
          <div class="ai-row"><span>依据：</span>{{ insightData.reasoning }}</div>
          <div v-if="insightData.riskFlags?.length" class="ai-risks">
            <span>风险点：</span>
            <div v-for="(r, i) in insightData.riskFlags" :key="i" class="risk-item">
              <el-tag :type="r.level === 'CRITICAL' ? 'danger' : r.level === 'WARNING' ? 'warning' : 'info'" size="small">
                {{ r.level }}
              </el-tag>
              <span v-if="r.field">字段「{{ r.field }}」</span>
              <span>{{ r.description }}</span>
            </div>
          </div>
        </div>
        <div v-else class="ai-hint">点击按钮让 AI 帮你分析该审批单的风险和建议</div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getInstanceDetail } from '@/api/approval'
import { approvalInsight, getApprovalInsight } from '@/api/ai'
import { ElMessage } from 'element-plus'
import { MagicStick, Close, Loading } from '@element-plus/icons-vue'
import ApprovalSteps from '@/components/ApprovalSteps.vue'
import StatusDot from '@/views/leave/StatusDot.vue'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const detail = ref(null)

// --- AI 审批智能分析 ---
const aiInsight = ref(null)

// --- AI 手动分析 ---
const insightLoading = ref(false)
const insightData = ref(null)

function recTag(rec) {
  if (!rec) return ''
  if (rec.includes('通过')) return 'success'
  if (rec.includes('驳回')) return 'danger'
  return 'warning'
}

async function fetchInsight() {
  insightLoading.value = true
  try {
    const res = await getApprovalInsight(route.params.id)
    insightData.value = res
  } catch (e) {
    ElMessage.error('AI 分析失败')
  } finally {
    insightLoading.value = false
  }
}

const formEntries = computed(() => {
  if (!detail.value?.formData) return []
  const fd = typeof detail.value.formData === 'string' ? (() => { try { return JSON.parse(detail.value.formData) } catch { return {} } })() : detail.value.formData
  return Object.entries(fd)
})

function getFieldLabel(key) {
  if (detail.value?.templateFormSchema) {
    try {
      const schema = typeof detail.value.templateFormSchema === 'string' ? JSON.parse(detail.value.templateFormSchema) : detail.value.templateFormSchema
      const f = Array.isArray(schema)?.find(s => s.field === key)
      if (f) return f.label
    } catch { /* */ }
  }
  return key
}
function formatValue(v) { if (v == null) return '-'; if (typeof v === 'object') return JSON.stringify(v); return String(v) }

// --- AI 审批智能分析 ---
function riskTagType(level) {
  switch (level) {
    case 'INFO': return 'info'
    case 'WARNING': return 'warning'
    case 'CRITICAL': return 'danger'
    default: return 'info'
  }
}

function recommendationTagType(recommendation) {
  if (!recommendation) return 'info'
  if (recommendation.includes('通过')) return 'success'
  if (recommendation.includes('驳回') || recommendation.includes('拒绝')) return 'danger'
  if (recommendation.includes('核实') || recommendation.includes('确认')) return 'warning'
  return 'info'
}

async function fetchAiInsight(instanceId) {
  try {
    const result = await approvalInsight({ instanceId })
    if (result && result.summary) {
      aiInsight.value = result
    }
  } catch {
    aiInsight.value = null
  }
}

async function loadDetail() {
  loading.value = true
  try {
    detail.value = await getInstanceDetail(route.params.id)
  } catch (e) {
    if (e?.message?.includes('无权查看')) {
      ElMessage.error('无权查看该审批详情')
      router.push('/403')
      return
    }
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => loadDetail())
</script>

<style scoped>
.approval-detail { max-width: 900px; margin: 0 auto; }
.card-header { display:flex; align-items:center; justify-content:space-between; font-size:17px; font-weight:600 }
.detail-section { margin-top:18px; padding:14px; background:#fafbfc; border-radius:8px }
.detail-section strong { color:#303133; font-size:14px; display:block; margin-bottom:8px }
.form-grid { display:grid; grid-template-columns:repeat(2,1fr); gap:8px }
.form-field { display:flex; flex-direction:column; gap:2px; padding:6px 0 }
.field-label { font-size:12px; color:#909399 }
.field-value { font-size:14px; color:#303133; font-weight:500 }

/* --- AI 审批智能分析卡片 --- */
.ai-insight-card {
  margin-bottom: 20px;
  border-radius: 12px;
  background: linear-gradient(135deg, #fff4e6 0%, #ffe0b2 100%);
  border: 1px solid #f0c070;
  overflow: hidden;
}

.ai-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: rgba(255, 255, 255, 0.35);
}

.ai-card-title {
  font-weight: 600;
  font-size: 15px;
  color: #7a4e00;
  display: flex;
  align-items: center;
  gap: 6px;
}

.ai-card-close {
  cursor: pointer;
  color: #b08040;
  font-size: 16px;
  transition: color 0.2s;
}

.ai-card-close:hover {
  color: #7a4e00;
}

.ai-card-body {
  padding: 14px 16px 18px;
}

.insight-section {
  margin-bottom: 16px;
}

.insight-section:last-child {
  margin-bottom: 0;
}

.insight-label {
  font-size: 12px;
  font-weight: 600;
  color: #7a4e00;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  margin-bottom: 6px;
}

.insight-summary {
  font-size: 14px;
  color: #333;
  line-height: 1.6;
}

.risk-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.risk-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.risk-desc {
  font-size: 13px;
  color: #555;
  line-height: 1.5;
  flex: 1;
}

.insight-reasoning {
  font-size: 13px;
  color: #888;
  line-height: 1.6;
}

/* --- 手动 AI 分析 --- */
.ai-section { margin-top: 18px; padding: 14px; background: #fafbfc; border-radius: 8px; }
.ai-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.ai-row { margin-bottom: 8px; font-size: 14px; color: #606266; }
.ai-row span { font-weight: 600; color: #303133; }
.ai-risks { margin-top: 8px; }
.risk-item { display: flex; align-items: center; gap: 6px; margin: 4px 0; font-size: 13px; }
.ai-hint { color: #909399; font-size: 13px; text-align: center; padding: 16px 0; }
.ai-loading { color: #409eff; font-size: 14px; text-align: center; padding: 16px 0; }
</style>
