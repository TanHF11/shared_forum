package com.sharedforum.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * 批量审核。
 */
@Data
public class BatchAuditRequest {

    private List<Long> postIds;

    @NotBlank(message = "审核结果不能为空")
    private String result;

    private String reason;
}
