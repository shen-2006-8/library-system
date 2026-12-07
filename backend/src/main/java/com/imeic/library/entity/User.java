package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * 用户实体：内置 READER / LIBRARIAN / ADMIN，RBAC 角色权限见 sys_user_role / sys_role_permission
 */
@Data
@TableName("users")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    @JsonIgnore
    private String password;

    private String realName;

    /** 角色：READER 读者 / LIBRARIAN 图书管理员 / ADMIN 系统管理员（冗余兼容字段） */
    private String role;

    private String phone;

    private String email;

    /** 状态：1 正常 / 0 禁用 */
    private Integer status;

    /** 逻辑删除：0 未删除 / 1 已删除 */
    @TableLogic
    @TableField("deleted")
    private Integer deleted;

    @TableField("create_time")
    private LocalDateTime createTime;

    /** 非持久化：角色编码集合（RBAC 加载，不下发密码） */
    @TableField(exist = false)
    private Set<String> roles;

    /** 非持久化：权限编码集合（RBAC 加载） */
    @TableField(exist = false)
    private Set<String> permissions;
}
