package com.imeic.book.dao;

import com.imeic.book.entity.SystemConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 系统参数 Mapper */
@Mapper
public interface SystemConfigMapper {

    List<SystemConfig> listAll();

    SystemConfig selectByKey(@Param("configKey") String configKey);

    void updateValue(@Param("configKey") String configKey, @Param("configValue") String configValue);
}
