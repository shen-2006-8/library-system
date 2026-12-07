-- ============================================================
-- 阶段5：结构变更前备份
-- 库：webdb
-- 建议先做外部 mysqldump 备份，再执行本脚本做库内快照。
-- 快照仅保护 users 表变更前状态；演示账号/借阅数据由初始化器灌入，不在此快照范围。
--
-- 【外部备份（推荐）】命令行：
--   mysqldump -uroot -p --default-character-set=utf8mb4 --single-transaction --routines --triggers ^
--     webdb users > backup_users_stage5_YYYYMMDD.sql
-- ============================================================

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `users_backup_stage5` AS SELECT * FROM `users` WHERE 1 = 0;
INSERT INTO `users_backup_stage5`
SELECT u.* FROM `users` u
WHERE NOT EXISTS (SELECT 1 FROM `users_backup_stage5` s WHERE s.id = u.id);
