package com.imeic.book.controller;

import com.github.pagehelper.PageHelper;
import com.imeic.book.common.Result;
import com.imeic.book.dao.BookMapper;
import com.imeic.book.entity.Book;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 冒烟接口：部署后访问 GET /api/test/book 验证后端与数据库连通性
 */
@RestController
@RequestMapping("/api/test")
public class TestController {

    @Autowired
    private BookMapper bookMapper;

    @GetMapping("/book")
    public Result<Book> smoke() {
        PageHelper.startPage(1, 1);
        List<Book> list = bookMapper.selectList(null, null, null, null);
        return Result.ok(list.isEmpty() ? null : list.get(0));
    }
}
