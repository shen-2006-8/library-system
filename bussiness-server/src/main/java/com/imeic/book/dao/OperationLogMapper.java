package com.imeic.book.dao;

import com.imeic.book.entity.OperationLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 操作日志 Mapper */
@Mapper
public interface OperationLogMapper {

    void insert(OperationLog log);

    List<OperationLog> selectList(@Param("username") String username, @Param("action") String action);
}
