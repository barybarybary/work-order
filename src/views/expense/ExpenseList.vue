<template>
  <div class="expense-list">
    <el-card class="filter-card">
      <el-select v-model="filterType" placeholder="报销类型" clearable style="width: 150px" @change="loadList">
        <el-option label="差旅费" value="TRAVEL" />
        <el-option label="交通费" value="TRANSPORT" />
        <el-option label="办公用品" value="OFFICE" />
        <el-option label="招待费" value="ENTERTAIN" />
        <el-option label="其他" value="OTHER" />
      </el-select>
      <el-select v-model="filterStatus" placeholder="状态筛选" clearable style="width: 130px; margin-left: 12px" @change="loadList">
        <el-option label="待审批" value="PENDING" />
        <el-option label="已通过" value="APPROVED" />
        <el-option label="已驳回" value="REJECTED" />
        <el-option label="已撤销" value="CANCELLED" />
      </el-select>
      <el-input v-model="keyword" placeholder="搜索说明..." clearable style="width: 220px; margin-left: 12px" @keyup.enter="loadList" @clear="loadList">
        <template #append><el-button icon="el-icon-search" @click="loadList" /></template>
      </el-input>
      <el-button type="primary" style="margin-left: auto" @click="$router.push('/expense/apply')">
        <i class="el-icon-plus"></i> 新建报销
      </el-button>
    </el-card>

    <el-card>
      <template #header>
        <div class="card-header-row">
          <span>报销记录</span>
          <span class="total-amount" v-if="filteredTotal !== null">
            筛选合计：<strong>&yen;{{ filteredTotal.toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</strong>
          </span>
        </div>
      </template>

      <el-table :data="list" border v-loading="loading" empty-text="暂无报销记录" show-summary :summary-method="getSummary">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column v-if="isAdmin" prop="applicantName" label="申请人" width="100" />
        <el-table-column label="报销类型" width="115" align="center">
          <template #default="{ row }">
            <el-tag :type="typeTagType(row.category)" size="small">{{ typeLabel(row.category) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="费用说明" min-width="180" show-overflow-tooltip />
        <el-table-column prop="totalAmount" label="金额(元)" width="120" align="right">
          <template #default="{ row }">
            <span class="amount-text">&yen;{{ Number(row.totalAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="95" align="center">
          <template #default="{ row }">
            <span class="status-text" :style="{ color: statusColor(row.status), background: statusBgColor(row.status) }">
              {{ statusLabel(row.status) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="申请时间" width="165" />
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="$router.push(`/expense/detail/${row.id}`)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next"
          @size-change="loadList"
          @current-change="loadList"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { getExpenseReports } from '@/api/business'
import { extractList, extractTotal } from '@/utils/format'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.user?.role === 'ADMIN')

const loading = ref(false)
const list = ref([])
const keyword = ref('')
const filterType = ref('')
const filterStatus = ref('')
const pagination = reactive({ page: 1, pageSize: 10, total: 0 })

// 筛选结果金额合计
const filteredTotal = computed(() => {
  if (!list.value.length) return null
  return list.value.reduce((sum, r) => sum + (Number(r.totalAmount) || 0), 0)
})

function getSummary({ columns, data }) {
  const sums = []
  columns.forEach((col, idx) => {
    if (idx === 0) { sums[idx] = '合计'; return }
    if (col.property === 'totalAmount') {
      sums[idx] = '\u00a5' + data.reduce((s, r) => s + (Number(r.totalAmount) || 0), 0).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
      return
    }
    sums[idx] = ''
  })
  return sums
}

// ---- 类型映射 ----
function typeLabel(val) {
  const map = { TRAVEL: '差旅费', TRANSPORT: '交通费', OFFICE: '办公用品', ENTERTAIN: '招待费', OTHER: '其他' }
  return map[val] || val || '-'
}
function typeTagType(val) {
  const map = { TRAVEL: '', TRANSPORT: 'success', OFFICE: 'info', ENTERTAIN: 'danger', OTHER: 'info' }
  return map[val] || ''
}

// ---- 状态映射 ----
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

async function loadList() {
  loading.value = true
  try {
    const params = {
      page: pagination.page - 1,
      size: pagination.pageSize
    }
    if (keyword.value) params.keyword = keyword.value
    if (filterType.value) params.category = filterType.value
    if (filterStatus.value) params.status = filterStatus.value

    const res = await getExpenseReports(params)
    list.value = extractList(res)
    pagination.total = extractTotal(res)
  } catch (e) {
    ElMessage.error('加载报销列表失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => loadList())
</script>

<style scoped>
.expense-list { max-width: 1150px; padding-bottom: 24px; }

.filter-card {
  margin-bottom: 20px;
  border-radius: 10px;
  display: flex;
  align-items: center;
}

.card-header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.total-amount {
  font-size: 13px;
  color: #606266;
}
.total-amount strong {
  color: #f5222d;
  font-size: 15px;
}

.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }

.status-text {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 10px;
  font-size: 12px;
  font-weight: 500;
}

.amount-text {
  color: #f5222d;
  font-weight: 600;
  font-family: 'DIN Alternate', 'Roboto Mono', monospace;
}

.expense-list :deep(.el-card) { border-radius: 12px; }
.expense-list :deep(.el-table th) { background-color: #fafafa !important; font-weight: 600; color: #333; }
.expense-list :deep(.el-table__footer-wrapper td) { font-weight: 700; color: #303133; }
</style>
