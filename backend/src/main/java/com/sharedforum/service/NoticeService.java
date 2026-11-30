package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sharedforum.common.PageResult;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.UserContext;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.entity.Notice;
import com.sharedforum.mapper.NoticeMapper;
import com.sharedforum.vo.NoticeVO;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 站内通知服务。
 */
@Service
public class NoticeService {

    private final NoticeMapper noticeMapper;

    public NoticeService(NoticeMapper noticeMapper) {
        this.noticeMapper = noticeMapper;
    }

    public void send(Long userId, Integer type, String title, String content, Long bizId) {
        Notice notice = new Notice();
        notice.setUserId(userId);
        notice.setType(type);
        notice.setTitle(title);
        notice.setContent(content);
        notice.setBizId(bizId);
        notice.setIsRead(0);
        noticeMapper.insert(notice);
    }

    public PageResult<NoticeVO> page(int page, int size) {
        Long userId = UserContext.getUserId();
        Page<Notice> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        Page<Notice> result = noticeMapper.selectPage(pageParam, Wrappers.<Notice>lambdaQuery()
                .eq(Notice::getUserId, userId)
                .orderByDesc(Notice::getCreatedAt));
        List<NoticeVO> records = result.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, result.getTotal(), result.getCurrent(),
                result.getSize(), result.getPages());
    }

    public long unreadCount() {
        return noticeMapper.selectCount(Wrappers.<Notice>lambdaQuery()
                .eq(Notice::getUserId, UserContext.getUserId())
                .eq(Notice::getIsRead, 0));
    }

    public void markRead(Long id) {
        Notice notice = noticeMapper.selectById(id);
        if (notice == null || !notice.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "通知不存在");
        }
        notice.setIsRead(1);
        noticeMapper.updateById(notice);
    }

    public void markAllRead() {
        noticeMapper.update(null, Wrappers.<Notice>lambdaUpdate()
                .eq(Notice::getUserId, UserContext.getUserId())
                .eq(Notice::getIsRead, 0)
                .set(Notice::getIsRead, 1));
    }

    private NoticeVO toVO(Notice notice) {
        return new NoticeVO(notice.getId(), notice.getType(), notice.getTitle(),
                notice.getContent(), notice.getBizId(), notice.getIsRead(), notice.getCreatedAt());
    }
}
