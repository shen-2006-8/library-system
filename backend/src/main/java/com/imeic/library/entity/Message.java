package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内信（通知 Mock；短信仅适配层 + 开关，不落短信记录）
 */
@Data
@TableName("message")
public class Message {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** OVERDUE_REMIND 逾期提醒 / RESERVATION_NOTICE 到书通知 / FEE_NOTICE 欠费通知 / SYSTEM 系统 */
    private String type;

    private String title;

    private String content;

    /** 业务去重键（幂等下发） */
    private String bizKey;

    /** 0 未读 / 1 已读 */
    private Integer readFlag;

    private LocalDateTime createTime;
}
