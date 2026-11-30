package com.sharedforum.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sharedforum.entity.Message;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MessageMapper extends BaseMapper<Message> {
}
