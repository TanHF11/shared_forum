<template>
  <div class="message-page">
    <el-card shadow="never">
      <template #header>
        <div class="header">
          <b>留言板</b>
          <span class="tip">可以直接给管理员留言，管理员回复会展示在留言下方</span>
        </div>
      </template>

      <div v-if="auth.token" class="message-form">
        <el-input v-model="content" type="textarea" :rows="3" maxlength="1000" show-word-limit
                  placeholder="请输入留言内容" />
        <el-button type="primary" :loading="submitting" @click="submit">发布留言</el-button>
      </div>
      <el-alert v-else type="info" :closable="false" title="登录后可以发布留言" />

      <div class="messages">
        <div v-for="message in messages" :key="message.id" class="message-item">
          <div class="message-head">
            <b>{{ message.user?.nickname || '未知' }}</b>
            <span class="time">{{ formatTime(message.createdAt) }}</span>
          </div>
          <div class="message-content">{{ message.content }}</div>
          <div class="message-actions">
            <el-button v-if="auth.user?.role === 1" text type="primary" size="small"
                       @click="reply(message)">管理员回复</el-button>
            <el-button v-if="canDelete(message)" text type="danger" size="small"
                       @click="remove(message.id)">删除</el-button>
          </div>
          <div v-for="item in message.replies" :key="item.id" class="reply-item">
            <div class="message-head">
              <el-tag size="small" type="success">管理员回复</el-tag>
              <span class="time">{{ formatTime(item.createdAt) }}</span>
            </div>
            <div class="message-content">{{ item.content }}</div>
          </div>
        </div>
        <el-empty v-if="!messages.length" description="还没有留言" />
      </div>

      <el-pagination v-model:current-page="page" :page-size="10" :total="total"
                     layout="prev, pager, next" background class="pagination"
                     @current-change="loadMessages" />
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listMessages, createMessage, deleteMessage, adminReplyMessage } from '@/api/message'
import auth from '@/stores/auth'

const router = useRouter()
const messages = ref([])
const page = ref(1)
const total = ref(0)
const content = ref('')
const submitting = ref(false)

async function loadMessages() {
  const data = await listMessages({ page: page.value, size: 10 })
  messages.value = data.records || []
  total.value = Number(data.total || 0)
}

async function submit() {
  if (!auth.token) {
    router.push({ path: '/login', query: { redirect: '/messages' } })
    return
  }
  if (!content.value.trim()) {
    ElMessage.warning('请输入留言内容')
    return
  }
  submitting.value = true
  try {
    await createMessage({ content: content.value.trim() })
    content.value = ''
    ElMessage.success('留言成功')
    await loadMessages()
  } finally {
    submitting.value = false
  }
}

async function reply(message) {
  const { value } = await ElMessageBox.prompt('请输入回复内容', `回复 ${message.user?.nickname || ''}`, {
    inputType: 'textarea',
    inputValidator: (v) => !!v || '回复内容不能为空'
  })
  await adminReplyMessage(message.id, value)
  ElMessage.success('回复成功')
  await loadMessages()
}

async function remove(id) {
  await ElMessageBox.confirm('确定删除这条留言吗？', '提示', { type: 'warning' })
  await deleteMessage(id)
  ElMessage.success('已删除')
  await loadMessages()
}

function canDelete(message) {
  return auth.user && (auth.user.role === 1 || auth.user.id === message.user?.id)
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : ''
}

onMounted(loadMessages)
</script>

<style scoped>
.message-page { max-width: 860px; margin: 0 auto; }
.header { display: flex; justify-content: space-between; gap: 16px; align-items: center; }
.tip { color: #909399; font-size: 13px; }
.message-form { display: flex; flex-direction: column; gap: 10px; align-items: flex-end; margin-bottom: 20px; }
.messages { display: flex; flex-direction: column; gap: 16px; }
.message-item { border-bottom: 1px solid #f2f3f5; padding-bottom: 14px; }
.message-head { display: flex; align-items: center; gap: 10px; }
.time { margin-left: auto; color: #c0c4cc; font-size: 12px; }
.message-content { margin: 8px 0; line-height: 1.7; white-space: pre-wrap; }
.message-actions { display: flex; gap: 4px; }
.reply-item { margin: 12px 0 0 28px; padding: 10px 12px; background: #f0f9eb; border-radius: 6px; }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
