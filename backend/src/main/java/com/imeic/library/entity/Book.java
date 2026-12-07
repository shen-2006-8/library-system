package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 图书实体：对应现有 bookinfo 表，新增 stock（库存）与 create_time
 */
@Data
@TableName("bookinfo")
public class Book {
    @TableId(type = IdType.AUTO)
    private Integer id;

    private String bookname;

    private String isbn;

    private String author;

    private Double price;

    private String publish;

    private String pic;

    private LocalDate date;

    /** 库存数量 */
    private Integer stock;

    @TableField("create_time")
    private LocalDateTime createTime;
}
