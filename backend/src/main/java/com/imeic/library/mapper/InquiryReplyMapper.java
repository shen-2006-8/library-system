package com.imeic.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.imeic.library.entity.InquiryReply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface InquiryReplyMapper extends BaseMapper<InquiryReply> {

    /** 按工单查询回复记录联表发送人 */
    @Select("SELECT r.*, u.username AS senderName " +
            "FROM inquiry_reply r " +
            "LEFT JOIN users u ON r.sender_id = u.id " +
            "WHERE r.inquiry_id = #{inquiryId} " +
            "ORDER BY r.create_time ASC")
    List<InquiryReply> selectByInquiryId(Long inquiryId);
}
