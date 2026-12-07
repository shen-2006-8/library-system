package com.imeic.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.imeic.library.entity.Reservation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ReservationMapper extends BaseMapper<Reservation> {

    /** 预约联表查询（带书名、预约人） */
    @Select("SELECT r.id, r.user_id AS userId, r.book_id AS bookId, r.status, r.queue_no AS queueNo, " +
            "r.active, r.notify_time AS notifyTime, r.hold_deadline AS holdDeadline, r.remark, " +
            "r.create_time AS createTime, r.update_time AS updateTime, " +
            "b.bookname AS bookName, u.username AS username " +
            "FROM reservation r " +
            "LEFT JOIN bookinfo b ON r.book_id = b.id " +
            "LEFT JOIN users u ON r.user_id = u.id " +
            "ORDER BY r.create_time DESC")
    List<Reservation> selectAllWithInfo();

    /** 按用户查询预约 */
    @Select("SELECT r.id, r.user_id AS userId, r.book_id AS bookId, r.status, r.queue_no AS queueNo, " +
            "r.active, r.notify_time AS notifyTime, r.hold_deadline AS holdDeadline, r.remark, " +
            "r.create_time AS createTime, r.update_time AS updateTime, " +
            "b.bookname AS bookName, u.username AS username " +
            "FROM reservation r " +
            "LEFT JOIN bookinfo b ON r.book_id = b.id " +
            "LEFT JOIN users u ON r.user_id = u.id " +
            "WHERE r.user_id = #{userId} " +
            "ORDER BY r.create_time DESC")
    List<Reservation> selectByUserId(Long userId);
}
