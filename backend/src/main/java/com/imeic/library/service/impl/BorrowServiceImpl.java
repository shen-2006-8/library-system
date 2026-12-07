package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.common.BusinessException;
import com.imeic.library.entity.Book;
import com.imeic.library.entity.BorrowRecord;
import com.imeic.library.entity.Reservation;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.BookMapper;
import com.imeic.library.mapper.BorrowRecordMapper;
import com.imeic.library.mapper.ReservationMapper;
import com.imeic.library.service.BorrowService;
import com.imeic.library.service.ConfigKeys;
import com.imeic.library.service.FeeService;
import com.imeic.library.service.NotificationService;
import com.imeic.library.service.ReservationService;
import com.imeic.library.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BorrowServiceImpl implements BorrowService {

    private final BorrowRecordMapper borrowRecordMapper;
    private final BookMapper bookMapper;
    private final ReservationMapper reservationMapper;
    private final FeeService feeService;
    private final ReservationService reservationService;
    private final SystemConfigService systemConfigService;
    private final NotificationService notificationService;

    private boolean isManager(User user) {
        return user != null && ("ADMIN".equals(user.getRole()) || "LIBRARIAN".equals(user.getRole()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void borrow(Integer bookId, User currentUser) {
        // 1. 账号状态
        if (currentUser.getStatus() != null && currentUser.getStatus() == 0) {
            throw new BusinessException(403, "账号已被禁用，暂不可借阅");
        }
        // 2. 黑名单拦截
        if (currentUser.getBlacklist() != null && currentUser.getBlacklist() == 1) {
            throw new BusinessException(403, "您在黑名单中，暂不可借阅，请联系管理员");
        }
        // 3. 未缴清欠费限制借阅
        if (feeService.hasUnpaid(currentUser.getId())) {
            throw new BusinessException(400, "存在未缴清的逾期费，请先缴费后再借阅");
        }

        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new BusinessException(404, "图书不存在");
        }

        // 4. 重复借阅（主动提示；唯一索引 uk_user_book_active 兜底防并发重复）
        Long dup = borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getUserId, currentUser.getId())
                .eq(BorrowRecord::getBookId, bookId)
                .eq(BorrowRecord::getActive, 1));
        if (dup != null && dup > 0) {
            throw new BusinessException(400, "您已借阅该书且尚未归还");
        }

        // 5. 册数上限：读者读读者上限，员工读员工上限
        int limit = "READER".equals(currentUser.getRole())
                ? systemConfigService.getInt(ConfigKeys.LIMIT_READER, 5)
                : systemConfigService.getInt(ConfigKeys.LIMIT_STAFF, 10);
        Long activeCount = borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getUserId, currentUser.getId())
                .eq(BorrowRecord::getActive, 1));
        if (activeCount != null && activeCount >= limit) {
            throw new BusinessException(400, "可借册数已达上限（" + limit + " 册），请先归还部分图书");
        }

        // 6. 条件扣减库存：WHERE stock > 0，影响行数 0 即库存不足/并发竞争失败，事务回滚
        int rows = bookMapper.deductStock(bookId);
        if (rows == 0) {
            throw new BusinessException(400, "该图书库存不足，暂不可借");
        }

        // 7. 写入借阅记录
        int borrowDays = systemConfigService.getInt(ConfigKeys.BORROW_DAYS, 30);
        BorrowRecord record = new BorrowRecord();
        record.setUserId(currentUser.getId());
        record.setBookId(bookId);
        record.setBorrowDate(LocalDate.now());
        record.setDueDate(LocalDate.now().plusDays(borrowDays));
        record.setStatus("BORROWED");
        record.setActive(1);
        record.setRenewCount(0);
        record.setOverdueFee(BigDecimal.ZERO);
        record.setFeeStatus("UNPAID");
        record.setBookName(book.getBookname());
        record.setUsername(currentUser.getUsername());
        borrowRecordMapper.insert(record);

        // 库存归零则复位图书状态为借出
        Book refreshed = bookMapper.selectById(bookId);
        if (refreshed != null && refreshed.getStock() != null && refreshed.getStock() <= 0) {
            refreshed.setStatus("BORROWED_OUT");
            bookMapper.updateById(refreshed);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void returnBook(Long recordId, User currentUser) {
        BorrowRecord record = borrowRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(404, "借阅记录不存在");
        }
        if (!"BORROWED".equals(record.getStatus()) && !"OVERDUE".equals(record.getStatus())) {
            throw new BusinessException(400, "该记录已归还");
        }
        // 读者只能归还自己的借阅；馆员/管理员可代还
        if (!isManager(currentUser) && !record.getUserId().equals(currentUser.getId())) {
            throw new BusinessException(403, "只能归还自己的借阅");
        }

        Book book = bookMapper.selectById(record.getBookId());

        // 事务内结算逾期费（生成/更新费用记录并回写快照）
        BigDecimal fee = feeService.settleOnReturn(record, book);

        boolean overdue = record.getDueDate() != null && LocalDate.now().isAfter(record.getDueDate());
        record.setStatus(overdue ? "OVERDUE_RETURNED" : "RETURNED");
        record.setReturnDate(LocalDate.now());
        record.setActive(null);
        borrowRecordMapper.updateById(record);

        // 回补库存并复位在馆状态
        if (book != null) {
            bookMapper.returnStock(record.getBookId());
            Book refreshed = bookMapper.selectById(record.getBookId());
            if (refreshed != null && refreshed.getStock() != null && refreshed.getStock() > 0
                    && !"OFF_SHELF".equals(refreshed.getStatus()) && !"MAINTENANCE".equals(refreshed.getStatus())) {
                refreshed.setStatus("AVAILABLE");
                bookMapper.updateById(refreshed);
            }
        }

        // 通知排队中的下一位预约人
        reservationService.notifyNextInQueue(record.getBookId());

        // 产生逾期费则下发欠费通知（幂等）
        if (fee != null && fee.compareTo(BigDecimal.ZERO) > 0) {
            notificationService.notify(record.getUserId(), "FEE_NOTICE", "逾期费通知",
                    "《" + record.getBookName() + "》逾期费 ¥" + fee + "，请尽快缴费。",
                    "fee:" + record.getId() + ":overdue");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void renew(Long recordId, User currentUser) {
        BorrowRecord record = borrowRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(404, "借阅记录不存在");
        }
        if (!isManager(currentUser) && !record.getUserId().equals(currentUser.getId())) {
            throw new BusinessException(403, "只能续借自己的借阅");
        }
        // 逾期不可续借；仅正常借出状态可续
        if (!"BORROWED".equals(record.getStatus())) {
            throw new BusinessException(400, "当前借阅状态不可续借");
        }
        if (record.getDueDate() != null && LocalDate.now().isAfter(record.getDueDate())) {
            throw new BusinessException(400, "已逾期，不可续借");
        }

        int maxRenew = systemConfigService.getInt(ConfigKeys.RENEW_TIMES, 1);
        int renewCount = record.getRenewCount() == null ? 0 : record.getRenewCount();
        if (renewCount >= maxRenew) {
            throw new BusinessException(400, "已达续借上限（" + maxRenew + " 次）");
        }

        // 有他人预约排队时不可续借
        Long queue = reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getBookId, record.getBookId())
                .in(Reservation::getStatus, "PENDING", "NOTIFIED"));
        if (queue != null && queue > 0) {
            throw new BusinessException(400, "该书有预约排队，暂不可续借");
        }

        int borrowDays = systemConfigService.getInt(ConfigKeys.BORROW_DAYS, 30);
        record.setDueDate(record.getDueDate().plusDays(borrowDays));
        record.setRenewCount(renewCount + 1);
        borrowRecordMapper.updateById(record);
    }

    @Override
    public List<BorrowRecord> listRecords(User currentUser) {
        if (!isManager(currentUser)) {
            return borrowRecordMapper.selectByUserId(currentUser.getId());
        }
        return borrowRecordMapper.selectAllWithInfo();
    }

    @Override
    public Map<String, Object> statistics() {
        Map<String, Object> stats = new HashMap<>();
        Long totalBorrow = borrowRecordMapper.selectCount(null);
        Long currentBorrowing = borrowRecordMapper.selectCount(
                new LambdaQueryWrapper<BorrowRecord>().eq(BorrowRecord::getActive, 1));
        Long overdue = borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getStatus, "OVERDUE"));
        Long overdueReturned = borrowRecordMapper.selectCount(
                new LambdaQueryWrapper<BorrowRecord>().eq(BorrowRecord::getStatus, "OVERDUE_RETURNED"));
        Long totalBooks = bookMapper.selectCount(null);

        stats.put("totalBorrow", totalBorrow == null ? 0 : totalBorrow);
        stats.put("currentBorrowing", currentBorrowing == null ? 0 : currentBorrowing);
        stats.put("overdue", overdue == null ? 0 : overdue);
        stats.put("overdueReturned", overdueReturned == null ? 0 : overdueReturned);
        stats.put("totalBooks", totalBooks == null ? 0 : totalBooks);
        stats.put("byMonth", borrowRecordMapper.countByMonth());
        stats.put("byStatus", borrowRecordMapper.countByStatus());
        return stats;
    }
}
