package com.imeic.library.service;

import com.imeic.library.entity.Book;
import com.imeic.library.entity.BorrowRecord;
import com.imeic.library.entity.FeeRecord;
import com.imeic.library.entity.User;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 逾期费 / 缴费服务：费用按配置费率与封顶规则计算，缴费登记与欠费校验。
 */
public interface FeeService {

    /** 逾期天数（截至基准日），未逾期返回 0 */
    int overdueDays(BorrowRecord record, LocalDate baseDate);

    /** 计算逾期费（元）：天数 × 每日费率，封顶为图书定价 × 封顶倍数 */
    BigDecimal calcFee(Book book, int days);

    /** 逾期扫描结算：为逾期记录生成/更新 UNPAID 费用记录（幂等） */
    void settleOverdueFee(BorrowRecord record, Book book);

    /** 归还时结算最终费用，回写借阅记录费用快照，返回本次应缴金额 */
    BigDecimal settleOnReturn(BorrowRecord record, Book book);

    /** 管理员登记缴费 */
    void pay(Long feeRecordId, User operator);

    /** 读者欠费明细 */
    List<FeeRecord> listMine(Long userId);

    /** 全部费用明细（管理员/馆员） */
    List<FeeRecord> listAll();

    /** 是否存在未缴清欠费 */
    boolean hasUnpaid(Long userId);

    /** 未缴合计金额 */
    BigDecimal unpaidTotal(Long userId);
}
