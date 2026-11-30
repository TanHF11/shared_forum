package com.sharedforum.controller.admin;

import com.sharedforum.common.PageResult;
import com.sharedforum.common.Result;
import com.sharedforum.dto.RoleRequest;
import com.sharedforum.dto.StatusRequest;
import com.sharedforum.service.OperationLogService;
import com.sharedforum.service.UserService;
import com.sharedforum.vo.UserVO;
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

/**
 * 后台用户管理。
 */
@Tag(name = "后台-用户", description = "用户管理")
@PreAuthorize("hasRole('ADMIN')")
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final UserService userService;
    private final OperationLogService operationLogService;

    public AdminUserController(UserService userService, OperationLogService operationLogService) {
        this.userService = userService;
        this.operationLogService = operationLogService;
    }

    @Operation(summary = "用户列表")
    @GetMapping
    public Result<PageResult<UserVO>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Integer status) {
        return Result.success(userService.adminPage(page, size, studentNo, username, status));
    }

    @Operation(summary = "用户详情")
    @GetMapping("/{id}")
    public Result<UserVO> detail(@PathVariable Long id) {
        return Result.success(userService.adminDetail(id));
    }

    @Operation(summary = "禁用/启用/注销用户")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @RequestBody @Valid StatusRequest request) {
        userService.updateStatus(id, request.getStatus());
        operationLogService.log("UPDATE_USER_STATUS", "USER", id, "status=" + request.getStatus());
        return Result.success();
    }

    @Operation(summary = "重置密码")
    @PutMapping("/{id}/password")
    public Result<String> resetPassword(@PathVariable Long id) {
        String tempPassword = userService.resetPassword(id);
        operationLogService.log("RESET_PASSWORD", "USER", id, "重置用户密码");
        return Result.success(tempPassword);
    }

    @Operation(summary = "修改角色")
    @PutMapping("/{id}/role")
    public Result<Void> updateRole(@PathVariable Long id,
                                   @RequestBody @Valid RoleRequest request) {
        userService.updateRole(id, request.getRole());
        operationLogService.log("UPDATE_USER_ROLE", "USER", id, "role=" + request.getRole());
        return Result.success();
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userService.deleteUser(id);
        operationLogService.log("DELETE_USER", "USER", id, "软删除并匿名化");
        return Result.success();
    }
}
