-- =============================================================================
-- 闭环旧快照残留的两条在借记录，并按逾期归还记录重建已缴费用明细。
-- 背景：dump 快照含 1 条 BORROWED、1 条 OVERDUE 在借残留；恢复基线要求在借 0、未缴 0。
-- 幂等：费用按 borrow_record_id 兜底，重复执行不重复插入。
-- =============================================================================
USE webdb;
SET NAMES utf8mb4;

-- 1. 正常在借（未到期）残留：闭环为已归还
UPDATE borrow_record
SET status = 'RETURNED', active = NULL, return_date = '2026-12-07',
    fee_status = 'PAID', overdue_fee = 0.00
WHERE id = 72 AND status = 'BORROWED';

-- 2. 逾期在借残留：闭环为逾期归还（保留逾期费快照）
UPDATE borrow_record
SET status = 'OVERDUE_RETURNED', active = NULL, return_date = '2026-12-07',
    fee_status = 'PAID'
WHERE id = 70 AND status = 'OVERDUE';

-- 3. 重建已缴费用：所有逾期归还且逾期费 > 0 的记录补一条 PAID 费用明细
INSERT INTO fee_record (user_id, borrow_record_id, book_id, book_name, amount, fee_days, status, pay_time, remark, create_time)
SELECT br.user_id, br.id, br.book_id, b.bookname, br.overdue_fee,
       DATEDIFF(br.return_date, br.due_date), 'PAID', br.return_date,
       '历史逾期缴费记录（恢复重建）', NOW()
FROM borrow_record br
LEFT JOIN bookinfo b ON br.book_id = b.id
WHERE br.status = 'OVERDUE_RETURNED' AND br.overdue_fee > 0
  AND NOT EXISTS (SELECT 1 FROM fee_record f WHERE f.borrow_record_id = br.id);
