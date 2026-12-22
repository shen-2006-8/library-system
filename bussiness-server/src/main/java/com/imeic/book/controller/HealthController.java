package com.imeic.book.controller;

import com.imeic.book.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 健康检查：GET /api/health
 * - 供 Render 的健康检查 / 外部定时唤醒使用
 * - 已在 SpringMvcConfig 的拦截器白名单里放行，不需要登录
 * - 只做进程存活判断，不查数据库（数据库冷启动慢，查库会导致 Render 误判实例不健康而反复重启）
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "ok");
        data.put("app", "bussiness-server");
        data.put("time", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return Result.ok(data);
    }
}
