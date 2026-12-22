package com.imeic.book.service;

import com.imeic.book.dao.LoginLogMapper;
import com.imeic.book.dao.OperationLogMapper;
import com.imeic.book.entity.LoginLog;
import com.imeic.book.entity.OperationLog;
import com.imeic.book.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作日志 / 登录日志服务
 */
@Service
public class LogService {

    @Autowired
    private OperationLogMapper operationLogMapper;

    @Autowired
    private LoginLogMapper loginLogMapper;

    public void recordOperation(User operator, String action, String targetType, String targetId,
                                String method, String uri, String params,
                                Integer resultStatus, String message, String ip) {
        OperationLog log = new OperationLog();
        if (operator != null) {
            log.setUserId(operator.getId());
            log.setUsername(operator.getUsername());
        }
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setMethod(method);
        log.setRequestUri(uri);
        log.setParams(params);
        log.setResultStatus(resultStatus);
        log.setMessage(message);
        log.setIp(ip);
        log.setCreateTime(LocalDateTime.now());
        operationLogMapper.insert(log);
    }

    public List<OperationLog> listOperations(String username, String action) {
        return operationLogMapper.selectList(username, action);
    }

    public void recordLogin(String username, boolean success, String message, HttpServletRequest request) {
        LoginLog log = new LoginLog();
        log.setUsername(username);
        log.setSuccess(success ? 1 : 0);
        log.setMessage(message);
        log.setIp(clientIp(request));
        log.setUserAgent(request == null ? null : request.getHeader("User-Agent"));
        log.setCreateTime(LocalDateTime.now());
        loginLogMapper.insert(log);
    }

    public List<LoginLog> listLogins(String username) {
        return loginLogMapper.selectList(username);
    }

    private String clientIp(HttpServletRequest request) {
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
