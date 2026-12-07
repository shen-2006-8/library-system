package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.dto.LoginRequest;
import com.imeic.library.dto.LoginResponse;
import com.imeic.library.entity.User;
import com.imeic.library.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 认证接口：登录、注册、当前用户信息（无需认证）
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @PostMapping("/register")
    public Result<User> register(@RequestParam String username,
                                 @RequestParam String password,
                                 @RequestParam(required = false) String realName) {
        return Result.ok(authService.register(username, password, realName));
    }

    @GetMapping("/me")
    public Result<Map<String, Object>> currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || "anonymousUser".equals(auth.getPrincipal())) {
            return Result.fail(401, "未登录");
        }
        String username = auth.getName();
        User user = authService.getCurrentUser(username);
        Map<String, Object> info = new HashMap<>();
        info.put("userId", user.getId());
        info.put("username", user.getUsername());
        info.put("realName", user.getRealName());
        info.put("role", user.getRole());
        info.put("roles", user.getRoles());
        info.put("permissions", user.getPermissions());
        info.put("phone", user.getPhone());
        info.put("email", user.getEmail());
        info.put("avatar", user.getUsername().substring(0, 1).toUpperCase());
        return Result.ok(info);
    }
}
