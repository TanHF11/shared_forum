package com.sharedforum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 提交密码重置申请。
 */
@Data
public class PasswordResetCreateRequest {

    @NotBlank(message = "学号不能为空")
    @Pattern(regexp = "^\\d{10}$", message = "学号必须为10位数字")
    private String studentNo;

    @NotBlank(message = "用户名不能为空")
    private String username;

    @Size(max = 50, message = "联系方式不能超过50个字符")
    private String contact;

    @Size(max = 200, message = "申请说明不能超过200个字符")
    private String reason;
}
