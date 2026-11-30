import request from '@/utils/request'

export function getDashboard() {
  return request.get('/admin/dashboard')
}

export function listUsers(params) {
  return request.get('/admin/users', { params })
}

export function getUser(id) {
  return request.get(`/admin/users/${id}`)
}

export function updateUserStatus(id, status) {
  return request.put(`/admin/users/${id}/status`, { status })
}

export function resetUserPassword(id) {
  return request.put(`/admin/users/${id}/password`)
}

export function updateUserRole(id, role) {
  return request.put(`/admin/users/${id}/role`, { role })
}

export function deleteUser(id) {
  return request.delete(`/admin/users/${id}`)
}

export function getSettings() {
  return request.get('/admin/settings')
}

export function updateSettings(data) {
  return request.put('/admin/settings', data)
}

export function listLogs(params) {
  return request.get('/admin/logs', { params })
}

export function listPasswordResetRequests(params) {
  return request.get('/admin/password-reset-requests', { params })
}

export function handlePasswordResetRequest(id, data) {
  return request.put(`/admin/password-reset-requests/${id}/handle`, data)
}

export function listReports(params) {
  return request.get('/admin/reports', { params })
}

export function getReport(id) {
  return request.get(`/admin/reports/${id}`)
}

export function handleReport(id, data) {
  return request.put(`/admin/reports/${id}/handle`, data)
}
