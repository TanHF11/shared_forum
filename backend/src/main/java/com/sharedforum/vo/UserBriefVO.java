package com.sharedforum.vo;

/**
 * 用户简要信息。
 */
public record UserBriefVO(
        Long id,
        String nickname,
        String avatar
) {
}
