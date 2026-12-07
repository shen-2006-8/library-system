package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 咨询工单多轮回复记录：读者追问 / 馆员答复。
 */
@Data
@TableName("inquiry_reply")
public class InquiryReply {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long inquiryId;

    /** 发送方角色：READER 读者 / LIBRARIAN 馆员 */
    private String senderRole;

    private Long senderId;

    private String content;

    private LocalDateTime createTime;

    /** 非持久化：发送人姓名 */
    @TableField(exist = false)
    private String senderName;
}
