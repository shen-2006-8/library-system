package com.imeic.library.service;

/**
 * 借阅规则等系统配置键集中定义；值从 system_config 读取，禁止在业务代码硬编码。
 */
public final class ConfigKeys {

    private ConfigKeys() {
    }

    /** 借期（天） */
    public static final String BORROW_DAYS = "borrow.days";
    /** 读者可借册数上限 */
    public static final String LIMIT_READER = "borrow.limit.reader";
    /** 员工（非读者）可借册数上限 */
    public static final String LIMIT_STAFF = "borrow.limit.staff";
    /** 续借次数上限 */
    public static final String RENEW_TIMES = "renew.times";
    /** 个人同时有效预约上限 */
    public static final String RESERVATION_LIMIT = "reservation.limit";
    /** 到书后保留天数 */
    public static final String RESERVATION_HOLD_DAYS = "reservation.hold.days";
    /** 逾期费：每日每册费率（元） */
    public static final String OVERDUE_FEE_PER_DAY = "overdue.fee.per.day";
    /** 逾期费封顶倍数（×图书定价） */
    public static final String OVERDUE_FEE_CAP_MULTIPLE = "overdue.fee.cap.multiple";
    /** 欠费多少天可触发拉黑（自动触发预留，本阶段以手动拉黑为主） */
    public static final String BLACKLIST_UNPAID_DAYS = "blacklist.unpaid.days";
    /** 欠费超阈值是否自动拉黑：true/false */
    public static final String BLACKLIST_AUTO_ENABLED = "blacklist.auto.enabled";
    /** 短信通知开关：true/false（短信仅适配层，默认关闭） */
    public static final String SMS_ENABLED = "notification.sms.enabled";
    /** 逾期后催还间隔（天） */
    public static final String OVERDUE_REMIND_DAYS = "notification.overdue.remind.days";
}
