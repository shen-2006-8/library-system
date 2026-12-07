package com.imeic.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.imeic.library.entity.Inquiry;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface InquiryMapper extends BaseMapper<Inquiry> {

    /** 全部工单联表提问人、处理馆员 */
    @Select("SELECT i.*, u.username AS username, h.username AS handlerName " +
            "FROM inquiry i " +
            "LEFT JOIN users u ON i.user_id = u.id " +
            "LEFT JOIN users h ON i.handler_id = h.id " +
            "ORDER BY i.create_time DESC")
    List<Inquiry> selectAllWithInfo();

    /** 我的工单 */
    @Select("SELECT i.*, u.username AS username, h.username AS handlerName " +
            "FROM inquiry i " +
            "LEFT JOIN users u ON i.user_id = u.id " +
            "LEFT JOIN users h ON i.handler_id = h.id " +
            "WHERE i.user_id = #{userId} " +
            "ORDER BY i.create_time DESC")
    List<Inquiry> selectByUserId(Long userId);

    /** 知识库沉淀条目 */
    @Select("SELECT i.*, u.username AS username, h.username AS handlerName " +
            "FROM inquiry i " +
            "LEFT JOIN users u ON i.user_id = u.id " +
            "LEFT JOIN users h ON i.handler_id = h.id " +
            "WHERE i.knowledge = 1 AND i.status IN ('REPLIED','CLOSED') " +
            "ORDER BY i.reply_time DESC")
    List<Inquiry> selectKnowledge();
}
