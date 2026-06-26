<template>
  <div class="engineer-workspace">
    <div class="stats-grid">
      <el-card class="stat-card">
        <div class="stat-icon bg-blue">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="10"/>
            <polyline points="12 6 12 12 16 14"/>
          </svg>
        </div>
        <div class="stat-content">
          <p class="stat-value">{{ stats.total }}</p>
          <p class="stat-label">总处理工单</p>
        </div>
      </el-card>
      <el-card class="stat-card">
        <div class="stat-icon bg-purple">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <line x1="12" y1="2" x2="12" y2="22"/>
            <path d="M17 5l-5 5-5-5 5 5"/>
          </svg>
        </div>
        <div class="stat-content">
          <p class="stat-value">{{ stats.processing }}</p>
          <p class="stat-label">处理中</p>
        </div>
      </el-card>
      <el-card class="stat-card">
        <div class="stat-icon bg-green">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="20 6 9 17 4 12"/>
          </svg>
        </div>
        <div class="stat-content">
          <p class="stat-value">{{ stats.completed }}</p>
          <p class="stat-label">已完结</p>
        </div>
      </el-card>
      <el-card class="stat-card">
        <div class="stat-icon bg-green">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="22 7 13.5 15.5 8.5 10.5 2 17"/>
            <polyline points="16 7 22 13"/>
          </svg>
        </div>
        <div class="stat-content">
          <p class="stat-value">{{ stats.completionRate }}%</p>
          <p class="stat-label">完结率</p>
        </div>
      </el-card>
      <el-card class="stat-card">
        <div class="stat-icon bg-orange">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="10"/>
            <polyline points="12 6 12 12 16 14"/>
          </svg>
        </div>
        <div class="stat-content">
          <p class="stat-value">{{ stats.avgTime }}分钟</p>
          <p class="stat-label">平均处理时长</p>
        </div>
      </el-card>
      <el-card class="stat-card">
        <div class="stat-icon bg-orange">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
          </svg>
        </div>
        <div class="stat-content">
          <p class="stat-value">{{ stats.goodRate }}%</p>
          <p class="stat-label">好评率</p>
        </div>
      </el-card>
    </div>
    
    <div class="charts-row">
      <el-card class="chart-card">
        <template #header>
          <span>工作量趋势</span>
        </template>
        <div ref="trendChart" class="chart"></div>
      </el-card>
      
      <el-card class="chart-card">
        <template #header>
          <span>工单类型分布</span>
        </template>
        <div ref="pieChart" class="chart"></div>
      </el-card>
    </div>
    
    <div class="recent-orders">
      <el-card>
        <template #header>
          <span>最近处理工单</span>
        </template>
        <el-table :data="recentOrders" border>
          <el-table-column prop="id" label="工单编号" width="100" />
          <el-table-column prop="title" label="工单标题" />
          <el-table-column prop="type" label="类型" width="100">
            <template #default="scope">
              <span>{{ typeMap[scope.row.type]?.label || scope.row.type }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="100">
            <template #default="scope">
              <el-tag :class="statusMap[scope.row.status]?.class" size="small">
                {{ statusMap[scope.row.status]?.label || scope.row.status }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="150" />
          <el-table-column label="操作" width="100">
            <template #default="scope">
              <el-button type="text" @click="viewDetail(scope.row.id)">查看</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { getDashboardData } from '@/api/dashboard'
import { getAssignedWorkOrders } from '@/api/workOrder'
import { WORK_ORDER_STATUS_MAP, WORK_ORDER_TYPE_MAP } from '@/utils/dict'
import * as echarts from 'echarts'
import { extractList } from '@/utils/format'

const router = useRouter()

const stats = ref({
  total: 0,
  processing: 0,
  completed: 0,
  completionRate: 0,
  avgTime: 0,
  goodRate: 0
})

const recentOrders = ref([])
const trendChart = ref(null)
const pieChart = ref(null)

const statusMap = WORK_ORDER_STATUS_MAP
const typeMap = WORK_ORDER_TYPE_MAP

async function loadData() {
  try {
    const dashboardData = await getDashboardData({ role: 'ENGINEER' })
    const orders = await getAssignedWorkOrders({ page: 0, size: 5 })

    recentOrders.value = extractList(orders)
    stats.value = {
      total: dashboardData.myProcessingCount + dashboardData.myCompletedCount,
      processing: dashboardData.myProcessingCount,
      completed: dashboardData.myCompletedCount,
      completionRate: dashboardData.myCompletedCount > 0
        ? Math.round(dashboardData.myCompletedCount / (dashboardData.myProcessingCount + dashboardData.myCompletedCount) * 100)
        : 0,
      avgTime: 0,
      goodRate: dashboardData.myAvgRating > 0 ? Math.round(dashboardData.myAvgRating / 5 * 100) : 0
    }

    await nextTick()
    renderCharts(dashboardData)
  } catch (error) {
    console.error('Failed to load data:', error)
  }
}

function renderCharts(data) {
  const dailyTrend = data.dailyTrend || []
  const typeStats = data.typeStats || {}

  if (trendChart.value) {
    const chart = echarts.init(trendChart.value)
    chart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: { type: 'category', data: dailyTrend.map(t => t.date) },
      yAxis: { type: 'value' },
      series: [{
        name: '工单数',
        type: 'bar',
        data: dailyTrend.map(t => t.count),
        itemStyle: {
          borderRadius: [4, 4, 0, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#83bff6' },
            { offset: 0.5, color: '#188df0' },
            { offset: 1, color: '#188df0' }
          ])
        }
      }]
    })
  }

  if (pieChart.value) {
    const chart = echarts.init(pieChart.value)
    const pieData = Object.entries(typeStats).map(([name, value]) => ({ name, value }))
    chart.setOption({
      tooltip: { trigger: 'item' },
      legend: { orient: 'vertical', right: 10, top: 'center' },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: { borderRadius: 10, borderColor: '#fff', borderWidth: 2 },
        label: { show: false },
        emphasis: { label: { show: true, fontSize: 14, fontWeight: 'bold' } },
        labelLine: { show: false },
        data: pieData
      }]
    })
  }
}

function viewDetail(id) {
  router.push(`/work-order/detail/${id}`)
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.engineer-workspace {
  padding-bottom: 24px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  margin-bottom: 24px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 22px 20px;
  border-radius: 12px;
  border: none;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.stat-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.08);
}

.stat-icon {
  width: 54px;
  height: 54px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stat-icon.bg-blue { background: #e6f4ff; }
.stat-icon.bg-blue .icon { color: #1677ff; }

.stat-icon.bg-purple { background: #f9f0ff; }
.stat-icon.bg-purple .icon { color: #722ed1; }

.stat-icon.bg-green { background: #f0fff0; }
.stat-icon.bg-green .icon { color: #28a745; }

.stat-icon.bg-orange { background: #fff7e6; }
.stat-icon.bg-orange .icon { color: #d48806; }

.stat-icon .icon {
  width: 26px;
  height: 26px;
}

.stat-content {
  flex: 1;
}

.stat-value {
  margin: 0 0 4px;
  font-size: 26px;
  font-weight: 700;
  color: #1a1a1a;
}

.stat-label {
  margin: 0;
  color: #999;
  font-size: 13px;
}

.charts-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(420px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

.chart-card {
  height: 320px;
  border-radius: 10px;
}

.chart {
  height: calc(100% - 52px);
}

.recent-orders {
  margin-top: 0;
}

.recent-orders :deep(.el-table) {
  border-radius: 8px;
}

.recent-orders :deep(.el-table th) {
  background-color: #fafafa !important;
  font-weight: 600;
  color: #333;
}

@media (max-width: 900px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>