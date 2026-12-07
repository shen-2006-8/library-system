package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.schedule.OverdueScheduler;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 逾期扫描手动触发入口（仅系统管理员）；定时任务由 OverdueScheduler 每日自动执行。
 */
@RestController
@RequestMapping("/admin/overdue")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class OverdueController {

    private final OverdueScheduler overdueScheduler;

    @PostMapping("/scan")
    public Result<Map<String, Object>> scan() {
        overdueScheduler.scanOverdue();
        return Result.ok(new HashMap<>());
    }
}
