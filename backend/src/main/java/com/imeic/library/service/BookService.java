package com.imeic.library.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.Book;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

public interface BookService {
    PageResult<Book> pageList(Integer current, Integer size, String keyword, String isbn, String category);
    Book getById(Integer id);
    void add(Book book);
    void update(Book book);
    void delete(Integer id);

    /** CSV 批量导入，返回成功条数与失败明细 */
    Map<String, Object> importCsv(MultipartFile file);
}
