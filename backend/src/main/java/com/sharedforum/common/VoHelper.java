package com.sharedforum.common;

import com.sharedforum.entity.User;
import com.sharedforum.mapper.UserMapper;
import com.sharedforum.vo.UserBriefVO;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * VO 转换辅助方法。
 */
public final class VoHelper {

    private VoHelper() {
    }

    public static UserBriefVO brief(User user) {
        if (user == null) {
            return null;
        }
        return new UserBriefVO(user.getId(), user.getNickname(), user.getAvatar());
    }

    public static Map<Long, UserBriefVO> briefMap(Collection<Long> userIds, UserMapper userMapper) {
        List<Long> ids = userIds.stream().filter(id -> id != null).distinct().toList();
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return userMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(User::getId, VoHelper::brief, (a, b) -> a));
    }

    public static String postStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待审核";
            case 1 -> "已发布";
            case 2 -> "已驳回";
            case 3 -> "已下架";
            case 4 -> "已删除";
            default -> "未知";
        };
    }

    public static <T, R> List<R> mapList(List<T> list, Function<T, R> mapper) {
        return list.stream().map(mapper).toList();
    }

    public static boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
