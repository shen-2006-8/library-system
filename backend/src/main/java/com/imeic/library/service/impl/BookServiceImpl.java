package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.imeic.library.common.BusinessException;
import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.Book;
import com.imeic.library.mapper.BookMapper;
import com.imeic.library.service.BookService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {

    private final BookMapper bookMapper;

    @Override
    public PageResult<Book> pageList(Integer current, Integer size, String keyword, String isbn, String category) {
        Page<Book> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<Book> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Book::getBookname, keyword)
                    .or().like(Book::getAuthor, keyword)
                    .or().like(Book::getIsbn, keyword));
        }
        if (StringUtils.hasText(isbn)) {
            wrapper.like(Book::getIsbn, isbn);
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(Book::getCategory, category);
        }
        wrapper.orderByDesc(Book::getId);
        IPage<Book> result = bookMapper.selectPage(page, wrapper);
        return PageResult.of(result);
    }

    @Override
    public Book getById(Integer id) {
        Book book = bookMapper.selectById(id);
        if (book == null) {
            throw new BusinessException(404, "图书不存在");
        }
        return book;
    }

    @Override
    public void add(Book book) {
        book.setId(null);
        if (book.getStock() == null) {
            book.setStock(0);
        }
        book.setCreateTime(LocalDateTime.now());
        bookMapper.insert(book);
    }

    @Override
    public void update(Book book) {
        if (book.getId() == null || bookMapper.selectById(book.getId()) == null) {
            throw new BusinessException(404, "图书不存在");
        }
        bookMapper.updateById(book);
    }

    @Override
    public void delete(Integer id) {
        bookMapper.deleteById(id);
    }
}
