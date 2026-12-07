-- ============================================================
-- 最终减法重构：清理废弃模块表、多余角色/权限，重建四角色授权矩阵
-- 库：webdb　字符集：utf8mb4　引擎：InnoDB
-- 特性：可重复执行（IF EXISTS / 先删关联再删主表 / 幂等授权插入），可反复跑不报错。
-- 保留角色：ADMIN（系统管理员）、LIBRARIAN（图书管理员）、FINANCE（财务人员）、READER（读者）
-- 废弃模块：读者活动(activity/activity_registration)、参考咨询(inquiry/inquiry_reply)、站内信(message)
--
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < final_cleanup.sql
--
-- 备份与回滚：
--   1. 执行本脚本前，先对 webdb 做一次整库备份（mysqldump），废弃表 DROP 后不可直接回滚；
--   2. 若需恢复被删角色/权限，从对应阶段备份表（sys_role_backup_stage4、
--      sys_permission_backup_stage4、sys_role_permission_backup_stage4）回插；
--   3. 被删业务表（activity/inquiry/message 等）如需找回，只能从整库备份恢复。
-- ============================================================

SET NAMES utf8mb4;

-- ----------------------------
-- 1. DROP 废弃业务表（活动 / 咨询 / 站内信）
-- ----------------------------
DROP TABLE IF EXISTS `activity_registration`;
DROP TABLE IF EXISTS `activity`;
DROP TABLE IF EXISTS `inquiry_reply`;
DROP TABLE IF EXISTS `inquiry`;
DROP TABLE IF EXISTS `message`;

-- ----------------------------
-- 2. 清理被删权限位及其角色关联
--    （activity:manage 随活动模块、inquiry:manage 随咨询模块删除）
-- ----------------------------
DELETE FROM `sys_role_permission`
WHERE `permission_code` IN ('activity:manage', 'inquiry:manage');

DELETE FROM `sys_permission`
WHERE `permission_code` IN ('activity:manage', 'inquiry:manage');

-- ----------------------------
-- 3. 清理被删角色及其用户-角色、角色-权限关联
--    删除：PROMOTION 推广专员、REFERENCE 咨询馆员、LEADER 馆领导，
--          ACQUISITION 采编、CIRCULATION 流通、READING_ROOM 阅览（预留位一并移除）
-- ----------------------------
DELETE FROM `sys_user_role`
WHERE `role_code` IN ('PROMOTION', 'REFERENCE', 'LEADER',
                      'ACQUISITION', 'CIRCULATION', 'READING_ROOM');

DELETE FROM `sys_role_permission`
WHERE `role_code` IN ('PROMOTION', 'REFERENCE', 'LEADER',
                      'ACQUISITION', 'CIRCULATION', 'READING_ROOM');

DELETE FROM `sys_role`
WHERE `role_code` IN ('PROMOTION', 'REFERENCE', 'LEADER',
                      'ACQUISITION', 'CIRCULATION', 'READING_ROOM');

-- ----------------------------
-- 4. 清理被删角色对应的演示账号与测试账号
--    （DataInitializer 重启后仅重建 admin/librarian/finance/reader 四账号）
-- ----------------------------
DELETE ur FROM `sys_user_role` ur
JOIN `users` u ON u.`id` = ur.`user_id`
WHERE u.`username` IN ('promotion', 'reference', 'leader', 'regtest01');

DELETE FROM `users`
WHERE `username` IN ('promotion', 'reference', 'leader', 'regtest01');

-- 清理用户已被删除后残留的孤儿用户-角色关联
DELETE ur FROM `sys_user_role` ur
LEFT JOIN `users` u ON u.`id` = ur.`user_id`
WHERE u.`id` IS NULL;

-- ----------------------------
-- 5. 清理通知相关系统配置（站内信/短信/催还间隔已随模块移除）
-- ----------------------------
DELETE FROM `system_config`
WHERE `config_key` IN ('notification.sms.enabled', 'notification.overdue.remind.days');

-- ----------------------------
-- 6. 重建四角色授权矩阵（幂等：先清保留角色旧关联，再按矩阵插入）
-- ----------------------------
-- 6.1 清空四个保留角色的旧授权，避免历史残留
DELETE FROM `sys_role_permission`
WHERE `role_code` IN ('ADMIN', 'LIBRARIAN', 'FINANCE', 'READER');

-- 6.2 ADMIN：授予当前全部保留权限位
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`)
SELECT 'ADMIN', `permission_code` FROM `sys_permission`
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- 6.3 LIBRARIAN：图书管理、借阅管理、费用明细、统计报表、参数设置（不含用户/权限/日志/备份）
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`) VALUES
  ('LIBRARIAN', 'book:view'),
  ('LIBRARIAN', 'book:add'),
  ('LIBRARIAN', 'book:edit'),
  ('LIBRARIAN', 'book:delete'),
  ('LIBRARIAN', 'borrow:view-all'),
  ('LIBRARIAN', 'borrow:manage'),
  ('LIBRARIAN', 'finance:view'),
  ('LIBRARIAN', 'report:view'),
  ('LIBRARIAN', 'stats:view'),
  ('LIBRARIAN', 'config:manage')
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- 6.4 FINANCE：费用明细、统计报表（财务对账相关）
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`) VALUES
  ('FINANCE', 'finance:view'),
  ('FINANCE', 'report:view')
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- 6.5 READER：图书检索、本人借阅、本人费用明细
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`) VALUES
  ('READER', 'book:view'),
  ('READER', 'borrow:view-self'),
  ('READER', 'finance:view')
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- ----------------------------
-- 7. 校验查询（执行后人工核对）
-- ----------------------------
-- SELECT role_code, role_name, status FROM sys_role ORDER BY role_code;
-- SELECT permission_code, permission_type FROM sys_permission ORDER BY permission_code;
-- SELECT role_code, permission_code FROM sys_role_permission ORDER BY role_code, permission_code;
-- SELECT username, role FROM users ORDER BY id;
