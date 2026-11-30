package com.sharedforum.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 提交举报。
 */
@Data
public class ReportCreateRequest {

    @NotNull(message = "举报对象类型不能为空")
    @Min(value = 1, message = "举报对象类型不合法")
    @Max(value = 2, message = "举报对象类型不合法")
    private Integer targetType;

    @NotNull(message = "举报对象ID不能为空")
    private Long targetId;

    @NotNull(message = "举报理由不能为空")
    @Min(value = 1, message = "举报理由不合法")
    @Max(value = 5, message = "举报理由不合法")
    private Integer reason;

    @Size(max = 500, message = "补充说明不能超过500个字符")
    private String detail;
}
