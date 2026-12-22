package com.imeic.book.entity;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * 用户实体：对应 users 表
 * 角色：READER 读者 / LIBRARIAN 图书管理员 / ADMIN 系统管理员 / FINANCE 财务
 */
public class User {

    private Long id;
    private String username;
    /** 活跃账号名（软删置 NULL），唯一索引 */
    private String usernameActive;
    /** 登录密码摘要：仅写入，接口响应不下发 */
    private String password;
    private String realName;
    private String role;
    private String phone;
    private String email;
    private String department;
    /** 状态：1 正常 / 0 禁用 */
    private Integer status;
    /** 逻辑删除：0 未删除 / 1 已删除 */
    private Integer deleted;
    /** 黑名单：0 正常 / 1 限制借阅 */
    private Integer blacklist;
    private String blacklistReason;
    private LocalDateTime blacklistTime;
    private LocalDateTime createTime;

    /** 非持久化：RBAC 角色编码集合 */
    private Set<String> roles;
    /** 非持久化：权限编码集合 */
    private Set<String> permissions;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getUsernameActive() {
        return usernameActive;
    }

    public void setUsernameActive(String usernameActive) {
        this.usernameActive = usernameActive;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public Integer getBlacklist() {
        return blacklist;
    }

    public void setBlacklist(Integer blacklist) {
        this.blacklist = blacklist;
    }

    public String getBlacklistReason() {
        return blacklistReason;
    }

    public void setBlacklistReason(String blacklistReason) {
        this.blacklistReason = blacklistReason;
    }

    public LocalDateTime getBlacklistTime() {
        return blacklistTime;
    }

    public void setBlacklistTime(LocalDateTime blacklistTime) {
        this.blacklistTime = blacklistTime;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public Set<String> getRoles() {
        return roles;
    }

    public void setRoles(Set<String> roles) {
        this.roles = roles;
    }

    public Set<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(Set<String> permissions) {
        this.permissions = permissions;
    }
}
