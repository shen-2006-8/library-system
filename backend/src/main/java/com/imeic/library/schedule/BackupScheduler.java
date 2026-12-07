package com.imeic.library.schedule;

import com.imeic.library.service.BackupService;
import com.imeic.library.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 数据备份定时任务：每日 02:30 自动触发一次本地备份。
 * 受 backup.schedule.enabled 开关控制（默认开启）；单机 @Scheduled，不引入调度中间件。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BackupScheduler {

    private final BackupService backupService;
    private final SystemConfigService systemConfigService;

    @Scheduled(cron = "0 30 2 * * ?")
    public void scheduledBackup() {
        boolean enabled = Boolean.parseBoolean(
                systemConfigService.getValue("backup.schedule.enabled", "true").trim());
        if (!enabled) {
            return;
        }
        try {
            Map<String, Object> info = backupService.triggerBackup();
            log.info("[BackupScheduler] 自动备份完成: {} ({}, {} 字节)",
                    info.get("fileName"), info.get("method"), info.get("sizeBytes"));
        } catch (Exception e) {
            log.error("[BackupScheduler] 自动备份失败: {}", e.getMessage());
        }
    }
}
