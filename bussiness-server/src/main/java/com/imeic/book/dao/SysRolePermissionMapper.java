package com.imeic.book.dao;

import com.imeic.book.entity.SysRolePermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/** 角色-权限关联 Mapper */
@Mapper
public interface SysRolePermissionMapper {

    List<SysRolePermission> listByRoleCodes(@Param("roleCodes") Set<String> roleCodes);

    List<String> selectPermCodesByRoleCodes(@Param("roleCodes") Set<String> roleCodes);

    void deleteByRoleCode(@Param("roleCode") String roleCode);

    void insert(SysRolePermission relation);
}
