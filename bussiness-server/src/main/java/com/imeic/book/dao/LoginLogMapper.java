package com.imeic.book.dao;

import com.imeic.book.entity.LoginLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 登录日志 Mapper */
@Mapper
public interface LoginLogMapper {

    void insert(LoginLog log);

    List<LoginLog> selectList(@Param("username") String username);
}
