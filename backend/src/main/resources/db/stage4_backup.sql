-- ============================================================
-- 阶段4：结构/授权变更前备份
-- 库：webdb
-- 强烈建议：先做外部 mysqldump 备份，再执行本脚本做库内快照。
-- 阶段4 不新建业务流水表；本快照保护 RBAC 角色/权限/授权关系，
-- 以及 bookinfo.category 回填前的分类状态。
--
-- 【方式一：外部备份（推荐，可跨实例恢复）】命令行执行：
--   mysqldump -uroot -p --default-character-set=utf8mb4 ^
--     --single-transaction --routines --triggers ^
--     webdb sys_role sys_permission sys_role_permission bookinfo ^
--     > backup_rbac_bookinfo_stage4_YYYYMMDD.sql
--
-- 【方式二：库内快照表（幂等，仅当快照不存在时复制一次）】
--   快照只记录变更前状态；变更完成后请勿用本表覆盖新数据。
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < stage4_backup.sql
-- ============================================================

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `sys_role_backup_stage4` AS SELECT * FROM `sys_role` WHERE 1 = 0;
INSERT INTO `sys_role_backup_stage4`
SELECT r.* FROM `sys_role` r
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_backup_stage4` s WHERE s.id = r.id);

CREATE TABLE IF NOT EXISTS `sys_permission_backup_stage4` AS SELECT * FROM `sys_permission` WHERE 1 = 0;
INSERT INTO `sys_permission_backup_stage4`
SELECT p.* FROM `sys_permission` p
WHERE NOT EXISTS (SELECT 1 FROM `sys_permission_backup_stage4` s WHERE s.id = p.id);

CREATE TABLE IF NOT EXISTS `sys_role_permission_backup_stage4` AS SELECT * FROM `sys_role_permission` WHERE 1 = 0;
INSERT INTO `sys_role_permission_backup_stage4`
SELECT rp.* FROM `sys_role_permission` rp
WHERE NOT EXISTS (SELECT 1 FROM `sys_role_permission_backup_stage4` s WHERE s.id = rp.id);

CREATE TABLE IF NOT EXISTS `bookinfo_cat_backup_stage4` AS
SELECT id, bookname, category FROM `bookinfo` WHERE 1 = 0;
INSERT INTO `bookinfo_cat_backup_stage4`
SELECT b.id, b.bookname, b.category FROM `bookinfo` b
WHERE NOT EXISTS (SELECT 1 FROM `bookinfo_cat_backup_stage4` s WHERE s.id = b.id);
