package com.sharedforum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发布回帖/回复楼层。
 */
@Data
public class CommentCreateRequest {

    @NotBlank(message = "回帖内容不能为空")
    @Size(max = 2000, message = "回帖内容不能超过2000个字符")
    private String content;

    /**
     * 0 或缺省表示主楼层，非 0 表示回复该楼层。
     */
    private Long parentId;

    private Long replyToUserId;
}
