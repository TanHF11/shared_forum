package com.sharedforum.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sharedforum.entity.Resource;
import org.apache.ibatis.annotations.Mapper;

/**
 * 资源表 Mapper。
 */
@Mapper
public interface ResourceMapper extends BaseMapper<Resource> {
}
