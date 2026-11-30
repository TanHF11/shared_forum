package com.sharedforum.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 处理密码重置申请。
 */
@Data
public class PasswordResetHandleRequest {

    /**
     * RESET / REJECT
     */
    @NotBlank(message = "处理动作不能为空")
    private String action;

    private String remark;
}
