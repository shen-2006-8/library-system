package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 图书预约记录（基于书目预约，不引入馆藏副本表）
 */
@Data
@TableName("reservation")
public class Reservation {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Integer bookId;

    /** PENDING 待借 / NOTIFIED 到书已通知 / CANCELLED 已取消 / EXPIRED 超时释放 / DONE 已取走 */
    private String status;

    /** 排队序号（按创建顺序） */
    private Integer queueNo;

    /** 有效预约=1，结束=NULL（配合唯一索引防重复预约）；置空需 ALWAYS 策略写入 NULL */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer active;

    /** 到书通知时间 */
    private LocalDateTime notifyTime;

    /** 到书保留截止日期 */
    private LocalDate holdDeadline;

    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 非持久化：联表书名 */
    @TableField(exist = false)
    private String bookName;

    /** 非持久化：联表预约人 */
    @TableField(exist = false)
    private String username;
}
