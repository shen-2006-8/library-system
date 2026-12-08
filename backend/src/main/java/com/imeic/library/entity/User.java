package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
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

    /** 活跃账号名（软删置 NULL），唯一索引；与 username 一致，软删时置空以支持同名重注册 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String usernameActive;

    /** 登录密码哈希：仅接收写入，接口响应不下发 */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    private String realName;

    /** 角色：READER 读者 / LIBRARIAN 图书管理员 / ADMIN 系统管理员（冗余兼容字段） */
    private String role;

    private String phone;

    private String email;

    /** 所属部门 */
    private String department;

    /** 状态：1 正常 / 0 禁用 */
    private Integer status;

    /** 逻辑删除：0 未删除 / 1 已删除 */
    @TableLogic
    @TableField("deleted")
    private Integer deleted;

    /** 黑名单：0 正常 / 1 限制借阅 */
    private Integer blacklist;

    /** 拉黑原因 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String blacklistReason;

    /** 拉黑时间 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime blacklistTime;

    @TableField("create_time")
    private LocalDateTime createTime;

    /** 非持久化：角色编码集合（RBAC 加载，不下发密码） */
    @TableField(exist = false)
    private Set<String> roles;

    /** 非持久化：权限编码集合（RBAC 加载） */
    @TableField(exist = false)
    private Set<String> permissions;
}
