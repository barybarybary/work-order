import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { getPendingList } from '@/api/approval'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const user = ref(null)
  const menus = ref([])
  const permissions = ref([])
  const pendingCount = ref(0)

  const isLoggedIn = computed(() => !!token.value && !!user.value)

  function normalizeRole(role) {
    if (!role) return role
    const r = String(role).toUpperCase()
    // 后端角色值直接使用，不再转换
    if (['ADMIN', 'ENGINEER', 'USER'].includes(r)) {
      return r
    }
    return r
  }

  /** 统一用户数据格式：补齐后端可能缺失的字段 */
  function normalizeUser(info) {
    if (!info) return info
    // 后端返回 username 但无 name 时，用 username 兜底
    if (!info.name && info.username) {
      info.name = info.username
    }
    // 后端返回无 account 字段时，用 username 兜底
    if (!info.account && info.username) {
      info.account = info.username
    }
    return info
  }

  function login(data) {
    // #region debug-point H3:login-data
    console.log('[DEBUG-H3] 登录原始返回:', { token: data.token, userType: typeof data.user, userKeys: data.user ? Object.keys(data.user) : 'null', roleRaw: data.user?.role || data.role, fullData: data })
    // #endregion
    token.value = data.token
    // 兼容后端两种返回结构：{ token, user: {...} } 或 { token, role, name, ... }
    const userInfo = normalizeUser(data.user || data)
    user.value = { ...userInfo }
    if (user.value.role) {
      user.value.role = normalizeRole(user.value.role)
    }
    // #region debug-point H3:login-result
    console.log('[DEBUG-H3] 登录后userStore:', { role: user.value.role, name: user.value.name, username: user.value.username, keys: Object.keys(user.value) })
    // #endregion
    menus.value = data.menus || []
    permissions.value = data.permissions || []
    localStorage.setItem('token', data.token)
    localStorage.setItem('user', JSON.stringify(user.value))
    if (!menus.value.length && user.value.role) {
      menus.value = getMenusByRole(user.value.role)
    }
  }

  function logout() {
    token.value = ''
    user.value = null
    menus.value = []
    permissions.value = []
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  }

  function updateUserInfo(userInfo) {
    user.value = { ...user.value, ...normalizeUser(userInfo) }
    localStorage.setItem('user', JSON.stringify(user.value))
  }

  function hasPermission(permission) {
    if (!permission) return true
    return permissions.value.includes(permission)
  }

  async function fetchPendingCount() {
    try {
      const res = await getPendingList({ size: 1 })
      pendingCount.value = res?.total ?? res?.count ?? 0
    } catch {
      // 静默失败
    }
  }

  function initFromStorage() {
    const storedUser = localStorage.getItem('user')
    const storedToken = localStorage.getItem('token')
    if (storedUser && storedToken) {
      try {
        user.value = normalizeUser(JSON.parse(storedUser))
        if (user.value?.role) {
          user.value.role = normalizeRole(user.value.role)
        }
        token.value = storedToken
        if (user.value?.role && !menus.value.length) {
          menus.value = getMenusByRole(user.value.role)
        }
      } catch (e) {
        console.error('Failed to parse user from storage')
      }
    }
  }

  function getMenusByRole(role) {
    // 三层权限菜单体系（角色值与后端一致：ADMIN/ENGINEER/USER）
    const menus = {
      // ADMIN - 管理员全部功能
      'ADMIN': [
        { path: '/', name: '数据看板', icon: 'bar-chart' },
        { path: '/approval/workbench', name: '审批工作台', icon: 's-check', badge: 'pendingCount' },
        { path: '/leave', name: '请假管理', icon: 'calendar' },
        { path: '/expense', name: '报销管理', icon: 'money' },
        { path: '/travel', name: '出差管理', icon: 'position' },
        { path: '/overtime', name: '加班管理', icon: 'time' },
        { path: '/purchase', name: '采购管理', icon: 'shopping-cart' },
        { path: '/seal', name: '用章管理', icon: 'stamp' },
        { path: '/contract', name: '合同管理', icon: 'document' },
        { path: '/announcements', name: '公告管理', icon: 'bell' },
        { path: '/work-order/submit', name: '提交请求', icon: 'plus' },
        { path: '/work-order/my', name: '我的事务', icon: 'list' },
        { path: '/service/rating', name: '服务评价', icon: 'star-on' },
        { path: '/notifications', name: '消息通知', icon: 'bell' },
        { path: '/knowledge', name: '知识库', icon: 'reading' },
        { path: '/engineer/workspace', name: '服务工作台', icon: 'layout' },
        { path: '/admin/users', name: '用户管理', icon: 'users' },
        { path: '/admin/work-order-types', name: '服务类型', icon: 'tags' },
        { path: '/admin/work-orders', name: '事务统筹', icon: 'folder' },
        { path: '/admin/approval/templates', name: '审批模板', icon: 's-order' },
        { path: '/admin/system-logs', name: '系统日志', icon: 'file-text' },
        { path: '/admin/knowledge', name: '知识管理', icon: 'edit' },
        { path: '/profile', name: '个人中心', icon: 'user' }
      ],
      // ENGINEER - 工程师
      'ENGINEER': [
        { path: '/', name: '数据看板', icon: 'bar-chart' },
        { path: '/approval/workbench', name: '审批工作台', icon: 's-check', badge: 'pendingCount' },
        { path: '/leave', name: '请假记录', icon: 'date' },
        { path: '/expense', name: '报销记录', icon: 'credit-card' },
        { path: '/contract', name: '合同记录', icon: 'document' },
        { path: '/work-order/todo', name: '待处理', icon: 'clock' },
        { path: '/engineer/workspace', name: '服务工作台', icon: 'layout' },
        { path: '/profile', name: '个人中心', icon: 'user' }
      ],
      // USER - 员工
      'USER': [
        { path: '/', name: '首页', icon: 'house' },
        { path: '/leave', name: '请假', icon: 'calendar' },
        { path: '/expense', name: '报销', icon: 'money' },
        { path: '/travel', name: '出差', icon: 'position' },
        { path: '/overtime', name: '加班', icon: 'time' },
        { path: '/purchase', name: '采购', icon: 'shopping-cart' },
        { path: '/seal', name: '用章', icon: 'stamp' },
        { path: '/contract', name: '合同', icon: 'document' },
        { path: '/announcements', name: '公告', icon: 'document' },
        { path: '/approval/workbench', name: '审批工作台', icon: 's-check', badge: 'pendingCount' },
        { path: '/work-order/submit', name: '提交请求', icon: 'plus' },
        { path: '/work-order/my', name: '我的事务', icon: 'list' },
        { path: '/service/rating', name: '服务评价', icon: 'star-on' },
        { path: '/notifications', name: '消息通知', icon: 'bell' },
        { path: '/knowledge', name: '知识库', icon: 'reading' },
        { path: '/profile', name: '个人中心', icon: 'user' }
      ]
    }
    return menus[role] || []
  }

  return {
    token,
    user,
    menus,
    permissions,
    pendingCount,
    isLoggedIn,
    login,
    logout,
    updateUserInfo,
    hasPermission,
    fetchPendingCount,
    initFromStorage
  }
})