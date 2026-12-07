-- ============================================================
-- bookinfo 字符集转换前备份（阶段1）
-- 库：webdb
-- 强烈建议：先做外部 mysqldump 备份，再执行本脚本做库内快照。
--
-- 【方式一：外部备份（推荐，可跨实例恢复）】在系统命令行执行：
--   mysqldump -uroot -p --default-character-set=utf8mb4 \
--     --single-transaction --routines --triggers \
--     webdb bookinfo > backup_bookinfo_YYYYMMDD.sql
--
-- 【方式二：库内快照表（幂等，仅当快照不存在时复制一次）】
--   注意：快照只记录转换前状态；转换完成后请勿用本表覆盖新数据。
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < bookinfo_backup.sql
-- ============================================================

SET NAMES utf8mb4;

-- 若快照表不存在，复制转换前全表结构与数据（已存在则跳过）
CREATE TABLE IF NOT EXISTS `bookinfo_backup_stage1` AS
SELECT * FROM `bookinfo` WHERE 1 = 0;

INSERT INTO `bookinfo_backup_stage1`
SELECT b.* FROM `bookinfo` b
WHERE NOT EXISTS (
  SELECT 1 FROM `bookinfo_backup_stage1` s WHERE s.id = b.id
);
