import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/', name: 'Home', component: () => import('@/views/Home.vue') },
  { path: '/login', name: 'Login', component: () => import('@/views/Login.vue') },
  { path: '/register', name: 'Register', component: () => import('@/views/Register.vue') },
  { path: '/post/create', name: 'PostCreate', component: () => import('@/views/PostEditor.vue'), meta: { requiresAuth: true } },
  { path: '/post/:id', name: 'PostDetail', component: () => import('@/views/PostDetail.vue') },
  { path: '/post/:id/edit', name: 'PostEdit', component: () => import('@/views/PostEditor.vue'), meta: { requiresAuth: true } },
  { path: '/user', name: 'UserCenter', component: () => import('@/views/UserCenter.vue'), meta: { requiresAuth: true } },
  { path: '/messages', name: 'MessageBoard', component: () => import('@/views/MessageBoard.vue') },
  { path: '/resource', name: 'ResourceList', component: () => import('@/views/resource/ResourceList.vue') },
  { path: '/resource/publish', name: 'ResourcePublish', component: () => import('@/views/resource/ResourcePublish.vue'), meta: { requiresAuth: true } },
  { path: '/admin', name: 'AdminPanel', component: () => import('@/views/admin/AdminPanel.vue'), meta: { requiresAuth: true, admin: true } },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  const user = (() => {
    try {
      return JSON.parse(localStorage.getItem('user') || 'null')
    } catch {
      return null
    }
  })()

  if (to.meta.requiresAuth && !token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.admin && user?.role !== 1) {
    return { path: '/' }
  }
  return true
})

export default router
