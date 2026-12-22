package com.imeic.book.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.imeic.book.common.BusinessException;
import com.imeic.book.common.PageResult;
import com.imeic.book.dao.BookMapper;
import com.imeic.book.entity.Book;
import com.imeic.book.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 图书管理服务：书目基础信息维护、查询、删除
 */
@Service
public class BookService {

    @Autowired
    private BookMapper bookMapper;

    public PageResult<Book> pageList(int page, int size, String keyword, String isbn, String category, User viewer) {
        int safePage = page < 1 ? 1 : page;
        int safeSize = size < 1 ? 10 : Math.min(size, 100);
        String role = viewer == null ? null : viewer.getRole();
        PageHelper.startPage(safePage, safeSize);
        List<Book> list = bookMapper.selectList(keyword, isbn, category, role);
        PageInfo<Book> info = new PageInfo<>(list);
        return PageResult.of(list, info.getTotal(), safePage, safeSize);
    }

    public Book getById(Integer id) {
        if (id == null) {
            throw new BusinessException(400, "图书 ID 不能为空");
        }
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new BusinessException(404, "图书不存在");
        }
        return book;
    }

    @Transactional
    public void addBasic(Book book) {
        validateBasic(book, true);
        if (book.getStock() == null || book.getStock() < 0) {
            book.setStock(1);
        }
        if (book.getStatus() == null || book.getStatus().trim().isEmpty()) {
            book.setStatus("AVAILABLE");
        }
        if (book.getDate() == null) {
            book.setDate(LocalDate.now());
        }
        if (book.getPic() == null) {
            book.setPic("");
        }
        book.setCreateTime(LocalDateTime.now());
        bookMapper.insert(book);
    }

    @Transactional
    public void updateBasic(Book book) {
        Book exist = getById(book.getId());
        validateBasic(book, false);
        book.setPrice(exist.getPrice());
        book.setStock(exist.getStock());
        book.setStatus(exist.getStatus());
        bookMapper.updateBasic(book);
    }

    @Transactional
    public void updatePrice(Integer id, BigDecimal price) {
        getById(id);
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "价格必须为非负数");
        }
        Book book = new Book();
        book.setId(id);
        book.setPrice(price);
        bookMapper.updatePrice(book);
    }

    @Transactional
    public void delete(Integer id) {
        getById(id);
        bookMapper.deleteById(id);
    }

    private void validateBasic(Book book, boolean requirePrice) {
        if (book.getBookname() == null || book.getBookname().trim().isEmpty()) {
            throw new BusinessException(400, "书名不能为空");
        }
        if (book.getIsbn() == null || book.getIsbn().trim().isEmpty()) {
            throw new BusinessException(400, "ISBN 不能为空");
        }
        if (book.getAuthor() == null || book.getAuthor().trim().isEmpty()) {
            throw new BusinessException(400, "作者不能为空");
        }
        if (book.getCategory() == null || book.getCategory().trim().isEmpty()) {
            throw new BusinessException(400, "分类不能为空");
        }
        if (requirePrice && (book.getPrice() == null || book.getPrice().compareTo(BigDecimal.ZERO) < 0)) {
            throw new BusinessException(400, "价格必须为非负数");
        }
    }
}
