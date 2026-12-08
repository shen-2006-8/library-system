package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.service.BookService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 图书 CSV 批量导入：仅图书管理员（职责分离，管理员不操作图书）。
 * CSV 字段顺序：bookname, author, publish, category, isbn, price, stock
 */
@RestController
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookImportController {

    private final BookService bookService;

    @PostMapping("/import")
    @PreAuthorize("hasRole('LIBRARIAN')")
    @OperationLog(action = "book:import", targetType = "Book")
    public Result<Map<String, Object>> importCsv(@RequestParam("file") MultipartFile file) {
        return Result.ok(bookService.importCsv(file));
    }
}
