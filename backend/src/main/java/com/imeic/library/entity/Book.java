package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 图书实体：对应现有 bookinfo 表
 */
@Data
@TableName("bookinfo")
public class Book {
    @TableId(type = IdType.AUTO)
    private Integer id;

    private String bookname;

    private String isbn;

    private String author;

    /** 图书分类：计算机/IT、文学小说、经济管理、历史地理、医药卫生、自然科学、教育体育、其他 */
    private String category;

    private BigDecimal price;

    private String publish;

    private String pic;

    private LocalDate date;

    /** 库存数量 */
    private Integer stock;

    /** 在馆状态：PENDING_PRICE 待定价 / AVAILABLE 在馆 / BORROWED_OUT 借出 / MAINTENANCE 维修 / OFF_SHELF 下架 */
    private String status;

    /** 楼层 */
    private String locationFloor;

    /** 书架 */
    private String locationShelf;

    /** 层位 */
    private String locationPosition;

    @TableField("create_time")
    private LocalDateTime createTime;
}
