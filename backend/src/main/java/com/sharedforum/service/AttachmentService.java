package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sharedforum.common.PageResult;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.UserContext;
import com.sharedforum.common.VoHelper;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.entity.DownloadRecord;
import com.sharedforum.entity.Post;
import com.sharedforum.entity.PostAttachment;
import com.sharedforum.mapper.DownloadRecordMapper;
import com.sharedforum.mapper.PostAttachmentMapper;
import com.sharedforum.mapper.PostMapper;
import com.sharedforum.mapper.UserMapper;
import com.sharedforum.vo.AdminAttachmentVO;
import com.sharedforum.vo.AttachmentVO;
import com.sharedforum.vo.UserBriefVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 帖子附件服务。
 */
@Service
public class AttachmentService {

    private static final Set<String> PREVIEWABLE = Set.of(
            "pdf", "jpg", "jpeg", "png", "gif", "webp");

    private final PostAttachmentMapper attachmentMapper;
    private final PostMapper postMapper;
    private final DownloadRecordMapper downloadRecordMapper;
    private final UserMapper userMapper;
    private final FileStorageService fileStorageService;
    private final PostService postService;

    public AttachmentService(PostAttachmentMapper attachmentMapper,
                             PostMapper postMapper,
                             DownloadRecordMapper downloadRecordMapper,
                             UserMapper userMapper,
                             FileStorageService fileStorageService,
                             PostService postService) {
        this.attachmentMapper = attachmentMapper;
        this.postMapper = postMapper;
        this.downloadRecordMapper = downloadRecordMapper;
        this.userMapper = userMapper;
        this.fileStorageService = fileStorageService;
        this.postService = postService;
    }

    @Transactional
    public AttachmentVO upload(Long postId, MultipartFile file) {
        Post post = postService.requirePost(postId);
        Long userId = UserContext.getUserId();
        if (!post.getUserId().equals(userId) && !VoHelper.isAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能给自己的帖子上传附件");
        }
        long count = attachmentMapper.selectCount(Wrappers.<PostAttachment>lambdaQuery()
                .eq(PostAttachment::getPostId, postId)
                .eq(PostAttachment::getStatus, 1));
        if (count >= 5) {
            throw new BusinessException(ResultCode.CONFLICT, "单帖最多上传5个附件");
        }

        FileStorageService.StoredFile stored = fileStorageService.storeFile(
                file, "post", FileStorageService.RESOURCE_EXTENSIONS, FileStorageService.MAX_FILE_SIZE);

        PostAttachment attachment = new PostAttachment();
        attachment.setPostId(postId);
        attachment.setUploaderId(userId);
        attachment.setOriginalName(stored.originalName());
        attachment.setStoredName(stored.storedName());
        attachment.setFilePath(stored.filePath());
        attachment.setFileUrl(stored.relativeUrl());
        attachment.setFileSize(stored.fileSize());
        attachment.setFileType(stored.fileType());
        attachment.setMimeType(stored.mimeType());
        attachment.setDownloadCount(0L);
        attachment.setStatus(1);
        attachmentMapper.insert(attachment);
        return toAttachmentVO(attachment);
    }

    public DownloadResource download(Long id, boolean preview) {
        PostAttachment attachment = requireAttachment(id);
        Post post = postService.requirePost(attachment.getPostId());
        if (!postService.canView(post, UserContext.getUserId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "附件不存在");
        }
        if (preview && !isPreviewable(attachment.getFileType())) {
            throw new BusinessException(ResultCode.UNSUPPORTED_MEDIA_TYPE, "该文件类型仅支持下载");
        }
        Path path = fileStorageService.resolve(attachment.getFileUrl());
        if (!Files.exists(path)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文件不存在");
        }

        attachmentMapper.update(null, Wrappers.<PostAttachment>lambdaUpdate()
                .eq(PostAttachment::getId, id)
                .setSql("download_count = download_count + 1"));
        recordDownload(attachment);
        return new DownloadResource(path, attachment.getOriginalName(),
                attachment.getMimeType(), preview ? "inline" : "attachment");
    }

    @Transactional
    public void delete(Long id) {
        PostAttachment attachment = requireAttachment(id);
        Post post = postMapper.selectById(attachment.getPostId());
        boolean owner = post != null && post.getUserId().equals(UserContext.getUserId());
        if (!owner && !VoHelper.isAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能删除自己上传的附件");
        }
        attachment.setStatus(0);
        attachmentMapper.updateById(attachment);
        fileStorageService.deleteQuietly(attachment.getFileUrl());
    }

    public PageResult<AdminAttachmentVO> adminPage(int page, int size, Long postId, String keyword) {
        Page<PostAttachment> pageParam = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 50));
        var wrapper = Wrappers.<PostAttachment>lambdaQuery();
        if (postId != null) {
            wrapper.eq(PostAttachment::getPostId, postId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(PostAttachment::getOriginalName, keyword.trim());
        }
        wrapper.orderByDesc(PostAttachment::getCreatedAt);
        Page<PostAttachment> result = attachmentMapper.selectPage(pageParam, wrapper);
        List<PostAttachment> attachments = result.getRecords();
        Map<Long, String> postTitles = attachments.isEmpty() ? Map.of()
                : postMapper.selectBatchIds(attachments.stream().map(PostAttachment::getPostId)
                .distinct().toList()).stream()
                .collect(Collectors.toMap(Post::getId, Post::getTitle, (a, b) -> a));
        Map<Long, UserBriefVO> uploaders = VoHelper.briefMap(
                attachments.stream().map(PostAttachment::getUploaderId).toList(), userMapper);
        List<AdminAttachmentVO> records = attachments.stream()
                .map(attachment -> new AdminAttachmentVO(
                        attachment.getId(),
                        attachment.getPostId(),
                        postTitles.get(attachment.getPostId()),
                        uploaders.get(attachment.getUploaderId()),
                        attachment.getOriginalName(),
                        attachment.getFileSize(),
                        attachment.getFileType(),
                        attachment.getDownloadCount(),
                        attachment.getStatus(),
                        attachment.getCreatedAt()))
                .toList();
        return new PageResult<>(records, result.getTotal(), result.getCurrent(),
                result.getSize(), result.getPages());
    }

    @Transactional
    public int cleanup() {
        List<PostAttachment> attachments = attachmentMapper.selectList(Wrappers.<PostAttachment>lambdaQuery()
                .eq(PostAttachment::getStatus, 1));
        int removed = 0;
        for (PostAttachment attachment : attachments) {
            try {
                if (!Files.exists(fileStorageService.resolve(attachment.getFileUrl()))) {
                    attachment.setStatus(0);
                    attachmentMapper.updateById(attachment);
                    removed++;
                }
            } catch (Exception ignored) {
                // 单个文件异常不影响其他文件。
            }
        }
        return removed;
    }

    public PostAttachment requireAttachment(Long id) {
        PostAttachment attachment = attachmentMapper.selectById(id);
        if (attachment == null || attachment.getStatus() == null || attachment.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "附件不存在");
        }
        return attachment;
    }

    public AttachmentVO toAttachmentVO(PostAttachment attachment) {
        return new AttachmentVO(attachment.getId(), attachment.getOriginalName(),
                attachment.getFileSize(), attachment.getFileType(), attachment.getDownloadCount(),
                isPreviewable(attachment.getFileType()), attachment.getCreatedAt());
    }

    private void recordDownload(PostAttachment attachment) {
        Long userId = UserContext.getUserId();
        DownloadRecord record = downloadRecordMapper.selectOne(Wrappers.<DownloadRecord>lambdaQuery()
                .eq(DownloadRecord::getUserId, userId)
                .eq(DownloadRecord::getAttachmentId, attachment.getId()));
        if (record == null) {
            record = new DownloadRecord();
            record.setUserId(userId);
            record.setAttachmentId(attachment.getId());
            record.setPostId(attachment.getPostId());
            record.setDownloadTimes(1);
            record.setLastDownloadAt(LocalDateTime.now());
            downloadRecordMapper.insert(record);
        } else {
            record.setDownloadTimes(record.getDownloadTimes() == null ? 1 : record.getDownloadTimes() + 1);
            record.setLastDownloadAt(LocalDateTime.now());
            downloadRecordMapper.updateById(record);
        }
    }

    private boolean isPreviewable(String fileType) {
        return fileType != null && PREVIEWABLE.contains(fileType.toLowerCase());
    }

    public record DownloadResource(
            Path path,
            String originalName,
            String contentType,
            String disposition
    ) {
    }
}
