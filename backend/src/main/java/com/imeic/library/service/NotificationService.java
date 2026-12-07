package com.imeic.library.service;

/**
 * 通知聚合入口：站内信落库；短信仅适配层 + 开关，本阶段不接真实短信通道。
 */
public interface NotificationService {

    /**
     * 下发通知。
     *
     * @param bizKey 业务去重键（幂等）
     */
    void notify(Long userId, String type, String title, String content, String bizKey);
}
