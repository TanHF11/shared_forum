import request from '@/utils/request'

export function getMyProfile() {
  return request.get('/users/me')
}

export function updateMyProfile(data) {
  return request.put('/users/me', data)
}

export function changePassword(data) {
  return request.put('/users/me/password', data)
}

export function uploadAvatar(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/users/me/avatar', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function getPublicProfile(id) {
  return request.get(`/users/${id}`)
}

export function getMyPosts(params) {
  return request.get('/users/me/posts', { params })
}

export function getMyFavorites(params) {
  return request.get('/users/me/favorites', { params })
}

export function getMyLikes(params) {
  return request.get('/users/me/likes', { params })
}

export function getMyComments(params) {
  return request.get('/users/me/comments', { params })
}

export function getMyReports(params) {
  return request.get('/users/me/reports', { params })
}

export function getMyDownloads(params) {
  return request.get('/users/me/downloads', { params })
}
