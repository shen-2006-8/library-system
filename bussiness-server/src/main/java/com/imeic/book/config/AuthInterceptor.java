package com.imeic.book.config;

import com.imeic.book.common.Result;
import com.imeic.book.common.SessionKeys;
import com.imeic.book.entity.User;
import com.imeic.book.service.PermissionService;
import com.alibaba.fastjson.JSON;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

/**
 * 登录拦截器：基于 HttpSession 的 SSM 原生鉴权（不使用 JWT / Spring Security）。
 * 每次请求按 RBAC 现网数据刷新权限快照，保证"权限收回立即生效"。
 */
public class AuthInterceptor implements HandlerInterceptor {

    private final PermissionService permissionService;

    public AuthInterceptor(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 放行 CORS 预检请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        HttpSession session = request.getSession(false);
        User currentUser = session == null ? null : (User) session.getAttribute(SessionKeys.CURRENT_USER);
        if (currentUser == null) {
            writeUnauthorized(response);
            return false;
        }
        // 权限快照按库内最新配置刷新：角色/权限被收回后无需等会话过期
        permissionService.fillAuthorities(currentUser);
        session.setAttribute(SessionKeys.CURRENT_USER, currentUser);
        return true;
    }

    private void writeUnauthorized(HttpServletResponse response) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        Result<Void> body = Result.fail(401, "未登录或登录已过期，请重新登录");
        try (PrintWriter writer = response.getWriter()) {
            writer.write(JSON.toJSONString(body));
            writer.flush();
        }
    }
}
