<template>
  <div class="my-work-order">
    <el-card class="filter-card">
      <el-form :model="filterForm" inline @submit.prevent="search">
        <el-form-item label="关键词">
          <el-input
            v-model="filterForm.keyword"
            placeholder="搜索标题/编号"
            clearable
            style="width: 200px"
            @keyup.enter="search"
          />
        </el-form-item>

        <el-form-item label="状态">
          <el-select v-model="filterForm.status" placeholder="全部状态" clearable>
            <el-option label="全部" value="" />
            <el-option
              v-for="(label, value) in statusMap"
              :key="value"
              :label="label"
              :value="value"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="类型">
          <el-select v-model="filterForm.type" placeholder="全部类型" clearable>
            <el-option label="全部" value="" />
            <el-option
              v-for="item in typeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="优先级">
          <el-select v-model="filterForm.priority" placeholder="全部" clearable>
            <el-option label="全部" value="" />
            <el-option
              v-for="(label, value) in priorityMap"
              :key="value"
              :label="label"
              :value="value"
            />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="search">筛选</el-button>
          <el-button @click="resetFilters">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <template #header>
        <span>我的工单列表</span>
      </template>

      <el-table :data="orders" border stripe v-loading="loading">
        <el-table-column prop="orderNo" label="工单编号" width="170" />
        <el-table-column prop="title" label="工单标题" min-width="180" show-overflow-tooltip />
        <el-table-column prop="type" label="类型" width="110" />
        <el-table-column prop="priority" label="优先级" width="90">
          <template #default="{ row }">
            <el-tag :type="priorityTagType(row.priority)" size="small">
              {{ priorityLabel(row.priority) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="assigneeName" label="处理人" width="100" />
        <el-table-column prop="createdAt" label="创建时间" width="165" />
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewDetail(row.id)">查看</el-button>
            <el-button v-if="row.status === 'PENDING'" link type="primary" @click="editOrder(row)">编辑</el-button>
            <el-button v-if="row.status === 'PENDING'" link type="danger" @click="cancelOrder(row.id)">撤销</el-button>
            <el-button v-if="row.status === 'COMPLETED' && !row.rating" link type="warning" @click="goRating(row.id)">评价</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="pagination.page"
        :page-size="pagination.pageSize"
        :total="pagination.total"
        layout="total, prev, pager, next, jumper"
        style="margin-top: 16px; justify-content: flex-end;"
        @current-change="handlePageChange"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMyWorkOrders, changeWorkOrderStatus } from '@/api/workOrder'
import { getMyWorkOrderTypes } from '@/api/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { extractList, extractTotal } from '@/utils/format'

const router = useRouter()

// 后端状态映射（中文展示）
const statusLabel = (s) => ({
  PENDING: '待处理',
  PROCESSING: '处理中',
  COMPLETED: '已完结',
  CLOSED: '已关闭'
}[s] || s)

function statusTagType(s) {
  const m = { PENDING: '', PROCESSING: 'warning', COMPLETED: 'success', CLOSED: 'info' }
  return m[s] || 'info'
}

// 后端优先级映射
const priorityLabel = (p) => ({
  LOW: '低',
  MEDIUM: '中',
  HIGH: '高',
  URGENT: '紧急'
}[p] || p)

function priorityTagType(p) {
  const m = { LOW: 'info', MEDIUM: '', HIGH: 'warning', URGENT: 'danger' }
  return m[p] || 'info'
}

// 筛选下拉用（value 为后端 CODE）
const statusMap = {
  PENDING: '待处理',
  PROCESSING: '处理中',
  COMPLETED: '已完结',
  CLOSED: '已关闭'
}

const priorityMap = {
  LOW: '低',
  MEDIUM: '中',
  HIGH: '高',
  URGENT: '紧急'
}

const orders = ref([])
const typeOptions = ref([])
const loading = ref(false)
const filterForm = reactive({
  keyword: '',
  status: '',
  type: '',
  priority: ''
})
const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0
})

async function loadOrders() {
  loading.value = true
  try {
    const params = {
      page: pagination.page - 1,
      size: pagination.pageSize
    }

    if (filterForm.keyword) params.keyword = filterForm.keyword
    if (filterForm.status) params.status = filterForm.status
    if (filterForm.type) params.type = filterForm.type
    if (filterForm.priority) params.priority = filterForm.priority

    console.log('[我的事务] 筛选参数:', params)
    const result = await getMyWorkOrders(params)
    console.log('[我的事务] 返回数据:', result)
    orders.value = extractList(result)
    pagination.total = extractTotal(result)
  } catch (error) {
    console.error('Failed to load orders:', error)
    ElMessage.error('加载工单失败')
  } finally {
    loading.value = false
  }
}

async function loadTypes() {
  try {
    const list = await getMyWorkOrderTypes()
    typeOptions.value = (list || []).map(item => ({
      value: item.name || String(item),
      label: item.name || item.description || String(item)
    }))
  } catch (e) {
    // 静默处理，类型加载失败不影响主功能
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
  filterForm.keyword = ''
  filterForm.status = ''
  filterForm.type = ''
  filterForm.priority = ''
  pagination.page = 1
  loadOrders()
}

function viewDetail(id) {
  router.push(`/work-order/detail/${id}`)
}

function editOrder(order) {
  router.push({ path: '/work-order/submit', query: { edit: order.id } })
}

async function cancelOrder(id) {
  ElMessageBox.confirm('确定要撤销此工单吗？', '提示', { type: 'warning' }).then(async () => {
    try {
      await changeWorkOrderStatus(id, 'CLOSED')
      ElMessage.success('工单已撤销')
      loadOrders()
    } catch (error) {
      ElMessage.error(error || '撤销失败')
    }
  })
}

function goRating(id) {
  router.push(`/service/rating?id=${id}`)
}

onMounted(() => {
  loadOrders()
  loadTypes()
})
</script>

<style scoped>
.my-work-order {
  padding-bottom: 24px;
}

.filter-card {
  margin-bottom: 20px;
  border-radius: 10px;
}

.filter-card :deep(.el-form-item) {
  margin-bottom: 0;
}

.my-work-order :deep(.el-table) {
  border-radius: 8px;
}

.my-work-order :deep(.el-table th) {
  background-color: #fafafa !important;
  font-weight: 600;
  color: #333;
}
</style>
