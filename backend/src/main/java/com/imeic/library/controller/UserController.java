package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.User;
import com.imeic.library.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 用户管理接口：仅系统管理员可访问（方法级 @PreAuthorize 兜底，/admin/** 由 SecurityConfig 保护）
 */
@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    @GetMapping
    public Result<PageResult<User>> list(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role) {
        return Result.ok(userService.pageList(current, size, keyword, role));
    }

    @PostMapping
    @OperationLog(action = "user:manage", targetType = "User")
    public Result<User> create(@RequestBody User user) {
        return Result.ok(userService.create(user));
    }

    @PutMapping("/{id}/status")
    @OperationLog(action = "user:manage", targetType = "User")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.updateStatus(id, status);
        return Result.ok();
    }

    @PutMapping("/{id}/role")
    @OperationLog(action = "user:manage", targetType = "User")
    public Result<Void> updateRole(@PathVariable Long id, @RequestParam String role) {
        userService.updateRole(id, role);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @OperationLog(action = "user:manage", targetType = "User")
    public Result<Void> updateProfile(@PathVariable Long id, @RequestBody User profile) {
        userService.updateProfile(id, profile);
        return Result.ok();
    }

    @PutMapping("/{id}/password")
    @OperationLog(action = "user:manage", targetType = "User")
    public Result<Void> resetPassword(@PathVariable Long id) {
        userService.resetPassword(id);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @OperationLog(action = "user:manage", targetType = "User")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.ok();
    }

    @PutMapping("/{id}/block")
    @OperationLog(action = "user:manage", targetType = "User")
    public Result<Void> block(@PathVariable Long id, @RequestParam(required = false) String reason) {
        userService.block(id, reason);
        return Result.ok();
    }

    @PutMapping("/{id}/unblock")
    @OperationLog(action = "user:manage", targetType = "User")
    public Result<Void> unblock(@PathVariable Long id) {
        userService.unblock(id);
        return Result.ok();
    }

    @GetMapping("/role-distribution")
    public Result<Map<String, Object>> roleDistribution() {
        return Result.ok(userService.roleDistribution());
    }
}
