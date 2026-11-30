package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.dto.LoginRequest;
import com.sharedforum.dto.RegisterRequest;
import com.sharedforum.entity.User;
import com.sharedforum.mapper.UserMapper;
import com.sharedforum.security.JwtService;
import com.sharedforum.vo.LoginVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 认证服务。
 */
@Service
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SysConfigService sysConfigService;

    public AuthService(UserMapper userMapper,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       SysConfigService sysConfigService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.sysConfigService = sysConfigService;
    }

    @Transactional
    public LoginVO register(RegisterRequest request) {
        if (!sysConfigService.getBoolean(SysConfigService.REGISTER_ENABLED, true)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "当前未开放注册");
        }
        if (request.getUsername().matches("^\\d{10}$")) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户名不能是纯10位数字");
        }
        if (userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getStudentNo, request.getStudentNo())) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "学号已注册");
        }
        if (userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, request.getUsername())) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已被占用");
        }

        User user = new User();
        user.setStudentNo(request.getStudentNo());
        user.setUsername(request.getUsername());
        user.setNickname(request.getNickname());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(0);
        user.setStatus(1);
        user.setApprovedPostCount(0);
        userMapper.insert(user);
        return buildLoginVO(user);
    }

    public LoginVO login(LoginRequest request) {
        String account = request.resolveAccount();
        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, account)
                .or()
                .eq(User::getStudentNo, account)
                .last("LIMIT 1"));

        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用");
        }

        User update = new User();
        update.setId(user.getId());
        update.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(update);

        return buildLoginVO(user);
    }

    private LoginVO buildLoginVO(User user) {
        String token = jwtService.generateToken(user.getId());
        return new LoginVO(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                new LoginVO.UserInfo(
                        user.getId(),
                        user.getStudentNo(),
                        user.getUsername(),
                        user.getNickname(),
                        user.getAvatar(),
                        user.getRole(),
                        user.getStatus(),
                        user.getApprovedPostCount() == null ? 0L : user.getApprovedPostCount().longValue(),
                        user.getCreatedAt()
                )
        );
    }
}
