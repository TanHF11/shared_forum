import { reactive } from 'vue'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem('user') || 'null')
  } catch {
    return null
  }
}

const auth = reactive({
  token: localStorage.getItem('token') || '',
  user: readUser()
})

export function setAuth(token, user) {
  auth.token = token
  auth.user = user
  localStorage.setItem('token', token)
  localStorage.setItem('user', JSON.stringify(user || null))
}

export function updateUser(user) {
  auth.user = user
  localStorage.setItem('user', JSON.stringify(user || null))
}

export function logout() {
  auth.token = ''
  auth.user = null
  localStorage.removeItem('token')
  localStorage.removeItem('user')
}

export function isAdmin() {
  return auth.user?.role === 1
}

export default auth
