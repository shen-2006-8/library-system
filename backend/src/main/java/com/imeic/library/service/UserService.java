package com.imeic.library.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.User;

import java.util.Map;

public interface UserService {
    PageResult<User> pageList(Integer current, Integer size, String keyword);
    void updateStatus(Long id, Integer status);
    void updateRole(Long id, String role);
    /** 更新基本信息：姓名/电话/邮箱/部门 */
    void updateProfile(Long id, User profile);
    void delete(Long id);
    Map<String, Object> roleDistribution();

    /** 拉黑（限制借阅） */
    void block(Long id, String reason);

    /** 解除黑名单 */
    void unblock(Long id);
}
