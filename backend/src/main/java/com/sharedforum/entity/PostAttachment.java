package com.sharedforum.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 帖子附件表。
 */
@Data
@TableName("post_attachment")
public class PostAttachment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long postId;

    private Long uploaderId;

    private String originalName;

    private String storedName;

    private String filePath;

    private String fileUrl;

    private Long fileSize;

    private String fileType;

    private String mimeType;

    private String fileHash;

    private Long downloadCount;

    /**
     * 1 正常，0 已删除
     */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
