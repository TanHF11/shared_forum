package com.sharedforum.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户表。
 */
@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String studentNo;

    private String username;

    @JsonIgnore
    private String password;

    private String nickname;

    private String avatar;

    private String major;

    private String grade;

    private String contact;

    private String signature;

    /**
     * 0 普通用户，1 管理员
     */
    private Integer role;

    /**
     * 0 禁用，1 正常，2 已注销
     */
    private Integer status;

    private Integer approvedPostCount;

    private LocalDateTime lastLoginAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
