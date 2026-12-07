package com.imeic.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.imeic.library.entity.Message;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MessageMapper extends BaseMapper<Message> {
}
