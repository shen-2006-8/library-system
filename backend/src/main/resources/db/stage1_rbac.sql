-- ============================================================
-- 阶段1：RBAC 角色权限框架（兼容现有 READER/LIBRARIAN/ADMIN）
-- 库：webdb　字符集：新表一律 InnoDB + utf8mb4
-- 特性：可重复执行（CREATE TABLE IF NOT EXISTS + 主键/唯一键
--       ON DUPLICATE KEY UPDATE 幂等种子），可反复跑不报错。
-- 说明：
--   1. 保留 users.role 冗余字段做兼容，不破坏现有登录与演示账号。
--   2. 新角色（采编员等）仅在 sys_role 建角色记录与预留权限位，
--      不在 sys_user_role 建真实账号、不挂空菜单。
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < stage1_rbac.sql
-- ============================================================

SET NAMES utf8mb4;

-- ----------------------------
-- 1. 角色表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `sys_role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `role_code` VARCHAR(32) NOT NULL COMMENT '角色编码',
  `role_name` VARCHAR(50) NOT NULL COMMENT '角色名称',
  `description` VARCHAR(255) DEFAULT NULL COMMENT '角色说明',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表';

-- ----------------------------
-- 2. 权限表（菜单 / 按钮）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `sys_permission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `permission_code` VARCHAR(64) NOT NULL COMMENT '权限编码，如 book:add',
  `permission_name` VARCHAR(50) NOT NULL COMMENT '权限名称',
  `permission_type` VARCHAR(16) NOT NULL DEFAULT 'MENU' COMMENT 'MENU 菜单 / BUTTON 按钮',
  `description` VARCHAR(255) DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_permission_code` (`permission_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统权限表';

-- ----------------------------
-- 3. 角色-权限关联表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `sys_role_permission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `role_code` VARCHAR(32) NOT NULL COMMENT '角色编码',
  `permission_code` VARCHAR(64) NOT NULL COMMENT '权限编码',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_perm` (`role_code`, `permission_code`),
  KEY `idx_perm` (`permission_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色-权限关联表';

-- ----------------------------
-- 4. 用户-角色关联表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `sys_user_role` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '用户ID（users.id）',
  `role_code` VARCHAR(32) NOT NULL COMMENT '角色编码',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`, `role_code`),
  KEY `idx_role` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-角色关联表';

-- ----------------------------
-- 5. 种子：角色（三内置 + 扩展位，扩展位暂不授权）
-- ----------------------------
INSERT INTO `sys_role` (`role_code`, `role_name`, `description`, `status`) VALUES
  ('READER',      '读者',       '普通读者：浏览图书、借阅、查看本人借阅', 1),
  ('LIBRARIAN',   '图书管理员', '图书维护、全部借阅记录、统计查看',       1),
  ('ADMIN',       '系统管理员', '全部权限，含用户管理与系统配置',         1),
  -- 以下为阶段1 预留扩展角色：只建记录，不建账号、不挂菜单
  ('ACQUISITION',     '采编员',       '图书采购与编目（预留）', 0),
  ('CIRCULATION',     '流通管理员',   '流通借阅管理（预留）',     0),
  ('READING_ROOM',    '阅览室管理员', '阅览室管理（预留）',       0),
  ('REFERENCE',       '参考咨询馆员', '参考咨询工单处理（预留）', 0),
  ('PROMOTION',       '阅读推广专员', '阅读推广活动（预留）',     0),
  ('FINANCE',         '财务',         '费用对账（预留）',         0),
  ('LEADER',          '馆领导',       '管理决策视图（预留）',     0)
ON DUPLICATE KEY UPDATE
  `role_name` = VALUES(`role_name`),
  `description` = VALUES(`description`);

-- ----------------------------
-- 6. 种子：权限位
-- ----------------------------
INSERT INTO `sys_permission` (`permission_code`, `permission_name`, `permission_type`, `description`) VALUES
  ('book:view',        '图书浏览',     'MENU',   '浏览与检索图书'),
  ('book:add',        '新增图书',     'BUTTON', '新增图书'),
  ('book:edit',       '编辑图书',     'BUTTON', '编辑图书'),
  ('book:delete',     '删除图书',     'BUTTON', '删除图书'),
  ('borrow:view-self','本人借阅',     'MENU',   '查看本人借阅记录'),
  ('borrow:view-all', '全部借阅',     'MENU',   '查看全部借阅记录'),
  ('borrow:manage',   '借阅管理',     'BUTTON', '借阅/归还管理操作'),
  ('stats:view',      '统计图表',     'MENU',   '查看统计与报表'),
  ('user:manage',     '用户管理',     'MENU',   '用户账号管理'),
  ('config:manage',   '参数配置',     'BUTTON', '系统参数配置'),
  ('log:view',        '日志检索',     'BUTTON', '操作/登录日志检索')
ON DUPLICATE KEY UPDATE
  `permission_name` = VALUES(`permission_name`),
  `permission_type` = VALUES(`permission_type`),
  `description` = VALUES(`description`);

-- ----------------------------
-- 7. 种子：内置角色授权
-- ----------------------------
-- 7.1 读者
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`) VALUES
  ('READER', 'book:view'),
  ('READER', 'borrow:view-self')
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- 7.2 图书管理员
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`) VALUES
  ('LIBRARIAN', 'book:view'),
  ('LIBRARIAN', 'book:add'),
  ('LIBRARIAN', 'book:edit'),
  ('LIBRARIAN', 'book:delete'),
  ('LIBRARIAN', 'borrow:view-all'),
  ('LIBRARIAN', 'borrow:manage'),
  ('LIBRARIAN', 'stats:view')
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- 7.3 系统管理员：授予全部权限位
INSERT INTO `sys_role_permission` (`role_code`, `permission_code`)
SELECT 'ADMIN', `permission_code` FROM `sys_permission`
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);

-- ----------------------------
-- 8. 兼容迁移：把现有 users.role 同步到 sys_user_role（幂等）
--    新注册读者在后端注册流程中同步写入本表。
-- ----------------------------
INSERT INTO `sys_user_role` (`user_id`, `role_code`)
SELECT `id`, `role` FROM `users`
WHERE `role` IN ('READER', 'LIBRARIAN', 'ADMIN')
ON DUPLICATE KEY UPDATE `role_code` = VALUES(`role_code`);
