package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.dto.RolePermsRequest;
import com.imeic.library.entity.SysPermission;
import com.imeic.library.service.RolePermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 角色-权限配置接口：仅 ADMIN。角色-菜单-按钮三级授权保存后即时生效（重新登录/刷新鉴权即可）。
 */
@RestController
@RequestMapping("/admin/roles")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RolePermissionController {

    private final RolePermissionService rolePermissionService;

    /** 角色列表 + 各角色已授权权限码 */
    @GetMapping
    public Result<List<Map<String, Object>>> listRoles() {
        return Result.ok(rolePermissionService.listRolesWithPerms());
    }

    /** 全部权限位（菜单 / 按钮） */
    @GetMapping("/permissions")
    public Result<List<SysPermission>> listPermissions() {
        return Result.ok(rolePermissionService.listPermissions());
    }

    /** 保存某角色的授权（覆盖式重建） */
    @PutMapping("/{roleCode}/permissions")
    @OperationLog(action = "role:manage", targetType = "SysRole")
    public Result<Void> save(@PathVariable String roleCode, @RequestBody RolePermsRequest request) {
        rolePermissionService.saveRolePermissions(roleCode, request.getPermissionCodes());
        return Result.ok();
    }
}
