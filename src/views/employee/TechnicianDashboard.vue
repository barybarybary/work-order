<template>
  <div class="tech-dashboard">
    <!-- 欢迎区域 -->
    <div class="welcome-section">
      <div class="welcome-text">
        <h2>{{ greeting }}，{{ userStore.user?.username }}</h2>
        <p>服务工作台概览，今日待处理 {{ stats.pending }} 项任务</p>
      </div>
      <div class="welcome-actions">
        <el-button type="primary" @click="$router.push('/work-order/todo')">
          <Clock /> 去处理工单
        </el-button>
        <el-button @click="$router.push('/engineer/workspace')">
          <Monitor /> 服务工作台
        </el-button>
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="stats-grid">
      <el-card class="stat-card" @click="$router.push('/engineer/workspace')">
        <div class="stat-icon bg-blue">
          <el-icon :size="24"><List /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.total }}</div>
          <div class="stat-label">总处理工单</div>
        </div>
      </el-card>
      <el-card class="stat-card stat-card-warning" @click="$router.push('/work-order/todo')">
        <div class="stat-icon bg-orange">
          <el-icon :size="24"><Clock /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.pending }}</div>
          <div class="stat-label">待处理</div>
          <span v-if="stats.pending > 0" class="stat-badge">需要关注</span>
        </div>
      </el-card>
      <el-card class="stat-card" @click="$router.push('/engineer/workspace')">
        <div class="stat-icon bg-purple">
          <el-icon :size="24"><Loading /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.processing }}</div>
          <div class="stat-label">处理中</div>
        </div>
      </el-card>
      <el-card class="stat-card">
        <div class="stat-icon bg-green">
          <el-icon :size="24"><CircleCheck /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.completed }}</div>
          <div class="stat-label">已完结</div>
        </div>
      </el-card>
      <el-card class="stat-card">
        <div class="stat-icon bg-cyan">
          <el-icon :size="24"><TrendCharts /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.completionRate }}%</div>
          <div class="stat-label">完结率</div>
        </div>
      </el-card>
      <el-card class="stat-card">
        <div class="stat-icon bg-gold">
          <el-icon :size="24"><Star /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats.goodRate }}%</div>
          <div class="stat-label">好评率</div>
        </div>
      </el-card>
    </div>

    <div class="main-row">
      <!-- 待处理工单列表 -->
      <el-card class="task-card">
        <template #header>
          <div class="card-header-row">
            <span>我的待处理工单</span>
            <el-button type="primary" link @click="$router.push('/work-order/todo')">查看全部</el-button>
          </div>
        </template>
        <div v-if="pendingOrders.length > 0" class="order-list">
          <div
            v-for="order in pendingOrders"
            :key="order.orderNo"
            class="order-item"
            @click="viewOrder(order.id)"
          >
            <div class="order-left">
              <div class="priority-tag" :class="'priority-' + (order.priority || 'LOW')">
                {{ priorityMap[order.priority]?.label || '普通' }}
              </div>
              <div class="order-info">
                <div class="order-title">{{ order.title }}</div>
                <div class="order-meta">
                  <span>{{ order.orderNo }}</span>
                  <span>{{ order.creatorName }}</span>
                  <span>{{ formatTime(order.createdAt) }}</span>
                </div>
              </div>
            </div>
            <div class="order-right">
              <el-tag size="small" :class="statusMap[order.status]?.class || ''">
                {{ statusMap[order.status]?.label || order.status }}
              </el-tag>
              <el-button type="primary" size="small" round @click.stop="handleOrder(order.id)">
                去处理
              </el-button>
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无待处理工单" :image-size="80" />
      </el-card>

      <!-- 右侧面板 -->
      <div class="side-panel">
        <!-- 效率指标 -->
        <el-card class="metric-card">
          <template #header><span>效率指标</span></template>
          <div class="metric-list">
            <div class="metric-item">
              <span class="metric-label">平均处理时长</span>
              <span class="metric-value highlight">{{ stats.avgProcessingTime }}</span>
            </div>
            <div class="metric-item">
              <span class="metric-label">今日已处理</span>
              <span class="metric-value">{{ stats.todayCompleted }}</span>
            </div>
            <div class="metric-item">
              <span class="metric-label">本周处理量</span>
              <span class="metric-value">{{ stats.weekCompleted }}</span>
            </div>
          </div>
        </el-card>

        <!-- 快捷操作 -->
        <el-card class="quick-card">
          <template #header><span>快捷操作</span></template>
          <div class="quick-grid">
            <div class="quick-item" @click="$router.push('/work-order/todo')">
              <div class="quick-icon" style="background: #e6f7ff; color: #1890ff;"><Clock /></div>
              <span>待处理</span>
            </div>
            <div class="quick-item" @click="$router.push('/engineer/workspace')">
              <div class="quick-icon" style="background: #f9f0ff; color: #722ed1;"><Monitor /></div>
              <span>工作台</span>
            </div>
            <div class="quick-item" @click="$router.push('/profile')">
              <div class="quick-icon" style="background: #f9f0ff; color: #722ed1;"><User /></div>
              <span>个人中心</span>
            </div>
            <div class="quick-item" @click="$router.push('/knowledge')">
              <div class="quick-icon" style="background: #f6ffed; color: #52c41a;"><Reading /></div>
              <span>知识库</span>
            </div>
          </div>
        </el-card>

        <!-- 处理趋势迷你图 -->
        <el-card class="trend-card">
          <template #header><span>近7日处理趋势</span></template>
          <div ref="miniChart" class="mini-chart"></div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick, inject, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { getDashboardData } from '@/api/dashboard'
import { getAssignedWorkOrders } from '@/api/workOrder'
import { WORK_ORDER_STATUS_MAP, WORK_ORDER_TYPE_MAP, PRIORITY_LEVEL_MAP } from '@/utils/dict'
import * as echarts from 'echarts'
import {
  Clock, List, Loading, CircleCheck, Star, Monitor,
  User, Reading, TrendCharts
} from '@element-plus/icons-vue'
import { extractList } from '@/utils/format'

const router = useRouter()
const userStore = useUserStore()

// 自动刷新
const refreshKey = inject('refreshKey', ref(0))
watch(refreshKey, () => {
  loadDashboard()
})
const miniChart = ref(null)

const pendingOrders = ref([])

const statusMap = WORK_ORDER_STATUS_MAP
const priorityMap = PRIORITY_LEVEL_MAP

const stats = reactive({
  total: 0,
  pending: 0,
  processing: 0,
  completed: 0,
  completionRate: 0,
  goodRate: 0,
  avgProcessingTime: 0,
  todayCompleted: 0,
  weekCompleted: 0
})

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 9) return '早上好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

async function loadDashboard() {
  try {
    const [dashboardData, ordersResult] = await Promise.all([
      getDashboardData({ role: 'ENGINEER' }),
      getAssignedWorkOrders({ status: 'PENDING', page: 0, size: 5 })
    ])

    // 更新统计数据 - 使用 DashboardVO 工程师专属字段
    stats.total = dashboardData.myProcessingCount + dashboardData.myCompletedCount || 0
    stats.pending = dashboardData.myProcessingCount || 0
    stats.processing = dashboardData.myProcessingCount || 0
    stats.completed = dashboardData.myCompletedCount || 0
    const totalProcessed = (dashboardData.myProcessingCount || 0) + (dashboardData.myCompletedCount || 0)
    stats.completionRate = totalProcessed > 0 ? Math.round(dashboardData.myCompletedCount / totalProcessed * 100) : 0
    stats.goodRate = dashboardData.myAvgRating ? Math.round(dashboardData.myAvgRating * 20) : 0
    stats.avgProcessingTime = '—'
    stats.todayCompleted = '—'
    stats.weekCompleted = '—'

    pendingOrders.value = extractList(ordersResult)

    await nextTick()
    renderMiniChart(dashboardData)
  } catch (error) {
    console.error('Failed to load technician dashboard:', error)
  }
}

function renderMiniChart(data) {
  if (!miniChart.value) return
  const chart = echarts.init(miniChart.value)
  const trendData = data.dailyTrend || []
  const values = trendData.length > 0 ? trendData.map(t => t.count) : [3, 5, 4, 6, 8, 5, 7]
  // 后端返回 date 格式为 MM-dd（如 "06-12"），直接使用
  const categories = trendData.length > 0 ? trendData.map(t => t.date) : ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
  chart.setOption({
    grid: { top: 10, right: 10, bottom: 24, left: 30 },
    xAxis: {
      type: 'category',
      data: categories,
      axisLabel: { fontSize: 11, color: '#999' },
      axisLine: { lineStyle: { color: '#eee' } }
    },
    yAxis: {
      type: 'value',
      axisLabel: { fontSize: 11, color: '#999' },
      splitLine: { lineStyle: { color: '#f5f5f5' } }
    },
    series: [{
      type: 'bar',
      data: values,
      barWidth: '40%',
      itemStyle: {
        borderRadius: [4, 4, 0, 0],
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#69c0ff' },
          { offset: 1, color: '#91d5ff' }
        ])
      }
    }],
    tooltip: { trigger: 'axis', formatter: '{b}: {c} 单' }
  })
}

function viewOrder(id) {
  router.push(`/work-order/detail/${id}`)
}

function handleOrder(id) {
  router.push(`/work-order/detail/${id}`)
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
.tech-dashboard {
  padding-bottom: 24px;
}

.welcome-section {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
  padding: 24px 28px;
  background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);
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
    opacity: 0.9;
  }

  .welcome-actions {
    display: flex;
    gap: 10px;

    .el-button--primary {
      background: rgba(255, 255, 255, 0.95);
      color: #13c2c2;
      border: none;
      font-weight: 600;

      &:hover {
        background: #fff;
        color: #08979c;
      }
    }

    .el-button--default {
      background: rgba(255, 255, 255, 0.2);
      color: #fff;
      border: 1px solid rgba(255, 255, 255, 0.4);

      &:hover {
        background: rgba(255, 255, 255, 0.3);
        color: #fff;
      }
    }
  }
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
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

    &.stat-card-warning:hover {
      box-shadow: 0 6px 20px rgba(250, 173, 20, 0.2);
    }

    :deep(.el-card__body) {
      display: flex;
      align-items: center;
      gap: 14px;
      padding: 16px 18px;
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

  .bg-blue { background: #e6f4ff; color: #1677ff; }
  .bg-orange { background: #fff7e6; color: #d48806; }
  .bg-purple { background: #f9f0ff; color: #722ed1; }
  .bg-green { background: #f0fff0; color: #28a745; }
  .bg-cyan { background: #e6fffb; color: #08979c; }
  .bg-gold { background: #fffbe6; color: #d48806; }

  .stat-info {
    flex: 1;
    min-width: 0;
  }

  .stat-value {
    font-size: 24px;
    font-weight: 700;
    color: #1a1a1a;
    line-height: 1.2;
  }

  .stat-label {
    font-size: 12px;
    color: #909399;
    margin-top: 2px;
  }

  .stat-badge {
    display: inline-block;
    font-size: 10px;
    color: #fa8c16;
    background: #fff7e6;
    padding: 1px 8px;
    border-radius: 10px;
    margin-left: 4px;
    font-weight: 500;
  }
}

.main-row {
  display: grid;
  grid-template-columns: 1fr 340px;
  gap: 20px;
}

.task-card {
  border-radius: 12px;
  min-height: 420px;

  :deep(.el-card__body) {
    padding: 16px 20px;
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
}

.order-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.2s;
  border: 1px solid #f0f0f0;

  &:hover {
    background: #fafbfc;
    border-color: #e0e0e0;
  }
}

.order-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex: 1;
  min-width: 0;
}

.priority-tag {
  flex-shrink: 0;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 8px;
  font-weight: 600;

  &.priority-urgent {
    background: #fff2f0;
    color: #cf1322;
  }

  &.priority-high {
    background: #fff7e6;
    color: #d46b08;
  }

  &.priority-normal {
    background: #e6f7ff;
    color: #1677ff;
  }

  &.priority-low {
    background: #f0fff0;
    color: #389e0d;
  }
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

.metric-card,
.quick-card,
.trend-card {
  border-radius: 12px;

  :deep(.el-card__body) {
    padding: 16px 18px;
  }
}

.metric-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.metric-item {
  display: flex;
  align-items: baseline;
  justify-content: space-between;

  .metric-label {
    font-size: 13px;
    color: #606266;
  }

  .metric-value {
    font-size: 20px;
    font-weight: 700;
    color: #1a1a1a;

    small {
      font-size: 12px;
      font-weight: 400;
      color: #909399;
      margin-left: 4px;
    }

    &.highlight {
      color: #08979c;
    }
  }
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 14px 8px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.2s;
  font-size: 12px;
  color: #606266;

  &:hover {
    background: #f5f7fa;
  }
}

.quick-icon {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}

.mini-chart {
  height: 180px;
}

@media (max-width: 1300px) {
  .stats-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 1100px) {
  .main-row {
    grid-template-columns: 1fr;
  }

  .stats-grid {
    grid-template-columns: repeat(3, 1fr);
  }

  .side-panel {
    flex-direction: row;
    flex-wrap: wrap;

    .metric-card,
    .quick-card {
      flex: 1;
      min-width: 260px;
    }

    .trend-card {
      flex: 1 1 100%;
    }
  }
}

@media (max-width: 768px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .welcome-section {
    flex-direction: column;
    gap: 16px;
    text-align: center;
  }
}
</style>
