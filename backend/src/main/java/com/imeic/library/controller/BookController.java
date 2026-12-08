package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.Book;
import com.imeic.library.entity.User;
import com.imeic.library.service.AuthService;
import com.imeic.library.service.BookService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 图书接口（读写分离）：
 * - 读：所有登录角色均可查看图书列表与基础信息；读者仅可见库存大于 0 的可借阅图书。
 * - 写：基础信息修改限图书管理员；价格/财务信息修改限财务；管理员、读者不可修改图书。
 */
@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;
    private final AuthService authService;

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return authService.getCurrentUser(auth.getName());
    }

    @GetMapping
    public Result<PageResult<Book>> list(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String isbn,
            @RequestParam(required = false) String category) {
        User user = currentUser();
        return Result.ok(bookService.pageList(current, size, keyword, isbn, category, user.getRole()));
    }

    @GetMapping("/{id}")
    public Result<Book> get(@PathVariable Integer id) {
        return Result.ok(bookService.getById(id));
    }

    /** 馆员录入图书基础信息（待定价） */
    @PostMapping
    @PreAuthorize("hasRole('LIBRARIAN')")
    @OperationLog(action = "book:add", targetType = "Book")
    public Result<Void> add(@RequestBody Book book) {
        bookService.addBasic(book);
        return Result.ok();
    }

    /** 馆员修改图书基础信息（不可改价格） */
    @PutMapping("/{id}/basic")
    @PreAuthorize("hasRole('LIBRARIAN')")
    @OperationLog(action = "book:edit", targetType = "Book")
    public Result<Void> updateBasic(@PathVariable Integer id, @RequestBody Book book) {
        book.setId(id);
        bookService.updateBasic(book);
        return Result.ok();
    }

    /** 财务修改图书价格（不可改书名等基础信息） */
    @PutMapping("/{id}/price")
    @PreAuthorize("hasRole('FINANCE')")
    @OperationLog(action = "book:price", targetType = "Book")
    public Result<Void> updatePrice(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        Object raw = body == null ? null : body.get("price");
        BigDecimal price = raw == null ? null : new BigDecimal(raw.toString());
        bookService.updatePrice(id, price);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('LIBRARIAN')")
    @OperationLog(action = "book:delete", targetType = "Book")
    public Result<Void> delete(@PathVariable Integer id) {
        bookService.delete(id);
        return Result.ok();
    }
}
