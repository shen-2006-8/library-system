package com.imeic.library.service;

import com.imeic.library.entity.SysPermission;

import java.util.List;
import java.util.Map;

/**
 * 角色-权限配置服务：角色/权限查询与授权保存（仅 ADMIN 调用）
 */
public interface RolePermissionService {

    /** 角色列表，附带各角色已授权权限码集合 */
    List<Map<String, Object>> listRolesWithPerms();

    /** 全部权限位（菜单 / 按钮），供授权树渲染 */
    List<SysPermission> listPermissions();

    /**
     * 保存角色授权：事务内先清空该角色旧授权，再按传入权限码重建。
     *
     * @param roleCode 角色编码
     * @param codes    权限码集合
     */
    void saveRolePermissions(String roleCode, List<String> codes);
}
