package com.sharedforum.controller;

import com.sharedforum.common.PageResult;
import com.sharedforum.common.Result;
import com.sharedforum.entity.Resource;
import com.sharedforum.service.FileStorageService;
import com.sharedforum.service.ResourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 资源接口。
 */
@Tag(name = "资源", description = "资源发布、查询与审核")
@RestController
@RequestMapping("/api/resource")
public class ResourceController {

    private final ResourceService resourceService;
    private final FileStorageService fileStorageService;

    public ResourceController(ResourceService resourceService, FileStorageService fileStorageService) {
        this.resourceService = resourceService;
        this.fileStorageService = fileStorageService;
    }

    @Operation(summary = "发布资源")
    @PostMapping("/publish")
    public Result<Resource> publish(@RequestBody @Validated Resource resource) {
        return Result.success(resourceService.publish(resource));
    }

    @Operation(summary = "上传资源文件")
    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        return Result.success(fileStorageService.store(file));
    }

    @Operation(summary = "分页查询资源")
    @GetMapping("/page")
    public Result<PageResult<Resource>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId) {
        return Result.success(resourceService.pageQuery(page, size, keyword, categoryId));
    }

    /**
     * 仅管理员可调用：URL 规则 + 方法级注解双重校验。
     */
    @Operation(summary = "审核资源")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/audit")
    public Result<Void> audit(@RequestParam Long id,
                              @RequestParam Integer status) {
        resourceService.audit(id, status);
        return Result.success();
    }
}
