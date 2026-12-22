package com.imeic.book.controller;

import com.imeic.book.common.CurrentUser;
import com.imeic.book.common.Result;
import com.imeic.book.common.RoleGuard;
import com.imeic.book.entity.BorrowRecord;
import com.imeic.book.entity.User;
import com.imeic.book.service.BorrowService;
import com.imeic.book.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 借阅接口：借书 / 续借 / 还书 / 记录查询 / 统计
 */
@RestController
@RequestMapping("/api/borrows")
public class BorrowController {

    @Autowired
    private BorrowService borrowService;

    @Autowired
    private LogService logService;

    @GetMapping
    public Result<List<BorrowRecord>> list(HttpServletRequest request) {
        User viewer = CurrentUser.get(request);
        return Result.ok(borrowService.listRecords(viewer));
    }

    @PostMapping
    public Result<BorrowRecord> borrow(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        User user = CurrentUser.get(request);
        RoleGuard.requireRole(user, "READER", "LIBRARIAN");
        Integer bookId = body.get("bookId") == null ? null : Integer.valueOf(String.valueOf(body.get("bookId")));
        Integer borrowDays = body.get("borrowDays") == null ? null : Integer.valueOf(String.valueOf(body.get("borrowDays")));
        BorrowRecord record = borrowService.borrow(bookId, borrowDays, user);
        logService.recordOperation(user, "borrow:create", "BorrowRecord", String.valueOf(record.getId()),
                request.getMethod(), request.getRequestURI(), null, 1, "借阅图书", CurrentUser.clientIp(request));
        return Result.ok(record);
    }

    @PostMapping("/{id}/renew")
    public Result<BorrowRecord> renew(@PathVariable Long id, HttpServletRequest request) {
        User user = CurrentUser.get(request);
        BorrowRecord record = borrowService.renew(id, user);
        logService.recordOperation(user, "borrow:renew", "BorrowRecord", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1, "续借图书", CurrentUser.clientIp(request));
        return Result.ok(record);
    }

    @PostMapping("/{id}/return")
    public Result<BorrowRecord> returnBook(@PathVariable Long id, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        BorrowRecord record = borrowService.returnBook(id, operator);
        logService.recordOperation(operator, "borrow:return", "BorrowRecord", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1, "归还图书", CurrentUser.clientIp(request));
        return Result.ok(record);
    }

    @GetMapping("/statistics")
    public Result<Map<String, Object>> statistics(HttpServletRequest request) {
        User viewer = CurrentUser.get(request);
        RoleGuard.requireRole(viewer, "ADMIN", "LIBRARIAN", "FINANCE");
        return Result.ok(borrowService.statistics());
    }

    @GetMapping("/options")
    public Result<List<Map<String, Object>>> options(HttpServletRequest request) {
        User viewer = CurrentUser.get(request);
        RoleGuard.requireRole(viewer, "LIBRARIAN", "FINANCE");
        return Result.ok(borrowService.bookOptions());
    }
}
