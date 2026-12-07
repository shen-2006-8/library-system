-- MySQL dump 10.13  Distrib 8.0.46, for Win64 (x86_64)
--
-- Host: localhost    Database: webdb
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `activity`
--

DROP TABLE IF EXISTS `activity`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `activity` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(120) NOT NULL COMMENT '活动标题',
  `type` varchar(16) NOT NULL COMMENT 'LECTURE 讲座 / EXHIBITION 展览',
  `description` text COMMENT '活动简介',
  `location` varchar(120) DEFAULT NULL COMMENT '活动地点',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `capacity` int NOT NULL DEFAULT '0' COMMENT '名额上限',
  `registered_count` int NOT NULL DEFAULT '0' COMMENT '已报名数（冗余展示与并发扣减依据）',
  `status` varchar(16) NOT NULL DEFAULT 'PUBLISHED' COMMENT 'PUBLISHED 已发布 / CANCELLED 已取消 / FINISHED 已结束',
  `creator_id` bigint DEFAULT NULL COMMENT '发布人ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_activity_status` (`status`),
  KEY `idx_activity_type` (`type`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='读者活动表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `activity`
--

LOCK TABLES `activity` WRITE;
/*!40000 ALTER TABLE `activity` DISABLE KEYS */;
/*!40000 ALTER TABLE `activity` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `activity_registration`
--

DROP TABLE IF EXISTS `activity_registration`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `activity_registration` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activity_id` bigint NOT NULL COMMENT '活动ID',
  `user_id` bigint NOT NULL COMMENT '报名人ID',
  `status` varchar(16) NOT NULL DEFAULT 'REGISTERED' COMMENT 'REGISTERED 已报名 / CANCELLED 已取消 / CHECKED_IN 已签到',
  `active` int DEFAULT NULL COMMENT '有效报名=1，结束=NULL（配合唯一索引防重复报名）',
  `sign_in_time` datetime DEFAULT NULL COMMENT '签到时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reg_active` (`activity_id`,`user_id`,`active`),
  KEY `idx_reg_user` (`user_id`),
  KEY `idx_reg_activity` (`activity_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='活动报名记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `activity_registration`
--

LOCK TABLES `activity_registration` WRITE;
/*!40000 ALTER TABLE `activity_registration` DISABLE KEYS */;
/*!40000 ALTER TABLE `activity_registration` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bookinfo`
--

DROP TABLE IF EXISTS `bookinfo`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bookinfo` (
  `id` int NOT NULL AUTO_INCREMENT,
  `bookname` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `isbn` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `author` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `category` varchar(64) DEFAULT NULL COMMENT '图书分类',
  `price` double NOT NULL,
  `publish` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `pic` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `stock` int NOT NULL DEFAULT '10' COMMENT '库存数量',
  `status` varchar(16) NOT NULL DEFAULT 'AVAILABLE' COMMENT '在馆状态',
  `location_floor` varchar(32) DEFAULT NULL COMMENT '楼层',
  `location_shelf` varchar(32) DEFAULT NULL COMMENT '书架',
  `location_position` varchar(32) DEFAULT NULL COMMENT '层位',
  `date` date NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB AUTO_INCREMENT=39 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bookinfo`
--

LOCK TABLES `bookinfo` WRITE;
/*!40000 ALTER TABLE `bookinfo` DISABLE KEYS */;
INSERT INTO `bookinfo` VALUES (1,'Java核心技术','6534563464363','张三','计算机/IT',67,'清华大学出版社','1.jpg',10,'AVAILABLE',NULL,NULL,NULL,'2026-11-17','2026-12-07 09:46:46'),(2,'数据库技术','54353453453','李四','计算机/IT',32,'高等教育出版社','2.jpg',10,'AVAILABLE',NULL,NULL,NULL,'2026-11-03','2026-12-07 09:46:46'),(3,'Spring Boot 实战','9787115428245',' Craig Walls','计算机/IT',89,'人民邮电出版社','3.jpg',8,'AVAILABLE',NULL,NULL,NULL,'2025-01-10','2026-12-07 09:46:46'),(4,'Vue.js 设计与实现','9787115545388','尤雨溪','计算机/IT',99,'人民邮电出版社','4.jpg',12,'AVAILABLE',NULL,NULL,NULL,'2025-03-15','2026-12-07 09:46:46'),(5,'深入理解Java虚拟机','9787111641247','周志明','计算机/IT',109,'机械工业出版社','5.jpg',5,'AVAILABLE',NULL,NULL,NULL,'2024-06-20','2026-12-07 09:46:46'),(6,'Java程序设计（第2版）','9787040599953','徐红、张宗国 主编','计算机/IT',49,'高等教育出版社','',500,'AVAILABLE',NULL,NULL,NULL,'2026-12-23','2026-12-07 13:08:08'),(7,'大学生创新创业','978-7-302-65666-1','李春燕 主编（书目：李春燕、郑凤、武迪）','创新创业',58,'清华大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(8,'HTML5+CSS3 Web前端设计基础教程（微课版-第3版）','978-7-115-62671-4','吴丰 编著','计算机/IT',59.8,'人民邮电出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(9,'软件工程与设计模式（微课版）','978-7-302-62399-1','白文荣 主编','计算机/IT',59.8,'清华大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(10,'Java程序设计（第2版）','978-7-04-059995-3','徐红、张宗国 主编','计算机/IT',49.5,'高等教育出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(11,'MySQL数据库技术与项目应用教程（微课版-第2版）','978-7-115-59056-5','李锡辉、王敏 主编','计算机/IT',49.8,'人民邮电出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(12,'Java Web框架开发','978-7-89436-815-7','肖亮、张立、高大伟；大连东软教育科技集团有限公司、天津东软睿道教育信息技术有限公司 组编','计算机/IT',45,'东软电子出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(13,'Java核心技术','978-7-302-48380-9','白文荣 主编（王晓燕 副主编）','计算机/IT',59,'清华大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(14,'Python程序设计（第2版）','978-7-04-056291-0','黄锐军 主编','计算机/IT',49,'高等教育出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(15,'JSP应用开发技术','978-7-302-15002-2','图中未标注','计算机/IT',29,'清华大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(16,'大学生体育与健康（第四版）','978-7-5191-3875-2','王文雯、徐世政、谢先伟 主编','体育健康',49.8,'教育科学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(17,'时事报告大学生版（2026-2027学年度上学期-总第97期）','期刊，无ISBN','中共中央宣传部时事报告杂志社 编','思政政治',0,'时事报告杂志社（期刊）','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(18,'道路何以自信（“读懂新时代”丛书）','978-7-300-27510-9','陈培永 著','思政政治',56,'中国人民大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(19,'毛泽东思想和中国特色社会主义理论体系概论（2023年版）','978-7-04-059903-9','本书编写组','思政政治',25,'高等教育出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(20,'习近平新时代中国特色社会主义思想概论','978-7-04-061053-6','本书编写组','思政政治',26,'高等教育出版社、人民出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(21,'国家安全教育大学生读本','978-7-04-061740-5','本书编写组（书目主编程建平、李忠军）','思政政治',22,'高等教育出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(22,'时事报告大学生版（2025-2026学年度下学期）','ISSN 1674-6783 / CN11-4677/D','中共中央宣传部时事报告杂志社 编','思政政治',20,'时事报告杂志社（期刊）','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(23,'信息处理技术员教程（第2版）','978-7-302-41082-9','王亚平 主编；全国计算机专业技术资格考试办公室 丛书主编','计算机/IT',65,'清华大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(24,'用双手创造美好未来：大学生劳动教育教程（慕课版）','978-7-5165-3418-2','卢璐、刘杨林、钟磊 主编；翟惠根 主审','劳动教育',42,'航空工业出版社（中航出版传媒有限责任公司）','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(25,'大学生心理健康教育','978-7-5692-8685-4','张慧超、任凤桃 主编','心理教育',48,'吉林大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(26,'软件测试（第2版）','978-7-04-047251-6','郭雷 主编','计算机/IT',46.8,'高等教育出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(27,'中华民族共同体概论','978-7-04-061700-9','本书编写组','思政政治',39,'高等教育出版社、民族出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(28,'核安全守护美好生活（《时事报告》增刊）','增刊，无ISBN','生态环境部核与辐射安全中心、《时事报告》杂志社 编','思政政治',0,'《时事报告》杂志社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(29,'高职体育与健康立体化教程（第2版）视频指导版','伪54687398623','周伟、李承伟 主编','体育健康',0,'中国石油大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(30,'程序员教程（第4版）','978-7-302-36804-5','张淑平、霍秋艳 主编；全国计算机专业技术资格考试办公室 组编','计算机/IT',59,'清华大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(31,'人体解剖学','978-7-5478-4640-7','李新华、韩永明 主编','医学',38,'上海科学技术出版社','',9,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(32,'数据结构（Java语言描述）','978-7-04-055957-6','张静 主编；阎枫、杨丹 副主编','计算机/IT',49.5,'高等教育出版社','',9,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(36,'Java 程序设计基础','9787111000001','张三','计算机/IT',49,'机械工业出版社','',5,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 21:11:44'),(37,'数据库系统概论','9786984551544','李四','计算机/IT',39.5,'高等教育出版社','',3,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 21:11:44'),(38,'数据结构与算法','9787111000001_1','赵六','计算机/IT',45,'清华大学出版社','',4,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 21:11:44');
/*!40000 ALTER TABLE `bookinfo` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bookinfo_backup_stage1`
--

DROP TABLE IF EXISTS `bookinfo_backup_stage1`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bookinfo_backup_stage1` (
  `id` int NOT NULL DEFAULT '0',
  `bookname` varchar(255) CHARACTER SET gb2312 COLLATE gb2312_chinese_ci NOT NULL,
  `isbn` varchar(255) CHARACTER SET gb2312 COLLATE gb2312_chinese_ci NOT NULL,
  `author` varchar(255) CHARACTER SET gb2312 COLLATE gb2312_chinese_ci NOT NULL,
  `price` double NOT NULL,
  `publish` varchar(255) CHARACTER SET gb2312 COLLATE gb2312_chinese_ci NOT NULL,
  `pic` varchar(255) CHARACTER SET gb2312 COLLATE gb2312_chinese_ci NOT NULL,
  `stock` int NOT NULL DEFAULT '10' COMMENT '库存数量',
  `date` date NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=gb2312;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bookinfo_backup_stage1`
--

LOCK TABLES `bookinfo_backup_stage1` WRITE;
/*!40000 ALTER TABLE `bookinfo_backup_stage1` DISABLE KEYS */;
INSERT INTO `bookinfo_backup_stage1` VALUES (1,'Java核心技术','6534563464363','张三',67,'清华大学出版社','1.jpg',10,'2026-11-17','2026-12-07 09:46:46'),(2,'数据库技术','54353453453','李四',32,'高等教育出版社','2.jpg',10,'2026-11-03','2026-12-07 09:46:46'),(3,'Spring Boot 实战','9787115428245',' Craig Walls',89,'人民邮电出版社','3.jpg',8,'2025-01-10','2026-12-07 09:46:46'),(4,'Vue.js 设计与实现','9787115545388','尤雨溪',99,'人民邮电出版社','4.jpg',12,'2025-03-15','2026-12-07 09:46:46'),(5,'深入理解Java虚拟机','9787111641247','周志明',109,'机械工业出版社','5.jpg',5,'2024-06-20','2026-12-07 09:46:46'),(6,'Java程序设计（第2版）','9787040599953','徐红、张宗国 主编',49,'高等教育出版社','',500,'2026-12-23','2026-12-07 13:08:08'),(7,'大学生创新创业','978-7-302-65666-1','李春燕 主编（书目：李春燕、郑凤、武迪）',58,'清华大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(8,'HTML5+CSS3 Web前端设计基础教程（微课版-第3版）','978-7-115-62671-4','吴丰 编著',59.8,'人民邮电出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(9,'软件工程与设计模式（微课版）','978-7-302-62399-1','白文荣 主编',59.8,'清华大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(10,'Java程序设计（第2版）','978-7-04-059995-3','徐红、张宗国 主编',49.5,'高等教育出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(11,'MySQL数据库技术与项目应用教程（微课版-第2版）','978-7-115-59056-5','李锡辉、王敏 主编',49.8,'人民邮电出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(12,'Java Web框架开发','978-7-89436-815-7','肖亮、张立、高大伟；大连东软教育科技集团有限公司、天津东软睿道教育信息技术有限公司 组编',45,'东软电子出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(13,'Java核心技术','978-7-302-48380-9','白文荣 主编（王晓燕 副主编）',59,'清华大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(14,'Python程序设计（第2版）','978-7-04-056291-0','黄锐军 主编',49,'高等教育出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(15,'JSP应用开发技术','978-7-302-15002-2','图中未标注',29,'清华大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(16,'大学生体育与健康（第四版）','978-7-5191-3875-2','王文雯、徐世政、谢先伟 主编',49.8,'教育科学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(17,'时事报告大学生版（2026-2027学年度上学期-总第97期）','期刊，无ISBN','中共中央宣传部时事报告杂志社 编',0,'时事报告杂志社（期刊）','',10,'2026-12-07','2026-12-07 13:21:23'),(18,'道路何以自信（“读懂新时代”丛书）','978-7-300-27510-9','陈培永 著',56,'中国人民大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(19,'毛泽东思想和中国特色社会主义理论体系概论（2023年版）','978-7-04-059903-9','本书编写组',25,'高等教育出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(20,'习近平新时代中国特色社会主义思想概论','978-7-04-061053-6','本书编写组',26,'高等教育出版社、人民出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(21,'国家安全教育大学生读本','978-7-04-061740-5','本书编写组（书目主编程建平、李忠军）',22,'高等教育出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(22,'时事报告大学生版（2025-2026学年度下学期）','ISSN 1674-6783 / CN11-4677/D','中共中央宣传部时事报告杂志社 编',20,'时事报告杂志社（期刊）','',10,'2026-12-07','2026-12-07 13:21:23'),(23,'信息处理技术员教程（第2版）','978-7-302-41082-9','王亚平 主编；全国计算机专业技术资格考试办公室 丛书主编',65,'清华大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(24,'用双手创造美好未来：大学生劳动教育教程（慕课版）','978-7-5165-3418-2','卢璐、刘杨林、钟磊 主编；翟惠根 主审',42,'航空工业出版社（中航出版传媒有限责任公司）','',10,'2026-12-07','2026-12-07 13:21:23'),(25,'大学生心理健康教育','978-7-5692-8685-4','张慧超、任凤桃 主编',48,'吉林大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(26,'软件测试（第2版）','978-7-04-047251-6','郭雷 主编',46.8,'高等教育出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(27,'中华民族共同体概论','978-7-04-061700-9','本书编写组',39,'高等教育出版社、民族出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(28,'核安全守护美好生活（《时事报告》增刊）','增刊，无ISBN','生态环境部核与辐射安全中心、《时事报告》杂志社 编',0,'《时事报告》杂志社','',10,'2026-12-07','2026-12-07 13:21:23'),(29,'高职体育与健康立体化教程（第2版）视频指导版','伪54687398623','周伟、李承伟 主编',0,'中国石油大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(30,'程序员教程（第4版）','978-7-302-36804-5','张淑平、霍秋艳 主编；全国计算机专业技术资格考试办公室 组编',59,'清华大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(31,'人体解剖学','978-7-5478-4640-7','李新华、韩永明 主编',38,'上海科学技术出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(32,'数据结构（Java语言描述）','978-7-04-055957-6','张静 主编；阎枫、杨丹 副主编',49.5,'高等教育出版社','',10,'2026-12-07','2026-12-07 13:21:23');
/*!40000 ALTER TABLE `bookinfo_backup_stage1` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bookinfo_backup_stage2`
--

DROP TABLE IF EXISTS `bookinfo_backup_stage2`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bookinfo_backup_stage2` (
  `id` int NOT NULL DEFAULT '0',
  `bookname` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `isbn` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `author` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `price` double NOT NULL,
  `publish` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `pic` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `stock` int NOT NULL DEFAULT '10' COMMENT '库存数量',
  `date` date NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=gb2312;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bookinfo_backup_stage2`
--

LOCK TABLES `bookinfo_backup_stage2` WRITE;
/*!40000 ALTER TABLE `bookinfo_backup_stage2` DISABLE KEYS */;
INSERT INTO `bookinfo_backup_stage2` VALUES (1,'Java核心技术','6534563464363','张三',67,'清华大学出版社','1.jpg',10,'2026-11-17','2026-12-07 09:46:46'),(2,'数据库技术','54353453453','李四',32,'高等教育出版社','2.jpg',10,'2026-11-03','2026-12-07 09:46:46'),(3,'Spring Boot 实战','9787115428245',' Craig Walls',89,'人民邮电出版社','3.jpg',8,'2025-01-10','2026-12-07 09:46:46'),(4,'Vue.js 设计与实现','9787115545388','尤雨溪',99,'人民邮电出版社','4.jpg',12,'2025-03-15','2026-12-07 09:46:46'),(5,'深入理解Java虚拟机','9787111641247','周志明',109,'机械工业出版社','5.jpg',5,'2024-06-20','2026-12-07 09:46:46'),(6,'Java程序设计（第2版）','9787040599953','徐红、张宗国 主编',49,'高等教育出版社','',500,'2026-12-23','2026-12-07 13:08:08'),(7,'大学生创新创业','978-7-302-65666-1','李春燕 主编（书目：李春燕、郑凤、武迪）',58,'清华大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(8,'HTML5+CSS3 Web前端设计基础教程（微课版-第3版）','978-7-115-62671-4','吴丰 编著',59.8,'人民邮电出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(9,'软件工程与设计模式（微课版）','978-7-302-62399-1','白文荣 主编',59.8,'清华大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(10,'Java程序设计（第2版）','978-7-04-059995-3','徐红、张宗国 主编',49.5,'高等教育出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(11,'MySQL数据库技术与项目应用教程（微课版-第2版）','978-7-115-59056-5','李锡辉、王敏 主编',49.8,'人民邮电出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(12,'Java Web框架开发','978-7-89436-815-7','肖亮、张立、高大伟；大连东软教育科技集团有限公司、天津东软睿道教育信息技术有限公司 组编',45,'东软电子出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(13,'Java核心技术','978-7-302-48380-9','白文荣 主编（王晓燕 副主编）',59,'清华大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(14,'Python程序设计（第2版）','978-7-04-056291-0','黄锐军 主编',49,'高等教育出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(15,'JSP应用开发技术','978-7-302-15002-2','图中未标注',29,'清华大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(16,'大学生体育与健康（第四版）','978-7-5191-3875-2','王文雯、徐世政、谢先伟 主编',49.8,'教育科学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(17,'时事报告大学生版（2026-2027学年度上学期-总第97期）','期刊，无ISBN','中共中央宣传部时事报告杂志社 编',0,'时事报告杂志社（期刊）','',10,'2026-12-07','2026-12-07 13:21:23'),(18,'道路何以自信（“读懂新时代”丛书）','978-7-300-27510-9','陈培永 著',56,'中国人民大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(19,'毛泽东思想和中国特色社会主义理论体系概论（2023年版）','978-7-04-059903-9','本书编写组',25,'高等教育出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(20,'习近平新时代中国特色社会主义思想概论','978-7-04-061053-6','本书编写组',26,'高等教育出版社、人民出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(21,'国家安全教育大学生读本','978-7-04-061740-5','本书编写组（书目主编程建平、李忠军）',22,'高等教育出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(22,'时事报告大学生版（2025-2026学年度下学期）','ISSN 1674-6783 / CN11-4677/D','中共中央宣传部时事报告杂志社 编',20,'时事报告杂志社（期刊）','',10,'2026-12-07','2026-12-07 13:21:23'),(23,'信息处理技术员教程（第2版）','978-7-302-41082-9','王亚平 主编；全国计算机专业技术资格考试办公室 丛书主编',65,'清华大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(24,'用双手创造美好未来：大学生劳动教育教程（慕课版）','978-7-5165-3418-2','卢璐、刘杨林、钟磊 主编；翟惠根 主审',42,'航空工业出版社（中航出版传媒有限责任公司）','',10,'2026-12-07','2026-12-07 13:21:23'),(25,'大学生心理健康教育','978-7-5692-8685-4','张慧超、任凤桃 主编',48,'吉林大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(26,'软件测试（第2版）','978-7-04-047251-6','郭雷 主编',46.8,'高等教育出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(27,'中华民族共同体概论','978-7-04-061700-9','本书编写组',39,'高等教育出版社、民族出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(28,'核安全守护美好生活（《时事报告》增刊）','增刊，无ISBN','生态环境部核与辐射安全中心、《时事报告》杂志社 编',0,'《时事报告》杂志社','',10,'2026-12-07','2026-12-07 13:21:23'),(29,'高职体育与健康立体化教程（第2版）视频指导版','伪54687398623','周伟、李承伟 主编',0,'中国石油大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(30,'程序员教程（第4版）','978-7-302-36804-5','张淑平、霍秋艳 主编；全国计算机专业技术资格考试办公室 组编',59,'清华大学出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(31,'人体解剖学','978-7-5478-4640-7','李新华、韩永明 主编',38,'上海科学技术出版社','',10,'2026-12-07','2026-12-07 13:21:23'),(32,'数据结构（Java语言描述）','978-7-04-055957-6','张静 主编；阎枫、杨丹 副主编',49.5,'高等教育出版社','',10,'2026-12-07','2026-12-07 13:21:23');
/*!40000 ALTER TABLE `bookinfo_backup_stage2` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bookinfo_backup_stage3`
--

DROP TABLE IF EXISTS `bookinfo_backup_stage3`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bookinfo_backup_stage3` (
  `id` int NOT NULL DEFAULT '0',
  `bookname` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `isbn` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `author` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `price` double NOT NULL,
  `publish` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `pic` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `stock` int NOT NULL DEFAULT '10' COMMENT '库存数量',
  `status` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'AVAILABLE' COMMENT '在馆状态',
  `location_floor` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '楼层',
  `location_shelf` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '书架',
  `location_position` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '层位',
  `date` date NOT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=gb2312;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bookinfo_backup_stage3`
--

LOCK TABLES `bookinfo_backup_stage3` WRITE;
/*!40000 ALTER TABLE `bookinfo_backup_stage3` DISABLE KEYS */;
INSERT INTO `bookinfo_backup_stage3` VALUES (1,'Java核心技术','6534563464363','张三',67,'清华大学出版社','1.jpg',10,'AVAILABLE',NULL,NULL,NULL,'2026-11-17','2026-12-07 09:46:46'),(2,'数据库技术','54353453453','李四',32,'高等教育出版社','2.jpg',10,'AVAILABLE',NULL,NULL,NULL,'2026-11-03','2026-12-07 09:46:46'),(3,'Spring Boot 实战','9787115428245',' Craig Walls',89,'人民邮电出版社','3.jpg',8,'AVAILABLE',NULL,NULL,NULL,'2025-01-10','2026-12-07 09:46:46'),(4,'Vue.js 设计与实现','9787115545388','尤雨溪',99,'人民邮电出版社','4.jpg',12,'AVAILABLE',NULL,NULL,NULL,'2025-03-15','2026-12-07 09:46:46'),(5,'深入理解Java虚拟机','9787111641247','周志明',109,'机械工业出版社','5.jpg',5,'AVAILABLE',NULL,NULL,NULL,'2024-06-20','2026-12-07 09:46:46'),(6,'Java程序设计（第2版）','9787040599953','徐红、张宗国 主编',49,'高等教育出版社','',500,'AVAILABLE',NULL,NULL,NULL,'2026-12-23','2026-12-07 13:08:08'),(7,'大学生创新创业','978-7-302-65666-1','李春燕 主编（书目：李春燕、郑凤、武迪）',58,'清华大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(8,'HTML5+CSS3 Web前端设计基础教程（微课版-第3版）','978-7-115-62671-4','吴丰 编著',59.8,'人民邮电出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(9,'软件工程与设计模式（微课版）','978-7-302-62399-1','白文荣 主编',59.8,'清华大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(10,'Java程序设计（第2版）','978-7-04-059995-3','徐红、张宗国 主编',49.5,'高等教育出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(11,'MySQL数据库技术与项目应用教程（微课版-第2版）','978-7-115-59056-5','李锡辉、王敏 主编',49.8,'人民邮电出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(12,'Java Web框架开发','978-7-89436-815-7','肖亮、张立、高大伟；大连东软教育科技集团有限公司、天津东软睿道教育信息技术有限公司 组编',45,'东软电子出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(13,'Java核心技术','978-7-302-48380-9','白文荣 主编（王晓燕 副主编）',59,'清华大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(14,'Python程序设计（第2版）','978-7-04-056291-0','黄锐军 主编',49,'高等教育出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(15,'JSP应用开发技术','978-7-302-15002-2','图中未标注',29,'清华大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(16,'大学生体育与健康（第四版）','978-7-5191-3875-2','王文雯、徐世政、谢先伟 主编',49.8,'教育科学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(17,'时事报告大学生版（2026-2027学年度上学期-总第97期）','期刊，无ISBN','中共中央宣传部时事报告杂志社 编',0,'时事报告杂志社（期刊）','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(18,'道路何以自信（“读懂新时代”丛书）','978-7-300-27510-9','陈培永 著',56,'中国人民大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(19,'毛泽东思想和中国特色社会主义理论体系概论（2023年版）','978-7-04-059903-9','本书编写组',25,'高等教育出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(20,'习近平新时代中国特色社会主义思想概论','978-7-04-061053-6','本书编写组',26,'高等教育出版社、人民出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(21,'国家安全教育大学生读本','978-7-04-061740-5','本书编写组（书目主编程建平、李忠军）',22,'高等教育出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(22,'时事报告大学生版（2025-2026学年度下学期）','ISSN 1674-6783 / CN11-4677/D','中共中央宣传部时事报告杂志社 编',20,'时事报告杂志社（期刊）','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(23,'信息处理技术员教程（第2版）','978-7-302-41082-9','王亚平 主编；全国计算机专业技术资格考试办公室 丛书主编',65,'清华大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(24,'用双手创造美好未来：大学生劳动教育教程（慕课版）','978-7-5165-3418-2','卢璐、刘杨林、钟磊 主编；翟惠根 主审',42,'航空工业出版社（中航出版传媒有限责任公司）','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(25,'大学生心理健康教育','978-7-5692-8685-4','张慧超、任凤桃 主编',48,'吉林大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(26,'软件测试（第2版）','978-7-04-047251-6','郭雷 主编',46.8,'高等教育出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(27,'中华民族共同体概论','978-7-04-061700-9','本书编写组',39,'高等教育出版社、民族出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(28,'核安全守护美好生活（《时事报告》增刊）','增刊，无ISBN','生态环境部核与辐射安全中心、《时事报告》杂志社 编',0,'《时事报告》杂志社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(29,'高职体育与健康立体化教程（第2版）视频指导版','伪54687398623','周伟、李承伟 主编',0,'中国石油大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(30,'程序员教程（第4版）','978-7-302-36804-5','张淑平、霍秋艳 主编；全国计算机专业技术资格考试办公室 组编',59,'清华大学出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(31,'人体解剖学','978-7-5478-4640-7','李新华、韩永明 主编',38,'上海科学技术出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23'),(32,'数据结构（Java语言描述）','978-7-04-055957-6','张静 主编；阎枫、杨丹 副主编',49.5,'高等教育出版社','',10,'AVAILABLE',NULL,NULL,NULL,'2026-12-07','2026-12-07 13:21:23');
/*!40000 ALTER TABLE `bookinfo_backup_stage3` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bookinfo_cat_backup_stage4`
--

DROP TABLE IF EXISTS `bookinfo_cat_backup_stage4`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bookinfo_cat_backup_stage4` (
  `id` int NOT NULL DEFAULT '0',
  `bookname` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `category` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '图书分类'
) ENGINE=InnoDB DEFAULT CHARSET=gb2312;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bookinfo_cat_backup_stage4`
--

LOCK TABLES `bookinfo_cat_backup_stage4` WRITE;
/*!40000 ALTER TABLE `bookinfo_cat_backup_stage4` DISABLE KEYS */;
INSERT INTO `bookinfo_cat_backup_stage4` VALUES (1,'Java核心技术',NULL),(2,'数据库技术',NULL),(3,'Spring Boot 实战',NULL),(4,'Vue.js 设计与实现',NULL),(5,'深入理解Java虚拟机',NULL),(6,'Java程序设计（第2版）',NULL),(7,'大学生创新创业',NULL),(8,'HTML5+CSS3 Web前端设计基础教程（微课版-第3版）',NULL),(9,'软件工程与设计模式（微课版）',NULL),(10,'Java程序设计（第2版）',NULL),(11,'MySQL数据库技术与项目应用教程（微课版-第2版）',NULL),(12,'Java Web框架开发',NULL),(13,'Java核心技术',NULL),(14,'Python程序设计（第2版）',NULL),(15,'JSP应用开发技术',NULL),(16,'大学生体育与健康（第四版）',NULL),(17,'时事报告大学生版（2026-2027学年度上学期-总第97期）',NULL),(18,'道路何以自信（“读懂新时代”丛书）',NULL),(19,'毛泽东思想和中国特色社会主义理论体系概论（2023年版）',NULL),(20,'习近平新时代中国特色社会主义思想概论',NULL),(21,'国家安全教育大学生读本',NULL),(22,'时事报告大学生版（2025-2026学年度下学期）',NULL),(23,'信息处理技术员教程（第2版）',NULL),(24,'用双手创造美好未来：大学生劳动教育教程（慕课版）',NULL),(25,'大学生心理健康教育',NULL),(26,'软件测试（第2版）',NULL),(27,'中华民族共同体概论',NULL),(28,'核安全守护美好生活（《时事报告》增刊）',NULL),(29,'高职体育与健康立体化教程（第2版）视频指导版',NULL),(30,'程序员教程（第4版）',NULL),(31,'人体解剖学',NULL),(32,'数据结构（Java语言描述）',NULL);
/*!40000 ALTER TABLE `bookinfo_cat_backup_stage4` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `borrow_record`
--

DROP TABLE IF EXISTS `borrow_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `borrow_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `book_id` int NOT NULL,
  `borrow_date` date NOT NULL,
  `due_date` date NOT NULL COMMENT '应还日期',
  `return_date` date DEFAULT NULL COMMENT '归还日期',
  `status` varchar(20) NOT NULL DEFAULT 'BORROWED' COMMENT 'BORROWED/RETURNED/OVERDUE',
  `active` int DEFAULT NULL COMMENT '未归还=1，已归还=NULL（配合唯一索引防重复借阅）',
  `renew_count` int NOT NULL DEFAULT '0' COMMENT '已续借次数',
  `overdue_fee` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '逾期费快照（元）',
  `fee_status` varchar(16) NOT NULL DEFAULT 'UNPAID' COMMENT '费用状态：UNPAID/PAID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_book_active` (`user_id`,`book_id`,`active`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_book_id` (`book_id`)
) ENGINE=InnoDB AUTO_INCREMENT=73 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='图书借阅记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `borrow_record`
--

LOCK TABLES `borrow_record` WRITE;
/*!40000 ALTER TABLE `borrow_record` DISABLE KEYS */;
INSERT INTO `borrow_record` VALUES (40,3,1,'2026-10-03','2026-11-02','2026-10-10','RETURNED',NULL,0,0.00,'PAID','2026-10-03 00:00:00'),(41,3,2,'2026-10-06','2026-11-05','2026-10-14','RETURNED',NULL,0,0.00,'PAID','2026-10-06 00:00:00'),(42,3,3,'2026-10-09','2026-11-08','2026-10-18','RETURNED',NULL,0,0.00,'PAID','2026-10-09 00:00:00'),(43,3,4,'2026-10-12','2026-11-11','2026-11-17','OVERDUE_RETURNED',NULL,0,0.60,'PAID','2026-10-12 00:00:00'),(44,3,5,'2026-10-15','2026-11-14','2026-10-26','RETURNED',NULL,0,0.00,'PAID','2026-10-15 00:00:00'),(45,3,6,'2026-10-18','2026-11-17','2026-10-30','RETURNED',NULL,0,0.00,'PAID','2026-10-18 00:00:00'),(46,3,7,'2026-10-21','2026-11-20','2026-11-26','OVERDUE_RETURNED',NULL,0,0.60,'PAID','2026-10-21 00:00:00'),(47,3,8,'2026-10-24','2026-11-23','2026-11-07','RETURNED',NULL,0,0.00,'PAID','2026-10-24 00:00:00'),(48,3,9,'2026-10-27','2026-11-26','2026-11-11','RETURNED',NULL,0,0.00,'PAID','2026-10-27 00:00:00'),(49,3,10,'2026-10-30','2026-11-29','2026-11-15','RETURNED',NULL,0,0.00,'PAID','2026-10-30 00:00:00'),(50,3,11,'2026-11-03','2026-12-03','2026-11-10','RETURNED',NULL,0,0.00,'PAID','2026-11-03 00:00:00'),(51,3,12,'2026-11-06','2026-12-06','2026-11-14','RETURNED',NULL,0,0.00,'PAID','2026-11-06 00:00:00'),(52,3,13,'2026-11-09','2026-12-09','2026-11-18','RETURNED',NULL,0,0.00,'PAID','2026-11-09 00:00:00'),(53,3,14,'2026-11-12','2026-12-12','2026-12-18','OVERDUE_RETURNED',NULL,0,0.60,'PAID','2026-11-12 00:00:00'),(54,3,15,'2026-11-15','2026-12-15','2026-11-26','RETURNED',NULL,0,0.00,'PAID','2026-11-15 00:00:00'),(55,3,16,'2026-11-18','2026-12-18','2026-11-30','RETURNED',NULL,0,0.00,'PAID','2026-11-18 00:00:00'),(56,3,17,'2026-11-21','2026-12-21','2026-12-27','OVERDUE_RETURNED',NULL,0,0.60,'PAID','2026-11-21 00:00:00'),(57,3,18,'2026-11-24','2026-12-24','2026-12-08','RETURNED',NULL,0,0.00,'PAID','2026-11-24 00:00:00'),(58,3,19,'2026-11-27','2026-12-27','2026-12-12','RETURNED',NULL,0,0.00,'PAID','2026-11-27 00:00:00'),(59,3,20,'2026-11-30','2026-12-30','2026-12-16','RETURNED',NULL,0,0.00,'PAID','2026-11-30 00:00:00'),(60,3,21,'2026-12-03','2027-01-02','2026-12-10','RETURNED',NULL,0,0.00,'PAID','2026-12-03 00:00:00'),(61,3,22,'2026-12-06','2027-01-05','2026-12-14','RETURNED',NULL,0,0.00,'PAID','2026-12-06 00:00:00'),(62,3,23,'2026-12-09','2027-01-08','2026-12-18','RETURNED',NULL,0,0.00,'PAID','2026-12-09 00:00:00'),(63,3,24,'2026-12-12','2027-01-11','2027-01-17','OVERDUE_RETURNED',NULL,0,0.60,'PAID','2026-12-12 00:00:00'),(64,3,25,'2026-12-15','2027-01-14','2026-12-26','RETURNED',NULL,0,0.00,'PAID','2026-12-15 00:00:00'),(65,3,26,'2026-12-18','2027-01-17','2026-12-30','RETURNED',NULL,0,0.00,'PAID','2026-12-18 00:00:00'),(66,3,27,'2026-12-21','2027-01-20','2027-01-26','OVERDUE_RETURNED',NULL,0,0.60,'PAID','2026-12-21 00:00:00'),(67,3,28,'2026-12-24','2027-01-23','2027-01-07','RETURNED',NULL,0,0.00,'PAID','2026-12-24 00:00:00'),(68,3,29,'2026-12-27','2027-01-26','2027-01-11','RETURNED',NULL,0,0.00,'PAID','2026-12-27 00:00:00'),(69,3,30,'2026-12-30','2027-01-29','2027-01-15','RETURNED',NULL,0,0.00,'PAID','2026-12-30 00:00:00'),(70,3,31,'2026-11-02','2026-12-02',NULL,'OVERDUE',1,0,0.50,'UNPAID','2026-11-02 00:00:00'),(71,3,32,'2026-12-05','2027-02-03','2026-12-07','RETURNED',NULL,1,0.00,'PAID','2026-12-05 00:00:00'),(72,2,32,'2026-12-07','2027-01-06',NULL,'BORROWED',1,0,0.00,'UNPAID','2026-12-07 21:08:30');
/*!40000 ALTER TABLE `borrow_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `fee_record`
--

DROP TABLE IF EXISTS `fee_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fee_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '欠费用户ID',
  `borrow_record_id` bigint NOT NULL COMMENT '关联借阅记录ID',
  `book_id` int NOT NULL,
  `book_name` varchar(255) DEFAULT NULL,
  `amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '应缴金额（元）',
  `fee_days` int NOT NULL DEFAULT '0' COMMENT '逾期天数',
  `status` varchar(16) NOT NULL DEFAULT 'UNPAID' COMMENT 'UNPAID 未缴 / PAID 已缴',
  `pay_time` datetime DEFAULT NULL COMMENT '缴费时间',
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_fee_user_status` (`user_id`,`status`),
  KEY `idx_fee_record` (`borrow_record_id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='费用明细表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `fee_record`
--

LOCK TABLES `fee_record` WRITE;
/*!40000 ALTER TABLE `fee_record` DISABLE KEYS */;
/*!40000 ALTER TABLE `fee_record` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `inquiry`
--

DROP TABLE IF EXISTS `inquiry`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inquiry` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '提问人ID',
  `title` varchar(120) NOT NULL COMMENT '咨询标题',
  `category` varchar(32) DEFAULT NULL COMMENT '咨询分类：借阅/藏书/活动/其他',
  `content` text NOT NULL COMMENT '问题内容',
  `status` varchar(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING 待接单 / ASSIGNED 处理中 / REPLIED 已答复 / CLOSED 已关闭',
  `handler_id` bigint DEFAULT NULL COMMENT '接单馆员ID',
  `reply_content` text COMMENT '最新答复内容',
  `knowledge` tinyint NOT NULL DEFAULT '0' COMMENT '是否沉淀知识库：0 否 / 1 是',
  `reply_time` datetime DEFAULT NULL COMMENT '答复时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_inquiry_user` (`user_id`,`status`),
  KEY `idx_inquiry_handler` (`handler_id`),
  KEY `idx_inquiry_knowledge` (`knowledge`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='参考咨询工单表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `inquiry`
--

LOCK TABLES `inquiry` WRITE;
/*!40000 ALTER TABLE `inquiry` DISABLE KEYS */;
/*!40000 ALTER TABLE `inquiry` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `inquiry_reply`
--

DROP TABLE IF EXISTS `inquiry_reply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inquiry_reply` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `inquiry_id` bigint NOT NULL COMMENT '工单ID',
  `sender_role` varchar(16) NOT NULL COMMENT 'READER 读者 / LIBRARIAN 馆员',
  `sender_id` bigint NOT NULL COMMENT '发送人ID',
  `content` text NOT NULL COMMENT '回复内容',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_reply_inquiry` (`inquiry_id`,`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='咨询回复记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `inquiry_reply`
--

LOCK TABLES `inquiry_reply` WRITE;
/*!40000 ALTER TABLE `inquiry_reply` DISABLE KEYS */;
/*!40000 ALTER TABLE `inquiry_reply` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `login_log`
--

DROP TABLE IF EXISTS `login_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `login_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL COMMENT '登录账号',
  `success` tinyint NOT NULL COMMENT '1成功 0失败',
  `message` varchar(255) DEFAULT NULL COMMENT '结果说明（密码错误/禁用/锁定等）',
  `ip` varchar(64) DEFAULT NULL COMMENT '客户端IP',
  `user_agent` varchar(255) DEFAULT NULL COMMENT '浏览器标识',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_login_user` (`username`),
  KEY `idx_login_time` (`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=69 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='登录日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `login_log`
--

LOCK TABLES `login_log` WRITE;
/*!40000 ALTER TABLE `login_log` DISABLE KEYS */;
INSERT INTO `login_log` VALUES (1,'admin',1,'登录成功','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:15:56'),(2,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:15:56'),(3,'reader',1,'登录成功','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:15:57'),(4,'admin',1,'登录成功','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:16:07'),(5,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:16:07'),(6,'reader',1,'登录成功','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:16:07'),(7,'admin',1,'登录成功','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:16:19'),(8,'admin',1,'登录成功','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:18:38'),(9,'admin',1,'登录成功','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:19:32'),(10,'del_test',0,'用户名或密码错误','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:19:32'),(11,'admin',1,'登录成功','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:19:41'),(12,'del_test',1,'登录成功','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:19:41'),(13,'admin',1,'登录成功','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:19:51'),(14,'del_test',0,'用户名或密码错误','0:0:0:0:0:0:0:1','curl/8.21.0','2026-12-07 14:19:51'),(15,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 17:55:41'),(16,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 17:55:41'),(17,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 17:55:41'),(18,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 17:58:52'),(19,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 17:58:52'),(20,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 17:58:52'),(21,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:00:56'),(22,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:00:56'),(23,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:00:56'),(24,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:02:33'),(25,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:02:33'),(26,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:02:33'),(27,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:05:14'),(28,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:05:14'),(29,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:05:23'),(30,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:05:23'),(31,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:05:38'),(32,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:05:38'),(33,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:05:51'),(34,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:09:41'),(35,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:09:41'),(36,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 18:09:41'),(37,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 19:30:27'),(38,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 19:30:27'),(39,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 19:30:27'),(40,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:11:04'),(41,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:11:04'),(42,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:11:04'),(43,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:13:31'),(44,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:20:21'),(45,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:21:37'),(46,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:26:10'),(47,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:46:26'),(48,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:48:19'),(49,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:48:31'),(50,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:50:03'),(51,'promotion',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:50:37'),(52,'reference',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:50:37'),(53,'finance',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:50:37'),(54,'leader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:50:38'),(55,'leader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:50:47'),(56,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:52:08'),(57,'finance',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:52:16'),(58,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:52:56'),(59,'reference',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:54:50'),(60,'promotion',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:54:50'),(61,'finance',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:54:50'),(62,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 20:55:21'),(63,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Microsoft Windows 10.0.26300; zh-CN) PowerShell/7.6.4','2026-12-07 21:01:44'),(64,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36 Edg/158.0.0.0','2026-12-07 21:05:10'),(65,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36 Edg/158.0.0.0','2026-12-07 21:08:10'),(66,'reader',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36 Edg/158.0.0.0','2026-12-07 21:09:00'),(67,'librarian',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36 Edg/158.0.0.0','2026-12-07 21:10:21'),(68,'admin',1,'登录成功','0:0:0:0:0:0:0:1','Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36 Edg/158.0.0.0','2026-12-07 21:11:03');
/*!40000 ALTER TABLE `login_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `message`
--

DROP TABLE IF EXISTS `message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `message` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '接收人ID',
  `type` varchar(32) NOT NULL COMMENT 'OVERDUE_REMIND 逾期提醒 / RESERVATION_NOTICE 到书通知 / FEE_NOTICE 欠费通知 / SYSTEM 系统',
  `title` varchar(100) NOT NULL,
  `content` varchar(500) DEFAULT NULL,
  `biz_key` varchar(100) DEFAULT NULL COMMENT '业务去重键（幂等下发）',
  `read_flag` tinyint NOT NULL DEFAULT '0' COMMENT '0 未读 / 1 已读',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_msg_user_read` (`user_id`,`read_flag`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站内信表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `message`
--

LOCK TABLES `message` WRITE;
/*!40000 ALTER TABLE `message` DISABLE KEYS */;
INSERT INTO `message` VALUES (11,3,'OVERDUE_REMIND','催还提醒','《人体解剖学》已逾期，请在 1 天内归还。','borrow:70:remind:2026-12-07',0,'2026-12-07 21:17:21');
/*!40000 ALTER TABLE `message` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `operation_log`
--

DROP TABLE IF EXISTS `operation_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `operation_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint DEFAULT NULL COMMENT '操作人ID',
  `username` varchar(50) DEFAULT NULL COMMENT '操作人账号',
  `action` varchar(64) NOT NULL COMMENT '操作动作，如 book:add',
  `target_type` varchar(32) DEFAULT NULL COMMENT '操作对象类型，如 Book/User',
  `target_id` varchar(64) DEFAULT NULL COMMENT '操作对象ID',
  `method` varchar(128) DEFAULT NULL COMMENT '请求方法类#方法',
  `request_uri` varchar(255) DEFAULT NULL COMMENT '请求路径',
  `params` text COMMENT '请求参数/摘要（JSON）',
  `result_status` tinyint NOT NULL DEFAULT '1' COMMENT '1成功 0失败',
  `message` varchar(255) DEFAULT NULL COMMENT '结果说明',
  `ip` varchar(64) DEFAULT NULL COMMENT '客户端IP',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_op_user` (`username`),
  KEY `idx_op_action` (`action`),
  KEY `idx_op_time` (`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=68 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `operation_log`
--

LOCK TABLES `operation_log` WRITE;
/*!40000 ALTER TABLE `operation_log` DISABLE KEYS */;
INSERT INTO `operation_log` VALUES (1,NULL,'admin','config:manage','SystemConfig',NULL,'AdminConfigController#update','/api/admin/config/borrow.days','[borrow.days, 30]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 14:18:38'),(2,NULL,'admin','user:manage','User',NULL,'UserController#delete','/api/admin/users/4','[4]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 14:19:51'),(3,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/32','[32]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 17:56:06'),(4,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/32','[32]',0,'您已借阅该书且尚未归还','0:0:0:0:0:0:0:1','2026-12-07 17:56:06'),(5,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/32','[32]',0,'您已借阅该书且尚未归还','0:0:0:0:0:0:0:1','2026-12-07 17:56:16'),(6,NULL,'librarian','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/31','[31]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 17:56:27'),(7,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#returnBook','/api/borrows/return/2','[2]',0,'只能归还自己的借阅','0:0:0:0:0:0:0:1','2026-12-07 17:56:36'),(8,NULL,'admin','borrow:manage','BorrowRecord',NULL,'BorrowController#returnBook','/api/borrows/return/2','[2]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 17:56:44'),(9,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#renew','/api/borrows/renew/1','[1]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 17:58:52'),(10,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#renew','/api/borrows/renew/1','[1]',0,'已达续借上限（1 次）','0:0:0:0:0:0:0:1','2026-12-07 17:58:52'),(11,NULL,'reader','borrow:manage','Reservation',NULL,'ReservationController#reserve','/api/reservations/30','[30]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 17:59:14'),(12,NULL,'reader','borrow:manage','Reservation',NULL,'ReservationController#reserve','/api/reservations/30','[30]',0,'您已预约该书，请勿重复预约','0:0:0:0:0:0:0:1','2026-12-07 17:59:14'),(13,NULL,'reader','borrow:manage','Reservation',NULL,'ReservationController#cancel','/api/reservations/cancel/1','[1]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 17:59:28'),(14,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/31','[31]',0,'存在未缴清的逾期费，请先缴费后再借阅','0:0:0:0:0:0:0:1','2026-12-07 18:02:50'),(15,NULL,'librarian','borrow:manage','FeeRecord',NULL,'FeeController#pay','/api/librarian/fees/2/pay','[2]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 18:02:59'),(16,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/31','[31]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 18:03:06'),(17,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#returnBook','/api/borrows/return/1','[1]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 18:04:34'),(18,NULL,'admin','user:manage','User',NULL,'UserController#block','/api/admin/users/3/block','[3, 测试黑名单]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 18:04:51'),(19,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/32','[32]',0,'您在黑名单中，暂不可借阅，请联系管理员','0:0:0:0:0:0:0:1','2026-12-07 18:04:51'),(20,NULL,'admin','user:manage','User',NULL,'UserController#unblock','/api/admin/users/3/unblock','[3]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 18:04:51'),(21,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/30','[30]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 18:05:38'),(22,NULL,'librarian','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/30','[30]',0,'该图书库存不足，暂不可借','0:0:0:0:0:0:0:1','2026-12-07 18:05:38'),(23,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/32','[32]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 18:05:52'),(24,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/32','[32]',0,'您已借阅该书且尚未归还','0:0:0:0:0:0:0:1','2026-12-07 18:05:52'),(25,NULL,'admin','user:manage','User',NULL,'UserController#delete','/api/admin/users/5','[5]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 18:06:06'),(26,NULL,'admin','activity:manage','Activity',NULL,'ActivityController#create','/api/activities','[Activity(id=null, title=阶段3测试讲座, type=LECTURE, description=自测用, location=三楼报告厅, startTime=2026-12-20T09:00, endTime=2026-12-20T11:00, capacity=2, registeredCount=null, status=null, creatorId=null, createTime=null, updateTime=null, creatorName=null)]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:32:11'),(27,NULL,'reader','activity:register','ActivityRegistration',NULL,'ActivityController#register','/api/activities/1/register','[1]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:32:20'),(28,NULL,'reader','activity:register','ActivityRegistration',NULL,'ActivityController#register','/api/activities/1/register','[1]',0,'您已报名该活动，请勿重复报名','0:0:0:0:0:0:0:1','2026-12-07 19:32:20'),(29,NULL,'librarian','activity:register','ActivityRegistration',NULL,'ActivityController#register','/api/activities/1/register','[1]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:32:20'),(30,NULL,'librarian','activity:register','ActivityRegistration',NULL,'ActivityController#register','/api/activities/1/register','[1]',0,'您已报名该活动，请勿重复报名','0:0:0:0:0:0:0:1','2026-12-07 19:32:20'),(31,NULL,'admin','activity:manage','Activity',NULL,'ActivityController#create','/api/activities','[Activity(id=null, title=并发测试展览, type=EXHIBITION, description=名额1并发抢, location=展厅, startTime=2026-12-21T09:00, endTime=2026-12-21T17:00, capacity=1, registeredCount=null, status=null, creatorId=null, createTime=null, updateTime=null, creatorName=null)]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:32:34'),(32,NULL,'reader','activity:register','ActivityRegistration',NULL,'ActivityController#register','/api/activities/2/register','[2]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:32:44'),(33,NULL,'librarian','activity:register','ActivityRegistration',NULL,'ActivityController#register','/api/activities/2/register','[2]',0,'活动名额已满','0:0:0:0:0:0:0:1','2026-12-07 19:32:44'),(34,NULL,'admin','activity:checkin','ActivityRegistration',NULL,'ActivityController#checkIn','/api/activities/registration/1/checkin','[1]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:32:58'),(35,NULL,'reader','activity:register','ActivityRegistration',NULL,'ActivityController#cancelRegistration','/api/activities/1/cancel','[1]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:32:58'),(36,NULL,'reader','activity:register','ActivityRegistration',NULL,'ActivityController#cancelRegistration','/api/activities/1/cancel','[1]',0,'未找到有效的报名记录','0:0:0:0:0:0:0:1','2026-12-07 19:32:58'),(37,NULL,'reader','inquiry:create','Inquiry',NULL,'InquiryController#create','/api/inquiries','[Inquiry(id=null, userId=null, title=如何续借图书, category=借阅, content=已借的书到期前怎么续借？, status=null, handlerId=null, replyContent=null, knowledge=null, replyTime=null, createTime=null, updateTime=null, username=null, handlerName=null)]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:33:09'),(38,NULL,'librarian','inquiry:create','Inquiry',NULL,'InquiryController#create','/api/inquiries','[Inquiry(id=null, userId=null, title=内部测试问题, category=其他, content=馆员本人的工单, status=null, handlerId=null, replyContent=null, knowledge=null, replyTime=null, createTime=null, updateTime=null, username=null, handlerName=null)]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:33:09'),(39,NULL,'librarian','inquiry:handle','Inquiry',NULL,'InquiryController#assign','/api/inquiries/1/assign','[1]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:33:19'),(40,NULL,'librarian','inquiry:handle','Inquiry',NULL,'InquiryController#reply','/api/inquiries/1/reply','[1, InquiryReplyRequest(content=到期前在借阅记录点续借，可续借1次。, knowledge=1)]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:33:19'),(41,NULL,'reader','inquiry:create','Inquiry',NULL,'InquiryController#followUp','/api/inquiries/1/followup','[1, InquiryReplyRequest(content=续借后新的应还日期怎么算？, knowledge=null)]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:33:19'),(42,NULL,'librarian','inquiry:handle','Inquiry',NULL,'InquiryController#reply','/api/inquiries/1/reply','[1, InquiryReplyRequest(content=续借后按新借期重新计算应还日期。, knowledge=1)]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:33:19'),(43,NULL,'reader','inquiry:handle','Inquiry',NULL,'InquiryController#close','/api/inquiries/1/close','[1]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:33:19'),(44,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/5','[5]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:33:49'),(45,NULL,'librarian','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/1','[1]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:34:00'),(46,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#returnBook','/api/borrows/return/7','[7]',0,'只能归还自己的借阅','0:0:0:0:0:0:0:1','2026-12-07 19:34:10'),(47,NULL,'librarian','borrow:manage','BorrowRecord',NULL,'BorrowController#returnBook','/api/borrows/return/6','[6]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:34:10'),(48,NULL,'reader','borrow:manage','BorrowRecord',NULL,'BorrowController#returnBook','/api/borrows/return/7','[7]',0,'只能归还自己的借阅','0:0:0:0:0:0:0:1','2026-12-07 19:34:10'),(49,NULL,'librarian','borrow:manage','BorrowRecord',NULL,'BorrowController#returnBook','/api/borrows/return/7','[7]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 19:34:26'),(50,NULL,'admin','role:manage','SysRole',NULL,'RolePermissionController#save','/api/admin/roles/REFERENCE/permissions','[REFERENCE, RolePermsRequest(permissionCodes=[book:view, inquiry:manage])]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 20:11:30'),(51,NULL,'admin','backup:manage','Backup',NULL,'BackupController#trigger','/api/admin/backups','[]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 20:11:37'),(52,NULL,'admin','backup:manage','Backup',NULL,'BackupController#trigger','/api/admin/backups','[]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 20:13:31'),(53,NULL,'admin','backup:manage','Backup',NULL,'BackupController#trigger','/api/admin/backups','[]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 20:20:21'),(54,NULL,'admin','activity:manage','Activity',NULL,'ActivityController#create','/api/activities','[Activity(id=null, title=阶段4回归讲座, type=LECTURE, description=回归测试, location=阅览室, startTime=2026-12-20T10:00, endTime=2026-12-20T11:30, capacity=2, registeredCount=null, status=null, creatorId=null, createTime=null, updateTime=null, creatorName=null)]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 20:22:15'),(55,NULL,'reader','activity:register','ActivityRegistration',NULL,'ActivityController#register','/api/activities/3/register','[3]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 20:22:15'),(56,NULL,'admin','activity:checkin','ActivityRegistration',NULL,'ActivityController#checkIn','/api/activities/registration/4/checkin','[4]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 20:22:35'),(57,NULL,'reader','activity:register','ActivityRegistration',NULL,'ActivityController#cancelRegistration','/api/activities/3/cancel','[3]',0,'已签到的报名记录不可取消','0:0:0:0:0:0:0:1','2026-12-07 20:22:41'),(58,NULL,'admin','activity:manage','Activity',NULL,'ActivityController#cancel','/api/activities/3','[3]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 20:22:47'),(59,NULL,'admin','inquiry:handle','Inquiry',NULL,'InquiryController#assign','/api/inquiries/1/assign','[1]',0,'工单不存在','0:0:0:0:0:0:0:1','2026-12-07 20:26:11'),(60,NULL,'librarian','inquiry:handle','Inquiry',NULL,'InquiryController#assign','/api/inquiries/1/assign','[1]',0,'工单不存在','0:0:0:0:0:0:0:1','2026-12-07 20:26:11'),(61,NULL,'admin','role:manage','SysRole',NULL,'RolePermissionController#save','/api/admin/roles/ADMIN/permissions','[ADMIN, RolePermsRequest(permissionCodes=[])]',0,'系统管理员授权不可清空','0:0:0:0:0:0:0:1','2026-12-07 20:31:37'),(62,1,'admin','book:import','Book',NULL,'BookImportController#importCsv','/api/admin/books/import','[org.springframework.web.multipart.support.StandardMultipartHttpServletRequest$StandardMultipartFile@4a52e79e]',0,'CSV 解析失败: \r\n### Error updating database.  Cause: java.sql.SQLException: Field \'pic\' doesn\'t have a default value\r\n### The error may exist in com/imeic/library/mapper/BookMapper.java (best guess)\r\n### The error may involve com.imeic.library.mapper.BookMapp','0:0:0:0:0:0:0:1','2026-12-07 20:48:31'),(63,1,'admin','book:import','Book',NULL,'BookImportController#importCsv','/api/admin/books/import','[org.springframework.web.multipart.support.StandardMultipartHttpServletRequest$StandardMultipartFile@40e9d9de]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 20:50:04'),(64,1,'admin','borrow:manage','BorrowRecord',NULL,'BorrowController#renew','/api/borrows/renew/71','[71]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 21:05:59'),(65,1,'admin','borrow:manage','BorrowRecord',NULL,'BorrowController#returnBook','/api/borrows/return/71','[71]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 21:06:02'),(66,2,'librarian','borrow:manage','BorrowRecord',NULL,'BorrowController#borrow','/api/borrows/borrow/32','[32]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 21:08:31'),(67,1,'admin','book:import','Book',NULL,'BookImportController#importCsv','/api/admin/books/import','[org.springframework.web.multipart.support.StandardMultipartHttpServletRequest$StandardMultipartFile@70658b4b]',1,'成功','0:0:0:0:0:0:0:1','2026-12-07 21:11:44');
/*!40000 ALTER TABLE `operation_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `reservation`
--

DROP TABLE IF EXISTS `reservation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reservation` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '预约人ID',
  `book_id` int NOT NULL COMMENT '预约图书ID',
  `status` varchar(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING 待借 / NOTIFIED 到书已通知 / CANCELLED 已取消 / EXPIRED 超时释放 / DONE 已取走',
  `queue_no` int NOT NULL DEFAULT '0' COMMENT '排队序号（按创建顺序）',
  `active` int DEFAULT NULL COMMENT '有效预约=1，结束=NULL（配合唯一索引防重复预约）',
  `notify_time` datetime DEFAULT NULL COMMENT '到书通知时间',
  `hold_deadline` date DEFAULT NULL COMMENT '到书保留截止日期',
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_resv_active` (`user_id`,`book_id`,`active`),
  KEY `idx_resv_book_status` (`book_id`,`status`),
  KEY `idx_resv_user_status` (`user_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='图书预约表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reservation`
--

LOCK TABLES `reservation` WRITE;
/*!40000 ALTER TABLE `reservation` DISABLE KEYS */;
/*!40000 ALTER TABLE `reservation` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_permission`
--

DROP TABLE IF EXISTS `sys_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `permission_code` varchar(64) NOT NULL COMMENT '权限编码，如 book:add',
  `permission_name` varchar(50) NOT NULL COMMENT '权限名称',
  `permission_type` varchar(16) NOT NULL DEFAULT 'MENU' COMMENT 'MENU 菜单 / BUTTON 按钮',
  `description` varchar(255) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_permission_code` (`permission_code`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统权限表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_permission`
--

LOCK TABLES `sys_permission` WRITE;
/*!40000 ALTER TABLE `sys_permission` DISABLE KEYS */;
INSERT INTO `sys_permission` VALUES (1,'book:view','图书浏览','MENU','浏览与检索图书','2026-12-07 14:12:48'),(2,'book:add','新增图书','BUTTON','新增图书','2026-12-07 14:12:48'),(3,'book:edit','编辑图书','BUTTON','编辑图书','2026-12-07 14:12:48'),(4,'book:delete','删除图书','BUTTON','删除图书','2026-12-07 14:12:48'),(5,'borrow:view-self','本人借阅','MENU','查看本人借阅记录','2026-12-07 14:12:48'),(6,'borrow:view-all','全部借阅','MENU','查看全部借阅记录','2026-12-07 14:12:48'),(7,'borrow:manage','借阅管理','BUTTON','借阅/归还管理操作','2026-12-07 14:12:48'),(8,'stats:view','统计图表','MENU','查看统计与报表','2026-12-07 14:12:48'),(9,'user:manage','用户管理','MENU','用户账号管理','2026-12-07 14:12:48'),(10,'config:manage','参数配置','BUTTON','系统参数配置','2026-12-07 14:12:48'),(11,'log:view','日志检索','BUTTON','操作/登录日志检索','2026-12-07 14:12:48'),(12,'activity:manage','活动管理','BUTTON','活动发布/编辑/取消/签到','2026-12-07 20:01:06'),(13,'inquiry:manage','咨询处理','BUTTON','参考咨询工单接单/答复','2026-12-07 20:01:06'),(14,'report:view','统计报表','MENU','查看借阅趋势/热门/利用率/采购建议等报表','2026-12-07 20:01:06'),(15,'finance:view','财务对账','MENU','欠费与费用对账查看','2026-12-07 20:01:06'),(16,'role:manage','权限配置','BUTTON','角色-菜单-按钮授权配置','2026-12-07 20:01:06'),(17,'backup:manage','数据备份','BUTTON','触发手动数据备份','2026-12-07 20:01:06');
/*!40000 ALTER TABLE `sys_permission` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_permission_backup_stage4`
--

DROP TABLE IF EXISTS `sys_permission_backup_stage4`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_permission_backup_stage4` (
  `id` bigint NOT NULL DEFAULT '0',
  `permission_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '权限编码，如 book:add',
  `permission_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '权限名称',
  `permission_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'MENU' COMMENT 'MENU 菜单 / BUTTON 按钮',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=gb2312;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_permission_backup_stage4`
--

LOCK TABLES `sys_permission_backup_stage4` WRITE;
/*!40000 ALTER TABLE `sys_permission_backup_stage4` DISABLE KEYS */;
INSERT INTO `sys_permission_backup_stage4` VALUES (1,'book:view','图书浏览','MENU','浏览与检索图书','2026-12-07 14:12:48'),(2,'book:add','新增图书','BUTTON','新增图书','2026-12-07 14:12:48'),(3,'book:edit','编辑图书','BUTTON','编辑图书','2026-12-07 14:12:48'),(4,'book:delete','删除图书','BUTTON','删除图书','2026-12-07 14:12:48'),(5,'borrow:view-self','本人借阅','MENU','查看本人借阅记录','2026-12-07 14:12:48'),(6,'borrow:view-all','全部借阅','MENU','查看全部借阅记录','2026-12-07 14:12:48'),(7,'borrow:manage','借阅管理','BUTTON','借阅/归还管理操作','2026-12-07 14:12:48'),(8,'stats:view','统计图表','MENU','查看统计与报表','2026-12-07 14:12:48'),(9,'user:manage','用户管理','MENU','用户账号管理','2026-12-07 14:12:48'),(10,'config:manage','参数配置','BUTTON','系统参数配置','2026-12-07 14:12:48'),(11,'log:view','日志检索','BUTTON','操作/登录日志检索','2026-12-07 14:12:48');
/*!40000 ALTER TABLE `sys_permission_backup_stage4` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role`
--

DROP TABLE IF EXISTS `sys_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `role_code` varchar(32) NOT NULL COMMENT '角色编码',
  `role_name` varchar(50) NOT NULL COMMENT '角色名称',
  `description` varchar(255) DEFAULT NULL COMMENT '角色说明',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1启用 0停用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统角色表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role`
--

LOCK TABLES `sys_role` WRITE;
/*!40000 ALTER TABLE `sys_role` DISABLE KEYS */;
INSERT INTO `sys_role` VALUES (1,'READER','读者','普通读者：浏览图书、借阅、查看本人借阅',1,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(2,'LIBRARIAN','图书管理员','图书维护、全部借阅记录、统计查看',1,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(3,'ADMIN','系统管理员','全部权限，含用户管理与系统配置',1,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(4,'ACQUISITION','采编员','图书采购与编目（预留）',0,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(5,'CIRCULATION','流通管理员','流通借阅管理（预留）',0,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(6,'READING_ROOM','阅览室管理员','阅览室管理（预留）',0,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(7,'REFERENCE','参考咨询馆员','参考咨询工单处理（预留）',1,'2026-12-07 14:12:47','2026-12-07 20:01:12'),(8,'PROMOTION','阅读推广专员','阅读推广活动（预留）',1,'2026-12-07 14:12:47','2026-12-07 20:01:12'),(9,'FINANCE','财务','费用对账（预留）',1,'2026-12-07 14:12:47','2026-12-07 20:01:12'),(10,'LEADER','馆领导','管理决策视图（预留）',1,'2026-12-07 14:12:47','2026-12-07 20:01:12');
/*!40000 ALTER TABLE `sys_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role_backup_stage4`
--

DROP TABLE IF EXISTS `sys_role_backup_stage4`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_backup_stage4` (
  `id` bigint NOT NULL DEFAULT '0',
  `role_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色编码',
  `role_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色名称',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '角色说明',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1启用 0停用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=gb2312;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role_backup_stage4`
--

LOCK TABLES `sys_role_backup_stage4` WRITE;
/*!40000 ALTER TABLE `sys_role_backup_stage4` DISABLE KEYS */;
INSERT INTO `sys_role_backup_stage4` VALUES (1,'READER','读者','普通读者：浏览图书、借阅、查看本人借阅',1,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(2,'LIBRARIAN','图书管理员','图书维护、全部借阅记录、统计查看',1,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(3,'ADMIN','系统管理员','全部权限，含用户管理与系统配置',1,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(4,'ACQUISITION','采编员','图书采购与编目（预留）',0,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(5,'CIRCULATION','流通管理员','流通借阅管理（预留）',0,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(6,'READING_ROOM','阅览室管理员','阅览室管理（预留）',0,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(7,'REFERENCE','参考咨询馆员','参考咨询工单处理（预留）',0,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(8,'PROMOTION','阅读推广专员','阅读推广活动（预留）',0,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(9,'FINANCE','财务','费用对账（预留）',0,'2026-12-07 14:12:47','2026-12-07 14:12:47'),(10,'LEADER','馆领导','管理决策视图（预留）',0,'2026-12-07 14:12:47','2026-12-07 14:12:47');
/*!40000 ALTER TABLE `sys_role_backup_stage4` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role_permission`
--

DROP TABLE IF EXISTS `sys_role_permission`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `role_code` varchar(32) NOT NULL COMMENT '角色编码',
  `permission_code` varchar(64) NOT NULL COMMENT '权限编码',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_perm` (`role_code`,`permission_code`),
  KEY `idx_perm` (`permission_code`)
) ENGINE=InnoDB AUTO_INCREMENT=45 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色-权限关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role_permission`
--

LOCK TABLES `sys_role_permission` WRITE;
/*!40000 ALTER TABLE `sys_role_permission` DISABLE KEYS */;
INSERT INTO `sys_role_permission` VALUES (1,'READER','book:view','2026-12-07 14:12:48'),(2,'READER','borrow:view-self','2026-12-07 14:12:48'),(3,'LIBRARIAN','book:view','2026-12-07 14:12:48'),(4,'LIBRARIAN','book:add','2026-12-07 14:12:48'),(5,'LIBRARIAN','book:edit','2026-12-07 14:12:48'),(6,'LIBRARIAN','book:delete','2026-12-07 14:12:48'),(7,'LIBRARIAN','borrow:view-all','2026-12-07 14:12:48'),(8,'LIBRARIAN','borrow:manage','2026-12-07 14:12:48'),(9,'LIBRARIAN','stats:view','2026-12-07 14:12:48'),(10,'ADMIN','book:add','2026-12-07 14:12:48'),(11,'ADMIN','book:delete','2026-12-07 14:12:48'),(12,'ADMIN','book:edit','2026-12-07 14:12:48'),(13,'ADMIN','book:view','2026-12-07 14:12:48'),(14,'ADMIN','borrow:manage','2026-12-07 14:12:48'),(15,'ADMIN','borrow:view-all','2026-12-07 14:12:48'),(16,'ADMIN','borrow:view-self','2026-12-07 14:12:48'),(17,'ADMIN','config:manage','2026-12-07 14:12:48'),(18,'ADMIN','log:view','2026-12-07 14:12:48'),(19,'ADMIN','stats:view','2026-12-07 14:12:48'),(20,'ADMIN','user:manage','2026-12-07 14:12:48'),(25,'PROMOTION','book:view','2026-12-07 20:01:12'),(26,'PROMOTION','activity:manage','2026-12-07 20:01:12'),(27,'PROMOTION','report:view','2026-12-07 20:01:12'),(30,'FINANCE','finance:view','2026-12-07 20:01:17'),(31,'FINANCE','report:view','2026-12-07 20:01:17'),(32,'LEADER','report:view','2026-12-07 20:01:17'),(33,'LEADER','stats:view','2026-12-07 20:01:17'),(34,'LIBRARIAN','activity:manage','2026-12-07 20:01:17'),(35,'LIBRARIAN','inquiry:manage','2026-12-07 20:01:17'),(36,'ADMIN','activity:manage','2026-12-07 20:01:17'),(37,'ADMIN','backup:manage','2026-12-07 20:01:17'),(38,'ADMIN','finance:view','2026-12-07 20:01:17'),(39,'ADMIN','inquiry:manage','2026-12-07 20:01:17'),(40,'ADMIN','report:view','2026-12-07 20:01:17'),(41,'ADMIN','role:manage','2026-12-07 20:01:17'),(43,'REFERENCE','book:view','2026-12-07 20:11:30'),(44,'REFERENCE','inquiry:manage','2026-12-07 20:11:30');
/*!40000 ALTER TABLE `sys_role_permission` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role_permission_backup_stage4`
--

DROP TABLE IF EXISTS `sys_role_permission_backup_stage4`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_permission_backup_stage4` (
  `id` bigint NOT NULL DEFAULT '0',
  `role_code` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色编码',
  `permission_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '权限编码',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=gb2312;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role_permission_backup_stage4`
--

LOCK TABLES `sys_role_permission_backup_stage4` WRITE;
/*!40000 ALTER TABLE `sys_role_permission_backup_stage4` DISABLE KEYS */;
INSERT INTO `sys_role_permission_backup_stage4` VALUES (1,'READER','book:view','2026-12-07 14:12:48'),(2,'READER','borrow:view-self','2026-12-07 14:12:48'),(3,'LIBRARIAN','book:view','2026-12-07 14:12:48'),(4,'LIBRARIAN','book:add','2026-12-07 14:12:48'),(5,'LIBRARIAN','book:edit','2026-12-07 14:12:48'),(6,'LIBRARIAN','book:delete','2026-12-07 14:12:48'),(7,'LIBRARIAN','borrow:view-all','2026-12-07 14:12:48'),(8,'LIBRARIAN','borrow:manage','2026-12-07 14:12:48'),(9,'LIBRARIAN','stats:view','2026-12-07 14:12:48'),(10,'ADMIN','book:add','2026-12-07 14:12:48'),(11,'ADMIN','book:delete','2026-12-07 14:12:48'),(12,'ADMIN','book:edit','2026-12-07 14:12:48'),(13,'ADMIN','book:view','2026-12-07 14:12:48'),(14,'ADMIN','borrow:manage','2026-12-07 14:12:48'),(15,'ADMIN','borrow:view-all','2026-12-07 14:12:48'),(16,'ADMIN','borrow:view-self','2026-12-07 14:12:48'),(17,'ADMIN','config:manage','2026-12-07 14:12:48'),(18,'ADMIN','log:view','2026-12-07 14:12:48'),(19,'ADMIN','stats:view','2026-12-07 14:12:48'),(20,'ADMIN','user:manage','2026-12-07 14:12:48');
/*!40000 ALTER TABLE `sys_role_permission_backup_stage4` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user_role`
--

DROP TABLE IF EXISTS `sys_user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_role` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '用户ID（users.id）',
  `role_code` varchar(32) NOT NULL COMMENT '角色编码',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_code`),
  KEY `idx_role` (`role_code`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户-角色关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user_role`
--

LOCK TABLES `sys_user_role` WRITE;
/*!40000 ALTER TABLE `sys_user_role` DISABLE KEYS */;
INSERT INTO `sys_user_role` VALUES (1,1,'ADMIN','2026-12-07 14:12:48'),(2,2,'LIBRARIAN','2026-12-07 14:12:48'),(3,3,'READER','2026-12-07 14:12:48'),(5,5,'READER','2026-12-07 18:06:06'),(6,6,'READER','2026-12-07 18:06:06'),(7,7,'PROMOTION','2026-12-07 20:45:55'),(8,8,'REFERENCE','2026-12-07 20:45:56'),(9,9,'FINANCE','2026-12-07 20:45:56'),(10,10,'LEADER','2026-12-07 20:45:56');
/*!40000 ALTER TABLE `sys_user_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `system_config`
--

DROP TABLE IF EXISTS `system_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `system_config` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `config_key` varchar(64) NOT NULL COMMENT '配置键',
  `config_value` varchar(255) NOT NULL COMMENT '配置值（字符串，读取时按类型转换）',
  `config_name` varchar(50) NOT NULL COMMENT '配置名称',
  `config_group` varchar(32) NOT NULL DEFAULT 'BORROW' COMMENT '分组：BORROW 借阅 / FEE 费用 / SYSTEM 系统',
  `remark` varchar(255) DEFAULT NULL COMMENT '说明',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统参数配置表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `system_config`
--

LOCK TABLES `system_config` WRITE;
/*!40000 ALTER TABLE `system_config` DISABLE KEYS */;
INSERT INTO `system_config` VALUES (1,'borrow.days','30','借阅天数','BORROW','单次借阅可借天数，默认 30 天','2026-12-07 14:12:53','2026-12-07 14:12:53'),(2,'borrow.limit.reader','5','读者可借册数上限','BORROW','普通读者在借册数上限','2026-12-07 14:12:53','2026-12-07 14:12:53'),(3,'borrow.limit.staff','10','员工可借册数上限','BORROW','员工（馆员/管理员）在借册数上限','2026-12-07 14:12:53','2026-12-07 14:12:53'),(4,'renew.times','1','可续借次数','BORROW','每册可续借次数，默认 1 次','2026-12-07 14:12:53','2026-12-07 14:12:53'),(5,'reservation.limit','3','预约上限','BORROW','同一读者可同时预约册数上限','2026-12-07 14:12:53','2026-12-07 14:12:53'),(6,'reservation.hold.days','3','到书保留天数','BORROW','预约到书后保留天数，过期释放','2026-12-07 14:12:53','2026-12-07 14:12:53'),(7,'overdue.fee.per.day','0.1','逾期费(元/天/册)','FEE','每册每天逾期费用','2026-12-07 14:12:53','2026-12-07 14:12:53'),(8,'overdue.fee.cap.multiple','1','逾期费封顶倍数','FEE','逾期费封顶 = 倍数 × 图书定价，1 倍即封顶为定价','2026-12-07 14:12:53','2026-12-07 14:12:53'),(9,'blacklist.unpaid.days','30','欠费拉黑阈值(天)','SYSTEM','欠费超过该天数可触发拉黑（自动触发预留，本阶段以手动拉黑为主）','2026-12-07 15:24:06','2026-12-07 15:24:06'),(10,'notification.sms.enabled','false','短信通知开关','SYSTEM','true/false；短信仅适配层，默认关闭，通知走站内信 Mock','2026-12-07 15:24:06','2026-12-07 15:24:06'),(11,'notification.overdue.remind.days','1','逾期催还间隔(天)','SYSTEM','逾期后每隔 N 天催还一次（幂等，按记录去重）','2026-12-07 15:24:06','2026-12-07 15:24:06'),(18,'blacklist.auto.enabled','false','欠费自动拉黑开关','SYSTEM','true/false；开启后逾期扫描将把欠费超阈值的正常用户自动限制借阅，可由管理员手动解除','2026-12-07 19:26:01','2026-12-07 19:26:01'),(19,'backup.retention.count','10','备份保留份数','SYSTEM','自动/手动备份超出该份数后，清理最旧的本地备份文件','2026-12-07 20:01:22','2026-12-07 20:01:22'),(20,'backup.dir','backup','备份目录（相对后端工作目录）','SYSTEM','mysqldump/SQL 导出文件存放目录','2026-12-07 20:01:22','2026-12-07 20:01:22'),(21,'purchase.low.stock','2','采购建议低库存阈值','REPORT','库存小于等于该值且借阅次数达标时，列入采购建议','2026-12-07 20:01:22','2026-12-07 20:01:22'),(22,'purchase.min.borrow','3','采购建议最低借阅次数','REPORT','统计周期内累计借阅次数达到该值才纳入采购建议','2026-12-07 20:01:22','2026-12-07 20:01:22'),(23,'backup.schedule.enabled','true','自动备份定时开关','SYSTEM','true/false；开启后每日 02:30 自动备份，手动触发不受此开关影响','2026-12-07 20:05:38','2026-12-07 20:05:38');
/*!40000 ALTER TABLE `system_config` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL COMMENT '登录账号',
  `username_active` varchar(50) DEFAULT NULL COMMENT '活跃账号名（软删置 NULL），唯一索引',
  `password` varchar(100) NOT NULL COMMENT 'BCrypt 加密后的密码',
  `real_name` varchar(50) DEFAULT NULL COMMENT '真实姓名',
  `role` varchar(20) NOT NULL DEFAULT 'READER' COMMENT 'READER/LIBRARIAN/ADMIN',
  `phone` varchar(20) DEFAULT NULL,
  `email` varchar(100) DEFAULT NULL,
  `department` varchar(50) DEFAULT NULL COMMENT '所属部门',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1正常 0禁用',
  `deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除：0未删除 1已删除',
  `blacklist` tinyint NOT NULL DEFAULT '0' COMMENT '黑名单：0 正常 / 1 限制借阅',
  `blacklist_reason` varchar(255) DEFAULT NULL COMMENT '拉黑原因',
  `blacklist_time` datetime DEFAULT NULL COMMENT '拉黑时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username_active` (`username_active`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'admin','admin','$2a$10$2jLPuwbBrKRVdPiaryhBguMTbIYn54h.YS2L/D6QHBbojWhBV8NQ2','系统管理员','ADMIN','13800000001','admin@library.com','信息部',1,0,0,NULL,NULL,'2026-12-07 09:51:59'),(2,'librarian','librarian','$2a$10$lcUKTe7/IyzWBgjBfWAGCeiMnv0pCkZ3EjMQj794PTha60dKgpzgG','图书管理员','LIBRARIAN','13800000002','lib@library.com','流通部',1,0,0,NULL,NULL,'2026-12-07 09:52:00'),(3,'reader','reader','$2a$10$rgvhIOCsfj6mDHkxaMhHBuYebDAjvv41qk7mbEClIwdmeJbkqy7bq','普通读者','READER','13800000003','reader@library.com','读者',1,0,0,NULL,NULL,'2026-12-07 09:52:00'),(7,'promotion','promotion','$2a$10$nGYLIQwPR0aCbyo5u.gDCeWRwJl8.9eepsvBAao1/HdexCITy5lEq','阅读推广专员','PROMOTION','13800000004','promo@library.com','推广部',1,0,0,NULL,NULL,'2026-12-07 20:45:55'),(8,'reference','reference','$2a$10$XrkTJbG.72UNhMc0TTM5EeoRAvD0hFgzmCS4yieM7Bh4mgjATemaO','参考咨询馆员','REFERENCE','13800000005','ref@library.com','咨询部',1,0,0,NULL,NULL,'2026-12-07 20:45:56'),(9,'finance','finance','$2a$10$k68MWCzf3K9fv2MsX9OYy.Pw2RDHsOFvinSDGU.X9bDtIFAdu5sJ.','财务人员','FINANCE','13800000006','finance@library.com','财务部',1,0,0,NULL,NULL,'2026-12-07 20:45:56'),(10,'leader','leader','$2a$10$S9eMRV0erMgvGQv8KLllB.a7wcIm48ujWfXQP0B8qkCxTonteQfsC','馆领导','LEADER','13800000007','leader@library.com','馆领导',1,0,0,NULL,NULL,'2026-12-07 20:45:56'),(11,'regtest01',NULL,'$2a$10$qE55dJ5rc5g4/boG6sspEu/SNkualXsTDT0BCuamKYeXh1fHYYzRW','注册测试','READER','13900000001','reg@test.com','读者部',1,1,0,NULL,NULL,'2026-12-07 20:52:08');
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users_backup_stage5`
--

DROP TABLE IF EXISTS `users_backup_stage5`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users_backup_stage5` (
  `id` bigint NOT NULL DEFAULT '0',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '登录账号',
  `username_active` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '活跃账号名（软删置 NULL），唯一索引',
  `password` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'BCrypt 加密后的密码',
  `real_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '真实姓名',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'READER' COMMENT 'READER/LIBRARIAN/ADMIN',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL,
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1正常 0禁用',
  `deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除：0未删除 1已删除',
  `blacklist` tinyint NOT NULL DEFAULT '0' COMMENT '黑名单：0 正常 / 1 限制借阅',
  `blacklist_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '拉黑原因',
  `blacklist_time` datetime DEFAULT NULL COMMENT '拉黑时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=gb2312;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users_backup_stage5`
--

LOCK TABLES `users_backup_stage5` WRITE;
/*!40000 ALTER TABLE `users_backup_stage5` DISABLE KEYS */;
INSERT INTO `users_backup_stage5` VALUES (1,'admin','admin','$2a$10$2jLPuwbBrKRVdPiaryhBguMTbIYn54h.YS2L/D6QHBbojWhBV8NQ2','系统管理员','ADMIN','13800000001','admin@library.com',1,0,0,NULL,NULL,'2026-12-07 09:51:59'),(2,'librarian','librarian','$2a$10$lcUKTe7/IyzWBgjBfWAGCeiMnv0pCkZ3EjMQj794PTha60dKgpzgG','图书管理员','LIBRARIAN','13800000002','lib@library.com',1,0,0,NULL,NULL,'2026-12-07 09:52:00'),(3,'reader','reader','$2a$10$rgvhIOCsfj6mDHkxaMhHBuYebDAjvv41qk7mbEClIwdmeJbkqy7bq','普通读者','READER','13800000003','reader@library.com',1,0,0,NULL,NULL,'2026-12-07 09:52:00');
/*!40000 ALTER TABLE `users_backup_stage5` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'webdb'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-07 21:27:57
