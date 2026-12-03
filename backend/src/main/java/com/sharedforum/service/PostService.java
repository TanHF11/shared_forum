package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sharedforum.common.PageResult;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.UserContext;
import com.sharedforum.common.VoHelper;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.dto.AuditRequest;
import com.sharedforum.dto.PostSaveRequest;
import com.sharedforum.entity.Board;
import com.sharedforum.entity.Post;
import com.sharedforum.entity.PostAttachment;
import com.sharedforum.entity.PostFavorite;
import com.sharedforum.entity.PostLike;
import com.sharedforum.entity.User;
import com.sharedforum.mapper.BoardMapper;
import com.sharedforum.mapper.PostAttachmentMapper;
import com.sharedforum.mapper.PostFavoriteMapper;
import com.sharedforum.mapper.PostLikeMapper;
import com.sharedforum.mapper.PostMapper;
import com.sharedforum.mapper.UserMapper;
import com.sharedforum.vo.AttachmentVO;
import com.sharedforum.vo.PostBriefVO;
import com.sharedforum.vo.PostDetailVO;
import com.sharedforum.vo.UserBriefVO;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 帖子服务。
 */
@Service
public class PostService {

    private final PostMapper postMapper;
    private final BoardMapper boardMapper;
    private final UserMapper userMapper;
    private final PostAttachmentMapper attachmentMapper;
    private final PostLikeMapper likeMapper;
    private final PostFavoriteMapper favoriteMapper;
    private final UserService userService;
    private final SysConfigService sysConfigService;
    private final NoticeService noticeService;

    public PostService(PostMapper postMapper,
                       BoardMapper boardMapper,
                       UserMapper userMapper,
                       PostAttachmentMapper attachmentMapper,
                       PostLikeMapper likeMapper,
                       PostFavoriteMapper favoriteMapper,
                       UserService userService,
                       SysConfigService sysConfigService,
                       NoticeService noticeService) {
        this.postMapper = postMapper;
        this.boardMapper = boardMapper;
        this.userMapper = userMapper;
        this.attachmentMapper = attachmentMapper;
        this.likeMapper = likeMapper;
        this.favoriteMapper = favoriteMapper;
        this.userService = userService;
        this.sysConfigService = sysConfigService;
        this.noticeService = noticeService;
    }

    public PageResult<PostBriefVO> publicPage(int page, int size, Long boardId, String keyword,
                                              String sort, LocalDateTime startTime, LocalDateTime endTime) {
        Page<Post> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        var wrapper = Wrappers.<Post>lambdaQuery().eq(Post::getStatus, 1);
        if (boardId != null) {
            wrapper.eq(Post::getBoardId, boardId);
        }
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            String pattern = "%" + value + "%";
            wrapper.and(w -> w.like(Post::getTitle, value)
                    .or().like(Post::getContent, value)
                    .or().exists("SELECT 1 FROM post_attachment pa"
                                    + " WHERE pa.post_id = post.id AND pa.status = 1"
                                    + " AND pa.original_name LIKE {0}", pattern));
        }
        if (startTime != null) {
            wrapper.ge(Post::getCreatedAt, startTime);
        }
        if (endTime != null) {
            wrapper.le(Post::getCreatedAt, endTime);
        }
        if ("hot".equalsIgnoreCase(sort)) {
            wrapper.last("ORDER BY (view_count + like_count * 2 + comment_count * 3) DESC");
        } else if ("lastComment".equalsIgnoreCase(sort)) {
            wrapper.orderByDesc(Post::getLastCommentAt).orderByDesc(Post::getCreatedAt);
        } else {
            wrapper.orderByDesc(Post::getIsTop).orderByDesc(Post::getCreatedAt);
        }
        Page<Post> result = postMapper.selectPage(pageParam, wrapper);
        return toPageResult(result.getRecords(), result);
    }

    public PostDetailVO detail(Long id) {
        Post post = postMapper.selectById(id);
        if (post == null || post.getStatus() == null || post.getStatus() == 4) {
            throw new BusinessException(ResultCode.NOT_FOUND, "帖子不存在");
        }
        Long currentUserId = UserContext.getUserIdOrNull();
        boolean admin = isAdmin();
        boolean author = currentUserId != null && currentUserId.equals(post.getUserId());
        if (post.getStatus() != 1 && !admin && !author) {
            throw new BusinessException(ResultCode.NOT_FOUND, "帖子不存在");
        }
        postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .eq(Post::getId, id)
                .setSql("view_count = view_count + 1"));
        post.setViewCount((post.getViewCount() == null ? 0 : post.getViewCount()) + 1);
        return toDetail(post, currentUserId, false);
    }

    @Transactional
    public PostDetailVO create(PostSaveRequest request) {
        Board board = boardMapper.selectById(request.getBoardId());
        if (board == null || board.getStatus() == null || board.getStatus() != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "板块不存在或已隐藏");
        }
        User user = userService.getCurrentUser();
        boolean admin = isAdmin();
        int approved = user.getApprovedPostCount() == null ? 0 : user.getApprovedPostCount();
        int threshold = sysConfigService.getInt(SysConfigService.POST_AUDIT_THRESHOLD, 3);
        boolean auditEnabled = sysConfigService.getBoolean(SysConfigService.POST_AUDIT_ENABLED, true);
        boolean needAudit = !admin && auditEnabled && approved < threshold;

        Post post = new Post();
        post.setBoardId(board.getId());
        post.setUserId(user.getId());
        post.setTitle(request.getTitle().trim());
        post.setContent(request.getContent());
        post.setTags(joinTags(request.getTags()));
        post.setStatus(needAudit ? 0 : 1);
        post.setRejectReason(null);
        post.setIsTop(0);
        post.setIsEssence(0);
        post.setViewCount(0L);
        post.setLikeCount(0L);
        post.setFavoriteCount(0L);
        post.setCommentCount(0L);
        postMapper.insert(post);

        if (!needAudit) {
            if (!admin) {
                incrementApprovedPostCount(user.getId());
            }
            adjustBoardPostCount(board.getId(), 1);
        }

        PostDetailVO vo = toDetail(post, user.getId(), false);
        vo.setNeedAudit(needAudit);
        return vo;
    }

    @Transactional
    public PostDetailVO update(Long id, PostSaveRequest request) {
        Post post = requirePost(id);
        assertOwnerOrAdmin(post);
        Board board = boardMapper.selectById(request.getBoardId());
        if (board == null || board.getStatus() == null || board.getStatus() != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "板块不存在或已隐藏");
        }
        Long oldBoardId = post.getBoardId();
        boolean wasPublished = post.getStatus() != null && post.getStatus() == 1;
        post.setBoardId(board.getId());
        post.setTitle(request.getTitle().trim());
        post.setContent(request.getContent());
        post.setTags(joinTags(request.getTags()));
        if (post.getStatus() == 2) {
            post.setStatus(0);
            post.setRejectReason(null);
        }
        if (wasPublished && !Objects.equals(oldBoardId, board.getId())) {
            adjustBoardPostCount(oldBoardId, -1);
            adjustBoardPostCount(board.getId(), 1);
        }
        postMapper.updateById(post);
        return toDetail(post, UserContext.getUserIdOrNull(), false);
    }

    @Transactional
    public void deleteOwn(Long id) {
        Post post = requirePost(id);
        if (!post.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能删除自己的帖子");
        }
        softDelete(post);
    }

    public PageResult<PostBriefVO> myPosts(int page, int size, Integer status) {
        Page<Post> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        var wrapper = Wrappers.<Post>lambdaQuery()
                .eq(Post::getUserId, UserContext.getUserId())
                .ne(Post::getStatus, 4);
        if (status != null) {
            wrapper.eq(Post::getStatus, status);
        }
        wrapper.orderByDesc(Post::getCreatedAt);
        Page<Post> result = postMapper.selectPage(pageParam, wrapper);
        return toPageResult(result.getRecords(), result);
    }

    public PageResult<PostBriefVO> myFavorites(int page, int size) {
        Long userId = UserContext.getUserId();
        Page<PostFavorite> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        Page<PostFavorite> result = favoriteMapper.selectPage(pageParam,
                Wrappers.<PostFavorite>lambdaQuery()
                        .eq(PostFavorite::getUserId, userId)
                        .orderByDesc(PostFavorite::getCreatedAt));
        List<Long> postIds = result.getRecords().stream().map(PostFavorite::getPostId).toList();
        List<Post> posts = orderedPosts(postIds);
        return toPageResult(posts, result.getTotal(), result.getCurrent(), result.getSize(), result.getPages());
    }

    public PageResult<PostBriefVO> myLikes(int page, int size) {
        Long userId = UserContext.getUserId();
        Page<PostLike> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        Page<PostLike> result = likeMapper.selectPage(pageParam,
                Wrappers.<PostLike>lambdaQuery()
                        .eq(PostLike::getUserId, userId)
                        .orderByDesc(PostLike::getCreatedAt));
        List<Long> postIds = result.getRecords().stream().map(PostLike::getPostId).toList();
        List<Post> posts = orderedPosts(postIds);
        return toPageResult(posts, result.getTotal(), result.getCurrent(), result.getSize(), result.getPages());
    }

    public PageResult<PostBriefVO> adminPage(int page, int size, Long boardId, Integer status,
                                             Long userId, String keyword) {
        Page<Post> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        var wrapper = Wrappers.<Post>lambdaQuery();
        if (boardId != null) {
            wrapper.eq(Post::getBoardId, boardId);
        }
        if (status != null) {
            wrapper.eq(Post::getStatus, status);
        }
        if (userId != null) {
            wrapper.eq(Post::getUserId, userId);
        }
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            String pattern = "%" + value + "%";
            wrapper.and(w -> w.like(Post::getTitle, value)
                    .or().like(Post::getContent, value)
                    .or().exists("SELECT 1 FROM post_attachment pa"
                                    + " WHERE pa.post_id = post.id AND pa.status = 1"
                                    + " AND pa.original_name LIKE {0}", pattern));
        }
        wrapper.orderByDesc(Post::getCreatedAt);
        Page<Post> result = postMapper.selectPage(pageParam, wrapper);
        return toPageResult(result.getRecords(), result);
    }

    public PostDetailVO adminDetail(Long id) {
        Post post = requirePost(id);
        return toDetail(post, null, true);
    }

    @Transactional
    public void audit(Long id, AuditRequest request) {
        Post post = requirePost(id);
        if (post.getStatus() == null || post.getStatus() != 0) {
            throw new BusinessException(ResultCode.CONFLICT, "只允许审核待审核帖子");
        }
        String result = request.getResult().toUpperCase();
        boolean approve = "APPROVE".equals(result);
        if (!approve && !"REJECT".equals(result)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "审核结果只能是 APPROVE 或 REJECT");
        }
        String reason = request.getReason();
        if (!approve && !StringUtils.hasText(reason)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "驳回必须填写理由");
        }
        int newStatus = approve ? 1 : 2;
        int rows = postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .eq(Post::getId, id)
                .eq(Post::getStatus, 0)
                .set(Post::getStatus, newStatus)
                .set(Post::getRejectReason, approve ? null : reason.trim()));
        if (rows == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "帖子状态已变化，请刷新后重试");
        }
        if (approve) {
            incrementApprovedPostCount(post.getUserId());
            adjustBoardPostCount(post.getBoardId(), 1);
            noticeService.send(post.getUserId(), 2, "帖子审核通过",
                    "你的帖子《" + post.getTitle() + "》已审核通过", post.getId());
        } else {
            // 驳回扣减信用计数；计数最低为 0，避免 UNSIGNED 字段下溢。
            decrementApprovedPostCount(post.getUserId());
            noticeService.send(post.getUserId(), 2, "帖子审核驳回",
                    "你的帖子《" + post.getTitle() + "》被驳回：" + reason.trim(), post.getId());
        }
    }

    @Transactional
    public void updateTop(Long id, boolean top) {
        Post post = requirePost(id);
        post.setIsTop(top ? 1 : 0);
        postMapper.updateById(post);
    }

    @Transactional
    public void updateEssence(Long id, boolean essence) {
        Post post = requirePost(id);
        post.setIsEssence(essence ? 1 : 0);
        postMapper.updateById(post);
    }

    @Transactional
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 1 && status != 3)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "帖子状态只能是 1 或 3");
        }
        Post post = requirePost(id);
        if (Objects.equals(post.getStatus(), status)) {
            return;
        }
        if (post.getStatus() == 1 && status == 3) {
            // 已发布帖子因违规被下架：清空审核信用，后续发帖重新按新用户规则审核。
            adjustBoardPostCount(post.getBoardId(), -1);
            resetApprovedPostCount(post.getUserId());
        } else if (post.getStatus() == 3 && status == 1) {
            // 恢复上架：重新计入信用计数。
            adjustBoardPostCount(post.getBoardId(), 1);
            incrementApprovedPostCount(post.getUserId());
        }
        post.setStatus(status);
        postMapper.updateById(post);
    }

    @Transactional
    public void adminDelete(Long id) {
        softDelete(requirePost(id));
    }

    @Transactional
    public void batchAudit(List<Long> ids, AuditRequest request) {
        if (ids != null) {
            ids.forEach(id -> audit(id, request));
        }
    }

    @Transactional
    public void batchDelete(List<Long> ids) {
        if (ids != null) {
            ids.forEach(id -> softDelete(requirePost(id)));
        }
    }

    public void incrementLikeCount(Long postId, int delta) {
        postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .eq(Post::getId, postId)
                .setSql("like_count = GREATEST(like_count + " + delta + ", 0)"));
    }

    public void incrementFavoriteCount(Long postId, int delta) {
        postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .eq(Post::getId, postId)
                .setSql("favorite_count = GREATEST(favorite_count + " + delta + ", 0)"));
    }

    public void incrementCommentCount(Long postId, int delta) {
        postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .eq(Post::getId, postId)
                .setSql("comment_count = GREATEST(comment_count + " + delta + ", 0)")
                .set(delta > 0, Post::getLastCommentAt, LocalDateTime.now()));
    }

    public Post requirePost(Long id) {
        Post post = postMapper.selectById(id);
        if (post == null || post.getStatus() == null || post.getStatus() == 4) {
            throw new BusinessException(ResultCode.NOT_FOUND, "帖子不存在");
        }
        return post;
    }

    public boolean canView(Post post, Long userId) {
        return post != null && (post.getStatus() == 1
                || (userId != null && userId.equals(post.getUserId()))
                || isAdmin());
    }

    private void softDelete(Post post) {
        // 只对“已发布、已计入信用”的帖子扣减，避免待审/已驳回/已下架帖子重复扣分。
        if (post.getStatus() == 1) {
            adjustBoardPostCount(post.getBoardId(), -1);
            decrementApprovedPostCount(post.getUserId());
        }
        post.setStatus(4);
        postMapper.updateById(post);
    }

    private void assertOwnerOrAdmin(Post post) {
        if (!post.getUserId().equals(UserContext.getUserId()) && !isAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能编辑自己的帖子");
        }
    }

    private void incrementApprovedPostCount(Long userId) {
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .setSql("approved_post_count = approved_post_count + 1"));
    }

    private void decrementApprovedPostCount(Long userId) {
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .setSql("approved_post_count = IF(approved_post_count > 0, approved_post_count - 1, 0)"));
    }

    /**
     * 违规下架后清空审核信用，使后续发帖重新进入“新用户 N 次审核”流程。
     */
    private void resetApprovedPostCount(Long userId) {
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getApprovedPostCount, 0));
    }

    private void adjustBoardPostCount(Long boardId, int delta) {
        boardMapper.update(null, Wrappers.<Board>lambdaUpdate()
                .eq(Board::getId, boardId)
                .setSql("post_count = GREATEST(post_count + " + delta + ", 0)"));
    }

    private List<Post> orderedPosts(Collection<Long> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Post> map = postMapper.selectBatchIds(postIds).stream()
                .filter(post -> post.getStatus() != null && post.getStatus() != 4)
                .collect(Collectors.toMap(Post::getId, Function.identity(), (a, b) -> a));
        List<Post> posts = new ArrayList<>();
        for (Long id : postIds) {
            Post post = map.get(id);
            if (post != null) {
                posts.add(post);
            }
        }
        return posts;
    }

    private PageResult<PostBriefVO> toPageResult(List<Post> posts, Page<?> page) {
        return toPageResult(posts, page.getTotal(), page.getCurrent(), page.getSize(), page.getPages());
    }

    private PageResult<PostBriefVO> toPageResult(List<Post> posts, long total,
                                                 long current, long size, long pages) {
        return new PageResult<>(toBriefList(posts), total, current, size, pages);
    }

    private List<PostBriefVO> toBriefList(List<Post> posts) {
        if (posts == null || posts.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> boardIds = posts.stream().map(Post::getBoardId).distinct().toList();
        List<Long> userIds = posts.stream().map(Post::getUserId).distinct().toList();
        List<Long> postIds = posts.stream().map(Post::getId).toList();

        Map<Long, Board> boardMap = boardMapper.selectBatchIds(boardIds).stream()
                .collect(Collectors.toMap(Board::getId, Function.identity(), (a, b) -> a));
        Map<Long, UserBriefVO> userMap = VoHelper.briefMap(userIds, userMapper);
        Set<Long> attachmentPostIds = attachmentMapper.selectList(Wrappers.<PostAttachment>lambdaQuery()
                        .in(PostAttachment::getPostId, postIds)
                        .eq(PostAttachment::getStatus, 1))
                .stream().map(PostAttachment::getPostId).collect(Collectors.toSet());

        List<PostBriefVO> result = new ArrayList<>(posts.size());
        for (Post post : posts) {
            PostBriefVO vo = new PostBriefVO();
            fillBrief(vo, post, boardMap.get(post.getBoardId()), userMap.get(post.getUserId()),
                    attachmentPostIds.contains(post.getId()));
            result.add(vo);
        }
        return result;
    }

    private PostDetailVO toDetail(Post post, Long currentUserId, boolean adminView) {
        Board board = boardMapper.selectById(post.getBoardId());
        User author = userMapper.selectById(post.getUserId());
        boolean hasAttachment = attachmentMapper.selectCount(Wrappers.<PostAttachment>lambdaQuery()
                .eq(PostAttachment::getPostId, post.getId())
                .eq(PostAttachment::getStatus, 1)) > 0;

        PostDetailVO vo = new PostDetailVO();
        fillBrief(vo, post, board, VoHelper.brief(author), hasAttachment);
        vo.setContent(post.getContent());
        vo.setTags(parseTags(post.getTags()));
        vo.setRejectReason(post.getRejectReason());
        vo.setLiked(currentUserId != null && likeMapper.selectCount(Wrappers.<PostLike>lambdaQuery()
                .eq(PostLike::getUserId, currentUserId)
                .eq(PostLike::getPostId, post.getId())) > 0);
        vo.setFavorited(currentUserId != null && favoriteMapper.selectCount(Wrappers.<PostFavorite>lambdaQuery()
                .eq(PostFavorite::getUserId, currentUserId)
                .eq(PostFavorite::getPostId, post.getId())) > 0);
        vo.setAttachments(attachmentMapper.selectList(Wrappers.<PostAttachment>lambdaQuery()
                        .eq(PostAttachment::getPostId, post.getId())
                        .eq(PostAttachment::getStatus, 1)
                        .orderByAsc(PostAttachment::getId))
                .stream().map(this::toAttachmentVO).toList());
        return vo;
    }

    private void fillBrief(PostBriefVO vo, Post post, Board board, UserBriefVO author, boolean hasAttachment) {
        vo.setId(post.getId());
        vo.setBoardId(post.getBoardId());
        vo.setBoardName(board == null ? null : board.getName());
        vo.setAuthor(author);
        vo.setTitle(post.getTitle());
        vo.setStatus(post.getStatus());
        vo.setStatusText(VoHelper.postStatusText(post.getStatus()));
        vo.setIsTop(post.getIsTop());
        vo.setIsEssence(post.getIsEssence());
        vo.setViewCount(post.getViewCount());
        vo.setLikeCount(post.getLikeCount());
        vo.setFavoriteCount(post.getFavoriteCount());
        vo.setCommentCount(post.getCommentCount());
        vo.setHasAttachment(hasAttachment);
        vo.setCreatedAt(post.getCreatedAt());
        vo.setLastCommentAt(post.getLastCommentAt());
    }

    public AttachmentVO toAttachmentVO(PostAttachment attachment) {
        String type = attachment.getFileType();
        boolean previewable = "pdf".equalsIgnoreCase(type)
                || Set.of("jpg", "jpeg", "png", "gif", "webp").contains(
                type == null ? "" : type.toLowerCase());
        return new AttachmentVO(attachment.getId(), attachment.getOriginalName(),
                attachment.getFileSize(), attachment.getFileType(), attachment.getDownloadCount(),
                previewable, attachment.getCreatedAt());
    }

    private String joinTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        return tags.stream().filter(StringUtils::hasText).map(String::trim)
                .collect(Collectors.joining(","));
    }

    private List<String> parseTags(String tags) {
        if (!StringUtils.hasText(tags)) {
            return new ArrayList<>();
        }
        return Arrays.stream(tags.split(",")).filter(StringUtils::hasText).toList();
    }

    public boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
