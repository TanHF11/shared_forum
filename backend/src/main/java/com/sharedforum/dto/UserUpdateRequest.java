package com.sharedforum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改个人资料。
 */
@Data
public class UserUpdateRequest {

    @NotBlank(message = "昵称不能为空")
    @Size(max = 20, message = "昵称不能超过20个字符")
    private String nickname;

    @Size(max = 50, message = "专业不能超过50个字符")
    private String major;

    @Size(max = 10, message = "年级不能超过10个字符")
    private String grade;

    @Size(max = 50, message = "联系方式不能超过50个字符")
    private String contact;

    @Size(max = 200, message = "签名不能超过200个字符")
    private String signature;
}
