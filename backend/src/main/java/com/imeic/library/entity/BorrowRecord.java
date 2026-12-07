package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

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

    /** 状态：BORROWED 已借出 / RETURNED 已归还 / OVERDUE 逾期 */
    private String status;

    private String bookName;

    private String username;

    private LocalDateTime createTime;
}
