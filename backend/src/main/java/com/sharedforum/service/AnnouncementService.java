package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.UserContext;
import com.sharedforum.common.VoHelper;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.dto.AnnouncementSaveRequest;
import com.sharedforum.entity.Announcement;
import com.sharedforum.mapper.AnnouncementMapper;
import com.sharedforum.mapper.UserMapper;
import com.sharedforum.vo.AnnouncementVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 公告服务。
 */
@Service
public class AnnouncementService {

    private final AnnouncementMapper announcementMapper;
    private final UserMapper userMapper;

    public AnnouncementService(AnnouncementMapper announcementMapper, UserMapper userMapper) {
        this.announcementMapper = announcementMapper;
        this.userMapper = userMapper;
    }

    public List<AnnouncementVO> publicList() {
        return announcementMapper.selectList(Wrappers.<Announcement>lambdaQuery()
                        .eq(Announcement::getStatus, 1)
                        .orderByDesc(Announcement::getIsTop)
                        .orderByDesc(Announcement::getCreatedAt))
                .stream().map(this::toVO).toList();
    }

    public List<AnnouncementVO> adminList() {
        return announcementMapper.selectList(Wrappers.<Announcement>lambdaQuery()
                        .orderByDesc(Announcement::getIsTop)
                        .orderByDesc(Announcement::getCreatedAt))
                .stream().map(this::toVO).toList();
    }

    @Transactional
    public AnnouncementVO create(AnnouncementSaveRequest request) {
        Announcement announcement = new Announcement();
        announcement.setPublisherId(UserContext.getUserId());
        announcement.setTitle(request.getTitle());
        announcement.setContent(request.getContent());
        announcement.setIsTop(request.getIsTop() == null ? 0 : request.getIsTop());
        announcement.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        announcementMapper.insert(announcement);
        return toVO(announcement);
    }

    @Transactional
    public AnnouncementVO update(Long id, AnnouncementSaveRequest request) {
        Announcement announcement = requireAnnouncement(id);
        announcement.setTitle(request.getTitle());
        announcement.setContent(request.getContent());
        if (request.getIsTop() != null) {
            announcement.setIsTop(request.getIsTop());
        }
        if (request.getStatus() != null) {
            announcement.setStatus(request.getStatus());
        }
        announcementMapper.updateById(announcement);
        return toVO(announcement);
    }

    @Transactional
    public void delete(Long id) {
        Announcement announcement = requireAnnouncement(id);
        announcement.setStatus(0);
        announcementMapper.updateById(announcement);
    }

    private Announcement requireAnnouncement(Long id) {
        Announcement announcement = announcementMapper.selectById(id);
        if (announcement == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "公告不存在");
        }
        return announcement;
    }

    private AnnouncementVO toVO(Announcement announcement) {
        AnnouncementVO vo = new AnnouncementVO();
        vo.setId(announcement.getId());
        vo.setTitle(announcement.getTitle());
        vo.setContent(announcement.getContent());
        vo.setIsTop(announcement.getIsTop());
        vo.setPublisher(VoHelper.brief(userMapper.selectById(announcement.getPublisherId())));
        vo.setCreatedAt(announcement.getCreatedAt());
        return vo;
    }
}
