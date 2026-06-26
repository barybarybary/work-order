// ==================== 工单状态（对齐后端） ====================
export const WORK_ORDER_STATUS = {
  PENDING: 'PENDING',
  PROCESSING: 'PROCESSING',
  COMPLETED: 'COMPLETED',
  CLOSED: 'CLOSED'
}

export const WORK_ORDER_STATUS_MAP = {
  [WORK_ORDER_STATUS.PENDING]: {
    label: '待处理',
    class: 'status-pending',
    color: '#1890ff',
    bgColor: '#e6f7ff',
    icon: 'clock'
  },
  [WORK_ORDER_STATUS.PROCESSING]: {
    label: '处理中',
    class: 'status-processing',
    color: '#722ed1',
    bgColor: '#f9f0ff',
    icon: 'loading'
  },
  [WORK_ORDER_STATUS.COMPLETED]: {
    label: '已完结',
    class: 'status-completed',
    color: '#52c41a',
    bgColor: '#f6ffed',
    icon: 'check-circle'
  },
  [WORK_ORDER_STATUS.CLOSED]: {
    label: '已关闭',
    class: 'status-closed',
    color: '#909399',
    bgColor: '#f5f5f5',
    icon: 'ban'
  }
}

export const WORK_ORDER_STATUS_OPTIONS = Object.entries(WORK_ORDER_STATUS_MAP).map(([key, value]) => ({
  value: key,
  label: value.label,
  color: value.color
}))

// ==================== 优先级（对齐后端） ====================
export const PRIORITY_LEVEL = {
  LOW: 'LOW',
  MEDIUM: 'MEDIUM',
  HIGH: 'HIGH',
  URGENT: 'URGENT'
}

export const PRIORITY_LEVEL_MAP = {
  [PRIORITY_LEVEL.LOW]: {
    label: '低',
    class: 'priority-low',
    color: '#52c41a',
    bgColor: '#f6ffed',
    icon: 'info'
  },
  [PRIORITY_LEVEL.MEDIUM]: {
    label: '中',
    class: 'priority-medium',
    color: '#1890ff',
    bgColor: '#e6f7ff',
    icon: 'clock'
  },
  [PRIORITY_LEVEL.HIGH]: {
    label: '高',
    class: 'priority-high',
    color: '#faad14',
    bgColor: '#fff7e6',
    icon: 'warning'
  },
  [PRIORITY_LEVEL.URGENT]: {
    label: '紧急',
    class: 'priority-urgent',
    color: '#ff4d4f',
    bgColor: '#fff1f0',
    icon: 'error'
  }
}

export const PRIORITY_LEVEL_OPTIONS = Object.entries(PRIORITY_LEVEL_MAP).map(([key, value]) => ({
  value: key,
  label: value.label,
  color: value.color
}))

// ==================== 工单类型（后端动态返回，此处仅作兼容兜底） ====================
export const WORK_ORDER_TYPE = {
  HARDWARE: 'hardware',
  SOFTWARE: 'software',
  NETWORK: 'network',
  SYSTEM: 'system',
  OTHER: 'other'
}

// 类型映射：直接透传后端返回的 type 字符串，不再做固定映射
export const WORK_ORDER_TYPE_MAP = {}

// ==================== 用户角色（对齐后端） ====================
export const ROLE_TYPE = {
  ADMIN: 'ADMIN',
  ENGINEER: 'ENGINEER',
  USER: 'USER'
}

export const ROLE_TYPE_MAP = {
  [ROLE_TYPE.ADMIN]: {
    label: '管理员',
    tier: '高层',
    description: '系统管理方 - 统筹与监管',
    departments: ['管理层'],
    color: '#ff4d4f'
  },
  [ROLE_TYPE.ENGINEER]: {
    label: '工程师',
    tier: '中层',
    description: '服务处理方 - 接单与交付',
    departments: ['研发部', '产品部', '运维部', 'IT部门', '研发部', '运维部'],
    color: '#1890ff'
  },
  [ROLE_TYPE.USER]: {
    label: '员工',
    tier: '基层',
    description: '服务请求方 - 提交与跟踪',
    departments: ['市场部', '人事部', '财务部', '行政部'],
    color: '#52c41a'
  }
}

export const ROLE_TYPE_OPTIONS = Object.entries(ROLE_TYPE_MAP).map(([key, value]) => ({
  value: key,
  label: value.label,
  tier: value.tier,
  description: value.description,
  color: value.color
}))

// ==================== 部门定义 ====================
export const DEPARTMENTS = {
  STAFF_DEPTS: [
    { value: '市场部', label: '市场部', tier: '基层' },
    { value: '人事部', label: '人事部', tier: '基层' },
    { value: '财务部', label: '财务部', tier: '基层' },
    { value: '行政部', label: '行政部', tier: '基层' }
  ],
  TECHNICIAN_DEPTS: [
    { value: '研发部', label: '研发部', tier: '中层' },
    { value: '产品部', label: '产品部', tier: '中层' },
    { value: '运维部', label: '运维部', tier: '中层' },
    { value: 'IT部门', label: 'IT部门', tier: '中层' }
  ],
  MANAGER_DEPTS: [
    { value: '管理层', label: '管理层', tier: '高层' }
  ]
}

export const ALL_DEPARTMENTS = [
  ...DEPARTMENTS.STAFF_DEPTS,
  ...DEPARTMENTS.TECHNICIAN_DEPTS,
  ...DEPARTMENTS.MANAGER_DEPTS
]

// ==================== 用户状态（对齐后端） ====================
export const USER_STATUS = {
  ENABLED: 'ENABLED',
  DISABLED: 'DISABLED'
}

export const USER_STATUS_MAP = {
  [USER_STATUS.ENABLED]: {
    label: '正常',
    class: 'user-enabled',
    color: '#52c41a',
    bgColor: '#f6ffed'
  },
  [USER_STATUS.DISABLED]: {
    label: '禁用',
    class: 'user-disabled',
    color: '#ff4d4f',
    bgColor: '#fff1f0'
  }
}

export const USER_STATUS_OPTIONS = Object.entries(USER_STATUS_MAP).map(([key, value]) => ({
  value: key,
  label: value.label,
  color: value.color
}))

// ==================== 审批状态（对齐后端） ====================
export const APPROVAL_STATUS = {
  DRAFT: 'DRAFT',
  APPROVING: 'APPROVING',
  APPROVED: 'APPROVED',
  REJECTED: 'REJECTED',
  WITHDRAWN: 'WITHDRAWN'
}

export const APPROVAL_STATUS_MAP = {
  [APPROVAL_STATUS.DRAFT]: {
    label: '草稿',
    class: 'approval-draft',
    color: '#909399',
    bgColor: '#f5f5f5'
  },
  [APPROVAL_STATUS.APPROVING]: {
    label: '审批中',
    class: 'approval-approving',
    color: '#1890ff',
    bgColor: '#e6f7ff'
  },
  [APPROVAL_STATUS.APPROVED]: {
    label: '已通过',
    class: 'approval-approved',
    color: '#52c41a',
    bgColor: '#f6ffed'
  },
  [APPROVAL_STATUS.REJECTED]: {
    label: '已驳回',
    class: 'approval-rejected',
    color: '#ff4d4f',
    bgColor: '#fff1f0'
  },
  [APPROVAL_STATUS.WITHDRAWN]: {
    label: '已撤回',
    class: 'approval-withdrawn',
    color: '#909399',
    bgColor: '#f5f5f5'
  }
}
