import service from './api'

// ==================== 用户端审批接口 ====================

/** 获取我的申请列表 */
export function getMyInstances(params) {
  return service.get('/approval/instances', { params })
}

/** 提交审批申请 */
export function submitInstance(data) {
  return service.post('/approval/instances', data)
}

/** 获取审批详情（含records） */
export function getInstanceDetail(id) {
  return service.get(`/approval/instances/${id}`)
}

/** 撤回审批 */
export function withdrawInstance(id) {
  return service.put(`/approval/instances/${id}/withdraw`)
}

/** 获取待我审批列表 */
export function getPendingList(params) {
  return service.get('/approval/pending', { params })
}

/** 获取我已处理列表 */
export function getProcessed(params) {
  return service.get('/approval/processed', { params })
}

/** 同意审批 */
export function approveRecord(id, data) {
  return service.put(`/approval/records/${id}/approve`, data)
}

/** 驳回审批 */
export function rejectRecord(id, data) {
  return service.put(`/approval/records/${id}/reject`, data)
}

/** 获取可用模板列表（供业务模块选择） */
export function getAvailableTemplates() {
  return service.get('/approval/templates')
}

// ==================== 管理端模板接口 ====================

/** 获取模板列表 */
export function getTemplates(params) {
  return service.get('/admin/approval/templates', { params })
}

/** 新建模板 */
export function createTemplate(data) {
  return service.post('/admin/approval/templates', data)
}

/** 编辑模板 */
export function updateTemplate(id, data) {
  return service.put(`/admin/approval/templates/${id}`, data)
}

/** 删除模板 */
export function deleteTemplate(id) {
  return service.delete(`/admin/approval/templates/${id}`)
}

/** 获取模板详情（含nodes） */
export function getTemplateDetail(id) {
  return service.get(`/admin/approval/templates/${id}`)
}

/** 获取模板节点列表 */
export function getTemplateNodes(templateId) {
  return service.get(`/admin/approval/templates/${templateId}/nodes`)
}

/** 新增节点 */
export function createNode(templateId, data) {
  return service.post(`/admin/approval/templates/${templateId}/nodes`, data)
}

/** 编辑节点 */
export function updateNode(templateId, nodeId, data) {
  return service.put(`/admin/approval/templates/${templateId}/nodes/${nodeId}`, data)
}

/** 删除节点 */
export function deleteNode(templateId, nodeId) {
  return service.delete(`/admin/approval/templates/${templateId}/nodes/${nodeId}`)
}
