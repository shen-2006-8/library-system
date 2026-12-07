-- ============================================================
-- 阶段4：角色权限扩展 + 统计报表 + 系统管理补齐 —— 表结构迁移（幂等，可重复执行）
-- 库：webdb　新表/新列一律 InnoDB + utf8mb4
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < stage4_schema.sql
-- 说明：
--   1. 本脚本只做结构变更、权限/配置种子与演示数据回填，不改写既有借阅流水。
--   2. 所有 INSERT 均带唯一键 ON DUPLICATE KEY UPDATE，重复执行不产生重复授权。
--   3. 回滚语句见 stage4_rollback.sql；授权/角色数据备份见 stage4_backup.sql。
--   4. 不引入 Redis/MQ/工作流引擎；预约仍基于书目，不引入馆藏副本表。
-- ============================================================

SET NAMES utf8mb4;

-- ============================================================
-- 一、增补权限位（菜单 MENU / 按钮 BUTTON）
-- ============================================================
INSERT INTO `sys_permission` (`permission_code`, `permission_name`, `permission_type`, `description`) VALUES
  ('activity:manage', '活动管理',   'BUTTON', '活动发布/编辑/取消/签到'),
  ('inquiry:manage',  '咨询处理',   'BUTTON', '参考咨询工单接单/答复'),
  ('report:view',     '统计报表',   'MENU',   '查看借阅趋势/热门/利用率/采购建议等报表'),
  ('finance:view',    '财务对账',   'MENU',   '欠费与费用对账查看'),
  ('role:manage',     '权限配置',   'BUTTON', '角色-菜单-按钮授权配置'),
  ('backup:manage',   '数据备份',   'BUTTON', '触发手动数据备份')
ON DUPLICATE KEY UPDATE
  `permission_name` = VALUES(`permission_name`),
  `permission_type` = VALUES(`permission_type`),
  `description`    = VALUES(`description`);

-- ============================================================
-- 二、启用阶段1 预留的四个业务角色（采编/流通/阅览保持停用扩展位）
-- ============================================================
UPDATE `sys_role` SET `status` = 1 WHERE `role_code` IN
  ('PROMOTION', 'REFERENCE', 'FINANCE', 'LEADER');

-- ============================================================
-- 三、角色授权矩阵（幂等；ON DUPLICATE 不覆盖已有行）
-- ============================================================
-- 3.1 阅读推广专员：浏览图书 + 活动管理 + 报表查看
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`) VALUES
  ('PROMOTION', 'book:view'),
  ('PROMOTION', 'activity:manage'),
  ('PROMOTION', 'report:view')
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- 3.2 参考咨询馆员：浏览图书 + 咨询处理
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`) VALUES
  ('REFERENCE', 'book:view'),
  ('REFERENCE', 'inquiry:manage')
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- 3.3 财务：财务对账 + 报表查看
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`) VALUES
  ('FINANCE', 'finance:view'),
  ('FINANCE', 'report:view')
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- 3.4 馆领导：报表查看 + 既有统计图表
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`) VALUES
  ('LEADER', 'report:view'),
  ('LEADER', 'stats:view')
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- 3.5 图书管理员：追加活动管理、咨询处理（保留原有图书/借阅/统计权限）
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`) VALUES
  ('LIBRARIAN', 'activity:manage'),
  ('LIBRARIAN', 'inquiry:manage')
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- 3.6 系统管理员：补齐本轮新增的全部权限位（已有则跳过）
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`)
SELECT 'ADMIN', `permission_code` FROM `sys_permission`
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- ============================================================
-- 四、system_config 增补阶段4 配置（已存在则不覆盖取值）
-- ============================================================
INSERT INTO `system_config` (`config_key`, `config_value`, `config_name`, `config_group`, `remark`) VALUES
  ('backup.retention.count',   '10', '备份保留份数',     'SYSTEM', '自动/手动备份超出该份数后，清理最旧的本地备份文件'),
  ('backup.dir',               'backup', '备份目录（相对后端工作目录）', 'SYSTEM', 'mysqldump/SQL 导出文件存放目录'),
  ('purchase.low.stock',       '2',  '采购建议低库存阈值', 'REPORT', '库存小于等于该值且借阅次数达标时，列入采购建议'),
  ('purchase.min.borrow',      '3',  '采购建议最低借阅次数', 'REPORT', '统计周期内累计借阅次数达到该值才纳入采购建议'),
  ('backup.schedule.enabled',  'true', '自动备份定时开关', 'SYSTEM', 'true/false；开启后每日 02:30 自动备份，手动触发不受此开关影响')
ON DUPLICATE KEY UPDATE `config_name`=VALUES(`config_name`), `config_group`=VALUES(`config_group`), `remark`=VALUES(`remark`);

-- ============================================================
-- 五、bookinfo.category 演示数据回填（仅回填当前为空的存量图书）
--    分类口径：计算机/IT、思政政治、体育健康、心理教育、医学、创新创业、劳动教育
--    按 id 精确映射；重复执行不会覆盖已人工编辑的分类。
-- ============================================================
UPDATE `bookinfo` SET `category` = '计算机/IT' WHERE `category` IS NULL AND `id` IN
  (1,2,3,4,5,6,8,9,10,11,12,13,14,15,23,26,30,32);
UPDATE `bookinfo` SET `category` = '思政政治' WHERE `category` IS NULL AND `id` IN (17,18,19,20,21,22,27,28);
UPDATE `bookinfo` SET `category` = '体育健康' WHERE `category` IS NULL AND `id` IN (16,29);
UPDATE `bookinfo` SET `category` = '心理教育' WHERE `category` IS NULL AND `id` IN (25);
UPDATE `bookinfo` SET `category` = '医学'     WHERE `category` IS NULL AND `id` IN (31);
UPDATE `bookinfo` SET `category` = '创新创业' WHERE `category` IS NULL AND `id` IN (7);
UPDATE `bookinfo` SET `category` = '劳动教育' WHERE `category` IS NULL AND `id` IN (24);

-- ============================================================
-- 六、核对（只读）
-- ============================================================
-- SELECT role_code, COUNT(*) AS perm_cnt FROM sys_role_permission GROUP BY role_code ORDER BY role_code;
-- SELECT permission_code, permission_name, permission_type FROM sys_permission ORDER BY id;
-- SELECT category, COUNT(*) FROM bookinfo GROUP BY category;
