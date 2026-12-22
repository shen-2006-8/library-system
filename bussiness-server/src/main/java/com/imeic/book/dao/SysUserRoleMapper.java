package com.imeic.book.dao;

import com.imeic.book.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 用户-角色关联 Mapper */
@Mapper
public interface SysUserRoleMapper {

    List<String> selectRoleCodesByUser(@Param("userId") Long userId);

    void deleteByUser(@Param("userId") Long userId);

    void insert(SysUserRole relation);
}
