<template>
  <div class="user-center">
    <el-card shadow="never">
      <template #header>
        <div class="header">
          <b>个人中心</b>
          <span class="unread" v-if="unread > 0">未读通知 {{ unread }}</span>
        </div>
      </template>

      <el-tabs v-model="activeTab" @tab-change="loadTab">
        <el-tab-pane label="个人资料" name="profile">
          <div class="profile-box">
            <el-avatar :size="88" :src="profile.avatar || undefined">
              {{ profile.nickname?.slice(0, 1) }}
            </el-avatar>
            <el-upload action="#" :show-file-list="false" :http-request="handleAvatar">
              <el-button size="small">更换头像</el-button>
            </el-upload>
          </div>
          <el-form :model="profile" label-width="90px" class="form">
            <el-form-item label="学号"><el-input :model-value="profile.studentNo" disabled /></el-form-item>
            <el-form-item label="用户名"><el-input :model-value="profile.username" disabled /></el-form-item>
            <el-form-item label="昵称"><el-input v-model="profile.nickname" maxlength="20" /></el-form-item>
            <el-form-item label="专业"><el-input v-model="profile.major" maxlength="50" /></el-form-item>
            <el-form-item label="年级"><el-input v-model="profile.grade" maxlength="10" /></el-form-item>
            <el-form-item label="联系方式"><el-input v-model="profile.contact" maxlength="50" /></el-form-item>
            <el-form-item label="个性签名"><el-input v-model="profile.signature" type="textarea" :rows="3" maxlength="200" /></el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="saveProfile">保存资料</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="修改密码" name="password">
          <el-form :model="passwordForm" label-width="100px" class="form">
            <el-form-item label="原密码">
              <el-input v-model="passwordForm.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码">
              <el-input v-model="passwordForm.newPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="确认新密码">
              <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="savePassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="我的帖子" name="posts">
          <el-table :data="myPosts" border>
            <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
            <el-table-column prop="boardName" label="板块" width="120" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="statusType(row.status)">{{ row.statusText }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="viewCount" label="浏览" width="80" />
            <el-table-column prop="commentCount" label="回复" width="80" />
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button text type="primary" @click="$router.push(`/post/${row.id}`)">查看</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="我的收藏" name="favorites">
          <el-table :data="favorites" border>
            <el-table-column prop="title" label="标题" min-width="260" show-overflow-tooltip />
            <el-table-column prop="boardName" label="板块" width="120" />
            <el-table-column prop="likeCount" label="点赞" width="80" />
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button text type="primary" @click="$router.push(`/post/${row.id}`)">查看</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="我的点赞" name="likes">
          <el-table :data="likes" border>
            <el-table-column prop="title" label="标题" min-width="260" show-overflow-tooltip />
            <el-table-column prop="boardName" label="板块" width="120" />
            <el-table-column prop="commentCount" label="回复" width="80" />
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button text type="primary" @click="$router.push(`/post/${row.id}`)">查看</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="我的回帖" name="comments">
          <el-table :data="myComments" border>
            <el-table-column prop="postTitle" label="帖子" min-width="200" show-overflow-tooltip />
            <el-table-column prop="content" label="内容" min-width="240" show-overflow-tooltip />
            <el-table-column prop="createdAt" label="时间" width="170" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="我的举报" name="reports">
          <el-table :data="myReports" border>
            <el-table-column prop="targetTitle" label="对象" min-width="240" show-overflow-tooltip />
            <el-table-column label="类型" width="90">
              <template #default="{ row }">{{ row.targetType === 1 ? '帖子' : '回帖' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 0 ? 'warning' : row.status === 1 ? 'success' : 'info'">
                  {{ row.status === 0 ? '待处理' : row.status === 1 ? '已处理' : '已驳回' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="时间" width="170" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="我的下载" name="downloads">
          <el-table :data="downloads" border>
            <el-table-column prop="attachmentId" label="附件ID" width="100" />
            <el-table-column prop="postId" label="帖子ID" width="100" />
            <el-table-column prop="downloadTimes" label="下载次数" width="100" />
            <el-table-column prop="lastDownloadAt" label="最近下载" width="180" />
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button text type="primary" @click="$router.push(`/post/${row.postId}`)">查看帖子</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="通知" name="notices">
          <div class="notice-toolbar">
            <el-button size="small" @click="markAllRead">全部已读</el-button>
          </div>
          <el-table :data="notices" border>
            <el-table-column prop="title" label="标题" width="180" />
            <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip />
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="row.isRead ? 'info' : 'warning'">{{ row.isRead ? '已读' : '未读' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="时间" width="170" />
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button v-if="!row.isRead" text type="primary" size="small" @click="markRead(row.id)">标记已读</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getMyProfile, updateMyProfile, changePassword, uploadAvatar,
  getMyPosts, getMyFavorites, getMyLikes, getMyComments, getMyReports, getMyDownloads
} from '@/api/user'
import { listNotices, unreadNoticeCount, readNotice, readAllNotices } from '@/api/notice'
import { updateUser } from '@/stores/auth'

const activeTab = ref('profile')
const profile = reactive({})
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const myPosts = ref([])
const favorites = ref([])
const likes = ref([])
const myComments = ref([])
const myReports = ref([])
const downloads = ref([])
const notices = ref([])
const unread = ref(0)
const saving = ref(false)
const loaded = new Set()

async function loadProfile() {
  Object.assign(profile, await getMyProfile())
  unread.value = Number(await unreadNoticeCount())
}

async function loadTab(name) {
  if (loaded.has(name)) return
  loaded.add(name)
  if (name === 'posts') myPosts.value = (await getMyPosts({ page: 1, size: 20 })).records || []
  if (name === 'favorites') favorites.value = (await getMyFavorites({ page: 1, size: 20 })).records || []
  if (name === 'likes') likes.value = (await getMyLikes({ page: 1, size: 20 })).records || []
  if (name === 'comments') myComments.value = (await getMyComments({ page: 1, size: 20 })).records || []
  if (name === 'reports') myReports.value = (await getMyReports({ page: 1, size: 20 })).records || []
  if (name === 'downloads') downloads.value = (await getMyDownloads({ page: 1, size: 20 })).records || []
  if (name === 'notices') {
    notices.value = (await listNotices({ page: 1, size: 20 })).records || []
    unread.value = Number(await unreadNoticeCount())
  }
}

async function saveProfile() {
  saving.value = true
  try {
    const data = await updateMyProfile({
      nickname: profile.nickname,
      major: profile.major,
      grade: profile.grade,
      contact: profile.contact,
      signature: profile.signature
    })
    Object.assign(profile, data)
    updateUser({ ...data, role: data.role })
    ElMessage.success('资料已保存')
  } finally {
    saving.value = false
  }
}

async function savePassword() {
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  await changePassword(passwordForm)
  ElMessage.success('密码已修改')
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
}

async function handleAvatar(options) {
  const url = await uploadAvatar(options.file)
  profile.avatar = url
  updateUser({ ...profile, avatar: url })
  ElMessage.success('头像已更新')
}

async function markRead(id) {
  await readNotice(id)
  const item = notices.value.find((notice) => notice.id === id)
  if (item) item.isRead = 1
  unread.value = Number(await unreadNoticeCount())
}

async function markAllRead() {
  await readAllNotices()
  notices.value.forEach((notice) => { notice.isRead = 1 })
  unread.value = 0
  ElMessage.success('已全部标记为已读')
}

function statusType(status) {
  return status === 1 ? 'success' : status === 2 ? 'danger' : status === 3 ? 'info' : 'warning'
}

onMounted(loadProfile)
</script>

<style scoped>
.user-center { max-width: 1000px; margin: 0 auto; }
.header { display: flex; justify-content: space-between; align-items: center; }
.unread { color: #e6a23c; font-size: 13px; }
.profile-box { display: flex; align-items: center; gap: 16px; margin-bottom: 20px; }
.form { max-width: 620px; }
.notice-toolbar { margin-bottom: 12px; text-align: right; }
</style>
