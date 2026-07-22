import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ROLE_TYPE } from '@/utils/dict'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/404',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/Forbidden.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/',
    component: () => import('@/layout/MainLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/Profile.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'work-order/submit',
        name: 'WorkOrderSubmit',
        component: () => import('@/views/employee/WorkOrderSubmit.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'work-order/my',
        name: 'MyWorkOrder',
        component: () => import('@/views/employee/MyWorkOrder.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'work-order/detail/:id',
        name: 'WorkOrderDetail',
        component: () => import('@/views/employee/WorkOrderDetail.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'work-order/accept/:id',
        name: 'WorkOrderAccept',
        component: () => import('@/views/employee/WorkOrderAccept.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'notifications',
        name: 'Notifications',
        component: () => import('@/views/employee/Notifications.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'knowledge',
        name: 'KnowledgeBase',
        component: () => import('@/views/employee/KnowledgeBase.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'work-order/todo',
        name: 'TodoWorkOrder',
        component: () => import('@/views/engineer/TodoWorkOrder.vue'),
        meta: { roles: [ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'work-order/process/:id',
        name: 'WorkOrderProcess',
        component: () => import('@/views/engineer/WorkOrderProcess.vue'),
        meta: { roles: [ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'engineer/workspace',
        name: 'EngineerWorkspace',
        component: () => import('@/views/engineer/EngineerWorkspace.vue'),
        meta: { roles: [ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'admin/users',
        name: 'UserManagement',
        component: () => import('@/views/admin/UserManagement.vue'),
        meta: { roles: [ROLE_TYPE.ADMIN] }
      },
      {
        path: 'admin/work-order-types',
        name: 'WorkOrderTypeManagement',
        component: () => import('@/views/admin/WorkOrderTypeManagement.vue'),
        meta: { roles: [ROLE_TYPE.ADMIN] }
      },
      {
        path: 'admin/work-orders',
        name: 'AdminWorkOrders',
        component: () => import('@/views/admin/AdminWorkOrders.vue'),
        meta: { roles: [ROLE_TYPE.ADMIN] }
      },
      {
        path: 'admin/knowledge',
        name: 'KnowledgeManage',
        component: () => import('@/views/admin/KnowledgeManage.vue'),
        meta: { roles: [ROLE_TYPE.ADMIN] }
      },
      {
        path: 'admin/approval/templates',
        name: 'TemplateManagement',
        component: () => import('@/views/admin/TemplateManagement.vue'),
        meta: { roles: [ROLE_TYPE.ADMIN] }
      },
      // ========== 审批引擎 ==========
      {
        path: 'approval/workbench',
        name: 'ApprovalWorkbench',
        component: () => import('@/views/approval/Workbench.vue'),
        meta: { roles: [ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'approval/detail/:id',
        name: 'ApprovalDetail',
        component: () => import('@/views/approval/ApprovalDetail.vue'),
        meta: { roles: [ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      // ========== 业务模块（Tab合并页） ==========
      {
        path: 'leave',
        name: 'LeaveModule',
        component: () => import('@/views/leave/LeaveModule.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'expense',
        name: 'ExpenseModule',
        component: () => import('@/views/expense/ExpenseModule.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      // ========== 公告 ==========
      {
        path: 'announcements',
        name: 'AnnouncementPage',
        component: () => import('@/views/announcements/AnnouncementPage.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'ai-assistant',
        name: 'AiAssistant',
        component: () => import('@/views/employee/AiAssistant.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      },
      {
        path: 'reports/weekly',
        name: 'WeeklyReport',
        component: () => import('@/views/employee/WeeklyReport.vue'),
        meta: { roles: [ROLE_TYPE.USER, ROLE_TYPE.ENGINEER, ROLE_TYPE.ADMIN] }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(process.env.BASE_URL),
  routes
})

router.beforeEach((to, from, next) => {
  const userStore = useUserStore()
  const requiresAuth = to.meta.requiresAuth
  const isLoggedIn = userStore.isLoggedIn

  if (!requiresAuth) {
    next()
    return
  }

  if (!isLoggedIn) {
    next('/login')
    return
  }

  const roles = to.meta.roles
  if (roles && !roles.includes(userStore.user?.role)) {
    next('/403')
    return
  }

  next()
})

export default router