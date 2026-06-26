import service from './api'

// ==================== 工单类型管理接口 ====================

/** 获取工单类型列表（支持分页、关键词筛选） */
export function getWorkOrderTypes(params) {
  return service.get('/admin/work-order-types', { params })
}

/** 新增工单类型 */
export function createWorkOrderType(data) {
  return service.post('/admin/work-order-types', data)
}

/** 编辑工单类型 */
export function updateWorkOrderType(id, data) {
  return service.put(`/admin/work-order-types/${id}`, data)
}

/** 删除工单类型 */
export function deleteWorkOrderType(id) {
  return service.delete(`/admin/work-order-types/${id}`)
}

/** 切换工单类型启用/禁用状态 */
export function toggleWorkOrderTypeStatus(id) {
  return service.put(`/admin/work-order-types/${id}/status`)
}
