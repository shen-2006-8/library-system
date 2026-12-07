package com.imeic.library.common.aspect;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.common.annotation.OperationLog;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.UserMapper;
import com.imeic.library.service.LogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;

/**
 * 操作日志切面：拦截 @OperationLog 标注的接口，记录操作人、动作、对象、参数、IP 与结果。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private final LogService logService;
    private final UserMapper userMapper;

    @Around("@annotation(opLog)")
    public Object around(ProceedingJoinPoint pjp, OperationLog opLog) throws Throwable {
        HttpServletRequest request = currentRequest();
        String uri = request == null ? null : request.getRequestURI();
        String ip = request == null ? null : clientIp(request);
        String username = currentUsername();
        Long userId = currentUserId(username);
        String method = pjp.getSignature().getDeclaringType().getSimpleName() + "#"
                + pjp.getSignature().getName();
        String params = truncate(Arrays.toString(pjp.getArgs()), 2000);

        Object result;
        boolean success = true;
        String message = "成功";
        try {
            result = pjp.proceed();
            return result;
        } catch (Throwable t) {
            success = false;
            message = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
            throw t;
        } finally {
            try {
                logService.recordOperation(userId, username, opLog.action(), opLog.targetType(),
                        null, method, uri, params, success, message, ip);
            } catch (Exception e) {
                // 日志写入失败不影响主业务
                log.warn("操作日志写入失败: {}", e.getMessage());
            }
        }
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return auth.getName();
    }

    private Long currentUserId(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        return user == null ? null : user.getId();
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs == null ? null : attrs.getRequest();
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return null;
        }
        return text.length() <= max ? text : text.substring(0, max);
    }
}
