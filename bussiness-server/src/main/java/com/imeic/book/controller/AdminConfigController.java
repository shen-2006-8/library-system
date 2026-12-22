package com.imeic.book.controller;

import com.imeic.book.common.CurrentUser;
import com.imeic.book.common.Result;
import com.imeic.book.common.RoleGuard;
import com.imeic.book.entity.SystemConfig;
import com.imeic.book.entity.User;
import com.imeic.book.service.ConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 系统参数配置接口（仅 ADMIN）
 */
@RestController
@RequestMapping("/api/admin/config")
public class AdminConfigController {

    @Autowired
    private ConfigService configService;

    @GetMapping
    public Result<List<SystemConfig>> list(HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN", "LIBRARIAN", "FINANCE");
        return Result.ok(configService.listAll());
    }

    /**
     * 业务参数不允许单方直改：必须走"提议 → 审批 → 执行"链路
     * 执行动作在 ApprovalService 内部完成，这里只做拒绝提示
     */
    @PutMapping
    public Result<Void> update(@RequestBody Map<String, String> body, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requireRole(operator, "ADMIN", "LIBRARIAN", "FINANCE");
        throw new com.imeic.book.common.BusinessException(403,
                "参数变更不开放直改，须经审批链执行：请由业务角色（馆员/财务）在「审批中心」发起变更提议，管理员复核后由另一名管理员落地写入");
    }
}
