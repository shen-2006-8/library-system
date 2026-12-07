package com.imeic.library.controller;

import com.imeic.library.common.Result;
import com.imeic.library.entity.Message;
import com.imeic.library.entity.User;
import com.imeic.library.service.AuthService;
import com.imeic.library.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 站内信接口：我的消息、已读标记；馆员/管理员查看全部。
 */
@RestController
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;
    private final AuthService authService;

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return authService.getCurrentUser(auth.getName());
    }

    /** 我的站内信 + 未读数 */
    @GetMapping("/messages/mine")
    public Result<Map<String, Object>> mine() {
        User user = currentUser();
        List<Message> records = messageService.listMine(user.getId());
        Map<String, Object> data = Map.of(
                "records", records,
                "unread", messageService.unreadCount(user.getId()));
        return Result.ok(data);
    }

    /** 全部站内信（馆员/管理员） */
    @GetMapping("/librarian/messages")
    public Result<List<Message>> listAll() {
        return Result.ok(messageService.listAll());
    }

    /** 标记已读（仅本人） */
    @PostMapping("/messages/{id}/read")
    public Result<Void> read(@PathVariable Long id) {
        messageService.markRead(id, currentUser().getId());
        return Result.ok();
    }
}
