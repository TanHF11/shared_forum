package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sharedforum.common.PageResult;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.UserContext;
import com.sharedforum.common.VoHelper;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.dto.CommentCreateRequest;
import com.sharedforum.entity.Comment;
import com.sharedforum.entity.Post;
import com.sharedforum.mapper.CommentMapper;
import com.sharedforum.mapper.PostMapper;
import com.sharedforum.mapper.UserMapper;
import com.sharedforum.vo.CommentVO;
import com.sharedforum.vo.UserBriefVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 回帖服务。
 */
@Service
public class CommentService {

    private final CommentMapper commentMapper;
    private final PostMapper postMapper;
    private final UserMapper userMapper;
    private final NoticeService noticeService;
    private final PostService postService;

    public CommentService(CommentMapper commentMapper,
                          PostMapper postMapper,
                          UserMapper userMapper,
                          NoticeService noticeService,
                          PostService postService) {
        this.commentMapper = commentMapper;
        this.postMapper = postMapper;
        this.userMapper = userMapper;
        this.noticeService = noticeService;
        this.postService = postService;
    }

    public PageResult<CommentVO> listByPost(Long postId, int page, int size) {
        Post post = postMapper.selectById(postId);
        if (post == null || post.getStatus() == null || post.getStatus() == 4) {
            throw new BusinessException(ResultCode.NOT_FOUND, "帖子不存在");
        }
        if (post.getStatus() != 1 && !VoHelper.isAdmin()
                && !post.getUserId().equals(UserContext.getUserIdOrNull())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "帖子不存在");
        }

        Page<Comment> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        Page<Comment> result = commentMapper.selectPage(pageParam, Wrappers.<Comment>lambdaQuery()
                .eq(Comment::getPostId, postId)
                .eq(Comment::getParentId, 0L)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getFloorNo));
        List<Comment> mains = result.getRecords();
        List<CommentVO> records = buildTree(mains, post);
        return new PageResult<>(records, result.getTotal(), result.getCurrent(),
                result.getSize(), result.getPages());
    }

    @Transactional
    public CommentVO create(Long postId, CommentCreateRequest request) {
        Post post = postMapper.selectById(postId);
        if (post == null || post.getStatus() == null || post.getStatus() != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "帖子不存在或不可回复");
        }
        Long userId = UserContext.getUserId();
        long parentId = request.getParentId() == null ? 0L : request.getParentId();
        Long replyToUserId = request.getReplyToUserId();
        Integer floorNo = null;

        if (parentId != 0) {
            Comment parent = commentMapper.selectById(parentId);
            if (parent == null || !Objects.equals(parent.getPostId(), postId)
                    || parent.getStatus() == null || parent.getStatus() != 1) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "回复的楼层不存在");
            }
            if (parent.getParentId() != null && parent.getParentId() != 0) {
                parentId = parent.getParentId();
            }
            if (replyToUserId == null) {
                replyToUserId = parent.getUserId();
            }
        } else {
            Comment lastFloor = commentMapper.selectOne(Wrappers.<Comment>lambdaQuery()
                    .eq(Comment::getPostId, postId)
                    .eq(Comment::getParentId, 0L)
                    .orderByDesc(Comment::getFloorNo)
                    .last("LIMIT 1"));
            floorNo = lastFloor == null || lastFloor.getFloorNo() == null
                    ? 1
                    : lastFloor.getFloorNo() + 1;
        }

        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setParentId(parentId);
        comment.setReplyToUserId(replyToUserId);
        comment.setFloorNo(floorNo);
        comment.setContent(request.getContent());
        comment.setStatus(1);
        commentMapper.insert(comment);
        postService.incrementCommentCount(postId, 1);

        if (replyToUserId != null && !replyToUserId.equals(userId)) {
            noticeService.send(replyToUserId, 1, "有人回复了你",
                    "你的回帖收到了新回复", postId);
        }
        return toVO(comment, post.getTitle(), VoHelper.briefMap(List.of(userId), userMapper),
                replyToUserId == null ? Collections.emptyMap()
                        : VoHelper.briefMap(List.of(replyToUserId), userMapper));
    }

    @Transactional
    public void update(Long id, String content) {
        if (!StringUtils.hasText(content)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "回帖内容不能为空");
        }
        Comment comment = requireComment(id);
        if (!comment.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能编辑自己的回帖");
        }
        if (comment.getCreatedAt() != null
                && comment.getCreatedAt().isBefore(LocalDateTime.now().minusMinutes(10))) {
            throw new BusinessException(ResultCode.FORBIDDEN, "回帖发布超过10分钟，不能编辑");
        }
        comment.setContent(content);
        commentMapper.updateById(comment);
    }

    @Transactional
    public void deleteOwn(Long id) {
        Comment comment = requireComment(id);
        if (!comment.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能删除自己的回帖");
        }
        softDelete(comment);
    }

    public PageResult<CommentVO> myComments(int page, int size) {
        Page<Comment> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        Page<Comment> result = commentMapper.selectPage(pageParam, Wrappers.<Comment>lambdaQuery()
                .eq(Comment::getUserId, UserContext.getUserId())
                .ne(Comment::getStatus, 0)
                .orderByDesc(Comment::getCreatedAt));
        List<Comment> comments = result.getRecords();
        Map<Long, String> postTitles = comments.isEmpty() ? Collections.emptyMap()
                : postMapper.selectBatchIds(comments.stream().map(Comment::getPostId).distinct().toList())
                .stream().collect(Collectors.toMap(Post::getId, Post::getTitle, (a, b) -> a));
        Map<Long, UserBriefVO> users = VoHelper.briefMap(
                comments.stream().map(Comment::getUserId).toList(), userMapper);
        List<CommentVO> records = comments.stream()
                .map(comment -> toVO(comment, postTitles.get(comment.getPostId()), users, users))
                .toList();
        return new PageResult<>(records, result.getTotal(), result.getCurrent(),
                result.getSize(), result.getPages());
    }

    public PageResult<CommentVO> adminPage(int page, int size, Long postId, Long userId,
                                           String keyword, Integer status) {
        Page<Comment> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        var wrapper = Wrappers.<Comment>lambdaQuery();
        if (postId != null) {
            wrapper.eq(Comment::getPostId, postId);
        }
        if (userId != null) {
            wrapper.eq(Comment::getUserId, userId);
        }
        if (status != null) {
            wrapper.eq(Comment::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Comment::getContent, keyword.trim());
        }
        wrapper.orderByDesc(Comment::getCreatedAt);
        Page<Comment> result = commentMapper.selectPage(pageParam, wrapper);
        List<Comment> comments = result.getRecords();
        Map<Long, String> postTitles = comments.isEmpty() ? Collections.emptyMap()
                : postMapper.selectBatchIds(comments.stream().map(Comment::getPostId).distinct().toList())
                .stream().collect(Collectors.toMap(Post::getId, Post::getTitle, (a, b) -> a));
        List<CommentVO> records = comments.stream()
                .map(comment -> toVO(comment, postTitles.get(comment.getPostId()), null, null))
                .toList();
        return new PageResult<>(records, result.getTotal(), result.getCurrent(),
                result.getSize(), result.getPages());
    }

    @Transactional
    public void adminDelete(Long id) {
        softDelete(requireComment(id));
    }

    @Transactional
    public void restore(Long id) {
        Comment comment = requireComment(id);
        if (comment.getStatus() == 0) {
            comment.setStatus(1);
            commentMapper.updateById(comment);
            postService.incrementCommentCount(comment.getPostId(), 1);
        }
    }

    private List<CommentVO> buildTree(List<Comment> mains, Post post) {
        if (mains.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> mainIds = mains.stream().map(Comment::getId).toList();
        List<Comment> children = commentMapper.selectList(Wrappers.<Comment>lambdaQuery()
                .in(Comment::getParentId, mainIds)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getCreatedAt));
        List<Long> userIds = new ArrayList<>();
        mains.forEach(comment -> userIds.add(comment.getUserId()));
        children.forEach(comment -> {
            userIds.add(comment.getUserId());
            if (comment.getReplyToUserId() != null) {
                userIds.add(comment.getReplyToUserId());
            }
        });
        Map<Long, UserBriefVO> users = VoHelper.briefMap(userIds, userMapper);

        Map<Long, List<Comment>> childrenMap = children.stream()
                .collect(Collectors.groupingBy(Comment::getParentId));
        List<CommentVO> result = new ArrayList<>();
        for (Comment main : mains) {
            CommentVO vo = toVO(main, post.getTitle(), users, users);
            for (Comment child : childrenMap.getOrDefault(main.getId(), Collections.emptyList())) {
                vo.getChildren().add(toVO(child, post.getTitle(), users, users));
            }
            result.add(vo);
        }
        return result;
    }

    private CommentVO toVO(Comment comment, String postTitle,
                           Map<Long, UserBriefVO> users,
                           Map<Long, UserBriefVO> replyUsers) {
        CommentVO vo = new CommentVO();
        vo.setId(comment.getId());
        vo.setPostId(comment.getPostId());
        vo.setPostTitle(postTitle);
        vo.setStatus(comment.getStatus());
        vo.setParentId(comment.getParentId());
        vo.setFloorNo(comment.getFloorNo());
        vo.setContent(comment.getContent());
        vo.setCreatedAt(comment.getCreatedAt());
        if (users != null) {
            vo.setUser(users.get(comment.getUserId()));
        } else {
            vo.setUser(VoHelper.brief(userMapper.selectById(comment.getUserId())));
        }
        if (comment.getReplyToUserId() != null) {
            if (replyUsers != null) {
                vo.setReplyToUser(replyUsers.get(comment.getReplyToUserId()));
            } else {
                vo.setReplyToUser(VoHelper.brief(userMapper.selectById(comment.getReplyToUserId())));
            }
        }
        return vo;
    }

    private Comment requireComment(Long id) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "回帖不存在");
        }
        return comment;
    }

    private void softDelete(Comment comment) {
        if (comment.getStatus() != null && comment.getStatus() == 0) {
            return;
        }
        long children = comment.getParentId() != null && comment.getParentId() == 0
                ? commentMapper.selectCount(Wrappers.<Comment>lambdaQuery()
                .eq(Comment::getParentId, comment.getId())
                .eq(Comment::getStatus, 1))
                : 0;
        commentMapper.update(null, Wrappers.<Comment>lambdaUpdate()
                .eq(Comment::getParentId, comment.getId())
                .eq(Comment::getStatus, 1)
                .set(Comment::getStatus, 0));
        comment.setStatus(0);
        commentMapper.updateById(comment);
        postService.incrementCommentCount(comment.getPostId(), -(int) (1 + children));
    }
}
