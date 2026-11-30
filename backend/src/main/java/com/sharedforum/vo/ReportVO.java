package com.sharedforum.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 举报信息。
 */
@Data
public class ReportVO {

    private Long id;

    private UserBriefVO reporter;

    private Integer targetType;

    private Long targetId;

    private String targetTitle;

    private Integer reason;

    private String detail;

    private Integer status;

    private UserBriefVO handler;

    private String handleRemark;

    private LocalDateTime handledAt;

    private LocalDateTime createdAt;
}
