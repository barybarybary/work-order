import service from './api'

// ==================== 数据看板接口 ====================

/** 获取看板数据（根据角色返回不同数据） */
export function getDashboardData(params) {
  return service.get('/dashboard', { params })
}
