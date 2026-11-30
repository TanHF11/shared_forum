import request from '@/utils/request'

export function listPosts(params) {
  return request.get('/posts', { params })
}

export function getPost(id) {
  return request.get(`/posts/${id}`)
}

export function createPost(data) {
  return request.post('/posts', data)
}

export function updatePost(id, data) {
  return request.put(`/posts/${id}`, data)
}

export function deletePost(id) {
  return request.delete(`/posts/${id}`)
}

export function adminListPosts(params) {
  return request.get('/admin/posts', { params })
}

export function adminGetPost(id) {
  return request.get(`/admin/posts/${id}`)
}

export function adminAuditPost(id, data) {
  return request.put(`/admin/posts/${id}/audit`, data)
}

export function adminPostTop(id, value) {
  return request.put(`/admin/posts/${id}/top`, { value })
}

export function adminPostEssence(id, value) {
  return request.put(`/admin/posts/${id}/essence`, { value })
}

export function adminPostStatus(id, status) {
  return request.put(`/admin/posts/${id}/status`, { status })
}

export function adminDeletePost(id) {
  return request.delete(`/admin/posts/${id}`)
}

export function adminBatchAudit(data) {
  return request.put('/admin/posts/batch/audit', data)
}

export function adminBatchDelete(ids) {
  return request.delete('/admin/posts', { params: { ids: ids.join(',') } })
}
