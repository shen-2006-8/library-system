package com.imeic.book.controller;

import com.imeic.book.common.CurrentUser;
import com.imeic.book.common.PageResult;
import com.imeic.book.common.Result;
import com.imeic.book.common.RoleGuard;
import com.imeic.book.entity.Book;
import com.imeic.book.entity.User;
import com.imeic.book.service.BookService;
import com.imeic.book.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.Map;

/**
 * 图书接口：查询 / 新增 / 基础信息维护 / 价格维护 / 删除
 */
@RestController
@RequestMapping("/api/books")
public class BookController {

    @Autowired
    private BookService bookService;

    @Autowired
    private LogService logService;

    @GetMapping
    public Result<PageResult<Book>> list(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(required = false, defaultValue = "10") int size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String isbn,
                                         @RequestParam(required = false) String category,
                                         HttpServletRequest request) {
        User viewer = CurrentUser.get(request);
        RoleGuard.requireRole(viewer, "ADMIN", "LIBRARIAN", "READER");
        return Result.ok(bookService.pageList(page, size, keyword, isbn, category, viewer));
    }

    @GetMapping("/{id}")
    public Result<Book> detail(@PathVariable Integer id) {
        return Result.ok(bookService.getById(id));
    }

    @PostMapping
    public Result<Void> add(@RequestBody Book book, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requirePerm(operator, "book:add", "仅图书管理员可新增图书，系统管理员不介入图书元数据");
        bookService.addBasic(book);
        logService.recordOperation(operator, "book:add", "Book", String.valueOf(book.getId()),
                request.getMethod(), request.getRequestURI(), null, 1, "新增图书", CurrentUser.clientIp(request));
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Integer id, @RequestBody Book book, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requirePerm(operator, "book:edit", "仅图书管理员可维护图书元数据");
        book.setId(id);
        bookService.updateBasic(book);
        logService.recordOperation(operator, "book:edit", "Book", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1, "更新图书基础信息", CurrentUser.clientIp(request));
        return Result.ok();
    }

    @PutMapping("/{id}/price")
    public Result<Void> updatePrice(@PathVariable Integer id, @RequestBody Map<String, BigDecimal> body, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requirePerm(operator, "book:edit", "仅图书管理员可调整定价");
        bookService.updatePrice(id, body.get("price"));
        logService.recordOperation(operator, "book:price", "Book", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1, "调整图书定价", CurrentUser.clientIp(request));
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id, HttpServletRequest request) {
        User operator = CurrentUser.get(request);
        RoleGuard.requirePerm(operator, "book:delete", "仅图书管理员可删除图书");
        bookService.delete(id);
        logService.recordOperation(operator, "book:delete", "Book", String.valueOf(id),
                request.getMethod(), request.getRequestURI(), null, 1, "删除图书", CurrentUser.clientIp(request));
        return Result.ok();
    }
}
