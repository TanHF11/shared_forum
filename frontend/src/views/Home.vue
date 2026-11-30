<template>
  <div class="home-page">
    <el-card v-if="announcements.length" class="notice-card" shadow="never">
      <span class="notice-title">公告</span>
      <span class="notice-content">{{ announcements[0].title }}：{{ announcements[0].content }}</span>
    </el-card>

    <div class="home-grid">
      <aside class="side">
        <el-card shadow="never">
          <template #header><b>板块</b></template>
          <div class="board-list">
            <div class="board-item" :class="{ active: query.boardId == null }" @click="selectBoard(null)">
              全部板块
            </div>
            <div v-for="board in boards" :key="board.id" class="board-item"
                 :class="{ active: query.boardId === board.id }" @click="selectBoard(board.id)">
              <span>{{ board.name }}</span>
              <span class="count">{{ board.postCount || 0 }}</span>
            </div>
          </div>
        </el-card>
      </aside>

      <section class="main">
        <div class="toolbar">
          <el-input v-model="query.keyword" clearable placeholder="搜索标题或正文" style="width: 280px"
                    @keyup.enter="search" @clear="search" />
          <el-select v-model="query.sort" style="width: 140px" @change="search">
            <el-option label="最新发布" value="latest" />
            <el-option label="热门帖子" value="hot" />
            <el-option label="最新回复" value="lastComment" />
          </el-select>
          <el-button type="primary" @click="search">搜索</el-button>
          <el-button type="success" @click="goPublish">发布帖子</el-button>
        </div>

        <div v-loading="loading" class="post-list">
          <div v-for="post in posts" :key="post.id" class="post-item" @click="openPost(post.id)">
            <div class="post-head">
              <el-tag v-if="post.isTop" type="danger" size="small">置顶</el-tag>
              <el-tag v-if="post.isEssence" type="warning" size="small">精华</el-tag>
              <h3>{{ post.title }}</h3>
            </div>
            <div class="post-meta">
              <span>{{ post.boardName }}</span>
              <span>作者：{{ post.author?.nickname || '未知' }}</span>
              <span>浏览 {{ post.viewCount || 0 }}</span>
              <span>点赞 {{ post.likeCount || 0 }}</span>
              <span>回复 {{ post.commentCount || 0 }}</span>
              <span v-if="post.hasAttachment" class="attachment">有附件</span>
              <span class="time">{{ formatTime(post.createdAt) }}</span>
            </div>
          </div>
          <el-empty v-if="!loading && !posts.length" description="暂无帖子" />
        </div>

        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next"
          background
          class="pagination"
          @size-change="loadPosts"
          @current-change="loadPosts"
        />
      </section>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { listBoards } from '@/api/board'
import { listPosts } from '@/api/post'
import { listAnnouncements } from '@/api/announcement'
import auth from '@/stores/auth'

const router = useRouter()
const boards = ref([])
const announcements = ref([])
const posts = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 10, boardId: null, keyword: '', sort: 'latest' })

async function loadBoards() {
  boards.value = await listBoards()
}

async function loadAnnouncements() {
  announcements.value = await listAnnouncements()
}

async function loadPosts() {
  loading.value = true
  try {
    const data = await listPosts({
      page: query.page,
      size: query.size,
      boardId: query.boardId ?? undefined,
      keyword: query.keyword || undefined,
      sort: query.sort
    })
    posts.value = data.records || []
    total.value = Number(data.total || 0)
  } finally {
    loading.value = false
  }
}

function selectBoard(id) {
  query.boardId = id
  query.page = 1
  loadPosts()
}

function search() {
  query.page = 1
  loadPosts()
}

function openPost(id) {
  router.push(`/post/${id}`)
}

function goPublish() {
  if (!auth.token) {
    router.push({ path: '/login', query: { redirect: '/post/create' } })
    return
  }
  router.push('/post/create')
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : ''
}

onMounted(() => {
  loadBoards()
  loadAnnouncements()
  loadPosts()
})
</script>

<style scoped>
.home-page { display: flex; flex-direction: column; gap: 16px; }
.notice-card :deep(.el-card__body) { display: flex; align-items: center; gap: 10px; }
.notice-title { font-weight: 700; color: #409eff; }
.notice-content { color: #606266; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.home-grid { display: grid; grid-template-columns: 220px 1fr; gap: 16px; }
.board-list { display: flex; flex-direction: column; gap: 4px; }
.board-item { padding: 10px 12px; border-radius: 6px; cursor: pointer; display: flex; justify-content: space-between; color: #606266; }
.board-item:hover, .board-item.active { background: #ecf5ff; color: #409eff; }
.count { color: #909399; font-size: 12px; }
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; flex-wrap: wrap; }
.post-list { display: flex; flex-direction: column; gap: 12px; min-height: 200px; }
.post-item { background: #fff; border: 1px solid #ebeef5; border-radius: 8px; padding: 16px 18px; cursor: pointer; transition: box-shadow .2s; }
.post-item:hover { box-shadow: 0 2px 12px rgba(0,0,0,.08); }
.post-head { display: flex; align-items: center; gap: 8px; }
.post-head h3 { margin: 0; font-size: 17px; }
.post-meta { display: flex; gap: 16px; flex-wrap: wrap; margin-top: 10px; color: #909399; font-size: 13px; }
.attachment { color: #e6a23c; }
.time { margin-left: auto; }
.pagination { margin-top: 20px; justify-content: flex-end; }
@media (max-width: 900px) { .home-grid { grid-template-columns: 1fr; } }
</style>
