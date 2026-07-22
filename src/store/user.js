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
    if (data.token) {
      token.value = data.token
      localStorage.setItem('token', data.token)
    }
    // 兼容后端两种返回结构：{ token, user: {...} } 或 { token, role, name, ... }
    const userInfo = normalizeUser(data.user || data)
    user.value = { ...userInfo }
    if (user.value.role) {
      user.value.role = normalizeRole(user.value.role)
    }
    // #region debug-point H3:login-result
    console.log('[DEBUG-H3] 登录后userStore:', { role: user.value.role, name: user.value.name, username: user.value.username, keys: Object.keys(user.value) })
    // #endregion
    permissions.value = data.permissions || []
    // 始终使用前端菜单定义，避免后端返回的菜单不完整
    menus.value = getMenusByRole(user.value.role)
    localStorage.setItem('user', JSON.stringify(user.value))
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
    if (storedUser && token.value) {
      try {
        user.value = normalizeUser(JSON.parse(storedUser))
        if (user.value?.role) {
          user.value.role = normalizeRole(user.value.role)
        }
        if (user.value?.role && !menus.value.length) {
          menus.value = getMenusByRole(user.value.role)
        }
      } catch (e) {
        console.error('Failed to parse user from storage')
      }
    }
  }

  function getMenusByRole(role) {
    const menus = {
      'ADMIN': [
        {
          name: '工作台', icon: 'Odometer',
          children: [
            { path: '/', name: '数据看板', icon: 'DataLine' },
            { path: '/approval/workbench', name: '审批工作台', icon: 'ListCheck', badge: 'pendingCount' }
          ]
        },
        {
          name: '人事行政', icon: 'OfficeBuilding',
          children: [
            { path: '/leave', name: '请假管理', icon: 'Calendar' },
            { path: '/expense', name: '报销管理', icon: 'Money' }
          ]
        },
        {
          name: '信息中心', icon: 'Bell',
          children: [
            { path: '/announcements', name: '公告管理', icon: 'Document' },
            { path: '/notifications', name: '消息通知', icon: 'Message' },
            { path: '/knowledge', name: '知识库', icon: 'Reading' },
            { path: '/ai-assistant', name: 'AI助手', icon: 'Cpu' },
            { path: '/reports/weekly', name: '周报', icon: 'DataAnalysis' }
          ]
        },
        {
          name: '服务管理', icon: 'Service',
          children: [
            { path: '/work-order/submit', name: '提交请求', icon: 'Plus' },
            { path: '/work-order/my', name: '我的事务', icon: 'Tickets' },
            { path: '/engineer/workspace', name: '服务工作台', icon: 'Monitor' }
          ]
        },
        {
          name: '系统管理', icon: 'Setting',
          children: [
            { path: '/admin/users', name: '用户管理', icon: 'User' },
            { path: '/admin/work-order-types', name: '服务类型', icon: 'CollectionTag' },
            { path: '/admin/work-orders', name: '事务统筹', icon: 'Folder' },
            { path: '/admin/approval/templates', name: '审批模板', icon: 'DocumentCopy' },
            { path: '/admin/knowledge', name: '知识管理', icon: 'EditPen' }
          ]
        },
        {
          name: '个人中心', icon: 'UserFilled',
          children: [
            { path: '/profile', name: '个人信息', icon: 'User' }
          ]
        }
      ],
      'ENGINEER': [
        {
          name: '工作台', icon: 'Odometer',
          children: [
            { path: '/', name: '数据看板', icon: 'DataLine' },
            { path: '/approval/workbench', name: '审批工作台', icon: 'ListCheck', badge: 'pendingCount' }
          ]
        },
        {
          name: '人事行政', icon: 'OfficeBuilding',
          children: [
            { path: '/leave', name: '请假记录', icon: 'Calendar' },
            { path: '/expense', name: '报销记录', icon: 'Money' }
          ]
        },
        {
          name: '信息中心', icon: 'Bell',
          children: [
            { path: '/notifications', name: '消息通知', icon: 'Message' },
            { path: '/knowledge', name: '知识库', icon: 'Reading' },
            { path: '/ai-assistant', name: 'AI助手', icon: 'Cpu' },
            { path: '/reports/weekly', name: '周报', icon: 'DataAnalysis' }
          ]
        },
        {
          name: '服务管理', icon: 'Service',
          children: [
            { path: '/work-order/todo', name: '待处理', icon: 'Clock' },
            { path: '/engineer/workspace', name: '服务工作台', icon: 'Monitor' }
          ]
        },
        {
          name: '个人中心', icon: 'UserFilled',
          children: [
            { path: '/profile', name: '个人信息', icon: 'User' }
          ]
        }
      ],
      'USER': [
        {
          name: '工作台', icon: 'Odometer',
          children: [
            { path: '/', name: '首页', icon: 'HomeFilled' }
          ]
        },
        {
          name: '人事行政', icon: 'OfficeBuilding',
          children: [
            { path: '/leave', name: '请假', icon: 'Calendar' },
            { path: '/expense', name: '报销', icon: 'Money' }
          ]
        },
        {
          name: '信息中心', icon: 'Bell',
          children: [
            { path: '/announcements', name: '公告', icon: 'Document' },
            { path: '/notifications', name: '消息通知', icon: 'Message' },
            { path: '/knowledge', name: '知识库', icon: 'Reading' },
            { path: '/ai-assistant', name: 'AI助手', icon: 'Cpu' },
            { path: '/reports/weekly', name: '周报', icon: 'DataAnalysis' }
          ]
        },
        {
          name: '服务管理', icon: 'Service',
          children: [
            { path: '/work-order/submit', name: '提交请求', icon: 'Plus' },
            { path: '/work-order/my', name: '我的事务', icon: 'Tickets' }
          ]
        },
        {
          name: '个人中心', icon: 'UserFilled',
          children: [
            { path: '/profile', name: '个人信息', icon: 'User' }
          ]
        }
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