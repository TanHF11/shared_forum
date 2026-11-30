package com.sharedforum.controller;

import com.sharedforum.common.PageResult;
import com.sharedforum.common.Result;
import com.sharedforum.dto.CommentCreateRequest;
import com.sharedforum.dto.CommentUpdateRequest;
import com.sharedforum.service.CommentService;
import com.sharedforum.vo.CommentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 回帖接口。
 */
@Tag(name = "回帖", description = "回帖列表、发布、编辑、删除")
@RestController
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @Operation(summary = "回帖列表")
    @GetMapping("/api/posts/{postId}/comments")
    public Result<PageResult<CommentVO>> list(
            @PathVariable Long postId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.success(commentService.listByPost(postId, page, size));
    }

    @Operation(summary = "发布回帖/回复楼层")
    @PostMapping("/api/posts/{postId}/comments")
    public Result<CommentVO> create(@PathVariable Long postId,
                                    @RequestBody @Valid CommentCreateRequest request) {
        return Result.success(commentService.create(postId, request));
    }

    @Operation(summary = "编辑回帖")
    @PutMapping("/api/comments/{id}")
    public Result<Void> update(@PathVariable Long id,
                               @RequestBody @Valid CommentUpdateRequest request) {
        commentService.update(id, request.getContent());
        return Result.success();
    }

    @Operation(summary = "删除回帖")
    @DeleteMapping("/api/comments/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        commentService.deleteOwn(id);
        return Result.success();
    }
}
