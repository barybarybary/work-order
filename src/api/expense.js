import service from './api'

// ==================== 报销接口 ====================

/** 提交报销申请 */
export function submitExpenseReport(data) {
  return service.post('/expense/reports', data)
}

/** 获取报销列表 */
export function getExpenseReports(params) {
  return service.get('/expense/reports', { params })
}

/** 获取报销详情 */
export function getExpenseDetail(id) {
  return service.get(`/expense/reports/${id}`)
}
