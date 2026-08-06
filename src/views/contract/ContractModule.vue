<template>
  <div class="module-page">
    <el-tabs v-model="activeTab" type="border-card" @tab-change="onTabChange">
      <el-tab-pane label="申请合同" name="apply">
        <div class="apply-form" style="max-width: 720px">
          <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
            <el-form-item label="审批模板" prop="templateId">
              <el-select v-model="form.templateId" placeholder="请选择审批模板" style="width:100%">
                <el-option v-for="t in templates" :key="t.id" :label="t.name" :value="t.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="合同名称" prop="contractTitle">
              <el-input v-model="form.contractTitle" placeholder="合同标题..." maxlength="200" show-word-limit />
            </el-form-item>
            <el-form-item label="对方公司" prop="partyB">
              <el-input v-model="form.partyB" placeholder="签约对方公司名称" />
            </el-form-item>
            <el-form-item label="合同类型" prop="contractType">
              <el-select v-model="form.contractType" placeholder="请选择合同类型" style="width:100%">
                <el-option label="销售合同" value="SALES" />
                <el-option label="采购合同" value="PURCHASE" />
                <el-option label="服务合同" value="SERVICE" />
                <el-option label="保密协议" value="NDA" />
                <el-option label="其他合同" value="OTHER" />
              </el-select>
            </el-form-item>
            <el-form-item label="合同金额（元）" prop="contractAmount">
              <el-input-number v-model="form.contractAmount" :min="0" :precision="2" :max="999999999" style="width:100%" placeholder="人民币金额" />
            </el-form-item>
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item label="开始日期" prop="startDate">
                  <el-date-picker v-model="form.startDate" type="date" placeholder="选择日期" style="width:100%" value-format="YYYY-MM-DD" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="结束日期" prop="endDate">
                  <el-date-picker v-model="form.endDate" type="date" placeholder="选择日期" style="width:100%" value-format="YYYY-MM-DD" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="付款条款">
              <el-input v-model="form.paymentTerms" type="textarea" :rows="2" placeholder="付款条件..." maxlength="500" show-word-limit />
            </el-form-item>
            <el-form-item label="关键条款">
              <el-input v-model="form.keyClauses" type="textarea" :rows="3" placeholder="核心条款摘要..." maxlength="500" show-word-limit />
            </el-form-item>
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="可选备注" maxlength="300" show-word-limit />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleSubmit" :loading="submitting">提交申请</el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-tab-pane>

      <el-tab-pane :label="isAdmin ? '全部合同' : '我的记录'" name="list">
        <div class="list-filter">
          <el-select v-model="filterStatus" clearable placeholder="状态" size="small" style="width:120px" @change="loadList">
            <el-option label="待审批" value="PENDING" /><el-option label="已通过" value="APPROVED" /><el-option label="已驳回" value="REJECTED" />
          </el-select>
        </div>
        <el-table :data="list" border size="small" v-loading="loadingList" @row-click="r => viewDetail(r.id)">
          <el-table-column prop="id" label="ID" width="65" />
          <el-table-column v-if="isAdmin" prop="applicantName" label="申请人" width="90" />
          <el-table-column label="合同类型" width="100">
            <template #default="{ row }"><el-tag size="small">{{ contractTypeMap[row.contractType] || row.contractType }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="contractTitle" label="合同名称" min-width="160" show-overflow-tooltip />
          <el-table-column prop="partyB" label="对方公司" width="120" show-overflow-tooltip />
          <el-table-column label="金额" width="110" align="right">
            <template #default="{ row }">¥{{ row.contractAmount?.toLocaleString ? row.contractAmount.toLocaleString() : row.contractAmount }}</template>
          </el-table-column>
          <el-table-column label="状态" width="85" align="center">
            <template #default="{ row }"><StatusDot :status="row.approval?.status || row.status" /></template>
          </el-table-column>
          <el-table-column prop="createdAt" label="申请时间" width="155" />
          <el-table-column width="70">
            <template #default="{ row }"><el-button link type="primary" size="small" @click.stop="viewDetail(row.id)">查看</el-button></template>
          </el-table-column>
        </el-table>
        <el-pagination small layout="total,sizes,prev,pager,next" :total="pageTotal" v-model:current-page="pageNum" v-model:page-size="pageSize" @change="loadList" style="margin-top:12px;justify-content:flex-end" />
      </el-tab-pane>

      <el-tab-pane label="合同详情" name="detail" :disabled="!detailId">
        <div v-loading="loadingDetail" v-if="detailId">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="编号">{{ detail?.id }}</el-descriptions-item>
            <el-descriptions-item label="合同类型">
              <el-tag size="small">{{ contractTypeMap[detail?.contractType] || detail?.contractType }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="合同名称" :span="2">{{ detail?.contractTitle }}</el-descriptions-item>
            <el-descriptions-item label="对方公司">{{ detail?.partyB }}</el-descriptions-item>
            <el-descriptions-item label="合同金额">¥{{ detail?.contractAmount?.toLocaleString ? detail.contractAmount.toLocaleString() : detail?.contractAmount }}</el-descriptions-item>
            <el-descriptions-item label="开始日期">{{ detail?.startDate || '-' }}</el-descriptions-item>
            <el-descriptions-item label="结束日期">{{ detail?.endDate || '-' }}</el-descriptions-item>
            <el-descriptions-item label="申请人">{{ detail?.applicantName }}</el-descriptions-item>
            <el-descriptions-item label="部门">{{ detail?.applicantDepartment || '-' }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <StatusDot :status="detail?.approval?.status || detail?.status" />
            </el-descriptions-item>
          </el-descriptions>
          <div v-if="detail?.paymentTerms" class="detail-section"><strong>付款条款</strong><p class="detail-text">{{ detail.paymentTerms }}</p></div>
          <div v-if="detail?.keyClauses" class="detail-section"><strong>关键条款</strong><p class="detail-text">{{ detail.keyClauses }}</p></div>
          <div v-if="detail?.remark" class="detail-section"><strong>备注</strong><p class="detail-text">{{ detail.remark }}</p></div>
          <ApprovalSteps :approval="detail?.approval" :applicant-id="detail?.applicantId" @approved="loadDetail" @rejected="loadDetail" @withdrawn="goList" />
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { submitContractRequest, getContractRequests, getAllContractRequests, getContractDetail } from '@/api/business'
import { getAvailableTemplates } from '@/api/approval'
import { extractList, extractTotal } from '@/utils/format'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import ApprovalSteps from '@/components/ApprovalSteps.vue'
import StatusDot from '../leave/StatusDot.vue'

const route = useRoute()
const userStore = useUserStore()
const isAdmin = computed(() => userStore.user?.role === 'ADMIN')
const activeTab = ref('list')
const formRef = ref(null)
const submitting = ref(false)
const loadingList = ref(false)
const loadingDetail = ref(false)
const form = reactive({
  templateId: null,
  contractTitle: '',
  partyB: '',
  contractType: '',
  contractAmount: 0,
  startDate: null,
  endDate: null,
  paymentTerms: '',
  keyClauses: '',
  remark: ''
})
const rules = {
  templateId: [{ required: true, message: '请选择审批模板' }],
  contractTitle: [{ required: true, message: '请输入合同名称' }],
  partyB: [{ required: true, message: '请输入对方公司' }],
  contractType: [{ required: true, message: '请选择合同类型' }],
  contractAmount: [{ required: true, message: '请输入合同金额' }]
}
const list = ref([])
const filterStatus = ref('')
const pageNum = ref(1)
const pageSize = ref(10)
const pageTotal = ref(0)
const detailId = ref(null)
const detail = ref(null)
const templates = ref([])
const contractTypeMap = { SALES: '销售合同', PURCHASE: '采购合同', SERVICE: '服务合同', NDA: '保密协议', OTHER: '其他合同' }

onMounted(async () => { try { templates.value = await getAvailableTemplates() } catch { /* ignore */ } })

function onTabChange(t) {
  if (t === 'list' && !list.value.length) loadList()
  if (t === 'detail' && detailId.value) loadDetail()
}

async function handleSubmit() {
  formRef.value?.validate(async ok => {
    if (!ok) return
    submitting.value = true
    try {
      const r = await submitContractRequest({ ...form })
      ElMessage.success('提交成功')
      viewDetail(r.id || r.requestId)
    } catch (e) {
      ElMessage.error(e || '提交失败')
    } finally {
      submitting.value = false
    }
  })
}

async function loadList() {
  loadingList.value = true
  try {
    const p = { page: pageNum.value - 1, size: pageSize.value }
    if (filterStatus.value) p.status = filterStatus.value
    const r = isAdmin.value ? await getAllContractRequests(p) : await getContractRequests(p)
    list.value = extractList(r)
    pageTotal.value = extractTotal(r)
  } catch (e) {
    ElMessage.error('加载失败')
  } finally {
    loadingList.value = false
  }
}

function viewDetail(id) {
  detailId.value = id
  activeTab.value = 'detail'
  loadDetail()
}

async function loadDetail() {
  loadingDetail.value = true
  try {
    detail.value = await getContractDetail(detailId.value)
  } catch (e) {
    ElMessage.error('加载详情失败')
  } finally {
    loadingDetail.value = false
  }
}

function goList() {
  activeTab.value = 'list'
  loadList()
}

onMounted(() => {
  if (route.query.id) viewDetail(route.query.id)
  else loadList()
})
</script>

<style scoped>
.module-page { }
.list-filter { margin-bottom: 10px; display: flex; gap: 8px; align-items: center }
.detail-section { margin-top: 18px; padding: 14px; background: #fafbfc; border-radius: 8px }
.detail-section strong { color: #303133; font-size: 14px }
.detail-text { margin: 6px 0 0; line-height: 1.7; color: #606266; white-space: pre-wrap }
</style>
