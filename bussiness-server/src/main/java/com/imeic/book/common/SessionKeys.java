package com.imeic.book.common;

/**
 * HttpSession 属性键约定
 */
public final class SessionKeys {

    private SessionKeys() {
    }

    /** 当前登录用户实体（com.imeic.book.entity.User） */
    public static final String CURRENT_USER = "currentUser";
}
