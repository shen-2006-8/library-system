package com.imeic.book.service;

import com.imeic.book.common.BusinessException;
import com.imeic.book.common.PasswordUtil;
import com.imeic.book.common.SessionKeys;
import com.imeic.book.dao.SysUserRoleMapper;
import com.imeic.book.dao.UserMapper;
import com.imeic.book.entity.SysUserRole;
import com.imeic.book.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.time.LocalDateTime;

/**
 * 认证服务：HttpSession 会话登录（不使用 JWT / Spring Security）
 */
@Service
public class AuthService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private SysUserRoleMapper userRoleMapper;

    @Autowired
    private PermissionService permissionService;

    @Autowired
    private LogService logService;

    /**
     * 账号密码登录，成功后把用户实体写入 HttpSession
     */
    public User login(String username, String password, HttpServletRequest request) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new BusinessException(400, "账号和密码不能为空");
        }
        User user = userMapper.selectByUsername(username.trim());
        if (user == null) {
            logService.recordLogin(username, false, "账号不存在", request);
            throw new BusinessException(401, "账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            logService.recordLogin(username, false, "账号已禁用", request);
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }
        if (!PasswordUtil.matches(password, user.getPassword())) {
            logService.recordLogin(username, false, "密码错误", request);
            throw new BusinessException(401, "账号或密码错误");
        }

        permissionService.fillAuthorities(user);
        user.setPassword(null);
        logService.recordLogin(username, true, "登录成功", request);

        HttpSession session = request.getSession(true);
        session.setAttribute(SessionKeys.CURRENT_USER, user);
        return user;
    }

    /**
     * 读者自助注册（默认 READER 角色）
     */
    @Transactional
    public User register(User dto) {
        if (dto == null || dto.getUsername() == null || dto.getUsername().trim().isEmpty()) {
            throw new BusinessException(400, "账号不能为空");
        }
        if (dto.getPassword() == null || dto.getPassword().length() < 6) {
            throw new BusinessException(400, "密码长度不能少于 6 位");
        }
        String username = dto.getUsername().trim();
        if (userMapper.countActiveByUsername(username) > 0) {
            throw new BusinessException(409, "账号已被占用");
        }

        User user = new User();
        user.setUsername(username);
        user.setUsernameActive(username);
        user.setPassword(PasswordUtil.md5(dto.getPassword()));
        user.setRealName(dto.getRealName() == null || dto.getRealName().trim().isEmpty() ? username : dto.getRealName().trim());
        user.setRole("READER");
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setDepartment(dto.getDepartment());
        user.setStatus(1);
        user.setDeleted(0);
        user.setBlacklist(0);
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);

        SysUserRole relation = new SysUserRole();
        relation.setUserId(user.getId());
        relation.setRoleCode("READER");
        relation.setCreateTime(LocalDateTime.now());
        userRoleMapper.insert(relation);

        permissionService.fillAuthorities(user);
        user.setPassword(null);
        return user;
    }

    /**
     * 会话内刷新当前用户（重载库内最新状态）
     */
    public User loadUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null || (user.getDeleted() != null && user.getDeleted() == 1)) {
            throw new BusinessException(401, "用户不存在或已注销");
        }
        permissionService.fillAuthorities(user);
        user.setPassword(null);
        return user;
    }

    public void logout(HttpSession session) {
        if (session != null) {
            session.removeAttribute(SessionKeys.CURRENT_USER);
            session.invalidate();
        }
    }
}
