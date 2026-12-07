-- ============================================================
-- 阶段2：bookinfo 结构变更前备份（状态/馆藏定位字段新增前）
-- 库：webdb
-- 强烈建议：先做外部 mysqldump 备份，再执行本脚本做库内快照。
--
-- 【方式一：外部备份（推荐，可跨实例恢复）】命令行执行：
--   mysqldump -uroot -p --default-character-set=utf8mb4 \
--     --single-transaction --routines --triggers \
--     webdb bookinfo > backup_bookinfo_stage2_YYYYMMDD.sql
--
-- 【方式二：库内快照表（幂等，仅当快照不存在时复制一次）】
--   快照只记录变更前状态；变更完成后请勿用本表覆盖新数据。
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < stage2_bookinfo_backup.sql
-- ============================================================

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `bookinfo_backup_stage2` AS
SELECT * FROM `bookinfo` WHERE 1 = 0;

INSERT INTO `bookinfo_backup_stage2`
SELECT b.* FROM `bookinfo` b
WHERE NOT EXISTS (
  SELECT 1 FROM `bookinfo_backup_stage2` s WHERE s.id = b.id
);
