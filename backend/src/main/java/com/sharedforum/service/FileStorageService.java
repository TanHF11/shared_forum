package com.sharedforum.service;

import com.sharedforum.common.ResultCode;
import com.sharedforum.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * 本地文件存储服务。
 */
@Service
public class FileStorageService {

    public static final long MAX_FILE_SIZE = 20L * 1024 * 1024;
    public static final long MAX_AVATAR_SIZE = 2L * 1024 * 1024;

    public static final Set<String> RESOURCE_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx",
            "zip", "rar", "7z", "txt", "md",
            "jpg", "jpeg", "png", "gif", "webp"
    );

    public static final Set<String> IMAGE_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "gif", "webp"
    );

    private final Path uploadRoot;

    public FileStorageService(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String store(MultipartFile file) {
        return storeFile(file, "resource", RESOURCE_EXTENSIONS, MAX_FILE_SIZE).relativeUrl();
    }

    public String storeAvatar(MultipartFile file) {
        return storeFile(file, "avatar", IMAGE_EXTENSIONS, MAX_AVATAR_SIZE).relativeUrl();
    }

    public StoredFile storeFile(MultipartFile file,
                                String subdir,
                                Set<String> allowedExtensions,
                                long maxSize) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "上传文件不能为空");
        }
        if (file.getSize() > maxSize) {
            throw new BusinessException(ResultCode.PAYLOAD_TOO_LARGE,
                    "文件大小不能超过 " + (maxSize / 1024 / 1024) + "MB");
        }

        String originalName = StringUtils.cleanPath(
                Objects.requireNonNullElse(file.getOriginalFilename(), ""));
        String extension = StringUtils.getFilenameExtension(originalName);
        if (!StringUtils.hasText(extension)) {
            throw new BusinessException(ResultCode.UNSUPPORTED_MEDIA_TYPE, "文件缺少扩展名");
        }

        extension = extension.toLowerCase(Locale.ROOT);
        if (!allowedExtensions.contains(extension)) {
            throw new BusinessException(ResultCode.UNSUPPORTED_MEDIA_TYPE, "不支持的文件类型");
        }

        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path targetDir = uploadRoot.resolve(subdir).normalize();
        Path target = targetDir.resolve(storedName).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "非法的文件路径");
        }

        try {
            Files.createDirectories(targetDir);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "文件保存失败");
        }

        String relativeUrl = "/uploads/" + subdir + "/" + storedName;
        return new StoredFile(
                originalName,
                storedName,
                subdir + "/" + storedName,
                relativeUrl,
                file.getSize(),
                extension,
                file.getContentType()
        );
    }

    public Path resolve(String relativeUrl) {
        if (!StringUtils.hasText(relativeUrl)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文件不存在");
        }
        String path = relativeUrl.startsWith("/uploads/")
                ? relativeUrl.substring("/uploads/".length())
                : relativeUrl.replaceFirst("^/+", "");
        Path target = uploadRoot.resolve(path).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "非法的文件路径");
        }
        return target;
    }

    public void deleteQuietly(String relativeUrl) {
        try {
            if (StringUtils.hasText(relativeUrl)) {
                Files.deleteIfExists(resolve(relativeUrl));
            }
        } catch (Exception ignored) {
            // 文件已不存在时忽略。
        }
    }

    public record StoredFile(
            String originalName,
            String storedName,
            String filePath,
            String relativeUrl,
            long fileSize,
            String fileType,
            String mimeType
    ) {
    }
}
