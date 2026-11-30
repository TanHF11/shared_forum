package com.sharedforum.controller;

import com.sharedforum.common.Result;
import com.sharedforum.service.AttachmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 附件接口。
 */
@Tag(name = "附件", description = "上传、下载、预览、删除")
@RestController
@RequestMapping("/api")
public class AttachmentController {

    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @Operation(summary = "上传帖子附件")
    @PostMapping("/posts/{postId}/attachments")
    public Result<?> upload(@PathVariable Long postId,
                            @RequestParam("file") MultipartFile file) {
        return Result.success(attachmentService.upload(postId, file));
    }

    @Operation(summary = "删除附件")
    @DeleteMapping("/attachments/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        attachmentService.delete(id);
        return Result.success();
    }

    @Operation(summary = "下载附件")
    @GetMapping("/attachments/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) throws Exception {
        return stream(attachmentService.download(id, false));
    }

    @Operation(summary = "预览附件")
    @GetMapping("/attachments/{id}/preview")
    public ResponseEntity<Resource> preview(@PathVariable Long id) throws Exception {
        return stream(attachmentService.download(id, true));
    }

    private ResponseEntity<Resource> stream(AttachmentService.DownloadResource file) throws Exception {
        Path path = file.path();
        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (file.contentType() != null) {
            try {
                mediaType = MediaType.parseMediaType(file.contentType());
            } catch (Exception ignored) {
                mediaType = MediaType.APPLICATION_OCTET_STREAM;
            }
        }
        ContentDisposition disposition = "inline".equals(file.disposition())
                ? ContentDisposition.inline()
                .filename(file.originalName(), StandardCharsets.UTF_8).build()
                : ContentDisposition.attachment()
                .filename(file.originalName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentLength(Files.size(path))
                .body(new FileSystemResource(path));
    }
}
