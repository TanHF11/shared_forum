package com.sharedforum.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 通用状态变更。
 */
@Data
public class StatusRequest {

    @NotNull(message = "状态不能为空")
    private Integer status;
}
