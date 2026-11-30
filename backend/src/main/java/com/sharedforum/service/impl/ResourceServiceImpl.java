package com.sharedforum.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sharedforum.common.PageResult;
import com.sharedforum.common.ResultCode;
import com.sharedforum.common.UserContext;
import com.sharedforum.common.exception.BusinessException;
import com.sharedforum.entity.Resource;
import com.sharedforum.mapper.ResourceMapper;
import com.sharedforum.service.ResourceService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 资源服务实现。
 */
@Service
public class ResourceServiceImpl extends ServiceImpl<ResourceMapper, Resource> implements ResourceService {

    private static final int AUDIT_PENDING = 0;
    private static final int AUDIT_APPROVED = 1;
    private static final int AUDIT_REJECTED = 2;
    private static final int MAX_PAGE_SIZE = 50;

    @Override
    public Resource publish(Resource resource) {
        resource.setId(null);
        resource.setUserId(UserContext.getUserId());
        resource.setAuditStatus(AUDIT_PENDING);
        resource.setIsDeleted(0);
        resource.setCreateTime(null);
        save(resource);
        return resource;
    }

    @Override
    public PageResult<Resource> pageQuery(int page, int size, String keyword, Long categoryId) {
        int current = Math.max(page, 1);
        int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Resource> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(Resource::getAuditStatus, AUDIT_APPROVED);

        if (StringUtils.hasText(keyword)) {
            wrapper.like(Resource::getTitle, keyword.trim());
        }
        if (categoryId != null) {
            wrapper.eq(Resource::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Resource::getCreateTime);

        return PageResult.of(page(new Page<>(current, pageSize), wrapper));
    }

    @Override
    public PageResult<Resource> adminPageQuery(int page, int size, String keyword,
                                               Long categoryId, Integer auditStatus) {
        int current = Math.max(page, 1);
        int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Resource> wrapper = Wrappers.lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Resource::getTitle, keyword.trim());
        }
        if (categoryId != null) {
            wrapper.eq(Resource::getCategoryId, categoryId);
        }
        if (auditStatus != null) {
            wrapper.eq(Resource::getAuditStatus, auditStatus);
        }
        wrapper.orderByDesc(Resource::getCreateTime);
        return PageResult.of(page(new Page<>(current, pageSize), wrapper));
    }

    @Override
    public void audit(Long id, Integer status) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "资源ID不能为空");
        }
        if (status == null || (status != AUDIT_PENDING && status != AUDIT_APPROVED && status != AUDIT_REJECTED)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "审核状态不合法");
        }
        if (getById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "资源不存在");
        }

        Resource update = new Resource();
        update.setId(id);
        update.setAuditStatus(status);
        updateById(update);
    }
}
