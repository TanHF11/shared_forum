package com.sharedforum.vo;

import java.time.LocalDateTime;

/**
 * 站内通知。
 */
public record NoticeVO(
        Long id,
        Integer type,
        String title,
        String content,
        Long bizId,
        Integer isRead,
        LocalDateTime createdAt
) {
}
