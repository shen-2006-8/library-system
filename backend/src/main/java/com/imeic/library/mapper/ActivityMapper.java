package com.imeic.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.imeic.library.entity.Activity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ActivityMapper extends BaseMapper<Activity> {

    /** 活动列表联表发布人姓名 */
    @Select("SELECT a.*, u.real_name AS creatorName FROM activity a " +
            "LEFT JOIN users u ON a.creator_id = u.id " +
            "ORDER BY a.create_time DESC")
    List<Activity> selectAllWithInfo();
}
