<template>
  <div class="service-rating">
    <!-- 统计卡片 -->
    <div class="stats-cards">
      <el-card class="stat-card">
        <div class="stat-content">
          <div class="stat-icon" style="background: #fff7e6; color: #faad14;">
            <el-icon><Clock /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ pendingCount }}</div>
            <div class="stat-label">待评价</div>
          </div>
        </div>
      </el-card>
      <el-card class="stat-card">
        <div class="stat-content">
          <div class="stat-icon" style="background: #f6ffed; color: #52c41a;">
            <el-icon><CircleCheck /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ ratedCount }}</div>
            <div class="stat-label">已评价</div>
          </div>
        </div>
      </el-card>
      <el-card class="stat-card">
        <div class="stat-content">
          <div class="stat-icon" style="background: #e6f7ff; color: #1890ff;">
            <el-icon><Star /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ avgRating }}</div>
            <div class="stat-label">平均评分</div>
          </div>
        </div>
      </el-card>
    </div>

    <el-card>
      <template #header>
        <span>服务评价</span>
      </template>

      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="待评价" name="pending">
          <template v-if="pendingOrders.length > 0">
            <el-table :data="pendingOrders" border>
              <el-table-column prop="id" label="工单编号" width="120" />
              <el-table-column prop="title" label="标题" min-width="180" />
              <el-table-column prop="type" label="类型" width="110">
                <template #default="scope">
                  <span>{{ scope.row.type }}</span>
                </template>
              </el-table-column>
              <el-table-column prop="assigneeName" label="处理人" width="100" />
              <el-table-column prop="completedAt" label="完成时间" width="160" />
              <el-table-column label="评分状态" width="100">
                <template #default>
                  <el-tag type="warning" size="small">待评价</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="120" fixed="right">
                <template #default="scope">
                  <el-button type="primary" link @click="goAccept(scope.row.id)">去评价</el-button>
                </template>
              </el-table-column>
            </el-table>
          </template>
          <el-empty v-else description="暂无待评价的工单" />
        </el-tab-pane>

        <el-tab-pane label="已评价" name="rated">
          <template v-if="ratedOrders.length > 0">
            <el-table :data="ratedOrders" border>
              <el-table-column prop="id" label="工单编号" width="120" />
              <el-table-column prop="title" label="标题" min-width="180" />
              <el-table-column prop="type" label="类型" width="110">
                <template #default="scope">
                  <span>{{ scope.row.type }}</span>
                </template>
              </el-table-column>
              <el-table-column prop="assigneeName" label="处理人" width="100" />
              <el-table-column prop="completedAt" label="完成时间" width="160" />
              <el-table-column label="评分" width="150">
                <template #default="scope">
                  <el-rate :model-value="scope.row.rating" disabled show-score text-color="#ff9900" score-template="{value}分" />
                </template>
              </el-table-column>
              <el-table-column label="评价内容" min-width="200">
                <template #default="scope">
                  <span class="review-text">{{ scope.row.ratingComment || '-' }}</span>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="100" fixed="right">
                <template #default="scope">
                  <el-button type="primary" link @click="viewDetail(scope.row.id)">查看详情</el-button>
                </template>
              </el-table-column>
            </el-table>
          </template>
          <el-empty v-else description="暂无已评价的工单" />
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { getMyWorkOrders } from '@/api/workOrder'
import { WORK_ORDER_STATUS_MAP, WORK_ORDER_TYPE_MAP, PRIORITY_LEVEL_MAP } from '@/utils/dict'
import { ElMessage } from 'element-plus'
import { Clock, CircleCheck, Star } from '@element-plus/icons-vue'
import { extractList } from '@/utils/format'

const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('pending')
const allCompletedOrders = ref([])

const typeMap = WORK_ORDER_TYPE_MAP
const statusMap = WORK_ORDER_STATUS_MAP
const priorityMap = PRIORITY_LEVEL_MAP

// 待评价的工单
const pendingOrders = computed(() => {
  return allCompletedOrders.value.filter(order => !order.rating)
})

// 已评价的工单
const ratedOrders = computed(() => {
  return allCompletedOrders.value.filter(order => order.rating)
})

// 统计数据
const pendingCount = computed(() => pendingOrders.value.length)
const ratedCount = computed(() => ratedOrders.value.length)
const avgRating = computed(() => {
  if (ratedOrders.value.length === 0) return '-'
  const total = ratedOrders.value.reduce((sum, order) => sum + (order.rating || 0), 0)
  return (total / ratedOrders.value.length).toFixed(1)
})

async function loadCompletedOrders() {
  try {
    const params = {
      status: 'COMPLETED'
    }
    const result = await getMyWorkOrders(params)
    allCompletedOrders.value = extractList(result)
  } catch (error) {
    console.error('Failed to load completed orders:', error)
    ElMessage.error('加载工单失败')
  }
}

function handleTabChange() {
  // Tab 切换时可根据需要重新加载数据
}

function goAccept(id) {
  router.push(`/work-order/accept/${id}`)
}

function viewDetail(id) {
  router.push(`/work-order/detail/${id}`)
}

onMounted(() => {
  loadCompletedOrders()
})
</script>

<style scoped lang="scss">
.service-rating {
  padding-bottom: 24px;
}

.stats-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 20px;

  .stat-card {
    border-radius: 10px;

    :deep(.el-card__body) {
      padding: 20px;
    }
  }

  .stat-content {
    display: flex;
    align-items: center;
    gap: 16px;
  }

  .stat-icon {
    width: 48px;
    height: 48px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 22px;
    flex-shrink: 0;
  }

  .stat-info {
    flex: 1;
  }

  .stat-value {
    font-size: 28px;
    font-weight: 700;
    color: #303133;
    line-height: 1.2;
  }

  .stat-label {
    font-size: 14px;
    color: #909399;
    margin-top: 4px;
  }
}

.service-rating :deep(.el-card) {
  border-radius: 10px;
}

.service-rating :deep(.el-table) {
  border-radius: 8px;
}

.service-rating :deep(.el-table th) {
  background-color: #fafafa !important;
  font-weight: 600;
  color: #333;
}

.review-text {
  color: #606266;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
</style>
