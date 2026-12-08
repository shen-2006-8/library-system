-- ============================================================
-- 模块下线清理脚本：预约管理（reservation）/ 数据备份（backup）
-- 特性：幂等，可重复执行；删表/删配置前先把数据快照到 *_retire_backup 表。
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < module_retire_cleanup.sql
-- ============================================================

-- 1. 快照备份：预约表（表不存在则建空表；已存在的快照不被覆盖，按主键去重补录）
CREATE TABLE IF NOT EXISTS `reservation_retire_backup` AS SELECT * FROM `reservation` WHERE 1 = 0;
INSERT INTO `reservation_retire_backup`
SELECT r.* FROM `reservation` r
WHERE NOT EXISTS (SELECT 1 FROM `reservation_retire_backup` b WHERE b.id = r.id);

-- 2. 快照备份：备份权限定义及其角色-权限关联
CREATE TABLE IF NOT EXISTS `sys_perm_retire_backup` AS SELECT * FROM `sys_permission` WHERE 1 = 0;
INSERT INTO `sys_perm_retire_backup`
SELECT p.* FROM `sys_permission` p
WHERE p.permission_code = 'backup:manage'
  AND NOT EXISTS (SELECT 1 FROM `sys_perm_retire_backup` b WHERE b.id = p.id);

CREATE TABLE IF NOT EXISTS `sys_role_perm_retire_backup` AS SELECT * FROM `sys_role_permission` WHERE 1 = 0;
INSERT INTO `sys_role_perm_retire_backup`
SELECT rp.* FROM `sys_role_permission` rp
WHERE rp.permission_code = 'backup:manage'
  AND NOT EXISTS (SELECT 1 FROM `sys_role_perm_retire_backup` b WHERE b.id = rp.id);

-- 3. 清理预约 / 备份相关系统配置项
DELETE FROM `system_config`
WHERE config_key IN (
    'reservation.limit', 'reservation.hold.days',
    'backup.dir', 'backup.retention.count', 'backup.schedule.enabled'
);

-- 4. 清理“数据备份”权限及其角色授权（先删关联，再删权限定义）
DELETE FROM `sys_role_permission` WHERE permission_code = 'backup:manage';
DELETE FROM `sys_permission`      WHERE permission_code = 'backup:manage';

-- 5. 删除预约表（快照已留存于 reservation_retire_backup）
DROP TABLE IF EXISTS `reservation`;

-- ============================================================
-- 回滚示例（仅在需要恢复被下线模块时手工执行）：
--   INSERT INTO `sys_permission`      SELECT * FROM `sys_perm_retire_backup`;
--   INSERT INTO `sys_role_permission` SELECT * FROM `sys_role_perm_retire_backup`;
--   -- reservation 表结构需按历史 schema 重建后再从快照回插：
--   INSERT INTO `reservation` SELECT * FROM `reservation_retire_backup`;
-- ============================================================
