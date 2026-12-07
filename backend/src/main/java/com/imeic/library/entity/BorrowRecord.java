package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 借阅记录实体
 */
@Data
@TableName("borrow_record")
public class BorrowRecord {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Integer bookId;

    private LocalDate borrowDate;

    /** 应还日期 */
    private LocalDate dueDate;

    /** 实际归还日期，null 表示未归还 */
    private LocalDate returnDate;

    /** 状态：BORROWED 已借出 / RETURNED 已归还 / OVERDUE 逾期 / OVERDUE_RETURNED 逾期归还 */
    private String status;

    /** 未归还=1，已归还=NULL（配合唯一索引防重复借阅）；置空需 ALWAYS 策略写入 NULL */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer active;

    /** 已续借次数 */
    private Integer renewCount;

    /** 逾期费快照（元） */
    private BigDecimal overdueFee;

    /** 费用状态：UNPAID / PAID */
    private String feeStatus;

    /** 非持久化：联表书名 */
    @TableField(exist = false)
    private String bookName;

    /** 非持久化：联表借阅人 */
    @TableField(exist = false)
    private String username;

    private LocalDateTime createTime;
}
