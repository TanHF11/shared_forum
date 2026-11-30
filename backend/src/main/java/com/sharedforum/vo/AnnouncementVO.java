package com.sharedforum.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 公告信息。
 */
@Data
public class AnnouncementVO {

    private Long id;

    private String title;

    private String content;

    private Integer isTop;

    private UserBriefVO publisher;

    private LocalDateTime createdAt;
}
