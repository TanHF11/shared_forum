package com.sharedforum.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 帖子列表项。
 */
@Data
public class PostBriefVO {

    private Long id;

    private Long boardId;

    private String boardName;

    private UserBriefVO author;

    private String title;

    private Integer status;

    private String statusText;

    private Integer isTop;

    private Integer isEssence;

    private Long viewCount;

    private Long likeCount;

    private Long favoriteCount;

    private Long commentCount;

    private Boolean hasAttachment;

    private LocalDateTime createdAt;

    private LocalDateTime lastCommentAt;
}
