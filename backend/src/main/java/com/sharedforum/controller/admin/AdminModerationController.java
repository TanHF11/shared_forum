package com.sharedforum.controller.admin;

import com.sharedforum.common.PageResult;
import com.sharedforum.common.Result;
import com.sharedforum.dto.MessageCreateRequest;
import com.sharedforum.dto.ReportHandleRequest;
import com.sharedforum.service.AttachmentService;
import com.sharedforum.service.CommentService;
import com.sharedforum.service.MessageService;
import com.sharedforum.service.OperationLogService;
import com.sharedforum.service.ReportService;
import com.sharedforum.vo.AdminAttachmentVO;
import com.sharedforum.vo.CommentVO;
import com.sharedforum.vo.MessageVO;
import com.sharedforum.vo.ReportVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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

/**
 * 后台内容治理：回帖、附件、举报、留言。
 */
@Tag(name = "后台-内容治理", description = "回帖、附件、举报、留言管理")
@PreAuthorize("hasRole('ADMIN')")
@RestController
@RequestMapping("/api/admin")
public class AdminModerationController {

    private final CommentService commentService;
    private final AttachmentService attachmentService;
    private final ReportService reportService;
    private final MessageService messageService;
    private final OperationLogService operationLogService;

    public AdminModerationController(CommentService commentService,
                                     AttachmentService attachmentService,
                                     ReportService reportService,
                                     MessageService messageService,
                                     OperationLogService operationLogService) {
        this.commentService = commentService;
        this.attachmentService = attachmentService;
        this.reportService = reportService;
        this.messageService = messageService;
        this.operationLogService = operationLogService;
    }

    @Operation(summary = "回帖列表")
    @GetMapping("/comments")
    public Result<PageResult<CommentVO>> comments(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long postId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return Result.success(commentService.adminPage(page, size, postId, userId, keyword, status));
    }

    @Operation(summary = "删除回帖")
    @DeleteMapping("/comments/{id}")
    public Result<Void> deleteComment(@PathVariable Long id) {
        commentService.adminDelete(id);
        operationLogService.log("DELETE_COMMENT", "COMMENT", id, "管理员删除回帖");
        return Result.success();
    }

    @Operation(summary = "恢复回帖")
    @PutMapping("/comments/{id}/restore")
    public Result<Void> restoreComment(@PathVariable Long id) {
        commentService.restore(id);
        operationLogService.log("RESTORE_COMMENT", "COMMENT", id, "管理员恢复回帖");
        return Result.success();
    }

    @Operation(summary = "附件列表")
    @GetMapping("/attachments")
    public Result<PageResult<AdminAttachmentVO>> attachments(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long postId,
            @RequestParam(required = false) String keyword) {
        return Result.success(attachmentService.adminPage(page, size, postId, keyword));
    }

    @Operation(summary = "删除附件")
    @DeleteMapping("/attachments/{id}")
    public Result<Void> deleteAttachment(@PathVariable Long id) {
        attachmentService.delete(id);
        operationLogService.log("DELETE_ATTACHMENT", "ATTACHMENT", id, "管理员删除附件");
        return Result.success();
    }

    @Operation(summary = "清理孤儿文件")
    @PostMapping("/attachments/cleanup")
    public Result<Integer> cleanupAttachments() {
        int removed = attachmentService.cleanup();
        operationLogService.log("CLEANUP_ATTACHMENT", "ATTACHMENT", null, "清理 " + removed + " 个文件");
        return Result.success(removed);
    }

    @Operation(summary = "举报列表")
    @GetMapping("/reports")
    public Result<PageResult<ReportVO>> reports(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer targetType,
            @RequestParam(required = false) Integer reason) {
        return Result.success(reportService.adminPage(page, size, status, targetType, reason));
    }

    @Operation(summary = "举报详情")
    @GetMapping("/reports/{id}")
    public Result<ReportVO> reportDetail(@PathVariable Long id) {
        return Result.success(reportService.adminDetail(id));
    }

    @Operation(summary = "处理举报")
    @PutMapping("/reports/{id}/handle")
    public Result<Void> handleReport(@PathVariable Long id,
                                     @RequestBody @Valid ReportHandleRequest request) {
        reportService.handle(id, request);
        operationLogService.log("HANDLE_REPORT", "REPORT", id, request.getAction());
        return Result.success();
    }

    @Operation(summary = "留言列表")
    @GetMapping("/messages")
    public Result<PageResult<MessageVO>> messages(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return Result.success(messageService.adminPage(page, size, keyword));
    }

    @Operation(summary = "回复留言")
    @PostMapping("/messages/{id}/reply")
    public Result<MessageVO> replyMessage(@PathVariable Long id,
                                          @RequestBody @Valid MessageCreateRequest request) {
        MessageVO message = messageService.reply(id, request);
        operationLogService.log("REPLY_MESSAGE", "MESSAGE", id, request.getContent());
        return Result.success(message);
    }

    @Operation(summary = "删除留言")
    @DeleteMapping("/messages/{id}")
    public Result<Void> deleteMessage(@PathVariable Long id) {
        messageService.adminDelete(id);
        operationLogService.log("DELETE_MESSAGE", "MESSAGE", id, "管理员删除留言");
        return Result.success();
    }
}
