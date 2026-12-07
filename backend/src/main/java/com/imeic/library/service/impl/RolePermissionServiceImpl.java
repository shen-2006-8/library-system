package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.common.BusinessException;
import com.imeic.library.entity.SysPermission;
import com.imeic.library.entity.SysRole;
import com.imeic.library.entity.SysRolePermission;
import com.imeic.library.mapper.SysPermissionMapper;
import com.imeic.library.mapper.SysRoleMapper;
import com.imeic.library.mapper.SysRolePermissionMapper;
import com.imeic.library.service.RolePermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RolePermissionServiceImpl implements RolePermissionService {

    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;

    @Override
    public List<Map<String, Object>> listRolesWithPerms() {
        List<SysRole> roles = sysRoleMapper.selectList(
                new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId));
        List<SysRolePermission> all = sysRolePermissionMapper.selectList(null);
        Map<String, Set<String>> permsByRole = all.stream().collect(Collectors.groupingBy(
                SysRolePermission::getRoleCode,
                Collectors.mapping(SysRolePermission::getPermissionCode, Collectors.toSet())));

        List<Map<String, Object>> result = new ArrayList<>();
        for (SysRole role : roles) {
            Map<String, Object> row = new HashMap<>();
            row.put("roleCode", role.getRoleCode());
            row.put("roleName", role.getRoleName());
            row.put("description", role.getDescription());
            row.put("status", role.getStatus());
            row.put("permissionCodes", permsByRole.getOrDefault(role.getRoleCode(), Set.of()));
            result.add(row);
        }
        return result;
    }

    @Override
    public List<SysPermission> listPermissions() {
        return sysPermissionMapper.selectList(
                new LambdaQueryWrapper<SysPermission>()
                        .orderByAsc(SysPermission::getPermissionType)
                        .orderByAsc(SysPermission::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveRolePermissions(String roleCode, List<String> codes) {
        if (!StringUtils.hasText(roleCode)) {
            throw new BusinessException(400, "角色编码不能为空");
        }
        SysRole role = sysRoleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, roleCode));
        if (role == null) {
            throw new BusinessException(404, "角色不存在: " + roleCode);
        }
        // 内置 ADMIN 不允许通过配置页清空授权，避免锁死管理员
        if ("ADMIN".equals(roleCode) && (codes == null || codes.isEmpty())) {
            throw new BusinessException(400, "系统管理员授权不可清空");
        }

        // 校验传入权限码均真实存在，过滤空值
        Set<String> existing = sysPermissionMapper.selectList(null).stream()
                .map(SysPermission::getPermissionCode).collect(Collectors.toSet());
        List<String> valid = codes == null ? List.of() : codes.stream()
                .filter(StringUtils::hasText).distinct()
                .filter(existing::contains).collect(Collectors.toList());

        sysRolePermissionMapper.delete(
                new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleCode, roleCode));

        LocalDateTime now = LocalDateTime.now();
        for (String code : valid) {
            SysRolePermission rp = new SysRolePermission();
            rp.setRoleCode(roleCode);
            rp.setPermissionCode(code);
            rp.setCreateTime(now);
            sysRolePermissionMapper.insert(rp);
        }
    }
}
