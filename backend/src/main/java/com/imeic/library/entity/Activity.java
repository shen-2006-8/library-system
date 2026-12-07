package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 读者活动（讲座 / 展览）
 */
@Data
@TableName("activity")
public class Activity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 标题 */
    private String title;

    /** 类型：LECTURE 讲座 / EXHIBITION 展览 */
    private String type;

    /** 简介 */
    private String description;

    /** 地点 */
    private String location;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 名额上限 */
    private Integer capacity;

    /** 已报名数（冗余展示与并发扣减依据） */
    private Integer registeredCount;

    /** 状态：PUBLISHED 已发布 / CANCELLED 已取消 / FINISHED 已结束 */
    private String status;

    /** 发布人 */
    private Long creatorId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 非持久化：发布人姓名 */
    @TableField(exist = false)
    private String creatorName;
}
