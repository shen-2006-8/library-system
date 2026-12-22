package com.imeic.book.service;

import com.imeic.book.dao.SysRolePermissionMapper;
import com.imeic.book.dao.SysUserRoleMapper;
import com.imeic.book.entity.SysRolePermission;
import com.imeic.book.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * RBAC 角色 / 权限装载服务
 */
@Service
public class PermissionService {

    @Autowired
    private SysUserRoleMapper userRoleMapper;

    @Autowired
    private SysRolePermissionMapper rolePermissionMapper;

    public Set<String> roleCodes(Long userId) {
        List<String> codes = userRoleMapper.selectRoleCodesByUser(userId);
        return codes == null ? new HashSet<>() : new HashSet<>(codes);
    }

    public Set<String> permissionCodes(Long userId) {
        Set<String> roles = roleCodes(userId);
        if (roles.isEmpty()) {
            return new HashSet<>();
        }
        List<String> perms = rolePermissionMapper.selectPermCodesByRoleCodes(roles);
        return perms == null ? new HashSet<>() : new HashSet<>(perms);
    }

    /** 查询某角色已拥有的权限编码集合 */
    public Set<String> permCodesByRole(String roleCode) {
        List<SysRolePermission> relations = rolePermissionMapper.listByRoleCodes(
                java.util.Collections.singleton(roleCode));
        Set<String> codes = new HashSet<>();
        for (SysRolePermission relation : relations) {
            codes.add(relation.getPermissionCode());
        }
        return codes;
    }

    /** 重置某角色的权限集合（先清后插） */
    @org.springframework.transaction.annotation.Transactional
    public void assignRolePermissions(String roleCode, Set<String> permissionCodes) {
        rolePermissionMapper.deleteByRoleCode(roleCode);
        if (permissionCodes == null || permissionCodes.isEmpty()) {
            return;
        }
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        for (String code : permissionCodes) {
            SysRolePermission relation = new SysRolePermission();
            relation.setRoleCode(roleCode);
            relation.setPermissionCode(code);
            relation.setCreateTime(now);
            rolePermissionMapper.insert(relation);
        }
    }

    /** 回填角色与权限集合到用户实体（不落库） */
    public User fillAuthorities(User user) {
        if (user == null || user.getId() == null) {
            return user;
        }
        Set<String> roles = roleCodes(user.getId());
        // 主角色兜底：users.role 与 RBAC 关联任一来源都视为有效
        if (roles.isEmpty() && user.getRole() != null) {
            roles.add(user.getRole());
        }
        user.setRoles(roles);
        user.setPermissions(permissionCodes(user.getId()));
        return user;
    }
}
