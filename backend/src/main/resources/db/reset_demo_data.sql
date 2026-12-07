-- ============================================================
-- 演示数据复位：清空借阅/费用/预约/日志演示数据，并回补在借占用库存
-- 库：webdb　可重复执行。重启后端后由 DataInitializer 重灌演示借阅。
-- 说明：
--   1. 先把当前仍在借（active=1）记录占用的库存回补 +1，避免清空后库存少计；
--   2. 再按子表到主表顺序清空业务表；图书目录 bookinfo 与账号保留；
--   3. 回滚：从 final_cleanup_backup_before.sql 整库备份恢复。
-- ============================================================

SET NAMES utf8mb4;

-- 1. 回补在借占用库存
UPDATE `bookinfo` b
JOIN `borrow_record` r ON r.`book_id` = b.`id`
SET b.`stock` = b.`stock` + 1
WHERE r.`active` = 1;

-- 2. 清空业务演示表（子表优先）
DELETE FROM `fee_record`;
DELETE FROM `reservation`;
DELETE FROM `borrow_record`;
DELETE FROM `operation_log`;
DELETE FROM `login_log`;

-- 3. 复位后校验
-- SELECT COUNT(*) AS books, SUM(stock) AS total_stock FROM bookinfo;
-- SELECT COUNT(*) AS borrow_cnt FROM borrow_record;
