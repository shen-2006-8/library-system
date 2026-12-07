package com.imeic.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.imeic.library.entity.BorrowRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface BorrowRecordMapper extends BaseMapper<BorrowRecord> {

    /** 借阅记录联表查询（带书名、用户名） */
    @Select("SELECT br.id, br.user_id AS userId, br.book_id AS bookId, br.borrow_date AS borrowDate, " +
            "br.due_date AS dueDate, br.return_date AS returnDate, br.status, br.create_time AS createTime, " +
            "b.bookname AS bookName, u.username AS username " +
            "FROM borrow_record br " +
            "LEFT JOIN bookinfo b ON br.book_id = b.id " +
            "LEFT JOIN users u ON br.user_id = u.id " +
            "ORDER BY br.borrow_date DESC")
    List<BorrowRecord> selectAllWithInfo();

    /** 按用户查询借阅记录 */
    @Select("SELECT br.id, br.user_id AS userId, br.book_id AS bookId, br.borrow_date AS borrowDate, " +
            "br.due_date AS dueDate, br.return_date AS returnDate, br.status, br.create_time AS createTime, " +
            "b.bookname AS bookName, u.username AS username " +
            "FROM borrow_record br " +
            "LEFT JOIN bookinfo b ON br.book_id = b.id " +
            "LEFT JOIN users u ON br.user_id = u.id " +
            "WHERE br.user_id = #{userId} " +
            "ORDER BY br.borrow_date DESC")
    List<BorrowRecord> selectByUserId(Long userId);

    /** 按月份统计借阅量（ECharts 折线图数据） */
    @Select("SELECT DATE_FORMAT(borrow_date, '%Y-%m') AS month, COUNT(*) AS count " +
            "FROM borrow_record GROUP BY DATE_FORMAT(borrow_date, '%Y-%m') ORDER BY month")
    List<Map<String, Object>> countByMonth();

    /** 统计当前各状态数量 */
    @Select("SELECT status, COUNT(*) AS count FROM borrow_record GROUP BY status")
    List<Map<String, Object>> countByStatus();
}
