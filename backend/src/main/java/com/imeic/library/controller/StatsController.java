package com.imeic.library.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.common.Result;
import com.imeic.library.entity.Book;
import com.imeic.library.entity.BorrowRecord;
import com.imeic.library.entity.FeeRecord;
import com.imeic.library.entity.LoginLog;
import com.imeic.library.entity.OperationLog;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.BookMapper;
import com.imeic.library.mapper.BorrowRecordMapper;
import com.imeic.library.mapper.FeeRecordMapper;
import com.imeic.library.mapper.LoginLogMapper;
import com.imeic.library.mapper.OperationLogMapper;
import com.imeic.library.mapper.ReportMapper;
import com.imeic.library.mapper.UserMapper;
import com.imeic.library.service.AuthService;
import com.imeic.library.service.ConfigKeys;
import com.imeic.library.service.FeeService;
import com.imeic.library.service.SystemConfigService;
import com.imeic.library.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 首页概览看板：基于 JWT 解析当前角色，返回严格区分的「千人千面」数据。
 * 各角色只拿到本角色职责范围内的卡片与图表数据，不返回全局借阅明细或他人账务。
 */
@RestController
@RequestMapping("/stats")
@RequiredArgsConstructor
public class StatsController {

    private final AuthService authService;
    private final UserService userService;
    private final UserMapper userMapper;
    private final BookMapper bookMapper;
    private final BorrowRecordMapper borrowRecordMapper;
    private final FeeRecordMapper feeRecordMapper;
    private final LoginLogMapper loginLogMapper;
    private final OperationLogMapper operationLogMapper;
    private final ReportMapper reportMapper;
    private final FeeService feeService;
    private final SystemConfigService systemConfigService;

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User current = authService.getCurrentUser(auth.getName());
        Map<String, Object> result = new HashMap<>();
        if (current == null) {
            return Result.ok(result);
        }
        String role = current.getRole();
        result.put("role", role);

        switch (role == null ? "" : role) {
            case "ADMIN":
                result.put("admin", buildAdmin());
                break;
            case "LIBRARIAN":
                result.put("librarian", buildLibrarian());
                break;
            case "FINANCE":
                result.put("finance", buildFinance());
                break;
            case "READER":
                result.put("reader", buildReader(current));
                break;
            default:
                break;
        }
        return Result.ok(result);
    }

    /** 系统管理员：用户 / 日志 / 访问趋势，不含借阅与金额 */
    private Map<String, Object> buildAdmin() {
        LocalDate today = LocalDate.now();
        Map<String, Object> data = new HashMap<>();

        Long totalUsers = userMapper.selectCount(new LambdaQueryWrapper<>());
        Long todayLogins = loginLogMapper.selectCount(new LambdaQueryWrapper<LoginLog>()
                .eq(LoginLog::getSuccess, 1)
                .apply("DATE(create_time) = {0}", today));
        Long operationLogs = operationLogMapper.selectCount(new LambdaQueryWrapper<>());

        Map<String, Object> cards = new HashMap<>();
        cards.put("totalUsers", totalUsers == null ? 0 : totalUsers);
        cards.put("todayLogins", todayLogins == null ? 0 : todayLogins);
        cards.put("operationLogs", operationLogs == null ? 0 : operationLogs);
        cards.put("now", LocalDateTime.now());
        data.put("cards", cards);

        String weekAgo = today.minusDays(6).toString();
        data.put("loginTrend", reportMapper.loginTrend(weekAgo));
        data.put("roleDistribution", userService.roleDistribution());
        return data;
    }

    /** 图书管理员：待定价 / 在借 / 到期 / 逾期 + 借阅趋势 + 热门 TOP5，不含金额 */
    private Map<String, Object> buildLibrarian() {
        LocalDate today = LocalDate.now();
        Map<String, Object> data = new HashMap<>();

        Long pendingPrice = bookMapper.selectCount(new LambdaQueryWrapper<Book>()
                .eq(Book::getStatus, "PENDING_PRICE"));
        Long activeBorrowing = borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getActive, 1));
        Long dueToday = borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getActive, 1)
                .eq(BorrowRecord::getDueDate, today));
        Long overdueUnreturned = borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getActive, 1)
                .lt(BorrowRecord::getDueDate, today));

        Map<String, Object> cards = new HashMap<>();
        cards.put("pendingPrice", pendingPrice == null ? 0 : pendingPrice);
        cards.put("activeBorrowing", activeBorrowing == null ? 0 : activeBorrowing);
        cards.put("dueToday", dueToday == null ? 0 : dueToday);
        cards.put("overdueUnreturned", overdueUnreturned == null ? 0 : overdueUnreturned);
        data.put("cards", cards);

        String monthAgo = today.minusDays(29).toString();
        data.put("borrowTrend", reportMapper.borrowTrend(monthAgo));
        data.put("topBooks", reportMapper.topBooks(monthAgo, null, 5));
        return data;
    }

    /** 财务：收缴 / 欠费 / 待缴人数 / 待定价 + 收入趋势 + 缴费状态分布，不含借阅明细 */
    private Map<String, Object> buildFinance() {
        LocalDate today = LocalDate.now();
        Map<String, Object> data = new HashMap<>();

        List<FeeRecord> paidList = feeRecordMapper.selectList(new LambdaQueryWrapper<FeeRecord>()
                .eq(FeeRecord::getStatus, "PAID").isNotNull(FeeRecord::getPayTime));
        BigDecimal todayCollected = paidList.stream()
                .filter(f -> f.getPayTime() != null && f.getPayTime().toLocalDate().equals(today))
                .map(FeeRecord::getAmount).filter(a -> a != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<FeeRecord> unpaidList = feeRecordMapper.selectList(new LambdaQueryWrapper<FeeRecord>()
                .eq(FeeRecord::getStatus, "UNPAID"));
        BigDecimal unpaidTotal = unpaidList.stream()
                .map(FeeRecord::getAmount).filter(a -> a != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Set<Long> unpaidUsers = new LinkedHashSet<>();
        for (FeeRecord f : unpaidList) {
            if (f.getUserId() != null) {
                unpaidUsers.add(f.getUserId());
            }
        }

        Long pendingPrice = bookMapper.selectCount(new LambdaQueryWrapper<Book>()
                .eq(Book::getStatus, "PENDING_PRICE"));

        Map<String, Object> cards = new HashMap<>();
        cards.put("todayCollected", todayCollected.setScale(2, BigDecimal.ROUND_HALF_UP));
        cards.put("unpaidTotal", unpaidTotal.setScale(2, BigDecimal.ROUND_HALF_UP));
        cards.put("unpaidUsers", unpaidUsers.size());
        cards.put("pendingPrice", pendingPrice == null ? 0 : pendingPrice);
        data.put("cards", cards);

        String monthAgo = today.minusDays(29).toString();
        data.put("incomeTrend", reportMapper.incomeTrend(monthAgo));

        // 缴费状态分布：补齐 UNPAID / PAID 零值，避免饼图缺项
        Map<String, Long> statusMap = new HashMap<>();
        statusMap.put("UNPAID", 0L);
        statusMap.put("PAID", 0L);
        for (Map<String, Object> row : reportMapper.feeStatusCount()) {
            Object status = row.get("status");
            Object count = row.get("count");
            if (status != null && count instanceof Number) {
                statusMap.put(String.valueOf(status), ((Number) count).longValue());
            }
        }
        List<Map<String, Object>> feeDist = new ArrayList<>();
        statusMap.forEach((k, v) -> {
            Map<String, Object> item = new HashMap<>();
            item.put("status", k);
            item.put("count", v);
            feeDist.add(item);
        });
        data.put("feeStatusDist", feeDist);
        return data;
    }

    /** 读者：仅本人在借 / 欠费 / 额度 / 新书推荐 + 个人分类占比 + 最近借阅，无全局数据 */
    private Map<String, Object> buildReader(User current) {
        LocalDate today = LocalDate.now();
        Map<String, Object> data = new HashMap<>();

        Long activeCount = borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getUserId, current.getId())
                .eq(BorrowRecord::getActive, 1));
        boolean hasUnpaid = feeService.hasUnpaid(current.getId());
        BigDecimal unpaidTotal = feeService.unpaidTotal(current.getId());

        int borrowLimit = systemConfigService.getInt(ConfigKeys.LIMIT_READER, 5);
        long active = activeCount == null ? 0 : activeCount;
        int quotaLeft = Math.max(0, borrowLimit - (int) active);

        String monthStart = today.withDayOfMonth(1).toString();
        Long newRecommend = bookMapper.selectCount(new LambdaQueryWrapper<Book>()
                .eq(Book::getStatus, "AVAILABLE")
                .gt(Book::getStock, 0)
                .apply("DATE(create_time) >= {0}", monthStart));

        Map<String, Object> cards = new HashMap<>();
        cards.put("activeCount", active);
        cards.put("hasUnpaid", hasUnpaid);
        cards.put("unpaidTotal", unpaidTotal);
        cards.put("borrowLimit", borrowLimit);
        cards.put("quotaLeft", quotaLeft);
        cards.put("newRecommend", newRecommend == null ? 0 : newRecommend);
        data.put("cards", cards);

        data.put("categoryShare", reportMapper.readerCategoryShare(current.getId()));

        List<BorrowRecord> all = borrowRecordMapper.selectByUserId(current.getId());
        List<Map<String, Object>> recent = new ArrayList<>();
        int limit = Math.min(5, all.size());
        for (int i = 0; i < limit; i++) {
            BorrowRecord r = all.get(i);
            Map<String, Object> item = new HashMap<>();
            item.put("id", r.getId());
            item.put("bookName", r.getBookName());
            item.put("borrowDate", r.getBorrowDate());
            item.put("dueDate", r.getDueDate());
            item.put("status", r.getStatus());
            item.put("renewCount", r.getRenewCount());
            recent.add(item);
        }
        data.put("recentBorrows", recent);
        return data;
    }
}
