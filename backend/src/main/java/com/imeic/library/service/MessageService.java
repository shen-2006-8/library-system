package com.imeic.library.service;

import com.imeic.library.entity.Message;

import java.util.List;

/**
 * 站内信服务：通知落库与已读管理；按业务键幂等，避免重复下发。
 */
public interface MessageService {

    /**
     * 幂等发送站内信；同一用户 + 类型 + 业务键已存在则跳过。
     *
     * @param bizKey 业务去重键（如 borrow:123:overdue），可为空（空则不去重）
     */
    void notify(Long userId, String type, String title, String content, String bizKey);

    /** 我的站内信 */
    List<Message> listMine(Long userId);

    /** 全部站内信（管理员/馆员） */
    List<Message> listAll();

    /** 标记已读（仅本人） */
    void markRead(Long id, Long userId);

    /** 未读数 */
    long unreadCount(Long userId);
}
