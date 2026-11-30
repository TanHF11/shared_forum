package com.sharedforum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 编辑回帖。
 */
@Data
public class CommentUpdateRequest {

    @NotBlank(message = "回帖内容不能为空")
    @Size(max = 2000, message = "回帖内容不能超过2000个字符")
    private String content;
}
