package com.sharedforum.controller.admin;

import com.sharedforum.common.PageResult;
import com.sharedforum.common.Result;
import com.sharedforum.dto.AuditRequest;
import com.sharedforum.dto.BatchAuditRequest;
import com.sharedforum.dto.BooleanFlagRequest;
import com.sharedforum.dto.StatusRequest;
import com.sharedforum.service.OperationLogService;
import com.sharedforum.service.PostService;
import com.sharedforum.vo.PostBriefVO;
import com.sharedforum.vo.PostDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台帖子管理。
 */
@Tag(name = "后台-帖子", description = "帖子管理、审核、置顶、下架")
@PreAuthorize("hasRole('ADMIN')")
@RestController
@RequestMapping("/api/admin/posts")
public class AdminPostController {

    private final PostService postService;
    private final OperationLogService operationLogService;

    public AdminPostController(PostService postService, OperationLogService operationLogService) {
        this.postService = postService;
        this.operationLogService = operationLogService;
    }

    @Operation(summary = "帖子列表")
    @GetMapping
    public Result<PageResult<PostBriefVO>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long boardId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String keyword) {
        return Result.success(postService.adminPage(page, size, boardId, status, userId, keyword));
    }

    @Operation(summary = "帖子详情")
    @GetMapping("/{id}")
    public Result<PostDetailVO> detail(@PathVariable Long id) {
        return Result.success(postService.adminDetail(id));
    }

    @Operation(summary = "审核帖子")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id,
                              @RequestBody @Valid AuditRequest request) {
        postService.audit(id, request);
        operationLogService.log("AUDIT_POST", "POST", id, request.getResult());
        return Result.success();
    }

    @Operation(summary = "置顶/取消置顶")
    @PutMapping("/{id}/top")
    public Result<Void> top(@PathVariable Long id,
                            @RequestBody @Valid BooleanFlagRequest request) {
        postService.updateTop(id, request.getValue());
        operationLogService.log("POST_TOP", "POST", id, String.valueOf(request.getValue()));
        return Result.success();
    }

    @Operation(summary = "加精/取消加精")
    @PutMapping("/{id}/essence")
    public Result<Void> essence(@PathVariable Long id,
                                @RequestBody @Valid BooleanFlagRequest request) {
        postService.updateEssence(id, request.getValue());
        operationLogService.log("POST_ESSENCE", "POST", id, String.valueOf(request.getValue()));
        return Result.success();
    }

    @Operation(summary = "下架/恢复帖子")
    @PutMapping("/{id}/status")
    public Result<Void> status(@PathVariable Long id,
                               @RequestBody @Valid StatusRequest request) {
        postService.changeStatus(id, request.getStatus());
        operationLogService.log("POST_STATUS", "POST", id, "status=" + request.getStatus());
        return Result.success();
    }

    @Operation(summary = "删除帖子")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        postService.adminDelete(id);
        operationLogService.log("DELETE_POST", "POST", id, "软删除");
        return Result.success();
    }

    @Operation(summary = "批量审核")
    @PutMapping("/batch/audit")
    public Result<Void> batchAudit(@RequestBody @Valid BatchAuditRequest request) {
        AuditRequest audit = new AuditRequest();
        audit.setResult(request.getResult());
        audit.setReason(request.getReason());
        postService.batchAudit(request.getPostIds(), audit);
        operationLogService.log("BATCH_AUDIT_POST", "POST", null, request.getResult());
        return Result.success();
    }

    @Operation(summary = "批量删除")
    @DeleteMapping
    public Result<Void> batchDelete(@RequestParam List<Long> ids) {
        postService.batchDelete(ids);
        operationLogService.log("BATCH_DELETE_POST", "POST", null, "ids=" + ids);
        return Result.success();
    }
}
