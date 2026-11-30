package com.sharedforum.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 通用布尔开关。
 */
@Data
public class BooleanFlagRequest {

    @NotNull(message = "开关值不能为空")
    private Boolean value;
}
