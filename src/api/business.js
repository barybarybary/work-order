import service from './api'

// ==================== 请假（3个） ====================
export function submitLeaveRequest(data) { return service.post('/leave/requests', data) }
export function getLeaveRequests(params) { return service.get('/leave/requests', { params }) }
export function getLeaveDetail(id) { return service.get(`/leave/requests/${id}`) }

// ==================== 报销（3个） ====================
export function submitExpenseReport(data) { return service.post('/expense/reports', data) }
export function getExpenseReports(params) { return service.get('/expense/reports', { params }) }
export function getExpenseDetail(id) { return service.get(`/expense/reports/${id}`) }

// ==================== 出差（3个） ====================
export function submitTravelRequest(data) { return service.post('/travel/requests', data) }
export function getTravelRequests(params) { return service.get('/travel/requests', { params }) }
export function getTravelDetail(id) { return service.get(`/travel/requests/${id}`) }

// ==================== 加班（3个） ====================
export function submitOvertimeRequest(data) { return service.post('/overtime/requests', data) }
export function getOvertimeRequests(params) { return service.get('/overtime/requests', { params }) }
export function getOvertimeDetail(id) { return service.get(`/overtime/requests/${id}`) }

// ==================== 采购（3个） ====================
export function submitPurchaseRequest(data) { return service.post('/purchase/requests', data) }
export function getPurchaseRequests(params) { return service.get('/purchase/requests', { params }) }
export function getPurchaseDetail(id) { return service.get(`/purchase/requests/${id}`) }

// ==================== 用章（3个） ====================
export function submitSealRequest(data) { return service.post('/seal/requests', data) }
export function getSealRequests(params) { return service.get('/seal/requests', { params }) }
export function getSealDetail(id) { return service.get(`/seal/requests/${id}`) }

// ==================== 合同（4个） ====================
export function submitContractRequest(data) { return service.post('/contract/requests', data) }
export function getContractRequests(params) { return service.get('/contract/requests', { params }) }
export function getAllContractRequests(params) { return service.get('/contract/requests/all', { params }) }
export function getContractDetail(id) { return service.get(`/contract/requests/${id}`) }

// ==================== 公告（5个） ====================
export function getPublishedAnnouncements(params) { return service.get('/announcements/published', { params }) }
export function getMyAnnouncements(params) { return service.get('/announcements/mine', { params }) }
export function getAnnouncementDetail(id) { return service.get(`/announcements/${id}`) }
export function createAnnouncement(data) { return service.post('/announcements', data) }
export function updateAnnouncement(id, data) { return service.put(`/announcements/${id}`, data) }
export function submitAnnouncement(id, templateId) { return service.put(`/announcements/${id}/submit`, null, { params: { templateId } }) }
export function publishAnnouncement(id) { return service.put(`/announcements/${id}/publish`) }
export function archiveAnnouncement(id) { return service.put(`/announcements/${id}/archive`) }
