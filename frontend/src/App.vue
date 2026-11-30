<template>
  <div class="app-shell">
    <header class="app-header">
      <div class="brand" @click="$router.push('/')">资源共享论坛</div>
      <nav class="nav">
        <router-link to="/">首页</router-link>
        <router-link to="/resource">资源中心</router-link>
        <router-link to="/messages">留言板</router-link>
        <router-link v-if="auth.user?.role === 1" to="/admin">后台管理</router-link>
      </nav>
      <div class="actions">
        <template v-if="auth.user">
          <el-dropdown @command="handleCommand">
            <span class="user-trigger">{{ auth.user.nickname }}</span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="center">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <template v-else>
          <el-button text @click="$router.push('/login')">登录</el-button>
          <el-button type="primary" @click="$router.push('/register')">注册</el-button>
        </template>
      </div>
    </header>

    <main class="app-main">
      <router-view />
    </main>

    <footer class="app-footer">资源共享论坛 · Spring Boot 3 + Vue 3</footer>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import auth, { logout } from '@/stores/auth'
import request from '@/utils/request'

const router = useRouter()

async function handleCommand(command) {
  if (command === 'center') {
    router.push('/user')
    return
  }
  if (command === 'logout') {
    try {
      await request.post('/auth/logout')
    } catch {
      // 无状态 JWT，退出接口失败也不影响本地清理。
    }
    logout()
    ElMessage.success('已退出登录')
    router.push('/')
  }
}
</script>

<style>
* { box-sizing: border-box; }
body { margin: 0; background: #f5f7fa; color: #303133; font-family: system-ui, -apple-system, 'Segoe UI', sans-serif; }
a { text-decoration: none; color: inherit; }
.app-shell { min-height: 100vh; display: flex; flex-direction: column; }
.app-header { height: 60px; padding: 0 32px; background: #fff; border-bottom: 1px solid #ebeef5; display: flex; align-items: center; gap: 32px; position: sticky; top: 0; z-index: 20; }
.brand { font-size: 18px; font-weight: 700; color: #409eff; cursor: pointer; }
.nav { display: flex; gap: 20px; flex: 1; }
.nav a { color: #606266; padding: 6px 0; }
.nav a.router-link-active { color: #409eff; font-weight: 600; }
.actions { display: flex; align-items: center; gap: 8px; }
.user-trigger { cursor: pointer; color: #303133; }
.app-main { flex: 1; width: 100%; max-width: 1280px; margin: 24px auto; padding: 0 24px; }
.app-footer { text-align: center; color: #909399; font-size: 13px; padding: 24px 0; }
</style>
