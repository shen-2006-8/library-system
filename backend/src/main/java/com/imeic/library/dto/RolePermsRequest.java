package com.imeic.library.dto;

import lombok.Data;

import java.util.List;

/**
 * 角色授权保存请求体
 */
@Data
public class RolePermsRequest {

    /** 待授予的权限码集合 */
    private List<String> permissionCodes;
}
