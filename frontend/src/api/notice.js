import request from '@/utils/request'

export function listNotices(params) {
  return request.get('/notices', { params })
}

export function unreadNoticeCount() {
  return request.get('/notices/unread-count')
}

export function readNotice(id) {
  return request.put(`/notices/${id}/read`)
}

export function readAllNotices() {
  return request.put('/notices/read-all')
}
