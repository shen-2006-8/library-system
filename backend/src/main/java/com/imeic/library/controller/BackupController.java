package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.service.BackupService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 数据备份接口：仅 ADMIN。页面只提供"查看备份列表 + 触发备份（二次确认）"；
 * 恢复属于危险操作，不在页面开放，须通过命令行/脚本执行（见交付报告恢复说明）。
 */
@RestController
@RequestMapping("/admin/backups")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class BackupController {

    private final BackupService backupService;

    /** 备份文件列表（时间倒序） */
    @GetMapping
    public Result<List<Map<String, Object>>> list() {
        return Result.ok(backupService.listBackups());
    }

    /** 手动触发一次备份 */
    @PostMapping
    @OperationLog(action = "backup:manage", targetType = "Backup")
    public Result<Map<String, Object>> trigger() {
        return Result.ok(backupService.triggerBackup());
    }
}
