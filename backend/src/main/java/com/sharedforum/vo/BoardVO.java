package com.sharedforum.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 板块信息。
 */
@Data
public class BoardVO {

    private Long id;

    private String name;

    private String description;

    private String icon;

    private Integer postCount;

    private Integer sort;

    private Integer status;

    private LocalDateTime createdAt;
}
