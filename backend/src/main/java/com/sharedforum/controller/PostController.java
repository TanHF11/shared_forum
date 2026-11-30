package com.sharedforum.controller;

import com.sharedforum.common.PageResult;
import com.sharedforum.common.Result;
import com.sharedforum.dto.PostSaveRequest;
import com.sharedforum.service.PostService;
import com.sharedforum.vo.PostBriefVO;
import com.sharedforum.vo.PostDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * 帖子公开接口。
 */
@Tag(name = "帖子", description = "帖子浏览、发布、编辑")
@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @Operation(summary = "帖子列表/搜索")
    @GetMapping
    public Result<PageResult<PostBriefVO>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long boardId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        return Result.success(postService.publicPage(page, size, boardId, keyword, sort, startTime, endTime));
    }

    @Operation(summary = "帖子详情")
    @GetMapping("/{id}")
    public Result<PostDetailVO> detail(@PathVariable Long id) {
        return Result.success(postService.detail(id));
    }

    @Operation(summary = "发布帖子")
    @PostMapping
    public Result<PostDetailVO> create(@RequestBody @Valid PostSaveRequest request) {
        return Result.success(postService.create(request));
    }

    @Operation(summary = "编辑帖子")
    @PutMapping("/{id}")
    public Result<PostDetailVO> update(@PathVariable Long id,
                                       @RequestBody @Valid PostSaveRequest request) {
        return Result.success(postService.update(id, request));
    }

    @Operation(summary = "删除自己的帖子")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        postService.deleteOwn(id);
        return Result.success();
    }
}
