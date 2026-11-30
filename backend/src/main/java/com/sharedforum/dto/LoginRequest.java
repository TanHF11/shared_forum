package com.sharedforum.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.util.StringUtils;

/**
 * 登录请求。account 和 username 二者传一个即可，username 兼容旧前端。
 */
@Data
public class LoginRequest {

    private String account;

    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    @AssertTrue(message = "用户名或学号不能为空")
    public boolean isAccountPresent() {
        return StringUtils.hasText(account) || StringUtils.hasText(username);
    }

    public String resolveAccount() {
        return StringUtils.hasText(account) ? account.trim() : username.trim();
    }
}
