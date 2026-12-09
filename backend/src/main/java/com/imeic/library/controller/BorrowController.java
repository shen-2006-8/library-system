package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.entity.BorrowRecord;
import com.imeic.library.entity.User;
import com.imeic.library.service.AuthService;
import com.imeic.library.service.BorrowService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 借阅接口：借书、还书、借阅列表、统计
 */
@RestController
@RequestMapping("/borrows")
@RequiredArgsConstructor
public class BorrowController {

    private final BorrowService borrowService;
    private final AuthService authService;

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return authService.getCurrentUser(auth.getName());
    }

    @GetMapping("/options")
    @PreAuthorize("hasAnyRole('READER','LIBRARIAN')")
    public Result<Map<String, Object>> options() {
        return Result.ok(borrowService.borrowOptions());
    }

    @PostMapping("/borrow/{bookId}")
    @OperationLog(action = "borrow:manage", targetType = "BorrowRecord")
    @PreAuthorize("hasAnyRole('READER','LIBRARIAN')")
    public Result<Void> borrow(@PathVariable Integer bookId,
                               @RequestParam(required = false) Integer borrowDays) {
        borrowService.borrow(bookId, borrowDays, currentUser());
        return Result.ok();
    }

    @PostMapping("/return/{recordId}")
    @OperationLog(action = "borrow:manage", targetType = "BorrowRecord")
    @PreAuthorize("hasAnyRole('READER','LIBRARIAN')")
    public Result<Void> returnBook(@PathVariable Long recordId) {
        borrowService.returnBook(recordId, currentUser());
        return Result.ok();
    }

    @PostMapping("/renew/{recordId}")
    @OperationLog(action = "borrow:manage", targetType = "BorrowRecord")
    @PreAuthorize("hasAnyRole('READER','LIBRARIAN')")
    public Result<Void> renew(@PathVariable Long recordId) {
        borrowService.renew(recordId, currentUser());
        return Result.ok();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('READER','LIBRARIAN')")
    public Result<List<BorrowRecord>> list() {
        return Result.ok(borrowService.listRecords(currentUser()));
    }

    @GetMapping("/statistics")
    @PreAuthorize("hasRole('LIBRARIAN')")
    public Result<Object> statistics() {
        return Result.ok(borrowService.statistics());
    }
}
