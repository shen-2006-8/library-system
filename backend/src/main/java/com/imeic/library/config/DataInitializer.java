package com.imeic.library.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.entity.User;
import com.imeic.library.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 演示账号初始化器：
 * 启动时确保三种角色的演示账号存在且密码为 123456（用 BCrypt 实时编码，避免依赖 SQL 中硬编码哈希）。
 * 可通过 app.init-demo-accounts=false 关闭。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.init-demo-accounts:true}")
    private boolean initDemoAccounts;
    // 注：开关可通过环境变量 APP_INIT_DEMO_ACCOUNTS 覆盖（application.yml 中 app.init-demo-accounts）

    private static final List<String[]> DEMO_ACCOUNTS = List.of(
            new String[]{"admin", "系统管理员", "ADMIN", "13800000001", "admin@library.com"},
            new String[]{"librarian", "图书管理员", "LIBRARIAN", "13800000002", "lib@library.com"},
            new String[]{"reader", "普通读者", "READER", "13800000003", "reader@library.com"}
    );

    @Override
    public void run(String... args) {
        if (!initDemoAccounts) {
            return;
        }
        for (String[] acc : DEMO_ACCOUNTS) {
            String username = acc[0];
            User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
            if (user == null) {
                User newUser = new User();
                newUser.setUsername(username);
                newUser.setUsernameActive(username);
                newUser.setPassword(passwordEncoder.encode("123456"));
                newUser.setRealName(acc[1]);
                newUser.setRole(acc[2]);
                newUser.setPhone(acc[3]);
                newUser.setEmail(acc[4]);
                newUser.setStatus(1);
                newUser.setCreateTime(LocalDateTime.now());
                userMapper.insert(newUser);
                log.info("已创建演示账号: {} ({})", username, acc[2]);
            } else if (!passwordEncoder.matches("123456", user.getPassword())
                    || user.getUsernameActive() == null) {
                // 密码哈希无效或与 SQL 预置不一致时重置为 123456；同时回填活跃账号名
                user.setPassword(passwordEncoder.encode("123456"));
                if (user.getUsernameActive() == null) {
                    user.setUsernameActive(username);
                }
                userMapper.updateById(user);
                log.info("已重置演示账号: {}", username);
            }
        }
    }
}
