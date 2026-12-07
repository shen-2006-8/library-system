package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.common.BusinessException;
import com.imeic.library.dto.LoginRequest;
import com.imeic.library.dto.LoginResponse;
import com.imeic.library.dto.RegisterRequest;
import com.imeic.library.entity.SysUserRole;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.SysUserRoleMapper;
import com.imeic.library.mapper.UserMapper;
import com.imeic.library.security.JwtTokenProvider;
import com.imeic.library.service.AuthService;
import com.imeic.library.service.LogService;
import com.imeic.library.service.PermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final PermissionService permissionService;
    private final LogService logService;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final HttpServletRequest request;

    @Override
    public LoginResponse login(LoginRequest requestBody) {
        String ip = clientIp();
        String ua = request == null ? null : request.getHeader("User-Agent");
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(requestBody.getUsername(), requestBody.getPassword()));
        } catch (BadCredentialsException e) {
            logService.recordLogin(requestBody.getUsername(), false, "用户名或密码错误", ip, ua);
            throw new BusinessException(401, "用户名或密码错误");
        }

        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, requestBody.getUsername()));
        if (user == null || (user.getStatus() != null && user.getStatus() == 0)) {
            logService.recordLogin(requestBody.getUsername(), false, "账号已被禁用", ip, ua);
            throw new BusinessException(403, "账号已被禁用");
        }

        String token = tokenProvider.generateToken(authentication);
        Set<String> roles = permissionService.roleCodes(user.getId());
        Set<String> permissions = permissionService.permissionCodes(user.getId());
        logService.recordLogin(requestBody.getUsername(), true, "登录成功", ip, ua);

        return new LoginResponse(token, "Bearer", user.getId(), user.getUsername(),
                user.getRealName(), user.getRole(), roles, permissions, user.getDepartment());
    }

    @Override
    public User getCurrentUser(String username) {
        User user = permissionService.loadWithAuthorities(username);
        if (user == null) {
            throw new BusinessException(401, "用户不存在，请重新登录");
        }
        return user;
    }

    @Override
    public User register(RegisterRequest request) {
        String username = request.getUsername();
        // 按活跃账号名校验唯一；软删用户的 username_active 为 NULL，不占用用户名，可同名重注册
        Long count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsernameActive, username));
        if (count != null && count > 0) {
            throw new BusinessException(400, "用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        user.setUsernameActive(username);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setDepartment(request.getDepartment());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setRole("READER");
        user.setStatus(1);
        user.setDeleted(0);
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);

        // 同步 RBAC 用户-角色关联（默认读者）
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleCode("READER");
        userRole.setCreateTime(LocalDateTime.now());
        sysUserRoleMapper.insert(userRole);

        return user;
    }

    private String clientIp() {
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
