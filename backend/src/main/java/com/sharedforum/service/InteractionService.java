package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.UserContext;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.entity.Post;
import com.sharedforum.entity.PostFavorite;
import com.sharedforum.entity.PostLike;
import com.sharedforum.mapper.PostFavoriteMapper;
import com.sharedforum.mapper.PostLikeMapper;
import com.sharedforum.mapper.PostMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 点赞、收藏服务。
 */
@Service
public class InteractionService {

    private final PostMapper postMapper;
    private final PostLikeMapper likeMapper;
    private final PostFavoriteMapper favoriteMapper;
    private final PostService postService;

    public InteractionService(PostMapper postMapper,
                              PostLikeMapper likeMapper,
                              PostFavoriteMapper favoriteMapper,
                              PostService postService) {
        this.postMapper = postMapper;
        this.likeMapper = likeMapper;
        this.favoriteMapper = favoriteMapper;
        this.postService = postService;
    }

    @Transactional
    public void like(Long postId) {
        requirePublishedPost(postId);
        Long userId = UserContext.getUserId();
        if (likeMapper.selectCount(Wrappers.<PostLike>lambdaQuery()
                .eq(PostLike::getUserId, userId)
                .eq(PostLike::getPostId, postId)) > 0) {
            return;
        }
        PostLike like = new PostLike();
        like.setUserId(userId);
        like.setPostId(postId);
        try {
            likeMapper.insert(like);
            postService.incrementLikeCount(postId, 1);
        } catch (DuplicateKeyException ignored) {
            // 并发重复点击，保持幂等。
        }
    }

    @Transactional
    public void unlike(Long postId) {
        Long userId = UserContext.getUserId();
        int rows = likeMapper.delete(Wrappers.<PostLike>lambdaQuery()
                .eq(PostLike::getUserId, userId)
                .eq(PostLike::getPostId, postId));
        if (rows > 0) {
            postService.incrementLikeCount(postId, -1);
        }
    }

    @Transactional
    public void favorite(Long postId) {
        requirePublishedPost(postId);
        Long userId = UserContext.getUserId();
        if (favoriteMapper.selectCount(Wrappers.<PostFavorite>lambdaQuery()
                .eq(PostFavorite::getUserId, userId)
                .eq(PostFavorite::getPostId, postId)) > 0) {
            return;
        }
        PostFavorite favorite = new PostFavorite();
        favorite.setUserId(userId);
        favorite.setPostId(postId);
        try {
            favoriteMapper.insert(favorite);
            postService.incrementFavoriteCount(postId, 1);
        } catch (DuplicateKeyException ignored) {
            // 并发重复点击，保持幂等。
        }
    }

    @Transactional
    public void unfavorite(Long postId) {
        Long userId = UserContext.getUserId();
        int rows = favoriteMapper.delete(Wrappers.<PostFavorite>lambdaQuery()
                .eq(PostFavorite::getUserId, userId)
                .eq(PostFavorite::getPostId, postId));
        if (rows > 0) {
            postService.incrementFavoriteCount(postId, -1);
        }
    }

    private void requirePublishedPost(Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null || post.getStatus() == null || post.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "帖子不存在");
        }
    }
}
