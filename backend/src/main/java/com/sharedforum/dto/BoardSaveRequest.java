package com.sharedforum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增/编辑板块。
 */
@Data
public class BoardSaveRequest {

    @NotBlank(message = "板块名称不能为空")
    @Size(max = 30, message = "板块名称不能超过30个字符")
    private String name;

    @Size(max = 200, message = "板块简介不能超过200个字符")
    private String description;

    private String icon;

    private Integer sort;

    private Integer status;
}
