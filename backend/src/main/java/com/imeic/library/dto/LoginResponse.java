package com.imeic.library.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Set;

@Data
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private String tokenType;
    private Long userId;
    private String username;
    private String realName;
    private String role;
    /** 角色编码集合（RBAC） */
    private Set<String> roles;
    /** 权限编码集合（RBAC） */
    private Set<String> permissions;
    /** 所属部门 */
    private String department;
}
