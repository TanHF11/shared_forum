import request from '@/utils/request'

export function listBoards() {
  return request.get('/boards')
}

export function getBoard(id) {
  return request.get(`/boards/${id}`)
}

export function adminListBoards() {
  return request.get('/admin/boards')
}

export function adminCreateBoard(data) {
  return request.post('/admin/boards', data)
}

export function adminUpdateBoard(id, data) {
  return request.put(`/admin/boards/${id}`, data)
}

export function adminBoardStatus(id, status) {
  return request.put(`/admin/boards/${id}/status`, { status })
}

export function adminDeleteBoard(id) {
  return request.delete(`/admin/boards/${id}`)
}
