package com.sharedforum.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 回帖信息，主楼层带 children。
 */
@Data
public class CommentVO {

    private Long id;

    private UserBriefVO user;

    private Long parentId;

    private Long postId;

    private String postTitle;

    private Integer status;

    private UserBriefVO replyToUser;

    private Integer floorNo;

    private String content;

    private LocalDateTime createdAt;

    private List<CommentVO> children = new ArrayList<>();
}
