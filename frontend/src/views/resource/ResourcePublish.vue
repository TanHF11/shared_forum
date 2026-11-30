<template>
  <div class="resource-page">
    <el-card shadow="never">
      <template #header>
        <div class="page-header">
          <div>
            <h2 class="page-title">发布资源</h2>
            <p class="page-subtitle">资源发布后需管理员审核，审核通过后展示在资源中心</p>
          </div>
          <el-button @click="goBack">返回列表</el-button>
        </div>
      </template>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="90px"
        class="publish-form"
      >
        <el-form-item label="标题" prop="title">
          <el-input
            v-model="form.title"
            maxlength="100"
            show-word-limit
            placeholder="请输入资源标题"
          />
        </el-form-item>

        <el-form-item label="分类" prop="categoryId">
          <el-select
            v-model="form.categoryId"
            placeholder="请选择分类"
            style="width: 100%"
          >
            <el-option
              v-for="item in categoryOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="资源文件" prop="fileUrl">
          <el-upload
            ref="uploadRef"
            v-model:file-list="fileList"
            drag
            action="#"
            :auto-upload="false"
            :limit="1"
            :accept="RESOURCE_ACCEPT"
            :disabled="submitting"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            :on-exceed="handleExceed"
          >
            <div class="upload-text">将文件拖到此处，或 <em>点击选择</em></div>
            <template #tip>
              <div class="el-upload__tip">
                支持 pdf/doc/docx/ppt/pptx/xls/xlsx/zip/rar/7z/txt/md/图片，单文件不超过 20MB
              </div>
            </template>
          </el-upload>
          <div v-if="form.fileUrl" class="uploaded-file">
            已上传：
            <el-link
              type="primary"
              :href="resolveResourceFileUrl(form.fileUrl)"
              target="_blank"
              rel="noopener noreferrer"
            >
              {{ form.fileUrl }}
            </el-link>
          </div>
        </el-form-item>

        <el-form-item label="描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="5"
            maxlength="1000"
            show-word-limit
            placeholder="请输入资源描述"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">
            发布
          </el-button>
          <el-button :disabled="submitting" @click="goBack">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  publishResource,
  resolveResourceFileUrl,
  uploadResourceFile,
  RESOURCE_ACCEPT,
  RESOURCE_ALLOWED_EXTENSIONS,
  RESOURCE_CATEGORIES,
  RESOURCE_MAX_SIZE
} from '@/api/resource'

const router = useRouter()
const formRef = ref()
const uploadRef = ref()
const submitting = ref(false)
const selectedFile = ref(null)
const fileList = ref([])
const categoryOptions = RESOURCE_CATEGORIES

const form = reactive({
  title: '',
  categoryId: null,
  fileUrl: '',
  description: ''
})

const rules = {
  title: [
    { required: true, message: '请输入资源标题', trigger: 'blur' },
    { max: 100, message: '标题不能超过 100 个字符', trigger: 'blur' }
  ],
  categoryId: [
    { required: true, message: '请选择分类', trigger: 'change' }
  ],
  fileUrl: [
    { validator: validateFile, trigger: 'change' }
  ],
  description: [
    { max: 1000, message: '描述不能超过 1000 个字符', trigger: 'blur' }
  ]
}

function validateFile(_rule, value, callback) {
  if (selectedFile.value || value) {
    callback()
    return
  }
  callback(new Error('请选择要上传的资源文件'))
}

function handleFileChange(uploadFile) {
  const raw = uploadFile.raw
  if (!raw) return

  const extension = raw.name.split('.').pop()?.toLowerCase()
  if (!extension || !RESOURCE_ALLOWED_EXTENSIONS.includes(extension)) {
    ElMessage.error('不支持的文件类型')
    clearSelectedFile()
    return
  }
  if (raw.size > RESOURCE_MAX_SIZE) {
    ElMessage.error('文件大小不能超过 20MB')
    clearSelectedFile()
    return
  }

  selectedFile.value = raw
  form.fileUrl = ''
}

function handleFileRemove() {
  selectedFile.value = null
  form.fileUrl = ''
}

function handleExceed() {
  ElMessage.warning('只能上传一个文件，请先移除已选文件')
}

function clearSelectedFile() {
  uploadRef.value?.clearFiles()
  fileList.value = []
  selectedFile.value = null
  form.fileUrl = ''
}

async function handleSubmit() {
  if (!formRef.value) return

  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    if (selectedFile.value) {
      const fileUrl = await uploadResourceFile(selectedFile.value)
      if (!fileUrl) {
        throw new Error('文件上传失败')
      }
      form.fileUrl = fileUrl
    }

    if (!form.fileUrl) {
      throw new Error('请先选择资源文件')
    }

    await publishResource({
      title: form.title.trim(),
      categoryId: form.categoryId,
      fileUrl: form.fileUrl,
      description: form.description.trim()
    })

    ElMessage.success('发布成功，等待管理员审核')
    resetForm()
    router.push('/resource')
  } catch (error) {
    ElMessage.error(error?.message || '发布失败')
  } finally {
    submitting.value = false
  }
}

function resetForm() {
  formRef.value?.resetFields()
  uploadRef.value?.clearFiles()
  fileList.value = []
  selectedFile.value = null
  form.fileUrl = ''
}

function goBack() {
  router.push('/resource')
}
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

.publish-form {
  max-width: 760px;
}

.upload-text {
  color: #606266;
}

.upload-text em {
  color: #409eff;
  font-style: normal;
}

.uploaded-file {
  margin-top: 8px;
  color: #606266;
  font-size: 13px;
  word-break: break-all;
}
</style>
