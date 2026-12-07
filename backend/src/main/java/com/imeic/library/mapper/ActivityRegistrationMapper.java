package com.imeic.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.imeic.library.entity.ActivityRegistration;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ActivityRegistrationMapper extends BaseMapper<ActivityRegistration> {

    /** 全部报名记录联表活动标题、报名人 */
    @Select("SELECT r.*, a.title AS activityTitle, u.username AS username " +
            "FROM activity_registration r " +
            "LEFT JOIN activity a ON r.activity_id = a.id " +
            "LEFT JOIN users u ON r.user_id = u.id " +
            "ORDER BY r.create_time DESC")
    List<ActivityRegistration> selectAllWithInfo();

    /** 我的报名 */
    @Select("SELECT r.*, a.title AS activityTitle, u.username AS username " +
            "FROM activity_registration r " +
            "LEFT JOIN activity a ON r.activity_id = a.id " +
            "LEFT JOIN users u ON r.user_id = u.id " +
            "WHERE r.user_id = #{userId} " +
            "ORDER BY r.create_time DESC")
    List<ActivityRegistration> selectByUserId(Long userId);

    /** 条件占用名额：未满才 +1，返回影响行数（并发防超卖） */
    @Update("UPDATE activity SET registered_count = registered_count + 1 " +
            "WHERE id = #{activityId} AND registered_count < capacity")
    int occupySlot(Long activityId);

    /** 条件释放名额：>0 才 -1，返回影响行数 */
    @Update("UPDATE activity SET registered_count = registered_count - 1 " +
            "WHERE id = #{activityId} AND registered_count > 0")
    int releaseSlot(Long activityId);
}
