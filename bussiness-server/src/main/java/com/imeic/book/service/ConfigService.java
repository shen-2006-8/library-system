package com.imeic.book.service;

import com.imeic.book.common.BusinessException;
import com.imeic.book.dao.SystemConfigMapper;
import com.imeic.book.entity.SystemConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * 系统参数配置服务：借阅规则、费用规则等运行期可调整项
 */
@Service
public class ConfigService {

    @Autowired
    private SystemConfigMapper configMapper;

    public List<SystemConfig> listAll() {
        return configMapper.listAll();
    }

    @Transactional
    public void update(String key, String value) {
        if (key == null || key.trim().isEmpty()) {
            throw new BusinessException(400, "参数键不能为空");
        }
        SystemConfig exist = configMapper.selectByKey(key);
        if (exist == null) {
            throw new BusinessException(404, "参数不存在：" + key);
        }
        configMapper.updateValue(key, value == null ? "" : value.trim());
    }

    public String get(String key, String def) {
        SystemConfig config = configMapper.selectByKey(key);
        return config == null || config.getConfigValue() == null ? def : config.getConfigValue();
    }

    public int getInt(String key, int def) {
        String raw = get(key, null);
        if (raw == null || raw.trim().isEmpty()) {
            return def;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public BigDecimal getDecimal(String key, BigDecimal def) {
        String raw = get(key, null);
        if (raw == null || raw.trim().isEmpty()) {
            return def;
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
