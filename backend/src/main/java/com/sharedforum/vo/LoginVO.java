package com.sharedforum.vo;

import java.time.LocalDateTime;

/**
 * 登录响应。
 */
public record LoginVO(
        String token,
        String tokenType,
        long expiresIn,
        UserInfo user
) {

    public record UserInfo(
            Long id,
            String studentNo,
            String username,
            String nickname,
            String avatar,
            Integer role,
            Integer status,
            Long postCount,
            LocalDateTime createdAt
    ) {
    }
}
