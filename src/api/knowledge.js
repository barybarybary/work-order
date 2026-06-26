import service from './api'

// ==================== 知识库接口（前台） ====================

/** 获取知识库文章列表（支持分类筛选、关键词搜索） */
export function getKnowledgeArticles(params) {
  return service.get('/knowledge/articles', { params })
}

/** 获取文章详情 */
export function getKnowledgeDetail(id) {
  return service.get(`/knowledge/articles/${id}`)
}

/** 点赞/取消点赞文章 */
export function likeKnowledgeArticle(id, liked) {
  return service.post(`/knowledge/articles/${id}/like`, { liked })
}

// ==================== 知识库管理接口（管理员） ====================

/** 获取知识库文章管理列表 */
export function getKnowledgeList(params) {
  return service.get('/admin/knowledge', { params })
}

/** 新增知识库文章 */
export function createKnowledgeArticle(data) {
  return service.post('/admin/knowledge', data)
}

/** 编辑知识库文章 */
export function updateKnowledgeArticle(id, data) {
  return service.put(`/admin/knowledge/${id}`, data)
}

/** 删除知识库文章 */
export function deleteKnowledgeArticle(id) {
  return service.delete(`/admin/knowledge/${id}`)
}

// ==================== 知识库附件接口 ====================

/** 通用文件上传（返回 URL 路径字符串） */
export function uploadFile(file, dir = 'knowledge') {
  const formData = new FormData()
  formData.append('file', file)
  return service.post('/upload', formData, {
    params: { dir },
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/** 关联附件到知识库文章 */
export function attachToArticle(articleId, { fileUrl, fileName, fileSize }) {
  return service.post(`/admin/knowledge/${articleId}/attachments`, { fileUrl, fileName, fileSize })
}

/** 获取文章附件列表（公开） */
export function getArticleAttachments(articleId) {
  return service.get(`/knowledge/articles/${articleId}/attachments`)
}

/** 获取文章附件列表（管理端） */
export function getAdminArticleAttachments(articleId) {
  return service.get(`/admin/knowledge/${articleId}/attachments`)
}
