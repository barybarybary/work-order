<template>
  <div class="todo-work-order">
    <div class="stats-row">
      <div class="stat-item urgent">
        <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/>
          <line x1="12" y1="9" x2="12" y2="13"/>
          <line x1="12" y1="17" x2="12" y2="17"/>
        </svg>
        <div class="stat-content">
          <span class="stat-value">{{ urgentCount }}</span>
          <span class="stat-label">紧急工单</span>
        </div>
      </div>
      <div class="stat-item overdue">
        <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/>
          <line x1="12" y1="9" x2="12" y2="13"/>
          <line x1="12" y1="17" x2="12" y2="17"/>
        </svg>
        <div class="stat-content">
          <span class="stat-value">{{ overdueCount }}</span>
          <span class="stat-label">逾期工单</span>
        </div>
      </div>
      <div class="stat-item normal">
        <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <circle cx="12" cy="12" r="10"/>
          <polyline points="12 6 12 12 16 14"/>
        </svg>
        <div class="stat-content">
          <span class="stat-value">{{ pendingCount }}</span>
          <span class="stat-label">待处理</span>
        </div>
      </div>
      <div class="stat-item processing">
        <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <line x1="12" y1="2" x2="12" y2="22"/>
          <path d="M17 5l-5 5-5-5 5 5"/>
        </svg>
        <div class="stat-content">
          <span class="stat-value">{{ processingCount }}</span>
          <span class="stat-label">处理中</span>
        </div>
      </div>
    </div>
    
    <el-card>
      <template #header>
        <div class="card-header">
          <span>待处理工单</span>
          <el-button type="text" @click="batchAccept" :disabled="selectedOrders.length === 0">
            批量接单
          </el-button>
        </div>
      </template>
      
      <el-table :data="orders" border @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" />
        <el-table-column prop="orderNo" label="工单编号" width="120" />
        <el-table-column prop="title" label="工单标题" />
        <el-table-column prop="type" label="类型" width="100">
          <template #default="scope">
            <span>{{ typeMap[scope.row.type]?.label || scope.row.type }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="priority" label="紧急程度" width="100">
          <template #default="scope">
            <el-tag :class="priorityMap[scope.row.priority]?.class" size="small">
              {{ priorityMap[scope.row.priority]?.label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :class="statusMap[scope.row.status]?.class" size="small">
              {{ statusMap[scope.row.status]?.label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="creatorName" label="提交人" width="100" />
        <el-table-column prop="createdAt" label="创建时间" width="150" />
        <el-table-column label="操作" width="260">
          <template #default="scope">
            <el-button v-if="scope.row.status === 'PENDING'" type="primary" @click="acceptOrder(scope.row.id)">接单</el-button>
            <el-button v-else-if="scope.row.status === 'PROCESSING'" type="warning" @click="processOrder(scope.row.id)">去处理</el-button>
            <el-button v-else-if="scope.row.status === 'COMPLETED'" type="text" disabled>已完结</el-button>
            <el-button v-else type="text" disabled>{{ scope.row.status }}</el-button>
            <el-button type="text" @click="viewDetail(scope.row.id)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-pagination
        :current-page="pagination.page"
        :page-size="pagination.pageSize"
        :total="pagination.total"
        @current-change="handlePageChange"
        layout="prev, pager, next, jumper, ->, total"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { getAssignedWorkOrders, acceptWorkOrder } from '@/api/workOrder'
import { WORK_ORDER_STATUS_MAP, WORK_ORDER_TYPE_MAP, PRIORITY_LEVEL_MAP, WORK_ORDER_STATUS } from '@/utils/dict'
import { ElMessage, ElMessageBox } from 'element-plus'
import { extractList } from '@/utils/format'
const ElConfirm = ElMessageBox.confirm

const router = useRouter()
const userStore = useUserStore()

const orders = ref([])
const selectedOrders = ref([])
const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0
})

const statusMap = WORK_ORDER_STATUS_MAP
const typeMap = WORK_ORDER_TYPE_MAP
const priorityMap = PRIORITY_LEVEL_MAP

const urgentCount = computed(() => orders.value.filter(o => o.priority === 'URGENT' && o.status !== 'COMPLETED').length)
const overdueCount = computed(() => orders.value.filter(o => o.status === 'CLOSED').length)
const pendingCount = computed(() => orders.value.filter(o => o.status === 'PENDING').length)
const processingCount = computed(() => orders.value.filter(o => o.status === 'PROCESSING').length)

async function loadOrders() {
  try {
    const result = await getAssignedWorkOrders({
      page: pagination.page - 1,
      size: pagination.pageSize
    })
    orders.value = extractList(result)
    pagination.total = result.total ?? 0
  } catch (error) {
    console.error('Failed to load orders:', error)
    orders.value = []
    pagination.total = 0
  }
}

function handlePageChange(page) {
  pagination.page = page
  loadOrders()
}

function handleSelectionChange(val) {
  selectedOrders.value = val
}

function viewDetail(id) {
  router.push(`/work-order/detail/${id}`)
}

function processOrder(id) {
  router.push(`/work-order/process/${id}`)
}

async function acceptOrder(id) {
  try {
    await acceptWorkOrder(id)
    ElMessage.success('接单成功')
    loadOrders()
  } catch (error) {
    ElMessage.error(error || '接单失败')
  }
}

async function batchAccept() {
  ElConfirm(`确定要接${selectedOrders.value.length}个工单吗？`, '提示', {
    type: 'warning'
  }).then(async () => {
    try {
      for (const order of selectedOrders.value) {
        await acceptWorkOrder(order.id)
      }
      ElMessage.success('批量接单成功')
      selectedOrders.value = []
      loadOrders()
    } catch (error) {
      ElMessage.error(error || '批量接单失败')
    }
  })
}

onMounted(() => {
  loadOrders()
})
</script>

<style scoped>
.todo-work-order {
  padding-bottom: 24px;
}

.stats-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 24px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px 22px;
  background: #fff;
  border-radius: 12px;
  border-left: 5px solid;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.04);
  transition: transform 0.2s ease;
}

.stat-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
}

.stat-item.urgent {
  border-color: #cf1322;
  background: linear-gradient(135deg, #fff 0%, #fff1f0 100%);
}

.stat-item.overdue {
  border-color: #d48806;
  background: linear-gradient(135deg, #fff 0%, #fffbe6 100%);
}

.stat-item.normal {
  border-color: #1677ff;
  background: linear-gradient(135deg, #fff 0%, #e6f4ff 100%);
}

.stat-item.processing {
  border-color: #722ed1;
  background: linear-gradient(135deg, #fff 0%, #f9f0ff 100%);
}

.stat-item .icon {
  width: 30px;
  height: 30px;
  flex-shrink: 0;
}

.stat-item.urgent .icon { color: #cf1322; }
.stat-item.overdue .icon { color: #d48806; }
.stat-item.normal .icon { color: #1677ff; }
.stat-item.processing .icon { color: #722ed1; }

.stat-content {
  display: flex;
  flex-direction: column;
}

.stat-value {
  font-size: 26px;
  font-weight: 700;
  color: #1a1a1a;
  line-height: 1.2;
}

.stat-label {
  font-size: 13px;
  color: #888;
  margin-top: 2px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.todo-work-order :deep(.el-table) {
  border-radius: 8px;
}

.todo-work-order :deep(.el-table th) {
  background-color: #fafafa !important;
  font-weight: 600;
  color: #333;
}

.todo-work-order :deep(.el-table .el-button--text) {
  padding: 4px 6px;
}

.todo-work-order :deep(.el-pagination) {
  margin-top: 16px;
  justify-content: flex-end;
}

@media (max-width: 900px) {
  .stats-row {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>