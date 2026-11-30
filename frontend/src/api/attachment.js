import request from '@/utils/request'

export function uploadAttachment(postId, file) {
  const form = new FormData()
  form.append('file', file)
  return request.post(`/posts/${postId}/attachments`, form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function deleteAttachment(id) {
  return request.delete(`/attachments/${id}`)
}

export function adminListAttachments(params) {
  return request.get('/admin/attachments', { params })
}

export function adminDeleteAttachment(id) {
  return request.delete(`/admin/attachments/${id}`)
}

export function adminCleanupAttachments() {
  return request.post('/admin/attachments/cleanup')
}

export async function downloadAttachment(id) {
  const token = localStorage.getItem('token')
  const response = await fetch(`/api/attachments/${id}/download`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {}
  })
  if (!response.ok) {
    throw new Error('下载失败')
  }
  const disposition = response.headers.get('content-disposition') || ''
  const match = disposition.match(/filename\*=UTF-8''([^;]+)/i)
  const filename = match ? decodeURIComponent(match[1]) : `attachment-${id}`
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.click()
  URL.revokeObjectURL(url)
}

export async function previewAttachment(id) {
  const token = localStorage.getItem('token')
  const response = await fetch(`/api/attachments/${id}/preview`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {}
  })
  if (!response.ok) {
    throw new Error('预览失败')
  }
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  window.open(url, '_blank')
  setTimeout(() => URL.revokeObjectURL(url), 60000)
}
