package com.imeic.book.controller;

import com.imeic.book.common.CurrentUser;
import com.imeic.book.common.Result;
import com.imeic.book.common.RoleGuard;
import com.imeic.book.entity.LoginLog;
import com.imeic.book.entity.OperationLog;
import com.imeic.book.entity.User;
import com.imeic.book.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 日志查看接口（仅 ADMIN）
 */
@RestController
@RequestMapping("/api/admin/logs")
public class AdminLogController {

    @Autowired
    private LogService logService;

    @GetMapping("/operation")
    public Result<List<OperationLog>> operation(@RequestParam(required = false) String username,
                                                 @RequestParam(required = false) String action,
                                                 HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        return Result.ok(logService.listOperations(username, action));
    }

    @GetMapping("/login")
    public Result<List<LoginLog>> login(@RequestParam(required = false) String username,
                                        HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN");
        return Result.ok(logService.listLogins(username));
    }
}
