package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.entity.SysRolePermission;
import com.imeic.library.entity.SysUserRole;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.SysRolePermissionMapper;
import com.imeic.library.mapper.SysUserRoleMapper;
import com.imeic.library.mapper.UserMapper;
import com.imeic.library.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 权限服务实现：RBAC 角色/权限加载，兼容 users.role 冗余字段
 */
@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService {

    private final UserMapper userMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;

    @Override
    public Set<String> roleCodes(Long userId) {
        Set<String> roles = new HashSet<>();
        if (userId != null) {
            List<SysUserRole> userRoles = sysUserRoleMapper.selectList(
                    new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
            roles.addAll(userRoles.stream().map(SysUserRole::getRoleCode)
                    .filter(StringUtils::hasText).collect(Collectors.toSet()));
        }
        // 兜底：关联表缺失时用 users.role
        if (roles.isEmpty() && userId != null) {
            User user = userMapper.selectById(userId);
            if (user != null && StringUtils.hasText(user.getRole())) {
                roles.add(user.getRole());
            }
        }
        return roles;
    }

    @Override
    public Set<String> permissionCodes(Long userId) {
        Set<String> roles = roleCodes(userId);
        if (roles.isEmpty()) {
            return new HashSet<>();
        }
        List<SysRolePermission> rolePerms = sysRolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>().in(SysRolePermission::getRoleCode, roles));
        return rolePerms.stream().map(SysRolePermission::getPermissionCode)
                .filter(StringUtils::hasText).collect(Collectors.toSet());
    }

    @Override
    public Set<String> permissionCodesByUsername(String username) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        return user == null ? new HashSet<>() : permissionCodes(user.getId());
    }

    @Override
    public User loadWithAuthorities(String username) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) {
            return null;
        }
        Set<String> roles = roleCodes(user.getId());
        Set<String> perms = permissionCodes(user.getId());
        user.setRoles(roles);
        user.setPermissions(perms);
        return user;
    }
}
