package com.imeic.library.service;

import com.imeic.library.entity.SystemConfig;

import java.util.List;

/**
 * 系统参数配置服务：读取借阅规则等可配置项
 */
public interface SystemConfigService {

    /** 取字符串配置，缺失返回默认值 */
    String getValue(String key, String defaultValue);

    /** 取整型配置 */
    int getInt(String key, int defaultValue);

    /** 取浮点配置 */
    double getDouble(String key, double defaultValue);

    /** 列出全部配置 */
    List<SystemConfig> listAll();

    /** 更新配置值（同步刷新缓存） */
    void updateValue(String key, String value);
}
