package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志实体：对应 operation_log 表，关键操作 AOP 留痕
 */
@Data
@TableName("operation_log")
public class OperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String username;

    /** 操作动作，如 book:add */
    private String action;

    /** 操作对象类型，如 Book/User */
    private String targetType;

    /** 操作对象ID */
    private String targetId;

    /** 请求方法类#方法 */
    private String method;

    /** 请求路径 */
    private String requestUri;

    /** 请求参数/摘要（JSON） */
    private String params;

    /** 1成功 0失败 */
    private Integer resultStatus;

    private String message;

    private String ip;

    private LocalDateTime createTime;
}
