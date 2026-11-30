import request from '@/utils/request'

export function likePost(id) {
  return request.post(`/posts/${id}/like`)
}

export function unlikePost(id) {
  return request.delete(`/posts/${id}/like`)
}

export function favoritePost(id) {
  return request.post(`/posts/${id}/favorite`)
}

export function unfavoritePost(id) {
  return request.delete(`/posts/${id}/favorite`)
}

export function createReport(data) {
  return request.post('/reports', data)
}
