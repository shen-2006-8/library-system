package com.imeic.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.imeic.library.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
