package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.common.BusinessException;
import com.imeic.library.entity.Book;
import com.imeic.library.entity.BorrowRecord;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.BookMapper;
import com.imeic.library.mapper.BorrowRecordMapper;
import com.imeic.library.service.BorrowService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BorrowServiceImpl implements BorrowService {

    private final BorrowRecordMapper borrowRecordMapper;
    private final BookMapper bookMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void borrow(Integer bookId, User currentUser) {
        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            throw new BusinessException(404, "图书不存在");
        }
        if (book.getStock() == null || book.getStock() <= 0) {
            throw new BusinessException(400, "该图书库存不足，暂不可借");
        }

        // 同一用户同一本书未归还时不允许重复借阅
        Long borrowing = borrowRecordMapper.selectCount(
                new LambdaQueryWrapper<BorrowRecord>()
                        .eq(BorrowRecord::getUserId, currentUser.getId())
                        .eq(BorrowRecord::getBookId, bookId)
                        .eq(BorrowRecord::getStatus, "BORROWED"));
        if (borrowing != null && borrowing > 0) {
            throw new BusinessException(400, "您已借阅该书且尚未归还");
        }

        BorrowRecord record = new BorrowRecord();
        record.setUserId(currentUser.getId());
        record.setBookId(bookId);
        record.setBorrowDate(LocalDate.now());
        record.setDueDate(LocalDate.now().plusDays(30));
        record.setStatus("BORROWED");
        record.setBookName(book.getBookname());
        record.setUsername(currentUser.getUsername());
        borrowRecordMapper.insert(record);

        // 库存扣减
        book.setStock(book.getStock() - 1);
        bookMapper.updateById(book);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void returnBook(Long recordId, User currentUser) {
        BorrowRecord record = borrowRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(404, "借阅记录不存在");
        }
        if (!"BORROWED".equals(record.getStatus())) {
            throw new BusinessException(400, "该记录已归还");
        }
        // 读者只能归还自己的借阅；管理员可代还
        if ("READER".equals(currentUser.getRole()) && !record.getUserId().equals(currentUser.getId())) {
            throw new BusinessException(403, "只能归还自己的借阅");
        }

        // 判断是否逾期
        String status = record.getDueDate() != null && LocalDate.now().isAfter(record.getDueDate())
                ? "OVERDUE_RETURNED" : "RETURNED";
        record.setStatus(status);
        record.setReturnDate(LocalDate.now());
        borrowRecordMapper.updateById(record);

        Book book = bookMapper.selectById(record.getBookId());
        if (book != null) {
            book.setStock((book.getStock() == null ? 0 : book.getStock()) + 1);
            bookMapper.updateById(book);
        }
    }

    @Override
    public List<BorrowRecord> listRecords(User currentUser) {
        if ("READER".equals(currentUser.getRole())) {
            return borrowRecordMapper.selectByUserId(currentUser.getId());
        }
        return borrowRecordMapper.selectAllWithInfo();
    }

    @Override
    public Map<String, Object> statistics() {
        Map<String, Object> stats = new HashMap<>();
        Long totalBorrow = borrowRecordMapper.selectCount(null);
        Long currentBorrowing = borrowRecordMapper.selectCount(
                new LambdaQueryWrapper<BorrowRecord>().eq(BorrowRecord::getStatus, "BORROWED"));
        Long overdue = borrowRecordMapper.selectCount(
                new LambdaQueryWrapper<BorrowRecord>()
                        .eq(BorrowRecord::getStatus, "OVERDUE")
                        .or().eq(BorrowRecord::getStatus, "OVERDUE_RETURNED"));
        Long totalBooks = bookMapper.selectCount(null);

        stats.put("totalBorrow", totalBorrow == null ? 0 : totalBorrow);
        stats.put("currentBorrowing", currentBorrowing == null ? 0 : currentBorrowing);
        stats.put("overdue", overdue == null ? 0 : overdue);
        stats.put("totalBooks", totalBooks == null ? 0 : totalBooks);
        stats.put("byMonth", borrowRecordMapper.countByMonth());
        stats.put("byStatus", borrowRecordMapper.countByStatus());
        return stats;
    }
}
