package com.imeic.book.controller;

import com.imeic.book.common.CurrentUser;
import com.imeic.book.common.Result;
import com.imeic.book.common.RoleGuard;
import com.imeic.book.dao.SysPermissionMapper;
import com.imeic.book.dao.SysRoleMapper;
import com.imeic.book.entity.SysPermission;
import com.imeic.book.entity.SysRole;
import com.imeic.book.entity.User;
import com.imeic.book.service.ApprovalService;
import com.imeic.book.service.PermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 角色与权限接口（仅 ADMIN 可分配）
 */
@RestController
@RequestMapping("/api/admin/roles")
public class RolePermissionController {

    @Autowired
    private SysRoleMapper roleMapper;

    @Autowired
    private SysPermissionMapper permissionMapper;

    @Autowired
    private PermissionService permissionService;

    @Autowired
    private ApprovalService approvalService;

    @GetMapping
    public Result<List<SysRole>> roles(HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        return Result.ok(roleMapper.listAll());
    }

    @GetMapping("/permissions")
    public Result<List<SysPermission>> permissions(HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        return Result.ok(permissionMapper.listAll());
    }

    @GetMapping("/{roleCode}/permissions")
    public Result<Set<String>> permissionsOfRole(@PathVariable String roleCode, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        return Result.ok(permissionService.permCodesByRole(roleCode));
    }

    /**
     * 权限调整不再直改：必须走"提议 → 另一管理员复核 → 系统执行"
     */
    @PutMapping("/{roleCode}/permissions")
    public Result<Void> assign(@PathVariable String roleCode,
                               @RequestBody Map<String, Set<String>> body,
                               HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        RoleGuard.requirePerm(operator, "role:manage", "无权配置角色权限");

        Map<String, Object> payload = new HashMap<>();
        payload.put("roleCode", roleCode);
        payload.put("permissionCodes", body.get("permissionCodes") == null
                ? new HashSet<>() : body.get("permissionCodes"));
        Map<String, Object> proposal = new HashMap<>();
        proposal.put("bizType", ApprovalService.TYPE_PRIVILEGE);
        proposal.put("bizKey", roleCode);
        proposal.put("title", "角色权限调整（" + roleCode + "）");
        proposal.put("payload", payload);
        approvalService.propose(operator, proposal);

        return new Result<>(200, "已提交复核：需另一名管理员批准后由系统执行", null);
    }
}
