import request from '@/utils/request'

export function listAnnouncements() {
  return request.get('/announcements')
}

export function adminListAnnouncements() {
  return request.get('/admin/announcements')
}

export function adminCreateAnnouncement(data) {
  return request.post('/admin/announcements', data)
}

export function adminUpdateAnnouncement(id, data) {
  return request.put(`/admin/announcements/${id}`, data)
}

export function adminDeleteAnnouncement(id) {
  return request.delete(`/admin/announcements/${id}`)
}
