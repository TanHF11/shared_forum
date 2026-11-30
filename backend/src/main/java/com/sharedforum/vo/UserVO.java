package com.sharedforum.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户详细信息。
 */
@Data
public class UserVO {

    private Long id;

    private String studentNo;

    private String username;

    private String nickname;

    private String avatar;

    private String major;

    private String grade;

    private String contact;

    private String signature;

    private Integer role;

    private Integer status;

    private Long postCount;

    private LocalDateTime createdAt;
}
