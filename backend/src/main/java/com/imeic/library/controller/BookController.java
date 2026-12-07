package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.Book;
import com.imeic.library.service.BookService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 图书接口：查询对所有登录用户开放；增删改限管理员与图书管理员
 */
@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    @GetMapping
    public Result<PageResult<Book>> list(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String isbn,
            @RequestParam(required = false) String category) {
        return Result.ok(bookService.pageList(current, size, keyword, isbn, category));
    }

    @GetMapping("/{id}")
    public Result<Book> get(@PathVariable Integer id) {
        return Result.ok(bookService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    @OperationLog(action = "book:add", targetType = "Book")
    public Result<Void> add(@RequestBody Book book) {
        bookService.add(book);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    @OperationLog(action = "book:edit", targetType = "Book")
    public Result<Void> update(@PathVariable Integer id, @RequestBody Book book) {
        book.setId(id);
        bookService.update(book);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    @OperationLog(action = "book:delete", targetType = "Book")
    public Result<Void> delete(@PathVariable Integer id) {
        bookService.delete(id);
        return Result.ok();
    }
}
