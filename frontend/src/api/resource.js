import request from '@/utils/request'

// 假设 @/utils/request 的 baseURL 已配置为 /api；
// 如果你的 request.js 没有配置 baseURL，请把这里改成 '/api/resource'。
const RESOURCE_BASE = '/resource'

/**
 * 分类暂时使用静态数据，后续可替换为分类接口。
 */
export const RESOURCE_CATEGORIES = [
  { value: 1, label: '课程资料' },
  { value: 2, label: '编程开发' },
  { value: 3, label: '考研考证' },
  { value: 4, label: '校园生活' }
]

export const RESOURCE_ALLOWED_EXTENSIONS = [
  'pdf', 'doc', 'docx', 'ppt', 'pptx', 'xls', 'xlsx',
  'zip', 'rar', '7z', 'txt', 'md',
  'jpg', 'jpeg', 'png', 'gif', 'webp'
]

export const RESOURCE_ACCEPT = RESOURCE_ALLOWED_EXTENSIONS
  .map((extension) => `.${extension}`)
  .join(',')

export const RESOURCE_MAX_SIZE = 20 * 1024 * 1024

const FILE_BASE_URL = (import.meta.env.VITE_FILE_BASE_URL || '').replace(/\/+$/, '')

/**
 * 后端返回的是 /uploads/... 相对路径，开发环境可通过 VITE_FILE_BASE_URL
 * 指向 http://localhost:8080，或由 Vite 代理 /uploads。
 */
export function resolveResourceFileUrl(url) {
  if (!url) return ''
  if (/^https?:\/\//i.test(url)) return url
  return `${FILE_BASE_URL}${url.startsWith('/') ? '' : '/'}${url}`
}

/**
 * 兼容 request.js 返回完整 Result、data 或 AxiosResponse 三种情况。
 */
function unwrap(response) {
  let payload = response

  if (
    payload &&
    typeof payload === 'object' &&
    'status' in payload &&
    'config' in payload &&
    'data' in payload
  ) {
    payload = payload.data
  }

  if (payload && typeof payload === 'object' && 'code' in payload && 'data' in payload) {
    if (payload.code !== 200) {
      throw new Error(payload.message || '请求失败')
    }
    return payload.data
  }

  return payload
}

export async function fetchResourcePage(params) {
  return unwrap(await request.get(`${RESOURCE_BASE}/page`, { params }))
}

export async function publishResource(data) {
  return unwrap(await request.post(`${RESOURCE_BASE}/publish`, data))
}

export async function uploadResourceFile(file) {
  const formData = new FormData()
  formData.append('file', file)
  return unwrap(await request.post(`${RESOURCE_BASE}/upload`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  }))
}

export async function adminFetchResourcePage(params) {
  return unwrap(await request.get('/admin/resources', { params }))
}

export async function adminAuditResource(id, status) {
  return unwrap(await request.put(`/admin/resources/${id}/audit`, { status }))
}
