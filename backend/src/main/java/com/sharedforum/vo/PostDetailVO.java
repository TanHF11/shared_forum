package com.sharedforum.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

/**
 * 帖子详情。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PostDetailVO extends PostBriefVO {

    private String content;

    private List<String> tags = new ArrayList<>();

    private String rejectReason;

    private Boolean liked;

    private Boolean favorited;

    private Boolean needAudit;

    private List<AttachmentVO> attachments = new ArrayList<>();
}
