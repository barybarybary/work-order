import service from './api'

// ==================== 系统日志接口 ====================

/** 获取系统操作日志（支持分页、关键词、模块筛选） */
export function getLogs(params) {
  return service.get('/admin/logs', { params })
}
