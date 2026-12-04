<template>
  <div class="admin-page">
    <el-card shadow="never">
      <template #header><b>后台管理</b></template>
      <el-tabs v-model="active" @tab-change="handleTabChange">
        <el-tab-pane label="数据概览" name="dashboard">
          <div class="stat-grid" v-if="dashboard">
            <el-card shadow="never"><div class="stat-label">用户数</div><div class="stat-value">{{ dashboard.userCount }}</div></el-card>
            <el-card shadow="never"><div class="stat-label">帖子数</div><div class="stat-value">{{ dashboard.postCount }}</div></el-card>
            <el-card shadow="never"><div class="stat-label">待审核</div><div class="stat-value warning">{{ dashboard.pendingAuditCount }}</div></el-card>
            <el-card shadow="never"><div class="stat-label">待处理举报</div><div class="stat-value danger">{{ dashboard.pendingReportCount }}</div></el-card>
            <el-card shadow="never"><div class="stat-label">今日新增用户</div><div class="stat-value">{{ dashboard.todayUserCount }}</div></el-card>
            <el-card shadow="never"><div class="stat-label">今日新增帖子</div><div class="stat-value">{{ dashboard.todayPostCount }}</div></el-card>
          </div>
          <div class="export-row">
            <el-button @click="exportCsv('users')">导出用户 CSV</el-button>
            <el-button @click="exportCsv('posts')">导出帖子 CSV</el-button>
          </div>
        </el-tab-pane>

        <el-tab-pane label="用户管理" name="users">
          <div class="filter-row">
            <el-input v-model="userQuery.username" placeholder="用户名" clearable style="width: 160px" />
            <el-input v-model="userQuery.studentNo" placeholder="学号" clearable style="width: 160px" />
            <el-select v-model="userQuery.status" placeholder="状态" clearable style="width: 120px">
              <el-option label="正常" :value="1" />
              <el-option label="禁用" :value="0" />
              <el-option label="已注销" :value="2" />
            </el-select>
            <el-button type="primary" @click="loadUsers">查询</el-button>
          </div>
          <el-table :data="users" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="studentNo" label="学号" width="130" />
            <el-table-column prop="username" label="用户名" width="130" />
            <el-table-column prop="nickname" label="昵称" width="130" />
            <el-table-column label="角色" width="90">
              <template #default="{ row }">{{ row.role === 1 ? '管理员' : '用户' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'">
                  {{ row.status === 1 ? '正常' : row.status === 0 ? '禁用' : '已注销' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="注册时间" width="170" />
            <el-table-column label="操作" width="330">
              <template #default="{ row }">
                <el-button size="small" @click="toggleUserStatus(row)">{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
                <el-button size="small" type="warning" @click="resetPassword(row)">重置密码</el-button>
                <el-button size="small" @click="toggleRole(row)">{{ row.role === 1 ? '设为用户' : '设为管理员' }}</el-button>
                <el-button size="small" type="danger" @click="removeUser(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination v-model:current-page="userQuery.page" :page-size="userQuery.size"
                         :total="userTotal" layout="prev, pager, next" background class="pager"
                         @current-change="loadUsers" />
        </el-tab-pane>

        <el-tab-pane label="帖子管理" name="posts">
          <div class="filter-row">
            <el-input v-model="postQuery.keyword" placeholder="标题/正文" clearable style="width: 220px" />
            <el-select v-model="postQuery.status" placeholder="状态" clearable style="width: 120px">
              <el-option label="待审核" :value="0" />
              <el-option label="已发布" :value="1" />
              <el-option label="已驳回" :value="2" />
              <el-option label="已下架" :value="3" />
              <el-option label="已删除" :value="4" />
            </el-select>
            <el-button type="primary" @click="loadPosts">查询</el-button>
          </div>
          <el-table :data="posts" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip />
            <el-table-column prop="boardName" label="板块" width="110" />
            <el-table-column label="作者" width="110">
              <template #default="{ row }">{{ row.author?.nickname || '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 1 ? 'success' : row.status === 0 ? 'warning' : 'info'">
                  {{ row.statusText }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="viewCount" label="浏览" width="70" />
            <el-table-column prop="commentCount" label="回复" width="70" />
            <el-table-column label="操作" width="380">
              <template #default="{ row }">
                <el-button size="small" @click="openPost(row.id)">查看</el-button>
                <template v-if="row.status === 0">
                  <el-button size="small" type="success" @click="audit(row, 'APPROVE')">通过</el-button>
                  <el-button size="small" type="danger" @click="audit(row, 'REJECT')">驳回</el-button>
                </template>
                <el-button size="small" @click="toggleTop(row)">{{ row.isTop ? '取消置顶' : '置顶' }}</el-button>
                <el-button size="small" @click="toggleEssence(row)">{{ row.isEssence ? '取消加精' : '加精' }}</el-button>
                <el-button v-if="row.status === 1" size="small" type="warning" @click="changePostStatus(row, 3)">下架</el-button>
                <el-button v-if="row.status === 3" size="small" type="success" @click="changePostStatus(row, 1)">恢复</el-button>
                <el-button size="small" type="danger" @click="removePost(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination v-model:current-page="postQuery.page" :page-size="postQuery.size"
                         :total="postTotal" layout="prev, pager, next" background class="pager"
                         @current-change="loadPosts" />
        </el-tab-pane>

        <el-tab-pane label="资源审核" name="resources">
          <div class="filter-row">
            <el-input v-model="resourceQuery.keyword" placeholder="资源标题" clearable style="width: 220px" />
            <el-select v-model="resourceQuery.auditStatus" placeholder="审核状态" clearable style="width: 130px">
              <el-option label="待审核" :value="0" />
              <el-option label="已通过" :value="1" />
              <el-option label="已拒绝" :value="2" />
            </el-select>
            <el-button type="primary" @click="loadResources">查询</el-button>
            <el-button type="success" plain @click="approveAllPending" style="color:#fffff0;">全部通过待审核</el-button>
          </div>
          <el-table :data="resources" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
            <el-table-column label="分类" width="110">
              <template #default="{ row }">{{ categoryLabel(row.categoryId) }}</template>
            </el-table-column>
            <el-table-column prop="userId" label="发布者ID" width="90" />
            <el-table-column label="文件" width="80">
              <template #default="{ row }">
                <el-link v-if="row.fileUrl" type="primary" :href="resolveResourceFileUrl(row.fileUrl)"
                         target="_blank" rel="noopener noreferrer">下载</el-link>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column label="审核状态" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="row.auditStatus === 1 ? 'success' : row.auditStatus === 2 ? 'danger' : 'warning'">
                  {{ row.auditStatus === 1 ? '已通过' : row.auditStatus === 2 ? '已拒绝' : '待审核' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="发布时间" width="170" />
            <el-table-column label="操作" width="220">
              <template #default="{ row }">
                <el-button v-if="row.auditStatus !== 1" size="small" type="success"
                           @click="auditResource(row, 1)">通过</el-button>
                <el-button v-if="row.auditStatus !== 2" size="small" type="danger"
                           @click="auditResource(row, 2)">拒绝</el-button>
                <el-button v-if="row.auditStatus === 1" size="small"
                           @click="auditResource(row, 0)">设为待审</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination v-model:current-page="resourceQuery.page" :page-size="resourceQuery.size"
                         :total="resourceTotal" layout="prev, pager, next" background class="pager"
                         @current-change="loadResources" />
        </el-tab-pane>

        <el-tab-pane label="板块管理" name="boards">
          <div class="filter-row">
            <el-button type="primary" @click="openBoardDialog()">新增板块</el-button>
          </div>
          <el-table :data="boards" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="name" label="名称" width="160" />
            <el-table-column prop="description" label="简介" min-width="220" show-overflow-tooltip />
            <el-table-column prop="sort" label="排序" width="80" />
            <el-table-column prop="postCount" label="帖子数" width="90" />
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '显示' : '隐藏' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="260">
              <template #default="{ row }">
                <el-button size="small" @click="openBoardDialog(row)">编辑</el-button>
                <el-button size="small" @click="toggleBoard(row)">{{ row.status === 1 ? '隐藏' : '显示' }}</el-button>
                <el-button size="small" type="danger" @click="removeBoard(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="举报处理" name="reports">
          <el-table :data="reports" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="targetTitle" label="被举报内容" min-width="240" show-overflow-tooltip />
            <el-table-column label="举报人" width="120">
              <template #default="{ row }">{{ row.reporter?.nickname || '-' }}</template>
            </el-table-column>
            <el-table-column label="类型" width="80">
              <template #default="{ row }">{{ row.targetType === 1 ? '帖子' : '回帖' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 0 ? 'warning' : row.status === 1 ? 'success' : 'info'">
                  {{ row.status === 0 ? '待处理' : row.status === 1 ? '已处理' : '已驳回' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="时间" width="170" />
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button v-if="row.status === 0" size="small" type="primary" @click="openReport(row)">处理</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="回帖管理" name="comments">
          <el-table :data="comments" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="postTitle" label="帖子" min-width="220" show-overflow-tooltip />
            <el-table-column label="用户" width="120">
              <template #default="{ row }">{{ row.user?.nickname || '-' }}</template>
            </el-table-column>
            <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip />
            <el-table-column label="状态" width="80">
              <template #default="{ row }">{{ row.status === 1 ? '正常' : '已删除' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button size="small" type="danger" @click="deleteComment(row)">删除</el-button>
                <el-button v-if="row.status === 0" size="small" @click="restoreComment(row)">恢复</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="附件管理" name="attachments">
          <div class="filter-row">
            <el-button @click="cleanupAttachments">清理孤儿文件</el-button>
          </div>
          <el-table :data="attachments" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="postTitle" label="帖子" min-width="220" show-overflow-tooltip />
            <el-table-column prop="originalName" label="文件名" min-width="220" show-overflow-tooltip />
            <el-table-column prop="fileType" label="类型" width="80" />
            <el-table-column prop="downloadCount" label="下载" width="80" />
            <el-table-column prop="createdAt" label="上传时间" width="170" />
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button size="small" type="danger" @click="deleteAttachment(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="留言管理" name="messages">
          <el-table :data="messages" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column label="留言人" width="120">
              <template #default="{ row }">{{ row.user?.nickname || '-' }}</template>
            </el-table-column>
            <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip />
            <el-table-column prop="parentId" label="父ID" width="80" />
            <el-table-column prop="createdAt" label="时间" width="170" />
            <el-table-column label="操作" width="150">
              <template #default="{ row }">
                <el-button v-if="row.parentId === 0" size="small" type="primary" @click="replyMessage(row)">回复</el-button>
                <el-button size="small" type="danger" @click="deleteMessage(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="公告管理" name="announcements">
          <div class="filter-row">
            <el-button type="primary" @click="openAnnouncementDialog()">发布公告</el-button>
          </div>
          <el-table :data="announcements" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="标题" min-width="240" />
            <el-table-column prop="content" label="内容" min-width="280" show-overflow-tooltip />
            <el-table-column prop="isTop" label="置顶" width="80" />
            <el-table-column prop="createdAt" label="发布时间" width="170" />
            <el-table-column label="操作" width="180">
              <template #default="{ row }">
                <el-button size="small" @click="openAnnouncementDialog(row)">编辑</el-button>
                <el-button size="small" type="danger" @click="removeAnnouncement(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="参数设置" name="settings">
          <el-form :model="settings" label-width="150px" class="settings-form">
            <el-form-item label="开放注册">
              <el-switch v-model="settings.registerEnabled" />
            </el-form-item>
            <el-form-item label="上传大小上限(MB)">
              <el-input-number v-model="settings.uploadMaxSizeMb" :min="1" :max="100" />
            </el-form-item>
            <el-form-item label="允许扩展名">
              <el-input v-model="settings.uploadAllowedExt" />
            </el-form-item>
            <el-form-item label="启用发帖审核">
              <el-switch v-model="settings.postAuditEnabled" />
            </el-form-item>
            <el-form-item label="审核信用阈值">
              <el-input-number v-model="settings.postAuditThreshold" :min="0" :max="100" />
              <div class="form-tip">普通用户审核信用低于该值时发帖需审核；帖子因违规下架后信用清零，后续发帖重新审核。</div>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="saveSettings">保存设置</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="操作日志" name="logs">
          <el-table :data="logs" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="adminId" label="管理员" width="90" />
            <el-table-column prop="action" label="动作" width="180" />
            <el-table-column prop="targetType" label="对象" width="120" />
            <el-table-column prop="targetId" label="对象ID" width="90" />
            <el-table-column prop="detail" label="详情" min-width="240" show-overflow-tooltip />
            <el-table-column prop="ip" label="IP" width="140" />
            <el-table-column prop="createdAt" label="时间" width="170" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="密码申请" name="resets">
          <el-table :data="resetRequests" border>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="studentNo" label="学号" width="130" />
            <el-table-column prop="username" label="用户名" width="140" />
            <el-table-column prop="reason" label="说明" min-width="220" show-overflow-tooltip />
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                {{ row.status === 0 ? '待处理' : row.status === 1 ? '已重置' : '已拒绝' }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160">
              <template #default="{ row }">
                <el-button v-if="row.status === 0" size="small" type="success" @click="handleReset(row, 'RESET')">重置</el-button>
                <el-button v-if="row.status === 0" size="small" type="danger" @click="handleReset(row, 'REJECT')">拒绝</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="boardDialog" :title="boardForm.id ? '编辑板块' : '新增板块'" width="460px">
      <el-form :model="boardForm" label-width="80px">
        <el-form-item label="名称"><el-input v-model="boardForm.name" /></el-form-item>
        <el-form-item label="简介"><el-input v-model="boardForm.description" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="图标"><el-input v-model="boardForm.icon" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="boardForm.sort" :min="0" /></el-form-item>
        <el-form-item label="显示"><el-switch v-model="boardForm.status" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="boardDialog = false">取消</el-button>
        <el-button type="primary" @click="saveBoard">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reportDialog" title="处理举报" width="460px">
      <el-form :model="reportForm" label-width="90px">
        <el-form-item label="动作">
          <el-select v-model="reportForm.action" style="width: 100%">
            <el-option label="删除/下架内容" value="DELETE_CONTENT" />
            <el-option label="警告用户" value="WARN" />
            <el-option label="封禁用户" value="BAN" />
            <el-option label="驳回举报" value="REJECT" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理说明"><el-input v-model="reportForm.remark" type="textarea" :rows="3" /></el-form-item>
        <div v-if="reportForm.action === 'DELETE_CONTENT'" class="form-tip" style="margin-left: 90px;">
          若举报对象是已发布帖子，将下架帖子并清零作者审核信用。
        </div>
        <el-form-item v-if="reportForm.action === 'BAN'" label="封禁天数">
          <el-input-number v-model="reportForm.banDays" :min="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportDialog = false">取消</el-button>
        <el-button type="primary" @click="submitReport">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="announcementDialog" :title="announcementForm.id ? '编辑公告' : '发布公告'" width="520px">
      <el-form :model="announcementForm" label-width="70px">
        <el-form-item label="标题"><el-input v-model="announcementForm.title" /></el-form-item>
        <el-form-item label="内容"><el-input v-model="announcementForm.content" type="textarea" :rows="6" /></el-form-item>
        <el-form-item label="置顶"><el-switch v-model="announcementForm.isTop" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="announcementDialog = false">取消</el-button>
        <el-button type="primary" @click="saveAnnouncement">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="tempPasswordVisible" title="临时密码" width="360px">
      <el-alert type="warning" :closable="false" :title="tempPassword" />
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getDashboard, listUsers, updateUserStatus, resetUserPassword, updateUserRole, deleteUser,
  getSettings, updateSettings, listLogs, listPasswordResetRequests, handlePasswordResetRequest,
  listReports, handleReport
} from '@/api/admin'
import {
  adminListBoards, adminCreateBoard, adminUpdateBoard, adminBoardStatus, adminDeleteBoard
} from '@/api/board'
import {
  adminListPosts, adminAuditPost, adminPostTop, adminPostEssence, adminPostStatus, adminDeletePost
} from '@/api/post'
import { adminListComments, adminDeleteComment, adminRestoreComment } from '@/api/comment'
import { adminListAttachments, adminDeleteAttachment, adminCleanupAttachments } from '@/api/attachment'
import { adminListMessages, adminReplyMessage, adminDeleteMessage } from '@/api/message'
import {
  adminListAnnouncements, adminCreateAnnouncement, adminUpdateAnnouncement, adminDeleteAnnouncement
} from '@/api/announcement'
import {
  adminFetchResourcePage, adminAuditResource, resolveResourceFileUrl, RESOURCE_CATEGORIES
} from '@/api/resource'

const router = useRouter()
const route = useRoute()
const active = ref(typeof route.query.tab === 'string' && route.query.tab ? route.query.tab : 'dashboard')
const loaded = new Set()

const dashboard = ref(null)
const users = ref([])
const userTotal = ref(0)
const userQuery = reactive({ page: 1, size: 10, username: '', studentNo: '', status: null })

const posts = ref([])
const postTotal = ref(0)
const postQuery = reactive({ page: 1, size: 10, keyword: '', status: null, boardId: null })

const resources = ref([])
const resourceTotal = ref(0)
const resourceQuery = reactive({ page: 1, size: 10, keyword: '', auditStatus: null })

const boards = ref([])
const boardDialog = ref(false)
const boardForm = reactive({ id: null, name: '', description: '', icon: '', sort: 0, status: 1 })

const reports = ref([])
const reportDialog = ref(false)
const reportForm = reactive({ id: null, action: 'REJECT', remark: '', banDays: 0 })

const comments = ref([])
const attachments = ref([])
const messages = ref([])
const announcements = ref([])
const announcementDialog = ref(false)
const announcementForm = reactive({ id: null, title: '', content: '', isTop: 0, status: 1 })
const settings = reactive({})
const logs = ref([])
const resetRequests = ref([])
const tempPassword = ref('')
const tempPasswordVisible = ref(false)

function handleTabChange(name) {
  router.replace({ path: '/admin', query: { ...route.query, tab: name } })
  onTab(name)
}

watch(
  () => route.query.tab,
  (tab) => {
    if (typeof tab === 'string' && tab && tab !== active.value) {
      active.value = tab
      onTab(tab)
    }
  }
)

async function onTab(name) {
  if (loaded.has(name)) return
  loaded.add(name)
  if (name === 'dashboard') dashboard.value = await getDashboard()
  if (name === 'users') await loadUsers()
  if (name === 'posts') await loadPosts()
  if (name === 'resources') await loadResources()
  if (name === 'boards') boards.value = await adminListBoards()
  if (name === 'reports') reports.value = (await listReports({ page: 1, size: 50 })).records || []
  if (name === 'comments') comments.value = (await adminListComments({ page: 1, size: 50 })).records || []
  if (name === 'attachments') attachments.value = (await adminListAttachments({ page: 1, size: 50 })).records || []
  if (name === 'messages') messages.value = (await adminListMessages({ page: 1, size: 50 })).records || []
  if (name === 'announcements') announcements.value = await adminListAnnouncements()
  if (name === 'settings') Object.assign(settings, await getSettings())
  if (name === 'logs') logs.value = (await listLogs({ page: 1, size: 50 })).records || []
  if (name === 'resets') resetRequests.value = (await listPasswordResetRequests({ page: 1, size: 50 })).records || []
}

async function loadUsers() {
  const data = await listUsers(userQuery)
  users.value = data.records || []
  userTotal.value = Number(data.total || 0)
}

async function toggleUserStatus(row) {
  await updateUserStatus(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success('状态已更新')
  await loadUsers()
}

async function resetPassword(row) {
  tempPassword.value = await resetUserPassword(row.id)
  tempPasswordVisible.value = true
}

async function toggleRole(row) {
  await updateUserRole(row.id, row.role === 1 ? 0 : 1)
  ElMessage.success('角色已更新')
  await loadUsers()
}

async function removeUser(row) {
  await ElMessageBox.confirm(`确定删除用户 ${row.username} 吗？`, '提示', { type: 'warning' })
  await deleteUser(row.id)
  ElMessage.success('已删除')
  await loadUsers()
}

async function loadPosts() {
  const data = await adminListPosts(postQuery)
  posts.value = data.records || []
  postTotal.value = Number(data.total || 0)
}

async function audit(row, result) {
  let reason
  if (result === 'REJECT') {
    const res = await ElMessageBox.prompt('请输入驳回理由', '驳回帖子', {
      inputValidator: (value) => !!value || '驳回理由不能为空'
    })
    reason = res.value
  }
  await adminAuditPost(row.id, { result, reason })
  ElMessage.success(result === 'APPROVE' ? '已通过' : '已驳回')
  await loadPosts()
}

async function toggleTop(row) {
  await adminPostTop(row.id, !row.isTop)
  await loadPosts()
}

async function toggleEssence(row) {
  await adminPostEssence(row.id, !row.isEssence)
  await loadPosts()
}

async function changePostStatus(row, status) {
  try {
    if (status === 3) {
      await ElMessageBox.confirm(
        '下架后该用户的审核信用将清零，后续发帖需要重新审核。确定下架这篇帖子吗？',
        '下架确认',
        { type: 'warning' }
      )
    } else if (status === 1) {
      await ElMessageBox.confirm(
        '确定恢复这篇帖子吗？恢复后审核信用计数加 1。',
        '恢复确认',
        { type: 'warning' }
      )
    }
  } catch {
    return
  }
  await adminPostStatus(row.id, status)
  ElMessage.success(status === 3 ? '已下架，用户审核信用已清零' : '已恢复')
  await loadPosts()
}

async function removePost(row) {
  await ElMessageBox.confirm('确定删除这篇帖子吗？', '提示', { type: 'warning' })
  await adminDeletePost(row.id)
  ElMessage.success('已删除')
  await loadPosts()
}

function openPost(id) {
  router.push(`/post/${id}`)
}

async function loadResources() {
  const data = await adminFetchResourcePage(resourceQuery)
  resources.value = data.records || []
  resourceTotal.value = Number(data.total || 0)
}

async function auditResource(row, status) {
  await adminAuditResource(row.id, status)
  ElMessage.success(status === 1 ? '资源已通过' : status === 2 ? '资源已拒绝' : '资源已设为待审')
  await loadResources()
}

async function approveAllPending() {
  const data = await adminFetchResourcePage({ page: 1, size: 50, auditStatus: 0 })
  const list = data.records || []
  if (!list.length) {
    ElMessage.info('没有待审核资源')
    return
  }
  await ElMessageBox.confirm(`确定通过 ${list.length} 条待审核资源吗？`, '提示', { type: 'warning' })
  for (const row of list) {
    await adminAuditResource(row.id, 1)
  }
  ElMessage.success(`已通过 ${list.length} 条资源`)
  await loadResources()
}

function categoryLabel(id) {
  return RESOURCE_CATEGORIES.find((item) => item.value === id)?.label || '未分类'
}

function openBoardDialog(row) {
  Object.assign(boardForm, row || { id: null, name: '', description: '', icon: '', sort: 0, status: 1 })
  boardDialog.value = true
}

async function saveBoard() {
  const data = { name: boardForm.name, description: boardForm.description, icon: boardForm.icon, sort: boardForm.sort, status: boardForm.status }
  if (boardForm.id) await adminUpdateBoard(boardForm.id, data)
  else await adminCreateBoard(data)
  ElMessage.success('保存成功')
  boardDialog.value = false
  boards.value = await adminListBoards()
}

async function toggleBoard(row) {
  await adminBoardStatus(row.id, row.status === 1 ? 0 : 1)
  boards.value = await adminListBoards()
}

async function removeBoard(row) {
  await ElMessageBox.confirm('确定删除该板块吗？', '提示', { type: 'warning' })
  await adminDeleteBoard(row.id)
  ElMessage.success('已删除')
  boards.value = await adminListBoards()
}

function openReport(row) {
  Object.assign(reportForm, { id: row.id, action: 'REJECT', remark: '', banDays: 0 })
  reportDialog.value = true
}

async function submitReport() {
  await handleReport(reportForm.id, { action: reportForm.action, remark: reportForm.remark, banDays: reportForm.banDays })
  ElMessage.success('处理完成')
  reportDialog.value = false
  reports.value = (await listReports({ page: 1, size: 50 })).records || []
}

async function deleteComment(row) {
  await adminDeleteComment(row.id)
  comments.value = (await adminListComments({ page: 1, size: 50 })).records || []
}

async function restoreComment(row) {
  await adminRestoreComment(row.id)
  comments.value = (await adminListComments({ page: 1, size: 50 })).records || []
}

async function deleteAttachment(row) {
  await adminDeleteAttachment(row.id)
  attachments.value = (await adminListAttachments({ page: 1, size: 50 })).records || []
}

async function cleanupAttachments() {
  const removed = await adminCleanupAttachments()
  ElMessage.success(`清理了 ${removed} 个文件`)
  attachments.value = (await adminListAttachments({ page: 1, size: 50 })).records || []
}

async function replyMessage(row) {
  const { value } = await ElMessageBox.prompt('请输入回复内容', '回复留言', {
    inputType: 'textarea',
    inputValidator: (v) => !!v || '回复内容不能为空'
  })
  await adminReplyMessage(row.id, value)
  ElMessage.success('回复成功')
  messages.value = (await adminListMessages({ page: 1, size: 50 })).records || []
}

async function deleteMessage(row) {
  await adminDeleteMessage(row.id)
  messages.value = (await adminListMessages({ page: 1, size: 50 })).records || []
}

function openAnnouncementDialog(row) {
  Object.assign(announcementForm, row || { id: null, title: '', content: '', isTop: 0, status: 1 })
  announcementDialog.value = true
}

async function saveAnnouncement() {
  const data = { title: announcementForm.title, content: announcementForm.content, isTop: announcementForm.isTop, status: 1 }
  if (announcementForm.id) await adminUpdateAnnouncement(announcementForm.id, data)
  else await adminCreateAnnouncement(data)
  ElMessage.success('保存成功')
  announcementDialog.value = false
  announcements.value = await adminListAnnouncements()
}

async function removeAnnouncement(row) {
  await ElMessageBox.confirm('确定删除该公告吗？', '提示', { type: 'warning' })
  await adminDeleteAnnouncement(row.id)
  announcements.value = await adminListAnnouncements()
}

async function saveSettings() {
  Object.assign(settings, await updateSettings(settings))
  ElMessage.success('设置已保存')
}

async function handleReset(row, action) {
  const temp = await handlePasswordResetRequest(row.id, { action, remark: action === 'RESET' ? '管理员重置' : '管理员拒绝' })
  if (temp) {
    tempPassword.value = temp
    tempPasswordVisible.value = true
  } else {
    ElMessage.success('已拒绝')
  }
  resetRequests.value = (await listPasswordResetRequests({ page: 1, size: 50 })).records || []
}

async function exportCsv(type) {
  const token = localStorage.getItem('token')
  const response = await fetch(`/api/admin/export/${type}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {}
  })
  if (!response.ok) {
    ElMessage.error('导出失败')
    return
  }
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = type === 'users' ? 'users.csv' : 'posts.csv'
  link.click()
  URL.revokeObjectURL(url)
}

onMounted(async () => {
  if (active.value === 'dashboard') {
    dashboard.value = await getDashboard()
  } else {
    await onTab(active.value)
  }
})
</script>

<style scoped>
.admin-page { max-width: 1280px; margin: 0 auto; }
.stat-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.stat-label { color: #909399; font-size: 13px; }
.stat-value { font-size: 28px; font-weight: 700; margin-top: 8px; }
.stat-value.warning { color: #e6a23c; }
.stat-value.danger { color: #f56c6c; }
.export-row { margin-top: 20px; }
.filter-row { display: flex; gap: 10px; margin-bottom: 16px; flex-wrap: wrap; }
.pager { margin-top: 16px; justify-content: flex-end; }
.settings-form { max-width: 640px; }
.form-tip { width: 100%; color: #909399; font-size: 12px; line-height: 1.5; margin-top: 4px; }
@media (max-width: 900px) { .stat-grid { grid-template-columns: 1fr 1fr; } }
</style>
