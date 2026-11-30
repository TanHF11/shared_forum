package com.sharedforum.vo;

import java.time.LocalDateTime;

/**
 * 管理端附件信息。
 */
public record AdminAttachmentVO(
        Long id,
        Long postId,
        String postTitle,
        UserBriefVO uploader,
        String originalName,
        Long fileSize,
        String fileType,
        Long downloadCount,
        Integer status,
        LocalDateTime createdAt
) {
}
