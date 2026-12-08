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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final PasswordEncoder passwordEncoder;

    /** 管理员可分配的角色白名单：系统不允许把任何普通用户提拔为 ADMIN */
    private static final Set<String> ASSIGNABLE_ROLES = Set.of("READER", "FINANCE", "LIBRARIAN");

    @Override
    public PageResult<User> pageList(Integer current, Integer size, String keyword, String role) {
        Page<User> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(User::getUsername, kw).or().like(User::getRealName, kw));
        }
        if (StringUtils.hasText(role)) {
            wrapper.eq(User::getRole, role.trim());
        }
        wrapper.orderByDesc(User::getId);
        // @TableLogic 已自动追加 deleted=0，此处无需重复条件
        IPage<User> result = userMapper.selectPage(page, wrapper);
        return PageResult.of(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User create(User user) {
        String username = user == null ? null : user.getUsername();
        if (!StringUtils.hasText(username)) {
            throw new BusinessException(400, "账号不能为空");
        }
        if (!StringUtils.hasText(user.getPassword())) {
            throw new BusinessException(400, "密码不能为空");
        }
        String role = user.getRole();
        if ("ADMIN".equals(role)) {
            throw new BusinessException(403, "系统仅允许存在一个超级管理员，无法分配此角色");
        }
        if (!ASSIGNABLE_ROLES.contains(role)) {
            throw new BusinessException(400, "角色值不合法");
        }
        String usernameTrim = username.trim();
        Long dup = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsernameActive, usernameTrim));
        if (dup != null && dup > 0) {
            throw new BusinessException(400, "用户名已存在");
        }

        User entity = new User();
        entity.setUsername(usernameTrim);
        entity.setUsernameActive(usernameTrim);
        entity.setPassword(passwordEncoder.encode(user.getPassword().trim()));
        entity.setRealName(user.getRealName());
        entity.setDepartment(user.getDepartment());
        entity.setPhone(user.getPhone());
        entity.setEmail(user.getEmail());
        entity.setRole(role);
        entity.setStatus(1);
        entity.setDeleted(0);
        entity.setBlacklist(0);
        entity.setCreateTime(LocalDateTime.now());
        userMapper.insert(entity);

        bindRole(entity.getId(), role);
        return entity;
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        requireNotProtectedAdmin(user);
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
        requireNotProtectedAdmin(user);
        if ("ADMIN".equals(role)) {
            throw new BusinessException(403, "系统仅允许存在一个超级管理员，无法分配此角色");
        }
        if (!ASSIGNABLE_ROLES.contains(role)) {
            throw new BusinessException(400, "角色值不合法");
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
    public void resetPassword(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setPassword(passwordEncoder.encode("123456"));
        userMapper.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            return;
        }
        requireNotProtectedAdmin(user);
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
        requireNotProtectedAdmin(user);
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
        requireNotProtectedAdmin(user);
        user.setBlacklist(0);
        user.setBlacklistReason(null);
        user.setBlacklistTime(null);
        userMapper.updateById(user);
    }

    /** 系统唯一超级管理员受保护：不可禁用、拉黑、删除或变更角色。 */
    private void requireNotProtectedAdmin(User user) {
        if (user != null && "ADMIN".equals(user.getRole())) {
            throw new BusinessException(403, "系统管理员账号受保护，不可禁用、拉黑、删除或变更角色");
        }
    }

    /** 幂等绑定用户-角色关联。 */
    private void bindRole(Long userId, String roleCode) {
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(userId);
        userRole.setRoleCode(roleCode);
        userRole.setCreateTime(LocalDateTime.now());
        sysUserRoleMapper.insert(userRole);
    }
}
