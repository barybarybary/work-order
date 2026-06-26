<template>
  <div class="staff-dashboard">
    <!-- 欢迎区域 -->
    <div class="welcome-section">
      <div class="welcome-text">
        <h2>你好，{{ userStore.user?.username }}</h2>
        <p>欢迎回来，以下是你的服务概览</p>
      </div>
      <el-button type="primary" @click="goSubmit">
        <Plus /> 提交新请求
      </el-button>
    </div>

    <!-- 统计卡片 -->
    <div class="stats-grid">
      <el-card class="stat-card" @click="goMyOrders">
        <div class="stat-icon" style="background: #e6f7ff; color: #1890ff;">
          <el-icon :size="24"><List /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.total }}</div>
          <div class="stat-label">我的工单</div>
        </div>
      </el-card>
      <el-card class="stat-card" @click="goMyOrders('pending')">
        <div class="stat-icon" style="background: #fff7e6; color: #faad14;">
          <el-icon :size="24"><Clock /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.pending }}</div>
          <div class="stat-label">待处理</div>
        </div>
      </el-card>
      <el-card class="stat-card" @click="goMyOrders('processing')">
        <div class="stat-icon" style="background: #f9f0ff; color: #722ed1;">
          <el-icon :size="24"><Loading /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.processing }}</div>
          <div class="stat-label">处理中</div>
        </div>
      </el-card>
      <el-card class="stat-card" @click="goRating">
        <div class="stat-icon" style="background: #f6ffed; color: #52c41a;">
          <el-icon :size="24"><CircleCheck /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.completed }}</div>
          <div class="stat-label">已完成</div>
          <span v-if="stats.pendingRating > 0" class="pending-badge">待评价 {{ stats.pendingRating }}</span>
        </div>
      </el-card>
    </div>

    <div class="main-row">
      <!-- 最近工单 -->
      <el-card class="recent-card">
        <template #header>
          <div class="card-header-row">
            <span>我的最近工单</span>
            <el-button type="primary" link @click="goMyOrders">查看全部</el-button>
          </div>
        </template>
        <div v-if="recentOrders.length > 0" class="order-list">
          <div
            v-for="order in recentOrders"
            :key="order.orderNo"
            class="order-item"
            @click="viewDetail(order.id)"
          >
            <div class="order-left">
              <div class="order-type-dot" :style="{ background: typeMap[order.type]?.color }"></div>
              <div class="order-info">
                <div class="order-title">{{ order.title }}</div>
                <div class="order-meta">
                  <span>{{ order.orderNo }}</span>
                  <span>{{ order.createdAt }}</span>
                </div>
              </div>
            </div>
            <div class="order-right">
              <el-tag
                size="small"
                :color="statusMap[order.status]?.bgColor"
                :style="{ color: statusMap[order.status]?.color, border: 'none' }"
              >
                {{ statusMap[order.status]?.label }}
              </el-tag>
              <el-button
                v-if="order.status === 'COMPLETED' && !order.rating"
                type="warning"
                size="small"
                round
                @click.stop="goAccept(order.id)"
              >去评价</el-button>
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无工单记录" :image-size="80" />
      </el-card>

      <!-- 右侧面板 -->
      <div class="side-panel">
        <!-- 快捷操作 -->
        <el-card class="quick-card">
          <template #header><span>快捷操作</span></template>
          <div class="quick-grid">
            <div class="quick-item" @click="goSubmit">
              <div class="quick-icon" style="background: #e6f7ff; color: #1890ff;"><Plus /></div>
              <span>提交请求</span>
            </div>
            <div class="quick-item" @click="goMyOrders">
              <div class="quick-icon" style="background: #fff7e6; color: #faad14;"><List /></div>
              <span>我的事务</span>
            </div>
            <div class="quick-item" @click="goRating">
              <div class="quick-icon" style="background: #fff7e6; color: #faad14;"><Star /></div>
              <span>服务评价</span>
            </div>
            <div class="quick-item" @click="$router.push('/notifications')">
              <div class="quick-icon" style="background: #f0f9ff; color: #1890ff;"><Bell /></div>
              <span>消息通知</span>
            </div>
            <div class="quick-item" @click="$router.push('/knowledge')">
              <div class="quick-icon" style="background: #f6ffed; color: #52c41a;"><Reading /></div>
              <span>知识库</span>
            </div>
            <div class="quick-item" @click="$router.push('/profile')">
              <div class="quick-icon" style="background: #f9f0ff; color: #722ed1;"><User /></div>
              <span>个人中心</span>
            </div>
          </div>
        </el-card>

        <!-- 最新通知 -->
        <el-card class="notice-card">
          <template #header>
            <div class="card-header-row">
              <span>最新通知</span>
              <el-button type="primary" link @click="$router.push('/notifications')">全部</el-button>
            </div>
          </template>
          <div v-if="latestNotices.length > 0" class="notice-list">
            <div
              v-for="notice in latestNotices"
              :key="notice.id"
              class="notice-item"
              :class="{ unread: !notice.isRead }"
              @click="goNoticeDetail(notice)"
            >
              <div class="notice-dot" :class="{ active: !notice.isRead }"></div>
              <div class="notice-content">
                <p class="notice-title">{{ notice.title }}</p>
                <span class="notice-time">{{ formatTime(notice.createdAt) }}</span>
              </div>
            </div>
          </div>
          <el-empty v-else description="暂无通知" :image-size="60" />
        </el-card>

        <!-- 热门知识 -->
        <el-card class="knowledge-card">
          <template #header>
            <div class="card-header-row">
              <span>热门知识</span>
              <el-button type="primary" link @click="$router.push('/knowledge')">更多</el-button>
            </div>
          </template>
          <div v-if="hotArticles.length > 0" class="knowledge-list">
            <div
              v-for="article in hotArticles"
              :key="article.id"
              class="knowledge-item"
              @click="$router.push('/knowledge')"
            >
              <el-tag size="small" type="info" effect="plain">{{ article.category }}</el-tag>
              <span class="kb-title">{{ article.title }}</span>
              <span class="kb-views"><View /> {{ article.viewCount }}</span>
            </div>
          </div>
          <el-empty v-else description="暂无文章" :image-size="60" />
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, inject, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import {
  getMyWorkOrders,
} from '@/api/workOrder'
import { getNotifications } from '@/api/notification'
import { getKnowledgeArticles } from '@/api/knowledge'
import { WORK_ORDER_STATUS_MAP, WORK_ORDER_TYPE_MAP } from '@/utils/dict'
import {
  Plus, List, Clock, Loading, CircleCheck, Star, Bell,
  Reading, User, View
} from '@element-plus/icons-vue'
import { extractList } from '@/utils/format'

const router = useRouter()
const userStore = useUserStore()

// 自动刷新
const refreshKey = inject('refreshKey', ref(0))
watch(refreshKey, () => {
  loadDashboard()
})

const stats = reactive({
  total: 0,
  pending: 0,
  processing: 0,
  completed: 0,
  pendingRating: 0
})

const recentOrders = ref([])
const latestNotices = ref([])
const hotArticles = ref([])

const statusMap = WORK_ORDER_STATUS_MAP
const typeMap = WORK_ORDER_TYPE_MAP

async function loadDashboard() {
  try {
    const [ordersResult, noticeResult, kbResult] = await Promise.all([
      getMyWorkOrders({ page: 0, size: 5 }),
      getNotifications({ page: 0, size: 4 }),
      getKnowledgeArticles({})
    ])

    // 统计数据
    const allOrdersRes = await getMyWorkOrders()
    const allOrders = extractList(allOrdersRes)
    stats.total = allOrders.length
    stats.pending = allOrders.filter(o => o.status === 'PENDING').length
    stats.processing = allOrders.filter(o => o.status === 'PROCESSING').length
    stats.completed = allOrders.filter(o => o.status === 'COMPLETED').length
    stats.pendingRating = allOrders.filter(o => o.status === 'COMPLETED' && !o.rating).length

    recentOrders.value = extractList(ordersResult)
    latestNotices.value = extractList(noticeResult)

    // 按浏览量取前4篇热门文章
    hotArticles.value = extractList(kbResult)
      .sort((a, b) => b.views - a.views)
      .slice(0, 4)
  } catch (error) {
    console.error('Failed to load staff dashboard:', error)
  }
}

function goSubmit() {
  router.push('/work-order/submit')
}

function goMyOrders(status) {
  if (status) {
    router.push({ path: '/work-order/my', query: { status } })
  } else {
    router.push('/work-order/my')
  }
}

function goRating() {
  router.push('/service/rating')
}

function goAccept(id) {
  router.push(`/work-order/accept/${id}`)
}

function viewDetail(id) {
  router.push(`/work-order/detail/${id}`)
}

function goNoticeDetail(notice) {
  if (notice.relatedId) {
    router.push(`/work-order/detail/${notice.relatedId}`)
  }
}

function formatTime(timeStr) {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  const now = new Date()
  const diff = now - date
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  return timeStr.substring(5, 16).replace('-', '-')
}

onMounted(() => {
  loadDashboard()
})
</script>

<style scoped lang="scss">
.staff-dashboard {
  padding-bottom: 24px;
}

.welcome-section {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
  padding: 24px 28px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 14px;
  color: #fff;

  h2 {
    margin: 0 0 6px;
    font-size: 22px;
    font-weight: 700;
  }

  p {
    margin: 0;
    font-size: 14px;
    opacity: 0.85;
  }

  .el-button {
    background: rgba(255, 255, 255, 0.95);
    color: #667eea;
    border: none;
    font-weight: 600;
    padding: 10px 24px;
    border-radius: 8px;

    &:hover {
      background: #fff;
      color: #5568d3;
    }
  }
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 24px;

  .stat-card {
    border-radius: 12px;
    cursor: pointer;
    transition: transform 0.2s, box-shadow 0.2s;
    border: none;
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);

    &:hover {
      transform: translateY(-3px);
      box-shadow: 0 6px 20px rgba(0, 0, 0, 0.1);
    }

    :deep(.el-card__body) {
      display: flex;
      align-items: center;
      gap: 16px;
      padding: 18px 20px;
    }
  }

  .stat-icon {
    width: 48px;
    height: 48px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }

  .stat-info {
    flex: 1;
  }

  .stat-value {
    font-size: 26px;
    font-weight: 700;
    color: #1a1a1a;
    line-height: 1.2;
  }

  .stat-label {
    font-size: 13px;
    color: #909399;
    margin-top: 2px;
  }

  .pending-badge {
    display: inline-block;
    font-size: 11px;
    color: #ff4d4f;
    background: #fff2f0;
    padding: 1px 8px;
    border-radius: 10px;
    margin-left: 6px;
    font-weight: 500;
  }
}

.main-row {
  display: grid;
  grid-template-columns: 1fr 340px;
  gap: 20px;
}

.recent-card {
  border-radius: 12px;
  height: 100%;
  display: flex;
  flex-direction: column;

  :deep(.el-card__body) {
    padding: 16px 20px;
    flex: 1;
    display: flex;
    flex-direction: column;
  }
}

.card-header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.order-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  flex: 1;
}

.recent-card :deep(.el-empty) {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.order-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.2s;

  &:hover {
    background: #fafbfc;
  }
}

.order-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
  min-width: 0;
}

.order-type-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.order-info {
  min-width: 0;
}

.order-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.order-meta {
  display: flex;
  gap: 12px;
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}

.order-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  margin-left: 12px;
}

.side-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.quick-card,
.notice-card,
.knowledge-card {
  border-radius: 12px;

  :deep(.el-card__body) {
    padding: 14px 18px;
  }
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 12px 6px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
  font-size: 12px;
  color: #606266;

  &:hover {
    background: #f5f7fa;
  }
}

.quick-icon {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.notice-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 8px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;

  &.unread {
    background: #f0f9ff;
  }

  &:hover {
    background: #e6f7ff;
  }
}

.notice-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #d9d9d9;
  flex-shrink: 0;
  margin-top: 5px;

  &.active {
    background: #1890ff;
  }
}

.notice-content {
  flex: 1;
  min-width: 0;
}

.notice-title {
  margin: 0;
  font-size: 13px;
  color: #303133;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.unread .notice-title {
  font-weight: 600;
}

.notice-time {
  font-size: 11px;
  color: #bbb;
}

.knowledge-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.knowledge-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 6px;
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.2s;

  &:hover {
    background: #f5f7fa;
  }
}

.kb-title {
  flex: 1;
  font-size: 13px;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.kb-views {
  display: flex;
  align-items: center;
  gap: 3px;
  font-size: 11px;
  color: #bbb;
  flex-shrink: 0;
}

@media (max-width: 1100px) {
  .main-row {
    grid-template-columns: 1fr;
  }

  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .side-panel {
    flex-direction: row;
    flex-wrap: wrap;

    .quick-card {
      flex: 1;
      min-width: 280px;
    }

    .notice-card,
    .knowledge-card {
      flex: 1;
      min-width: 280px;
    }
  }
}
</style>
