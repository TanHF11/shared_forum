package com.sharedforum.controller;

import com.sharedforum.common.Result;
import com.sharedforum.service.InteractionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 点赞、收藏接口。
 */
@Tag(name = "互动", description = "点赞、收藏")
@RestController
@RequestMapping("/api/posts")
public class InteractionController {

    private final InteractionService interactionService;

    public InteractionController(InteractionService interactionService) {
        this.interactionService = interactionService;
    }

    @Operation(summary = "点赞")
    @PostMapping("/{id}/like")
    public Result<Void> like(@PathVariable Long id) {
        interactionService.like(id);
        return Result.success();
    }

    @Operation(summary = "取消点赞")
    @DeleteMapping("/{id}/like")
    public Result<Void> unlike(@PathVariable Long id) {
        interactionService.unlike(id);
        return Result.success();
    }

    @Operation(summary = "收藏")
    @PostMapping("/{id}/favorite")
    public Result<Void> favorite(@PathVariable Long id) {
        interactionService.favorite(id);
        return Result.success();
    }

    @Operation(summary = "取消收藏")
    @DeleteMapping("/{id}/favorite")
    public Result<Void> unfavorite(@PathVariable Long id) {
        interactionService.unfavorite(id);
        return Result.success();
    }
}
