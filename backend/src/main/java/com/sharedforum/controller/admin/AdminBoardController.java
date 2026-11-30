package com.sharedforum.controller.admin;

import com.sharedforum.common.Result;
import com.sharedforum.dto.BoardSaveRequest;
import com.sharedforum.dto.StatusRequest;
import com.sharedforum.service.BoardService;
import com.sharedforum.service.OperationLogService;
import com.sharedforum.vo.BoardVO;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台板块管理。
 */
@Tag(name = "后台-板块", description = "板块管理")
@PreAuthorize("hasRole('ADMIN')")
@RestController
@RequestMapping("/api/admin/boards")
public class AdminBoardController {

    private final BoardService boardService;
    private final OperationLogService operationLogService;

    public AdminBoardController(BoardService boardService, OperationLogService operationLogService) {
        this.boardService = boardService;
        this.operationLogService = operationLogService;
    }

    @Operation(summary = "板块列表")
    @GetMapping
    public Result<List<BoardVO>> list() {
        return Result.success(boardService.adminList());
    }

    @Operation(summary = "新增板块")
    @PostMapping
    public Result<BoardVO> create(@RequestBody @Valid BoardSaveRequest request) {
        BoardVO board = boardService.create(request);
        operationLogService.log("CREATE_BOARD", "BOARD", board.getId(), board.getName());
        return Result.success(board);
    }

    @Operation(summary = "编辑板块")
    @PutMapping("/{id}")
    public Result<BoardVO> update(@PathVariable Long id,
                                  @RequestBody @Valid BoardSaveRequest request) {
        BoardVO board = boardService.update(id, request);
        operationLogService.log("UPDATE_BOARD", "BOARD", id, board.getName());
        return Result.success(board);
    }

    @Operation(summary = "显示/隐藏板块")
    @PutMapping("/{id}/status")
    public Result<Void> status(@PathVariable Long id,
                               @RequestBody @Valid StatusRequest request) {
        boardService.updateStatus(id, request.getStatus());
        operationLogService.log("BOARD_STATUS", "BOARD", id, "status=" + request.getStatus());
        return Result.success();
    }

    @Operation(summary = "删除板块")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        boardService.delete(id);
        operationLogService.log("DELETE_BOARD", "BOARD", id, "删除板块");
        return Result.success();
    }
}
