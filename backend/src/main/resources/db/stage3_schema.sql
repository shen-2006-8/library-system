-- ============================================================
-- 阶段3：读者服务增强 —— 表结构迁移（幂等，可重复执行）
-- 库：webdb　新表/新列一律 InnoDB + utf8mb4
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < stage3_schema.sql
-- 说明：
--   1. 本脚本只做结构变更与种子数据，不改写既有 32 本书的业务数据。
--   2. 所有 ALTER 均先查 information_schema 判断列/索引是否存在，重复执行不报错。
--   3. 回滚语句见 stage3_rollback.sql；活动/咨询数据备份见 stage3_backup.sql。
--   4. 预约仍基于书目，不引入馆藏副本表；不引入 Redis/MQ/工作流引擎。
-- ============================================================

SET NAMES utf8mb4;

-- ============================================================
-- 一、bookinfo 扩展：图书分类（高级检索用，可空，不回填存量）
-- ============================================================
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='bookinfo' AND COLUMN_NAME='category');
SET @ddl := IF(@col=0,
  'ALTER TABLE `bookinfo` ADD COLUMN `category` VARCHAR(64) NULL COMMENT ''图书分类：计算机/思政政治/体育健康/心理教育/医学/其他'' AFTER `author`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- ============================================================
-- 二、system_config 增补阶段3 配置（已存在则不覆盖取值）
-- ============================================================
INSERT INTO `system_config` (`config_key`, `config_value`, `config_name`, `config_group`, `remark`) VALUES
  ('blacklist.auto.enabled', 'false', '欠费自动拉黑开关', 'SYSTEM', 'true/false；开启后逾期扫描将把欠费超阈值的正常用户自动限制借阅，可由管理员手动解除')
ON DUPLICATE KEY UPDATE `config_name`=VALUES(`config_name`), `config_group`=VALUES(`config_group`), `remark`=VALUES(`remark`);

-- ============================================================
-- 三、activity 读者活动表（讲座 / 展览）
-- ============================================================
CREATE TABLE IF NOT EXISTS `activity` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(120) NOT NULL COMMENT '活动标题',
  `type` VARCHAR(16) NOT NULL COMMENT 'LECTURE 讲座 / EXHIBITION 展览',
  `description` TEXT NULL COMMENT '活动简介',
  `location` VARCHAR(120) NULL COMMENT '活动地点',
  `start_time` DATETIME NULL COMMENT '开始时间',
  `end_time` DATETIME NULL COMMENT '结束时间',
  `capacity` INT NOT NULL DEFAULT 0 COMMENT '名额上限',
  `registered_count` INT NOT NULL DEFAULT 0 COMMENT '已报名数（冗余展示与并发扣减依据）',
  `status` VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED' COMMENT 'PUBLISHED 已发布 / CANCELLED 已取消 / FINISHED 已结束',
  `creator_id` BIGINT NULL COMMENT '发布人ID',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_activity_status` (`status`),
  KEY `idx_activity_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='读者活动表';

-- ============================================================
-- 四、activity_registration 活动报名记录表
--    active=1 有效报名，取消/签到后置 NULL；唯一索引防重复报名（NULL 不去重）
-- ============================================================
CREATE TABLE IF NOT EXISTS `activity_registration` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `activity_id` BIGINT NOT NULL COMMENT '活动ID',
  `user_id` BIGINT NOT NULL COMMENT '报名人ID',
  `status` VARCHAR(16) NOT NULL DEFAULT 'REGISTERED' COMMENT 'REGISTERED 已报名 / CANCELLED 已取消 / CHECKED_IN 已签到',
  `active` INT NULL COMMENT '有效报名=1，结束=NULL（配合唯一索引防重复报名）',
  `sign_in_time` DATETIME NULL COMMENT '签到时间',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reg_active` (`activity_id`,`user_id`,`active`),
  KEY `idx_reg_user` (`user_id`),
  KEY `idx_reg_activity` (`activity_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动报名记录表';

-- ============================================================
-- 五、inquiry 参考咨询工单表
-- ============================================================
CREATE TABLE IF NOT EXISTS `inquiry` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '提问人ID',
  `title` VARCHAR(120) NOT NULL COMMENT '咨询标题',
  `category` VARCHAR(32) NULL COMMENT '咨询分类：借阅/藏书/活动/其他',
  `content` TEXT NOT NULL COMMENT '问题内容',
  `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING 待接单 / ASSIGNED 处理中 / REPLIED 已答复 / CLOSED 已关闭',
  `handler_id` BIGINT NULL COMMENT '接单馆员ID',
  `reply_content` TEXT NULL COMMENT '最新答复内容',
  `knowledge` TINYINT NOT NULL DEFAULT 0 COMMENT '是否沉淀知识库：0 否 / 1 是',
  `reply_time` DATETIME NULL COMMENT '答复时间',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_inquiry_user` (`user_id`,`status`),
  KEY `idx_inquiry_handler` (`handler_id`),
  KEY `idx_inquiry_knowledge` (`knowledge`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='参考咨询工单表';

-- ============================================================
-- 六、inquiry_reply 咨询多轮回复记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS `inquiry_reply` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `inquiry_id` BIGINT NOT NULL COMMENT '工单ID',
  `sender_role` VARCHAR(16) NOT NULL COMMENT 'READER 读者 / LIBRARIAN 馆员',
  `sender_id` BIGINT NOT NULL COMMENT '发送人ID',
  `content` TEXT NOT NULL COMMENT '回复内容',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_reply_inquiry` (`inquiry_id`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='咨询回复记录表';
