package com.sharedforum.controller;

import com.sharedforum.common.PageResult;
import com.sharedforum.common.Result;
import com.sharedforum.dto.PasswordUpdateRequest;
import com.sharedforum.dto.UserUpdateRequest;
import com.sharedforum.entity.DownloadRecord;
import com.sharedforum.service.CommentService;
import com.sharedforum.service.PostService;
import com.sharedforum.service.ReportService;
import com.sharedforum.service.UserService;
import com.sharedforum.vo.CommentVO;
import com.sharedforum.vo.PostBriefVO;
import com.sharedforum.vo.ReportVO;
import com.sharedforum.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户与个人中心接口。
 */
@Tag(name = "用户", description = "个人资料、我的内容")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final PostService postService;
    private final CommentService commentService;
    private final ReportService reportService;

    public UserController(UserService userService,
                          PostService postService,
                          CommentService commentService,
                          ReportService reportService) {
        this.userService = userService;
        this.postService = postService;
        this.commentService = commentService;
        this.reportService = reportService;
    }

    @Operation(summary = "我的资料")
    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.success(userService.getCurrentUserVO());
    }

    @Operation(summary = "修改我的资料")
    @PutMapping("/me")
    public Result<UserVO> updateMe(@RequestBody @Valid UserUpdateRequest request) {
        return Result.success(userService.updateProfile(request));
    }

    @Operation(summary = "修改密码")
    @PutMapping("/me/password")
    public Result<Void> changePassword(@RequestBody @Valid PasswordUpdateRequest request) {
        userService.changePassword(request);
        return Result.success();
    }

    @Operation(summary = "上传头像")
    @PostMapping("/me/avatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        return Result.success(userService.uploadAvatar(file));
    }

    @Operation(summary = "注销账号")
    @DeleteMapping("/me")
    public Result<Void> deleteMe() {
        userService.deleteSelf();
        return Result.success();
    }

    @Operation(summary = "查看他人主页")
    @GetMapping("/{id}")
    public Result<UserVO> profile(@PathVariable Long id) {
        return Result.success(userService.getPublicProfile(id));
    }

    @Operation(summary = "我的帖子")
    @GetMapping("/me/posts")
    public Result<PageResult<PostBriefVO>> myPosts(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status) {
        return Result.success(postService.myPosts(page, size, status));
    }

    @Operation(summary = "我的收藏")
    @GetMapping("/me/favorites")
    public Result<PageResult<PostBriefVO>> myFavorites(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(postService.myFavorites(page, size));
    }

    @Operation(summary = "我的点赞")
    @GetMapping("/me/likes")
    public Result<PageResult<PostBriefVO>> myLikes(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(postService.myLikes(page, size));
    }

    @Operation(summary = "我的回帖")
    @GetMapping("/me/comments")
    public Result<PageResult<CommentVO>> myComments(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(commentService.myComments(page, size));
    }

    @Operation(summary = "我的举报记录")
    @GetMapping("/me/reports")
    public Result<PageResult<ReportVO>> myReports(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(reportService.myReports(page, size));
    }

    @Operation(summary = "我的下载记录")
    @GetMapping("/me/downloads")
    public Result<PageResult<DownloadRecord>> myDownloads(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(userService.myDownloads(page, size));
    }
}
