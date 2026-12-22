package com.imeic.book.dao;

import com.imeic.book.entity.SysApproval;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 审批单 Mapper */
@Mapper
public interface SysApprovalMapper {

    void insert(SysApproval approval);

    SysApproval selectById(@Param("id") Long id);

    List<SysApproval> selectList(@Param("bizType") String bizType,
                                 @Param("status") String status);

    void update(SysApproval approval);
}
