package com.sharedforum.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 附件下载记录表。
 */
@Data
@TableName("download_record")
public class DownloadRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long attachmentId;

    private Long postId;

    private Integer downloadTimes;

    private LocalDateTime lastDownloadAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
