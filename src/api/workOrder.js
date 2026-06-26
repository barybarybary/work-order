import service from './api'

// ==================== 工单相关接口 ====================

/** 获取工单列表（支持筛选、分页） */
export function getWorkOrders(params) {
  return service.get('/work-orders', { params })
}

/** 获取我的工单列表 */
export function getMyWorkOrders(params) {
  return service.get('/work-orders/my', { params })
}

/** 获取待处理工单列表（服务专员） */
export function getAssignedWorkOrders(params) {
  return service.get('/work-orders/assigned', { params })
}

/** 按状态获取工单列表 */
export function getWorkOrdersByStatus(status, params) {
  return service.get(`/work-orders/status/${status}`, { params })
}

/** 获取工单详情（含留言+流转记录） */
export function getWorkOrderDetail(id) {
  return service.get(`/work-orders/${id}`)
}

/** 提交新工单 */
export function createWorkOrder(data) {
  return service.post('/work-orders', data)
}

/** 更新工单基本信息 */
export function updateWorkOrder(id, data) {
  return service.put(`/work-orders/${id}`, data)
}

/** 删除工单 */
export function deleteWorkOrder(id) {
  return service.delete(`/work-orders/${id}`)
}

/** 接单 */
export function acceptWorkOrder(id) {
  return service.put(`/work-orders/${id}/accept`)
}

/** 完结工单 */
export function completeWorkOrder(id, data) {
  return service.put(`/work-orders/${id}/complete`, data)
}

/** 驳回工单 */
export function rejectWorkOrder(id, data) {
  return service.put(`/work-orders/${id}/reject`, data)
}

/** 分配服务专员（query 参数 assigneeId） */
export function assignWorkOrder(id, assigneeId) {
  return service.put(`/work-orders/${id}/assign`, null, { params: { assigneeId } })
}

/** 变更工单状态（query 参数 status） */
export function changeWorkOrderStatus(id, status) {
  return service.put(`/work-orders/${id}/status`, null, { params: { status } })
}

/** 提交评价 */
export function submitRating(id, data) {
  return service.put(`/work-orders/${id}/rating`, data)
}

/** 添加留言/沟通记录 */
export function addComment(orderId, data) {
  return service.post(`/work-orders/${orderId}/comments`, data)
}
