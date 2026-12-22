package com.imeic.book.dao;

import com.imeic.book.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/** 权限 Mapper */
@Mapper
public interface SysPermissionMapper {

    List<SysPermission> listAll();
}
