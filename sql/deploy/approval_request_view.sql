-- approval_request：审批单的对外命名视图（物理数据仍在 sys_approval，避免双写）
-- 云 MySQL 导入 webdb_dump.sql 之后执行本文件即可
CREATE OR REPLACE VIEW approval_request AS
SELECT
  a.id,
  CASE a.biz_type
    WHEN 'FEE_WAIVER'  THEN 'FEE_EXEMPT'
    WHEN 'CONFIG_FEE'  THEN 'RATE_CHANGE'
    WHEN 'CONFIG_RULE' THEN 'CONFIG_CHANGE'
    ELSE 'PRIVILEGE'
  END AS type,
  a.payload,
  a.proposer_id,
  a.proposer_role,
  a.approver_id AS reviewer_id,
  a.executor_id,
  a.status,
  CASE WHEN a.status = 'REJECTED' THEN a.approve_remark ELSE NULL END AS fail_reason,
  a.create_time,
  COALESCE(a.execute_time, a.approve_time, a.create_time) AS update_time
FROM sys_approval a;
