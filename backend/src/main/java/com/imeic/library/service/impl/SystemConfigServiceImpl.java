package com.imeic.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.imeic.library.common.BusinessException;
import com.imeic.library.entity.SystemConfig;
import com.imeic.library.mapper.SystemConfigMapper;
import com.imeic.library.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 参数配置服务实现：本地内存缓存配置值，更新时同步失效；不引入缓存中间件。
 */
@Service
@RequiredArgsConstructor
public class SystemConfigServiceImpl implements SystemConfigService {

    private final SystemConfigMapper systemConfigMapper;
    private final ConcurrentHashMap<String, String> cache = new ConcurrentHashMap<>();

    @Override
    public String getValue(String key, String defaultValue) {
        String cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        SystemConfig config = systemConfigMapper.selectOne(
                new LambdaQueryWrapper<SystemConfig>().eq(SystemConfig::getConfigKey, key));
        String value = config == null ? defaultValue : config.getConfigValue();
        if (value != null) {
            cache.put(key, value);
        }
        return value;
    }

    @Override
    public int getInt(String key, int defaultValue) {
        String value = getValue(key, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    @Override
    public double getDouble(String key, double defaultValue) {
        String value = getValue(key, String.valueOf(defaultValue));
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    @Override
    public List<SystemConfig> listAll() {
        return systemConfigMapper.selectList(
                new LambdaQueryWrapper<SystemConfig>().orderByAsc(SystemConfig::getConfigGroup, SystemConfig::getId));
    }

    @Override
    public void updateValue(String key, String value) {
        if (!StringUtils.hasText(key)) {
            throw new BusinessException(400, "配置键不能为空");
        }
        SystemConfig config = systemConfigMapper.selectOne(
                new LambdaQueryWrapper<SystemConfig>().eq(SystemConfig::getConfigKey, key));
        if (config == null) {
            throw new BusinessException(404, "配置项不存在: " + key);
        }
        config.setConfigValue(value == null ? "" : value.trim());
        systemConfigMapper.updateById(config);
        cache.put(key, config.getConfigValue());
    }
}
