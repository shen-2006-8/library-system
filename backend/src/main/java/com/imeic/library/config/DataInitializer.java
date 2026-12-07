package com.imeic.library.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.entity.Book;
import com.imeic.library.entity.BorrowRecord;
import com.imeic.library.entity.SysUserRole;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.BookMapper;
import com.imeic.library.mapper.BorrowRecordMapper;
import com.imeic.library.mapper.SysUserRoleMapper;
import com.imeic.library.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 演示数据初始化器：
 * 1. 启动时确保演示账号存在（BCrypt 实时编码，避免 SQL 硬编码哈希），并同步 RBAC 用户-角色关联；
 * 2. 首次启动（借阅记录为空）时灌入历史借阅演示数据，保证 Dashboard / 报表有真实图形。
 * 可通过 app.init-demo-accounts=false 关闭账号初始化。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final BorrowRecordMapper borrowRecordMapper;
    private final BookMapper bookMapper;

    @Value("${app.init-demo-accounts:true}")
    private boolean initDemoAccounts;

    /** username, realName, role, phone, email, department */
    private static final List<String[]> DEMO_ACCOUNTS = List.of(
            new String[]{"admin", "系统管理员", "ADMIN", "13800000001", "admin@library.com", "信息部"},
            new String[]{"librarian", "图书管理员", "LIBRARIAN", "13800000002", "lib@library.com", "流通部"},
            new String[]{"finance", "财务人员", "FINANCE", "13800000006", "finance@library.com", "财务部"},
            new String[]{"reader", "普通读者", "READER", "13800000003", "reader@library.com", "读者"}
    );

    @Override
    public void run(String... args) {
        if (initDemoAccounts) {
            initAccounts();
        }
        seedDemoBorrowRecords();
    }

    private void initAccounts() {
        for (String[] acc : DEMO_ACCOUNTS) {
            String username = acc[0];
            User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
            if (user == null) {
                User newUser = new User();
                newUser.setUsername(username);
                newUser.setUsernameActive(username);
                newUser.setPassword(passwordEncoder.encode("123456"));
                newUser.setRealName(acc[1]);
                newUser.setRole(acc[2]);
                newUser.setPhone(acc[3]);
                newUser.setEmail(acc[4]);
                newUser.setDepartment(acc[5]);
                newUser.setStatus(1);
                newUser.setCreateTime(LocalDateTime.now());
                userMapper.insert(newUser);
                user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
                log.info("已创建演示账号: {} ({})", username, acc[2]);
            } else {
                boolean needUpdate = false;
                if (!passwordEncoder.matches("123456", user.getPassword()) || user.getUsernameActive() == null) {
                    user.setPassword(passwordEncoder.encode("123456"));
                    if (user.getUsernameActive() == null) {
                        user.setUsernameActive(username);
                    }
                    needUpdate = true;
                }
                if (!StringUtils.hasText(user.getRealName())) { user.setRealName(acc[1]); needUpdate = true; }
                if (!StringUtils.hasText(user.getDepartment())) { user.setDepartment(acc[5]); needUpdate = true; }
                if (!StringUtils.hasText(user.getPhone())) { user.setPhone(acc[3]); needUpdate = true; }
                if (!StringUtils.hasText(user.getEmail())) { user.setEmail(acc[4]); needUpdate = true; }
                if (needUpdate) {
                    userMapper.updateById(user);
                    log.info("已同步演示账号: {}", username);
                }
            }
            bindRole(user.getId(), acc[2]);
        }
    }

    /** 幂等绑定用户-角色关联；已存在则跳过。 */
    private void bindRole(Long userId, String roleCode) {
        Long exists = sysUserRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, userId)
                .eq(SysUserRole::getRoleCode, roleCode));
        if (exists != null && exists > 0) {
            return;
        }
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(userId);
        userRole.setRoleCode(roleCode);
        userRole.setCreateTime(LocalDateTime.now());
        sysUserRoleMapper.insert(userRole);
    }

    /** 首次启动（借阅记录为空）时灌入演示历史借阅；已有数据则不重复灌入。 */
    private void seedDemoBorrowRecords() {
        Long existing = borrowRecordMapper.selectCount(null);
        if (existing != null && existing > 0) {
            return;
        }
        User reader = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, "reader"));
        if (reader == null) {
            return;
        }
        List<Book> books = bookMapper.selectList(null);
        if (books.isEmpty()) {
            return;
        }

        LocalDate today = LocalDate.now();
        List<BorrowRecord> seed = new ArrayList<>();
        int bookIdx = 0;

        // 过去三个月，每月 10 条已归还记录（部分逾期归还）
        for (int m = 2; m >= 0; m--) {
            LocalDate month = today.minusMonths(m);
            for (int i = 0; i < 10; i++) {
                int day = Math.min(3 + i * 3, month.lengthOfMonth());
                LocalDate borrowDate = month.withDayOfMonth(day);
                LocalDate dueDate = borrowDate.plusDays(30);
                boolean overdueReturn = (i == 3 || i == 6);
                LocalDate returnDate = overdueReturn ? dueDate.plusDays(6) : borrowDate.plusDays(7 + i);

                BorrowRecord rec = new BorrowRecord();
                rec.setUserId(reader.getId());
                rec.setBookId(books.get(bookIdx % books.size()).getId());
                bookIdx++;
                rec.setBorrowDate(borrowDate);
                rec.setDueDate(dueDate);
                rec.setReturnDate(returnDate);
                rec.setStatus(overdueReturn ? "OVERDUE_RETURNED" : "RETURNED");
                rec.setActive(null);
                rec.setRenewCount(0);
                rec.setOverdueFee(overdueReturn ? new BigDecimal("0.60") : BigDecimal.ZERO);
                rec.setFeeStatus(overdueReturn ? "PAID" : "PAID");
                rec.setCreateTime(borrowDate.atStartOfDay());
                seed.add(rec);
            }
        }

        // 1 条逾期未还（在借，产生未缴逾期费）
        Integer overdueBookId = books.get(bookIdx % books.size()).getId();
        BorrowRecord overdue = new BorrowRecord();
        overdue.setUserId(reader.getId());
        overdue.setBookId(overdueBookId);
        LocalDate odBorrow = today.minusDays(35);
        overdue.setBorrowDate(odBorrow);
        overdue.setDueDate(odBorrow.plusDays(30));
        overdue.setReturnDate(null);
        overdue.setStatus("OVERDUE");
        overdue.setActive(1);
        overdue.setRenewCount(0);
        overdue.setOverdueFee(new BigDecimal("0.50"));
        overdue.setFeeStatus("UNPAID");
        overdue.setCreateTime(odBorrow.atStartOfDay());
        seed.add(overdue);

        // 1 条正常在借
        Integer borrowedBookId = books.get((bookIdx + 1) % books.size()).getId();
        BorrowRecord borrowed = new BorrowRecord();
        borrowed.setUserId(reader.getId());
        borrowed.setBookId(borrowedBookId);
        LocalDate bBorrow = today.minusDays(2);
        borrowed.setBorrowDate(bBorrow);
        borrowed.setDueDate(bBorrow.plusDays(30));
        borrowed.setReturnDate(null);
        borrowed.setStatus("BORROWED");
        borrowed.setActive(1);
        borrowed.setRenewCount(0);
        borrowed.setOverdueFee(BigDecimal.ZERO);
        borrowed.setFeeStatus("UNPAID");
        borrowed.setCreateTime(bBorrow.atStartOfDay());
        seed.add(borrowed);

        for (BorrowRecord rec : seed) {
            borrowRecordMapper.insert(rec);
        }

        // 在借/逾期两条联动扣减对应图书库存；历史已归还记录不占用库存，无需处理。
        deductOneStock(overdueBookId);
        deductOneStock(borrowedBookId);

        log.info("已灌入演示借阅记录 {} 条，在借扣减库存 2 册", seed.size());
    }

    /**
     * 单册库存扣减：仅当现存库存 > 0 时减 1，避免出现负库存；库存缺失或已为 0 时保持不动。
     */
    private void deductOneStock(Integer bookId) {
        if (bookId == null) {
            return;
        }
        Book book = bookMapper.selectById(bookId);
        if (book == null) {
            log.warn("扣减库存跳过：图书 {} 不存在", bookId);
            return;
        }
        Integer stock = book.getStock();
        if (stock == null || stock <= 0) {
            log.warn("扣减库存跳过：图书 {} 库存为 {}", bookId, stock);
            return;
        }
        book.setStock(stock - 1);
        bookMapper.updateById(book);
    }
}
