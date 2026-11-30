package com.sharedforum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 发布/编辑帖子。
 */
@Data
public class PostSaveRequest {

    @NotNull(message = "请选择板块")
    private Long boardId;

    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题不能超过100个字符")
    private String title;

    @NotBlank(message = "正文不能为空")
    private String content;

    @Size(max = 5, message = "标签最多5个")
    private List<@Size(max = 20, message = "单个标签不能超过20个字符") String> tags;
}
