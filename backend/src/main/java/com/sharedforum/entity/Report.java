package com.sharedforum.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 举报表。
 */
@Data
@TableName("report")
public class Report {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reporterId;

    /**
     * 1 帖子，2 回帖
     */
    private Integer targetType;

    private Long targetId;

    /**
     * 1 广告，2 违规内容，3 侵权，4 重复，5 其他
     */
    private Integer reason;

    private String detail;

    /**
     * 0 待处理，1 已处理，2 已驳回
     */
    private Integer status;

    private Long handlerId;

    private String handleRemark;

    private LocalDateTime handledAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
