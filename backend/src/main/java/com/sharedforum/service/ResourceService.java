package com.sharedforum.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sharedforum.common.PageResult;
import com.sharedforum.entity.Resource;

/**
 * 资源服务。
 */
public interface ResourceService extends IService<Resource> {

    /**
     * 发布资源：自动填充当前登录用户，审核状态默认为待审核。
     *
     * @param resource 资源信息
     * @return 保存后的资源
     */
    Resource publish(Resource resource);

    /**
     * 分页查询已审核通过的资源。
     *
     * @param page       页码，从 1 开始
     * @param size       每页条数
     * @param keyword    标题关键词，可为空
     * @param categoryId 分类ID，可为空
     * @return 分页结果
     */
    PageResult<Resource> pageQuery(int page, int size, String keyword, Long categoryId);

    /**
     * 管理端分页查询资源，可按审核状态筛选。
     */
    PageResult<Resource> adminPageQuery(int page, int size, String keyword,
                                        Long categoryId, Integer auditStatus);

    /**
     * 审核资源。
     *
     * @param id     资源ID
     * @param status 审核状态：0待审，1通过，2拒绝
     */
    void audit(Long id, Integer status);
}
