package com.imeic.library.service;

import com.imeic.library.entity.User;

import java.util.Set;

/**
 * 权限服务：加载用户角色编码与权限编码（RBAC）
 */
public interface PermissionService {

    /** 按用户ID查询角色编码集合（空则回退 users.role 兜底） */
    Set<String> roleCodes(Long userId);

    /** 按用户ID查询权限编码集合 */
    Set<String> permissionCodes(Long userId);

    /** 按账号查询权限编码集合 */
    Set<String> permissionCodesByUsername(String username);

    /** 加载用户及其角色、权限（供认证上下文与 /auth/me 下发使用） */
    User loadWithAuthorities(String username);
}
