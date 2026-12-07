package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 活动报名记录：active=1 表示有效报名，取消/签到后置 NULL，配合唯一索引防重复报名
 */
@Data
@TableName("activity_registration")
public class ActivityRegistration {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long activityId;

    private Long userId;

    /** REGISTERED 已报名 / CANCELLED 已取消 / CHECKED_IN 已签到 */
    private String status;

    /** 有效报名=1，结束=NULL（配合唯一索引防重复报名）；置空需 ALWAYS 策略写入 NULL */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer active;

    /** 签到时间 */
    private LocalDateTime signInTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 非持久化：活动标题 */
    @TableField(exist = false)
    private String activityTitle;

    /** 非持久化：报名人 */
    @TableField(exist = false)
    private String username;
}
