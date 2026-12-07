-- ============================================================
-- 阶段4：回滚脚本（默认注释，按需手动执行；不随迁移自动运行）
-- 库：webdb
-- 适用场景：阶段4 授权/配置/分类回填异常，需退回阶段3 基线。
-- 警告：下列语句会删除阶段4 新增权限位与授权关系，并可能清空分类回填；
--       执行前请先做外部 mysqldump 备份。
--
-- 【外部备份（回滚前先做）】命令行执行：
--   mysqldump -uroot -p --default-character-set=utf8mb4 --single-transaction ^
--     --routines --triggers webdb > backup_webdb_stage4_rollback_YYYYMMDD.sql
--
-- 与 stage4_schema.sql 正向变更一一对应；下方每条均已注释，核对后再放开。
-- ============================================================

SET NAMES utf8mb4;

-- ----------------------------
-- 1. 回滚阶段4 新增授权（先删关联，避免孤儿引用）
--    对应 schema 三节
-- ----------------------------
-- DELETE FROM `sys_role_permission` WHERE `permission_code` IN
--   ('activity:manage','inquiry:manage','report:view','finance:view','role:manage','backup:manage');

-- 2.2 撤回到 LIBRARIAN 追加的活动/咨询授权（如需保留阶段3 状态）
-- DELETE FROM `sys_role_permission` WHERE `role_code`='LIBRARIAN'
--   AND `permission_code` IN ('activity:manage','inquiry:manage');

-- ----------------------------
-- 2. 回滚阶段4 新增权限位
--    对应 schema 一节
-- ----------------------------
-- DELETE FROM `sys_permission` WHERE `permission_code` IN
--   ('activity:manage','inquiry:manage','report:view','finance:view','role:manage','backup:manage');

-- ----------------------------
-- 3. 停用四个业务角色（恢复阶段1 预留停用状态）
--    对应 schema 二节
-- ----------------------------
-- UPDATE `sys_role` SET `status` = 0 WHERE `role_code` IN
--   ('PROMOTION','REFERENCE','FINANCE','LEADER');

-- ----------------------------
-- 4. 回滚阶段4 增补配置项（可选）
--    对应 schema 四节
-- ----------------------------
-- DELETE FROM `system_config` WHERE `config_key` IN
--   ('backup.retention.count','backup.dir','purchase.low.stock','purchase.min.borrow');

-- ----------------------------
-- 5. 回滚 bookinfo.category 回填（以 bookinfo_cat_backup_stage4 快照为准）
--    对应 schema 五节；仅当快照中有历史分类时按快照恢复
-- ----------------------------
-- UPDATE `bookinfo` b JOIN `bookinfo_cat_backup_stage4` s ON b.id = s.id
--   SET b.category = s.category;

-- ----------------------------
-- 回滚后核对（只读，无需放开 ALTER）
-- ----------------------------
-- SELECT role_code, COUNT(*) FROM sys_role_permission GROUP BY role_code ORDER BY role_code;
-- SELECT COUNT(*) AS book_cnt FROM webdb.bookinfo;                 -- 应为 32
-- SHOW COLUMNS FROM webdb.bookinfo;                                -- category 列保留（阶段3 已加）
