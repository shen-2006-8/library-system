-- =============================================================================
-- 图书管理系统（SSM 版）RBAC / 演示账号 / 系统配置 恢复脚本
-- 目标库：webdb（root / Shen2006@）；字符集 utf8mb4。幂等，可重复执行。
-- 密码口径 MD5(123456) = e10adc3949ba59abbe56e057f20f883e。
-- 仅保留当前 SSM 四角色：READER / LIBRARIAN / ADMIN / FINANCE；权限字典 14 项。
-- 执行顺序：先于图书 / 借阅 / 费用 / 日志数据恢复执行。
-- =============================================================================
USE webdb;
SET NAMES utf8mb4;

-- 1. 演示账号（6 个，初始密码 123456）
INSERT INTO users (id, username, username_active, password, real_name, role, phone, email, department, status, deleted, blacklist, blacklist_reason, blacklist_time, create_time)
SELECT t.* FROM (
  SELECT 1  AS id, 'admin'     AS username, 'admin'     AS username_active, 'e10adc3949ba59abbe56e057f20f883e' AS password, '系统管理员' AS real_name, 'ADMIN'     AS role, '13800000001' AS phone, 'admin@library.com'   AS email, '信息部' AS department, 1 AS status, 0 AS deleted, 0 AS blacklist, NULL AS blacklist_reason, NULL AS blacklist_time, NOW() AS create_time UNION ALL
  SELECT 2, 'librarian', 'librarian', 'e10adc3949ba59abbe56e057f20f883e', '图书管理员', 'LIBRARIAN', '13800000002', 'lib@library.com',   '流通部', 1, 0, 0, NULL, NULL, NOW() UNION ALL
  SELECT 3, 'reader',    'reader',    'e10adc3949ba59abbe56e057f20f883e', '普通读者',   'READER',    '13800000003', 'reader@library.com', '读者',   1, 0, 0, NULL, NULL, NOW() UNION ALL
  SELECT 9, 'finance',   'finance',   'e10adc3949ba59abbe56e057f20f883e', '财务人员',   'FINANCE',   '13800000006', 'finance@library.com','财务部', 1, 0, 0, NULL, NULL, NOW() UNION ALL
  SELECT 14,'wang',      'wang',      'e10adc3949ba59abbe56e057f20f883e', '王读者',     'READER',    '13800000014', 'wang@library.com',   '读者',   1, 0, 0, NULL, NULL, NOW() UNION ALL
  SELECT 15,'yang',      'yang',      'e10adc3949ba59abbe56e057f20f883e', '杨读者',     'READER',    '13800000015', 'yang@library.com',   '读者',   1, 0, 0, NULL, NULL, NOW()
) AS t
WHERE NOT EXISTS (SELECT 1 FROM users u WHERE u.username = t.username);

-- 2. 角色（4 个）
INSERT INTO sys_role (role_code, role_name, description, status)
SELECT * FROM (
  SELECT 'READER'    AS role_code, '读者'       AS role_name, '浏览图书、借阅、查看本人借阅与费用' AS description, 1 AS status UNION ALL
  SELECT 'LIBRARIAN', '图书管理员', '图书维护、全部借阅记录、统计查看', 1 UNION ALL
  SELECT 'ADMIN',     '系统管理员', '全部权限，含用户管理与系统配置', 1 UNION ALL
  SELECT 'FINANCE',   '财务',       '费用对账与缴费登记', 1
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM sys_role r WHERE r.role_code = seed.role_code);

-- 3. 权限字典（14 项）
INSERT INTO sys_permission (permission_code, permission_name, permission_type, description)
SELECT * FROM (
  SELECT 'book:view'         AS permission_code, '图书浏览'   AS permission_name, 'MENU'   AS permission_type, '浏览与检索图书'                 AS description UNION ALL
  SELECT 'book:add',        '新增图书',   'BUTTON', '新增图书' UNION ALL
  SELECT 'book:edit',       '编辑图书',   'BUTTON', '编辑图书' UNION ALL
  SELECT 'book:delete',      '删除图书',   'BUTTON', '删除图书' UNION ALL
  SELECT 'borrow:view-self', '本人借阅',   'MENU',   '查看本人借阅记录' UNION ALL
  SELECT 'borrow:view-all',  '全部借阅',   'MENU',   '查看全部借阅记录' UNION ALL
  SELECT 'borrow:manage',    '借阅管理',   'BUTTON', '借阅/归还管理操作' UNION ALL
  SELECT 'stats:view',       '统计图表',   'MENU',   '查看统计与报表' UNION ALL
  SELECT 'user:manage',      '用户管理',   'MENU',   '用户账号管理' UNION ALL
  SELECT 'config:manage',    '参数配置',   'BUTTON', '系统参数配置' UNION ALL
  SELECT 'log:view',         '日志检索',   'BUTTON', '操作/登录日志检索' UNION ALL
  SELECT 'report:view',      '统计报表',   'MENU',   '借阅趋势/热门/利用率/采购建议报表' UNION ALL
  SELECT 'finance:view',     '财务对账',   'MENU',   '欠费与费用对账查看' UNION ALL
  SELECT 'role:manage',      '权限配置',   'BUTTON', '角色-菜单-按钮授权配置'
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM sys_permission p WHERE p.permission_code = seed.permission_code);

-- 4. 用户-角色关联（uk_user_role 兜底）
INSERT INTO sys_user_role (user_id, role_code, create_time)
SELECT u.id, u.role, NOW()
FROM users u
WHERE u.deleted = 0
  AND NOT EXISTS (
        SELECT 1 FROM sys_user_role ur
        WHERE ur.user_id = u.id AND ur.role_code = u.role
      );

-- 5. 角色-权限关联（uk_role_perm 兜底）
INSERT INTO sys_role_permission (role_code, permission_code, create_time)
SELECT r.role_code, p.permission_code, NOW()
FROM (SELECT 'READER' AS role_code) r
CROSS JOIN (SELECT 'book:view' AS permission_code UNION ALL SELECT 'borrow:view-self') p
WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission rp WHERE rp.role_code = r.role_code AND rp.permission_code = p.permission_code);

INSERT INTO sys_role_permission (role_code, permission_code, create_time)
SELECT 'LIBRARIAN', x.permission_code, NOW()
FROM (
  SELECT 'book:view' AS permission_code UNION ALL SELECT 'book:add' UNION ALL SELECT 'book:edit' UNION ALL
  SELECT 'book:delete' UNION ALL SELECT 'borrow:view-all' UNION ALL SELECT 'borrow:manage' UNION ALL SELECT 'stats:view'
) x
WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission rp WHERE rp.role_code = 'LIBRARIAN' AND rp.permission_code = x.permission_code);

INSERT INTO sys_role_permission (role_code, permission_code, create_time)
SELECT 'FINANCE', 'finance:view', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission rp WHERE rp.role_code = 'FINANCE' AND rp.permission_code = 'finance:view');

INSERT INTO sys_role_permission (role_code, permission_code, create_time)
SELECT 'ADMIN', p.permission_code, NOW()
FROM sys_permission p
WHERE NOT EXISTS (SELECT 1 FROM sys_role_permission rp WHERE rp.role_code = 'ADMIN' AND rp.permission_code = p.permission_code);

-- 6. 系统参数配置（11 项；已存在保留原值）
INSERT INTO system_config (config_key, config_value, config_name, config_group, remark)
SELECT * FROM (
  SELECT 'borrow.days'             AS config_key, '30'    AS config_value, '借阅天数'           AS config_name, 'BORROW'  AS config_group, '单次借阅可借天数，默认 30 天' AS remark UNION ALL
  SELECT 'borrow.limit.reader',   '5',  '读者可借册数上限',   'BORROW', '普通读者在借册数上限' UNION ALL
  SELECT 'borrow.limit.staff',    '10', '员工可借册数上限',   'BORROW', '馆员/管理员在借册数上限' UNION ALL
  SELECT 'borrow.max.days',       '30', '最大借阅天数',       'BORROW', '读者自选借期不得超过该上限' UNION ALL
  SELECT 'renew.times',           '1',  '可续借次数',         'BORROW', '每册可续借次数' UNION ALL
  SELECT 'overdue.fee.per.day',   '0.1','逾期费(元/天/册)',   'FEE',    '每册每天逾期费用' UNION ALL
  SELECT 'overdue.fee.cap.multiple','1', '逾期费封顶倍数',     'FEE',    '逾期费封顶 = 倍数 × 图书定价' UNION ALL
  SELECT 'purchase.low.stock',    '2',  '采购建议低库存阈值', 'REPORT', '库存小于等于该值且借阅次数达标时列入采购建议' UNION ALL
  SELECT 'purchase.min.borrow',   '3',  '采购建议最低借阅次数','REPORT', '统计周期内累计借阅次数达到该值才纳入采购建议' UNION ALL
  SELECT 'blacklist.unpaid.days', '30', '欠费拉黑阈值(天)',   'SYSTEM', '欠费超过该天数可触发拉黑（自动触发预留，本阶段以手动拉黑为主）' UNION ALL
  SELECT 'blacklist.auto.enabled','false','欠费自动拉黑开关',   'SYSTEM', 'true/false；开启后逾期扫描将把欠费超阈值的正常用户自动限制借阅'
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM system_config c WHERE c.config_key = seed.config_key);
