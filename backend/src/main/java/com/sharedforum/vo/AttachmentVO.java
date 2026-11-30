package com.sharedforum.vo;

import java.time.LocalDateTime;

/**
 * 附件信息（不暴露存储路径）。
 */
public record AttachmentVO(
        Long id,
        String originalName,
        Long fileSize,
        String fileType,
        Long downloadCount,
        Boolean previewable,
        LocalDateTime createdAt
) {
}
