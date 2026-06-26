export function formatDate(date, format = 'YYYY-MM-DD HH:mm:ss') {
  if (!date) return '-'
  const d = new Date(date)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const hours = String(d.getHours()).padStart(2, '0')
  const minutes = String(d.getMinutes()).padStart(2, '0')
  const seconds = String(d.getSeconds()).padStart(2, '0')
  
  return format
    .replace('YYYY', year)
    .replace('MM', month)
    .replace('DD', day)
    .replace('HH', hours)
    .replace('mm', minutes)
    .replace('ss', seconds)
}

export function formatTimeAgo(date) {
  if (!date) return '-'
  const now = new Date()
  const diff = now.getTime() - new Date(date).getTime()
  const minutes = Math.floor(diff / 60000)
  const hours = Math.floor(diff / 3600000)
  const days = Math.floor(diff / 86400000)
  
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  if (hours < 24) return `${hours}小时前`
  if (days < 30) return `${days}天前`
  return formatDate(date, 'YYYY-MM-DD')
}

export function formatFileSize(bytes) {
  if (!bytes) return '0B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + sizes[i]
}

export function getStatusText(status, map) {
  return map[status]?.label || status
}

export function getStatusClass(status, map) {
  return map[status]?.class || ''
}

/**
 * 统一提取分页列表数据，兼容后端多种返回格式：
 * 纯数组: [...]
 * MyBatis-Plus: { records: [...], total: N }
 * 其他常见格式: { list: [...], total: N } / { rows: [...] } / { data: [...] }
 */
export function extractList(result) {
  if (!result) return []
  // 兼容直接返回数组的情况
  if (Array.isArray(result)) return result
  const arr = result.records || result.list || result.rows || result.data || result.items
  return Array.isArray(arr) ? arr : []
}

/** 统一提取分页总数 */
export function extractTotal(result) {
  if (!result) return 0
  return result.total ?? result.count ?? 0
}