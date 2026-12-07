-- ============================================================
-- 阶段2：回滚脚本（默认注释，按需手动执行；不随迁移自动运行）
-- 库：webdb
-- 适用场景：阶段2 结构/数据异常，需退回阶段1 基线。
-- 警告：下列语句会删除阶段2 新增表与扩展列，并可能丢失阶段2 产生的
--       预约、费用、站内信数据；执行前请先做外部 mysqldump 备份。
--
-- 【外部备份（回滚前先做）】命令行执行：
--   mysqldump -uroot -p --default-character-set=utf8mb4 --single-transaction ^
--     --routines --triggers webdb > backup_webdb_stage2_rollback_YYYYMMDD.sql
--
-- 与 stage2_schema.sql 正向变更一一对应；下方每条 DROP 均已注释，核对后再放开。
-- ============================================================

SET NAMES utf8mb4;

-- ----------------------------
-- 1. 删除阶段2 新增表（含预约/费用/站内信数据）
--    对应 schema 二、三、四节
-- ----------------------------
-- DROP TABLE IF EXISTS `message`;
-- DROP TABLE IF EXISTS `fee_record`;
-- DROP TABLE IF EXISTS `reservation`;

-- ----------------------------
-- 2. 回滚 borrow_record 扩展列与唯一索引
--    对应 schema 一节（先 DROP 索引，再按新增逆序 DROP 列）
-- ----------------------------
-- ALTER TABLE `borrow_record` DROP INDEX `uk_user_book_active`;
-- ALTER TABLE `borrow_record` DROP COLUMN `fee_status`;
-- ALTER TABLE `borrow_record` DROP COLUMN `overdue_fee`;
-- ALTER TABLE `borrow_record` DROP COLUMN `renew_count`;
-- ALTER TABLE `borrow_record` DROP COLUMN `active`;

-- ----------------------------
-- 3. 回滚 users 黑名单列与唯一索引，恢复阶段1 的 uk_username
--    对应 schema 五节（先 DROP 新索引/新列，再恢复旧唯一索引）
-- ----------------------------
-- ALTER TABLE `users` DROP INDEX `uk_username_active`;
-- ALTER TABLE `users` DROP COLUMN `username_active`;
-- ALTER TABLE `users` DROP COLUMN `blacklist_time`;
-- ALTER TABLE `users` DROP COLUMN `blacklist_reason`;
-- ALTER TABLE `users` DROP COLUMN `blacklist`;
-- ALTER TABLE `users` ADD UNIQUE KEY `uk_username` (`username`);

-- ----------------------------
-- 4. 回滚 bookinfo 状态/馆藏定位列（按新增逆序 DROP）
--    对应 schema 六节；图书原始数据以 bookinfo_backup_stage2 快照为准
-- ----------------------------
-- ALTER TABLE `bookinfo` DROP COLUMN `location_position`;
-- ALTER TABLE `bookinfo` DROP COLUMN `location_shelf`;
-- ALTER TABLE `bookinfo` DROP COLUMN `location_floor`;
-- ALTER TABLE `bookinfo` DROP COLUMN `status`;
--
-- 如需用快照恢复图书数据（谨慎，会覆盖当前 bookinfo）：
--   TRUNCATE TABLE `bookinfo`;
--   INSERT INTO `bookinfo` SELECT * FROM `bookinfo_backup_stage2`;

-- ----------------------------
-- 5. 回滚 system_config 阶段2 增补项（可选）
--    对应 schema 七节
-- ----------------------------
-- DELETE FROM `system_config` WHERE `config_key` IN
--   ('blacklist.unpaid.days','notification.sms.enabled','notification.overdue.remind.days');

-- ----------------------------
-- 回滚后核对（只读，无需放开 ALTER）
-- ----------------------------
-- SELECT COUNT(*) AS book_cnt FROM webdb.bookinfo;                 -- 应为 32
-- SELECT COUNT(*) AS user_cnt FROM webdb.users WHERE deleted=0;   -- 应为 3
-- SHOW INDEX FROM webdb.users;                                     -- 恢复 uk_username、无 uk_username_active
-- SHOW COLUMNS FROM webdb.borrow_record;                           -- 无 active/renew_count/overdue_fee/fee_status
