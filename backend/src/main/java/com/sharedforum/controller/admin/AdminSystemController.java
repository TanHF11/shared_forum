package com.sharedforum.controller.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.sharedforum.common.PageResult;
import com.sharedforum.common.Result;
import com.sharedforum.dto.AnnouncementSaveRequest;
import com.sharedforum.dto.PasswordResetHandleRequest;
import com.sharedforum.dto.SettingsRequest;
import com.sharedforum.entity.OperationLog;
import com.sharedforum.entity.PasswordResetRequest;
import com.sharedforum.entity.Post;
import com.sharedforum.entity.User;
import com.sharedforum.mapper.PostMapper;
import com.sharedforum.mapper.UserMapper;
import com.sharedforum.service.AnnouncementService;
import com.sharedforum.service.DashboardService;
import com.sharedforum.service.OperationLogService;
import com.sharedforum.service.PasswordResetService;
import com.sharedforum.service.SysConfigService;
import com.sharedforum.vo.AnnouncementVO;
import com.sharedforum.vo.DashboardVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 后台系统管理：概览、公告、参数、日志、密码重置申请、导出。
 */
@Tag(name = "后台-系统", description = "概览、公告、参数、日志、导出")
@PreAuthorize("hasRole('ADMIN')")
@RestController
@RequestMapping("/api/admin")
public class AdminSystemController {

    private final DashboardService dashboardService;
    private final AnnouncementService announcementService;
    private final SysConfigService sysConfigService;
    private final OperationLogService operationLogService;
    private final PasswordResetService passwordResetService;
    private final UserMapper userMapper;
    private final PostMapper postMapper;

    public AdminSystemController(DashboardService dashboardService,
                                 AnnouncementService announcementService,
                                 SysConfigService sysConfigService,
                                 OperationLogService operationLogService,
                                 PasswordResetService passwordResetService,
                                 UserMapper userMapper,
                                 PostMapper postMapper) {
        this.dashboardService = dashboardService;
        this.announcementService = announcementService;
        this.sysConfigService = sysConfigService;
        this.operationLogService = operationLogService;
        this.passwordResetService = passwordResetService;
        this.userMapper = userMapper;
        this.postMapper = postMapper;
    }

    @Operation(summary = "数据概览")
    @GetMapping("/dashboard")
    public Result<DashboardVO> dashboard() {
        return Result.success(dashboardService.overview());
    }

    @Operation(summary = "公告列表")
    @GetMapping("/announcements")
    public Result<List<AnnouncementVO>> announcements() {
        return Result.success(announcementService.adminList());
    }

    @Operation(summary = "发布公告")
    @PostMapping("/announcements")
    public Result<AnnouncementVO> createAnnouncement(
            @RequestBody @Valid AnnouncementSaveRequest request) {
        AnnouncementVO announcement = announcementService.create(request);
        operationLogService.log("CREATE_ANNOUNCEMENT", "ANNOUNCEMENT",
                announcement.getId(), announcement.getTitle());
        return Result.success(announcement);
    }

    @Operation(summary = "编辑公告")
    @PutMapping("/announcements/{id}")
    public Result<AnnouncementVO> updateAnnouncement(
            @PathVariable Long id,
            @RequestBody @Valid AnnouncementSaveRequest request) {
        AnnouncementVO announcement = announcementService.update(id, request);
        operationLogService.log("UPDATE_ANNOUNCEMENT", "ANNOUNCEMENT", id, announcement.getTitle());
        return Result.success(announcement);
    }

    @Operation(summary = "删除公告")
    @DeleteMapping("/announcements/{id}")
    public Result<Void> deleteAnnouncement(@PathVariable Long id) {
        announcementService.delete(id);
        operationLogService.log("DELETE_ANNOUNCEMENT", "ANNOUNCEMENT", id, "隐藏公告");
        return Result.success();
    }

    @Operation(summary = "读取系统参数")
    @GetMapping("/settings")
    public Result<SettingsRequest> settings() {
        return Result.success(sysConfigService.getSettings());
    }

    @Operation(summary = "修改系统参数")
    @PutMapping("/settings")
    public Result<SettingsRequest> updateSettings(@RequestBody SettingsRequest request) {
        SettingsRequest settings = sysConfigService.update(request);
        operationLogService.log("UPDATE_SETTINGS", "SYSTEM", null, "更新系统参数");
        return Result.success(settings);
    }

    @Operation(summary = "操作日志")
    @GetMapping("/logs")
    public Result<PageResult<OperationLog>> logs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.success(operationLogService.page(page, size));
    }

    @Operation(summary = "密码重置申请列表")
    @GetMapping("/password-reset-requests")
    public Result<PageResult<PasswordResetRequest>> resetRequests(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status) {
        return Result.success(passwordResetService.adminPage(page, size, status));
    }

    @Operation(summary = "处理密码重置申请")
    @PutMapping("/password-reset-requests/{id}/handle")
    public Result<String> handleResetRequest(
            @PathVariable Long id,
            @RequestBody @Valid PasswordResetHandleRequest request) {
        String tempPassword = passwordResetService.handle(id, request);
        operationLogService.log("HANDLE_PASSWORD_RESET", "PASSWORD_RESET", id, request.getAction());
        return Result.success(tempPassword);
    }

    @Operation(summary = "导出用户 CSV")
    @GetMapping("/export/users")
    public ResponseEntity<byte[]> exportUsers() {
        List<User> users = userMapper.selectList(Wrappers.<User>lambdaQuery().orderByAsc(User::getId));
        StringBuilder csv = new StringBuilder("id,student_no,username,nickname,role,status,created_at\n");
        for (User user : users) {
            csv.append(user.getId()).append(',')
                    .append(csv(user.getStudentNo())).append(',')
                    .append(csv(user.getUsername())).append(',')
                    .append(csv(user.getNickname())).append(',')
                    .append(user.getRole()).append(',')
                    .append(user.getStatus()).append(',')
                    .append(csv(String.valueOf(user.getCreatedAt()))).append('\n');
        }
        return csvResponse(csv.toString(), "users.csv");
    }

    @Operation(summary = "导出帖子 CSV")
    @GetMapping("/export/posts")
    public ResponseEntity<byte[]> exportPosts() {
        List<Post> posts = postMapper.selectList(Wrappers.<Post>lambdaQuery().orderByAsc(Post::getId));
        StringBuilder csv = new StringBuilder("id,board_id,user_id,title,status,view_count,created_at\n");
        for (Post post : posts) {
            csv.append(post.getId()).append(',')
                    .append(post.getBoardId()).append(',')
                    .append(post.getUserId()).append(',')
                    .append(csv(post.getTitle())).append(',')
                    .append(post.getStatus()).append(',')
                    .append(post.getViewCount()).append(',')
                    .append(csv(String.valueOf(post.getCreatedAt()))).append('\n');
        }
        return csvResponse(csv.toString(), "posts.csv");
    }

    private ResponseEntity<byte[]> csvResponse(String content, String filename) {
        byte[] bytes = ("\uFEFF" + content).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(bytes);
    }

    private String csv(String value) {
        if (value == null) {
            return "";
        }
        return '"' + value.replace("\"", "\"\"") + '"';
    }
}
