package com.sharedforum.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sharedforum.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户表 Mapper。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
