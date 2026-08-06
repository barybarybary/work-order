<template>
  <div class="leave-list">
    <el-card class="filter-card">
      <el-select v-model="filterType" placeholder="请假类型" clearable style="width: 140px" @change="loadList">
        <el-option label="事假" value="PERSONAL" />
        <el-option label="病假" value="SICK" />
        <el-option label="年假" value="ANNUAL" />
        <el-option label="婚假" value="MARRIAGE" />
        <el-option label="产假/陪产假" value="MATERNITY" />
        <el-option label="其他" value="OTHER" />
      </el-select>
      <el-select v-model="filterStatus" placeholder="状态筛选" clearable style="width: 130px; margin-left: 12px" @change="loadList">
        <el-option label="待审批" value="PENDING" />
        <el-option label="已通过" value="APPROVED" />
        <el-option label="已驳回" value="REJECTED" />
        <el-option label="已撤销" value="CANCELLED" />
      </el-select>
      <el-input v-model="keyword" placeholder="搜索原因..." clearable style="width: 220px; margin-left: 12px" @keyup.enter="loadList" @clear="loadList">
        <template #append><el-button icon="el-icon-search" @click="loadList" /></template>
      </el-input>
      <el-button type="primary" style="margin-left: auto" @click="$router.push('/leave/apply')">
        <i class="el-icon-plus"></i> 新建请假
      </el-button>
    </el-card>

    <el-card>
      <template #header><span>请假记录</span></template>

      <el-table :data="list" border v-loading="loading" empty-text="暂无请假记录">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column v-if="isAdmin" prop="applicantName" label="申请人" width="100" />
        <el-table-column label="请假类型" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="typeTagType(row.leaveType)" size="small">{{ typeLabel(row.leaveType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="请假原因" min-width="180" show-overflow-tooltip />
        <el-table-column label="请假时间" width="280">
          <template #default="{ row }">
            {{ row.startDate }} ~ <br/>{{ row.endDate }}
          </template>
        </el-table-column>
        <el-table-column prop="days" label="天数" width="70" align="center">
          <template #default="{ row }">{{ row.days }}天</template>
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
            <el-button type="primary" link @click="$router.push(`/leave/detail/${row.id}`)">详情</el-button>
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
import { ref, reactive, onMounted, computed } from 'vue'
import { getLeaveRequests } from '@/api/business'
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

// ---- 类型映射 ----
function typeLabel(val) {
  const map = { PERSONAL: '事假', SICK: '病假', ANNUAL: '年假', MARRIAGE: '婚假', MATERNITY: '产假/陪产假', OTHER: '其他' }
  return map[val] || val || '-'
}
function typeTagType(val) {
  const map = { PERSONAL: '', SICK: 'danger', ANNUAL: 'success', MARRIAGE: 'warning', MATERNITY: 'info', OTHER: 'info' }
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
    if (filterType.value) params.leaveType = filterType.value
    if (filterStatus.value) params.status = filterStatus.value

    const res = await getLeaveRequests(params)
    list.value = extractList(res)
    pagination.total = extractTotal(res)
  } catch (e) {
    ElMessage.error('加载请假列表失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => loadList())
</script>

<style scoped>
.leave-list { max-width: 1100px; padding-bottom: 24px; }

.filter-card {
  margin-bottom: 20px;
  border-radius: 10px;
  display: flex;
  align-items: center;
}

.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 16px; }

.status-text {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 10px;
  font-size: 12px;
  font-weight: 500;
}

.leave-list :deep(.el-card) { border-radius: 12px; }
.leave-list :deep(.el-table th) { background-color: #fafafa !important; font-weight: 600; color: #333; }
</style>
