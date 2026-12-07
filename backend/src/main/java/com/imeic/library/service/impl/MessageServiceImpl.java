package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.common.BusinessException;
import com.imeic.library.entity.Message;
import com.imeic.library.mapper.MessageMapper;
import com.imeic.library.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final MessageMapper messageMapper;

    @Override
    public void notify(Long userId, String type, String title, String content, String bizKey) {
        if (userId == null) {
            return;
        }
        if (StringUtils.hasText(bizKey)) {
            Long exists = messageMapper.selectCount(new LambdaQueryWrapper<Message>()
                    .eq(Message::getUserId, userId)
                    .eq(Message::getType, type)
                    .eq(Message::getBizKey, bizKey));
            if (exists != null && exists > 0) {
                return;
            }
        }
        Message message = new Message();
        message.setUserId(userId);
        message.setType(type);
        message.setTitle(title);
        message.setContent(content);
        message.setBizKey(bizKey);
        message.setReadFlag(0);
        message.setCreateTime(LocalDateTime.now());
        messageMapper.insert(message);
    }

    @Override
    public List<Message> listMine(Long userId) {
        return messageMapper.selectList(new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .orderByDesc(Message::getCreateTime));
    }

    @Override
    public List<Message> listAll() {
        return messageMapper.selectList(new LambdaQueryWrapper<Message>()
                .orderByDesc(Message::getCreateTime));
    }

    @Override
    public void markRead(Long id, Long userId) {
        Message message = messageMapper.selectById(id);
        if (message == null) {
            throw new BusinessException(404, "消息不存在");
        }
        if (userId != null && !message.getUserId().equals(userId)) {
            throw new BusinessException(403, "只能操作自己的消息");
        }
        message.setReadFlag(1);
        messageMapper.updateById(message);
    }

    @Override
    public long unreadCount(Long userId) {
        Long count = messageMapper.selectCount(new LambdaQueryWrapper<Message>()
                .eq(Message::getUserId, userId)
                .eq(Message::getReadFlag, 0));
        return count == null ? 0 : count;
    }
}
