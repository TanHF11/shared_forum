package com.sharedforum.controller;

import com.sharedforum.common.Result;
import com.sharedforum.service.BoardService;
import com.sharedforum.vo.BoardVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 板块公开接口。
 */
@Tag(name = "板块", description = "板块浏览")
@RestController
@RequestMapping("/api/boards")
public class BoardController {

    private final BoardService boardService;

    public BoardController(BoardService boardService) {
        this.boardService = boardService;
    }

    @Operation(summary = "板块列表")
    @GetMapping
    public Result<List<BoardVO>> list() {
        return Result.success(boardService.publicList());
    }

    @Operation(summary = "板块详情")
    @GetMapping("/{id}")
    public Result<BoardVO> detail(@PathVariable Long id) {
        return Result.success(boardService.detail(id));
    }
}
