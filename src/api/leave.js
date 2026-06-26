import service from './api'

// ==================== 请假接口 ====================

/** 提交请假申请 */
export function submitLeaveRequest(data) {
  return service.post('/leave/requests', data)
}

/** 获取请假列表 */
export function getLeaveRequests(params) {
  return service.get('/leave/requests', { params })
}

/** 获取请假详情 */
export function getLeaveDetail(id) {
  return service.get(`/leave/requests/${id}`)
}
