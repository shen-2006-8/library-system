package com.imeic.book.dao;

import com.imeic.book.entity.Book;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 图书 Mapper */
@Mapper
public interface BookMapper {

    List<Book> selectList(@Param("keyword") String keyword,
                          @Param("isbn") String isbn,
                          @Param("category") String category,
                          @Param("role") String role);

    Book selectById(@Param("id") Integer id);

    void insert(Book book);

    /** 仅更新书目基础信息（价格/库存/状态由专用接口维护） */
    void updateBasic(Book book);

    void updatePrice(Book book);

    void deleteById(@Param("id") Integer id);

    /** 条件扣减库存：仅当 stock > 0 时减 1，返回影响行数 */
    int deductStock(@Param("id") Integer id);

    /** 归还回补库存 +1 */
    int returnStock(@Param("id") Integer id);

    /** 库存归零后仅将状态置为借出（条件更新，不整行覆盖） */
    int markBorrowedOut(@Param("id") Integer id);

    /** 归还后库存大于 0 且未被下架/维修时，复位为在馆可借 */
    int markAvailable(@Param("id") Integer id);

    Long countAll();
}
