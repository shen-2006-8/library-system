package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.service.BorrowService;
import com.imeic.library.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 数据可视化接口：聚合借阅与用户统计数据供 ECharts 使用
 */
@RestController
@RequestMapping("/stats")
@RequiredArgsConstructor
public class StatsController {

    private final BorrowService borrowService;
    private final UserService userService;

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        Map<String, Object> stats = new HashMap<>(borrowService.statistics());
        stats.put("roleDistribution", userService.roleDistribution());
        return Result.ok(stats);
    }
}
