package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.common.BusinessException;
import com.imeic.library.entity.Book;
import com.imeic.library.entity.BorrowRecord;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.BookMapper;
import com.imeic.library.mapper.BorrowRecordMapper;
import com.imeic.library.service.BorrowService;
import com.imeic.library.service.ConfigKeys;
import com.imeic.library.service.FeeService;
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
    private final FeeService feeService;
    private final SystemConfigService systemConfigService;

    private boolean isManager(User user) {
        // 全馆借阅视图仅图书管理员可见；读者只看本人记录，管理员不参与借阅业务
        return user != null && "LIBRARIAN".equals(user.getRole());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void borrow(Integer bookId, Integer borrowDays, User currentUser) {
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

        // 3.1 图书可借状态校验：待定价 / 维修中 / 已下架不可借阅
        String status = book.getStatus();
        if ("PENDING_PRICE".equals(status)) {
            throw new BusinessException(400, "图书尚未定价，暂不可借阅");
        }
        if ("MAINTENANCE".equals(status)) {
            throw new BusinessException(400, "图书维修中，暂不可借阅");
        }
        if ("OFF_SHELF".equals(status)) {
            throw new BusinessException(400, "图书已下架，暂不可借阅");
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

        // 7. 写入借阅记录：读者自选借期，空值/非正数回退默认天数；不得超过配置的最大可借天数
        int maxDays = systemConfigService.getInt(ConfigKeys.BORROW_MAX_DAYS, 30);
        int defaultDays = systemConfigService.getInt(ConfigKeys.BORROW_DAYS, 30);
        int days = (borrowDays == null || borrowDays <= 0) ? defaultDays : borrowDays;
        if (days > maxDays) {
            throw new BusinessException(400, "借阅天数不能超过最大可借天数（" + maxDays + " 天）");
        }
        BorrowRecord record = new BorrowRecord();
        record.setUserId(currentUser.getId());
        record.setBookId(bookId);
        record.setBorrowDate(LocalDate.now());
        record.setDueDate(LocalDate.now().plusDays(days));
        record.setStatus("BORROWED");
        record.setActive(1);
        record.setRenewCount(0);
        record.setOverdueFee(BigDecimal.ZERO);
        record.setFeeStatus("UNPAID");
        record.setBookName(book.getBookname());
        record.setUsername(currentUser.getUsername());
        borrowRecordMapper.insert(record);

        // 库存归零则条件置为借出（专用 SQL，不整行覆盖）
        bookMapper.markBorrowedOut(bookId);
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
        // 读者只能归还自己的借阅；图书管理员可代还
        if (!isManager(currentUser) && !record.getUserId().equals(currentUser.getId())) {
            throw new BusinessException(403, "只能归还自己的借阅");
        }

        Book book = bookMapper.selectById(record.getBookId());

        // 事务内结算逾期费（生成/更新费用记录并回写快照）
        feeService.settleOnReturn(record, book);

        boolean overdue = record.getDueDate() != null && LocalDate.now().isAfter(record.getDueDate());
        record.setStatus(overdue ? "OVERDUE_RETURNED" : "RETURNED");
        record.setReturnDate(LocalDate.now());
        record.setActive(null);
        borrowRecordMapper.updateById(record);

        // 回补库存并条件复位在馆状态（专用 SQL，不整行覆盖）
        if (book != null) {
            bookMapper.returnStock(record.getBookId());
            bookMapper.markAvailable(record.getBookId());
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

        int borrowDays = systemConfigService.getInt(ConfigKeys.BORROW_DAYS, 30);
        record.setDueDate(record.getDueDate().plusDays(borrowDays));
        record.setRenewCount(renewCount + 1);
        borrowRecordMapper.updateById(record);
    }

    @Override
    public Map<String, Object> borrowOptions() {
        Map<String, Object> options = new HashMap<>();
        options.put("maxDays", systemConfigService.getInt(ConfigKeys.BORROW_MAX_DAYS, 30));
        options.put("defaultDays", systemConfigService.getInt(ConfigKeys.BORROW_DAYS, 30));
        return options;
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
