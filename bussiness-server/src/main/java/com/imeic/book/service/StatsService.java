package com.imeic.book.service;

import com.imeic.book.dao.BookMapper;
import com.imeic.book.dao.UserMapper;
import com.imeic.book.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 看板统计服务
 */
@Service
public class StatsService {

    @Autowired
    private BorrowService borrowService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private BookMapper bookMapper;

    public Map<String, Object> dashboard(User viewer) {
        Map<String, Object> stats = new HashMap<>(borrowService.statistics());
        stats.put("totalUsers", userMapper.countAll());
        stats.put("totalBooks", bookMapper.countAll());
        stats.put("roleDistribution", userMapper.roleDistribution());
        return stats;
    }
}
