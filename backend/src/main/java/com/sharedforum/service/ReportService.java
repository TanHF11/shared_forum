package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sharedforum.common.PageResult;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.UserContext;
import com.sharedforum.common.VoHelper;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.dto.ReportCreateRequest;
import com.sharedforum.dto.ReportHandleRequest;
import com.sharedforum.entity.Comment;
import com.sharedforum.entity.Post;
import com.sharedforum.entity.Report;
import com.sharedforum.entity.User;
import com.sharedforum.mapper.CommentMapper;
import com.sharedforum.mapper.PostMapper;
import com.sharedforum.mapper.ReportMapper;
import com.sharedforum.mapper.UserMapper;
import com.sharedforum.vo.ReportVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 举报服务。
 */
@Service
public class ReportService {

    private final ReportMapper reportMapper;
    private final PostMapper postMapper;
    private final CommentMapper commentMapper;
    private final UserMapper userMapper;
    private final NoticeService noticeService;
    private final PostService postService;
    private final CommentService commentService;

    public ReportService(ReportMapper reportMapper,
                         PostMapper postMapper,
                         CommentMapper commentMapper,
                         UserMapper userMapper,
                         NoticeService noticeService,
                         PostService postService,
                         CommentService commentService) {
        this.reportMapper = reportMapper;
        this.postMapper = postMapper;
        this.commentMapper = commentMapper;
        this.userMapper = userMapper;
        this.noticeService = noticeService;
        this.postService = postService;
        this.commentService = commentService;
    }

    @Transactional
    public ReportVO create(ReportCreateRequest request) {
        Long userId = UserContext.getUserId();
        Target target = resolveTarget(request.getTargetType(), request.getTargetId());
        long duplicate = reportMapper.selectCount(Wrappers.<Report>lambdaQuery()
                .eq(Report::getReporterId, userId)
                .eq(Report::getTargetType, request.getTargetType())
                .eq(Report::getTargetId, request.getTargetId())
                .ge(Report::getCreatedAt, LocalDateTime.now().minusHours(24)));
        if (duplicate > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "24小时内已举报过该内容");
        }

        Report report = new Report();
        report.setReporterId(userId);
        report.setTargetType(request.getTargetType());
        report.setTargetId(request.getTargetId());
        report.setReason(request.getReason());
        report.setDetail(request.getDetail());
        report.setStatus(0);
        reportMapper.insert(report);
        return toVO(report);
    }

    public PageResult<ReportVO> myReports(int page, int size) {
        return queryPage(page, size, null, null, null, UserContext.getUserId());
    }

    public PageResult<ReportVO> adminPage(int page, int size, Integer status,
                                          Integer targetType, Integer reason) {
        return queryPage(page, size, status, targetType, reason, null);
    }

    public ReportVO adminDetail(Long id) {
        Report report = requireReport(id);
        return toVO(report);
    }

    @Transactional
    public void handle(Long id, ReportHandleRequest request) {
        Report report = requireReport(id);
        if (report.getStatus() == null || report.getStatus() != 0) {
            throw new BusinessException(ResultCode.CONFLICT, "举报已处理，不能重复操作");
        }
        String action = request.getAction().toUpperCase();
        if (!List.of("DELETE_CONTENT", "WARN", "BAN", "REJECT").contains(action)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "处理动作不合法");
        }

        Target target = resolveTarget(report.getTargetType(), report.getTargetId());
        if ("DELETE_CONTENT".equals(action)) {
            if (report.getTargetType() == 1) {
                Post post = postMapper.selectById(report.getTargetId());
                if (post != null && post.getStatus() != null && post.getStatus() == 1) {
                    postService.changeStatus(post.getId(), 3);
                } else if (post != null && post.getStatus() != 4) {
                    post.setStatus(3);
                    postMapper.updateById(post);
                }
            } else {
                commentService.adminDelete(report.getTargetId());
            }
            noticeService.send(target.authorId(), 3, "举报处理结果",
                    "你发布的内容因违规被处理：" + request.getRemark(), report.getTargetId());
            report.setStatus(1);
        } else if ("WARN".equals(action)) {
            noticeService.send(target.authorId(), 3, "违规警告",
                    request.getRemark(), report.getTargetId());
            report.setStatus(1);
        } else if ("BAN".equals(action)) {
            User user = userMapper.selectById(target.authorId());
            if (user != null) {
                user.setStatus(0);
                userMapper.updateById(user);
            }
            noticeService.send(target.authorId(), 3, "账号封禁",
                    "你的账号已被封禁：" + request.getRemark(), report.getTargetId());
            report.setStatus(1);
        } else {
            report.setStatus(2);
        }

        report.setHandlerId(UserContext.getUserId());
        report.setHandleRemark(request.getRemark());
        report.setHandledAt(LocalDateTime.now());
        reportMapper.updateById(report);
    }

    private PageResult<ReportVO> queryPage(int page, int size, Integer status,
                                           Integer targetType, Integer reason, Long reporterId) {
        Page<Report> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        var wrapper = Wrappers.<Report>lambdaQuery();
        if (status != null) {
            wrapper.eq(Report::getStatus, status);
        }
        if (targetType != null) {
            wrapper.eq(Report::getTargetType, targetType);
        }
        if (reason != null) {
            wrapper.eq(Report::getReason, reason);
        }
        if (reporterId != null) {
            wrapper.eq(Report::getReporterId, reporterId);
        }
        wrapper.orderByDesc(Report::getCreatedAt);
        Page<Report> result = reportMapper.selectPage(pageParam, wrapper);
        List<ReportVO> records = result.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, result.getTotal(), result.getCurrent(),
                result.getSize(), result.getPages());
    }

    private ReportVO toVO(Report report) {
        ReportVO vo = new ReportVO();
        vo.setId(report.getId());
        vo.setReporter(VoHelper.brief(userMapper.selectById(report.getReporterId())));
        vo.setTargetType(report.getTargetType());
        vo.setTargetId(report.getTargetId());
        vo.setTargetTitle(resolveTargetTitle(report.getTargetType(), report.getTargetId()));
        vo.setReason(report.getReason());
        vo.setDetail(report.getDetail());
        vo.setStatus(report.getStatus());
        if (report.getHandlerId() != null) {
            vo.setHandler(VoHelper.brief(userMapper.selectById(report.getHandlerId())));
        }
        vo.setHandleRemark(report.getHandleRemark());
        vo.setHandledAt(report.getHandledAt());
        vo.setCreatedAt(report.getCreatedAt());
        return vo;
    }

    private String resolveTargetTitle(Integer targetType, Long targetId) {
        if (targetType == null) {
            return null;
        }
        if (targetType == 1) {
            Post post = postMapper.selectById(targetId);
            return post == null ? "帖子已删除" : post.getTitle();
        }
        Comment comment = commentMapper.selectById(targetId);
        if (comment == null || !StringUtils.hasText(comment.getContent())) {
            return "回帖已删除";
        }
        String content = comment.getContent();
        return content.length() <= 50 ? content : content.substring(0, 50) + "...";
    }

    private Target resolveTarget(Integer targetType, Long targetId) {
        if (targetType == null || targetId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "举报对象不能为空");
        }
        if (targetType == 1) {
            Post post = postMapper.selectById(targetId);
            if (post == null || post.getStatus() == null || post.getStatus() == 4) {
                throw new BusinessException(ResultCode.NOT_FOUND, "被举报帖子不存在");
            }
            return new Target(post.getUserId());
        }
        if (targetType == 2) {
            Comment comment = commentMapper.selectById(targetId);
            if (comment == null || comment.getStatus() == null || comment.getStatus() != 1) {
                throw new BusinessException(ResultCode.NOT_FOUND, "被举报回帖不存在");
            }
            return new Target(comment.getUserId());
        }
        throw new BusinessException(ResultCode.BAD_REQUEST, "举报对象类型不合法");
    }

    private Report requireReport(Long id) {
        Report report = reportMapper.selectById(id);
        if (report == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "举报不存在");
        }
        return report;
    }

    private record Target(Long authorId) {
    }
}
