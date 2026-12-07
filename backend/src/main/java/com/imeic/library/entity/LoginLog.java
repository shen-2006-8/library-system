package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录日志实体：对应 login_log 表
 */
@Data
@TableName("login_log")
public class LoginLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** 1成功 0失败 */
    private Integer success;

    /** 结果说明（密码错误/禁用/锁定等） */
    private String message;

    private String ip;

    private String userAgent;

    private LocalDateTime createTime;
}
