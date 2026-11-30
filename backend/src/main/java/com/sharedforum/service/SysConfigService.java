package com.sharedforum.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.sharedforum.dto.SettingsRequest;
import com.sharedforum.entity.SysConfig;
import com.sharedforum.mapper.SysConfigMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统参数服务，键值对来自 sys_config，带内存缓存。
 */
@Service
public class SysConfigService {

    private static final Logger log = LoggerFactory.getLogger(SysConfigService.class);

    public static final String REGISTER_ENABLED = "register_enabled";
    public static final String UPLOAD_MAX_SIZE_MB = "upload_max_size_mb";
    public static final String UPLOAD_ALLOWED_EXT = "upload_allowed_ext";
    public static final String POST_AUDIT_ENABLED = "post_audit_enabled";
    public static final String POST_AUDIT_THRESHOLD = "post_audit_threshold";

    private final SysConfigMapper sysConfigMapper;
    private volatile Map<String, String> cache;

    public SysConfigService(SysConfigMapper sysConfigMapper) {
        this.sysConfigMapper = sysConfigMapper;
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        String value = getString(key, String.valueOf(defaultValue));
        return Boolean.parseBoolean(value);
    }

    public int getInt(String key, int defaultValue) {
        String value = getString(key, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    public String getString(String key, String defaultValue) {
        Map<String, String> values = load();
        return values.getOrDefault(key, defaultValue);
    }

    public SettingsRequest getSettings() {
        SettingsRequest settings = new SettingsRequest();
        settings.setRegisterEnabled(getBoolean(REGISTER_ENABLED, true));
        settings.setUploadMaxSizeMb(getInt(UPLOAD_MAX_SIZE_MB, 20));
        settings.setUploadAllowedExt(getString(UPLOAD_ALLOWED_EXT,
                "pdf,doc,docx,ppt,pptx,xls,xlsx,zip,rar,7z,txt,md,jpg,jpeg,png,gif,webp"));
        settings.setPostAuditEnabled(getBoolean(POST_AUDIT_ENABLED, true));
        settings.setPostAuditThreshold(getInt(POST_AUDIT_THRESHOLD, 3));
        return settings;
    }

    public SettingsRequest update(SettingsRequest request) {
        if (request.getRegisterEnabled() != null) {
            save(REGISTER_ENABLED, String.valueOf(request.getRegisterEnabled()), "是否开放注册");
        }
        if (request.getUploadMaxSizeMb() != null) {
            save(UPLOAD_MAX_SIZE_MB, String.valueOf(request.getUploadMaxSizeMb()), "单文件大小上限（MB）");
        }
        if (request.getUploadAllowedExt() != null) {
            save(UPLOAD_ALLOWED_EXT, request.getUploadAllowedExt(), "允许上传的扩展名");
        }
        if (request.getPostAuditEnabled() != null) {
            save(POST_AUDIT_ENABLED, String.valueOf(request.getPostAuditEnabled()), "是否启用新人发帖审核");
        }
        if (request.getPostAuditThreshold() != null) {
            save(POST_AUDIT_THRESHOLD, String.valueOf(request.getPostAuditThreshold()), "新用户前 N 帖需要审核");
        }
        cache = null;
        return getSettings();
    }

    public void refresh() {
        cache = null;
    }

    private void save(String key, String value, String description) {
        SysConfig existing = sysConfigMapper.selectById(key);
        if (existing == null) {
            SysConfig config = new SysConfig();
            config.setConfigKey(key);
            config.setConfigValue(value);
            config.setDescription(description);
            sysConfigMapper.insert(config);
        } else {
            existing.setConfigValue(value);
            existing.setDescription(description);
            sysConfigMapper.updateById(existing);
        }
    }

    private Map<String, String> load() {
        Map<String, String> current = cache;
        if (current != null) {
            return current;
        }
        Map<String, String> loaded = new LinkedHashMap<>();
        try {
            List<SysConfig> configs = sysConfigMapper.selectList(Wrappers.emptyWrapper());
            for (SysConfig config : configs) {
                loaded.put(config.getConfigKey(), config.getConfigValue());
            }
        } catch (Exception ex) {
            log.warn("Load sys_config failed, using defaults: {}", ex.getMessage());
        }
        cache = loaded;
        return loaded;
    }
}
