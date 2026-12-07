package com.imeic.library.schedule;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.entity.Book;
import com.imeic.library.entity.BorrowRecord;
import com.imeic.library.entity.FeeRecord;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.BookMapper;
import com.imeic.library.mapper.BorrowRecordMapper;
import com.imeic.library.mapper.FeeRecordMapper;
import com.imeic.library.mapper.UserMapper;
import com.imeic.library.service.ConfigKeys;
import com.imeic.library.service.FeeService;
import com.imeic.library.service.NotificationService;
import com.imeic.library.service.ReservationService;
import com.imeic.library.service.SystemConfigService;
import com.imeic.library.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    private final FeeRecordMapper feeRecordMapper;
    private final UserMapper userMapper;
    private final UserService userService;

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

        // 4. 欠费超阈值自动拉黑（受开关控制）
        int blocked = autoBlockOverdueUsers();

        log.info("[OverdueScheduler] 扫描完成：新逾期 {} 条，催还 {} 条，释放过期预约 {} 条，自动拉黑 {} 人",
                borrowed.size(), overdue.size(), released, blocked);
    }

    /**
     * 欠费超阈值自动拉黑：开关打开后，存在未缴费用且最早欠费天数超阈值的正常用户自动加入黑名单。
     * 已在黑名单的不重复处理；拉黑后下发站内信通知，可由管理员手动解除。
     * @return 本次自动拉黑人数
     */
    private int autoBlockOverdueUsers() {
        boolean enabled = Boolean.parseBoolean(
                systemConfigService.getValue(ConfigKeys.BLACKLIST_AUTO_ENABLED, "false").trim());
        if (!enabled) {
            return 0;
        }
        int thresholdDays = systemConfigService.getInt(ConfigKeys.BLACKLIST_UNPAID_DAYS, 30);
        List<FeeRecord> unpaid = feeRecordMapper.selectList(
                new LambdaQueryWrapper<FeeRecord>().eq(FeeRecord::getStatus, "UNPAID"));
        if (unpaid.isEmpty()) {
            return 0;
        }

        // 按用户汇总最早欠费时间
        Map<Long, LocalDateTime> earliest = new HashMap<>();
        for (FeeRecord f : unpaid) {
            if (f.getCreateTime() == null) {
                continue;
            }
            earliest.merge(f.getUserId(), f.getCreateTime(),
                    (a, b) -> a.isBefore(b) ? a : b);
        }

        LocalDateTime now = LocalDateTime.now();
        int blocked = 0;
        for (Map.Entry<Long, LocalDateTime> entry : earliest.entrySet()) {
            long days = ChronoUnit.DAYS.between(entry.getValue(), now);
            if (days <= thresholdDays) {
                continue;
            }
            User user = userMapper.selectById(entry.getKey());
            if (user == null || (user.getDeleted() != null && user.getDeleted() == 1)) {
                continue;
            }
            if (user.getBlacklist() != null && user.getBlacklist() == 1) {
                continue;
            }
            String reason = "欠费超 " + thresholdDays + " 天，系统自动限制借阅";
            userService.block(user.getId(), reason);
            notificationService.notify(user.getId(), "FEE_NOTICE", "借阅限制通知",
                    "您的逾期欠费已超 " + thresholdDays + " 天，已被限制借阅；请尽快缴费并联系管理员解除。",
                    "block:" + user.getId() + ":auto");
            blocked++;
        }
        return blocked;
    }
}
