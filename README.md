# 资源共享论坛系统

基于 Spring Boot 3 + Vue 3 的前后端分离资源共享论坛，面向校园场景，提供资料发布、帖子讨论、附件下载、点赞收藏、举报处理、后台管理等功能。

- 后端：Spring Boot 3、Spring Security、JWT、MyBatis-Plus、MySQL 8
- 前端：Vue 3、Vite、Element Plus、Axios、Vue Router
- 数据库：MySQL 8，`schema.sql` 包含 16 张表及初始化数据

## 功能模块

| 模块 | 功能 |
|---|---|
| 用户 | 注册、用户名/学号登录、JWT、个人资料、头像、修改密码、注销 |
| 板块 | 板块列表与详情、后台增删改、显示隐藏、排序 |
| 帖子 | 列表、搜索、热门/最新/最新回复、详情、发布、编辑、删除 |
| 审核 | 普通用户前 N 帖待审核，管理员通过/驳回；置顶、加精、下架、恢复；信用计数随审核状态增减 |
| 互动 | 两级回帖、回复楼层、点赞、收藏、举报 |
| 附件 | 上传、下载、预览、删除、下载计数、下载记录、孤儿文件清理 |
| 留言 | 公开留言板、发布留言、管理员回复、删除 |
| 公告 | 前台公告列表、后台增删改 |
| 通知 | 审核结果、回帖、举报处理通知，未读数与已读状态 |
| 资源 | 资源发布、文件上传、分类筛选、分页、审核 |
| 后台 | 概览、用户、帖子、板块、资源审核、回帖、附件、举报、留言、公告、参数、日志、密码重置、CSV 导出 |

## 项目结构

```text
shared_forum/
├── backend/                         Spring Boot 后端
│   ├── pom.xml
│   └── src/main/java/com/sharedforum/
│       ├── common/                  Result、PageResult、异常、上下文
│       ├── config/                  Security、CORS、MyBatis-Plus、Jackson
│       ├── controller/              用户端接口
│       ├── controller/admin/        管理端接口
│       ├── dto/                     请求 DTO
│       ├── entity/                  数据库实体
│       ├── mapper/                  MyBatis-Plus Mapper
│       ├── security/                JWT 签发与认证过滤器
│       ├── service/                 业务服务
│       └── vo/                      响应 VO
│
├── frontend/                        Vue 3 + Vite 前端
│   ├── src/api/                     接口封装
│   ├── src/router/                  路由与权限守卫
│   ├── src/stores/                  登录状态
│   ├── src/styles/index.scss        全局视觉系统与 Element Plus 主题
│   ├── src/utils/request.js         Axios 封装
│   └── src/views/                   页面
│
├── schema.sql                       数据库初始化脚本
├── .gitignore
└── README.md
```

## 快速开始

### 1. 初始化数据库

```bash
mysql -uroot -p < schema.sql
```

脚本会创建 `shared_forum` 数据库、16 张表、默认账号、4 个板块和系统参数。

默认账号：

| 角色 | 用户名 | 学号 | 密码 |
|---|---|---|---|
| 管理员 | `admin` | `0000000001` | `123456` |
| 普通用户 | `student` | `2023000001` | `123456` |

> 首次部署后请修改默认密码，并在生产环境更换 `JWT_SECRET`。

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run
```

- 后端：<http://localhost:8080>
- Swagger UI：<http://localhost:8080/swagger-ui.html>
- OpenAPI JSON：<http://localhost:8080/v3/api-docs>

打包运行：

```bash
mvn clean package
java -jar target/shared-forum-backend-0.0.1-SNAPSHOT.jar
```

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

- 前端：<http://localhost:5173>
- 生产构建：`npm run build`

Vite 已代理 `/api` 和 `/uploads` 到 `http://localhost:8080`。

## 局域网访问

Vite 默认监听 `0.0.0.0`，后端默认监听所有网卡。假设本机 IPv4 为 `192.168.1.100`：

```text
前端：http://192.168.1.100:5173
后端：http://192.168.1.100:8080
```

其他电脑访问时不要使用 `localhost`。如无法访问，请检查 Windows 防火墙是否放行 5173 和 8080 端口。

## 主要配置

`backend/src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/shared_forum?...
    username: root
    password: 123456

app:
  upload:
    dir: ./uploads
  jwt:
    secret: ${JWT_SECRET:...}
    expiration-seconds: ${JWT_EXPIRATION_SECONDS:86400}
  cors:
    allowed-origin-patterns: ${CORS_ALLOWED_ORIGIN_PATTERNS:*}
```

常用环境变量：

| 变量 | 说明 |
|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | 数据库地址 |
| `DB_USERNAME` / `DB_PASSWORD` | 数据库账号 |
| `JWT_SECRET` | JWT 密钥，生产必须覆盖，至少 32 字节 |
| `JWT_EXPIRATION_SECONDS` | token 有效期，默认 86400 秒 |
| `UPLOAD_DIR` | 文件上传目录 |
| `CORS_ALLOWED_ORIGIN_PATTERNS` | 跨域来源，生产建议改为具体域名 |

## 主要接口

### 认证与用户

```text
POST /api/auth/register
POST /api/auth/login
GET  /api/auth/me
POST /api/auth/logout
POST /api/auth/password-reset-requests

GET/PUT /api/users/me
PUT     /api/users/me/password
POST    /api/users/me/avatar
DELETE  /api/users/me
GET     /api/users/{id}
GET     /api/users/me/posts|favorites|likes|comments|reports|downloads
```

### 板块与帖子

```text
GET  /api/boards
GET  /api/boards/{id}
GET  /api/posts
GET  /api/posts/{id}
POST /api/posts
PUT  /api/posts/{id}
DELETE /api/posts/{id}
GET  /api/posts/{postId}/comments
POST /api/posts/{postId}/comments
PUT  /api/comments/{id}
DELETE /api/comments/{id}
```

### 互动与附件

```text
POST/DELETE /api/posts/{id}/like
POST/DELETE /api/posts/{id}/favorite
POST /api/reports
POST /api/posts/{postId}/attachments
DELETE /api/attachments/{id}
GET /api/attachments/{id}/download
GET /api/attachments/{id}/preview
```

### 留言、公告、通知

```text
GET/POST /api/messages
DELETE   /api/messages/{id}
GET      /api/announcements
GET      /api/notices
PUT      /api/notices/{id}/read
PUT      /api/notices/read-all
```

### 管理端

```text
GET  /api/admin/dashboard
GET  /api/admin/users
PUT  /api/admin/users/{id}/status|password|role
DELETE /api/admin/users/{id}
GET/POST/PUT/DELETE /api/admin/posts/**
PUT  /api/admin/posts/{id}/audit|top|essence|status
GET/POST/PUT/DELETE /api/admin/boards/**
GET/DELETE /api/admin/comments/**
GET/DELETE /api/admin/attachments/**
POST /api/admin/attachments/cleanup
GET  /api/admin/reports
PUT  /api/admin/reports/{id}/handle
GET/POST/DELETE /api/admin/messages/**
GET/POST/PUT/DELETE /api/admin/announcements/**
GET/PUT /api/admin/settings
GET  /api/admin/logs
GET/PUT /api/admin/password-reset-requests/**
GET  /api/admin/export/users|posts
```

## 安全与业务规则

- JWT 无状态认证，`Authorization: Bearer <token>`。
- `/api/admin/**` 与审核接口要求管理员角色。
- 普通用户前 `post_audit_threshold` 篇帖子进入待审核，管理员直接发布。
- 信用计数规则：审核通过/直接发布 `+1`；驳回、删除已计数帖子 `-1`；已发布帖子因违规下架时信用计数清零；恢复上架 `+1`；最低为 `0`。
- 信用计数降至阈值以下后，后续发帖重新进入人工审核；违规下架后按新用户规则重新累计通过审核的帖子数（默认 3 帖）。
- 审核使用条件更新，避免重复点击重复计数；下架/删除只对已计入信用的帖子扣减，避免重复扣分。
- 资源发布后默认为待审核，资源中心只展示 `audit_status = 1` 的记录；管理员在后台“资源审核”中通过后即可显示。
- 点赞、收藏使用唯一索引与幂等判断。
- 举报同一用户对同一目标 24 小时内只能提交一次。
- 文件上传限制扩展名、UUID 重命名、单文件 20MB、单帖最多 5 个附件。
- 帖子、回帖、留言、附件、用户注销使用软删除或状态标记。

## 前端页面

| 路由 | 页面 |
|---|---|
| `/` | 首页、板块、公告、帖子列表、搜索、分页 |
| `/login`、`/register` | 登录、注册、密码重置申请 |
| `/post/create`、`/post/:id/edit` | 发布、编辑帖子 |
| `/post/:id` | 帖子详情、附件、点赞收藏、举报、两级回帖 |
| `/user` | 个人中心：资料、密码、我的帖子/收藏/点赞/回帖/举报/下载/通知 |
| `/messages` | 留言板 |
| `/resource`、`/resource/publish` | 资源中心、发布资源 |
| `/admin` | 后台管理 |

## UI 设计

- 前台采用顶部导航 + 内容区 + 页脚布局。
- 后台采用独立侧边栏 + 顶部栏 + 内容区布局，通过 `/admin?tab=users` 等查询参数切换模块。
- 主色：科技蓝 `#409EFF`；辅助色：护眼绿 `#67C23A`。
- 页面背景：浅灰 `#F5F7FA`；卡片：白色、16px 圆角、柔和阴影、悬浮抬升。
- 全局字体、间距、Element Plus 组件主题统一在 `frontend/src/styles/index.scss` 中维护。
- 后台侧边栏包含数据概览、用户、帖子、资源审核、板块、举报、回帖、附件、留言、公告、参数、日志、密码申请。

## 已验证内容

- `mvn test`、`mvn package` 通过
- `npm run build` 通过
- 真实 MySQL 联调通过：注册登录、发帖审核、回帖、点赞收藏、附件上传下载、留言回复、公告、举报处理、后台管理、CSV 导出
- 局域网登录/注册 CORS 已验证

## 可选增强

- 回帖点赞（`comment_like` 表）
- 敏感词管理（`sensitive_word` 表）
- Redis 缓存、refresh token、token 黑名单
- MinIO/OSS 对象存储、文件病毒扫描
- 封禁到期时间、更严格的审核状态机

## 说明

仓库只保留本 `README.md` 作为 Markdown 文档；需求、接口、开题报告等本地 `.md` 文件已通过 `.gitignore` 排除，不上传到仓库。
