package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.common.BusinessException;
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
import com.imeic.library.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FeeServiceImpl implements FeeService {

    private final FeeRecordMapper feeRecordMapper;
    private final BorrowRecordMapper borrowRecordMapper;
    private final BookMapper bookMapper;
    private final SystemConfigService systemConfigService;
    private final UserMapper userMapper;

    @Override
    public int overdueDays(BorrowRecord record, LocalDate baseDate) {
        if (record == null || record.getDueDate() == null || baseDate == null) {
            return 0;
        }
        long days = ChronoUnit.DAYS.between(record.getDueDate(), baseDate);
        return days > 0 ? (int) days : 0;
    }

    @Override
    public BigDecimal calcFee(Book book, int days) {
        if (days <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        double perDay = systemConfigService.getDouble(ConfigKeys.OVERDUE_FEE_PER_DAY, 0.1);
        double multiple = systemConfigService.getDouble(ConfigKeys.OVERDUE_FEE_CAP_MULTIPLE, 1);
        BigDecimal raw = BigDecimal.valueOf(days).multiply(BigDecimal.valueOf(perDay));
        BigDecimal bookPrice = book == null ? null : book.getPrice();
        if (bookPrice != null && bookPrice.compareTo(BigDecimal.ZERO) > 0 && multiple > 0) {
            BigDecimal cap = bookPrice.multiply(BigDecimal.valueOf(multiple));
            raw = raw.min(cap);
        }
        return raw.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void settleOverdueFee(BorrowRecord record, Book book) {
        int days = overdueDays(record, LocalDate.now());
        if (days <= 0) {
            return;
        }
        BigDecimal fee = calcFee(book, days);
        String bookName = record.getBookName() != null ? record.getBookName()
                : (book != null ? book.getBookname() : null);

        FeeRecord unpaid = feeRecordMapper.selectOne(new LambdaQueryWrapper<FeeRecord>()
                .eq(FeeRecord::getBorrowRecordId, record.getId())
                .eq(FeeRecord::getStatus, "UNPAID")
                .last("LIMIT 1"));
        if (unpaid == null) {
            FeeRecord feeRecord = new FeeRecord();
            feeRecord.setUserId(record.getUserId());
            feeRecord.setBorrowRecordId(record.getId());
            feeRecord.setBookId(record.getBookId());
            feeRecord.setBookName(bookName);
            feeRecord.setAmount(fee);
            feeRecord.setFeeDays(days);
            feeRecord.setStatus("UNPAID");
            feeRecord.setCreateTime(LocalDateTime.now());
            feeRecordMapper.insert(feeRecord);
        } else {
            unpaid.setAmount(fee);
            unpaid.setFeeDays(days);
            feeRecordMapper.updateById(unpaid);
        }

        record.setOverdueFee(fee);
        record.setFeeStatus(fee.compareTo(BigDecimal.ZERO) > 0 ? "UNPAID" : "PAID");
        borrowRecordMapper.updateById(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal settleOnReturn(BorrowRecord record, Book book) {
        int days = overdueDays(record, LocalDate.now());
        BigDecimal fee = calcFee(book, days);
        String bookName = record.getBookName() != null ? record.getBookName()
                : (book != null ? book.getBookname() : null);

        List<FeeRecord> existing = feeRecordMapper.selectList(new LambdaQueryWrapper<FeeRecord>()
                .eq(FeeRecord::getBorrowRecordId, record.getId()));
        FeeRecord unpaid = existing.stream()
                .filter(f -> "UNPAID".equals(f.getStatus())).findFirst().orElse(null);
        boolean alreadyPaid = existing.stream().anyMatch(f -> "PAID".equals(f.getStatus()));

        // 已结清：归还时不再重复计费，保持 PAID，回写已缴金额快照
        if (alreadyPaid) {
            BigDecimal paidAmount = existing.stream()
                    .filter(f -> "PAID".equals(f.getStatus()))
                    .map(FeeRecord::getAmount)
                    .filter(a -> a != null)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);
            record.setOverdueFee(paidAmount);
            record.setFeeStatus("PAID");
            borrowRecordMapper.updateById(record);
            return paidAmount;
        }

        if (fee.compareTo(BigDecimal.ZERO) > 0) {
            if (unpaid == null) {
                FeeRecord feeRecord = new FeeRecord();
                feeRecord.setUserId(record.getUserId());
                feeRecord.setBorrowRecordId(record.getId());
                feeRecord.setBookId(record.getBookId());
                feeRecord.setBookName(bookName);
                feeRecord.setAmount(fee);
                feeRecord.setFeeDays(days);
                feeRecord.setStatus("UNPAID");
                feeRecord.setCreateTime(LocalDateTime.now());
                feeRecordMapper.insert(feeRecord);
            } else {
                unpaid.setAmount(fee);
                unpaid.setFeeDays(days);
                feeRecordMapper.updateById(unpaid);
            }
        }

        record.setOverdueFee(fee);
        record.setFeeStatus(fee.compareTo(BigDecimal.ZERO) > 0 ? "UNPAID" : "PAID");
        borrowRecordMapper.updateById(record);
        return fee;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pay(Long feeRecordId, User operator) {
        FeeRecord feeRecord = feeRecordMapper.selectById(feeRecordId);
        if (feeRecord == null) {
            throw new BusinessException(404, "费用记录不存在");
        }
        if ("PAID".equals(feeRecord.getStatus())) {
            throw new BusinessException(400, "该费用已缴纳");
        }
        feeRecord.setStatus("PAID");
        feeRecord.setPayTime(LocalDateTime.now());
        feeRecord.setRemark(operator == null ? "管理员登记缴费" : "操作员:" + operator.getUsername());
        feeRecordMapper.updateById(feeRecord);

        // 该借阅记录下已无未缴费用时，回写借阅记录费用状态
        Long remain = feeRecordMapper.selectCount(new LambdaQueryWrapper<FeeRecord>()
                .eq(FeeRecord::getBorrowRecordId, feeRecord.getBorrowRecordId())
                .eq(FeeRecord::getStatus, "UNPAID"));
        if (remain == null || remain == 0) {
            BorrowRecord record = borrowRecordMapper.selectById(feeRecord.getBorrowRecordId());
            if (record != null) {
                record.setFeeStatus("PAID");
                borrowRecordMapper.updateById(record);
            }
        }
    }

    @Override
    public List<FeeRecord> listMine(Long userId) {
        return feeRecordMapper.selectList(new LambdaQueryWrapper<FeeRecord>()
                .eq(FeeRecord::getUserId, userId)
                .orderByDesc(FeeRecord::getCreateTime));
    }

    @Override
    public List<FeeRecord> listAll() {
        List<FeeRecord> list = feeRecordMapper.selectList(new LambdaQueryWrapper<FeeRecord>()
                .orderByDesc(FeeRecord::getCreateTime));
        if (list.isEmpty()) {
            return list;
        }
        // 批量回填缴费人账号/姓名，供全馆列表筛选展示
        List<Long> userIds = list.stream().map(FeeRecord::getUserId)
                .filter(id -> id != null).distinct().collect(Collectors.toList());
        Map<Long, User> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));
        for (FeeRecord f : list) {
            User u = f.getUserId() == null ? null : userMap.get(f.getUserId());
            if (u != null) {
                f.setUsername(u.getUsername());
                f.setRealName(u.getRealName());
            }
        }
        return list;
    }

    @Override
    public boolean hasUnpaid(Long userId) {
        Long count = feeRecordMapper.selectCount(new LambdaQueryWrapper<FeeRecord>()
                .eq(FeeRecord::getUserId, userId)
                .eq(FeeRecord::getStatus, "UNPAID"));
        return count != null && count > 0;
    }

    @Override
    public BigDecimal unpaidTotal(Long userId) {
        List<FeeRecord> unpaid = feeRecordMapper.selectList(new LambdaQueryWrapper<FeeRecord>()
                .eq(FeeRecord::getUserId, userId)
                .eq(FeeRecord::getStatus, "UNPAID"));
        return unpaid.stream()
                .map(FeeRecord::getAmount)
                .filter(a -> a != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
