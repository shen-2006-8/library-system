package com.imeic.book.service;

import com.imeic.book.common.BusinessException;
import com.imeic.book.common.RoleGuard;
import com.imeic.book.dao.BookMapper;
import com.imeic.book.dao.BorrowRecordMapper;
import com.imeic.book.dao.FeeRecordMapper;
import com.imeic.book.entity.Book;
import com.imeic.book.entity.BorrowRecord;
import com.imeic.book.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 借阅核心闭环：借书 → 续借 → 还书 → 逾期计费
 */
@Service
public class BorrowService {

    @Autowired
    private BorrowRecordMapper borrowRecordMapper;

    @Autowired
    private BookMapper bookMapper;

    @Autowired
    private FeeRecordMapper feeRecordMapper;

    @Autowired
    private FeeService feeService;

    @Autowired
    private ConfigService configService;

    /**
     * 借阅记录：读者仅看本人，图书管理员 / 财务看全馆
     * 系统管理员不持有 borrow:view-all，看不到读者借阅明细
     */
    public List<BorrowRecord> listRecords(User viewer) {
        List<BorrowRecord> records;
        if (RoleGuard.isLibrarian(viewer) || RoleGuard.isFinance(viewer)) {
            records = borrowRecordMapper.selectAllWithInfo();
        } else {
            records = borrowRecordMapper.selectByUserId(viewer.getId());
        }
        lazyMarkOverdue(records);
        return records;
    }

    /**
     * 借书
     */
    @Transactional
    public BorrowRecord borrow(Integer bookId, Integer borrowDays, User user) {
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(403, "账号已被禁用，无法借书");
        }
        if (user.getBlacklist() != null && user.getBlacklist() == 1) {
            throw new BusinessException(403, "账号在黑名单中，暂不能借阅");
        }
        if (feeService.countUnpaidByUser(user.getId()) > 0) {
            throw new BusinessException(409, "存在未结清的费用，请先缴费后再借阅");
        }

        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new BusinessException(404, "图书不存在");
        }
        if (!"AVAILABLE".equals(book.getStatus()) || book.getStock() == null || book.getStock() <= 0) {
            throw new BusinessException(409, "图书当前不在馆，暂不可借阅");
        }

        boolean staff = RoleGuard.isLibrarian(user);
        int limit = staff
                ? configService.getInt("borrow.limit.staff", 10)
                : configService.getInt("borrow.limit.reader", 5);
        Long activeCount = borrowRecordMapper.countActiveByUser(user.getId());
        if (activeCount >= limit) {
            throw new BusinessException(409, "在借册数已达上限（" + limit + " 册），请先归还部分图书");
        }

        if (borrowRecordMapper.countActiveByUserAndBook(user.getId(), bookId) > 0) {
            throw new BusinessException(409, "您已借阅该图书，请勿重复借阅");
        }

        int maxDays = configService.getInt("borrow.max.days", 30);
        int defaultDays = configService.getInt("borrow.days", 30);
        int days = borrowDays == null || borrowDays <= 0 ? defaultDays : borrowDays;
        if (days > maxDays) {
            throw new BusinessException(400, "借阅天数不能超过上限 " + maxDays + " 天");
        }

        int affected = bookMapper.deductStock(bookId);
        if (affected == 0) {
            throw new BusinessException(409, "库存不足，借阅失败");
        }

        BorrowRecord record = new BorrowRecord();
        record.setUserId(user.getId());
        record.setBookId(bookId);
        record.setBorrowDate(LocalDate.now());
        record.setDueDate(LocalDate.now().plusDays(days));
        record.setStatus("BORROWED");
        record.setActive(1);
        record.setRenewCount(0);
        record.setOverdueFee(BigDecimal.ZERO);
        record.setFeeStatus("PAID");
        record.setCreateTime(LocalDateTime.now());
        borrowRecordMapper.insert(record);

        Book refreshed = bookMapper.selectById(bookId);
        if (refreshed.getStock() != null && refreshed.getStock() <= 0) {
            bookMapper.markBorrowedOut(bookId);
        }
        record.setBookName(book.getBookname());
        return record;
    }

    /**
     * 续借：本人或馆员 / 管理员操作
     */
    @Transactional
    public BorrowRecord renew(Long recordId, User user) {
        BorrowRecord record = borrowRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(404, "借阅记录不存在");
        }
        boolean owner = record.getUserId().equals(user.getId());
        if (!owner && !RoleGuard.isLibrarian(user)) {
            throw new BusinessException(403, "无权续借他人借阅记录");
        }
        if (record.getActive() == null || record.getActive() != 1) {
            throw new BusinessException(409, "该图书已归还，无法续借");
        }
        if (!"BORROWED".equals(record.getStatus()) && !"OVERDUE".equals(record.getStatus())) {
            throw new BusinessException(409, "仅在借图书可续借");
        }

        int renewTimes = configService.getInt("renew.times", 1);
        int used = record.getRenewCount() == null ? 0 : record.getRenewCount();
        if (used >= renewTimes) {
            throw new BusinessException(409, "已达续借次数上限（" + renewTimes + " 次）");
        }

        int renewDays = configService.getInt("borrow.days", 30);
        LocalDate base = record.getDueDate().isBefore(LocalDate.now()) ? LocalDate.now() : record.getDueDate();
        record.setDueDate(base.plusDays(renewDays));
        record.setRenewCount(used + 1);
        borrowRecordMapper.update(record);
        return record;
    }

    /**
     * 还书：本人或馆员 / 管理员操作；结算逾期费并回补库存
     */
    @Transactional
    public BorrowRecord returnBook(Long recordId, User operator) {
        BorrowRecord record = borrowRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(404, "借阅记录不存在");
        }
        boolean owner = record.getUserId().equals(operator.getId());
        if (!owner && !RoleGuard.isLibrarian(operator)) {
            throw new BusinessException(403, "无权归还他人借阅记录");
        }
        if (record.getActive() == null || record.getActive() != 1) {
            throw new BusinessException(409, "该记录已归还，请勿重复操作");
        }

        feeService.settleOnReturn(record);

        bookMapper.returnStock(record.getBookId());
        bookMapper.markAvailable(record.getBookId());

        record.setReturnDate(LocalDate.now());
        record.setActive(null);
        if (record.getDueDate() != null && LocalDate.now().isAfter(record.getDueDate())) {
            record.setStatus("OVERDUE_RETURNED");
        } else {
            record.setStatus("RETURNED");
        }
        borrowRecordMapper.update(record);
        return record;
    }

    /**
     * 看板统计：书目总量、在借、已还、逾期、未缴费、月度趋势、状态分布
     */
    public Map<String, Object> statistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalBooks", bookMapper.countAll());
        stats.put("activeBorrow", borrowRecordMapper.countActive());
        stats.put("returned", borrowRecordMapper.countByStatus("RETURNED"));
        stats.put("overdue", borrowRecordMapper.countByStatus("OVERDUE")
                + borrowRecordMapper.countByStatus("OVERDUE_RETURNED"));
        long unpaid = feeRecordMapper.selectAll().stream()
                .filter(f -> "UNPAID".equals(f.getStatus()))
                .count();
        stats.put("unpaidFees", unpaid);
        stats.put("monthly", borrowRecordMapper.countByMonth());
        stats.put("statusGroup", borrowRecordMapper.countByStatusGroup());
        return stats;
    }

    /**
     * 借阅下拉可选项：在馆图书
     */
    public List<Map<String, Object>> bookOptions() {
        List<Book> books = bookMapper.selectList(null, null, null, "READER");
        List<Map<String, Object>> options = new ArrayList<>();
        for (Book book : books) {
            Map<String, Object> option = new HashMap<>();
            option.put("id", book.getId());
            option.put("bookname", book.getBookname());
            option.put("stock", book.getStock());
            options.add(option);
        }
        return options;
    }

    /**
     * 读路径懒标记：已超期但仍是 BORROWED 的在借记录置为 OVERDUE
     */
    private void lazyMarkOverdue(List<BorrowRecord> records) {
        LocalDate today = LocalDate.now();
        for (BorrowRecord record : records) {
            if (record.getActive() != null && record.getActive() == 1
                    && "BORROWED".equals(record.getStatus())
                    && record.getDueDate() != null && record.getDueDate().isBefore(today)) {
                record.setStatus("OVERDUE");
                borrowRecordMapper.update(record);
            }
        }
    }
}
