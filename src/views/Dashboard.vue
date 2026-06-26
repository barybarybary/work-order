<template>
  <!-- 基层员工首页 -->
  <StaffDashboard v-if="role === 'USER'" />

  <!-- 中层服务专员首页 -->
  <TechnicianDashboard v-else-if="role === 'ENGINEER'" />

  <!-- 高层数据看板 -->
  <div v-else class="dashboard-page">
    <div class="page-header">
      <el-button v-if="role === 'ADMIN' || role === 'ENGINEER'" type="primary" @click="exportData">
        <Download /> 导出数据
      </el-button>
    </div>
    <div class="stats-grid">
      <el-card class="stat-card" v-for="stat in stats" :key="stat.label">
        <div class="stat-icon" :class="stat.bgClass">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle v-if="stat.icon === 'list'" cx="12" cy="12" r="10"/>
            <polyline v-if="stat.icon === 'list'" points="12 6 12 12 16 14"/>
            <line v-if="stat.icon === 'clock'" x1="12" y1="2" x2="12" y2="22"/>
            <polyline v-if="stat.icon === 'clock'" points="12 6 9 9 6 6"/>
            <line v-if="stat.icon === 'loading'" x1="12" y1="2" x2="12" y2="22"/>
            <path v-if="stat.icon === 'loading'" d="M17 5l-5 5-5-5 5 5"/>
            <polyline v-if="stat.icon === 'check-circle'" points="20 6 9 17 4 12"/>
            <path v-if="stat.icon === 'warning'" d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/>
            <line v-if="stat.icon === 'warning'" x1="12" y1="9" x2="12" y2="13"/>
            <line v-if="stat.icon === 'warning'" x1="12" y1="17" x2="12" y2="17"/>
            <path v-if="stat.icon === 'plus'" d="M12 5v14M5 12h14"/>
            <polyline v-if="stat.icon === 'trending-up'" points="22 7 13.5 15.5 8.5 10.5 2 17"/>
            <polyline v-if="stat.icon === 'trending-up'" points="16 7 22 13"/>
            <circle v-if="stat.icon === 'timer'" cx="12" cy="12" r="10"/>
            <polyline v-if="stat.icon === 'timer'" points="12 6 12 12 16 14"/>
            <polygon v-if="stat.icon === 'star'" points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
          </svg>
        </div>
        <div class="stat-content">
          <p class="stat-value">{{ stat.value }}</p>
          <p class="stat-label">{{ stat.label }}</p>
        </div>
      </el-card>
    </div>
    
    <div class="charts-row">
      <el-card class="chart-card">
        <template #header>
          <span>工单趋势</span>
        </template>
        <div ref="trendChart" class="chart"></div>
      </el-card>
      
      <el-card class="chart-card">
        <template #header>
          <span>故障类型分布</span>
        </template>
        <div ref="pieChart" class="chart"></div>
      </el-card>
    </div>
    
    <div v-if="userStore.user?.role === 'ADMIN'" class="charts-row">
      <el-card class="chart-card">
        <template #header>
          <span>工单状态分布</span>
        </template>
        <div ref="barChart" class="chart"></div>
      </el-card>
    </div>
    
    <div class="recent-orders">
      <el-card>
        <template #header>
          <span>最近工单</span>
        </template>
        <el-table :data="recentOrders" border>
          <el-table-column prop="orderNo" label="工单编号" width="100" />
          <el-table-column prop="title" label="工单标题" />
          <el-table-column prop="type" label="类型" width="100">
            <template #default="scope">
              <span>{{ scope.row.type }}</span>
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
          <el-table-column prop="creatorName" label="提交人" width="100" />
        </el-table>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, inject, watch } from 'vue'
import { useUserStore } from '@/store/user'
import { getDashboardData } from '@/api/dashboard'
import { getWorkOrders } from '@/api/workOrder'
import { WORK_ORDER_STATUS_MAP, WORK_ORDER_TYPE_MAP, PRIORITY_LEVEL_MAP } from '@/utils/dict'
import { extractList } from '@/utils/format'
import * as echarts from 'echarts'
import * as XLSX from 'xlsx'
import { Download } from '@element-plus/icons-vue'
import StaffDashboard from './employee/StaffDashboard.vue'
import TechnicianDashboard from './employee/TechnicianDashboard.vue'

const userStore = useUserStore()

// 自动刷新
const refreshKey = inject('refreshKey', ref(0))
watch(refreshKey, () => {
  loadData()
})

const stats = ref([])
const recentOrders = ref([])
const trendChart = ref(null)
const pieChart = ref(null)
const barChart = ref(null)

const statusMap = WORK_ORDER_STATUS_MAP
const typeMap = WORK_ORDER_TYPE_MAP
const priorityMap = PRIORITY_LEVEL_MAP

const role = computed(() => userStore.user?.role)

async function loadData() {
  try {
    const dashboardData = await getDashboardData({ role: role.value })
    const orders = await getWorkOrders({ page: 0, size: 5 })

    recentOrders.value = Array.isArray(orders) ? orders : extractList(orders)

    const dd = dashboardData || {}
    if (role.value === 'ADMIN') {
      stats.value = [
        { label: '总工单数', value: dd.totalOrders ?? 0, icon: 'list', color: '#1890ff', bgClass: 'bg-blue' },
        { label: '待分配', value: dd.pendingCount ?? 0, icon: 'clock', color: '#1890ff', bgClass: 'bg-blue' },
        { label: '处理中', value: dd.processingCount ?? 0, icon: 'loading', color: '#722ed1', bgClass: 'bg-purple' },
        { label: '已完结', value: dd.completedCount ?? 0, icon: 'check-circle', color: '#52c41a', bgClass: 'bg-green' },
        { label: '已关闭', value: dd.closedCount ?? 0, icon: 'warning', color: '#ff4d4f', bgClass: 'bg-red' },
        { label: '今日新增', value: dd.todayOrders ?? 0, icon: 'plus', color: '#faad14', bgClass: 'bg-orange' }
      ]
    } else if (role.value === 'ENGINEER') {
      const myCompleted = dd.myCompletedCount ?? 0
      const myProcessing = dd.myProcessingCount ?? 0
      const totalHandled = myCompleted + myProcessing
      stats.value = [
        { label: '处理中工单', value: myProcessing, icon: 'loading', color: '#722ed1', bgClass: 'bg-purple' },
        { label: '已完成工单', value: myCompleted, icon: 'check-circle', color: '#52c41a', bgClass: 'bg-green' },
        { label: '完结率', value: totalHandled > 0 ? ((myCompleted / totalHandled) * 100).toFixed(1) : '0.0', icon: 'trending-up', color: '#52c41a', bgClass: 'bg-green' },
        { label: '平均评分', value: dd.myAvgRating ?? '-', icon: 'star', color: '#faad14', bgClass: 'bg-orange' }
      ]
    } else {
      stats.value = [
        { label: '我的工单数', value: dd.myOrderCount ?? 0, icon: 'list', color: '#1890ff', bgClass: 'bg-blue' },
        { label: '待评价工单', value: dd.myUnratedCount ?? 0, icon: 'clock', color: '#1890ff', bgClass: 'bg-blue' },
        { label: '今日新增', value: dd.todayOrders ?? 0, icon: 'plus', color: '#faad14', bgClass: 'bg-orange' }
      ]
    }

    await nextTick()
    renderCharts(dashboardData)
  } catch (error) {
    console.error('Failed to load dashboard data:', error)
  }
}

function renderCharts(data) {
  // dailyTrend: [{ "date": "06-12", "count": 3 }, ...]
  const trendData = data.dailyTrend || data.trend || []
  console.log('[Dashboard] dailyTrend:', trendData)

  // typeStats: { "故障报修": 5, "网络问题": 3, ... }
  const rawTypeStats = data.typeStats || data.typeDistribution || {}
  const typeDistData = typeof rawTypeStats === 'object' && !Array.isArray(rawTypeStats)
    ? Object.entries(rawTypeStats).map(([key, val]) => ({ name: key, value: val }))
    : (Array.isArray(rawTypeStats) ? rawTypeStats : [])

  // 工单趋势图
  if (trendChart.value) {
    const hasData = trendData.length > 0
    const chart = echarts.init(trendChart.value)
    chart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: {
        type: 'category',
        data: hasData ? trendData.map(t => t.date || t.name || t.month || '') : ['暂无数据'],
        axisLabel: hasData ? {} : { color: '#ccc' }
      },
      yAxis: {
        type: 'value',
        min: hasData ? undefined : 0,
        max: hasData ? undefined : 10
      },
      series: [{
        name: '工单数',
        type: 'line',
        smooth: true,
        data: hasData ? trendData.map(t => t.count || t.value || 0) : [0],
        areaStyle: hasData ? { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(24, 144, 255, 0.3)' },
          { offset: 1, color: 'rgba(24, 144, 255, 0.05)' }
        ]) } : undefined,
        lineStyle: { color: hasData ? '#1890ff' : '#d9d9d9' }
      }]
    })
  }

  // 故障类型分布
  const hasPieData = typeDistData.length > 0
  if (pieChart.value) {
    const chart = echarts.init(pieChart.value)
    chart.setOption({
      tooltip: { trigger: 'item' },
      legend: { orient: 'vertical', right: 10, top: 'center' },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: { borderRadius: 10, borderColor: '#fff', borderWidth: 2 },
        label: hasPieData ? { show: false } : { show: true, formatter: '暂无数据', color: '#ccc' },
        emphasis: { label: { show: true, fontSize: 14, fontWeight: 'bold' } },
        labelLine: { show: hasPieData },
        data: hasPieData ? typeDistData.map(item => ({ name: item.name || item.label || item.type, value: item.count || item.value })) : [{ name: '暂无', value: 1, itemStyle: { color: '#f0f0f0' } }]
      }]
    })
  }
  
  if (barChart.value && role.value === 'ADMIN') {
    const statusData = [
      { name: '待处理', value: data.pendingCount ?? 0, color: '#1890ff' },
      { name: '处理中', value: data.processingCount ?? 0, color: '#722ed1' },
      { name: '已完结', value: data.completedCount ?? 0, color: '#52c41a' },
      { name: '已关闭', value: data.closedCount ?? 0, color: '#909399' }
    ].filter(s => s.value > 0)

    const chart = echarts.init(barChart.value)
    chart.setOption({
      tooltip: {
        trigger: 'item',
        formatter: '{b}: {c} ({d}%)'
      },
      legend: {
        orient: 'vertical',
        left: 'left',
        top: 'center'
      },
      series: [{
        type: 'pie',
        radius: ['40%', '65%'],
        center: ['60%', '50%'],
        avoidLabelOverlap: true,
        itemStyle: {
          borderRadius: 6,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: true,
          formatter: '{b}\n{c}单'
        },
        data: statusData.map(s => ({
          name: s.name,
          value: s.value,
          itemStyle: { color: s.color }
        }))
      }]
    })
  }
}

async function exportData() {
  try {
    const orders = await getWorkOrders({ page: 0, size: 9999 })
    const exportData = extractList(orders).map(order => ({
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
  loadData()
})
</script>

<style scoped>
.dashboard-page {
  padding-bottom: 24px;
}

.page-header {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 20px;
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
  width: 56px;
  height: 56px;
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

.stat-icon.bg-red { background: #fff2f0; }
.stat-icon.bg-red .icon { color: #cf1322; }

.stat-icon.bg-orange { background: #fff7e6; }
.stat-icon.bg-orange .icon { color: #d48806; }

.stat-icon .icon {
  width: 28px;
  height: 28px;
}

.stat-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.stat-value {
  margin: 0;
  font-size: 28px;
  font-weight: 700;
  color: #1a1a1a;
  line-height: 1.2;
}

.stat-label {
  margin: 4px 0 0;
  color: #8c8c8c;
  font-size: 13px;
  line-height: 1.4;
}

.charts-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(420px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

.chart-card {
  height: 380px;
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
  background-color: #fafafa;
  font-weight: 600;
  color: #333;
}

@media (max-width: 1200px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .charts-row {
    grid-template-columns: 1fr;
  }
}
</style>