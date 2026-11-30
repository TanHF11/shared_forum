import request from '@/utils/request'

export function listComments(postId, params) {
  return request.get(`/posts/${postId}/comments`, { params })
}

export function createComment(postId, data) {
  return request.post(`/posts/${postId}/comments`, data)
}

export function updateComment(id, content) {
  return request.put(`/comments/${id}`, { content })
}

export function deleteComment(id) {
  return request.delete(`/comments/${id}`)
}

export function adminListComments(params) {
  return request.get('/admin/comments', { params })
}

export function adminDeleteComment(id) {
  return request.delete(`/admin/comments/${id}`)
}

export function adminRestoreComment(id) {
  return request.put(`/admin/comments/${id}/restore`)
}
