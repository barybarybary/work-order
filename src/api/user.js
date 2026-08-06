import service from './api'

/** 获取图形验证码 */
export function getCaptcha() {
  return service.get('/user/captcha')
}

export function login(data) {
  return service.post('/user/login', data)
}

export function logout() {
  return service.post('/user/logout')
}

export function getCurrentUser() {
  return service.get('/user/me')
}

/** 修改个人信息（手机/邮箱/部门/头像） */
export function updateCurrentUser(data) {
  return service.put('/user/me', data)
}

/** 查询所有启用的工程师列表（提交工单选处理人） */
export function getEngineers() {
  return service.get('/user/engineers')
}

export function changePassword(data) {
  return service.put('/user/change-password', data)
}

/** 获取指定用户详情 */
export function getUserById(id) {
  return service.get(`/user/${id}`)
}

/** 获取当前用户可用的工单类型列表 */
export function getMyWorkOrderTypes() {
  return service.get('/user/work-order-types')
}

// ========== 管理员用户管理接口 ==========

/** 获取用户列表（分页 + 筛选） */
export function getUserList(params) {
  return service.get('/admin/users', { params })
}

/** 创建用户 */
export function createUser(data) {
  return service.post('/admin/user/create', data)
}

/** 编辑用户信息 */
export function updateUser(id, data) {
  return service.put(`/admin/user/${id}`, data)
}

/** 删除用户 */
export function deleteUser(id) {
  return service.delete(`/admin/user/${id}`)
}

/** 切换用户启用/禁用状态 */
export function toggleUserStatus(id) {
  return service.put(`/admin/user/${id}/toggle-status`)
}

/** 重置用户密码 */
export function resetUserPassword(userId, newPassword) {
  return service.put('/admin/user/reset-password', { userId, newPassword })
}
