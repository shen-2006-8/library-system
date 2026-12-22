package com.imeic.book.service;

import com.imeic.book.common.BusinessException;
import com.imeic.book.common.RoleGuard;
import com.imeic.book.dao.BookMapper;
import com.imeic.book.dao.BorrowRecordMapper;
import com.imeic.book.dao.FeeRecordMapper;
import com.imeic.book.entity.Book;
import com.imeic.book.entity.BorrowRecord;
import com.imeic.book.entity.FeeRecord;
import com.imeic.book.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 费用 / 逾期欠费服务
 */
@Service
public class FeeService {

    @Autowired
    private FeeRecordMapper feeRecordMapper;

    @Autowired
    private BorrowRecordMapper borrowRecordMapper;

    @Autowired
    private BookMapper bookMapper;

    @Autowired
    private ConfigService configService;

    public List<FeeRecord> listMine(Long userId) {
        return feeRecordMapper.selectMine(userId);
    }

    public List<FeeRecord> listAll() {
        return feeRecordMapper.selectAll();
    }

    public Long countUnpaidByUser(Long userId) {
        return feeRecordMapper.countUnpaidByUser(userId);
    }

    /**
     * 还书时结算逾期费：逾期天数 × 每日费用，按图书定价 × 封顶倍数封顶
     */
    @Transactional
    public void settleOnReturn(BorrowRecord record) {
        LocalDate today = LocalDate.now();
        long overdueDays = ChronoUnit.DAYS.between(record.getDueDate(), today);
        if (overdueDays <= 0) {
            record.setOverdueFee(BigDecimal.ZERO);
            record.setFeeStatus("PAID");
            return;
        }

        Book book = bookMapper.selectById(record.getBookId());
        BigDecimal dailyFee = configService.getDecimal("overdue.fee.per.day", new BigDecimal("0.1"));
        int capMultiple = configService.getInt("overdue.fee.cap.multiple", 1);
        BigDecimal fee = dailyFee.multiply(BigDecimal.valueOf(overdueDays))
                .setScale(2, RoundingMode.HALF_UP);
        if (book != null && book.getPrice() != null && capMultiple > 0) {
            BigDecimal cap = book.getPrice().multiply(BigDecimal.valueOf(capMultiple));
            if (fee.compareTo(cap) > 0) {
                fee = cap.setScale(2, RoundingMode.HALF_UP);
            }
        }

        FeeRecord feeRecord = new FeeRecord();
        feeRecord.setUserId(record.getUserId());
        feeRecord.setBorrowRecordId(record.getId());
        feeRecord.setBookId(record.getBookId());
        feeRecord.setBookName(record.getBookName());
        feeRecord.setAmount(fee);
        feeRecord.setFeeDays((int) overdueDays);
        feeRecord.setStatus("UNPAID");
        feeRecord.setRemark("超期 " + overdueDays + " 天，按每日 " + dailyFee + " 元计收");
        feeRecord.setCreateTime(LocalDateTime.now());
        feeRecordMapper.insert(feeRecord);

        record.setOverdueFee(fee);
        record.setFeeStatus("UNPAID");
    }

    /**
     * 缴费登记：本人或财务 / 管理员可操作
     */
    @Transactional
    public FeeRecord pay(Long feeId, User operator) {
        FeeRecord fee = feeRecordMapper.selectById(feeId);
        if (fee == null) {
            throw new BusinessException(404, "费用记录不存在");
        }
        boolean owner = fee.getUserId() != null && fee.getUserId().equals(operator.getId());
        if (!owner) {
            RoleGuard.requirePerm(operator, "fee:approve", "只能缴纳本人费用，或由财务管理员登记缴费");
        }
        if (!"UNPAID".equals(fee.getStatus())) {
            throw new BusinessException(409, "该费用已缴纳，请勿重复操作");
        }

        fee.setStatus("PAID");
        fee.setPayTime(LocalDateTime.now());
        feeRecordMapper.update(fee);

        if (fee.getBorrowRecordId() != null) {
            BorrowRecord record = borrowRecordMapper.selectById(fee.getBorrowRecordId());
            if (record != null && feeRecordMapper.countUnpaidByBorrow(record.getId()) == 0) {
                record.setFeeStatus("PAID");
                borrowRecordMapper.update(record);
            }
        }
        return fee;
    }

    /**
     * 减免 / 核销：由财务审批通过后由系统执行，图书管理员只能发起提议
     */
    @Transactional
    public FeeRecord waive(Long feeId, String approverName, String reason) {
        FeeRecord fee = feeRecordMapper.selectById(feeId);
        if (fee == null) {
            throw new BusinessException(404, "费用记录不存在");
        }
        if (!"UNPAID".equals(fee.getStatus())) {
            throw new BusinessException(409, "该费用已结清或已减免，无法重复处理");
        }
        fee.setStatus("WAIVED");
        fee.setPayTime(LocalDateTime.now());
        fee.setRemark("减免核销：" + (reason == null || reason.trim().isEmpty() ? "财务审批通过" : reason.trim())
                + "（审批人 " + approverName + "）");
        feeRecordMapper.update(fee);

        if (fee.getBorrowRecordId() != null) {
            BorrowRecord record = borrowRecordMapper.selectById(fee.getBorrowRecordId());
            if (record != null && feeRecordMapper.countUnpaidByBorrow(record.getId()) == 0) {
                record.setFeeStatus("PAID");
                borrowRecordMapper.update(record);
            }
        }
        return fee;
    }
}
