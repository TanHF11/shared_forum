<template>
  <!-- 后台布局：左侧导航 + 顶部栏 + 内容区 -->
  <div v-if="isAdminRoute" class="admin-shell">
    <aside class="admin-sidebar">
      <div class="admin-brand">
        <div class="brand-logo">SF</div>
        <div>
          <div class="brand-name">资源共享论坛</div>
          <div class="brand-sub">Admin Console</div>
        </div>
      </div>

      <nav class="admin-menu">
        <router-link
          v-for="item in adminMenus"
          :key="item.tab"
          :to="{ path: '/admin', query: { tab: item.tab } }"
          :class="{ active: activeAdminTab === item.tab }"
        >
          <span class="menu-dot"></span>
          {{ item.label }}
        </router-link>
      </nav>

      <div class="admin-sidebar-footer">
        <router-link to="/" class="back-link">← 返回前台</router-link>
      </div>
    </aside>

    <div class="admin-main">
      <header class="admin-topbar">
        <div>
          <div class="admin-kicker">Campus Resource Hub</div>
          <h1 class="admin-title">{{ currentAdminLabel }}</h1>
        </div>
        <div class="site-actions">
          <template v-if="auth.user">
            <el-dropdown @command="handleCommand">
              <span class="user-trigger">
                <el-avatar :size="28" :src="auth.user.avatar || undefined">
                  {{ auth.user.nickname?.slice(0, 1) }}
                </el-avatar>
                {{ auth.user.nickname }}
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="center">个人中心</el-dropdown-item>
                  <el-dropdown-item command="logout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </div>
      </header>

      <main class="admin-content">
        <router-view />
      </main>
    </div>
  </div>

  <!-- 前台布局：顶部导航 + 内容区 + 页脚 -->
  <div v-else class="site-shell">
    <header class="site-header">
      <div class="site-header-inner">
        <router-link to="/" class="brand-box">
          <div class="brand-logo">SF</div>
          <div>
            <div class="brand-name">资源共享论坛</div>
            <div class="brand-sub">Campus Resource Hub</div>
          </div>
        </router-link>

        <nav class="site-nav">
          <router-link to="/">首页</router-link>
          <router-link to="/resource">资源中心</router-link>
          <router-link to="/messages">留言板</router-link>
          <router-link v-if="auth.user?.role === 1" to="/admin?tab=dashboard">后台管理</router-link>
        </nav>

        <div class="site-actions">
          <template v-if="auth.user">
            <el-dropdown @command="handleCommand">
              <span class="user-trigger">
                <el-avatar :size="28" :src="auth.user.avatar || undefined">
                  {{ auth.user.nickname?.slice(0, 1) }}
                </el-avatar>
                {{ auth.user.nickname }}
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="center">个人中心</el-dropdown-item>
                  <el-dropdown-item command="logout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text @click="router.push('/login')">登录</el-button>
            <el-button type="primary" @click="router.push('/register')">注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="site-main">
      <router-view />
    </main>

    <footer class="site-footer">
      资源共享论坛 · Spring Boot 3 + Vue 3 · 校园资料共享与交流
    </footer>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import auth, { logout } from '@/stores/auth'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()

const adminMenus = [
  { tab: 'dashboard', label: '数据概览' },
  { tab: 'users', label: '用户管理' },
  { tab: 'posts', label: '帖子管理' },
  { tab: 'resources', label: '资源审核' },
  { tab: 'boards', label: '板块管理' },
  { tab: 'reports', label: '举报处理' },
  { tab: 'comments', label: '回帖管理' },
  { tab: 'attachments', label: '附件管理' },
  { tab: 'messages', label: '留言管理' },
  { tab: 'announcements', label: '公告管理' },
  { tab: 'settings', label: '参数设置' },
  { tab: 'logs', label: '操作日志' },
  { tab: 'resets', label: '密码申请' }
]

const isAdminRoute = computed(() => route.path.startsWith('/admin'))
const activeAdminTab = computed(() =>
  typeof route.query.tab === 'string' && route.query.tab ? route.query.tab : 'dashboard'
)
const currentAdminLabel = computed(
  () => adminMenus.find((item) => item.tab === activeAdminTab.value)?.label || '管理后台'
)

async function handleCommand(command) {
  if (command === 'center') {
    router.push('/user')
    return
  }
  if (command === 'logout') {
    try {
      await request.post('/auth/logout')
    } catch {
      // JWT 无状态，退出接口失败也继续清理本地状态。
    }
    logout()
    ElMessage.success('已退出登录')
    router.push('/')
  }
}
</script>
