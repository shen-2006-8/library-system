-- =============================================================================
-- 图书管理系统（SSM 版）数据库初始化 / 校准脚本
-- 复用本机已有数据库 webdb（root / Shen2006@），不新建 book_sys。
-- 执行方式：mysql -uroot -p < webdb_seed.sql
-- 说明：
--   1. webdb 已包含 users / bookinfo / borrow_record / fee_record /
--      sys_role / sys_permission / sys_role_permission / sys_user_role /
--      system_config / operation_log / login_log 共 11 张表及历史数据。
--   2. 本脚本只做演示账号密码归一化与 RBAC 关联幂等补齐，不删历史业务数据。
--   3. 密码方案：MD5(明文)，与 SSM 骨架原有口径一致；演示账号初始密码 123456。
-- =============================================================================

USE webdb;

-- -----------------------------------------------------------------------------
-- 1. 演示账号密码归一化为 MD5(123456) = e10adc3949ba59abbe56e057f20f883e
--    （prior 工程遗留的 bcrypt 哈希在本 SSM 版不再使用）
-- -----------------------------------------------------------------------------
UPDATE users
SET password = 'e10adc3949ba59abbe56e057f20f883e'
WHERE username IN ('admin', 'librarian', 'finance', 'reader', 'wang', 'yang');

-- -----------------------------------------------------------------------------
-- 2. RBAC 用户-角色关联幂等补齐（uk_user_role 唯一索引兜底）
-- -----------------------------------------------------------------------------
INSERT INTO sys_user_role (user_id, role_code, create_time)
SELECT u.id, u.role, NOW()
FROM users u
WHERE u.deleted = 0
  AND NOT EXISTS (
        SELECT 1 FROM sys_user_role ur
        WHERE ur.user_id = u.id AND ur.role_code = u.role
      );

-- -----------------------------------------------------------------------------
-- 3. 角色与权限基准数据（已存在则跳过）
-- -----------------------------------------------------------------------------
INSERT INTO sys_role (role_code, role_name, description, status)
SELECT * FROM (
    SELECT 'READER'    AS role_code, '读者'       AS role_name, '浏览图书、借阅、查看本人借阅与费用' AS description, 1 AS status UNION ALL
    SELECT 'LIBRARIAN', '图书管理员', '图书维护、全部借阅记录、统计查看', 1 UNION ALL
    SELECT 'ADMIN',     '系统管理员', '全部权限，含用户管理与系统配置', 1 UNION ALL
    SELECT 'FINANCE',   '财务',       '费用对账与缴费登记', 1
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM sys_role r WHERE r.role_code = seed.role_code);

-- -----------------------------------------------------------------------------
-- 4. 关键系统参数（已存在则保留原值，不覆盖人工调整）
-- -----------------------------------------------------------------------------
INSERT INTO system_config (config_key, config_value, config_name, config_group, remark)
SELECT * FROM (
    SELECT 'borrow.days'          AS config_key, '30'  AS config_value, '借阅天数'         AS config_name, 'BORROW' AS config_group, '单次借阅可借天数，默认 30 天' AS remark UNION ALL
    SELECT 'borrow.limit.reader',  '5',  '读者可借册数上限',   'BORROW', '普通读者在借册数上限' UNION ALL
    SELECT 'borrow.limit.staff',   '10', '员工可借册数上限',   'BORROW', '馆员/管理员在借册数上限' UNION ALL
    SELECT 'borrow.max.days',       '30', '最大借阅天数',       'BORROW', '读者自选借期不得超过该上限' UNION ALL
    SELECT 'renew.times',           '1',  '可续借次数',         'BORROW', '每册可续借次数' UNION ALL
    SELECT 'overdue.fee.per.day',   '0.1','逾期费(元/天/册)',   'FEE',     '每册每天逾期费用' UNION ALL
    SELECT 'overdue.fee.cap.multiple','1', '逾期费封顶倍数',     'FEE',     '逾期费封顶 = 倍数 × 图书定价' UNION ALL
    SELECT 'purchase.low.stock',     '2',  '采购建议低库存阈值', 'REPORT',  '库存小于等于该值且借阅次数达标时列入采购建议' UNION ALL
    SELECT 'purchase.min.borrow',    '3',  '采购建议最低借阅次数','REPORT', '统计周期内累计借阅次数达到该值才纳入采购建议' UNION ALL
    SELECT 'blacklist.unpaid.days',  '30', '欠费拉黑阈值(天)',   'SYSTEM',  '欠费超过该天数可触发拉黑（自动触发预留，本阶段以手动拉黑为主）' UNION ALL
    SELECT 'blacklist.auto.enabled', 'false','欠费自动拉黑开关',   'SYSTEM',  'true/false；开启后逾期扫描将把欠费超阈值的正常用户自动限制借阅'
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM system_config c WHERE c.config_key = seed.config_key);

-- -----------------------------------------------------------------------------
-- 5. 校验查询（执行后人工核对）
-- -----------------------------------------------------------------------------
-- SELECT id, username, real_name, role, status, blacklist FROM users WHERE deleted = 0;
-- SELECT role_code, role_name FROM sys_role ORDER BY id;
-- SELECT config_key, config_value, config_name FROM system_config ORDER BY config_group, id;
