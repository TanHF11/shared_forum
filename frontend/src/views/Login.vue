<template>
  <div class="auth-page">
    <el-card class="auth-card" shadow="always">
      <h2>登录资源共享论坛</h2>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
        <el-form-item label="用户名或学号" prop="account">
          <el-input v-model="form.account" placeholder="请输入用户名或10位学号" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" />
        </el-form-item>
        <el-button type="primary" :loading="loading" style="width: 100%" @click="submit">
          登录
        </el-button>
      </el-form>
      <div class="auth-links">
        <router-link to="/register">没有账号？去注册</router-link>
        <el-button text type="primary" @click="resetVisible = true">忘记密码</el-button>
      </div>
    </el-card>

    <el-dialog v-model="resetVisible" title="提交密码重置申请" width="420px">
      <el-form :model="resetForm" label-width="80px">
        <el-form-item label="学号"><el-input v-model="resetForm.studentNo" /></el-form-item>
        <el-form-item label="用户名"><el-input v-model="resetForm.username" /></el-form-item>
        <el-form-item label="联系方式"><el-input v-model="resetForm.contact" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="resetForm.reason" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReset">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login, createPasswordResetRequest } from '@/api/auth'
import { setAuth } from '@/stores/auth'

const router = useRouter()
const route = useRoute()
const formRef = ref()
const loading = ref(false)
const resetVisible = ref(false)
const form = reactive({ account: '', password: '' })
const resetForm = reactive({ studentNo: '', username: '', contact: '', reason: '' })
const rules = {
  account: [{ required: true, message: '请输入用户名或学号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    const data = await login(form)
    setAuth(data.token, data.user)
    ElMessage.success('登录成功')
    router.replace(route.query.redirect || (data.user.role === 1 ? '/admin' : '/'))
  } finally {
    loading.value = false
  }
}

async function submitReset() {
  if (!resetForm.studentNo || !resetForm.username) {
    ElMessage.warning('请填写学号和用户名')
    return
  }
  await createPasswordResetRequest(resetForm)
  ElMessage.success('申请已提交，请联系管理员处理')
  resetVisible.value = false
}
</script>

<style scoped>
.auth-page { min-height: 60vh; display: flex; align-items: center; justify-content: center; }
.auth-card { width: 420px; }
.auth-card h2 { margin: 0 0 20px; text-align: center; }
.auth-links { margin-top: 16px; display: flex; justify-content: space-between; align-items: center; font-size: 13px; }
</style>
