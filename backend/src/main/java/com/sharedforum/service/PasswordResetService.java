package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sharedforum.common.PageResult;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.UserContext;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.dto.PasswordResetCreateRequest;
import com.sharedforum.dto.PasswordResetHandleRequest;
import com.sharedforum.entity.PasswordResetRequest;
import com.sharedforum.entity.User;
import com.sharedforum.mapper.PasswordResetRequestMapper;
import com.sharedforum.mapper.UserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 密码重置申请服务。
 */
@Service
public class PasswordResetService {

    private static final String TEMP_PASSWORD_CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private final PasswordResetRequestMapper requestMapper;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(PasswordResetRequestMapper requestMapper,
                                UserMapper userMapper,
                                PasswordEncoder passwordEncoder) {
        this.requestMapper = requestMapper;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void create(PasswordResetCreateRequest request) {
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, request.getStudentNo())
                .eq(User::getUsername, request.getUsername())
                .last("LIMIT 1"));
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "学号与用户名不匹配");
        }
        PasswordResetRequest entity = new PasswordResetRequest();
        entity.setStudentNo(request.getStudentNo());
        entity.setUsername(request.getUsername());
        entity.setContact(request.getContact());
        entity.setReason(request.getReason());
        entity.setStatus(0);
        requestMapper.insert(entity);
    }

    public PageResult<PasswordResetRequest> adminPage(int page, int size, Integer status) {
        Page<PasswordResetRequest> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        var wrapper = Wrappers.<PasswordResetRequest>lambdaQuery();
        if (status != null) {
            wrapper.eq(PasswordResetRequest::getStatus, status);
        }
        wrapper.orderByDesc(PasswordResetRequest::getCreatedAt);
        Page<PasswordResetRequest> result = requestMapper.selectPage(pageParam, wrapper);
        return new PageResult<>(result.getRecords(), result.getTotal(), result.getCurrent(),
                result.getSize(), result.getPages());
    }

    @Transactional
    public String handle(Long id, PasswordResetHandleRequest request) {
        PasswordResetRequest entity = requestMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "申请不存在");
        }
        if (entity.getStatus() == null || entity.getStatus() != 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该申请已处理");
        }
        String action = request.getAction().toUpperCase();
        String tempPassword = null;
        if ("RESET".equals(action)) {
            User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                    .eq(User::getStudentNo, entity.getStudentNo())
                    .eq(User::getUsername, entity.getUsername())
                    .last("LIMIT 1"));
            if (user == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
            }
            tempPassword = randomPassword(8);
            user.setPassword(passwordEncoder.encode(tempPassword));
            userMapper.updateById(user);
            entity.setStatus(1);
        } else if ("REJECT".equals(action)) {
            entity.setStatus(2);
        } else {
            throw new BusinessException(ResultCode.BAD_REQUEST, "处理动作只能是 RESET 或 REJECT");
        }
        entity.setHandlerId(UserContext.getUserId());
        entity.setHandleRemark(request.getRemark());
        entity.setHandledAt(LocalDateTime.now());
        requestMapper.updateById(entity);
        return tempPassword;
    }

    private String randomPassword(int length) {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(TEMP_PASSWORD_CHARS.charAt(random.nextInt(TEMP_PASSWORD_CHARS.length())));
        }
        return builder.toString();
    }
}
