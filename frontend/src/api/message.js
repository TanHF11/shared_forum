import request from '@/utils/request'

export function listMessages(params) {
  return request.get('/messages', { params })
}

export function createMessage(data) {
  return request.post('/messages', data)
}

export function deleteMessage(id) {
  return request.delete(`/messages/${id}`)
}

export function adminListMessages(params) {
  return request.get('/admin/messages', { params })
}

export function adminReplyMessage(id, content) {
  return request.post(`/admin/messages/${id}/reply`, { content })
}

export function adminDeleteMessage(id) {
  return request.delete(`/admin/messages/${id}`)
}
