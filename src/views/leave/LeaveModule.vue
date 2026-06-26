<template>
  <div class="module-page">
    <el-tabs v-model="activeTab" type="border-card" @tab-change="onTabChange">
      <!-- ========== 申请 Tab ========== -->
      <el-tab-pane label="新建申请" name="apply">
        <div class="apply-form" style="max-width: 860px">
          <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" size="default">
            <el-form-item label="请假类型" prop="leaveType">
              <el-select v-model="form.leaveType" placeholder="请选择" style="width:100%">
                <el-option label="事假" value="PERSONAL" /><el-option label="病假" value="SICK" />
                <el-option label="年假" value="ANNUAL" /><el-option label="婚假" value="MARRIAGE" />
                <el-option label="产假/陪产假" value="MATERNITY" /><el-option label="其他" value="OTHER" />
              </el-select>
            </el-form-item>
            <el-form-item label="开始时间" prop="startDate">
              <el-date-picker v-model="form.startDate" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="开始时间" style="width:100%" />
            </el-form-item>
            <el-form-item label="结束时间" prop="endDate">
              <el-date-picker v-model="form.endDate" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="结束时间" style="width:100%" />
            </el-form-item>
            <el-form-item label="请假天数"><el-input-number v-model="form.days" :min="0.5" :step="0.5" :precision="1" /></el-form-item>
            <el-form-item label="请假原因" prop="reason">
              <el-input v-model="form.reason" type="textarea" :rows="4" placeholder="请输入原因..." maxlength="500" show-word-limit />
            </el-form-item>
            <el-form-item><el-button type="primary" @click="handleSubmit" :loading="submitting">提交申请</el-button></el-form-item>
          </el-form>
        </div>
      </el-tab-pane>

      <!-- ========== 列表 Tab ========== -->
      <el-tab-pane label="我的记录" name="list">
        <div class="list-filter">
          <el-select v-model="filterStatus" clearable placeholder="状态" size="small" style="width:120px" @change="loadList">
            <el-option label="待审批" value="PENDING" /><el-option label="已通过" value="APPROVED" />
            <el-option label="已驳回" value="REJECTED" /><el-option label="已撤销" value="CANCELLED" />
          </el-select>
        </div>
        <el-table :data="list" border size="small" v-loading="loadingList" @row-click="row => viewDetail(row.id)">
          <el-table-column prop="id" label="ID" width="65" />
          <el-table-column label="类型" width="95"><template #default="{row}"><el-tag size="small">{{typeMap[row.leaveType]||row.leaveType}}</el-tag></template></el-table-column>
          <el-table-column prop="reason" label="原因" min-width="160" show-overflow-tooltip />
          <el-table-column label="天数" width="65" align="center"><template #default="{row}">{{row.days}}天</template></el-table-column>
          <el-table-column label="状态" width="90" align="center"><template #default="{row}"><StatusDot :status="row.status" /></template></el-table-column>
          <el-table-column prop="createdAt" label="申请时间" width="155" />
          <el-table-column label="操作" width="70"><template #default="{row}"><el-button link type="primary" size="small" @click.stop="viewDetail(row.id)">查看</el-button></template></el-table-column>
        </el-table>
        <el-pagination small layout="total,sizes,prev,pager,next" :total="pageTotal" v-model:current-page="pageNum" v-model:page-size="pageSize" @change="loadList" style="margin-top:12px;justify-content:flex-end" />
      </el-tab-pane>

      <!-- ========== 详情 Tab ========== -->
      <el-tab-pane label="申请详情" name="detail" :disabled="!detailId">
        <div v-loading="loadingDetail" v-if="detailId">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="编号">{{ detail?.id }}</el-descriptions-item>
            <el-descriptions-item label="类型"><el-tag size="small">{{typeMap[detail?.leaveType]||detail?.leaveType}}</el-tag></el-descriptions-item>
            <el-descriptions-item label="开始时间">{{ detail?.startDate }}</el-descriptions-item>
            <el-descriptions-item label="结束时间">{{ detail?.endDate }}</el-descriptions-item>
            <el-descriptions-item label="天数">{{ detail?.days }} 天</el-descriptions-item>
            <el-descriptions-item label="申请人">{{ detail?.applicantName }}</el-descriptions-item>
            <el-descriptions-item label="状态"><StatusDot :status="detail?.approval?.status || detail?.status" /></el-descriptions-item>
            <el-descriptions-item label="申请时间">{{ detail?.createdAt }}</el-descriptions-item>
          </el-descriptions>
          <div class="detail-section"><strong>请假原因</strong><p class="detail-text">{{ detail?.reason }}</p></div>

          <!-- 审批步骤（复用组件） -->
          <ApprovalSteps :approval="detail?.approval" :applicant-id="detail?.applicantId" @approved="loadDetail" @rejected="loadDetail" @withdrawn="goList" />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, reactive, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { submitLeaveRequest, getLeaveRequests, getLeaveDetail } from '@/api/business'
import { extractList, extractTotal } from '@/utils/format'
import { ElMessage } from 'element-plus'
import ApprovalSteps from '@/components/ApprovalSteps.vue'
import StatusDot from './StatusDot.vue'

const route = useRoute()
const router = useRouter()
const activeTab = ref('list')
const formRef = ref(null)
const submitting = ref(false)
const loadingList = ref(false)
const loadingDetail = ref(false)

const form = reactive({ leaveType: '', startDate: '', endDate: '', days: 1, reason: '' })
const rules = { leaveType: [{ required: true, message: '请选择类型', trigger: 'change' }], startDate: [{ required: true }], endDate: [{ required: true }], reason: [{ required: true }] }

const list = ref([])
const filterStatus = ref('')
const pageNum = ref(1)
const pageSize = ref(10)
const pageTotal = ref(0)
const detailId = ref(null)
const detail = ref(null)

const typeMap = { PERSONAL: '事假', SICK: '病假', ANNUAL: '年假', MARRIAGE: '婚假', MATERNITY: '产假', OTHER: '其他' }

watch([() => form.startDate, () => form.endDate], ([s, e]) => {
  if (s && e) { const d = (new Date(e) - new Date(s)) / 86400000; if (d > 0) form.days = Math.round(d * 2) / 2 }
})

function onTabChange(tab) {
  if (tab === 'list' && !list.value.length) loadList()
  if (tab === 'detail' && detailId.value) loadDetail()
}

async function handleSubmit() {
  formRef.value?.validate(async ok => {
    if (!ok) return
    submitting.value = true
    try {
      const res = await submitLeaveRequest(form)
      ElMessage.success('提交成功')
      viewDetail(res.id || res.requestId)
    } catch (e) { ElMessage.error(e || '提交失败') } finally { submitting.value = false }
  })
}

async function loadList() {
  loadingList.value = true
  try {
    const params = { page: pageNum.value - 1, size: pageSize.value }
    if (filterStatus.value) params.status = filterStatus.value
    const res = await getLeaveRequests(params)
    list.value = extractList(res); pageTotal.value = extractTotal(res)
  } catch (e) { ElMessage.error('加载失败') } finally { loadingList.value = false }
}

function viewDetail(id) { detailId.value = id; activeTab.value = 'detail'; loadDetail() }

async function loadDetail() {
  loadingDetail.value = true
  try { detail.value = await getLeaveDetail(detailId.value) } catch (e) { ElMessage.error('加载失败') } finally { loadingDetail.value = false }
}

function goList() { activeTab.value = 'list'; loadList() }

// 路由参数支持直接打开详情
onMounted(() => {
  if (route.query.id) viewDetail(route.query.id)
  else loadList()
})
</script>

<style scoped>
.module-page { }
.list-filter { margin-bottom: 10px; display: flex; gap: 8px; align-items: center; }
.detail-section { margin-top: 18px; padding: 14px; background:#fafbfc; border-radius:8px; }
.detail-section strong { color:#303133; font-size:14px; }
.detail-text { margin:6px 0 0; line-height:1.7; color:#606266; white-space:pre-wrap; }
</style>
