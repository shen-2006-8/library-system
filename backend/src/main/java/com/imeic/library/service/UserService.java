package com.imeic.library.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.User;

import java.util.Map;

public interface UserService {
    PageResult<User> pageList(Integer current, Integer size, String keyword);
    void updateStatus(Long id, Integer status);
    void updateRole(Long id, String role);
    void delete(Long id);
    Map<String, Object> roleDistribution();
}
