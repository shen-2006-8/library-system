-- ============================================================
-- 阶段5：回滚脚本（默认注释，按需手动执行；不随迁移自动运行）
-- 库：webdb
-- 适用场景：阶段5 部门字段等结构变更异常，需退回阶段4 基线。
-- 警告：下列语句会删除 users.department 列；执行前请先做外部 mysqldump 备份。
-- 与 stage5_schema.sql 正向变更一一对应。
--
-- 【外部备份（回滚前先做）】
--   mysqldump -uroot -p --default-character-set=utf8mb4 --single-transaction ^
--     --routines --triggers webdb > backup_webdb_stage5_rollback_YYYYMMDD.sql
-- ============================================================

SET NAMES utf8mb4;

-- 1. 回滚 users.department（对应 schema 一节）
-- SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
--   WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='users' AND COLUMN_NAME='department');
-- SET @ddl := IF(@col=1, 'ALTER TABLE `users` DROP COLUMN `department`', 'SELECT 1');
-- PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- 2. 阶段5 初始化器灌入的演示账号/借阅数据不属于结构变更，如需清理：
--    演示账号：DELETE FROM sys_user_role WHERE role_code IN ('PROMOTION','REFERENCE','FINANCE','LEADER');
--              DELETE FROM users WHERE username IN ('promotion','reference','finance','leader');
--    演示借阅：DELETE FROM borrow_record WHERE create_time >= '<灌入时间>';（按实际时间确认）

-- 回滚后核对（只读）
-- SHOW COLUMNS FROM users;
