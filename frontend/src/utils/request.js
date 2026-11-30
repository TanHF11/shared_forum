import axios from 'axios'
import { ElMessage } from 'element-plus'

const configuredBase = import.meta.env.VITE_API_BASE_URL
// 其他电脑访问时不能使用 localhost/127.0.0.1 作为后端地址；
// 未配置或配置为本机地址时，统一走相对路径，由 Vite 代理转发。
const baseURL = configuredBase && !/localhost|127\.0\.0\.1/.test(configuredBase)
  ? configuredBase
  : '/api'

const request = axios.create({
  baseURL,
  timeout: 20000
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') {
      return response.data
    }
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 200) {
        return body.data
      }
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message || error.message || '网络异常'
    if (status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      if (!error.config?.url?.includes('/auth/login')) {
        ElMessage.error('登录已失效，请重新登录')
        window.location.href = '/login'
      } else {
        ElMessage.error(message)
      }
    } else {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

export default request
