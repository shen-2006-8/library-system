package com.imeic.library.service;

import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.Book;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.Map;

public interface BookService {
    /**
     * 分页查询图书。普通读者只看可借阅（stock>0）；其余角色可见全部库存与待定价图书。
     *
     * @param role 当前登录人角色，用于读者库存隔离
     */
    PageResult<Book> pageList(Integer current, Integer size, String keyword, String isbn, String category, String role);

    Book getById(Integer id);

    /** 馆员录入图书基础信息，保存后进入待定价状态（PENDING_PRICE），不写价格。 */
    void addBasic(Book book);

    /** 馆员修改图书基础信息（书名/作者/分类/ISBN/出版社/位置），不允许改动价格、库存、状态。 */
    void updateBasic(Book book);

    /** 财务修改图书价格；待定价图书录入价格后确认入库（转 AVAILABLE）。 */
    void updatePrice(Integer id, BigDecimal price);

    void delete(Integer id);

    /** CSV 批量导入，返回成功条数与失败明细 */
    Map<String, Object> importCsv(MultipartFile file);
}
