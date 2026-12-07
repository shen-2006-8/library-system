package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统权限实体：对应 sys_permission 表（菜单 MENU / 按钮 BUTTON）
 */
@Data
@TableName("sys_permission")
public class SysPermission {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 权限编码，如 book:add */
    private String permissionCode;

    /** 权限名称 */
    private String permissionName;

    /** MENU / BUTTON */
    private String permissionType;

    private String description;

    private LocalDateTime createTime;
}
