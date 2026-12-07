-- ============================================================
-- bookinfo 字符集转换回滚（阶段1）
-- 库：webdb
-- 适用场景：转换后出现乱码/数据异常，需恢复到转换前状态。
--
-- 【方式一：从外部 mysqldump 备份恢复（最可靠）】命令行执行：
--   mysql -uroot -p --default-character-set=utf8mb4 webdb < backup_bookinfo_YYYYMMDD.sql
--
-- 【方式二：从库内快照表 bookinfo_backup_stage1 恢复】
--   先核对快照行数与内容，再按下列注释语句执行；会用快照覆盖当前表，
--   转换后新增/修改的数据会丢失，请谨慎。
--
--   TRUNCATE TABLE `bookinfo`;
--   INSERT INTO `bookinfo` SELECT * FROM `bookinfo_backup_stage1`;
--   ALTER TABLE `bookinfo` CONVERT TO CHARACTER SET gb2312 COLLATE gb2312_chinese_ci;
--
-- 回滚后务必重新核对：32 本书中文正常、库存与定价无缺失。
-- ============================================================

SET NAMES utf8mb4;

-- 快照核对（只读）：转换前快照行数 vs 当前表行数
-- SELECT (SELECT COUNT(*) FROM `bookinfo_backup_stage1`) AS backup_cnt,
--        (SELECT COUNT(*) FROM `bookinfo`)              AS current_cnt;
