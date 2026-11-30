package com.sharedforum.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sharedforum.entity.Notice;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NoticeMapper extends BaseMapper<Notice> {
}
