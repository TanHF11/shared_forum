<template>
  <div v-loading="loading" class="detail-page">
    <el-card v-if="post" shadow="never">
      <div class="post-header">
        <div>
          <h1>{{ post.title }}</h1>
          <div class="meta">
            <el-tag size="small">{{ post.boardName }}</el-tag>
            <el-tag size="small" :type="statusType(post.status)">{{ post.statusText }}</el-tag>
            <span>作者：{{ post.author?.nickname || '未知' }}</span>
            <span>{{ formatTime(post.createdAt) }}</span>
            <span>浏览 {{ post.viewCount }}</span>
          </div>
        </div>
        <div v-if="canManage" class="manage">
          <el-button size="small" @click="$router.push(`/post/${post.id}/edit`)">编辑</el-button>
          <el-button size="small" type="danger" @click="removePost">删除</el-button>
        </div>
      </div>

      <el-alert v-if="isAuthor && post.status === 0" class="audit-tip" type="warning" :closable="false" show-icon
                title="帖子正在等待管理员审核，审核通过后会公开展示。" />
      <el-alert v-if="isAuthor && post.status === 3" class="audit-tip" type="error" :closable="false" show-icon
                title="帖子已下架。如因违规下架，审核信用已清零，后续发帖需要重新审核。" />

      <div v-if="post.status === 0 && auth.user?.role === 1" class="audit-bar">
        <span>该帖子待审核：</span>
        <el-button type="success" size="small" @click="audit('APPROVE')">通过</el-button>
        <el-button type="danger" size="small" @click="auditReject">驳回</el-button>
      </div>

      <div class="tags" v-if="post.tags?.length">
        <el-tag v-for="tag in post.tags" :key="tag" type="info" size="small">{{ tag }}</el-tag>
      </div>

      <pre class="content">{{ post.content }}</pre>

      <div class="attachments" v-if="post.attachments?.length">
        <h3>附件</h3>
        <div v-for="file in post.attachments" :key="file.id" class="attachment-row">
          <span class="file-name">{{ file.originalName }}</span>
          <span class="file-size">{{ formatSize(file.fileSize) }}</span>
          <el-button v-if="file.previewable" text type="primary" @click="preview(file.id)">预览</el-button>
          <el-button text type="primary" @click="download(file.id)">下载</el-button>
          <el-button v-if="canManage" text type="danger" @click="removeAttachment(file.id)">删除</el-button>
        </div>
      </div>

      <div v-if="canManage" class="upload-row">
        <el-upload action="#" :show-file-list="false" :http-request="uploadFile" :limit="5">
          <el-button type="primary" plain style="color: #ffffff;">上传附件</el-button>
        </el-upload>
        <span class="tip">单文件 ≤ 20MB，单帖最多 5 个</span>
      </div>

      <div class="actions">
        <el-button :type="post.liked ? 'primary' : 'default'" @click="toggleLike">
          点赞 {{ post.likeCount || 0 }}
        </el-button>
        <el-button :type="post.favorited ? 'warning' : 'default'" @click="toggleFavorite">
          收藏 {{ post.favoriteCount || 0 }}
        </el-button>
        <el-button @click="reportVisible = true">举报</el-button>
        <el-button @click="copyLink">复制链接</el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="comment-card">
      <template #header>
        <div class="comment-header">
          <b>回帖 {{ post?.commentCount || 0 }}</b>
          <span v-if="replyTo" class="reply-tip">
            回复 @{{ replyTo.nickname }}
            <el-button text type="danger" size="small" @click="cancelReply">取消</el-button>
          </span>
        </div>
      </template>

      <div v-if="auth.token" class="comment-form">
        <el-input v-model="commentContent" type="textarea" :rows="3" maxlength="2000" show-word-limit
                  :placeholder="replyTo ? `回复 @${replyTo.nickname}` : '写下你的回帖'" />
        <el-button type="primary" :loading="submitting" @click="submitComment">发布回帖</el-button>
      </div>
      <el-alert v-else type="info" :closable="false" title="登录后可以回帖、点赞和收藏" />

      <div class="comments">
        <div v-for="comment in comments" :key="comment.id" class="comment-item">
          <div class="comment-main">
            <div class="comment-author">
              <b>{{ comment.user?.nickname || '未知' }}</b>
              <span v-if="comment.floorNo" class="floor">#{{ comment.floorNo }}</span>
              <span class="time">{{ formatTime(comment.createdAt) }}</span>
            </div>
            <div class="comment-content">{{ comment.content }}</div>
            <div class="comment-actions">
              <el-button text type="primary" size="small" @click="startReply(comment)">回复</el-button>
              <el-button v-if="canDeleteComment(comment)" text type="danger" size="small"
                         @click="removeComment(comment.id)">删除</el-button>
              <el-button text size="small" @click="reportComment(comment)">举报</el-button>
            </div>
          </div>
          <div v-for="child in comment.children" :key="child.id" class="comment-child">
            <div class="comment-author">
              <b>{{ child.user?.nickname || '未知' }}</b>
              <span v-if="child.replyToUser"> 回复 @{{ child.replyToUser.nickname }}</span>
              <span class="time">{{ formatTime(child.createdAt) }}</span>
            </div>
            <div class="comment-content">{{ child.content }}</div>
            <div class="comment-actions">
              <el-button text type="primary" size="small" @click="startReply(child)">回复</el-button>
              <el-button v-if="canDeleteComment(child)" text type="danger" size="small"
                         @click="removeComment(child.id)">删除</el-button>
            </div>
          </div>
        </div>
        <el-empty v-if="!comments.length" description="还没有回帖" />
      </div>

      <el-pagination
        v-model:current-page="commentPage"
        :page-size="20"
        :total="commentTotal"
        layout="prev, pager, next"
        background
        class="pagination"
        @current-change="loadComments"
      />
    </el-card>

    <el-dialog v-model="reportVisible" title="举报帖子" width="420px">
      <el-form label-width="80px">
        <el-form-item label="理由">
          <el-select v-model="reportForm.reason" style="width: 100%">
            <el-option label="广告" :value="1" />
            <el-option label="违规内容" :value="2" />
            <el-option label="侵权" :value="3" />
            <el-option label="重复" :value="4" />
            <el-option label="其他" :value="5" />
          </el-select>
        </el-form-item>
        <el-form-item label="补充说明">
          <el-input v-model="reportForm.detail" type="textarea" :rows="3" maxlength="500" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReport">提交举报</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getPost, deletePost, adminAuditPost } from '@/api/post'
import { listComments, createComment, deleteComment } from '@/api/comment'
import { likePost, unlikePost, favoritePost, unfavoritePost, createReport } from '@/api/interaction'
import { downloadAttachment, previewAttachment, uploadAttachment, deleteAttachment } from '@/api/attachment'
import auth from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const postId = Number(route.params.id)
const loading = ref(false)
const submitting = ref(false)
const post = ref(null)
const comments = ref([])
const commentTotal = ref(0)
const commentPage = ref(1)
const commentContent = ref('')
const replyTo = ref(null)
const reportVisible = ref(false)
const reportForm = reactive({ reason: 1, detail: '' })

const canManage = computed(() => {
  if (!post.value || !auth.user) return false
  return auth.user.role === 1 || auth.user.id === post.value.author?.id
})

const isAuthor = computed(() => {
  return !!(post.value && auth.user && auth.user.id === post.value.author?.id)
})

function canDeleteComment(comment) {
  return auth.user && (auth.user.role === 1 || auth.user.id === comment.user?.id)
}

async function loadPost() {
  loading.value = true
  try {
    post.value = await getPost(postId)
  } finally {
    loading.value = false
  }
}

async function loadComments() {
  const data = await listComments(postId, { page: commentPage.value, size: 20 })
  comments.value = data.records || []
  commentTotal.value = Number(data.total || 0)
}

async function toggleLike() {
  if (!requireLogin()) return
  if (post.value.liked) await unlikePost(postId)
  else await likePost(postId)
  await loadPost()
}

async function toggleFavorite() {
  if (!requireLogin()) return
  if (post.value.favorited) await unfavoritePost(postId)
  else await favoritePost(postId)
  await loadPost()
}

function requireLogin() {
  if (!auth.token) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return false
  }
  return true
}

function startReply(comment) {
  if (!requireLogin()) return
  replyTo.value = {
    parentId: comment.parentId && comment.parentId !== 0 ? comment.parentId : comment.id,
    replyToUserId: comment.user?.id,
    nickname: comment.user?.nickname
  }
}

function cancelReply() {
  replyTo.value = null
}

async function submitComment() {
  if (!requireLogin()) return
  if (!commentContent.value.trim()) {
    ElMessage.warning('请输入回帖内容')
    return
  }
  submitting.value = true
  try {
    await createComment(postId, {
      content: commentContent.value.trim(),
      parentId: replyTo.value?.parentId || 0,
      replyToUserId: replyTo.value?.replyToUserId
    })
    commentContent.value = ''
    replyTo.value = null
    ElMessage.success('回帖成功')
    await Promise.all([loadPost(), loadComments()])
  } finally {
    submitting.value = false
  }
}

async function removeComment(id) {
  await ElMessageBox.confirm('确定删除这条回帖吗？', '提示', { type: 'warning' })
  await deleteComment(id)
  ElMessage.success('已删除')
  await Promise.all([loadPost(), loadComments()])
}

async function removePost() {
  await ElMessageBox.confirm('确定删除这篇帖子吗？', '提示', { type: 'warning' })
  await deletePost(postId)
  ElMessage.success('已删除')
  router.replace('/')
}

async function audit(result) {
  await adminAuditPost(postId, { result })
  ElMessage.success(result === 'APPROVE' ? '已通过' : '已驳回')
  await loadPost()
}

async function auditReject() {
  const { value } = await ElMessageBox.prompt('请输入驳回理由', '驳回帖子', {
    inputValidator: (v) => !!v || '驳回理由不能为空'
  })
  await adminAuditPost(postId, { result: 'REJECT', reason: value })
  ElMessage.success('已驳回')
  await loadPost()
}

async function download(id) {
  await downloadAttachment(id)
}

async function preview(id) {
  await previewAttachment(id)
}

async function uploadFile(options) {
  try {
    await uploadAttachment(postId, options.file)
    ElMessage.success('上传成功')
    await loadPost()
  } catch {
    // request.js 已提示
  }
}

async function removeAttachment(id) {
  await ElMessageBox.confirm('确定删除该附件吗？', '提示', { type: 'warning' })
  await deleteAttachment(id)
  ElMessage.success('已删除')
  await loadPost()
}

function reportComment(comment) {
  if (!requireLogin()) return
  reportForm.reason = 1
  reportForm.detail = ''
  ElMessageBox.prompt('请输入补充说明（可留空）', '举报回帖', {
    inputValue: '',
    inputValidator: () => true
  }).then(async ({ value }) => {
    await createReport({ targetType: 2, targetId: comment.id, reason: 1, detail: value })
    ElMessage.success('举报已提交')
  }).catch(() => {})
}

async function submitReport() {
  if (!requireLogin()) return
  await createReport({ targetType: 1, targetId: postId, ...reportForm })
  ElMessage.success('举报已提交')
  reportVisible.value = false
}

async function copyLink() {
  await navigator.clipboard.writeText(window.location.href)
  ElMessage.success('链接已复制')
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : ''
}

function formatSize(size) {
  if (!size) return '0 B'
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

function statusType(status) {
  return status === 1 ? 'success' : status === 0 ? 'warning' : 'info'
}

onMounted(async () => {
  await loadPost()
  await loadComments()
})
</script>

<style scoped>
.detail-page { display: flex; flex-direction: column; gap: 16px; }
.post-header { display: flex; justify-content: space-between; gap: 16px; }
.post-header h1 { margin: 0 0 12px; font-size: 24px; }
.meta { display: flex; gap: 12px; align-items: center; color: #909399; font-size: 13px; flex-wrap: wrap; }
.audit-bar { margin-top: 16px; padding: 10px 14px; background: #fdf6ec; border-radius: 6px; display: flex; align-items: center; gap: 8px; }
.audit-tip { margin-top: 16px; }
.tags { display: flex; gap: 8px; margin: 16px 0; }
.content { white-space: pre-wrap; line-height: 1.8; color: #303133; font-family: inherit; margin: 16px 0; }
.attachments { border-top: 1px solid #ebeef5; padding-top: 16px; }
.attachment-row { display: flex; align-items: center; gap: 12px; padding: 8px 0; }
.file-name { flex: 1; }
.file-size { color: #909399; font-size: 13px; }
.upload-row { margin-top: 12px; display: flex; align-items: center; gap: 12px; }
.tip { color: #909399; font-size: 12px; }
.actions { margin-top: 20px; display: flex; gap: 10px; }
.comment-header { display: flex; justify-content: space-between; align-items: center; }
.reply-tip { color: #409eff; font-size: 13px; }
.comment-form { display: flex; flex-direction: column; gap: 10px; align-items: flex-end; margin-bottom: 20px; }
.comments { display: flex; flex-direction: column; gap: 16px; }
.comment-item { border-bottom: 1px solid #f2f3f5; padding-bottom: 14px; }
.comment-author { display: flex; gap: 10px; align-items: center; font-size: 14px; }
.floor { color: #909399; font-size: 12px; }
.time { color: #c0c4cc; font-size: 12px; margin-left: auto; }
.comment-content { margin: 8px 0; line-height: 1.7; white-space: pre-wrap; }
.comment-actions { display: flex; gap: 4px; }
.comment-child { margin: 12px 0 0 32px; padding: 10px 12px; background: #fafafa; border-radius: 6px; }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
