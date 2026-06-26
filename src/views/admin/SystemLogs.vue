<template>
  <div class="system-logs">
    <el-card class="filter-card">
      <el-form :model="filters" inline>
        <el-form-item label="关键词">
          <el-input v-model="filters.keyword" placeholder="操作/用户" clearable />
        </el-form-item>
        <el-form-item label="模块">
          <el-select v-model="filters.module" placeholder="全部模块" clearable>
            <el-option
              v-for="(label, value) in moduleMap"
              :key="value"
              :label="label"
              :value="value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="操作类型">
          <el-select v-model="filters.action" placeholder="全部操作" clearable>
            <el-option
              v-for="(label, value) in actionMap"
              :key="value"
              :label="label"
              :value="value"
            />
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
        <span>系统操作日志</span>
      </template>

      <el-table :data="logs" border stripe>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="username" label="操作人" width="100" />
        <el-table-column prop="action" label="操作类型" width="120">
          <template #default="{ row }">{{ actionMap[row.action] || row.action }}</template>
        </el-table-column>
        <el-table-column prop="module" label="模块" width="100">
          <template #default="{ row }">{{ moduleMap[row.module] || row.module }}</template>
        </el-table-column>
        <el-table-column prop="detail" label="操作详情" min-width="200" show-overflow-tooltip />
        <el-table-column prop="ipAddress" label="IP地址" width="140" />
        <el-table-column prop="createdAt" label="操作时间" width="170" />
      </el-table>

      <el-pagination
        v-model:current-page="pagination.page"
        :page-size="pagination.pageSize"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getLogs } from '@/api/log'
import { extractList, extractTotal } from '@/utils/format'

const logs = ref([])
const filters = reactive({
  keyword: '',
  module: '',
  action: ''
})
const pagination = reactive({
  page: 1,
  pageSize: 20,
  total: 0
})

// 操作类型英文→中文映射
const actionMap = {
  USER_LOGIN: '用户登录',
  USER_LOGOUT: '用户登出',
  CREATE_ORDER: '创建工单',
  UPDATE_ORDER: '更新工单',
  ASSIGN_ORDER: '分配工单',
  ACCEPT_ORDER: '接单',
  COMPLETE_ORDER: '完结工单',
  REJECT_ORDER: '驳回工单',
  CLOSE_ORDER: '关闭工单',
  ADD_COMMENT: '添加留言',
  RATE_ORDER: '评价工单',
  CHANGE_STATUS: '变更状态',
  CREATE_USER: '创建用户',
  UPDATE_USER: '编辑用户',
  DELETE_USER: '删除用户',
  TOGGLE_USER: '启用/禁用',
  RESET_PASSWORD: '重置密码',
  CHANGE_PASSWORD: '修改密码',
  CREATE_ARTICLE: '创建文章',
  UPDATE_ARTICLE: '更新文章',
  DELETE_ARTICLE: '删除文章'
}

// 模块英文→中文映射
const moduleMap = {
  SYSTEM: '系统',
  ORDER: '工单',
  USER: '用户',
  KNOWLEDGE: '知识库'
}

async function loadLogs() {
  try {
    const params = {
      page: pagination.page - 1,
      size: pagination.pageSize,
      ...filters
    }
    const result = await getLogs(params)
    logs.value = extractList(result)
    pagination.total = extractTotal(result)
  } catch (error) {
    console.error('Failed to load logs:', error)
  }
}

function handlePageChange(page) {
  pagination.page = page
  loadLogs()
}

function handleSizeChange(size) {
  pagination.pageSize = size
  pagination.page = 1
  loadLogs()
}

function search() {
  pagination.page = 1
  loadLogs()
}

function resetFilters() {
  filters.keyword = ''
  filters.module = ''
  filters.action = ''
  pagination.page = 1
  loadLogs()
}

onMounted(() => {
  loadLogs()
})
</script>

<style scoped>
.system-logs {
  padding-bottom: 24px;
}

.filter-card {
  margin-bottom: 20px;
  border-radius: 10px;
}

.filter-card :deep(.el-form-item) {
  margin-bottom: 0;
}

.system-logs :deep(.el-table) {
  border-radius: 8px;
}

.system-logs :deep(.el-table th) {
  background-color: #fafafa !important;
  font-weight: 600;
  color: #333;
}

.system-logs :deep(.el-pagination) {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
