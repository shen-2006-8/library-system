-- ============================================================
-- 阶段5：最终完善与数据导入 —— 表结构迁移（幂等，可重复执行）
-- 库：webdb　新列一律 InnoDB + utf8mb4
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < stage5_schema.sql
-- 说明：
--   1. 本脚本只做结构变更；演示账号与历史借阅数据由后端 DataInitializer 启动时灌入。
--   2. 所有 ALTER 先查 information_schema 判断列是否存在，重复执行不报错。
--   3. 回滚见 stage5_rollback.sql；变更前快照见 stage5_backup.sql。
--   4. 不引入 Redis/MQ/工作流引擎；CSV 用原生 Java 解析，不引复杂 Excel 依赖。
-- ============================================================

SET NAMES utf8mb4;

-- ============================================================
-- 一、users 增加部门字段
-- ============================================================
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='users' AND COLUMN_NAME='department');
SET @ddl := IF(@col=0,
  'ALTER TABLE `users` ADD COLUMN `department` VARCHAR(50) NULL COMMENT ''所属部门'' AFTER `email`',
  'SELECT 1');
PREPARE s FROM @ddl; EXECUTE s; DEALLOCATE PREPARE s;

-- ============================================================
-- 二、核对（只读）
-- ============================================================
-- SHOW COLUMNS FROM users;
-- SELECT id, username, role, department FROM users ORDER BY id;
