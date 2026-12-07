-- ============================================================
-- 阶段2：图书与借阅闭环增强 —— 表结构迁移（幂等，可重复执行）
-- 库：webdb　新表/新列一律 InnoDB + utf8mb4
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < stage2_schema.sql
-- 说明：
--   1. 本脚本只做结构变更与种子数据，不改写既有 32 本书的业务数据。
--   2. 所有 ALTER 均先查 information_schema 判断列/索引是否存在，重复执行不报错。
--   3. 回滚语句见 stage2_rollback.sql；bookinfo 备份见 stage2_bookinfo_backup.sql。
-- ============================================================

SET NAMES utf8mb4;

-- ============================================================
-- 一、borrow_record 扩展：防重复借阅唯一标记 / 续借次数 / 逾期费 / 缴费状态
-- ============================================================

-- 1.1 active：未归还=1，已归还=NULL（MySQL 唯一索引对 NULL 不去重，允许多条已归还记录共存）
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='borrow_record' AND COLUMN_NAME='active');
SET @ddl := IF(@col=0,
  'ALTER TABLE `borrow_record` ADD COLUMN `active` INT NULL COMMENT ''未归还=1，已归还=NULL（配合唯一索引防重复借阅）'' AFTER `status`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 1.2 renew_count：已续借次数
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='borrow_record' AND COLUMN_NAME='renew_count');
SET @ddl := IF(@col=0,
  'ALTER TABLE `borrow_record` ADD COLUMN `renew_count` INT NOT NULL DEFAULT 0 COMMENT ''已续借次数'' AFTER `active`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 1.3 overdue_fee：本记录累计逾期费快照（元）
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='borrow_record' AND COLUMN_NAME='overdue_fee');
SET @ddl := IF(@col=0,
  'ALTER TABLE `borrow_record` ADD COLUMN `overdue_fee` DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT ''逾期费快照（元）'' AFTER `renew_count`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 1.4 fee_status：费用状态 UNPAID / PAID
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='borrow_record' AND COLUMN_NAME='fee_status');
SET @ddl := IF(@col=0,
  'ALTER TABLE `borrow_record` ADD COLUMN `fee_status` VARCHAR(16) NOT NULL DEFAULT ''UNPAID'' COMMENT ''费用状态：UNPAID/PAID'' AFTER `overdue_fee`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 1.5 存量回填：未归还记录 active=1；已归还保持 NULL
UPDATE `borrow_record` SET `active`=1 WHERE `active` IS NULL AND `status` IN ('BORROWED','OVERDUE');
UPDATE `borrow_record` SET `active`=NULL WHERE `status` IN ('RETURNED','OVERDUE_RETURNED');

-- 1.6 唯一索引：同一用户同一本书只允许一条未归还记录（active=1 唯一；NULL 不去重）
SET @idx := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='borrow_record' AND INDEX_NAME='uk_user_book_active');
SET @ddl := IF(@idx=0,
  'ALTER TABLE `borrow_record` ADD UNIQUE KEY `uk_user_book_active` (`user_id`,`book_id`,`active`)',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- ============================================================
-- 二、reservation 预约表（基于书目预约，不引入馆藏副本表）
-- ============================================================
CREATE TABLE IF NOT EXISTS `reservation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '预约人ID',
  `book_id` INT NOT NULL COMMENT '预约图书ID',
  `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING'
    COMMENT 'PENDING 待借 / NOTIFIED 到书已通知 / CANCELLED 已取消 / EXPIRED 超时释放 / DONE 已取走',
  `queue_no` INT NOT NULL DEFAULT 0 COMMENT '排队序号（按创建顺序）',
  `active` INT NULL COMMENT '有效预约=1，结束=NULL（配合唯一索引防重复预约）',
  `notify_time` DATETIME NULL COMMENT '到书通知时间',
  `hold_deadline` DATE NULL COMMENT '到书保留截止日期',
  `remark` VARCHAR(255) NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_resv_active` (`user_id`,`book_id`,`active`),
  KEY `idx_resv_book_status` (`book_id`,`status`),
  KEY `idx_resv_user_status` (`user_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书预约表';

-- ============================================================
-- 三、fee_record 缴费 / 欠费明细表
-- ============================================================
CREATE TABLE IF NOT EXISTS `fee_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '欠费用户ID',
  `borrow_record_id` BIGINT NOT NULL COMMENT '关联借阅记录ID',
  `book_id` INT NOT NULL,
  `book_name` VARCHAR(255) NULL,
  `amount` DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '应缴金额（元）',
  `fee_days` INT NOT NULL DEFAULT 0 COMMENT '逾期天数',
  `status` VARCHAR(16) NOT NULL DEFAULT 'UNPAID' COMMENT 'UNPAID 未缴 / PAID 已缴',
  `pay_time` DATETIME NULL COMMENT '缴费时间',
  `remark` VARCHAR(255) NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_fee_user_status` (`user_id`,`status`),
  KEY `idx_fee_record` (`borrow_record_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='费用明细表';

-- ============================================================
-- 四、message 站内信表（通知 Mock；短信仅适配层 + 开关，不落短信记录）
-- ============================================================
CREATE TABLE IF NOT EXISTS `message` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '接收人ID',
  `type` VARCHAR(32) NOT NULL COMMENT 'OVERDUE_REMIND 逾期提醒 / RESERVATION_NOTICE 到书通知 / FEE_NOTICE 欠费通知 / SYSTEM 系统',
  `title` VARCHAR(100) NOT NULL,
  `content` VARCHAR(500) NULL,
  `biz_key` VARCHAR(100) NULL COMMENT '业务去重键（幂等下发）',
  `read_flag` TINYINT NOT NULL DEFAULT 0 COMMENT '0 未读 / 1 已读',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_msg_user_read` (`user_id`,`read_flag`),
  KEY `idx_msg_biz` (`user_id`,`type`,`biz_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内信表';

-- 兼容已建表：若 biz_key 列缺失则幂等补上
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='message' AND COLUMN_NAME='biz_key');
SET @ddl := IF(@col=0,
  'ALTER TABLE `message` ADD COLUMN `biz_key` VARCHAR(100) NULL COMMENT ''业务去重键（幂等下发）'' AFTER `content`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- ============================================================
-- 五、users 扩展：黑名单 + 软删同名修复（username_active 唯一索引）
-- ============================================================

-- 5.1 黑名单标记
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='users' AND COLUMN_NAME='blacklist');
SET @ddl := IF(@col=0,
  'ALTER TABLE `users` ADD COLUMN `blacklist` TINYINT NOT NULL DEFAULT 0 COMMENT ''黑名单：0 正常 / 1 限制借阅'' AFTER `deleted`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='users' AND COLUMN_NAME='blacklist_reason');
SET @ddl := IF(@col=0,
  'ALTER TABLE `users` ADD COLUMN `blacklist_reason` VARCHAR(255) NULL COMMENT ''拉黑原因'' AFTER `blacklist`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='users' AND COLUMN_NAME='blacklist_time');
SET @ddl := IF(@col=0,
  'ALTER TABLE `users` ADD COLUMN `blacklist_time` DATETIME NULL COMMENT ''拉黑时间'' AFTER `blacklist_reason`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 5.2 username_active：未删=username，已删=NULL；唯一索引允许软删同名重注册
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='users' AND COLUMN_NAME='username_active');
SET @ddl := IF(@col=0,
  'ALTER TABLE `users` ADD COLUMN `username_active` VARCHAR(50) NULL COMMENT ''活跃账号名（软删置 NULL），唯一索引'' AFTER `username`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 5.3 存量回填：未删用户 username_active=username
UPDATE `users` SET `username_active`=`username` WHERE `deleted`=0 AND `username_active` IS NULL;
-- 已删用户置 NULL（若历史存在软删行）
UPDATE `users` SET `username_active`=NULL WHERE `deleted`=1;

-- 5.4 旧唯一索引 uk_username 让位于 uk_username_active
SET @old := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='users' AND INDEX_NAME='uk_username');
SET @ddl := IF(@old>0, 'ALTER TABLE `users` DROP INDEX `uk_username`', 'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @idx := (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='users' AND INDEX_NAME='uk_username_active');
SET @ddl := IF(@idx=0,
  'ALTER TABLE `users` ADD UNIQUE KEY `uk_username_active` (`username_active`)',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- ============================================================
-- 六、bookinfo 扩展：图书状态 + 馆藏定位（最小闭环，不做完整采编流程）
-- ============================================================

-- 6.1 图书状态：AVAILABLE 在馆 / BORROWED_OUT 借出 / RESERVED 预约中 / MAINTENANCE 维修 / OFF_SHELF 下架
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='bookinfo' AND COLUMN_NAME='status');
SET @ddl := IF(@col=0,
  'ALTER TABLE `bookinfo` ADD COLUMN `status` VARCHAR(16) NOT NULL DEFAULT ''AVAILABLE'' COMMENT ''在馆状态'' AFTER `stock`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='bookinfo' AND COLUMN_NAME='location_floor');
SET @ddl := IF(@col=0,
  'ALTER TABLE `bookinfo` ADD COLUMN `location_floor` VARCHAR(32) NULL COMMENT ''楼层'' AFTER `status`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='bookinfo' AND COLUMN_NAME='location_shelf');
SET @ddl := IF(@col=0,
  'ALTER TABLE `bookinfo` ADD COLUMN `location_shelf` VARCHAR(32) NULL COMMENT ''书架'' AFTER `location_floor`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='bookinfo' AND COLUMN_NAME='location_position');
SET @ddl := IF(@col=0,
  'ALTER TABLE `bookinfo` ADD COLUMN `location_position` VARCHAR(32) NULL COMMENT ''层位'' AFTER `location_shelf`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 6.2 存量状态回填：库存 0 记为借出，其余在馆
UPDATE `bookinfo` SET `status`='BORROWED_OUT' WHERE `stock`<=0;
UPDATE `bookinfo` SET `status`='AVAILABLE' WHERE `stock`>0 AND `status`='BORROWED_OUT';

-- ============================================================
-- 七、system_config 增补阶段2 规则配置（已存在则不覆盖）
-- ============================================================
INSERT INTO `system_config` (`config_key`, `config_value`, `config_name`, `config_group`, `remark`) VALUES
  ('blacklist.unpaid.days',        '30',  '欠费拉黑阈值(天)', 'SYSTEM', '欠费超过该天数可触发拉黑（自动触发预留，本阶段以手动拉黑为主）'),
  ('notification.sms.enabled',     'false','短信通知开关',     'SYSTEM', 'true/false；短信仅适配层，默认关闭，通知走站内信 Mock'),
  ('notification.overdue.remind.days','1','逾期催还间隔(天)','SYSTEM', '逾期后每隔 N 天催还一次（幂等，按记录去重）')
ON DUPLICATE KEY UPDATE `config_name`=VALUES(`config_name`), `config_group`=VALUES(`config_group`), `remark`=VALUES(`remark`);
