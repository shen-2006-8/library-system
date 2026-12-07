-- ============================================================
-- 阶段1：users 表落地逻辑删除字段 deleted（幂等，可重复执行）
-- 库：webdb
-- 说明：
--   - deleted=0 未删除，deleted=1 已删除；MyBatis-Plus 全局已配置
--     logic-delete-field=deleted，实体加 @TableLogic 后查询/统计自动排除。
--   - 唯一键 uk_username 不含 deleted：软删同名账号后无法用同名重新注册，
--     属已知限制（见阶段1 报告风险清单），如需放开可后续改为联合唯一索引。
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < stage1_users_logic_delete.sql
-- ============================================================

SET NAMES utf8mb4;

-- 若 deleted 列不存在则添加（存在则跳过，避免重复执行报错）
SET @col_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'users'
    AND COLUMN_NAME = 'deleted'
);

SET @ddl := IF(@col_exists = 0,
  'ALTER TABLE `users` ADD COLUMN `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT ''逻辑删除：0未删除 1已删除'' AFTER `status`',
  'SELECT 1');

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 存量数据兜底：确保历史行 deleted=0
UPDATE `users` SET `deleted` = 0 WHERE `deleted` IS NULL;
