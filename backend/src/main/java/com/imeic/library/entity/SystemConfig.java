package com.imeic.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统参数配置实体：对应 system_config 表
 */
@Data
@TableName("system_config")
public class SystemConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 配置键 */
    private String configKey;

    /** 配置值（字符串，读取时按类型转换） */
    private String configValue;

    /** 配置名称 */
    private String configName;

    /** 分组：BORROW 借阅 / FEE 费用 / SYSTEM 系统 */
    private String configGroup;

    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
