package com.imeic.library.service;

import java.util.List;
import java.util.Map;

/**
 * 数据备份服务：手动/定时触发本地备份，按保留份数清理旧备份。
 * 恢复仅通过脚本/命令行执行，页面不开放恢复等危险操作。
 */
public interface BackupService {

    /** 触发一次备份，返回备份文件信息（文件名/大小/方式/时间） */
    Map<String, Object> triggerBackup();

    /** 列出本地备份文件（按时间倒序） */
    List<Map<String, Object>> listBackups();
}
