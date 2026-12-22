-- ============================================================
-- 三权分立改造：权限矩阵重建 + 审批制衡表 + 第二管理员
-- 幂等脚本，可重复执行；不删除业务数据
-- 权力划分：
--   ADMIN     平台与安全执行者（账号/角色/配置/日志/监控），不碰图书、借阅、财务
--   LIBRARIAN 业务与资源管理者（图书/借阅），只能"提议"费率与减免
--   FINANCE   资金与核算监督者（费用/对账/审批），不能改图书与借阅
--   READER    只读本人
-- ============================================================

USE webdb;

-- 1. 新增权限项 -------------------------------------------------
INSERT INTO sys_permission (permission_code, permission_name, permission_type, description)
SELECT 'fee:propose', '收费减免提议', 'BUTTON', '业务事实确认后发起减免/退款申请，需财务审批'
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'fee:propose');

INSERT INTO sys_permission (permission_code, permission_name, permission_type, description)
SELECT 'fee:approve', '费用审批', 'BUTTON', '审批减免/退款并登记缴费，不得修改业务事实'
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'fee:approve');

INSERT INTO sys_permission (permission_code, permission_name, permission_type, description)
SELECT 'config:propose', '参数变更提议', 'BUTTON', '提议调整借阅/费率/报表规则，由审批链执行'
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'config:propose');

INSERT INTO sys_permission (permission_code, permission_name, permission_type, description)
SELECT 'monitor:view', '平台监控', 'MENU', '系统运行与容量监控，不含业务明细'
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'monitor:view');

INSERT INTO sys_permission (permission_code, permission_name, permission_type, description)
SELECT 'role:approve', '权限复核', 'BUTTON', '复核另一管理员提交的授权变更，禁止自批'
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE permission_code = 'role:approve');

-- 2. 重建四角色权限矩阵 -----------------------------------------
DELETE FROM sys_role_permission WHERE role_code IN ('ADMIN', 'LIBRARIAN', 'FINANCE', 'READER');

-- ADMIN：平台与安全（明确不含 book:add/edit/delete、borrow:manage、finance:view、report:view）
INSERT INTO sys_role_permission (role_code, permission_code, create_time) VALUES
('ADMIN', 'book:view', NOW()),
('ADMIN', 'user:manage', NOW()),
('ADMIN', 'role:manage', NOW()),
('ADMIN', 'role:approve', NOW()),
('ADMIN', 'config:manage', NOW()),
('ADMIN', 'log:view', NOW()),
('ADMIN', 'monitor:view', NOW()),
('ADMIN', 'stats:view', NOW());

-- LIBRARIAN：业务与资源
INSERT INTO sys_role_permission (role_code, permission_code, create_time) VALUES
('LIBRARIAN', 'book:view', NOW()),
('LIBRARIAN', 'book:add', NOW()),
('LIBRARIAN', 'book:edit', NOW()),
('LIBRARIAN', 'book:delete', NOW()),
('LIBRARIAN', 'borrow:view-all', NOW()),
('LIBRARIAN', 'borrow:view-self', NOW()),
('LIBRARIAN', 'borrow:manage', NOW()),
('LIBRARIAN', 'stats:view', NOW()),
('LIBRARIAN', 'fee:propose', NOW()),
('LIBRARIAN', 'config:propose', NOW());

-- FINANCE：资金与核算
INSERT INTO sys_role_permission (role_code, permission_code, create_time) VALUES
('FINANCE', 'finance:view', NOW()),
('FINANCE', 'report:view', NOW()),
('FINANCE', 'fee:approve', NOW()),
('FINANCE', 'borrow:view-all', NOW()),
('FINANCE', 'borrow:view-self', NOW()),
('FINANCE', 'config:propose', NOW());

-- READER：只读本人
INSERT INTO sys_role_permission (role_code, permission_code, create_time) VALUES
('READER', 'book:view', NOW()),
('READER', 'borrow:view-self', NOW());

-- 3. 审批表（相互制衡的载体） -----------------------------------
CREATE TABLE IF NOT EXISTS sys_approval (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    biz_type       VARCHAR(32)  NOT NULL COMMENT 'PRIVILEGE/FEE_WAIVER/CONFIG_RULE/CONFIG_FEE',
    biz_key        VARCHAR(128) DEFAULT NULL COMMENT '业务键：角色码/参数键/借阅记录号',
    title          VARCHAR(255) NOT NULL COMMENT '事项标题',
    payload        TEXT         COMMENT '执行载荷 JSON',
    reason         VARCHAR(255) DEFAULT NULL COMMENT '提议理由',
    proposer_id    BIGINT       NOT NULL COMMENT '提议人',
    proposer_name  VARCHAR(50)  DEFAULT NULL,
    proposer_role  VARCHAR(32)  DEFAULT NULL,
    approver_role  VARCHAR(32)  NOT NULL COMMENT '应审批角色（与提议人分离）',
    executor_role  VARCHAR(32)  DEFAULT NULL COMMENT 'SYSTEM 表示审批后自动执行',
    status         VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/EXECUTED/REJECTED/CANCELED',
    approver_id    BIGINT       DEFAULT NULL,
    approver_name  VARCHAR(50)  DEFAULT NULL,
    approve_remark VARCHAR(255) DEFAULT NULL,
    approve_time   DATETIME     DEFAULT NULL,
    executor_id    BIGINT       DEFAULT NULL,
    executor_name  VARCHAR(50)  DEFAULT NULL,
    execute_time   DATETIME     DEFAULT NULL,
    create_time    DATETIME     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_approval_status (status),
    KEY idx_approval_type (biz_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '事项审批单';

-- 4. 第二管理员（双人复核的必要条件） ---------------------------
INSERT INTO users (username, username_active, password, real_name, role, phone, email, department,
                   status, deleted, blacklist, create_time)
SELECT 'auditor', 'auditor', 'e10adc3949ba59abbe56e057f20f883e', '安全复核员', 'ADMIN',
       '13800000002', 'auditor@imeic.edu.cn', '信息中心', 1, 0, 0, NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'auditor');

INSERT INTO sys_user_role (user_id, role_code, create_time)
SELECT u.id, 'ADMIN', NOW()
FROM users u
WHERE u.username = 'auditor'
  AND NOT EXISTS (SELECT 1 FROM sys_user_role r WHERE r.user_id = u.id AND r.role_code = 'ADMIN');

-- 5. 第二财务（财务内部双人复核：一人提议/记账，另一人稽核） -------
INSERT INTO users (username, username_active, password, real_name, role, phone, email, department,
                   status, deleted, blacklist, create_time)
SELECT 'finance2', 'finance2', 'e10adc3949ba59abbe56e057f20f883e', '财务稽核', 'FINANCE',
       '13800000003', 'finance2@imeic.edu.cn', '财务处', 1, 0, 0, NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'finance2');

INSERT INTO sys_user_role (user_id, role_code, create_time)
SELECT u.id, 'FINANCE', NOW()
FROM users u
WHERE u.username = 'finance2'
  AND NOT EXISTS (SELECT 1 FROM sys_user_role r WHERE r.user_id = u.id AND r.role_code = 'FINANCE');
