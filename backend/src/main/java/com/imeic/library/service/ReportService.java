package com.imeic.library.service;

import java.util.List;
import java.util.Map;

/**
 * 统计报表服务：只读聚合，不写借阅流水。
 * 时间范围 start/end 为 yyyy-MM-dd 闭区间，可空表示不限。
 */
public interface ReportService {

    /** 报表总览：卡片 + 趋势 + 热门 TOP + 利用率 + 采购建议 + 到馆人次 */
    Map<String, Object> overview(String start, String end, String groupBy);

    /** 热门图书 TOP */
    List<Map<String, Object>> topBooks(String start, String end, int limit);

    /** 采购建议清单（阈值取自 system_config） */
    List<Map<String, Object>> purchaseSuggest();

    /** 财务对账概览 */
    Map<String, Object> financeOverview();

    /** 欠费明细（按用户聚合） */
    List<Map<String, Object>> unpaidDetails();

    /** 借阅流水 Excel 导出（.xlsx 字节） */
    byte[] exportBorrow(String start, String end);

    /** 热门图书 Excel 导出（.xlsx 字节） */
    byte[] exportTopBooks(String start, String end);

    /** 一致性校验：报表口径借阅总数与流水表条数 */
    Map<String, Object> consistencyCheck();
}
