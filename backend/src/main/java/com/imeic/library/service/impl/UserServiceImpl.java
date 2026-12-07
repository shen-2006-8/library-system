package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.imeic.library.common.BusinessException;
import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.SysRole;
import com.imeic.library.entity.SysUserRole;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.SysRoleMapper;
import com.imeic.library.mapper.SysUserRoleMapper;
import com.imeic.library.mapper.UserMapper;
import com.imeic.library.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;

    @Override
    public PageResult<User> pageList(Integer current, Integer size, String keyword) {
        Page<User> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(User::getUsername, keyword).or().like(User::getRealName, keyword);
        }
        wrapper.orderByDesc(User::getId);
        // @TableLogic 已自动追加 deleted=0，此处无需重复条件
        IPage<User> result = userMapper.selectPage(page, wrapper);
        return PageResult.of(result);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setStatus(status == null ? 1 : status);
        userMapper.updateById(user);
    }

    @Override
    public void updateProfile(Long id, User profile) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (profile.getRealName() != null) {
            user.setRealName(profile.getRealName());
        }
        if (profile.getPhone() != null) {
            user.setPhone(profile.getPhone());
        }
        if (profile.getEmail() != null) {
            user.setEmail(profile.getEmail());
        }
        if (profile.getDepartment() != null) {
            user.setDepartment(profile.getDepartment());
        }
        userMapper.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRole(Long id, String role) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        SysRole sysRole = sysRoleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, role));
        if (sysRole == null || (sysRole.getStatus() != null && sysRole.getStatus() == 0)) {
            throw new BusinessException(400, "角色值不合法或未启用");
        }
        user.setRole(role);
        userMapper.updateById(user);

        // 重建 RBAC 用户-角色关联，保持 users.role 与 sys_user_role 一致
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(id);
        userRole.setRoleCode(role);
        userRole.setCreateTime(LocalDateTime.now());
        sysUserRoleMapper.insert(userRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            return;
        }
        // 先置空活跃账号名，释放唯一索引占用，支持同名重新注册；再逻辑删除
        user.setUsernameActive(null);
        userMapper.updateById(user);
        userMapper.deleteById(id);
    }

    @Override
    public Map<String, Object> roleDistribution() {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> rows = userMapper.selectMaps(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<User>()
                        .select("role, COUNT(*) AS count")
                        .eq("deleted", 0)
                        .groupBy("role"));
        for (Map<String, Object> row : rows) {
            result.put(String.valueOf(row.get("role")), row.get("count"));
        }
        return result;
    }

    @Override
    public void block(Long id, String reason) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setBlacklist(1);
        user.setBlacklistReason(StringUtils.hasText(reason) ? reason : "违规限制借阅");
        user.setBlacklistTime(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    public void unblock(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setBlacklist(0);
        user.setBlacklistReason(null);
        user.setBlacklistTime(null);
        userMapper.updateById(user);
    }
}
