package com.sharedforum.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 举报处理。
 */
@Data
public class ReportHandleRequest {

    /**
     * DELETE_CONTENT / WARN / BAN / REJECT
     */
    @NotBlank(message = "处理动作不能为空")
    private String action;

    @NotBlank(message = "处理说明不能为空")
    private String remark;

    /**
     * 封禁天数，0 表示永久；仅 BAN 时使用。
     */
    private Integer banDays;
}
