package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sharedforum.common.PageResult;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.UserContext;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.dto.PasswordUpdateRequest;
import com.sharedforum.dto.UserUpdateRequest;
import com.sharedforum.entity.DownloadRecord;
import com.sharedforum.entity.User;
import com.sharedforum.mapper.DownloadRecordMapper;
import com.sharedforum.mapper.UserMapper;
import com.sharedforum.vo.UserVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.security.SecureRandom;
import java.util.List;

/**
 * 用户与个人中心服务。
 */
@Service
public class UserService {

    private static final String TEMP_PASSWORD_CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private final UserMapper userMapper;
    private final DownloadRecordMapper downloadRecordMapper;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;
    private final SecureRandom random = new SecureRandom();

    public UserService(UserMapper userMapper,
                       DownloadRecordMapper downloadRecordMapper,
                       PasswordEncoder passwordEncoder,
                       FileStorageService fileStorageService) {
        this.userMapper = userMapper;
        this.downloadRecordMapper = downloadRecordMapper;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
    }

    public User getCurrentUser() {
        User user = userMapper.selectById(UserContext.getUserId());
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "账号不存在或已被禁用");
        }
        return user;
    }

    public UserVO getCurrentUserVO() {
        return toUserVO(getCurrentUser(), true);
    }

    public UserVO getPublicProfile(Long id) {
        User user = userMapper.selectById(id);
        if (user == null || (user.getStatus() != null && user.getStatus() == 2)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        Long currentId = UserContext.getUserIdOrNull();
        boolean self = currentId != null && currentId.equals(id);
        return toUserVO(user, self);
    }

    @Transactional
    public UserVO updateProfile(UserUpdateRequest request) {
        User user = getCurrentUser();
        user.setNickname(request.getNickname());
        user.setMajor(request.getMajor());
        user.setGrade(request.getGrade());
        user.setContact(request.getContact());
        user.setSignature(request.getSignature());
        userMapper.updateById(user);
        return toUserVO(user, true);
    }

    @Transactional
    public void changePassword(PasswordUpdateRequest request) {
        User user = getCurrentUser();
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "原密码错误");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(user);
    }

    @Transactional
    public String uploadAvatar(MultipartFile file) {
        User user = getCurrentUser();
        String url = fileStorageService.storeAvatar(file);
        user.setAvatar(url);
        userMapper.updateById(user);
        return url;
    }

    public PageResult<UserVO> adminPage(int page, int size, String studentNo,
                                        String username, Integer status) {
        Page<User> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        var wrapper = Wrappers.<User>lambdaQuery();
        if (StringUtils.hasText(studentNo)) {
            wrapper.like(User::getStudentNo, studentNo.trim());
        }
        if (StringUtils.hasText(username)) {
            wrapper.like(User::getUsername, username.trim());
        }
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }
        wrapper.orderByDesc(User::getCreatedAt);
        Page<User> result = userMapper.selectPage(pageParam, wrapper);
        List<UserVO> records = result.getRecords().stream()
                .map(user -> toUserVO(user, true))
                .toList();
        return new PageResult<>(records, result.getTotal(), result.getCurrent(),
                result.getSize(), result.getPages());
    }

    public UserVO adminDetail(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return toUserVO(user, true);
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        if (status == null || status < 0 || status > 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户状态不合法");
        }
        User user = requireUser(id);
        user.setStatus(status);
        userMapper.updateById(user);
    }

    @Transactional
    public String resetPassword(Long id) {
        User user = requireUser(id);
        String tempPassword = randomPassword(8);
        user.setPassword(passwordEncoder.encode(tempPassword));
        userMapper.updateById(user);
        return tempPassword;
    }

    @Transactional
    public void updateRole(Long id, Integer role) {
        if (role == null || (role != 0 && role != 1)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "角色不合法");
        }
        User user = requireUser(id);
        user.setRole(role);
        userMapper.updateById(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = requireUser(id);
        anonymize(user);
        userMapper.updateById(user);
    }

    @Transactional
    public void deleteSelf() {
        User user = getCurrentUser();
        anonymize(user);
        userMapper.updateById(user);
    }

    public PageResult<DownloadRecord> myDownloads(int page, int size) {
        Long userId = UserContext.getUserId();
        Page<DownloadRecord> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        Page<DownloadRecord> result = downloadRecordMapper.selectPage(pageParam,
                Wrappers.<DownloadRecord>lambdaQuery()
                        .eq(DownloadRecord::getUserId, userId)
                        .orderByDesc(DownloadRecord::getLastDownloadAt));
        return new PageResult<>(result.getRecords(), result.getTotal(), result.getCurrent(),
                result.getSize(), result.getPages());
    }

    public UserVO toUserVO(User user, boolean full) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setMajor(user.getMajor());
        vo.setGrade(user.getGrade());
        vo.setSignature(user.getSignature());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setPostCount(user.getApprovedPostCount() == null ? 0L : user.getApprovedPostCount().longValue());
        vo.setCreatedAt(user.getCreatedAt());
        if (full) {
            vo.setStudentNo(user.getStudentNo());
            vo.setUsername(user.getUsername());
            vo.setContact(user.getContact());
        }
        return vo;
    }

    private User requireUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private void anonymize(User user) {
        user.setStatus(2);
        user.setNickname("已注销用户");
        user.setAvatar(null);
        user.setContact(null);
        user.setSignature(null);
        user.setPassword(passwordEncoder.encode(randomPassword(16)));
    }

    private String randomPassword(int length) {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(TEMP_PASSWORD_CHARS.charAt(random.nextInt(TEMP_PASSWORD_CHARS.length())));
        }
        return builder.toString();
    }
}
