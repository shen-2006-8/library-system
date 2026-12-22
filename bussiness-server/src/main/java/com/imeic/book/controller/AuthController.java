package com.imeic.book.controller;

import com.imeic.book.common.CurrentUser;
import com.imeic.book.common.Result;
import com.imeic.book.common.SessionKeys;
import com.imeic.book.entity.User;
import com.imeic.book.service.AuthService;
import com.imeic.book.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.Map;

/**
 * 认证接口：登录 / 注册 / 登出 / 当前用户 / 本人资料
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserService userService;

    @PostMapping("/login")
    public Result<User> login(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String username = body.get("username");
        String password = body.get("password");
        return Result.ok(authService.login(username, password, request));
    }

    @PostMapping("/register")
    public Result<User> register(@RequestBody User dto) {
        return Result.ok(authService.register(dto));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        authService.logout(request.getSession(false));
        return Result.ok();
    }

    @GetMapping("/me")
    public Result<User> me(HttpServletRequest request) {
        User current = CurrentUser.get(request);
        return Result.ok(authService.loadUser(current.getId()));
    }

    @PutMapping("/profile")
    public Result<User> profile(@RequestBody User dto, HttpServletRequest request) {
        User current = CurrentUser.get(request);
        userService.updateProfile(current.getId(), dto);
        User fresh = authService.loadUser(current.getId());
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.setAttribute(SessionKeys.CURRENT_USER, fresh);
        }
        return Result.ok(fresh);
    }
}
