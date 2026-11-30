<template>
  <div class="resource-page">
    <el-card shadow="never">
      <template #header>
        <div class="page-header">
          <div>
            <h2 class="page-title">资源中心</h2>
            <p class="page-subtitle">浏览已审核通过的共享资源</p>
          </div>
          <el-button type="primary" @click="goPublish">发布资源</el-button>
        </div>
      </template>

      <el-form :inline="true" class="filter-form" @submit.prevent>
        <el-form-item label="关键词">
          <el-input
            v-model="query.keyword"
            placeholder="搜索资源标题"
            clearable
            style="width: 240px"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
        </el-form-item>
        <el-form-item label="分类">
          <el-select
            v-model="query.categoryId"
            placeholder="全部分类"
            clearable
            style="width: 180px"
            @change="handleSearch"
          >
            <el-option
              v-for="item in categoryOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="records" border stripe>
        <el-table-column prop="id" label="ID" width="80" align="center" />
        <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
        <el-table-column prop="description" label="描述" min-width="220" show-overflow-tooltip />
        <el-table-column label="分类" width="120" align="center">
          <template #default="{ row }">{{ getCategoryLabel(row.categoryId) }}</template>
        </el-table-column>
        <el-table-column prop="userId" label="发布者ID" width="100" align="center" />
        <el-table-column label="文件" width="90" align="center">
          <template #default="{ row }">
            <el-link
              v-if="row.fileUrl"
              type="primary"
              :href="resolveResourceFileUrl(row.fileUrl)"
              target="_blank"
              rel="noopener noreferrer"
            >
              下载
            </el-link>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发布时间" width="170" align="center" />
        <template #empty>
          <el-empty description="暂无已审核通过的资源">
            <el-button v-if="auth.user?.role === 1" type="primary" @click="router.push('/admin')">
              去后台审核资源
            </el-button>
          </el-empty>
        </template>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="handleSizeChange"
          @current-change="loadData"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import auth from '@/stores/auth'
import {
  fetchResourcePage,
  resolveResourceFileUrl,
  RESOURCE_CATEGORIES
} from '@/api/resource'

const router = useRouter()
const categoryOptions = RESOURCE_CATEGORIES
const loading = ref(false)
const records = ref([])
const total = ref(0)

const query = reactive({
  page: 1,
  size: 10,
  keyword: '',
  categoryId: null
})

async function loadData() {
  loading.value = true
  try {
    const data = await fetchResourcePage({
      page: query.page,
      size: query.size,
      keyword: query.keyword.trim() || undefined,
      categoryId:
        query.categoryId === '' || query.categoryId === null
          ? undefined
          : query.categoryId
    })
    records.value = Array.isArray(data?.records) ? data.records : []
    total.value = Number(data?.total ?? 0)
  } catch (error) {
    records.value = []
    total.value = 0
    ElMessage.error(error?.message || '资源加载失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.page = 1
  loadData()
}

function handleReset() {
  query.keyword = ''
  query.categoryId = null
  query.page = 1
  loadData()
}

function handleSizeChange() {
  query.page = 1
  loadData()
}

function getCategoryLabel(categoryId) {
  return categoryOptions.find((item) => item.value === categoryId)?.label || '未分类'
}

function goPublish() {
  router.push('/resource/publish')
}

onMounted(loadData)
</script>

<style scoped>
.resource-page {
  max-width: 1200px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.page-title {
  margin: 0;
  color: #303133;
  font-size: 20px;
}

.page-subtitle {
  margin: 4px 0 0;
  color: #909399;
  font-size: 13px;
}

.filter-form {
  margin-bottom: 8px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
