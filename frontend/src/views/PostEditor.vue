<template>
  <div class="editor-page">
    <el-card shadow="never">
      <template #header>
        <div class="header">
          <b>{{ isEdit ? '编辑帖子' : '发布帖子' }}</b>
          <el-button @click="$router.back()">返回</el-button>
        </div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="板块" prop="boardId">
          <el-select v-model="form.boardId" placeholder="请选择板块" style="width: 100%">
            <el-option v-for="board in boards" :key="board.id" :label="board.name" :value="board.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="请输入标题" />
        </el-form-item>
        <el-form-item label="正文" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="14" maxlength="16000000" placeholder="请输入正文" />
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="tagsText" placeholder="多个标签用英文逗号分隔，最多5个" />
        </el-form-item>
        <el-form-item label="附件">
          <el-upload v-model:file-list="fileList" action="#" multiple :auto-upload="false" :limit="5"
                     :on-exceed="() => ElMessage.warning('最多5个附件')">
            <el-button type="primary" plain style="color:#fffff0;">选择文件</el-button>
            <template #tip>
              <div class="el-upload__tip">单文件 ≤ 20MB，保存帖子后自动上传</div>
            </template>
          </el-upload>
          <div v-if="existingAttachments.length" class="existing">
            <div v-for="file in existingAttachments" :key="file.id" class="existing-row">
              <span>{{ file.originalName }}</span>
              <el-button text type="danger" size="small" @click="removeAttachment(file.id)">删除</el-button>
            </div>
          </div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="submit">
            {{ isEdit ? '保存修改' : '发布帖子' }}
          </el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listBoards } from '@/api/board'
import { getPost, createPost, updatePost } from '@/api/post'
import { uploadAttachment, deleteAttachment } from '@/api/attachment'

const route = useRoute()
const router = useRouter()
const postId = route.params.id ? Number(route.params.id) : null
const isEdit = computed(() => !!postId)
const formRef = ref()
const boards = ref([])
const fileList = ref([])
const existingAttachments = ref([])
const submitting = ref(false)
const tagsText = ref('')
const form = reactive({ boardId: null, title: '', content: '' })
const rules = {
  boardId: [{ required: true, message: '请选择板块', trigger: 'change' }],
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入正文', trigger: 'blur' }]
}

async function loadBoards() {
  boards.value = await listBoards()
}

async function loadPost() {
  if (!postId) return
  const post = await getPost(postId)
  form.boardId = post.boardId
  form.title = post.title
  form.content = post.content
  tagsText.value = (post.tags || []).join(',')
  existingAttachments.value = post.attachments || []
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  submitting.value = true
  try {
    const tags = tagsText.value.split(',').map((tag) => tag.trim()).filter(Boolean).slice(0, 5)
    const payload = { ...form, tags }
    const saved = postId ? await updatePost(postId, payload) : await createPost(payload)
    const targetId = saved.id
    for (const item of fileList.value) {
      if (item.raw) {
        await uploadAttachment(targetId, item.raw)
      }
    }
    const pending = saved.needAudit === true || saved.status === 0
    if (pending) {
      ElMessage.warning(isEdit.value ? '保存成功，等待管理员审核' : '发布成功，等待管理员审核')
    } else {
      ElMessage.success(isEdit.value ? '保存成功' : '发布成功')
    }
    router.replace(`/post/${targetId}`)
  } finally {
    submitting.value = false
  }
}

async function removeAttachment(id) {
  await ElMessageBox.confirm('确定删除该附件吗？', '提示', { type: 'warning' })
  await deleteAttachment(id)
  existingAttachments.value = existingAttachments.value.filter((file) => file.id !== id)
  ElMessage.success('已删除')
}

onMounted(async () => {
  await loadBoards()
  await loadPost()
})
</script>

<style scoped>
.editor-page { max-width: 900px; margin: 0 auto; }
.header { display: flex; justify-content: space-between; align-items: center; }
.existing { margin-top: 8px; width: 100%; }
.existing-row { display: flex; justify-content: space-between; align-items: center; padding: 4px 0; color: #606266; }
</style>
