package com.imeic.book.dao;

import com.imeic.book.entity.BorrowRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 借阅记录 Mapper */
@Mapper
public interface BorrowRecordMapper {

    /** 全馆借阅记录（联书名、用户名） */
    List<BorrowRecord> selectAllWithInfo();

    /** 按用户查询本人借阅记录 */
    List<BorrowRecord> selectByUserId(@Param("userId") Long userId);

    BorrowRecord selectById(@Param("id") Long id);

    Long countActiveByUser(@Param("userId") Long userId);

    Long countActiveByUserAndBook(@Param("userId") Long userId, @Param("bookId") Integer bookId);

    void insert(BorrowRecord record);

    void update(BorrowRecord record);

    Long countAll();

    Long countActive();

    Long countByStatus(@Param("status") String status);

    /** 按月份统计借阅量 */
    List<Map<String, Object>> countByMonth();

    /** 按状态分组统计 */
    List<Map<String, Object>> countByStatusGroup();
}
