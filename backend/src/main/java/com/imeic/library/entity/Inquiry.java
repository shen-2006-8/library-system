package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 参考咨询工单：读者提问 → 馆员接单 → 答复 → 关闭；可沉淀为知识库条目。
 */
@Data
@TableName("inquiry")
public class Inquiry {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 提问人 */
    private Long userId;

    private String title;

    /** 咨询分类：借阅/藏书/活动/其他 */
    private String category;

    private String content;

    /** PENDING 待接单 / ASSIGNED 处理中 / REPLIED 已答复 / CLOSED 已关闭 */
    private String status;

    /** 接单馆员 */
    private Long handlerId;

    /** 最新答复内容 */
    private String replyContent;

    /** 是否沉淀知识库：0 否 / 1 是 */
    private Integer knowledge;

    private LocalDateTime replyTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 非持久化：提问人 */
    @TableField(exist = false)
    private String username;

    /** 非持久化：处理馆员 */
    @TableField(exist = false)
    private String handlerName;
}
