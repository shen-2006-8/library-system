package com.imeic.book.common;

import com.imeic.book.entity.User;

/**
 * 角色 / 权限校验工具：服务层、控制器层统一抛 BusinessException(403)
 * 三权分立下，业务动作一律按权限码判定，不再按"是否管理员"放行。
 */
public final class RoleGuard {

    private RoleGuard() {
    }

    /** 当前用户必须命中给定角色之一 */
    public static void requireRole(User user, String... roles) {
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        for (String role : roles) {
            if (role.equals(user.getRole())) {
                return;
            }
        }
        throw new BusinessException(403, "无权执行该操作");
    }

    /** 是否持有指定权限码（会话内权限由登录/拦截器装载） */
    public static boolean hasPerm(User user, String permCode) {
        return user != null && user.getPermissions() != null && user.getPermissions().contains(permCode);
    }

    /** 必须持有指定权限码，否则 403 */
    public static void requirePerm(User user, String permCode, String message) {
        if (!hasPerm(user, permCode)) {
            throw new BusinessException(403, message == null ? "无权执行该操作" : message);
        }
    }

    /** 图书管理侧（含管理员平台账号，仅用于只读场景） */
    public static boolean isStaff(User user) {
        return user != null && ("ADMIN".equals(user.getRole()) || "LIBRARIAN".equals(user.getRole()));
    }

    /** 业务办理侧：只有图书管理员可以改动图书与借阅（管理员被排除） */
    public static boolean isLibrarian(User user) {
        return user != null && "LIBRARIAN".equals(user.getRole());
    }

    /** 财务侧：只有财务可以动账（管理员被排除） */
    public static boolean isFinance(User user) {
        return user != null && "FINANCE".equals(user.getRole());
    }
}
