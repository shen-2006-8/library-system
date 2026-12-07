-- ============================================================
-- 阶段3：回滚脚本（默认注释，按需手动执行；不随迁移自动运行）
-- 库：webdb
-- 适用场景：阶段3 结构/数据异常，需退回阶段2 基线。
-- 警告：下列语句会删除阶段3 新增表与扩展列，并可能丢失活动报名、
--       咨询工单等数据；执行前请先做外部 mysqldump 备份。
--
-- 【外部备份（回滚前先做）】命令行执行：
--   mysqldump -uroot -p --default-character-set=utf8mb4 --single-transaction ^
--     --routines --triggers webdb > backup_webdb_stage3_rollback_YYYYMMDD.sql
--
-- 与 stage3_schema.sql 正向变更一一对应；下方每条 DROP 均已注释，核对后再放开。
-- ============================================================

SET NAMES utf8mb4;

-- ----------------------------
-- 1. 删除阶段3 新增表（含活动/咨询数据）
--    对应 schema 三、四、五、六节（先删子表再删主表）
-- ----------------------------
-- DROP TABLE IF EXISTS `inquiry_reply`;
-- DROP TABLE IF EXISTS `inquiry`;
-- DROP TABLE IF EXISTS `activity_registration`;
-- DROP TABLE IF EXISTS `activity`;

-- ----------------------------
-- 2. 回滚 bookinfo 分类列
--    对应 schema 一节；图书原始数据以 bookinfo_backup_stage3 快照为准
-- ----------------------------
-- ALTER TABLE `bookinfo` DROP COLUMN `category`;

-- ----------------------------
-- 3. 回滚 system_config 阶段3 增补项（可选）
--    对应 schema 二节
-- ----------------------------
-- DELETE FROM `system_config` WHERE `config_key` IN ('blacklist.auto.enabled');

-- ----------------------------
-- 回滚后核对（只读，无需放开 ALTER）
-- ----------------------------
-- SELECT COUNT(*) AS book_cnt FROM webdb.bookinfo;                 -- 应为 32
-- SHOW COLUMNS FROM webdb.bookinfo;                                -- 无 category
-- SHOW TABLES LIKE 'activity%';                                    -- 无活动表
-- SHOW TABLES LIKE 'inquiry%';                                     -- 无咨询表
