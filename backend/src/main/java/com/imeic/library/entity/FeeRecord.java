package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 费用 / 欠费明细记录
 */
@Data
@TableName("fee_record")
public class FeeRecord {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long borrowRecordId;

    private Integer bookId;

    private String bookName;

    /** 应缴金额（元） */
    private BigDecimal amount;

    /** 逾期天数 */
    private Integer feeDays;

    /** UNPAID 未缴 / PAID 已缴 */
    private String status;

    private LocalDateTime payTime;

    private String remark;

    private LocalDateTime createTime;
}
