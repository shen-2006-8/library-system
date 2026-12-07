package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.entity.SystemConfig;
import com.imeic.library.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 系统参数配置接口：仅 ADMIN（/admin/** 由 SecurityConfig 兜底拦截）
 */
@RestController
@RequestMapping("/admin/config")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminConfigController {

    private final SystemConfigService systemConfigService;

    @GetMapping
    public Result<List<SystemConfig>> list() {
        return Result.ok(systemConfigService.listAll());
    }

    @PutMapping("/{key}")
    @OperationLog(action = "config:manage", targetType = "SystemConfig")
    public Result<Void> update(@PathVariable String key, @RequestParam String value) {
        systemConfigService.updateValue(key, value);
        return Result.ok();
    }
}
