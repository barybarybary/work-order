import service from './api'

/**
 * 通用单文件上传
 * POST /api/upload?dir={dir}  (form-data: file)
 * 返回文件路径字符串，如 "/uploads/order/2026/06/xxx.pdf"
 */
export function uploadFile(file, dir = 'order') {
  const formData = new FormData()
  formData.append('file', file)
  return service.post('/upload', formData, {
    params: { dir },
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/**
 * 批量文件上传
 * POST /api/upload/batch?dir=common  (form-data: files 字段可传多个)
 * 返回 ["/uploads/common/2026/06/xxx.jpg", ...]
 */
export function uploadBatch(files, dir = 'common') {
  const formData = new FormData()
  files.forEach(file => formData.append('files', file))
  return service.post('/upload/batch', formData, {
    params: { dir },
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/**
 * 删除已上传的文件
 * DELETE /api/upload
 * Body: { url: "/uploads/avatar/2026/06/xxx.jpg" }
 */
export function deleteUploadedFile(url) {
  return service.delete('/upload', { data: { url } })
}

/**
 * 第二步：关联附件到工单
 * POST /api/work-orders/{id}/attachments
 * Body: { "fileUrl": "...", "fileName": "...", "fileSize": 102400 }
 */
export function addWorkOrderAttachment(workOrderId, { fileUrl, fileName, fileSize }) {
  return service.post(`/work-orders/${workOrderId}/attachments`, { fileUrl, fileName, fileSize })
}

/**
 * 获取工单附件列表（工单详情接口已返回 attachments 字段，此接口备用）
 */
export function getWorkOrderAttachments(workOrderId) {
  return service.get(`/work-orders/${workOrderId}/attachments`)
}

/**
 * 删除工单附件
 * DELETE /api/work-orders/{workOrderId}/attachments/{attachmentId}
 */
export function deleteWorkOrderAttachment(workOrderId, attachmentId) {
  return service.delete(`/work-orders/${workOrderId}/attachments/${attachmentId}`)
}
