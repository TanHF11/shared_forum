package com.sharedforum.controller;

import com.sharedforum.common.PageResult;
import com.sharedforum.common.Result;
import com.sharedforum.dto.MessageCreateRequest;
import com.sharedforum.service.MessageService;
import com.sharedforum.vo.MessageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 留言板公开接口。
 */
@Tag(name = "留言", description = "留言板")
@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @Operation(summary = "留言列表")
    @GetMapping
    public Result<PageResult<MessageVO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(messageService.publicPage(page, size));
    }

    @Operation(summary = "发布留言")
    @PostMapping
    public Result<MessageVO> create(@RequestBody @Valid MessageCreateRequest request) {
        return Result.success(messageService.create(request));
    }

    @Operation(summary = "删除自己的留言")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        messageService.deleteOwn(id);
        return Result.success();
    }
}
