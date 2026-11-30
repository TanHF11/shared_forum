package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sharedforum.common.PageResult;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.UserContext;
import com.sharedforum.common.VoHelper;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.dto.MessageCreateRequest;
import com.sharedforum.entity.Message;
import com.sharedforum.mapper.MessageMapper;
import com.sharedforum.mapper.UserMapper;
import com.sharedforum.vo.MessageVO;
import com.sharedforum.vo.UserBriefVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 留言板服务。
 */
@Service
public class MessageService {

    private final MessageMapper messageMapper;
    private final UserMapper userMapper;
    private final NoticeService noticeService;

    public MessageService(MessageMapper messageMapper,
                          UserMapper userMapper,
                          NoticeService noticeService) {
        this.messageMapper = messageMapper;
        this.userMapper = userMapper;
        this.noticeService = noticeService;
    }

    public PageResult<MessageVO> publicPage(int page, int size) {
        Page<Message> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        Page<Message> result = messageMapper.selectPage(pageParam, Wrappers.<Message>lambdaQuery()
                .eq(Message::getParentId, 0L)
                .eq(Message::getStatus, 1)
                .orderByDesc(Message::getCreatedAt));
        List<Message> mains = result.getRecords();
        if (mains.isEmpty()) {
            return new PageResult<>(Collections.emptyList(), result.getTotal(), result.getCurrent(),
                    result.getSize(), result.getPages());
        }
        List<Long> mainIds = mains.stream().map(Message::getId).toList();
        List<Message> replies = messageMapper.selectList(Wrappers.<Message>lambdaQuery()
                .in(Message::getParentId, mainIds)
                .eq(Message::getStatus, 1)
                .orderByAsc(Message::getCreatedAt));
        List<Long> userIds = new ArrayList<>();
        mains.forEach(message -> userIds.add(message.getUserId()));
        replies.forEach(message -> userIds.add(message.getUserId()));
        Map<Long, UserBriefVO> users = VoHelper.briefMap(userIds, userMapper);
        Map<Long, List<Message>> replyMap = replies.stream()
                .collect(Collectors.groupingBy(Message::getParentId));

        List<MessageVO> records = mains.stream().map(main -> {
            MessageVO vo = toVO(main, users);
            for (Message reply : replyMap.getOrDefault(main.getId(), Collections.emptyList())) {
                vo.getReplies().add(toVO(reply, users));
            }
            return vo;
        }).toList();
        return new PageResult<>(records, result.getTotal(), result.getCurrent(),
                result.getSize(), result.getPages());
    }

    @Transactional
    public MessageVO create(MessageCreateRequest request) {
        Message message = new Message();
        message.setUserId(UserContext.getUserId());
        message.setParentId(0L);
        message.setContent(request.getContent());
        message.setStatus(1);
        messageMapper.insert(message);
        return toVO(message, VoHelper.briefMap(List.of(message.getUserId()), userMapper));
    }

    @Transactional
    public void deleteOwn(Long id) {
        Message message = requireMessage(id);
        if (!message.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能删除自己的留言");
        }
        message.setStatus(0);
        messageMapper.updateById(message);
    }

    public PageResult<MessageVO> adminPage(int page, int size, String keyword) {
        Page<Message> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        var wrapper = Wrappers.<Message>lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Message::getContent, keyword.trim());
        }
        wrapper.orderByDesc(Message::getCreatedAt);
        Page<Message> result = messageMapper.selectPage(pageParam, wrapper);
        List<MessageVO> records = result.getRecords().stream()
                .map(message -> toVO(message, null))
                .toList();
        return new PageResult<>(records, result.getTotal(), result.getCurrent(),
                result.getSize(), result.getPages());
    }

    @Transactional
    public MessageVO reply(Long id, MessageCreateRequest request) {
        Message parent = requireMessage(id);
        if (parent.getParentId() != null && parent.getParentId() != 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能回复主留言");
        }
        Message reply = new Message();
        reply.setUserId(UserContext.getUserId());
        reply.setParentId(parent.getId());
        reply.setContent(request.getContent());
        reply.setStatus(1);
        messageMapper.insert(reply);
        noticeService.send(parent.getUserId(), 4, "管理员回复了你的留言",
                request.getContent(), parent.getId());
        return toVO(reply, VoHelper.briefMap(List.of(reply.getUserId()), userMapper));
    }

    @Transactional
    public void adminDelete(Long id) {
        Message message = requireMessage(id);
        message.setStatus(0);
        messageMapper.updateById(message);
        if (message.getParentId() == null || message.getParentId() == 0) {
            messageMapper.update(null, Wrappers.<Message>lambdaUpdate()
                    .eq(Message::getParentId, message.getId())
                    .set(Message::getStatus, 0));
        }
    }

    private Message requireMessage(Long id) {
        Message message = messageMapper.selectById(id);
        if (message == null || message.getStatus() == null || message.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "留言不存在");
        }
        return message;
    }

    private MessageVO toVO(Message message, Map<Long, UserBriefVO> users) {
        MessageVO vo = new MessageVO();
        vo.setId(message.getId());
        vo.setParentId(message.getParentId());
        vo.setContent(message.getContent());
        vo.setCreatedAt(message.getCreatedAt());
        if (users != null) {
            vo.setUser(users.get(message.getUserId()));
        } else {
            vo.setUser(VoHelper.brief(userMapper.selectById(message.getUserId())));
        }
        return vo;
    }
}
