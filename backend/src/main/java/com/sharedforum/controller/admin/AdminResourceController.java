package com.sharedforum.controller.admin;

import com.sharedforum.common.PageResult;
import com.sharedforum.common.Result;
import com.sharedforum.dto.StatusRequest;
import com.sharedforum.entity.Resource;
import com.sharedforum.service.OperationLogService;
import com.sharedforum.service.ResourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台资源审核。
 */
@Tag(name = "后台-资源", description = "资源审核与状态管理")
@PreAuthorize("hasRole('ADMIN')")
@RestController
@RequestMapping("/api/admin/resources")
public class AdminResourceController {

    private final ResourceService resourceService;
    private final OperationLogService operationLogService;

    public AdminResourceController(ResourceService resourceService,
                                   OperationLogService operationLogService) {
        this.resourceService = resourceService;
        this.operationLogService = operationLogService;
    }

    @Operation(summary = "资源列表（含待审核）")
    @GetMapping
    public Result<PageResult<Resource>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer auditStatus) {
        return Result.success(resourceService.adminPageQuery(
                page, size, keyword, categoryId, auditStatus));
    }

    @Operation(summary = "审核资源")
    @PutMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id,
                              @RequestBody @Valid StatusRequest request) {
        resourceService.audit(id, request.getStatus());
        operationLogService.log("AUDIT_RESOURCE", "RESOURCE", id,
                "status=" + request.getStatus());
        return Result.success();
    }
}
