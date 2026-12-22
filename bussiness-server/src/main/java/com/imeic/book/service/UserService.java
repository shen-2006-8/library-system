package com.imeic.book.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.imeic.book.common.BusinessException;
import com.imeic.book.common.PageResult;
import com.imeic.book.common.PasswordUtil;
import com.imeic.book.dao.SysUserRoleMapper;
import com.imeic.book.dao.UserMapper;
import com.imeic.book.entity.SysUserRole;
import com.imeic.book.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 用户管理服务：账号维护、角色分配、禁用 / 拉黑 / 重置密码
 */
@Service
public class UserService {

    private static final Set<String> ROLES = new HashSet<>(Arrays.asList(
            "READER", "LIBRARIAN", "ADMIN", "FINANCE"));

    /** 非 READER 岗位变更的统一话术（前端据此转审批提案） */
    public static final String NON_READER_ROLE_MSG =
            "非READER岗位变更须走双人复核：请在「审批中心」提交授权变更，由另一名管理员批准";

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private SysUserRoleMapper userRoleMapper;

    public PageResult<User> pageList(int page, int size, String keyword, String role) {
        int safePage = page < 1 ? 1 : page;
        int safeSize = size < 1 ? 10 : Math.min(size, 100);
        PageHelper.startPage(safePage, safeSize);
        List<User> list = userMapper.selectList(keyword, role);
        PageInfo<User> info = new PageInfo<>(list);
        list.forEach(u -> u.setPassword(null));
        return PageResult.of(list, info.getTotal(), safePage, safeSize);
    }

    public List<Map<String, Object>> roleDistribution() {
        return userMapper.roleDistribution();
    }

    /** 供权限判定使用：读取账号当前角色 */
    public User getById(Long id) {
        return userMapper.selectById(id);
    }

    @Transactional
    public void create(User dto) {
        if (dto.getUsername() == null || dto.getUsername().trim().isEmpty()) {
            throw new BusinessException(400, "账号不能为空");
        }
        String username = dto.getUsername().trim();
        if (userMapper.countActiveByUsername(username) > 0) {
            throw new BusinessException(409, "账号已被占用");
        }
        if (dto.getRealName() == null || dto.getRealName().trim().isEmpty()) {
            throw new BusinessException(400, "姓名不能为空");
        }
        String role = dto.getRole() == null ? "READER" : dto.getRole();
        if (!ROLES.contains(role)) {
            throw new BusinessException(400, "非法角色：" + role);
        }
        if ("ADMIN".equals(role)) {
            throw new BusinessException(409, "管理员账号不通过此入口创建，须由另一名管理员复核授权");
        }
        String plain = dto.getPassword() == null || dto.getPassword().isEmpty() ? "123456" : dto.getPassword();
        if (plain.length() < 6) {
            throw new BusinessException(400, "密码长度不能少于 6 位");
        }

        User user = new User();
        user.setUsername(username);
        user.setUsernameActive(username);
        user.setPassword(PasswordUtil.md5(plain));
        user.setRealName(dto.getRealName().trim());
        user.setRole(role);
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setDepartment(dto.getDepartment());
        user.setStatus(1);
        user.setDeleted(0);
        user.setBlacklist(0);
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);

        replaceRoleRelations(user.getId(), role);
    }

    @Transactional
    public void update(User dto, OperatorGuard guard) {
        User exist = userMapper.selectById(dto.getId());
        if (exist == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (guard.self && exist.getId().equals(guard.operatorId)) {
            throw new BusinessException(400, "不能修改当前登录账号本身");
        }
        String role = dto.getRole() == null ? exist.getRole() : dto.getRole();
        if (!ROLES.contains(role)) {
            throw new BusinessException(400, "非法角色：" + role);
        }
        // 三权分立：岗位变更一律双人复核，只有"回到 READER"允许直接执行
        if (!role.equals(exist.getRole())) {
            if ("ADMIN".equals(exist.getRole())) {
                throw new BusinessException(403, "不能调整管理员账号的角色");
            }
            if (!"READER".equals(role)) {
                throw new BusinessException(409, NON_READER_ROLE_MSG);
            }
        }

        exist.setRealName(dto.getRealName() == null ? exist.getRealName() : dto.getRealName().trim());
        exist.setPhone(dto.getPhone());
        exist.setEmail(dto.getEmail());
        exist.setDepartment(dto.getDepartment());
        exist.setRole(role);
        exist.setStatus(dto.getStatus() == null ? exist.getStatus() : dto.getStatus());
        userMapper.update(exist);
        replaceRoleRelations(exist.getId(), role);
    }

    /**
     * 本人资料更新：不允许改角色 / 状态 / 账号
     */
    @Transactional
    public void updateProfile(Long userId, User dto) {
        User exist = userMapper.selectById(userId);
        if (exist == null) {
            throw new BusinessException(404, "用户不存在");
        }
        exist.setRealName(dto.getRealName() == null ? exist.getRealName() : dto.getRealName().trim());
        exist.setPhone(dto.getPhone());
        exist.setEmail(dto.getEmail());
        exist.setDepartment(dto.getDepartment());
        userMapper.updateProfile(exist);
    }

    /**
     * 管理员在用户管理页直接改角色：只允许"回到 READER"（降级不增权）。
     * 任何进入 LIBRARIAN / FINANCE / ADMIN 的岗位变更都返回 409，由前端转审批提案。
     */
    @Transactional
    public void changeRole(Long userId, String role) {
        User exist = userMapper.selectById(userId);
        if (exist == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!ROLES.contains(role)) {
            throw new BusinessException(400, "非法角色：" + role);
        }
        if (!"READER".equals(role)) {
            throw new BusinessException(409, NON_READER_ROLE_MSG);
        }
        updateRole(userId, role);
    }

    /**
     * 唯一写入角色的内部通道：只允许 ApprovalService 在 PRIVILEGE 审批执行时调用，
     * 不再暴露给控制器（避免绕过双人复核）。
     */
    @Transactional
    public void updateRole(Long userId, String role) {
        User exist = userMapper.selectById(userId);
        if (exist == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!ROLES.contains(role)) {
            throw new BusinessException(400, "非法角色：" + role);
        }
        exist.setRole(role);
        userMapper.update(exist);
        replaceRoleRelations(userId, role);
    }

    @Transactional
    public void resetPassword(Long userId, String plain) {
        User exist = userMapper.selectById(userId);
        if (exist == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (plain == null || plain.length() < 6) {
            throw new BusinessException(400, "新密码长度不能少于 6 位");
        }
        exist.setPassword(PasswordUtil.md5(plain));
        userMapper.updatePassword(exist);
    }

    @Transactional
    public void logicDelete(Long userId, Long operatorId) {
        User exist = userMapper.selectById(userId);
        if (exist == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (userId.equals(operatorId)) {
            throw new BusinessException(400, "不能删除当前登录账号本身");
        }
        userMapper.logicDelete(userId);
    }

    @Transactional
    public void block(Long userId, String reason) {
        User exist = userMapper.selectById(userId);
        if (exist == null) {
            throw new BusinessException(404, "用户不存在");
        }
        exist.setBlacklist(1);
        exist.setBlacklistReason(reason == null || reason.trim().isEmpty() ? "违反借阅规则" : reason.trim());
        exist.setBlacklistTime(LocalDateTime.now());
        userMapper.update(exist);
    }

    @Transactional
    public void unblock(Long userId) {
        User exist = userMapper.selectById(userId);
        if (exist == null) {
            throw new BusinessException(404, "用户不存在");
        }
        exist.setBlacklist(0);
        exist.setBlacklistReason(null);
        exist.setBlacklistTime(null);
        userMapper.update(exist);
    }

    private void replaceRoleRelations(Long userId, String role) {
        userRoleMapper.deleteByUser(userId);
        SysUserRole relation = new SysUserRole();
        relation.setUserId(userId);
        relation.setRoleCode(role);
        relation.setCreateTime(LocalDateTime.now());
        userRoleMapper.insert(relation);
    }

    /** 操作人上下文：用于阻止管理员自我变更 */
    public static class OperatorGuard {
        private final Long operatorId;
        private final boolean self;

        public OperatorGuard(Long operatorId, boolean self) {
            this.operatorId = operatorId;
            this.self = self;
        }

        public static OperatorGuard of(Long operatorId) {
            return new OperatorGuard(operatorId, true);
        }
    }
}
