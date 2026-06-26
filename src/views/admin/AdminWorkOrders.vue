<template>
  <div class="admin-work-orders">
    <el-card class="filter-card">
      <el-form :model="filters" inline>
        <el-form-item label="工单编号">
          <el-input v-model="filters.id" placeholder="请输入工单编号" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filters.status" placeholder="全部状态">
            <el-option label="全部" value="" />
            <el-option label="待分配" value="PENDING" />
            <el-option label="处理中" value="PROCESSING" />
            <el-option label="已完结" value="COMPLETED" />
            <el-option label="已关闭" value="CLOSED" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="filters.type" placeholder="全部类型">
            <el-option label="全部" value="" />
            <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="resetFilters">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    
    <el-card>
      <template #header>
        <span>全局工单列表</span>
        <el-button type="primary" @click="exportData" style="float: right;">
          <Download /> 导出Excel
        </el-button>
      </template>
      
      <el-table :data="orders" border>
        <el-table-column prop="id" label="工单编号" width="100" />
        <el-table-column prop="title" label="工单标题" show-overflow-tooltip />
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
        <el-table-column prop="assigneeName" label="处理人" width="100" />
        <el-table-column prop="createdAt" label="创建时间" width="150" />
        <el-table-column label="操作" width="350">
          <template #default="scope">
            <div class="action-buttons">
              <el-button type="text" @click="viewDetail(scope.row.id)">查看详情</el-button>
              <el-button v-if="!scope.row.assigneeId && !scope.row.assigneeName" type="primary" size="small" @click="openAssignModal(scope.row)">分配</el-button>
              <el-button v-if="scope.row.status === 'PENDING'" type="primary" size="small" @click="forceProcess(scope.row)">强制处理</el-button>
              <el-button v-if="scope.row.status !== 'COMPLETED' && scope.row.status !== 'CLOSED'" type="danger" size="small" @click="forceComplete(scope.row)">强制完结</el-button>
            </div>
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
    
    <el-dialog title="分配工单" v-model="showAssignModal">
      <el-form :model="assignForm" label-width="80px">
        <el-form-item label="选择服务专员">
          <el-select v-model="assignForm.engineerId" placeholder="请选择工程师">
            <el-option v-for="engineer in engineers" :key="engineer.id" :label="engineer.name" :value="engineer.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAssignModal = false">取消</el-button>
        <el-button type="primary" @click="assignOrder">确认分配</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getWorkOrders, assignWorkOrder, changeWorkOrderStatus } from '@/api/workOrder'
import { getUserList } from '@/api/user'
import { WORK_ORDER_STATUS_MAP, WORK_ORDER_TYPE_MAP, PRIORITY_LEVEL_MAP, WORK_ORDER_STATUS } from '@/utils/dict'
import * as XLSX from 'xlsx'
import { Download } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { extractList } from '@/utils/format'
const ElConfirm = ElMessageBox.confirm

const router = useRouter()

const orders = ref([])
const engineers = ref([])
const filters = reactive({
  id: '',
  status: '',
  type: ''
})
const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0
})

const showAssignModal = ref(false)
const assignForm = reactive({
  orderId: '',
  engineerId: '',
  engineerName: ''
})

const statusMap = WORK_ORDER_STATUS_MAP
const typeMap = WORK_ORDER_TYPE_MAP
const priorityMap = PRIORITY_LEVEL_MAP

const typeOptions = Object.entries(WORK_ORDER_TYPE_MAP).map(([key, value]) => ({
  value: key,
  label: value.label
}))

async function loadOrders() {
  try {
    const params = {
      page: pagination.page - 1,
      size: pagination.pageSize
    }
    if (filters.id) params.id = filters.id
    if (filters.status) params.status = filters.status
    if (filters.type) params.type = filters.type
    
    const result = await getWorkOrders(params)
    orders.value = extractList(result)
    pagination.total = result.total ?? 0
  } catch (error) {
    console.error('Failed to load orders:', error)
  }
}

async function loadEngineers() {
  try {
    const result = await getUserList({ role: 'ENGINEER' })
    const list = extractList(result)
    engineers.value = (Array.isArray(list) ? list : []).map(eng => ({
      ...eng,
      name: eng.name || eng.username
    }))
  } catch (error) {
    console.error('Failed to load engineers:', error)
  }
}

function handlePageChange(page) {
  pagination.page = page
  loadOrders()
}

function search() {
  pagination.page = 1
  loadOrders()
}

function resetFilters() {
  filters.id = ''
  filters.status = ''
  filters.type = ''
  pagination.page = 1
  loadOrders()
}

function viewDetail(id) {
  router.push(`/work-order/detail/${id}`)
}

function openAssignModal(order) {
  assignForm.orderId = order.id
  assignForm.engineerId = ''
  showAssignModal.value = true
}

async function assignOrder() {
  if (!assignForm.engineerId) {
    ElMessage.warning('请选择服务专员')
    return
  }
  
  const engineer = engineers.value.find(e => e.id === assignForm.engineerId)
  try {
    await assignWorkOrder(assignForm.orderId, assignForm.engineerId)
    ElMessage.success('分配成功')
    showAssignModal.value = false
    loadOrders()
  } catch (error) {
    ElMessage.error(error || '操作失败')
  }
}

async function forceProcess(order) {
  ElConfirm('确定要强制开始处理此工单吗？', '提示', {
    type: 'warning'
  }).then(async () => {
    try {
      await changeWorkOrderStatus(order.id, 'PROCESSING')
      ElMessage.success('已强制开始处理')
      loadOrders()
    } catch (error) {
      ElMessage.error(error || '操作失败')
    }
  })
}

async function forceComplete(order) {
  ElConfirm('确定要强制完结此工单吗？', '提示', {
    type: 'warning'
  }).then(async () => {
    try {
      await changeWorkOrderStatus(order.id, 'COMPLETED')
      ElMessage.success('已强制完结')
      loadOrders()
    } catch (error) {
      ElMessage.error(error || '操作失败')
    }
  })
}

async function exportData() {
  try {
    const params = {
      page: 0,
      size: 9999
    }
    if (filters.id) params.id = filters.id
    if (filters.status) params.status = filters.status
    if (filters.type) params.type = filters.type
    
    const result = await getWorkOrders(params)
    const exportData = extractList(result).map(order => ({
      '工单编号': order.orderNo,
      '工单标题': order.title,
      '类型': order.type,
      '紧急程度': priorityMap[order.priority]?.label || order.priority,
      '状态': statusMap[order.status]?.label || order.status,
      '提交人': order.creatorName,
      '处理人': order.assigneeName || '未分配',
      '创建时间': order.createdAt
    }))
    
    const worksheet = XLSX.utils.json_to_sheet(exportData)
    const workbook = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(workbook, worksheet, '工单数据')
    XLSX.writeFile(workbook, `工单数据_${new Date().toLocaleDateString('zh-CN').replace(/\//g, '-')}.xlsx`)
  } catch (error) {
    console.error('Export failed:', error)
    ElMessage.error('导出失败')
  }
}

onMounted(() => {
  loadOrders()
  loadEngineers()
})
</script>

<style scoped>
.admin-work-orders {
  padding-bottom: 24px;
}

.filter-card {
  margin-bottom: 20px;
  border-radius: 10px;
}

.filter-card :deep(.el-form-item) {
  margin-bottom: 0;
}

.admin-work-orders :deep(.el-card__header) {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.admin-work-orders :deep(.el-table) {
  border-radius: 8px;
}

.admin-work-orders :deep(.el-table th) {
  background-color: #fafafa !important;
  font-weight: 600;
  color: #333;
}

.action-buttons {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.action-buttons .el-button--text {
  padding: 4px 6px;
}

.admin-work-orders :deep(.el-pagination) {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>