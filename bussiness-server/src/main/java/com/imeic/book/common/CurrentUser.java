package com.imeic.book.common;

import com.imeic.book.entity.User;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * 会话当前用户读取工具
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static User get(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            throw new BusinessException(401, "未登录或登录已过期，请重新登录");
        }
        User user = (User) session.getAttribute(SessionKeys.CURRENT_USER);
        if (user == null) {
            throw new BusinessException(401, "未登录或登录已过期，请重新登录");
        }
        return user;
    }

    public static String clientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
