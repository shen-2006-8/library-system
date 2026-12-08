-- ============================================
-- 现代化图书管理系统 - 数据库初始化脚本
-- 数据库：webdb（复用现有库与 bookinfo 表）
-- 执行方式：mysql -uroot -p webdb < db-init.sql
-- ============================================

SET NAMES utf8mb4;

-- ----------------------------
-- 1. 用户表（三种角色）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `users` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(50) NOT NULL COMMENT '登录账号',
  `password` VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密后的密码',
  `real_name` VARCHAR(50) DEFAULT NULL COMMENT '真实姓名',
  `role` VARCHAR(20) NOT NULL DEFAULT 'READER' COMMENT 'READER/LIBRARIAN/ADMIN',
  `phone` VARCHAR(20) DEFAULT NULL,
  `email` VARCHAR(100) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- ----------------------------
-- 2. 借阅记录表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `borrow_record` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `book_id` INT NOT NULL,
  `borrow_date` DATE NOT NULL,
  `due_date` DATE NOT NULL COMMENT '应还日期',
  `return_date` DATE DEFAULT NULL COMMENT '归还日期',
  `status` VARCHAR(20) NOT NULL DEFAULT 'BORROWED' COMMENT 'BORROWED/RETURNED/OVERDUE',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_book_id` (`book_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书借阅记录表';

-- ----------------------------
-- 3. 为现有 bookinfo 表增量添加字段（兼容旧数据）
-- ----------------------------
ALTER TABLE `bookinfo` ADD COLUMN `stock` INT NOT NULL DEFAULT 10 COMMENT '库存数量' AFTER `pic`;
ALTER TABLE `bookinfo` ADD COLUMN `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP;
-- 价格字段使用精确十进制类型，避免 Double 浮点精度丢失（可重复执行）
ALTER TABLE `bookinfo` MODIFY COLUMN `price` DECIMAL(10,2) NOT NULL;

-- ----------------------------
-- 4. 测试账号说明
-- 演示账号（admin / librarian / reader，密码均为 123456）由后端启动时
-- 的 DataInitializer 自动创建并校验，无需在此硬编码密码哈希。
-- 如需关闭：application.yml 中设置 app.init-demo-accounts: false
-- ----------------------------

-- ----------------------------
-- 5. 补充示例图书（如已有数据不冲突）
-- ----------------------------
INSERT INTO `bookinfo` (`bookname`, `isbn`, `author`, `price`, `publish`, `pic`, `date`, `stock`) VALUES
('Spring Boot 实战', '9787115428245', ' Craig Walls', 89.00, '人民邮电出版社', '3.jpg', '2025-01-10', 8),
('Vue.js 设计与实现', '9787115545388', '尤雨溪', 99.00, '人民邮电出版社', '4.jpg', '2025-03-15', 12),
('深入理解Java虚拟机', '9787111641247', '周志明', 109.00, '机械工业出版社', '5.jpg', '2024-06-20', 5)
ON DUPLICATE KEY UPDATE `isbn` = `isbn`;
