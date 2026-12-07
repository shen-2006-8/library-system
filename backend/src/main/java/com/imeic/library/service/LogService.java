package com.imeic.library.service;

import com.imeic.library.dto.PageResult;
import com.imeic.library.entity.LoginLog;
import com.imeic.library.entity.OperationLog;

/**
 * 日志服务：操作日志 / 登录日志写入与检索
 */
public interface LogService {

    /** 记录关键操作 */
    void recordOperation(Long userId, String username, String action, String targetType,
                         String targetId, String method, String uri, String params,
                         boolean success, String message, String ip);

    /** 记录登录结果 */
    void recordLogin(String username, boolean success, String message, String ip, String userAgent);

    /** 操作日志分页检索 */
    PageResult<OperationLog> pageOperation(Integer current, Integer size, String username,
                                          String action, Integer success);

    /** 登录日志分页检索 */
    PageResult<LoginLog> pageLogin(Integer current, Integer size, String username, Integer success);
}
