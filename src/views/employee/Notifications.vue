<template>
  <div class="notifications">
    <!-- 顶部统计栏 -->
    <div class="stats-bar">
      <el-card class="stat-card">
        <div class="stat-item">
          <span class="stat-label">未读消息</span>
          <span class="stat-value unread">{{ stats.unreadCount }}</span>
        </div>
      </el-card>
      <el-card class="stat-card">
        <div class="stat-item">
          <span class="stat-label">全部消息</span>
          <span class="stat-value total">{{ stats.total }}</span>
        </div>
      </el-card>
    </div>

    <el-card>
      <template #header>
        <div class="card-header">
          <span>消息通知</span>
          <div class="header-actions">
            <el-button type="primary" link size="small" @click="handleMarkAllRead" :disabled="stats.unreadCount === 0">
              全部标记已读
            </el-button>
          </div>
        </div>
      </template>

      <div class="notification-layout">
        <!-- 左侧类型筛选 -->
        <div class="type-filter">
          <div
            v-for="(item, key) in notificationTypeMap"
            :key="key"
            class="type-item"
            :class="{ active: selectedType === key }"
            @click="selectType(key)"
          >
            <el-icon :style="{ color: item.color }"><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </div>
          <div
            class="type-item"
            :class="{ active: selectedType === '' }"
            @click="selectType('')"
          >
            <el-icon><List /></el-icon>
            <span>全部类型</span>
          </div>
        </div>

        <!-- 右侧内容区 -->
        <div class="notification-content">
          <!-- Tab 切换 -->
          <el-tabs v-model="activeTab" @tab-change="loadNotifications">
            <el-tab-pane label="全部" name="all" />
            <el-tab-pane label="未读" name="unread" />
            <el-tab-pane label="已读" name="read" />
          </el-tabs>

          <!-- 通知列表 -->
          <div v-if="notifications.length > 0" class="notification-list">
            <div
              v-for="item in notifications"
              :key="item.id"
              class="notification-item"
              :class="{ unread: !item.isRead }"
            >
              <div class="item-icon" :style="{ backgroundColor: notificationTypeMap[item.type]?.color + '15', color: notificationTypeMap[item.type]?.color }">
                <el-icon><component :is="notificationTypeMap[item.type]?.icon || 'Bell'" /></el-icon>
              </div>
              <div class="item-content" @click="goToDetail(item)">
                <div class="item-header">
                  <span class="item-title">{{ item.title }}</span>
                  <el-tag v-if="!item.isRead" type="danger" size="small" effect="dark" round>未读</el-tag>
                </div>
                <p class="item-text">{{ item.content }}</p>
                <div class="item-footer">
                  <span class="item-time">{{ formatTime(item.createdAt) }}</span>
                  <el-tag size="small" :color="notificationTypeMap[item.type]?.color + '20'" :style="{ color: notificationTypeMap[item.type]?.color, border: 'none' }">
                    {{ notificationTypeMap[item.type]?.label }}
                  </el-tag>
                </div>
              </div>
              <div class="item-actions">
                <el-button v-if="!item.isRead" type="primary" link size="small" @click.stop="markAsRead(item.id)">标为已读</el-button>
                <el-button type="danger" link size="small" @click.stop="handleDelete(item.id, $event)">删除</el-button>
              </div>
            </div>
          </div>

          <el-empty v-else description="暂无通知消息" />

          <!-- 分页 -->
          <el-pagination
            v-if="pagination.total > pagination.pageSize"
            :current-page="pagination.page"
            :page-size="pagination.pageSize"
            :total="pagination.total"
            @current-change="handlePageChange"
            layout="prev, pager, next, ->, total"
            style="margin-top: 16px; justify-content: flex-end;"
          />
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getNotifications, markNotificationRead, markAllNotificationsRead, deleteNotification } from '@/api/notification'
import { ElMessage, ElMessageBox } from 'element-plus'
import { extractList, extractTotal } from '@/utils/format'

const router = useRouter()

const activeTab = ref('all')
const selectedType = ref('')
const notifications = ref([])
const stats = reactive({
  unreadCount: 0,
  total: 0
})
const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0
})

const notificationTypeMap = {
  ORDER_ASSIGNED: { label: '工单分配', color: '#faad14', icon: 'User' },
  ORDER_COMPLETED: { label: '工单完成', color: '#52c41a', icon: 'CircleCheck' },
  COMMENT_ADDED: { label: '新留言', color: '#722ed1', icon: 'ChatDotRound' },
  SYSTEM_NOTICE: { label: '系统通知', color: '#909399', icon: 'Bell' }
}

async function loadNotifications() {
  try {
    const params = {
      page: pagination.page - 1,
      size: pagination.pageSize
    }

    if (selectedType.value) {
      params.type = selectedType.value
    }

    if (activeTab.value === 'unread') {
      params.isRead = false
    } else if (activeTab.value === 'read') {
      params.isRead = true
    }

    const result = await getNotifications(params)
    notifications.value = extractList(result)
    pagination.total = extractTotal(result)
    stats.unreadCount = notifications.value.filter(n => !n.isRead).length
    stats.total = pagination.total
  } catch (error) {
    console.error('Failed to load notifications:', error)
    ElMessage.error('加载通知失败')
  }
}

function selectType(type) {
  selectedType.value = type
  pagination.page = 1
  loadNotifications()
}

async function markAsRead(id) {
  try {
    await markNotificationRead(id)
    loadNotifications()
    ElMessage.success('已标记为已读')
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

async function handleMarkAllRead() {
  try {
    await markAllNotificationsRead()
    loadNotifications()
    ElMessage.success('全部标记为已读')
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

function handleDelete(id, event) {
  event.stopPropagation()
  ElMessageBox.confirm('确定要删除此通知吗？', '提示', {
    type: 'warning',
    confirmButtonText: '确定',
    cancelButtonText: '取消'
  }).then(async () => {
    try {
      await deleteNotification(id)
      loadNotifications()
      ElMessage.success('删除成功')
    } catch (error) {
      ElMessage.error('删除失败')
    }
  })
}

function goToDetail(item) {
  if (!item.isRead) {
    markAsRead(item.id)
  }
  if (item.relatedId) {
    router.push(`/work-order/detail/${item.relatedId}`)
  }
}

function handlePageChange(page) {
  pagination.page = page
  loadNotifications()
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
  loadNotifications()
})
</script>

<style scoped lang="scss">
.notifications {
  padding-bottom: 24px;
}

.stats-bar {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
  margin-bottom: 20px;

  .stat-card {
    border-radius: 10px;

    :deep(.el-card__body) {
      padding: 16px 24px;
    }
  }

  .stat-item {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .stat-label {
    font-size: 14px;
    color: #909399;
  }

  .stat-value {
    font-size: 28px;
    font-weight: 700;

    &.unread {
      color: #ff4d4f;
    }

    &.total {
      color: #409eff;
    }
  }
}

.notifications :deep(.el-card) {
  border-radius: 10px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.notification-layout {
  display: flex;
  gap: 20px;
  min-height: 400px;
}

.type-filter {
  width: 140px;
  flex-shrink: 0;
  background: #fafafa;
  border-radius: 8px;
  padding: 8px 0;

  .type-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 16px;
    cursor: pointer;
    transition: all 0.2s;
    font-size: 13px;
    color: #606266;

    &:hover {
      background: #e6f7ff;
      color: #1890ff;
    }

    &.active {
      background: #e6f7ff;
      color: #1890ff;
      font-weight: 600;
      border-right: 3px solid #1890ff;
    }

    .el-icon {
      font-size: 16px;
    }
  }
}

.notification-content {
  flex: 1;
  min-width: 0;
}

.notification-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.notification-item {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 16px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #ebeef5;
  transition: all 0.2s;

  &:hover {
    box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
    border-color: #d9ecff;
  }

  &.unread {
    background: #f0f9ff;
    border-color: #b3d8ff;
  }

  .item-icon {
    width: 42px;
    height: 42px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 20px;
    flex-shrink: 0;
  }

  .item-content {
    flex: 1;
    min-width: 0;
    cursor: pointer;

    .item-header {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 6px;
    }

    .item-title {
      font-size: 15px;
      font-weight: 600;
      color: #303133;
    }

    .item-text {
      margin: 0 0 8px;
      font-size: 13px;
      color: #606266;
      line-height: 1.5;
      overflow: hidden;
      text-overflow: ellipsis;
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
    }

    .item-footer {
      display: flex;
      align-items: center;
      gap: 10px;
    }

    .item-time {
      font-size: 12px;
      color: #909399;
    }
  }

  .item-actions {
    display: flex;
    flex-direction: column;
    gap: 4px;
    flex-shrink: 0;
  }
}
</style>
