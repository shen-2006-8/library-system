-- ============================================================
-- 阶段1：参数配置表 + 操作日志表 + 登录日志表
-- 库：webdb　新表一律 InnoDB + utf8mb4　可重复执行。
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < stage1_config_log.sql
-- ============================================================

SET NAMES utf8mb4;

-- ----------------------------
-- 1. 系统参数配置表（借阅规则等可配置项）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `system_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `config_key` VARCHAR(64) NOT NULL COMMENT '配置键',
  `config_value` VARCHAR(255) NOT NULL COMMENT '配置值（字符串，读取时按类型转换）',
  `config_name` VARCHAR(50) NOT NULL COMMENT '配置名称',
  `config_group` VARCHAR(32) NOT NULL DEFAULT 'BORROW' COMMENT '分组：BORROW 借阅 / FEE 费用 / SYSTEM 系统',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '说明',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统参数配置表';

-- ----------------------------
-- 2. 操作日志表（关键操作 AOP 留痕）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `operation_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT DEFAULT NULL COMMENT '操作人ID',
  `username` VARCHAR(50) DEFAULT NULL COMMENT '操作人账号',
  `action` VARCHAR(64) NOT NULL COMMENT '操作动作，如 book:add',
  `target_type` VARCHAR(32) DEFAULT NULL COMMENT '操作对象类型，如 Book/User',
  `target_id` VARCHAR(64) DEFAULT NULL COMMENT '操作对象ID',
  `method` VARCHAR(128) DEFAULT NULL COMMENT '请求方法类#方法',
  `request_uri` VARCHAR(255) DEFAULT NULL COMMENT '请求路径',
  `params` TEXT DEFAULT NULL COMMENT '请求参数/摘要（JSON）',
  `result_status` TINYINT NOT NULL DEFAULT 1 COMMENT '1成功 0失败',
  `message` VARCHAR(255) DEFAULT NULL COMMENT '结果说明',
  `ip` VARCHAR(64) DEFAULT NULL COMMENT '客户端IP',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_op_user` (`username`),
  KEY `idx_op_action` (`action`),
  KEY `idx_op_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- ----------------------------
-- 3. 登录日志表（成功/失败、锁定记录）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `login_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(50) NOT NULL COMMENT '登录账号',
  `success` TINYINT NOT NULL COMMENT '1成功 0失败',
  `message` VARCHAR(255) DEFAULT NULL COMMENT '结果说明（密码错误/禁用/锁定等）',
  `ip` VARCHAR(64) DEFAULT NULL COMMENT '客户端IP',
  `user_agent` VARCHAR(255) DEFAULT NULL COMMENT '浏览器标识',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_login_user` (`username`),
  KEY `idx_login_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录日志表';

-- ----------------------------
-- 4. 种子：默认借阅规则（阶段1 落库，阶段2 借还流程读取）
-- ----------------------------
INSERT INTO `system_config` (`config_key`, `config_value`, `config_name`, `config_group`, `remark`) VALUES
  ('borrow.days',              '30',  '借阅天数',         'BORROW', '单次借阅可借天数，默认 30 天'),
  ('borrow.max.days',          '30',  '最大借阅天数',     'BORROW', '读者自选借期不得超过该上限，默认 30 天'),
  ('borrow.limit.reader',      '5',   '读者可借册数上限', 'BORROW', '普通读者在借册数上限'),
  ('borrow.limit.staff',       '10',  '员工可借册数上限', 'BORROW', '员工（馆员/管理员）在借册数上限'),
  ('renew.times',              '1',   '可续借次数',       'BORROW', '每册可续借次数，默认 1 次'),
  ('reservation.limit',        '3',   '预约上限',         'BORROW', '同一读者可同时预约册数上限'),
  ('reservation.hold.days',    '3',   '到书保留天数',     'BORROW', '预约到书后保留天数，过期释放'),
  ('overdue.fee.per.day',      '0.1', '逾期费(元/天/册)', 'FEE',    '每册每天逾期费用'),
  ('overdue.fee.cap.multiple', '1',   '逾期费封顶倍数',   'FEE',    '逾期费封顶 = 倍数 × 图书定价，1 倍即封顶为定价')
ON DUPLICATE KEY UPDATE
  `config_name` = VALUES(`config_name`),
  `config_group` = VALUES(`config_group`),
  `remark` = VALUES(`remark`);
