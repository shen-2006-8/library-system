package com.imeic.book.controller;

import com.imeic.book.common.CurrentUser;
import com.imeic.book.common.PageResult;
import com.imeic.book.common.Result;
import com.imeic.book.common.RoleGuard;
import com.imeic.book.entity.User;
import com.imeic.book.service.LogService;
import com.imeic.book.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 用户管理接口（仅 ADMIN）
 */
@RestController
@RequestMapping("/api/admin/users")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private LogService logService;

    @GetMapping
    public Result<PageResult<User>> list(@RequestParam(defaultValue = "1") int page,
                                          @RequestParam(required = false, defaultValue = "10") int size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) String role,
                                          HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        return Result.ok(userService.pageList(page, size, keyword, role));
    }

    @PostMapping
    public Result<Void> create(@RequestBody User dto, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        userService.create(dto);
        logService.recordOperation(operator, "user:add", "User", String.valueOf(dto.getUsername()),
                request.getMethod(), request.getRequestURI(), null, 1, "新增用户", CurrentUser.clientIp(request));
        return Result.ok();
    }

    @PutMapping
    public Result<Void> update(@RequestBody User dto, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        userService.update(dto, UserService.OperatorGuard.of(operator.getId()));
        logService.recordOperation(operator, "user:edit", "User", String.valueOf(dto.getId()),
                request.getMethod(), request.getRequestURI(), null, 1, "更新用户信息", CurrentUser.clientIp(request));
        return Result.ok();
    }

    @PutMapping("/{id}/role")
    public Result<Void> updateRole(@PathVariable Long id, @RequestBody Map<String, String> body, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        RoleGuard.requirePerm(operator, "role:manage", "无权调整用户角色");
        User target = userService.getById(id);
        if (target == null) {
            throw new com.imeic.book.common.BusinessException(404, "用户不存在");
        }
        if (id.equals(operator.getId())) {
            throw new com.imeic.book.common.BusinessException(403, "不能调整自己的角色，权限变更须由另一管理员复核");
        }
        if ("ADMIN".equals(target.getRole())) {
            throw new com.imeic.book.common.BusinessException(403, "不能调整其他管理员的角色");
        }
        if ("ADMIN".equals(body.get("role"))) {
            throw new com.imeic.book.common.BusinessException(409,
                    "授予系统管理员须双人复核：请在「审批中心」提交授权变更，由另一名管理员批准");
        }
        userService.updateRole(id, body.get("role"));
        logService.recordOperation(operator, "user:role", "User", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1, "调整用户角色", CurrentUser.clientIp(request));
        return Result.ok();
    }

    @PutMapping("/{id}/password")
    public Result<Void> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> body, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        User target = userService.getById(id);
        if (target != null && "ADMIN".equals(target.getRole()) && !id.equals(operator.getId())) {
            throw new com.imeic.book.common.BusinessException(403, "不能重置其他管理员的密码");
        }
        userService.resetPassword(id, body.get("password"));
        logService.recordOperation(operator, "user:password", "User", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1, "重置用户密码", CurrentUser.clientIp(request));
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        User target = userService.getById(id);
        if (target != null && "ADMIN".equals(target.getRole())) {
            throw new com.imeic.book.common.BusinessException(403, "不能删除管理员账号");
        }
        userService.logicDelete(id, operator.getId());
        logService.recordOperation(operator, "user:delete", "User", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1, "删除用户", CurrentUser.clientIp(request));
        return Result.ok();
    }

    @PutMapping("/{id}/block")
    public Result<Void> block(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        User target = userService.getById(id);
        if (target != null && "ADMIN".equals(target.getRole())) {
            throw new com.imeic.book.common.BusinessException(403, "不能拉黑管理员账号");
        }
        String reason = body == null ? null : body.get("reason");
        userService.block(id, reason);
        logService.recordOperation(operator, "user:block", "User", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1, "拉黑用户", CurrentUser.clientIp(request));
        return Result.ok();
    }

    @PutMapping("/{id}/unblock")
    public Result<Void> unblock(@PathVariable Long id, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        userService.unblock(id);
        logService.recordOperation(operator, "user:unblock", "User", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1, "解除拉黑", CurrentUser.clientIp(request));
        return Result.ok();
    }

    @GetMapping("/distribution")
    public Result<List<Map<String, Object>>> distribution(HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        return Result.ok(userService.roleDistribution());
    }
}
