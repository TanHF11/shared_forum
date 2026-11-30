package com.sharedforum.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 留言信息。
 */
@Data
public class MessageVO {

    private Long id;

    private UserBriefVO user;

    private Long parentId;

    private String content;

    private LocalDateTime createdAt;

    private List<MessageVO> replies = new ArrayList<>();
}
