package com.sharedforum.vo;

/**
 * 后台数据概览。
 */
public record DashboardVO(
        long userCount,
        long postCount,
        long pendingAuditCount,
        long pendingReportCount,
        long todayUserCount,
        long todayPostCount
) {
}
