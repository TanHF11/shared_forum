-- ============================================================================
-- 资源共享论坛系统 数据库初始化脚本
-- 数据库：MySQL 8.0+
-- 字符集：utf8mb4 / utf8mb4_0900_ai_ci
-- 说明：
--   1. 按外键依赖顺序建表，可整体执行；
--   2. 使用 CREATE TABLE IF NOT EXISTS，重复执行不会清空已有数据；
--   3. 删除策略：
--        - 内容表（user/post/comment/message/board）一律软删除；
--        - 帖子被物理清理时，附件、回帖、点赞、收藏级联删除；
--        - 用户被内容引用时禁止物理删除（ON DELETE RESTRICT）；
--   4. CHECK 约束在 MySQL 8.0.16 及以上才真正生效，低版本会忽略。
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `shared_forum`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `shared_forum`;

SET NAMES utf8mb4;

-- ============================================================================
-- 1. 用户表
-- ============================================================================
CREATE TABLE IF NOT EXISTS `user` (
  `id`                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `student_no`          CHAR(10)        NOT NULL                COMMENT '学号，10位数字，唯一',
  `username`            VARCHAR(20)     NOT NULL                COMMENT '登录用户名，4-20位，禁止纯10位数字',
  `password`            CHAR(60)        NOT NULL                COMMENT 'BCrypt 加密后的密码',
  `nickname`            VARCHAR(20)     NOT NULL                COMMENT '昵称',
  `avatar`              VARCHAR(255)    DEFAULT NULL            COMMENT '头像相对路径',
  `major`               VARCHAR(50)     DEFAULT NULL            COMMENT '专业',
  `grade`               VARCHAR(10)     DEFAULT NULL            COMMENT '年级，如 2023',
  `contact`             VARCHAR(50)     DEFAULT NULL            COMMENT '联系方式（QQ/微信/手机）',
  `signature`           VARCHAR(200)    DEFAULT NULL            COMMENT '个性签名',
  `role`                TINYINT         NOT NULL DEFAULT 0      COMMENT '角色：0普通用户 1管理员',
  `status`              TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：0禁用 1正常 2已注销',
  `approved_post_count` INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '已通过审核的帖子数，只增不减',
  `last_login_at`       DATETIME        DEFAULT NULL            COMMENT '最后登录时间',
  `created_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  `updated_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_student_no` (`student_no`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_status_created` (`status`, `created_at`),
  CONSTRAINT `chk_student_no` CHECK (`student_no` REGEXP '^[0-9]{10}$')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

-- ============================================================================
-- 2. 板块表
-- ============================================================================
CREATE TABLE IF NOT EXISTS `board` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '板块ID',
  `name`        VARCHAR(30)     NOT NULL                COMMENT '板块名称',
  `description` VARCHAR(200)    DEFAULT NULL            COMMENT '板块简介',
  `icon`        VARCHAR(255)    DEFAULT NULL            COMMENT '板块图标路径或图标名',
  `sort`        INT             NOT NULL DEFAULT 0      COMMENT '排序值，升序排列',
  `post_count`  INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '帖子数（冗余统计，可用实时 count 替代）',
  `status`      TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：0隐藏 1显示',
  `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`),
  KEY `idx_status_sort` (`status`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='板块表';

-- ============================================================================
-- 3. 帖子表
-- ============================================================================
CREATE TABLE IF NOT EXISTS `post` (
  `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '帖子ID',
  `board_id`        BIGINT UNSIGNED NOT NULL                COMMENT '所属板块ID',
  `user_id`         BIGINT UNSIGNED NOT NULL                COMMENT '作者ID',
  `title`           VARCHAR(100)    NOT NULL                COMMENT '标题',
  `content`         MEDIUMTEXT      NOT NULL                COMMENT '正文，纯文本或 Markdown，渲染时需防 XSS',
  `tags`            VARCHAR(200)    DEFAULT NULL            COMMENT '标签，逗号分隔，如“期末,复习”',
  `status`          TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：0待审核 1已发布 2已驳回 3已下架 4已删除',
  `reject_reason`   VARCHAR(200)    DEFAULT NULL            COMMENT '驳回理由',
  `is_top`          TINYINT         NOT NULL DEFAULT 0      COMMENT '是否置顶：0否 1是',
  `is_essence`      TINYINT         NOT NULL DEFAULT 0      COMMENT '是否加精：0否 1是',
  `view_count`      INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '浏览量',
  `like_count`      INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '点赞数（冗余）',
  `favorite_count`  INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '收藏数（冗余）',
  `comment_count`   INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '回帖数（冗余）',
  `last_comment_at` DATETIME        DEFAULT NULL            COMMENT '最后回帖时间，用于排序',
  `created_at`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  `updated_at`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_board_status_created` (`board_id`, `status`, `created_at`),
  KEY `idx_user_status_created`  (`user_id`, `status`, `created_at`),
  KEY `idx_status_top_created`   (`status`, `is_top`, `created_at`),
  KEY `idx_status_last_comment`  (`status`, `last_comment_at`),
  KEY `idx_status_created`       (`status`, `created_at`),
  CONSTRAINT `fk_post_board` FOREIGN KEY (`board_id`) REFERENCES `board` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_post_user`  FOREIGN KEY (`user_id`)  REFERENCES `user`  (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='帖子表';

-- 帖子量变大后可选用中文全文索引（替换 LIKE '%关键词%' 查询）
-- ALTER TABLE `post` ADD FULLTEXT KEY `ft_title_content` (`title`, `content`) WITH PARSER ngram;

-- ============================================================================
-- 4. 帖子附件表
-- ============================================================================
CREATE TABLE IF NOT EXISTS `post_attachment` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '附件ID',
  `post_id`        BIGINT UNSIGNED NOT NULL                COMMENT '所属帖子ID',
  `uploader_id`    BIGINT UNSIGNED NOT NULL                COMMENT '上传者ID（冗余，便于鉴权）',
  `original_name`  VARCHAR(255)    NOT NULL                COMMENT '原始文件名，下载时还原',
  `stored_name`    VARCHAR(100)    NOT NULL                COMMENT '磁盘文件名：UUID.扩展名',
  `file_path`      VARCHAR(500)    NOT NULL                COMMENT '相对路径，如 /upload/post/2026/11/uuid.pdf',
  `file_url`       VARCHAR(500)    DEFAULT NULL            COMMENT '外链地址，预留给 OSS/MinIO',
  `file_size`      BIGINT UNSIGNED NOT NULL                COMMENT '文件大小（字节）',
  `file_type`      VARCHAR(20)     NOT NULL                COMMENT '扩展名，小写，如 pdf/zip',
  `mime_type`      VARCHAR(100)    DEFAULT NULL            COMMENT 'MIME 类型',
  `file_hash`      CHAR(64)        DEFAULT NULL            COMMENT 'SHA-256，用于秒传/去重（可选）',
  `download_count` INT UNSIGNED    NOT NULL DEFAULT 0      COMMENT '下载次数',
  `status`         TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1正常 0已删除',
  `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stored_name` (`stored_name`),
  KEY `idx_post_status` (`post_id`, `status`),
  KEY `idx_uploader` (`uploader_id`),
  KEY `idx_hash` (`file_hash`),
  CONSTRAINT `fk_att_post` FOREIGN KEY (`post_id`)     REFERENCES `post` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_att_user` FOREIGN KEY (`uploader_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='帖子附件表';

-- ============================================================================
-- 5. 回帖表（两级：parent_id=0 主楼层，非 0 楼中楼）
-- ============================================================================
CREATE TABLE IF NOT EXISTS `comment` (
  `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '回帖ID',
  `post_id`          BIGINT UNSIGNED NOT NULL                COMMENT '所属帖子ID',
  `user_id`          BIGINT UNSIGNED NOT NULL                COMMENT '回帖人ID',
  `parent_id`        BIGINT UNSIGNED NOT NULL DEFAULT 0      COMMENT '父楼层ID：0主楼层，非0楼中楼',
  `reply_to_user_id` BIGINT UNSIGNED DEFAULT NULL            COMMENT '被回复用户ID，用于 @ 显示',
  `floor_no`         INT UNSIGNED    DEFAULT NULL            COMMENT '楼层号，仅主楼层有值，楼中楼为 NULL',
  `content`          TEXT            NOT NULL                COMMENT '回帖内容',
  `status`           TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1正常 0已删除',
  `created_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '回帖时间',
  `updated_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_floor` (`post_id`, `floor_no`),
  KEY `idx_post_parent_created` (`post_id`, `parent_id`, `created_at`),
  KEY `idx_user_created` (`user_id`, `created_at`),
  KEY `idx_status_created` (`status`, `created_at`),
  CONSTRAINT `fk_comment_post` FOREIGN KEY (`post_id`) REFERENCES `post` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_comment_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='回帖表';

-- 注意：parent_id 用 0 作哨兵值，因此不能加自引用外键。
-- uk_post_floor 依赖 MySQL 唯一索引允许多个 NULL 的特性，楼中楼统一 floor_no=NULL。

-- ============================================================================
-- 6. 帖子点赞表（物理删除，不做软删除）
-- ============================================================================
CREATE TABLE IF NOT EXISTS `post_like` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`    BIGINT UNSIGNED NOT NULL                COMMENT '点赞用户ID',
  `post_id`    BIGINT UNSIGNED NOT NULL                COMMENT '被点赞帖子ID',
  `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_post` (`user_id`, `post_id`),
  KEY `idx_post` (`post_id`),
  CONSTRAINT `fk_like_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_like_post` FOREIGN KEY (`post_id`) REFERENCES `post` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='帖子点赞表';

-- ============================================================================
-- 7. 帖子收藏表（物理删除，不做软删除）
-- ============================================================================
CREATE TABLE IF NOT EXISTS `post_favorite` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`    BIGINT UNSIGNED NOT NULL                COMMENT '收藏用户ID',
  `post_id`    BIGINT UNSIGNED NOT NULL                COMMENT '被收藏帖子ID',
  `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_post` (`user_id`, `post_id`),
  KEY `idx_user_created` (`user_id`, `created_at`),
  KEY `idx_post` (`post_id`),
  CONSTRAINT `fk_fav_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_fav_post` FOREIGN KEY (`post_id`) REFERENCES `post` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='帖子收藏表';

-- ============================================================================
-- 8. 举报表（target_type + target_id 多态关联，无物理外键）
-- ============================================================================
CREATE TABLE IF NOT EXISTS `report` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '举报ID',
  `reporter_id`   BIGINT UNSIGNED NOT NULL                COMMENT '举报人ID',
  `target_type`   TINYINT         NOT NULL                COMMENT '对象类型：1帖子 2回帖',
  `target_id`     BIGINT UNSIGNED NOT NULL                COMMENT '被举报对象ID',
  `reason`        TINYINT         NOT NULL                COMMENT '理由：1广告 2违规内容 3侵权 4重复 5其他',
  `detail`        VARCHAR(500)    DEFAULT NULL            COMMENT '补充说明',
  `status`        TINYINT         NOT NULL DEFAULT 0      COMMENT '状态：0待处理 1已处理 2已驳回',
  `handler_id`    BIGINT UNSIGNED DEFAULT NULL            COMMENT '处理人ID',
  `handle_remark` VARCHAR(200)    DEFAULT NULL            COMMENT '处理说明',
  `handled_at`    DATETIME        DEFAULT NULL            COMMENT '处理时间',
  `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '举报时间',
  PRIMARY KEY (`id`),
  KEY `idx_status_created` (`status`, `created_at`),
  KEY `idx_target` (`target_type`, `target_id`),
  KEY `idx_reporter_target` (`reporter_id`, `target_type`, `target_id`, `created_at`),
  KEY `idx_handler` (`handler_id`),
  CONSTRAINT `fk_report_reporter` FOREIGN KEY (`reporter_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_report_handler`  FOREIGN KEY (`handler_id`)  REFERENCES `user` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='举报表';

-- ============================================================================
-- 9. 留言板表（parent_id=0 用户留言，非 0 管理员回复）
-- ============================================================================
CREATE TABLE IF NOT EXISTS `message` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '留言ID',
  `user_id`    BIGINT UNSIGNED NOT NULL                COMMENT '留言人ID（管理员回复时即管理员ID）',
  `parent_id`  BIGINT UNSIGNED NOT NULL DEFAULT 0      COMMENT '0用户留言，非0被回复的留言ID',
  `content`    VARCHAR(1000)   NOT NULL                COMMENT '留言内容',
  `status`     TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1正常 0已删除',
  `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '留言时间',
  PRIMARY KEY (`id`),
  KEY `idx_parent_created` (`parent_id`, `created_at`),
  KEY `idx_user_created` (`user_id`, `created_at`),
  CONSTRAINT `fk_message_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='留言板表';

-- ============================================================================
-- 以下 3 张为可选表，按开发进度决定是否保留
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 10. 站内通知表（可选）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `notice` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '通知ID',
  `user_id`    BIGINT UNSIGNED NOT NULL                COMMENT '接收人ID',
  `type`       TINYINT         NOT NULL                COMMENT '类型：1被回复 2审核结果 3举报结果 4系统',
  `title`      VARCHAR(100)    NOT NULL                COMMENT '标题',
  `content`    VARCHAR(500)    NOT NULL                COMMENT '内容',
  `biz_id`     BIGINT UNSIGNED DEFAULT NULL            COMMENT '关联业务ID（帖子/回帖）',
  `is_read`    TINYINT         NOT NULL DEFAULT 0      COMMENT '0未读 1已读',
  `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_read_created` (`user_id`, `is_read`, `created_at`),
  CONSTRAINT `fk_notice_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站内通知表';

-- ---------------------------------------------------------------------------
-- 11. 附件下载记录表（可选）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `download_record` (
  `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`          BIGINT UNSIGNED NOT NULL                COMMENT '下载用户ID',
  `attachment_id`    BIGINT UNSIGNED NOT NULL                COMMENT '附件ID',
  `post_id`          BIGINT UNSIGNED NOT NULL                COMMENT '帖子ID（冗余，便于跳转）',
  `download_times`   INT UNSIGNED    NOT NULL DEFAULT 1      COMMENT '累计下载次数',
  `last_download_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最近下载时间',
  `created_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '首次下载时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_attachment` (`user_id`, `attachment_id`),
  KEY `idx_user_time` (`user_id`, `last_download_at`),
  KEY `idx_attachment` (`attachment_id`),
  CONSTRAINT `fk_dr_user`       FOREIGN KEY (`user_id`)       REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_dr_attachment` FOREIGN KEY (`attachment_id`) REFERENCES `post_attachment` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='附件下载记录表';

-- ---------------------------------------------------------------------------
-- 12. 管理员操作日志表（可选）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `operation_log` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `admin_id`    BIGINT UNSIGNED NOT NULL                COMMENT '操作人ID',
  `action`      VARCHAR(50)     NOT NULL                COMMENT '动作，如 BAN_USER/DELETE_POST',
  `target_type` VARCHAR(30)     DEFAULT NULL            COMMENT '对象类型',
  `target_id`   BIGINT UNSIGNED DEFAULT NULL            COMMENT '对象ID',
  `detail`      VARCHAR(500)    DEFAULT NULL            COMMENT '操作详情',
  `ip`          VARCHAR(45)     DEFAULT NULL            COMMENT '操作IP，兼容 IPv6',
  `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_admin_created` (`admin_id`, `created_at`),
  KEY `idx_action_created` (`action`, `created_at`),
  CONSTRAINT `fk_log_admin` FOREIGN KEY (`admin_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='管理员操作日志表';

-- ============================================================================
-- 补充表：功能清单中有、但上一版表结构遗漏的 3 张表
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 13. 公告表
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `announcement` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `publisher_id` BIGINT UNSIGNED NOT NULL                COMMENT '发布人ID',
  `title`        VARCHAR(100)    NOT NULL                COMMENT '标题',
  `content`      TEXT            NOT NULL                COMMENT '正文',
  `is_top`       TINYINT         NOT NULL DEFAULT 0      COMMENT '是否置顶：0否 1是',
  `status`       TINYINT         NOT NULL DEFAULT 1      COMMENT '状态：1显示 0隐藏/删除',
  `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  `updated_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status_top_created` (`status`, `is_top`, `created_at`),
  CONSTRAINT `fk_ann_publisher` FOREIGN KEY (`publisher_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='公告表';

-- ---------------------------------------------------------------------------
-- 14. 系统配置表（键值对，支撑后台参数设置）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_config` (
  `config_key`   VARCHAR(50)  NOT NULL COMMENT '配置键',
  `config_value` VARCHAR(500) NOT NULL COMMENT '配置值',
  `description`  VARCHAR(200) DEFAULT NULL COMMENT '配置说明',
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统配置表';

-- ---------------------------------------------------------------------------
-- 15. 密码重置申请表
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `password_reset_request` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '申请ID',
  `student_no`    CHAR(10)        NOT NULL                COMMENT '学号',
  `username`      VARCHAR(20)     NOT NULL                COMMENT '用户名',
  `contact`       VARCHAR(50)     DEFAULT NULL            COMMENT '联系方式',
  `reason`        VARCHAR(200)    DEFAULT NULL            COMMENT '申请说明',
  `status`        TINYINT         NOT NULL DEFAULT 0      COMMENT '状态：0待处理 1已重置 2已拒绝',
  `handler_id`    BIGINT UNSIGNED DEFAULT NULL            COMMENT '处理人ID',
  `handle_remark` VARCHAR(200)    DEFAULT NULL            COMMENT '处理说明',
  `handled_at`    DATETIME        DEFAULT NULL            COMMENT '处理时间',
  `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  PRIMARY KEY (`id`),
  KEY `idx_status_created` (`status`, `created_at`),
  KEY `idx_student_no` (`student_no`),
  KEY `idx_handler` (`handler_id`),
  CONSTRAINT `fk_prr_handler` FOREIGN KEY (`handler_id`) REFERENCES `user` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='密码重置申请表';

-- ============================================================================
-- 16. 资源表（资源模块）
-- ============================================================================
CREATE TABLE IF NOT EXISTS `resource` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title`         VARCHAR(100)    NOT NULL                COMMENT '标题',
  `description`   TEXT            DEFAULT NULL            COMMENT '描述',
  `category_id`   BIGINT UNSIGNED NOT NULL                COMMENT '分类ID',
  `user_id`       BIGINT UNSIGNED NOT NULL                COMMENT '发布者ID',
  `file_url`      VARCHAR(500)    NOT NULL                COMMENT '文件路径',
  `audit_status`  TINYINT         NOT NULL DEFAULT 0      COMMENT '审核状态：0待审 1通过 2拒绝',
  `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `is_deleted`    TINYINT         NOT NULL DEFAULT 0      COMMENT '0未删除 1已删除',
  PRIMARY KEY (`id`),
  KEY `idx_status_deleted_time` (`audit_status`, `is_deleted`, `create_time`),
  KEY `idx_category_status` (`category_id`, `audit_status`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='资源表';

-- ============================================================================
-- 初始化数据
-- ============================================================================

-- 管理员账号：学号 0000000001 / 用户名 admin / 密码 123456
-- 接口测试账号：学号 2023000001 / 用户名 student / 密码 123456（上线前请删除）
-- 以下哈希由 BCrypt(strength=10) 生成，$2b$ 前缀在 Spring Security 5.0+ / 6.x 中可直接校验；
-- 若登录失败，请用 new BCryptPasswordEncoder().encode("123456") 重新生成后替换
INSERT IGNORE INTO `user`
  (`student_no`, `username`, `password`, `nickname`, `major`, `grade`, `role`, `status`, `approved_post_count`)
VALUES
  ('0000000001', 'admin',   '$2b$10$l.0wzxnody.MF6a.oPhypOuO/2TgvAEiIr1s6QQsak4FTC3GtXuSe', '系统管理员', NULL, NULL, 1, 1, 0),
  ('2023000001', 'student', '$2b$10$l.0wzxnody.MF6a.oPhypOuO/2TgvAEiIr1s6QQsak4FTC3GtXuSe', '测试同学',   '计算机科学与技术', '2023', 0, 1, 0);

-- 默认板块
INSERT IGNORE INTO `board` (`name`, `description`, `sort`, `status`) VALUES
  ('课程学习', '课件、实验指导、复习资料',       1, 1),
  ('编程开发', '代码、工具、技术问题',           2, 1),
  ('考研考证', '考研、四六级、证书资料',         3, 1),
  ('校园生活', '二手、失物招领、日常交流',       4, 1);

-- 系统默认参数（后台“参数设置”读取/修改）
INSERT IGNORE INTO `sys_config` (`config_key`, `config_value`, `description`) VALUES
  ('register_enabled',     'true',  '是否开放注册'),
  ('upload_max_size_mb',   '20',    '单文件大小上限（MB）'),
  ('upload_allowed_ext',   'pdf,doc,docx,ppt,pptx,xls,xlsx,zip,rar,7z,txt,md,jpg,jpeg,png,gif,webp', '允许上传的扩展名'),
  ('post_audit_enabled',   'true',  '是否启用新人发帖审核'),
  ('post_audit_threshold', '3',     '新用户前 N 帖需要审核');

-- ============================================================================
-- 验证 SQL（按需取消注释执行）
-- ============================================================================

-- 查看所有表及注释
-- SELECT TABLE_NAME, TABLE_COMMENT FROM information_schema.TABLES
-- WHERE TABLE_SCHEMA = 'shared_forum' ORDER BY TABLE_NAME;

-- 查看建表语句
-- SHOW CREATE TABLE `post`;

-- 验证楼中楼不占用楼层号（应可连续插入多条 floor_no=NULL 的记录）
-- INSERT INTO `comment` (post_id, user_id, parent_id, floor_no, content)
-- VALUES (1, 1, 1, NULL, '楼中楼A'), (1, 1, 1, NULL, '楼中楼B');

-- 验证收藏唯一约束（第二条应报 Duplicate entry）
-- INSERT INTO `post_favorite` (user_id, post_id) VALUES (1, 1), (1, 1);

-- 统计各表数据量
-- SELECT 'user' AS tbl, COUNT(*) AS cnt FROM `user`
-- UNION ALL SELECT 'post', COUNT(*) FROM `post`
-- UNION ALL SELECT 'comment', COUNT(*) FROM `comment`
-- UNION ALL SELECT 'post_attachment', COUNT(*) FROM `post_attachment`;

-- ============================================================================
-- 危险操作：清空并重建数据库（仅在需要彻底重置时手动执行）
-- ============================================================================
-- DROP DATABASE IF EXISTS `shared_forum`;
