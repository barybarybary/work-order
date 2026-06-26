<template>
  <div class="workbench">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>审批工作台</span>
          <el-badge :value="pendingCount" :hidden="pendingCount === 0" :max="99">
            <span class="badge-placeholder"></span>
          </el-badge>
        </div>
      </template>

      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <!-- 待我审批 -->
        <el-tab-pane name="pending">
          <template #label>
            <span class="tab-label">
              待我审批
              <el-badge :value="pendingCount" :hidden="pendingCount === 0" :max="99" class="tab-badge" />
            </span>
          </template>
          <div class="tab-filter">
            <el-input v-model="pendingKeyword" placeholder="搜索标题..." clearable style="width: 240px" @keyup.enter="loadPending" @clear="loadPending">
              <template #append><el-button icon="el-icon-search" @click="loadPending" /></template>
            </el-input>
          </div>
          <el-table :data="pendingList" border v-loading="loadingPending" empty-text="暂无待审批记录">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="申请标题" min-width="180" show-overflow-tooltip />
            <el-table-column prop="applicantName" label="申请人" width="110" />
            <el-table-column prop="templateName" label="审批模板" width="130" show-overflow-tooltip />
            <el-table-column prop="nodeName" label="当前节点" width="120" />
            <el-table-column prop="createdAt" label="申请时间" width="165" />
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link @click="goDetail(row)">处理</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-wrap">
            <el-pagination
              v-model:current-page="pendingPage.page"
              v-model:page-size="pendingPage.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="pendingPage.total"
              layout="total, sizes, prev, pager, next"
              @size-change="loadPending"
              @current-change="loadPending"
            />
          </div>
        </el-tab-pane>

        <!-- 我已处理 -->
        <el-tab-pane name="processed" label="我已处理">
          <div class="tab-filter">
            <el-select v-model="processedFilter" clearable placeholder="操作类型" style="width: 140px" @change="loadProcessed">
              <el-option label="已同意" value="APPROVED" />
              <el-option label="已驳回" value="REJECTED" />
            </el-select>
          </div>
          <el-table :data="processedList" border v-loading="loadingProcessed" empty-text="暂无已处理记录">
            <el-table-column prop="instanceId" label="审批单号" width="80" />
            <el-table-column prop="instanceTitle" label="申请标题" min-width="170" show-overflow-tooltip />
            <el-table-column prop="applicantName" label="申请人" width="110" />
            <el-table-column prop="action" label="我的操作" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.action === 'APPROVED' ? 'success' : 'danger'" size="small">
                  {{ row.action === 'APPROVED' ? '同意' : '驳回' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="comment" label="意见" min-width="150" show-overflow-tooltip />
            <el-table-column prop="actionTime" label="处理时间" width="165" />
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link @click="goDetailById(row.instanceId)">查看</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-wrap">
            <el-pagination
              v-model:current-page="processedPage.page"
              v-model:page-size="processedPage.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="processedPage.total"
              layout="total, sizes, prev, pager, next"
              @size-change="loadProcessed"
              @current-change="loadProcessed"
            />
          </div>
        </el-tab-pane>

        <!-- 我的申请 -->
        <el-tab-pane name="mine" label="我的申请">
          <div class="tab-filter">
            <el-select v-model="mineFilterStatus" clearable placeholder="状态筛选" style="width: 140px" @change="loadMine">
              <el-option label="草稿" value="DRAFT" />
              <el-option label="审批中" value="APPROVING" />
              <el-option label="已通过" value="APPROVED" />
              <el-option label="已驳回" value="REJECTED" />
              <el-option label="已撤回" value="WITHDRAWN" />
            </el-select>
          </div>
          <el-table :data="mineList" border v-loading="loadingMine" empty-text="暂无申请记录">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="申请标题" min-width="180" show-overflow-tooltip />
            <el-table-column prop="templateName" label="审批模板" width="130" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" width="100" align="center">
              <template #default="{ row }">
                <span class="status-text" :style="{ color: statusColor(row.status), background: statusBgColor(row.status) }">
                  {{ statusLabel(row.status) }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="申请时间" width="165" />
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link @click="goDetail(row)">查看</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-wrap">
            <el-pagination
              v-model:current-page="minePage.page"
              v-model:page-size="minePage.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="minePage.total"
              layout="total, sizes, prev, pager, next"
              @size-change="loadMine"
              @current-change="loadMine"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, inject } from 'vue'
import { useRouter } from 'vue-router'
import { getPendingList, getProcessed, getMyInstances } from '@/api/approval'
import { extractList, extractTotal } from '@/utils/format'
import { APPROVAL_STATUS_MAP } from '@/utils/dict'
import { ElMessage } from 'element-plus'

const router = useRouter()
const refreshKey = inject('refreshKey')

const activeTab = ref('pending')
const pendingKeyword = ref('')
const processedFilter = ref('')
const mineFilterStatus = ref('')

const loadingPending = ref(false)
const loadingProcessed = ref(false)
const loadingMine = ref(false)

const pendingList = ref([])
const processedList = ref([])
const mineList = ref([])

const pendingCount = ref(0)

const pendingPage = reactive({ page: 1, pageSize: 10, total: 0 })
const processedPage = reactive({ page: 1, pageSize: 10, total: 0 })
const minePage = reactive({ page: 1, pageSize: 10, total: 0 })

function statusLabel(status) {
  return APPROVAL_STATUS_MAP[status]?.label || status || '-'
}

function statusColor(status) {
  return APPROVAL_STATUS_MAP[status]?.color || '#909399'
}

function statusBgColor(status) {
  return APPROVAL_STATUS_MAP[status]?.bgColor || '#f5f5f5'
}

async function loadPendingCount() {
  try {
    const res = await getPendingList({ size: 1 })
    pendingCount.value = extractTotal(res)
  } catch {
    // 静默失败
  }
}

async function loadPending() {
  loadingPending.value = true
  try {
    const params = {
      page: pendingPage.page - 1,
      size: pendingPage.pageSize
    }
    if (pendingKeyword.value) params.keyword = pendingKeyword.value

    const res = await getPendingList(params)
    pendingList.value = extractList(res)
    pendingPage.total = extractTotal(res)
  } catch (e) {
    ElMessage.error('加载待审批列表失败')
  } finally {
    loadingPending.value = false
  }
}

async function loadProcessed() {
  loadingProcessed.value = true
  try {
    const params = {
      page: processedPage.page - 1,
      size: processedPage.pageSize
    }
    if (processedFilter.value) params.action = processedFilter.value

    const res = await getProcessed(params)
    processedList.value = extractList(res)
    processedPage.total = extractTotal(res)
  } catch (e) {
    ElMessage.error('加载已处理列表失败')
  } finally {
    loadingProcessed.value = false
  }
}

async function loadMine() {
  loadingMine.value = true
  try {
    const params = {
      page: minePage.page - 1,
      size: minePage.pageSize
    }
    if (mineFilterStatus.value) params.status = mineFilterStatus.value

    const res = await getMyInstances(params)
    mineList.value = extractList(res)
    minePage.total = extractTotal(res)
  } catch (e) {
    ElMessage.error('加载我的申请列表失败')
  } finally {
    loadingMine.value = false
  }
}

function handleTabChange(tab) {
  if (tab === 'pending' && !pendingList.value.length) loadPending()
  if (tab === 'processed' && !processedList.value.length) loadProcessed()
  if (tab === 'mine' && !mineList.value.length) loadMine()
}

function goDetail(row) {
  router.push(`/approval/detail/${row.id}`)
}

function goDetailById(id) {
  router.push(`/approval/detail/${id}`)
}

// 监听全局刷新 key 变化时刷新数据
import { watch } from 'vue'
watch(refreshKey, () => {
  if (activeTab.value === 'pending') loadPending()
  if (activeTab.value === 'processed') loadProcessed()
  if (activeTab.value === 'mine') loadMine()
  loadPendingCount()
})

onMounted(() => {
  loadPendingCount()
  loadPending()
})
</script>

<style scoped>
.workbench { max-width: 1100px; }

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.card-header span { font-size: 17px; font-weight: 600; }
.badge-placeholder { display: inline-block; width: 1px; }

.tab-label { display: flex; align-items: center; gap: 6px; }
.tab-badge { margin-left: 4px; }

.tab-filter { margin-bottom: 14px; }

.pagination-wrap { display: flex; justify-content: flex-end; margin-top: 14px; }

.status-text {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 10px;
  font-size: 12px;
  font-weight: 500;
}

.workbench :deep(.el-card) { border-radius: 12px; }
.workbench :deep(.el-table th) { background-color: #fafafa !important; font-weight: 600; color: #333; }
.workbench :deep(.el-tabs__item.is-active) { font-weight: 600; }
</style>
