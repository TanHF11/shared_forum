package com.sharedforum.dto;

import lombok.Data;

/**
 * 系统参数设置。
 */
@Data
public class SettingsRequest {

    private Boolean registerEnabled;

    private Integer uploadMaxSizeMb;

    private String uploadAllowedExt;

    private Boolean postAuditEnabled;

    private Integer postAuditThreshold;
}
