import service from './api'

// ==================== 消息通知接口 ====================

/** 获取通知列表（支持分页、类型筛选、已读/未读） */
export function getNotifications(params) {
  return service.get('/notifications', { params })
}

/** 标记单条通知为已读 */
export function markNotificationRead(id) {
  return service.put(`/notifications/${id}/read`)
}

/** 标记全部通知为已读 */
export function markAllNotificationsRead() {
  return service.put('/notifications/read-all')
}

/** 删除通知 */
export function deleteNotification(id) {
  return service.delete(`/notifications/${id}`)
}
