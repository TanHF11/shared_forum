package com.sharedforum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 帖子审核。
 */
@Data
public class AuditRequest {

    /**
     * APPROVE / REJECT
     */
    @NotBlank(message = "审核结果不能为空")
    private String result;

    @Size(max = 200, message = "驳回理由不能超过200个字符")
    private String reason;
}
