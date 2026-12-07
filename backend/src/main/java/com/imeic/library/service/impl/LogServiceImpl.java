package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.LoginLog;
import com.imeic.library.entity.OperationLog;
import com.imeic.library.mapper.LoginLogMapper;
import com.imeic.library.mapper.OperationLogMapper;
import com.imeic.library.service.LogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 日志服务实现：写入落库 + 条件分页检索
 */
@Service
@RequiredArgsConstructor
public class LogServiceImpl implements LogService {

    private final OperationLogMapper operationLogMapper;
    private final LoginLogMapper loginLogMapper;

    @Override
    public void recordOperation(Long userId, String username, String action, String targetType,
                                String targetId, String method, String uri, String params,
                                boolean success, String message, String ip) {
        OperationLog log = new OperationLog();
        log.setUserId(userId);
        log.setUsername(username);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setMethod(method);
        log.setRequestUri(uri);
        log.setParams(truncate(params, 2000));
        log.setResultStatus(success ? 1 : 0);
        log.setMessage(truncate(message, 255));
        log.setIp(ip);
        log.setCreateTime(LocalDateTime.now());
        operationLogMapper.insert(log);
    }

    @Override
    public void recordLogin(String username, boolean success, String message, String ip, String userAgent) {
        LoginLog log = new LoginLog();
        log.setUsername(username);
        log.setSuccess(success ? 1 : 0);
        log.setMessage(truncate(message, 255));
        log.setIp(ip);
        log.setUserAgent(truncate(userAgent, 255));
        log.setCreateTime(LocalDateTime.now());
        loginLogMapper.insert(log);
    }

    @Override
    public PageResult<OperationLog> pageOperation(Integer current, Integer size, String username,
                                                 String action, Integer success) {
        Page<OperationLog> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(username)) {
            wrapper.like(OperationLog::getUsername, username);
        }
        if (StringUtils.hasText(action)) {
            wrapper.eq(OperationLog::getAction, action);
        }
        if (success != null) {
            wrapper.eq(OperationLog::getResultStatus, success);
        }
        wrapper.orderByDesc(OperationLog::getId);
        IPage<OperationLog> result = operationLogMapper.selectPage(page, wrapper);
        return PageResult.of(result);
    }

    @Override
    public PageResult<LoginLog> pageLogin(Integer current, Integer size, String username, Integer success) {
        Page<LoginLog> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<LoginLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(username)) {
            wrapper.like(LoginLog::getUsername, username);
        }
        if (success != null) {
            wrapper.eq(LoginLog::getSuccess, success);
        }
        wrapper.orderByDesc(LoginLog::getId);
        IPage<LoginLog> result = loginLogMapper.selectPage(page, wrapper);
        return PageResult.of(result);
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return null;
        }
        return text.length() <= max ? text : text.substring(0, max);
    }
}
