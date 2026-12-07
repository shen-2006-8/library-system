package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.LoginLog;
import com.imeic.library.entity.OperationLog;
import com.imeic.library.service.LogService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 日志检索接口：操作日志 / 登录日志，仅 ADMIN
 */
@RestController
@RequestMapping("/admin/logs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminLogController {

    private final LogService logService;

    @GetMapping("/operation")
    public Result<PageResult<OperationLog>> operation(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) Integer success) {
        return Result.ok(logService.pageOperation(current, size, username, action, success));
    }

    @GetMapping("/login")
    public Result<PageResult<LoginLog>> login(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Integer success) {
        return Result.ok(logService.pageLogin(current, size, username, success));
    }
}
