-- ============================================================
-- bookinfo 字符集转换：gb2312 → utf8mb4（阶段1）
-- 库：webdb
-- 前置条件：已执行 bookinfo_backup.sql / 外部 mysqldump 备份。
-- 特性：可重复执行；已是 utf8mb4 时再次转换无副作用。
--
-- 转换后验证（见阶段1 报告自测清单）：
--   1. 32 本书书名/作者/出版社中文无乱码；
--   2. 前端图书列表、详情、新增/编辑读写正常；
--   3. information_schema 中表/列字符集为 utf8mb4。
--
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 webdb < bookinfo_convert_utf8mb4.sql
-- ============================================================

SET NAMES utf8mb4;

-- 表级 + 所有字符列一并转换为 utf8mb4（MySQL 8 排序规则）
ALTER TABLE `bookinfo`
  CONVERT TO CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

-- 核对语句（手动执行查看结果）：
-- SELECT TABLE_COLLATION FROM information_schema.TABLES
--  WHERE TABLE_SCHEMA='webdb' AND TABLE_NAME='bookinfo';
-- SELECT COLUMN_NAME, CHARACTER_SET_NAME FROM information_schema.COLUMNS
--  WHERE TABLE_SCHEMA='webdb' AND TABLE_NAME='bookinfo';
