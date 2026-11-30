package com.sharedforum.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 密码重置申请表。
 */
@Data
@TableName("password_reset_request")
public class PasswordResetRequest {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String studentNo;

    private String username;

    private String contact;

    private String reason;

    /**
     * 0 待处理，1 已重置，2 已拒绝
     */
    private Integer status;

    private Long handlerId;

    private String handleRemark;

    private LocalDateTime handledAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
