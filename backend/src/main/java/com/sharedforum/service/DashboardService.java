package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.sharedforum.entity.Post;
import com.sharedforum.entity.Report;
import com.sharedforum.entity.User;
import com.sharedforum.mapper.PostMapper;
import com.sharedforum.mapper.ReportMapper;
import com.sharedforum.mapper.UserMapper;
import com.sharedforum.vo.DashboardVO;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * 后台数据概览。
 */
@Service
public class DashboardService {

    private final UserMapper userMapper;
    private final PostMapper postMapper;
    private final ReportMapper reportMapper;

    public DashboardService(UserMapper userMapper, PostMapper postMapper, ReportMapper reportMapper) {
        this.userMapper = userMapper;
        this.postMapper = postMapper;
        this.reportMapper = reportMapper;
    }

    public DashboardVO overview() {
        var today = LocalDate.now().atStartOfDay();
        long userCount = userMapper.selectCount(Wrappers.<User>lambdaQuery().ne(User::getStatus, 2));
        long postCount = postMapper.selectCount(Wrappers.<Post>lambdaQuery().ne(Post::getStatus, 4));
        long pendingAuditCount = postMapper.selectCount(Wrappers.<Post>lambdaQuery()
                .eq(Post::getStatus, 0));
        long pendingReportCount = reportMapper.selectCount(Wrappers.<Report>lambdaQuery()
                .eq(Report::getStatus, 0));
        long todayUserCount = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .ge(User::getCreatedAt, today));
        long todayPostCount = postMapper.selectCount(Wrappers.<Post>lambdaQuery()
                .ge(Post::getCreatedAt, today)
                .ne(Post::getStatus, 4));
        return new DashboardVO(userCount, postCount, pendingAuditCount, pendingReportCount,
                todayUserCount, todayPostCount);
    }
}
