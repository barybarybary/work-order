<template>
  <div class="weekly-report-page">
    <!-- 筛选区 -->
    <el-card class="filter-card">
      <div class="filter-row">
        <div class="filter-item">
          <label class="filter-label">日期范围</label>
          <div class="date-range-group">
            <el-button-group class="quick-date-btns">
              <el-button size="small" :type="quickDate === 'thisWeek' ? 'primary' : ''" @click="setQuickDate('thisWeek')">本周</el-button>
              <el-button size="small" :type="quickDate === 'lastWeek' ? 'primary' : ''" @click="setQuickDate('lastWeek')">上周</el-button>
              <el-button size="small" :type="quickDate === 'thisMonth' ? 'primary' : ''" @click="setQuickDate('thisMonth')">本月</el-button>
            </el-button-group>
            <el-date-picker
              v-model="dateRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="YYYY-MM-DD"
              style="width: 260px"
            />
          </div>
        </div>
        <div class="filter-item">
          <label class="filter-label">范围</label>
          <el-select v-model="scope" style="width: 140px">
            <el-option label="全公司" value="ALL" />
            <el-option label="个人" value="PERSONAL" />
            <el-option label="部门" value="DEPARTMENT" />
          </el-select>
        </div>
        <el-button type="primary" :loading="generating" @click="handleGenerate">
          <el-icon><DataAnalysis /></el-icon> 生成报表
        </el-button>
        <el-button v-if="generating" type="warning" @click="handleStop">
          <el-icon><Close /></el-icon> 停止生成
        </el-button>
      </div>
    </el-card>

    <!-- 双栏主体 -->
    <div class="panels-container">
      <!-- 左栏：报表详情 -->
      <el-card class="panel-left">
        <template #header>
          <div class="panel-header-row">
            <span>报表详情</span>
            <el-button
              v-if="reportHtml && !generating"
              type="primary"
              size="small"
              @click="handleDownload"
            >
              <el-icon><Download /></el-icon> 下载 Markdown
            </el-button>
          </div>
        </template>

        <!-- 生成中（无内容） -->
        <div v-if="generating && !reportHtml" class="streaming-indicator">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>正在生成报表…</span>
        </div>

        <!-- 渲染后的报表 -->
        <div v-if="reportHtml" class="report-content" v-html="reportHtml"></div>

        <!-- 生成中（已有部分内容） -->
        <div v-if="generating && reportHtml" class="streaming-indicator">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>生成中…</span>
        </div>

        <!-- 空状态 -->
        <div v-if="!reportHtml && !generating" class="empty-state">
          <el-icon><DataAnalysis /></el-icon>
          <p>选择日期范围和统计范围后，点击"生成报表"</p>
        </div>
      </el-card>

      <!-- 右栏：历史报表 -->
      <el-card class="panel-right">
        <template #header>
          <span>历史报表</span>
        </template>

        <div v-loading="historyLoading" class="history-list">
          <div v-if="historyList.length === 0 && !historyLoading" class="history-empty">
            暂无历史报表
          </div>
          <div
            v-for="item in historyList"
            :key="item.id"
            class="history-item"
            :class="{ active: viewingReportId === item.id }"
            @click="viewHistoryReport(item)"
          >
            <div class="history-item-main">
              <span class="history-item-date">{{ item.startDate }} ~ {{ item.endDate }}</span>
              <span class="history-item-scope">{{ scopeLabel(item.scope) }}</span>
            </div>
            <div class="history-item-meta">
              <span class="history-item-time">{{ formatTime(item.createdAt) }}</span>
            </div>
            <el-popconfirm
              title="确定删除该报表？"
              @confirm="handleDeleteHistory(item.id)"
            >
              <template #reference>
                <el-button
                  class="history-delete-btn"
                  link
                  type="danger"
                  size="small"
                  @click.stop
                >
                  <el-icon><Delete /></el-icon>
                </el-button>
              </template>
            </el-popconfirm>
          </div>
        </div>

        <!-- 分页 -->
        <div v-if="historyTotal > historyPageSize" class="history-pagination">
          <el-pagination
            small
            layout="prev, pager, next"
            :total="historyTotal"
            :page-size="historyPageSize"
            v-model:current-page="historyPage"
            @current-change="loadHistoryList"
          />
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { DataAnalysis, Loading, Close, Download, Delete } from '@element-plus/icons-vue'
import { renderMarkdown } from '@/utils/markdown'
import { extractList, extractTotal } from '@/utils/format'
import { generateWeeklyReport, getReportList, getReport, deleteReport } from '@/api/ai'

// ===== 筛选区状态 =====
const dateRange = ref([])
const quickDate = ref('thisWeek')
const scope = ref('ALL')
const generating = ref(false)
let abortController = null

// ===== 报表预览状态 =====
const reportHtml = ref('')
const rawMarkdown = ref('')
const viewingReportId = ref(null)

// ===== 历史列表状态 =====
const historyList = ref([])
const historyLoading = ref(false)
const historyPage = ref(1)
const historyPageSize = ref(10)
const historyTotal = ref(0)

// ===== 日期工具函数 =====
function getMonday(date) {
  const d = new Date(date)
  const day = d.getDay()
  const diff = day === 0 ? -6 : 1 - day
  d.setDate(d.getDate() + diff)
  return d
}

function formatDate(date) {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

function getWeekRange(offsetWeeks) {
  const now = new Date()
  const monday = getMonday(now)
  monday.setDate(monday.getDate() + offsetWeeks * 7)
  const sunday = new Date(monday)
  sunday.setDate(monday.getDate() + 6)
  return [formatDate(monday), formatDate(sunday)]
}

function getMonthRange() {
  const now = new Date()
  const first = new Date(now.getFullYear(), now.getMonth(), 1)
  return [formatDate(first), formatDate(now)]
}

function setQuickDate(period) {
  quickDate.value = period
  switch (period) {
    case 'thisWeek':
      dateRange.value = getWeekRange(0)
      break
    case 'lastWeek':
      dateRange.value = getWeekRange(-1)
      break
    case 'thisMonth':
      dateRange.value = getMonthRange()
      break
  }
}

// ===== 标签辅助函数 =====
function scopeLabel(val) {
  const map = { ALL: '全公司', PERSONAL: '个人', DEPARTMENT: '部门' }
  return map[val] || val
}

function formatTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const h = String(d.getHours()).padStart(2, '0')
  const min = String(d.getMinutes()).padStart(2, '0')
  return `${m}-${day} ${h}:${min}`
}

// ===== 生成报表 =====
async function handleGenerate() {
  if (generating.value) return

  const [startDate, endDate] = dateRange.value || []
  if (!startDate || !endDate) {
    ElMessage.warning('请选择日期范围')
    return
  }

  generating.value = true
  reportHtml.value = ''
  rawMarkdown.value = ''
  viewingReportId.value = null

  abortController = generateWeeklyReport(
    { startDate, endDate, scope: scope.value },
    {
      onStart(text) {
        console.log('[WeeklyReport] 开始生成:', text)
      },
      onChunk(text) {
        rawMarkdown.value += text
        reportHtml.value = renderMarkdown(rawMarkdown.value)
      },
      onDone() {
        reportHtml.value = renderMarkdown(rawMarkdown.value)
        generating.value = false
        abortController = null
        ElMessage.success('报表已保存')
        historyPage.value = 1
        loadHistoryList()
      },
      onError(err) {
        generating.value = false
        abortController = null
        ElMessage.error(err.message || '报表生成失败')
        if (rawMarkdown.value) {
          reportHtml.value = renderMarkdown(rawMarkdown.value)
        }
      }
    }
  )

}

function handleStop() {
  if (abortController) {
    abortController.abort()
    abortController = null
  }
  generating.value = false
  ElMessage.info('已停止生成')
}

// ===== 下载报表 =====
function handleDownload() {
  const [startDate, endDate] = dateRange.value || []
  const filename = `周报_${startDate || 'unknown'}_${endDate || 'unknown'}.md`
  const blob = new Blob([rawMarkdown.value], { type: 'text/markdown;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

// ===== 历史列表 =====
async function loadHistoryList() {
  historyLoading.value = true
  try {
    const result = await getReportList({ page: historyPage.value - 1, size: historyPageSize.value })
    historyList.value = extractList(result) || []
    historyTotal.value = extractTotal(result)
  } catch (e) {
    console.error('加载历史报表失败:', e)
    ElMessage.error('加载历史报表失败')
  } finally {
    historyLoading.value = false
  }
}

async function viewHistoryReport(item) {
  if (generating.value) {
    ElMessage.warning('正在生成报表，请稍后再查看历史')
    return
  }

  viewingReportId.value = item.id

  try {
    const report = await getReport(item.id)
    rawMarkdown.value = report.content || ''
    reportHtml.value = renderMarkdown(rawMarkdown.value)
    // 同步日期范围和范围选择器
    if (report.startDate && report.endDate) {
      dateRange.value = [report.startDate, report.endDate]
      quickDate.value = ''
    }
    if (report.scope) {
      scope.value = report.scope
    }
  } catch (e) {
    console.error('查看报表失败:', e)
    ElMessage.error('加载报表详情失败')
  }
}

async function handleDeleteHistory(id) {
  try {
    await deleteReport(id)
    ElMessage.success('已删除')
    // 如果删除的是正在查看的，清空左栏
    if (viewingReportId.value === id) {
      viewingReportId.value = null
      reportHtml.value = ''
      rawMarkdown.value = ''
    }
    // 从列表中移除
    historyList.value = historyList.value.filter(item => item.id !== id)
    historyTotal.value = Math.max(0, historyTotal.value - 1)
    // 如果当前页空了且不是第一页，回到上一页
    if (historyList.value.length === 0 && historyPage.value > 1) {
      historyPage.value--
      loadHistoryList()
    }
  } catch (e) {
    console.error('删除报表失败:', e)
    ElMessage.error('删除失败')
  }
}

// ===== 生命周期 =====
onMounted(() => {
  setQuickDate('thisWeek')
  loadHistoryList()
})

onUnmounted(() => {
  if (abortController) {
    abortController.abort()
    abortController = null
  }
})
</script>

<style scoped lang="scss">
.weekly-report-page {
  padding: 0 16px;
  height: calc(100vh - 80px);
  display: flex;
  flex-direction: column;
}

// ===== 筛选区 =====
.filter-card {
  flex-shrink: 0;
  margin-bottom: 12px;

  :deep(.el-card__body) {
    padding: 16px 20px;
  }
}

.filter-row {
  display: flex;
  align-items: flex-end;
  gap: 16px;
  flex-wrap: wrap;
}

.filter-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.filter-label {
  font-size: 13px;
  font-weight: 500;
  color: var(--oa-text-regular, #606266);
}

.date-range-group {
  display: flex;
  align-items: center;
  gap: 8px;
}

.quick-date-btns {
  flex-shrink: 0;
}

// ===== 双栏布局 =====
.panels-container {
  flex: 1;
  display: grid;
  grid-template-columns: 1fr 320px;
  gap: 12px;
  min-height: 0;
}

.panel-left {
  display: flex;
  flex-direction: column;
  overflow: hidden;

  :deep(.el-card__body) {
    flex: 1;
    overflow-y: auto;
  }
}

.panel-right {
  display: flex;
  flex-direction: column;
  overflow: hidden;

  :deep(.el-card__body) {
    flex: 1;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
  }
}

.panel-header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

// ===== 报表内容 =====
.report-content {
  line-height: 1.8;
  color: #333;
  font-size: 14px;

  :deep(h1),
  :deep(h2),
  :deep(h3) {
    margin-top: 1.2em;
    margin-bottom: 0.6em;
    color: #1a1a1a;
  }

  :deep(h1) { font-size: 1.6em; }
  :deep(h2) { font-size: 1.35em; }
  :deep(h3) { font-size: 1.15em; }

  :deep(p) { margin: 0.6em 0; }

  :deep(ul),
  :deep(ol) {
    padding-left: 1.5em;
    margin: 0.6em 0;
  }

  :deep(li) { margin: 0.3em 0; }

  :deep(table) {
    border-collapse: collapse;
    width: 100%;
    margin: 1em 0;
  }

  :deep(th),
  :deep(td) {
    border: 1px solid #e0e0e0;
    padding: 8px 12px;
    text-align: left;
  }

  :deep(th) {
    background: #f5f7fa;
    font-weight: 600;
  }

  :deep(blockquote) {
    border-left: 3px solid var(--oa-primary, #1677ff);
    padding: 4px 12px;
    margin: 0.8em 0;
    color: #666;
    background: #f5f7fa;
  }

  :deep(code) {
    background: #f0f0f0;
    padding: 2px 6px;
    border-radius: 4px;
    font-size: 0.92em;
  }

  :deep(pre) {
    background: #282c34;
    color: #abb2bf;
    padding: 16px;
    border-radius: 8px;
    overflow-x: auto;
  }
}

// ===== 生成中指示器 =====
.streaming-indicator {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 16px;
  padding: 12px;
  color: var(--oa-primary, #1677ff);
  font-size: 13px;
}

// ===== 空状态 =====
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  flex: 1;
  min-height: 300px;
  color: #bbb;
  gap: 12px;
}

.empty-state .el-icon {
  font-size: 48px;
}

.empty-state p {
  margin: 0;
  font-size: 14px;
}

// ===== 历史列表 =====
.history-list {
  flex: 1;
  overflow-y: auto;
}

.history-empty {
  text-align: center;
  color: #bbb;
  padding: 40px 0;
  font-size: 13px;
}

.history-item {
  display: flex;
  align-items: center;
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
  margin-bottom: 4px;
  position: relative;
  border-left: 3px solid transparent;
}

.history-item:hover {
  background: #f5f7fa;
}

.history-item.active {
  background: var(--oa-primary-bg, #e6f4ff);
  border-left-color: var(--oa-primary, #1677ff);
}

.history-item-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.history-item-date {
  font-size: 13px;
  font-weight: 500;
  color: var(--oa-text-primary, #303133);
}

.history-item-scope {
  font-size: 12px;
  color: var(--oa-text-secondary, #909399);
}

.history-item-meta {
  margin-right: 4px;
}

.history-item-time {
  font-size: 11px;
  color: var(--oa-text-placeholder, #c0c4cc);
}

.history-delete-btn {
  opacity: 0;
  transition: opacity 0.2s;
}

.history-item:hover .history-delete-btn {
  opacity: 1;
}

.history-pagination {
  display: flex;
  justify-content: center;
  padding-top: 12px;
  flex-shrink: 0;
}

// ===== 响应式 =====
@media (max-width: 900px) {
  .panels-container {
    grid-template-columns: 1fr;
  }

  .panel-right {
    max-height: 360px;
  }
}
</style>
