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

      <!-- 审批步骤（复用组件） -->
      <ApprovalSteps
        :approval="detail"
        :applicant-id="detail.applicantId"
        @approved="loadDetail"
        @rejected="loadDetail"
        @withdrawn="$router.push('/approval/workbench')"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getInstanceDetail } from '@/api/approval'
import { ElMessage } from 'element-plus'
import ApprovalSteps from '@/components/ApprovalSteps.vue'
import StatusDot from '@/views/leave/StatusDot.vue'

const route = useRoute()
const loading = ref(false)
const detail = ref(null)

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

async function loadDetail() {
  loading.value = true
  try { detail.value = await getInstanceDetail(route.params.id) } catch (e) { ElMessage.error('加载失败') } finally { loading.value = false }
}

onMounted(() => loadDetail())
</script>

<style scoped>
.approval-detail { max-width: 900px }
.card-header { display:flex; align-items:center; justify-content:space-between; font-size:17px; font-weight:600 }
.detail-section { margin-top:18px; padding:14px; background:#fafbfc; border-radius:8px }
.detail-section strong { color:#303133; font-size:14px; display:block; margin-bottom:8px }
.form-grid { display:grid; grid-template-columns:repeat(2,1fr); gap:8px }
.form-field { display:flex; flex-direction:column; gap:2px; padding:6px 0 }
.field-label { font-size:12px; color:#909399 }
.field-value { font-size:14px; color:#303133; font-weight:500 }
</style>
