package com.imeic.library.service.impl;

import com.imeic.library.service.ConfigKeys;
import com.imeic.library.service.MessageService;
import com.imeic.library.service.NotificationService;
import com.imeic.library.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 通知实现：站内信必落库；短信受 notification.sms.enabled 开关控制，
 * 开关打开时仅走适配层占位日志，本阶段不接真实短信通道。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final MessageService messageService;
    private final SystemConfigService systemConfigService;

    @Override
    public void notify(Long userId, String type, String title, String content, String bizKey) {
        // 1. 站内信（幂等）
        messageService.notify(userId, type, title, content, bizKey);

        // 2. 短信适配层：开关关闭直接跳过；开启仅 Mock 日志
        boolean smsEnabled = Boolean.parseBoolean(
                systemConfigService.getValue(ConfigKeys.SMS_ENABLED, "false").trim());
        if (smsEnabled && userId != null) {
            // TODO 阶段后续接入真实短信通道；当前为适配层占位
            log.info("[SMS-MOCK] 向用户 {} 发送短信[{}]：{}", userId, type, title);
        }
    }
}
