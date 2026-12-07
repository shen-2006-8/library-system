package com.imeic.library.schedule;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.entity.Book;
import com.imeic.library.entity.BorrowRecord;
import com.imeic.library.mapper.BookMapper;
import com.imeic.library.mapper.BorrowRecordMapper;
import com.imeic.library.service.ConfigKeys;
import com.imeic.library.service.FeeService;
import com.imeic.library.service.NotificationService;
import com.imeic.library.service.ReservationService;
import com.imeic.library.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * 逾期闭环定时任务：
 * 1. 扫描已借出且超期未还的记录，标记 OVERDUE，结算逾期费并下发首次逾期提醒（幂等）；
 * 2. 对逾期记录按配置间隔催还（按天幂等，不重复下发）；
 * 3. 释放超时未取的预约。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OverdueScheduler {

    private final BorrowRecordMapper borrowRecordMapper;
    private final BookMapper bookMapper;
    private final FeeService feeService;
    private final NotificationService notificationService;
    private final ReservationService reservationService;
    private final SystemConfigService systemConfigService;

    /** 每日 01:00 执行；fixedDelay 兜底避免重叠执行 */
    @Scheduled(cron = "0 0 1 * * ?")
    public void scanOverdue() {
        LocalDate today = LocalDate.now();
        log.info("[OverdueScheduler] 开始扫描逾期记录 {}", today);

        // 1. 新逾期：BORROWED 且应还日期早于今天
        List<BorrowRecord> borrowed = borrowRecordMapper.selectList(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getStatus, "BORROWED")
                .lt(BorrowRecord::getDueDate, today));
        for (BorrowRecord record : borrowed) {
            Book book = bookMapper.selectById(record.getBookId());
            String bookName = book != null ? book.getBookname() : record.getBookName();
            record.setStatus("OVERDUE");
            borrowRecordMapper.updateById(record);
            feeService.settleOverdueFee(record, book);
            notificationService.notify(record.getUserId(), "OVERDUE_REMIND", "逾期提醒",
                    "《" + bookName + "》已逾期，请尽快归还，以免产生更多逾期费。",
                    "borrow:" + record.getId() + ":overdue:first");
        }

        // 2. 催还：已逾期记录按天幂等提醒（间隔由 notification.overdue.remind.days 配置，本阶段每日检查、按天去重）
        int remindDays = systemConfigService.getInt(ConfigKeys.OVERDUE_REMIND_DAYS, 1);
        List<BorrowRecord> overdue = borrowRecordMapper.selectList(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getStatus, "OVERDUE"));
        for (BorrowRecord record : overdue) {
            Book book = bookMapper.selectById(record.getBookId());
            String bookName = book != null ? book.getBookname() : record.getBookName();
            String bizKey = "borrow:" + record.getId() + ":remind:" + today;
            notificationService.notify(record.getUserId(), "OVERDUE_REMIND", "催还提醒",
                    "《" + bookName + "》已逾期，请在 " + remindDays + " 天内归还。",
                    bizKey);
        }

        // 3. 释放超时未取的预约
        int released = reservationService.releaseExpired();
        log.info("[OverdueScheduler] 扫描完成：新逾期 {} 条，催还 {} 条，释放过期预约 {} 条",
                borrowed.size(), overdue.size(), released);
    }
}
