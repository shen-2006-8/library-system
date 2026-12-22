package com.imeic.book.dao;

import com.imeic.book.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 角色 Mapper */
@Mapper
public interface SysRoleMapper {

    List<SysRole> listAll();

    SysRole selectByCode(@Param("roleCode") String roleCode);
}
